/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.launch.internal.util;

import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntryTable;
import com.liferay.object.service.ObjectEntryLocalServiceUtil;
import com.liferay.object.service.ObjectFieldLocalServiceUtil;
import com.liferay.petra.sql.dsl.Column;
import com.liferay.petra.sql.dsl.expression.Predicate;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.service.GroupLocalServiceUtil;
import com.liferay.portal.kernel.util.MapUtil;

import java.io.Serializable;

import java.util.Map;
import java.util.Objects;

/**
 * @author Carlos Correa
 */
public class LaunchUtil {

	public static Predicate getEqualsPredicate(
		String fieldName, long objectDefinitionId, Object value) {

		Column<?, Object> column =
			(Column<?, Object>)ObjectFieldLocalServiceUtil.getColumn(
				objectDefinitionId, fieldName);

		return column.eq(value);
	}

	public static boolean hasDuplicateLaunchEntry(
			String className, long classPK, long launchSetId,
			ObjectDefinition objectDefinition, long objectEntryId)
		throws PortalException {

		long objectDefinitionId = objectDefinition.getObjectDefinitionId();

		Predicate predicate = ObjectEntryTable.INSTANCE.objectEntryId.neq(
			objectEntryId);

		predicate = predicate.and(
			getEqualsPredicate("className", objectDefinitionId, className));
		predicate = predicate.and(
			getEqualsPredicate("classPK", objectDefinitionId, classPK));
		predicate = predicate.and(
			getEqualsPredicate(
				"r_launchSetToLaunchEntries_l_launchSetId", objectDefinitionId,
				launchSetId));

		Group companyGroup = GroupLocalServiceUtil.getCompanyGroup(
			objectDefinition.getCompanyId());

		long objectEntriesCount =
			ObjectEntryLocalServiceUtil.getObjectEntriesCount(
				companyGroup.getGroupId(), null, objectDefinition, predicate);

		if (objectEntriesCount > 0) {
			return true;
		}

		return false;
	}

	public static boolean isItemChanged(
		Map<String, Serializable> originalValues,
		Map<String, Serializable> values) {

		if ((MapUtil.getLong(originalValues, "classPK") != MapUtil.getLong(
				values, "classPK")) ||
			!Objects.equals(
				MapUtil.getString(originalValues, "className"),
				MapUtil.getString(values, "className"))) {

			return true;
		}

		return false;
	}

	public static boolean isLaunchSetChanged(
		Map<String, Serializable> originalValues,
		Map<String, Serializable> values) {

		long launchSetId = MapUtil.getLong(
			values, "r_launchSetToLaunchEntries_l_launchSetId");

		if (launchSetId != MapUtil.getLong(
				originalValues, "r_launchSetToLaunchEntries_l_launchSetId")) {

			return true;
		}

		return false;
	}

}