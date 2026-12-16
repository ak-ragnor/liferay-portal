/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.wiki.web.internal.struts.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.servlet.HttpHeaders;
import com.liferay.portal.kernel.struts.StrutsAction;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.constants.TestDataConstants;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.wiki.model.WikiNode;
import com.liferay.wiki.model.WikiPage;
import com.liferay.wiki.service.WikiPageLocalService;
import com.liferay.wiki.test.util.WikiTestUtil;

import java.io.ByteArrayInputStream;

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
public class GetPageAttachmentStrutsActionTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	@TestInfo("LPD-119990")
	public void testExecute() throws Exception {
		Group group = GroupTestUtil.addGroup();

		WikiNode node = WikiTestUtil.addNode(group.getGroupId());

		WikiPage page = WikiTestUtil.addPage(
			group.getGroupId(), node.getNodeId(), true);

		_assertContentDisposition(
			HttpHeaders.CONTENT_DISPOSITION_ATTACHMENT, "HTML",
			ContentTypes.TEXT_HTML, page);
		_assertContentDisposition(
			HttpHeaders.CONTENT_DISPOSITION_ATTACHMENT, "html",
			ContentTypes.TEXT_HTML, page);
		_assertContentDisposition(
			HttpHeaders.CONTENT_DISPOSITION_ATTACHMENT, "html",
			ContentTypes.TEXT_PLAIN, page);
		_assertContentDisposition(
			HttpHeaders.CONTENT_DISPOSITION_ATTACHMENT, "js",
			ContentTypes.APPLICATION_JAVASCRIPT, page);
		_assertContentDisposition(
			HttpHeaders.CONTENT_DISPOSITION_ATTACHMENT, "svg",
			ContentTypes.IMAGE_SVG_XML, page);
		_assertContentDisposition(
			HttpHeaders.CONTENT_DISPOSITION_INLINE, "png",
			ContentTypes.IMAGE_PNG, page);
	}

	private void _assertContentDisposition(
			String contentDispositionType, String extension, String mimeType,
			WikiPage page)
		throws Exception {

		String fileName =
			RandomTestUtil.randomString() + StringPool.PERIOD + extension;

		_wikiPageLocalService.addPageAttachment(
			TestPropsValues.getUserId(), page.getNodeId(), page.getTitle(),
			fileName,
			new ByteArrayInputStream(TestDataConstants.TEST_BYTE_ARRAY),
			mimeType);

		MockHttpServletResponse mockHttpServletResponse =
			_getMockHttpServletResponse(fileName, page);

		String contentDisposition = mockHttpServletResponse.getHeader(
			HttpHeaders.CONTENT_DISPOSITION);

		Assert.assertTrue(
			contentDisposition.startsWith(contentDispositionType));
	}

	private MockHttpServletResponse _getMockHttpServletResponse(
			String fileName, WikiPage page)
		throws Exception {

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setParameter("fileName", fileName);
		mockHttpServletRequest.setParameter(
			"nodeId", String.valueOf(page.getNodeId()));
		mockHttpServletRequest.setParameter("title", page.getTitle());

		_getPageAttachmentStrutsAction.execute(
			mockHttpServletRequest, mockHttpServletResponse);

		return mockHttpServletResponse;
	}

	@Inject(filter = "path=/wiki/get_page_attachment")
	private StrutsAction _getPageAttachmentStrutsAction;

	@Inject
	private WikiPageLocalService _wikiPageLocalService;

}