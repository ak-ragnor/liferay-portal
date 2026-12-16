/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.launch.internal.object.entry.contributor;

import com.liferay.launch.entry.manager.LaunchEntryManager;
import com.liferay.launch.entry.manager.LaunchEntryManagerRegistry;
import com.liferay.launch.internal.set.util.LaunchSetUtil;
import com.liferay.launch.internal.util.LaunchUtil;
import com.liferay.object.entry.ObjectEntryContext;
import com.liferay.object.entry.contributor.ObjectEntryValuesContributor;
import com.liferay.object.scope.ObjectDefinitionScoped;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryService;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.exception.SystemException;
import com.liferay.portal.kernel.security.auth.GuestOrUserUtil;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.Validator;

import java.io.Serializable;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Alejandro Tardín
 */
@Component(service = ObjectEntryValuesContributor.class)
public class LaunchEntryObjectEntryValuesContributor
	implements ObjectDefinitionScoped, ObjectEntryValuesContributor {

	@Override
	public void contribute(ObjectEntryContext objectEntryContext) {
		Map<String, Serializable> originalValues =
			objectEntryContext.getOriginalValues();
		Map<String, Serializable> values = objectEntryContext.getValues();

		Map<String, Serializable> mergedValues =
			HashMapBuilder.<String, Serializable>putAll(
				originalValues
			).putAll(
				values
			).build();

		boolean resetDraft = false;

		if (values.containsKey("draftId") &&
			(MapUtil.getLong(values, "draftId") == 0)) {

			resetDraft = true;
		}

		try {
			_checkPermissions(mergedValues, originalValues, resetDraft);

			values.put(
				"draftId",
				_getOrAddDraftId(
					mergedValues, objectEntryContext, originalValues,
					resetDraft));
		}
		catch (PortalException portalException) {
			throw new SystemException(portalException);
		}
	}

	@Override
	public List<String> getAllowedObjectDefinitionNames() {
		return Collections.singletonList("LaunchEntry");
	}

	private long _addDraft(
			String baseVersionKey, long classPK,
			LaunchEntryManager launchEntryManager, long launchSetId,
			ObjectEntryContext objectEntryContext)
		throws PortalException {

		ServiceContext serviceContext =
			ServiceContextThreadLocal.getServiceContext();

		if (serviceContext == null) {
			serviceContext = new ServiceContext();
		}
		else {
			serviceContext = (ServiceContext)serviceContext.clone();
		}

		serviceContext.setScopeGroupId(objectEntryContext.getGroupId());
		serviceContext.setUserId(objectEntryContext.getUserId());

		ServiceContextThreadLocal.pushServiceContext(serviceContext);

		try {
			LaunchEntryManager.Draft draft = launchEntryManager.addDraft(
				classPK, launchSetId, baseVersionKey);

			return draft.getDraftId();
		}
		finally {
			ServiceContextThreadLocal.popServiceContext();
		}
	}

	private void _checkPermissions(
			Map<String, Serializable> mergedValues,
			Map<String, Serializable> originalValues, boolean resetDraft)
		throws PortalException {

		boolean launchSetChanged = LaunchUtil.isLaunchSetChanged(
			originalValues, mergedValues);
		long launchSetId = MapUtil.getLong(
			mergedValues, "r_launchSetToLaunchEntries_l_launchSetId");

		if (launchSetChanged && (launchSetId > 0)) {
			_objectEntryService.checkModelResourcePermission(
				LaunchSetUtil.getLaunchSetObjectEntry(launchSetId),
				ActionKeys.UPDATE);
		}

		LaunchEntryManager launchEntryManager =
			_launchEntryManagerRegistry.getLaunchEntryManager(
				MapUtil.getString(mergedValues, "className"));

		if (launchEntryManager == null) {
			return;
		}

		if (LaunchUtil.isItemChanged(originalValues, mergedValues) ||
			((launchSetChanged || resetDraft) &&
			 _isDraftRequired(mergedValues))) {

			launchEntryManager.checkPermission(
				GuestOrUserUtil.getPermissionChecker(),
				MapUtil.getLong(mergedValues, "classPK"), ActionKeys.UPDATE);
		}
	}

	private long _getOrAddDraftId(
			Map<String, Serializable> mergedValues,
			ObjectEntryContext objectEntryContext,
			Map<String, Serializable> originalValues, boolean resetDraft)
		throws PortalException {

		boolean itemChanged = LaunchUtil.isItemChanged(
			originalValues, mergedValues);
		long originalDraftId = MapUtil.getLong(originalValues, "draftId");

		if (!itemChanged && !resetDraft &&
			!LaunchUtil.isLaunchSetChanged(originalValues, mergedValues)) {

			return originalDraftId;
		}

		String className = MapUtil.getString(mergedValues, "className");

		LaunchEntryManager launchEntryManager =
			_launchEntryManagerRegistry.getLaunchEntryManager(className);

		if (launchEntryManager == null) {
			if (itemChanged) {
				return 0;
			}

			return originalDraftId;
		}

		long classPK = MapUtil.getLong(mergedValues, "classPK");
		long launchSetId = MapUtil.getLong(
			mergedValues, "r_launchSetToLaunchEntries_l_launchSetId");

		if (!_isDraftRequired(mergedValues) ||
			LaunchUtil.hasDuplicateLaunchEntry(
				className, classPK, launchSetId,
				_objectDefinitionLocalService.getObjectDefinition(
					objectEntryContext.getObjectDefinitionId()),
				objectEntryContext.getObjectEntryId())) {

			return 0;
		}

		if (!itemChanged && !resetDraft && (originalDraftId != 0)) {
			LaunchEntryManager.Draft draft = launchEntryManager.moveDraft(
				classPK, originalDraftId, launchSetId);

			if (draft != null) {
				return draft.getDraftId();
			}
		}

		return _addDraft(
			MapUtil.getString(mergedValues, "baseVersionKey"), classPK,
			launchEntryManager, launchSetId, objectEntryContext);
	}

	private boolean _isDraftRequired(Map<String, Serializable> values) {
		long launchSetId = MapUtil.getLong(
			values, "r_launchSetToLaunchEntries_l_launchSetId");

		if ((launchSetId > 0) &&
			Validator.isNotNull(MapUtil.getString(values, "baseVersionKey")) &&
			Validator.isNull(MapUtil.getString(values, "versionKey"))) {

			return true;
		}

		return false;
	}

	@Reference
	private LaunchEntryManagerRegistry _launchEntryManagerRegistry;

	@Reference
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Reference
	private ObjectEntryService _objectEntryService;

}