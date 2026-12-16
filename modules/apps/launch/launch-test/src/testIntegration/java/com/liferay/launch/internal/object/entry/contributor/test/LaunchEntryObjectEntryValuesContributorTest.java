/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.launch.internal.object.entry.contributor.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.journal.constants.JournalFolderConstants;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.service.JournalArticleLocalService;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.launch.entry.manager.LaunchEntryManager;
import com.liferay.launch.entry.manager.LaunchEntryManagerRegistry;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.portal.kernel.exception.SystemException;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.io.Serializable;

import java.util.Map;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Akhash Ramprakash
 */
@RunWith(Arquillian.class)
public class LaunchEntryObjectEntryValuesContributorTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		ServiceContextThreadLocal.pushServiceContext(
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId()));

		_journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		_user = UserTestUtil.addUser();
	}

	@After
	public void tearDown() {
		ServiceContextThreadLocal.popServiceContext();
	}

	@Test
	@TestInfo("LPD-119916")
	public void testContribute() throws Exception {
		_testContributeWithChangedItem();
		_testContributeWithChangedLaunchSet();
		_testContributeWithChangedLaunchSetAndLayout();
		_testContributeWithDraftId();
		_testContributeWithoutItemUpdatePermission();
		_testContributeWithoutLaunchSet();
		_testContributeWithoutLaunchSetUpdatePermission();
	}

	private ObjectEntry _addLaunchEntryObjectEntry() throws Exception {
		ObjectEntry launchSetObjectEntry = _addLaunchSetObjectEntry(
			TestPropsValues.getUserId());

		return _addLaunchEntryObjectEntry(
			launchSetObjectEntry.getObjectEntryId());
	}

	private ObjectEntry _addLaunchEntryObjectEntry(long launchSetId)
		throws Exception {

		return _addLaunchEntryObjectEntry(
			0, _journalArticle, launchSetId, TestPropsValues.getUserId());
	}

	private ObjectEntry _addLaunchEntryObjectEntry(
			long draftId, JournalArticle journalArticle, long launchSetId,
			long userId)
		throws Exception {

		return _addObjectEntry(
			"LaunchEntry", userId,
			HashMapBuilder.<String, Serializable>put(
				"baseVersionKey", String.valueOf(journalArticle.getVersion())
			).put(
				"className", JournalArticle.class.getName()
			).put(
				"classPK", journalArticle.getResourcePrimKey()
			).put(
				"draftId", draftId
			).put(
				"r_launchSetToLaunchEntries_l_launchSetId", launchSetId
			).build());
	}

	private ObjectEntry _addLaunchSetObjectEntry(long userId) throws Exception {
		return _addObjectEntry(
			"LaunchSet", userId,
			HashMapBuilder.<String, Serializable>put(
				"name", RandomTestUtil.randomString()
			).build());
	}

	private ObjectEntry _addObjectEntry(
			String objectDefinitionName, long userId,
			Map<String, Serializable> values)
		throws Exception {

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				TestPropsValues.getCompanyId(), objectDefinitionName);

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getGroupId(), userId);

		serviceContext.setWorkflowAction(WorkflowConstants.ACTION_SAVE_DRAFT);

		return _objectEntryLocalService.addObjectEntry(
			0, userId, objectDefinition.getObjectDefinitionId(), 0,
			LocaleUtil.toLanguageId(LocaleUtil.getSiteDefault()), values,
			serviceContext);
	}

	private void _assertMustHavePermission(
			JournalArticle journalArticle, long launchSetId, long resourceId)
		throws Exception {

		int articlesCount = _journalArticleLocalService.getArticlesCount(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			SystemException systemException = Assert.assertThrows(
				SystemException.class,
				() -> _addLaunchEntryObjectEntry(
					0, journalArticle, launchSetId, _user.getUserId()));

			PrincipalException.MustHavePermission mustHavePermission =
				(PrincipalException.MustHavePermission)
					systemException.getCause();

			Assert.assertEquals(resourceId, mustHavePermission.resourceId);
		}

		Assert.assertEquals(
			articlesCount,
			_journalArticleLocalService.getArticlesCount(
				_group.getGroupId(),
				JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID));
	}

	private LaunchEntryManager.Draft _fetchDraft(
		long draftId, JournalArticle journalArticle) {

		LaunchEntryManager launchEntryManager =
			_launchEntryManagerRegistry.getLaunchEntryManager(
				JournalArticle.class.getName());

		return launchEntryManager.fetchDraft(
			journalArticle.getResourcePrimKey(), draftId);
	}

	private long _getDraftId(ObjectEntry objectEntry) throws Exception {
		return MapUtil.getLong(
			_objectEntryLocalService.getValues(objectEntry.getObjectEntryId()),
			"draftId");
	}

	private void _testContributeWithChangedItem() throws Exception {
		ObjectEntry launchEntryObjectEntry = _addLaunchEntryObjectEntry();

		long draftId = _getDraftId(launchEntryObjectEntry);

		Assert.assertNotNull(_fetchDraft(draftId, _journalArticle));

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		_updateObjectEntry(
			launchEntryObjectEntry,
			HashMapBuilder.<String, Serializable>put(
				"classPK", journalArticle.getResourcePrimKey()
			).build());

		Assert.assertNull(_fetchDraft(draftId, _journalArticle));
		Assert.assertNotNull(
			_fetchDraft(_getDraftId(launchEntryObjectEntry), journalArticle));
	}

	private void _testContributeWithChangedLaunchSet() throws Exception {
		ObjectEntry launchEntryObjectEntry = _addLaunchEntryObjectEntry();

		long draftId = _getDraftId(launchEntryObjectEntry);

		_updateObjectEntry(
			launchEntryObjectEntry,
			HashMapBuilder.<String, Serializable>put(
				"r_launchSetToLaunchEntries_l_launchSetId",
				() -> {
					ObjectEntry launchSetObjectEntry = _addLaunchSetObjectEntry(
						TestPropsValues.getUserId());

					return launchSetObjectEntry.getObjectEntryId();
				}
			).build());

		Assert.assertEquals(draftId, _getDraftId(launchEntryObjectEntry));
		Assert.assertNotNull(_fetchDraft(draftId, _journalArticle));
	}

	private void _testContributeWithChangedLaunchSetAndLayout()
		throws Exception {

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		ContentLayoutTestUtil.publishLayout(layout.fetchDraftLayout(), layout);

		ObjectEntry launchSetObjectEntry1 = _addLaunchSetObjectEntry(
			TestPropsValues.getUserId());

		Map<String, Serializable> values =
			HashMapBuilder.<String, Serializable>put(
				"baseVersionKey",
				() -> {
					LaunchEntryManager launchEntryManager =
						_launchEntryManagerRegistry.getLaunchEntryManager(
							Layout.class.getName());

					LaunchEntryManager.Version version =
						launchEntryManager.fetchPublishedVersion(
							layout.getPlid());

					return version.getVersionKey();
				}
			).put(
				"className", Layout.class.getName()
			).put(
				"classPK", layout.getPlid()
			).put(
				"r_launchSetToLaunchEntries_l_launchSetId",
				launchSetObjectEntry1.getObjectEntryId()
			).build();

		ObjectEntry launchEntryObjectEntry1 = _addObjectEntry(
			"LaunchEntry", TestPropsValues.getUserId(), values);

		long draftId = _getDraftId(launchEntryObjectEntry1);

		Layout draftLayout = _layoutLocalService.getLayout(draftId);

		String name = RandomTestUtil.randomString();

		draftLayout.setName(name, LocaleUtil.getSiteDefault());

		_layoutLocalService.updateLayout(draftLayout);

		ObjectEntry launchSetObjectEntry2 = _addLaunchSetObjectEntry(
			TestPropsValues.getUserId());

		_updateObjectEntry(
			launchEntryObjectEntry1,
			HashMapBuilder.<String, Serializable>put(
				"r_launchSetToLaunchEntries_l_launchSetId",
				launchSetObjectEntry2.getObjectEntryId()
			).build());

		Assert.assertNull(_layoutLocalService.fetchLayout(draftId));

		draftLayout = _layoutLocalService.getLayout(
			_getDraftId(launchEntryObjectEntry1));

		Assert.assertEquals(
			launchSetObjectEntry2.getObjectEntryId(),
			draftLayout.getLaunchSetId());
		Assert.assertEquals(
			name, draftLayout.getName(LocaleUtil.getSiteDefault()));

		ObjectEntry launchEntryObjectEntry2 = _addObjectEntry(
			"LaunchEntry", TestPropsValues.getUserId(), values);

		draftLayout = _layoutLocalService.getLayout(
			_getDraftId(launchEntryObjectEntry2));

		Assert.assertEquals(
			launchSetObjectEntry1.getObjectEntryId(),
			draftLayout.getLaunchSetId());
	}

	private void _testContributeWithDraftId() throws Exception {
		ObjectEntry launchEntryObjectEntry1 = _addLaunchEntryObjectEntry();

		long draftId1 = _getDraftId(launchEntryObjectEntry1);

		ObjectEntry launchSetObjectEntry = _addLaunchSetObjectEntry(
			TestPropsValues.getUserId());

		ObjectEntry launchEntryObjectEntry2 = _addLaunchEntryObjectEntry(
			draftId1, _journalArticle, launchSetObjectEntry.getObjectEntryId(),
			TestPropsValues.getUserId());

		long draftId2 = _getDraftId(launchEntryObjectEntry2);

		Assert.assertNotEquals(draftId1, draftId2);
		Assert.assertNotNull(_fetchDraft(draftId2, _journalArticle));

		_updateObjectEntry(
			launchEntryObjectEntry2,
			HashMapBuilder.<String, Serializable>put(
				"draftId", draftId1
			).build());

		Assert.assertEquals(draftId2, _getDraftId(launchEntryObjectEntry2));

		_objectEntryLocalService.deleteObjectEntry(
			launchEntryObjectEntry2.getObjectEntryId());

		Assert.assertNotNull(_fetchDraft(draftId1, _journalArticle));
		Assert.assertNull(_fetchDraft(draftId2, _journalArticle));
	}

	private void _testContributeWithoutItemUpdatePermission() throws Exception {
		ObjectEntry launchSetObjectEntry = _addLaunchSetObjectEntry(
			_user.getUserId());

		_assertMustHavePermission(
			_journalArticle, launchSetObjectEntry.getObjectEntryId(),
			_journalArticle.getResourcePrimKey());
	}

	private void _testContributeWithoutLaunchSet() throws Exception {
		Assert.assertEquals(0, _getDraftId(_addLaunchEntryObjectEntry(0)));
	}

	private void _testContributeWithoutLaunchSetUpdatePermission()
		throws Exception {

		ObjectEntry launchSetObjectEntry = _addLaunchSetObjectEntry(
			TestPropsValues.getUserId());

		long launchSetId = launchSetObjectEntry.getObjectEntryId();

		_assertMustHavePermission(
			JournalTestUtil.addArticle(
				_user.getUserId(), _group.getGroupId(),
				JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID),
			launchSetId, launchSetId);
	}

	private void _updateObjectEntry(
			ObjectEntry objectEntry, Map<String, Serializable> values)
		throws Exception {

		_objectEntryLocalService.partialUpdateObjectEntry(
			TestPropsValues.getUserId(), objectEntry.getObjectEntryId(),
			objectEntry.getObjectEntryFolderId(), values,
			ServiceContextThreadLocal.getServiceContext());
	}

	private Group _group;
	private JournalArticle _journalArticle;

	@Inject
	private JournalArticleLocalService _journalArticleLocalService;

	@Inject
	private LaunchEntryManagerRegistry _launchEntryManagerRegistry;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

	private User _user;

}