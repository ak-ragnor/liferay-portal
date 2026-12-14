/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.calendar.web.internal.upgrade.v1_1_3;

import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.ResourcePermission;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;

/**
 * @author Sai Tejesh
 */
public class SharedCalendarLayoutResourcePermissionUpgradeProcess
	extends UpgradeProcess {

	public SharedCalendarLayoutResourcePermissionUpgradeProcess(
		CompanyLocalService companyLocalService,
		GroupLocalService groupLocalService,
		LayoutLocalService layoutLocalService,
		ResourcePermissionLocalService resourcePermissionLocalService,
		RoleLocalService roleLocalService) {

		_companyLocalService = companyLocalService;
		_groupLocalService = groupLocalService;
		_layoutLocalService = layoutLocalService;
		_resourcePermissionLocalService = resourcePermissionLocalService;
		_roleLocalService = roleLocalService;
	}

	@Override
	protected void doUpgrade() throws Exception {
		_companyLocalService.forEachCompanyId(
			companyId -> {
				Group group = _groupLocalService.fetchFriendlyURLGroup(
					companyId, GroupConstants.CALENDAR_FRIENDLY_URL);

				if (group == null) {
					return;
				}

				Layout layout = _layoutLocalService.fetchLayoutByFriendlyURL(
					group.getGroupId(), false, "/shared");

				if (layout == null) {
					return;
				}

				Role guestRole = _roleLocalService.getRole(
					companyId, RoleConstants.GUEST);

				String primKey = String.valueOf(layout.getPlid());

				if (!_resourcePermissionLocalService.hasResourcePermission(
						companyId, Layout.class.getName(),
						ResourceConstants.SCOPE_INDIVIDUAL, primKey,
						guestRole.getRoleId(), ActionKeys.VIEW)) {

					return;
				}

				Role userRole = _roleLocalService.getRole(
					companyId, RoleConstants.USER);

				ResourcePermission resourcePermission =
					_resourcePermissionLocalService.fetchResourcePermission(
						companyId, Layout.class.getName(),
						ResourceConstants.SCOPE_INDIVIDUAL, primKey,
						userRole.getRoleId());

				if (resourcePermission == null) {
					_resourcePermissionLocalService.setResourcePermissions(
						companyId, Layout.class.getName(),
						ResourceConstants.SCOPE_INDIVIDUAL, primKey,
						userRole.getRoleId(), new String[] {ActionKeys.VIEW});
				}
				else {
					resourcePermission.addResourceAction(ActionKeys.VIEW);

					_resourcePermissionLocalService.updateResourcePermission(
						resourcePermission);
				}

				_resourcePermissionLocalService.removeResourcePermission(
					companyId, Layout.class.getName(),
					ResourceConstants.SCOPE_INDIVIDUAL, primKey,
					guestRole.getRoleId(), ActionKeys.VIEW);
			});
	}

	private final CompanyLocalService _companyLocalService;
	private final GroupLocalService _groupLocalService;
	private final LayoutLocalService _layoutLocalService;
	private final ResourcePermissionLocalService
		_resourcePermissionLocalService;
	private final RoleLocalService _roleLocalService;

}