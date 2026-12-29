/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.journal.internal.upgrade.v7_0_1;

import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.jdbc.AutoBatchPreparedStatementUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.PortletKeys;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.kernel.util.UnicodePropertiesBuilder;
import com.liferay.portal.kernel.util.Validator;

import java.sql.PreparedStatement;
import java.sql.ResultSet;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * @author Mariano Álvaro Sáiz
 */
public class JournalArticleExternalReferenceCodeUpgradeProcess
	extends UpgradeProcess {

	@Override
	protected void doUpgrade() throws Exception {
		Map<String, Map<String, String>> externalReferenceCodesMap =
			new HashMap<>();
		Map<Long, String> uuids = new HashMap<>();

		try (PreparedStatement preparedStatement = connection.prepareStatement(
				StringBundler.concat(
					"select Group_.companyId, Group_.externalReferenceCode, ",
					"Group_.groupId from Group_ left join Group_ ParentGroup ",
					"on ParentGroup.groupId = Group_.parentGroupId and ",
					"Group_.classNameId = ? where ",
					"Group_.remoteStagingGroupCount > 0 or ",
					"Group_.typeSettings like '%stagedRemotely=true%' or ",
					"ParentGroup.remoteStagingGroupCount > 0 or ",
					"ParentGroup.typeSettings like '%stagedRemotely=true%'"))) {

			preparedStatement.setLong(
				1, PortalUtil.getClassNameId(Layout.class));

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				while (resultSet.next()) {
					long groupId = resultSet.getLong("groupId");

					Map<String, String> externalReferenceCodes =
						_getExternalReferenceCodes(groupId, uuids);

					if (externalReferenceCodes.isEmpty()) {
						continue;
					}

					externalReferenceCodesMap.put(
						String.valueOf(groupId), externalReferenceCodes);
					externalReferenceCodesMap.put(
						_getKey(
							resultSet.getLong("companyId"),
							resultSet.getString("externalReferenceCode")),
						externalReferenceCodes);
				}
			}
		}

		if (externalReferenceCodesMap.isEmpty()) {
			return;
		}

		_upgradePortletPreferenceValues(externalReferenceCodesMap);
		_upgradeSiteNavigationMenuItems(externalReferenceCodesMap);

		_upgradeJournalArticles(uuids);
	}

	private void _addBatch(Object[] values, PreparedStatement preparedStatement)
		throws Exception {

		if (values[0] == null) {
			return;
		}

		preparedStatement.setString(1, (String)values[0]);
		preparedStatement.setLong(2, (Long)values[1]);
		preparedStatement.setLong(3, (Long)values[2]);

		preparedStatement.addBatch();
	}

	private Set<String> _getArticleIds(long groupId) throws Exception {
		Set<String> articleIds = new HashSet<>();

		try (PreparedStatement preparedStatement = connection.prepareStatement(
				"select distinct articleId from JournalArticleResource where " +
					"groupId = ?")) {

			preparedStatement.setLong(1, groupId);

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				while (resultSet.next()) {
					articleIds.add(resultSet.getString("articleId"));
				}
			}
		}

		return articleIds;
	}

	private Map<String, String> _getExternalReferenceCodes(
			long groupId, Map<Long, String> uuids)
		throws Exception {

		Map<String, String> externalReferenceCodes = new HashMap<>();

		try (PreparedStatement preparedStatement = connection.prepareStatement(
				StringBundler.concat(
					"select JournalArticle.externalReferenceCode, ",
					"JournalArticle.resourcePrimKey, ",
					"JournalArticleResource.uuid_ from JournalArticle inner ",
					"join JournalArticleResource on ",
					"JournalArticleResource.resourcePrimKey = ",
					"JournalArticle.resourcePrimKey and ",
					"JournalArticleResource.groupId = JournalArticle.groupId ",
					"and JournalArticleResource.articleId = ",
					"JournalArticle.articleId where JournalArticle.groupId = ",
					"? order by JournalArticle.version"))) {

			preparedStatement.setLong(1, groupId);

			Set<String> articleIds = _getArticleIds(groupId);

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				while (resultSet.next()) {
					String externalReferenceCode = resultSet.getString(
						"externalReferenceCode");
					String uuid = resultSet.getString("uuid_");

					if (Validator.isNull(uuid) ||
						(!articleIds.contains(externalReferenceCode) &&
						 !Validator.isDigit(externalReferenceCode))) {

						continue;
					}

					String previousUuid = externalReferenceCodes.put(
						externalReferenceCode, uuid);

					if ((previousUuid != null) && !previousUuid.equals(uuid) &&
						_log.isWarnEnabled()) {

						_log.warn(
							StringBundler.concat(
								"Several articles in group ", groupId,
								" have the external reference code ",
								externalReferenceCode));
					}

					uuids.put(resultSet.getLong("resourcePrimKey"), uuid);
				}
			}
		}

		return externalReferenceCodes;
	}

	private String _getKey(long companyId, String groupExternalReferenceCode) {
		return companyId + StringPool.POUND + groupExternalReferenceCode;
	}

	private String _getNewExternalReferenceCode(
		long companyId, String externalReferenceCode,
		Map<String, Map<String, String>> externalReferenceCodesMap,
		String groupExternalReferenceCode, long groupId) {

		Map<String, String> externalReferenceCodes =
			externalReferenceCodesMap.get(
				Validator.isNotNull(groupExternalReferenceCode) ?
					_getKey(companyId, groupExternalReferenceCode) :
						String.valueOf(groupId));

		if (externalReferenceCodes == null) {
			return null;
		}

		return externalReferenceCodes.get(externalReferenceCode);
	}

	private void _upgradeJournalArticles(Map<Long, String> uuids)
		throws Exception {

		try (PreparedStatement preparedStatement =
				AutoBatchPreparedStatementUtil.autoBatch(
					connection,
					StringBundler.concat(
						"update JournalArticle set externalReferenceCode = ? ",
						"where resourcePrimKey = ? and exists (select 1 from ",
						"JournalArticleResource where ",
						"JournalArticleResource.resourcePrimKey = ",
						"JournalArticle.resourcePrimKey and ",
						"JournalArticleResource.groupId = ",
						"JournalArticle.groupId and ",
						"JournalArticleResource.articleId = ",
						"JournalArticle.articleId)"))) {

			for (Map.Entry<Long, String> entry : uuids.entrySet()) {
				preparedStatement.setString(1, entry.getValue());
				preparedStatement.setLong(2, entry.getKey());

				preparedStatement.addBatch();
			}

			preparedStatement.executeBatch();
		}
	}

	private void _upgradePortletPreferenceValues(
			Map<String, Map<String, String>> externalReferenceCodesMap)
		throws Exception {

		processConcurrently(
			StringBundler.concat(
				"select PortletPreferenceValue1.companyId, ",
				"PortletPreferenceValue1.ctCollectionId, ",
				"PortletPreferenceValue1.portletPreferenceValueId, ",
				"PortletPreferenceValue1.smallValue as externalReferenceCode, ",
				"COALESCE(Group_.groupId, ScopeGroup.groupId, Layout.groupId, ",
				"LayoutRevision.groupId, PortletItem.groupId, ",
				"PortletPreferences.ownerId) as groupId from ",
				"PortletPreferenceValue PortletPreferenceValue1 inner join ",
				"PortletPreferences on ",
				"PortletPreferences.portletPreferencesId = ",
				"PortletPreferenceValue1.portletPreferencesId left join ",
				"PortletPreferenceValue PortletPreferenceValue2 on ",
				"PortletPreferenceValue2.portletPreferencesId = ",
				"PortletPreferenceValue1.portletPreferencesId and ",
				"PortletPreferenceValue2.name = 'groupExternalReferenceCode' ",
				"left join PortletPreferenceValue PortletPreferenceValue3 on ",
				"PortletPreferenceValue3.portletPreferencesId = ",
				"PortletPreferenceValue1.portletPreferencesId and ",
				"PortletPreferenceValue3.name = 'lfrScopeLayoutUuid' left ",
				"join PortletPreferenceValue PortletPreferenceValue4 on ",
				"PortletPreferenceValue4.portletPreferencesId = ",
				"PortletPreferenceValue1.portletPreferencesId and ",
				"PortletPreferenceValue4.name = 'lfrScopeType' left join ",
				"Group_ on Group_.companyId = ",
				"PortletPreferenceValue1.companyId and ",
				"Group_.externalReferenceCode = ",
				"PortletPreferenceValue2.smallValue left join Layout on ",
				"Layout.plid = PortletPreferences.plid left join ",
				"LayoutRevision on LayoutRevision.layoutRevisionId = ",
				"PortletPreferences.plid left join PortletItem on ",
				"PortletItem.portletItemId = PortletPreferences.ownerId and ",
				"PortletPreferences.ownerType = ",
				PortletKeys.PREFS_OWNER_TYPE_ARCHIVED,
				" left join Layout ScopeLayout on ScopeLayout.groupId = ",
				"COALESCE(Layout.groupId, LayoutRevision.groupId) and ",
				"ScopeLayout.privateLayout = COALESCE(Layout.privateLayout, ",
				"LayoutRevision.privateLayout) and ScopeLayout.uuid_ = ",
				"PortletPreferenceValue3.smallValue left join Group_ ",
				"ScopeGroup on ScopeGroup.classNameId = ",
				PortalUtil.getClassNameId(Layout.class),
				" and ScopeGroup.classPK = ScopeLayout.plid where ",
				"PortletPreferenceValue1.name = ",
				"'articleExternalReferenceCode' and (Group_.groupId is not ",
				"null or PortletPreferenceValue4.smallValue is null or ",
				"PortletPreferenceValue4.smallValue != 'company')"),
			"update PortletPreferenceValue set smallValue = ? where " +
				"ctCollectionId = ? and portletPreferenceValueId = ?",
			resultSet -> new Object[] {
				_getNewExternalReferenceCode(
					resultSet.getLong("companyId"),
					resultSet.getString("externalReferenceCode"),
					externalReferenceCodesMap, null,
					resultSet.getLong("groupId")),
				resultSet.getLong("ctCollectionId"),
				resultSet.getLong("portletPreferenceValueId")
			},
			this::_addBatch, null);
	}

	private void _upgradeSiteNavigationMenuItems(
			Map<String, Map<String, String>> externalReferenceCodesMap)
		throws Exception {

		if (!hasTable("SiteNavigationMenuItem")) {
			return;
		}

		processConcurrently(
			StringBundler.concat(
				"select companyId, ctCollectionId, groupId, ",
				"siteNavigationMenuItemId, typeSettings from ",
				"SiteNavigationMenuItem where type_ = ",
				"'com.liferay.journal.model.JournalArticle'"),
			"update SiteNavigationMenuItem set typeSettings = ? where " +
				"ctCollectionId = ? and siteNavigationMenuItemId = ?",
			resultSet -> {
				UnicodeProperties unicodeProperties =
					UnicodePropertiesBuilder.fastLoad(
						resultSet.getString("typeSettings")
					).build();

				String typeSettings = null;

				String externalReferenceCode = _getNewExternalReferenceCode(
					resultSet.getLong("companyId"),
					unicodeProperties.get("externalReferenceCode"),
					externalReferenceCodesMap,
					unicodeProperties.get("scopeExternalReferenceCode"),
					resultSet.getLong("groupId"));

				if (externalReferenceCode != null) {
					unicodeProperties.put(
						"externalReferenceCode", externalReferenceCode);

					typeSettings = unicodeProperties.toString();
				}

				return new Object[] {
					typeSettings, resultSet.getLong("ctCollectionId"),
					resultSet.getLong("siteNavigationMenuItemId")
				};
			},
			this::_addBatch, null);
	}

	private static final Log _log = LogFactoryUtil.getLog(
		JournalArticleExternalReferenceCodeUpgradeProcess.class);

}