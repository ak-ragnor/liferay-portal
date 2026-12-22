/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.journal.internal.upgrade.v4_1_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.journal.constants.JournalFolderConstants;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.dao.db.DB;
import com.liferay.portal.kernel.dao.db.DBInspector;
import com.liferay.portal.kernel.dao.db.DBManagerUtil;
import com.liferay.portal.kernel.dao.db.IndexMetadata;
import com.liferay.portal.kernel.dao.jdbc.DataAccess;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.upgrade.registry.UpgradeStepRegistrator;
import com.liferay.portal.upgrade.test.util.UpgradeTestUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import java.util.List;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Akhash Ramprakash
 */
@RunWith(Arquillian.class)
public class JournalArticleExternalReferenceCodeUpgradeProcessTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	@TestInfo("LPD-123236")
	public void testUpgrade() throws Exception {
		Group group = GroupTestUtil.addGroup();

		JournalArticle journalArticle1 = JournalTestUtil.addArticle(
			group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		JournalArticle journalArticle2 = JournalTestUtil.updateArticle(
			journalArticle1);

		JournalArticle journalArticle3 = JournalTestUtil.addArticle(
			group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);
		JournalArticle journalArticle4 = JournalTestUtil.addArticle(
			group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		_updateResourcePrimKey(journalArticle3, RandomTestUtil.nextLong());
		_updateResourcePrimKey(
			journalArticle4, journalArticle1.getResourcePrimKey());

		try (Connection connection = DataAccess.getConnection()) {
			DB db = DBManagerUtil.getDB();

			List<IndexMetadata> indexMetadatas = db.dropIndexes(
				connection, "JournalArticle", "externalReferenceCode");

			db.alterColumnName(
				connection, "JournalArticle", "externalReferenceCode",
				"tempExternalReferenceCode VARCHAR(75) null");

			try {
				_runUpgrade();

				String articleResourceUuid =
					journalArticle1.getArticleResourceUuid();

				Assert.assertEquals(
					articleResourceUuid,
					_getExternalReferenceCode(connection, journalArticle1));
				Assert.assertEquals(
					articleResourceUuid,
					_getExternalReferenceCode(connection, journalArticle2));

				Assert.assertEquals(
					journalArticle3.getArticleId(),
					_getExternalReferenceCode(connection, journalArticle3));
				Assert.assertEquals(
					journalArticle4.getArticleId(),
					_getExternalReferenceCode(connection, journalArticle4));
			}
			finally {
				DBInspector dbInspector = new DBInspector(connection);

				if (dbInspector.hasColumn(
						"JournalArticle", "externalReferenceCode")) {

					db.alterTableDropColumn(
						connection, "JournalArticle", "externalReferenceCode");
				}

				db.alterColumnName(
					connection, "JournalArticle", "tempExternalReferenceCode",
					"externalReferenceCode VARCHAR(75) null");

				db.addIndexes(connection, indexMetadatas);

				_updateResourcePrimKey(
					journalArticle3, journalArticle3.getResourcePrimKey());
				_updateResourcePrimKey(
					journalArticle4, journalArticle4.getResourcePrimKey());
			}
		}
	}

	private String _getExternalReferenceCode(
			Connection connection, JournalArticle journalArticle)
		throws Exception {

		try (PreparedStatement preparedStatement = connection.prepareStatement(
				"select externalReferenceCode from JournalArticle where id_ " +
					"= ?")) {

			preparedStatement.setLong(1, journalArticle.getId());

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				Assert.assertTrue(resultSet.next());

				return resultSet.getString("externalReferenceCode");
			}
		}
	}

	private void _runUpgrade() throws Exception {
		UpgradeProcess upgradeProcess = UpgradeTestUtil.getUpgradeStep(
			_upgradeStepRegistrator,
			"com.liferay.journal.internal.upgrade.v4_1_0." +
				"JournalArticleExternalReferenceCodeUpgradeProcess");

		upgradeProcess.upgrade();
	}

	private void _updateResourcePrimKey(
			JournalArticle journalArticle, long resourcePrimKey)
		throws Exception {

		DB db = DBManagerUtil.getDB();

		db.runSQL(
			StringBundler.concat(
				"update JournalArticle set resourcePrimKey = ", resourcePrimKey,
				" where id_ = ", journalArticle.getId()));
	}

	@Inject(
		filter = "(&(component.name=com.liferay.journal.internal.upgrade.registry.JournalServiceUpgradeStepRegistrator))"
	)
	private UpgradeStepRegistrator _upgradeStepRegistrator;

}