/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.message.boards.internal.helper;

import com.liferay.message.boards.model.MBMessage;
import com.liferay.message.boards.service.MBMessageLocalService;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Locale;
import java.util.function.Function;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Akhash Ramprakash
 */
public class MBMessageNotificationTemplateHelperTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		LanguageUtil languageUtil = new LanguageUtil();

		Language language = Mockito.mock(Language.class);

		Mockito.when(
			language.get(LocaleUtil.SPAIN, "anonymous")
		).thenReturn(
			"An\u00f3nimo"
		);

		Mockito.when(
			language.get(LocaleUtil.US, "anonymous")
		).thenReturn(
			"Anonymous"
		);

		languageUtil.setLanguage(language);
	}

	@Test
	public void testRenderRootMessage() throws Exception {
		Assert.assertEquals(
			"\n> Joe Bloggs\n> \n> Body\n",
			_renderRootMessage(false, false, LocaleUtil.US, "Joe Bloggs"));
		Assert.assertEquals(
			"<div class=\"mb-root-message\"><div class=\"mb-root-message-" +
				"user\">Joe &lt;b&gt;Bloggs&lt;/b&gt;<br /></div><div " +
					"class=\"mb-root-message-body\">Body</div></div>",
			_renderRootMessage(
				false, true, LocaleUtil.US, "Joe <b>Bloggs</b>"));
		Assert.assertEquals(
			"\n> Anonymous\n> \n> Body\n",
			_renderRootMessage(true, false, LocaleUtil.US, "Joe Bloggs"));
		Assert.assertEquals(
			"<div class=\"mb-root-message\"><div class=\"mb-root-message-" +
				"user\">An\u00f3nimo<br /></div><div class=\"mb-root-message-" +
					"body\">Body</div></div>",
			_renderRootMessage(true, true, LocaleUtil.SPAIN, "Joe Bloggs"));
		Assert.assertEquals(
			"<div class=\"mb-root-message\"><div class=\"mb-root-message-" +
				"user\">Anonymous<br /></div><div class=\"mb-root-message-" +
					"body\">Body</div></div>",
			_renderRootMessage(true, true, LocaleUtil.US, "Joe Bloggs"));
	}

	private String _renderRootMessage(
			boolean anonymous, boolean htmlFormat, Locale locale,
			String userName)
		throws Exception {

		MBMessage message = Mockito.mock(MBMessage.class);

		MBMessageLocalService mbMessageLocalService = Mockito.mock(
			MBMessageLocalService.class);

		MBMessage rootMessage = Mockito.mock(MBMessage.class);

		Mockito.when(
			rootMessage.getBody()
		).thenReturn(
			"Body"
		);

		Mockito.when(
			rootMessage.getUserName()
		).thenReturn(
			userName
		);

		Mockito.when(
			rootMessage.isAnonymous()
		).thenReturn(
			anonymous
		);

		long messageId = RandomTestUtil.randomLong();

		Mockito.when(
			mbMessageLocalService.getMessage(messageId)
		).thenReturn(
			rootMessage
		);

		Mockito.when(
			message.getParentMessageId()
		).thenReturn(
			messageId
		);

		Mockito.when(
			message.getRootMessageId()
		).thenReturn(
			messageId
		);

		MBMessageNotificationTemplateHelper
			mbMessageNotificationTemplateHelper =
				new MBMessageNotificationTemplateHelper(
					htmlFormat, RandomTestUtil.randomInt(),
					RandomTestUtil.randomInt(), mbMessageLocalService,
					new ServiceContext());

		Function<Locale, String> function =
			mbMessageNotificationTemplateHelper.renderRootMessage(message);

		return function.apply(locale);
	}

}