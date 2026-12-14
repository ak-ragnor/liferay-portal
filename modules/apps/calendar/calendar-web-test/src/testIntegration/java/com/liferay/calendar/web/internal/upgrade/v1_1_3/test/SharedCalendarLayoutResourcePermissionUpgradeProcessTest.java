/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.calendar.web.internal.upgrade.v1_1_3.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.kernel.cache.MultiVMPool;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.test.util.CompanyTestUtil;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.upgrade.registry.UpgradeStepRegistrator;
import com.liferay.portal.upgrade.test.util.UpgradeTestUtil;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TestRule;
import org.junit.runner.RunWith;

/**
 * @author Sai Tejesh
 */
@RunWith(Arquillian.class)
public class SharedCalendarLayoutResourcePermissionUpgradeProcessTest {

	@ClassRule
	@Rule
	public static final TestRule testRule = new LiferayIntegrationTestRule();

	@Test
	public void testUpgrade() throws Exception {
		Company company = CompanyTestUtil.addCompany();

		Group group = _groupLocalService.getFriendlyURLGroup(
			company.getCompanyId(), GroupConstants.CALENDAR_FRIENDLY_URL);

		Layout layout = _layoutLocalService.getFriendlyURLLayout(
			group.getGroupId(), false, "/shared");

		Role guestRole = _roleLocalService.getRole(
			company.getCompanyId(), RoleConstants.GUEST);
		Role userRole = _roleLocalService.getRole(
			company.getCompanyId(), RoleConstants.USER);

		_setResourcePermissions(
			new String[0], guestRole, layout, new String[0], userRole);

		_upgrade();

		Assert.assertFalse(
			_hasResourcePermission(layout, guestRole, ActionKeys.VIEW));
		Assert.assertFalse(
			_hasResourcePermission(layout, userRole, ActionKeys.VIEW));

		_setResourcePermissions(
			new String[] {ActionKeys.VIEW}, guestRole, layout, new String[0],
			userRole);

		_resourcePermissionLocalService.deleteResourcePermission(
			_resourcePermissionLocalService.fetchResourcePermission(
				company.getCompanyId(), Layout.class.getName(),
				ResourceConstants.SCOPE_INDIVIDUAL,
				String.valueOf(layout.getPlid()), userRole.getRoleId()));

		_upgrade();

		Assert.assertFalse(
			_hasResourcePermission(layout, guestRole, ActionKeys.VIEW));
		Assert.assertTrue(
			_hasResourcePermission(layout, userRole, ActionKeys.VIEW));

		_setResourcePermissions(
			new String[] {ActionKeys.VIEW}, guestRole, layout,
			new String[] {ActionKeys.UPDATE}, userRole);

		_upgrade();

		Assert.assertFalse(
			_hasResourcePermission(layout, guestRole, ActionKeys.VIEW));
		Assert.assertTrue(
			_hasResourcePermission(layout, userRole, ActionKeys.VIEW));
		Assert.assertTrue(
			_hasResourcePermission(layout, userRole, ActionKeys.UPDATE));
	}

	private boolean _hasResourcePermission(
			Layout layout, Role role, String actionId)
		throws Exception {

		return _resourcePermissionLocalService.hasResourcePermission(
			layout.getCompanyId(), Layout.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(layout.getPlid()), role.getRoleId(), actionId);
	}

	private void _setResourcePermissions(
			String[] guestActionIds, Role guestRole, Layout layout,
			String[] userActionIds, Role userRole)
		throws Exception {

		_resourcePermissionLocalService.setResourcePermissions(
			layout.getCompanyId(), Layout.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(layout.getPlid()),
			HashMapBuilder.put(
				guestRole.getRoleId(), guestActionIds
			).put(
				userRole.getRoleId(), userActionIds
			).build());
	}

	private void _upgrade() throws Exception {
		UpgradeProcess upgradeProcess = UpgradeTestUtil.getUpgradeStep(
			_upgradeStepRegistrator,
			"com.liferay.calendar.web.internal.upgrade.v1_1_3." +
				"SharedCalendarLayoutResourcePermissionUpgradeProcess");

		upgradeProcess.upgrade();

		_multiVMPool.clear();
	}

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject
	private MultiVMPool _multiVMPool;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject(
		filter = "(&(component.name=com.liferay.calendar.web.internal.upgrade.registry.CalendarWebUpgradeStepRegistrator))"
	)
	private UpgradeStepRegistrator _upgradeStepRegistrator;

}