/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.journal.web.internal.display.context.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.AssetRendererFactoryRegistryUtil;
import com.liferay.asset.publisher.constants.AssetPublisherPortletKeys;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.model.JournalArticleDisplay;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.model.Portlet;
import com.liferay.portal.kernel.portlet.LiferayPortletRequest;
import com.liferay.portal.kernel.portlet.LiferayPortletResponse;
import com.liferay.portal.kernel.service.PortletLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderResponse;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletURL;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.util.ProxyFactory;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import jakarta.servlet.http.HttpServletRequest;

import java.lang.reflect.Constructor;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Akhash Ramprakash
 */
@RunWith(Arquillian.class)
public class AssetFullContentDisplayContextTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testGetPaginationURL() throws Exception {
		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(
			WebKeys.ASSET_RENDERER_FACTORY,
			AssetRendererFactoryRegistryUtil.getAssetRendererFactoryByClass(
				JournalArticle.class));
		mockHttpServletRequest.setAttribute(
			WebKeys.JOURNAL_ARTICLE_DISPLAY,
			ProxyFactory.newDummyInstance(JournalArticleDisplay.class));

		Assert.assertNotNull(_getPaginationURL(mockHttpServletRequest));

		Assert.assertNull(_getPaginationURL(new MockHttpServletRequest()));
	}

	private Object _getPaginationURL(
			MockHttpServletRequest mockHttpServletRequest)
		throws Exception {

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			new MockLiferayPortletRenderRequest();

		mockLiferayPortletRenderRequest.setAttribute(
			StringBundler.concat(
				mockLiferayPortletRenderRequest.getPortletName(), "-",
				WebKeys.CURRENT_PORTLET_URL),
			new MockLiferayPortletURL());

		Class<?> clazz = _jakartaPortlet.getClass();

		ClassLoader classLoader = clazz.getClassLoader();

		Class<?> displayContextClass = classLoader.loadClass(
			"com.liferay.journal.web.internal.display.context." +
				"AssetFullContentDisplayContext");

		Constructor<?> constructor = displayContextClass.getConstructor(
			HttpServletRequest.class, LiferayPortletRequest.class,
			LiferayPortletResponse.class);

		Portlet portlet = _portletLocalService.getPortletById(
			AssetPublisherPortletKeys.ASSET_PUBLISHER);

		return ReflectionTestUtil.invoke(
			constructor.newInstance(
				mockHttpServletRequest, mockLiferayPortletRenderRequest,
				new MockLiferayPortletRenderResponse() {

					@Override
					public Portlet getPortlet() {
						return portlet;
					}

				}),
			"getPaginationURL", new Class<?>[0]);
	}

	@Inject(
		filter = "component.name=com.liferay.journal.web.internal.portlet.JournalPortlet"
	)
	private jakarta.portlet.Portlet _jakartaPortlet;

	@Inject
	private PortletLocalService _portletLocalService;

}