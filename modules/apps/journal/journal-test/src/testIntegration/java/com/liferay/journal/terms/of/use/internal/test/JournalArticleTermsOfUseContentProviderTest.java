/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.journal.terms.of.use.internal.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.journal.constants.JournalFolderConstants;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.terms.of.use.TermsOfUseContentProvider;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.CompanyTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.JavaConstants;
import com.liferay.portal.kernel.util.UnicodePropertiesBuilder;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Akhash Ramprakash
 */
@RunWith(Arquillian.class)
public class JournalArticleTermsOfUseContentProviderTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testIncludeView() throws Exception {
		Group group = GroupTestUtil.addGroup();

		JournalArticle journalArticle1 = JournalTestUtil.addArticle(
			group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		try {
			Assert.assertEquals(
				journalArticle1,
				_getJournalArticle(
					_companyLocalService.getCompany(group.getCompanyId()),
					group, journalArticle1,
					LayoutTestUtil.addTypePortletLayout(group),
					TestPropsValues.getUser()));
		}
		finally {
			_companyLocalService.removePreferences(
				group.getCompanyId(),
				new String[] {
					"terms.of.use.journal.article.group.id",
					"terms.of.use.journal.article.id"
				});
		}

		Company company = CompanyTestUtil.addCompany();

		try (SafeCloseable safeCloseable =
				CompanyThreadLocal.setCompanyIdWithSafeCloseable(
					company.getCompanyId())) {

			User user = UserTestUtil.addCompanyAdminUser(company);

			group = _groupLocalService.getGroup(
				company.getCompanyId(), GroupConstants.GUEST);

			Layout layout = LayoutTestUtil.addTypePortletLayout(group);

			JournalArticle journalArticle2 = JournalTestUtil.addArticle(
				group.getGroupId(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(),
				ServiceContextTestUtil.getServiceContext(
					company.getCompanyId(), group.getGroupId(),
					user.getUserId()));

			Assert.assertEquals(
				journalArticle2,
				_getJournalArticle(
					company, group, journalArticle2, layout, user));

			Assert.assertNull(
				_getJournalArticle(
					company, group, journalArticle1, layout, user));
		}
		finally {
			_companyLocalService.deleteCompany(company);
		}
	}

	private JournalArticle _getJournalArticle(
			Company company, Group group, JournalArticle journalArticle,
			Layout layout, User user)
		throws Exception {

		_companyLocalService.updatePreferences(
			company.getCompanyId(),
			UnicodePropertiesBuilder.put(
				"terms.of.use.journal.article.group.id",
				String.valueOf(journalArticle.getGroupId())
			).put(
				"terms.of.use.journal.article.id", journalArticle.getArticleId()
			).build());

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(
			JavaConstants.JAKARTA_PORTLET_REQUEST,
			new MockLiferayPortletRenderRequest());

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		ThemeDisplay themeDisplay = ContentLayoutTestUtil.getThemeDisplay(
			company, group, layout);

		themeDisplay.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(user));
		themeDisplay.setRealUser(user);
		themeDisplay.setRequest(mockHttpServletRequest);
		themeDisplay.setResponse(mockHttpServletResponse);
		themeDisplay.setUser(user);

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		_termsOfUseContentProvider.includeView(
			mockHttpServletRequest, mockHttpServletResponse);

		return ReflectionTestUtil.invoke(
			mockHttpServletRequest.getAttribute(
				"JOURNAL_ARTICLE_TERMS_OF_USE_DISPLAY_CONTEXT"),
			"getJournalArticle", new Class<?>[0]);
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private TermsOfUseContentProvider _termsOfUseContentProvider;

}