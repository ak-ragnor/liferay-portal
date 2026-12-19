/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.document.library.opener.onedrive.web.internal.servlet;

import com.liferay.document.library.opener.oauth.OAuth2State;
import com.liferay.document.library.opener.onedrive.web.internal.oauth.OAuth2Manager;
import com.liferay.document.library.opener.onedrive.web.internal.oauth.OAuth2StateUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import jakarta.servlet.http.HttpServletRequest;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Test;

import org.mockito.Mockito;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Akhash Ramprakash
 */
public class OneDriveOAuth2ServletTest {

	@ClassRule
	public static LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		OAuth2Manager oAuth2Manager = Mockito.mock(OAuth2Manager.class);

		Mockito.when(
			oAuth2Manager.createAccessToken(
				Mockito.anyLong(), Mockito.anyLong(),
				Mockito.eq(_CODE_EXTERNAL_SERVICE_FAILED), Mockito.anyString())
		).thenThrow(
			new PortalException()
		);

		ReflectionTestUtil.setFieldValue(
			_oneDriveOAuth2Servlet, "_oAuth2Manager", oAuth2Manager);

		PortalUtil portalUtil = new PortalUtil();

		Portal portal = Mockito.mock(Portal.class);

		Mockito.when(
			portal.escapeRedirect(_URL_SAFE)
		).thenReturn(
			_URL_SAFE
		);

		Mockito.when(
			portal.getOriginalServletRequest(
				Mockito.any(HttpServletRequest.class))
		).thenAnswer(
			invocation -> invocation.getArgument(0)
		);

		Mockito.when(
			portal.getPortalURL(Mockito.any(HttpServletRequest.class))
		).thenReturn(
			_URL_PORTAL
		);

		ReflectionTestUtil.setFieldValue(
			_oneDriveOAuth2Servlet, "_portal", portal);

		portalUtil.setPortal(portal);
	}

	@Test
	@TestInfo("LPD-119578")
	public void testDoGet() throws Exception {
		_testDoGetWithCode();
		_testDoGetWithCodeAndExternalServiceFailure();
		_testDoGetWithCodeAndSafeURL();
		_testDoGetWithInvalidState();
		_testDoGetWithoutCode();
	}

	private String _getRedirectedURL(String code, String state, String url)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setMethod("GET");

		if (code != null) {
			mockHttpServletRequest.setParameter("code", code);
		}

		mockHttpServletRequest.setParameter("state", state);

		OAuth2StateUtil.save(
			mockHttpServletRequest,
			new OAuth2State(RandomTestUtil.randomLong(), url, url, _STATE));

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_oneDriveOAuth2Servlet.service(
			mockHttpServletRequest, mockHttpServletResponse);

		return mockHttpServletResponse.getRedirectedUrl();
	}

	private void _testDoGetWithCode() throws Exception {
		Assert.assertEquals(
			_URL_PORTAL,
			_getRedirectedURL(
				RandomTestUtil.randomString(), _STATE, _URL_UNSAFE));
	}

	private void _testDoGetWithCodeAndExternalServiceFailure()
		throws Exception {

		Assert.assertEquals(
			_URL_PORTAL,
			_getRedirectedURL(
				_CODE_EXTERNAL_SERVICE_FAILED, _STATE, _URL_UNSAFE));
	}

	private void _testDoGetWithCodeAndSafeURL() throws Exception {
		Assert.assertEquals(
			_URL_SAFE,
			_getRedirectedURL(
				RandomTestUtil.randomString(), _STATE, _URL_SAFE));
	}

	private void _testDoGetWithInvalidState() throws Exception {
		Assert.assertEquals(
			_URL_PORTAL,
			_getRedirectedURL(
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				_URL_UNSAFE));
	}

	private void _testDoGetWithoutCode() throws Exception {
		Assert.assertEquals(
			_URL_PORTAL, _getRedirectedURL(null, _STATE, _URL_UNSAFE));
	}

	private static final String _CODE_EXTERNAL_SERVICE_FAILED =
		RandomTestUtil.randomString();

	private static final String _STATE = RandomTestUtil.randomString();

	private static final String _URL_PORTAL =
		"http://" + RandomTestUtil.randomString() + ".com";

	private static final String _URL_SAFE = "/" + RandomTestUtil.randomString();

	private static final String _URL_UNSAFE =
		"http://" + RandomTestUtil.randomString() + ".com";

	private final OneDriveOAuth2Servlet _oneDriveOAuth2Servlet =
		new OneDriveOAuth2Servlet();

}