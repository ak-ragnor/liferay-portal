/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.calendar.web.internal.model;

import com.liferay.calendar.constants.CalendarPortletKeys;
import com.liferay.portal.kernel.model.Portlet;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import jakarta.servlet.http.HttpServletRequest;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Sai Tejesh
 */
public class CalendarPortletLayoutTypeAccessPolicyTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testIsAccessAllowedToLayoutPortlet() {
		Assert.assertTrue(
			_calendarPortletLayoutTypeAccessPolicy.
				isAccessAllowedToLayoutPortlet(
					_mockHttpServletRequest(false), null,
					_mockPortlet(RandomTestUtil.randomString())));
		Assert.assertTrue(
			_calendarPortletLayoutTypeAccessPolicy.
				isAccessAllowedToLayoutPortlet(
					_mockHttpServletRequest(true), null,
					_mockPortlet(CalendarPortletKeys.CALENDAR)));
		Assert.assertFalse(
			_calendarPortletLayoutTypeAccessPolicy.
				isAccessAllowedToLayoutPortlet(
					_mockHttpServletRequest(false), null,
					_mockPortlet(CalendarPortletKeys.CALENDAR)));
	}

	private HttpServletRequest _mockHttpServletRequest(boolean signedIn) {
		HttpServletRequest httpServletRequest = Mockito.mock(
			HttpServletRequest.class);

		ThemeDisplay themeDisplay = Mockito.mock(ThemeDisplay.class);

		Mockito.when(
			themeDisplay.isSignedIn()
		).thenReturn(
			signedIn
		);

		Mockito.when(
			httpServletRequest.getAttribute(WebKeys.THEME_DISPLAY)
		).thenReturn(
			themeDisplay
		);

		Mockito.when(
			httpServletRequest.getAttribute(WebKeys.RENDER_PORTLET_RESOURCE)
		).thenReturn(
			Boolean.TRUE
		);

		return httpServletRequest;
	}

	private Portlet _mockPortlet(String portletId) {
		Portlet portlet = Mockito.mock(Portlet.class);

		Mockito.when(
			portlet.getRootPortletId()
		).thenReturn(
			portletId
		);

		return portlet;
	}

	private final CalendarPortletLayoutTypeAccessPolicy
		_calendarPortletLayoutTypeAccessPolicy =
			new CalendarPortletLayoutTypeAccessPolicy();

}