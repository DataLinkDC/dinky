/*
 *
 *  Licensed to the Apache Software Foundation (ASF) under one or more
 *  contributor license agreements.  See the NOTICE file distributed with
 *  this work for additional information regarding copyright ownership.
 *  The ASF licenses this file to You under the Apache License, Version 2.0
 *  (the "License"); you may not use this file except in compliance with
 *  the License.  You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 *
 */

package org.dinky.controller;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.dinky.data.constant.PermissionConstants;
import org.dinky.data.dto.LdapImportUserDTO;
import org.dinky.data.dto.LoginDTO;
import org.dinky.data.enums.Status;
import org.dinky.data.enums.UserType;
import org.dinky.data.model.rbac.Tenant;
import org.dinky.data.model.rbac.User;
import org.dinky.data.model.rbac.UserTenant;
import org.dinky.data.result.Result;
import org.dinky.service.TenantService;
import org.dinky.service.UserService;
import org.dinky.service.UserTenantService;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.After;
import org.junit.Assert;
import org.junit.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import cn.dev33.satoken.SaManager;
import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.spring.SaTokenContextForSpring;
import cn.dev33.satoken.stp.StpInterface;
import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.lang.Dict;

/**
 * Tests that LDAP admin APIs and tenant user listing use the same function-level
 * checks as their sibling endpoints, and that import mapping keeps only the
 * accepted LDAP fields.
 */
public class LdapAndTenantUserApiPermissionTest {

    private static final int TENANT_ID = 2;
    private static final int TENANT_MANAGER_ID = 5;

    @Test
    public void ldapAdminEndpointsRequireLdapEditPermission() throws Exception {
        for (java.lang.reflect.Method method : new java.lang.reflect.Method[] {
            LdapController.class.getMethod("testConnection"),
            LdapController.class.getMethod("listUser"),
            LdapController.class.getMethod("importUsers", List.class),
            LdapController.class.getMethod("login", LoginDTO.class)
        }) {
            SaCheckPermission annotation = method.getAnnotation(SaCheckPermission.class);
            Assert.assertNotNull(method.getName(), annotation);
            Assert.assertTrue(
                    method.getName(),
                    Arrays.asList(annotation.value()).contains(PermissionConstants.SYSTEM_SETTING_GLOBAL_LDAP_EDIT));
        }
    }

    @Test
    public void getUserListByTenantIdRequiresAssignUserPermission() throws Exception {
        SaCheckPermission annotation = UserController.class
                .getMethod("getUserListByTenantId", Integer.class)
                .getAnnotation(SaCheckPermission.class);
        Assert.assertNotNull(annotation);
        Assert.assertTrue(Arrays.asList(annotation.value()).contains(PermissionConstants.AUTH_TENANT_ASSIGN_USER));
    }

    @After
    public void tearDown() {
        try {
            if (StpUtil.isLogin()) {
                StpUtil.logout();
            }
        } catch (Exception ignored) {
            // ignore
        }
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    public void getUserListByTenantIdDeniesTenantManagerNotBoundToTenant() {
        UserController controller = tenantUserController(Collections.emptyList());
        loginAsTenantManager(TENANT_MANAGER_ID);

        Result<Dict> result = controller.getUserListByTenantId(TENANT_ID);

        Assert.assertFalse(result.isSuccess());
        Assert.assertEquals(Status.USER_NOT_BINDING_TENANT.getMessage(), result.getMsg());
    }

    @Test
    public void getUserListByTenantIdAllowsUserBoundToTenant() {
        UserTenant binding = new UserTenant();
        binding.setUserId(TENANT_MANAGER_ID);
        binding.setTenantId(TENANT_ID);
        UserController controller = tenantUserController(Collections.singletonList(binding));
        loginAsTenantManager(TENANT_MANAGER_ID);

        Result<Dict> result = controller.getUserListByTenantId(TENANT_ID);

        Assert.assertTrue(result.isSuccess());
        Assert.assertNotNull(result.getData());
    }

    @Test
    public void getUserListByTenantIdAllowsSuperAdmin() {
        UserController controller = tenantUserController(Collections.emptyList());
        loginAsTenantManager(1);

        Result<Dict> result = controller.getUserListByTenantId(TENANT_ID);

        Assert.assertTrue(result.isSuccess());
        Assert.assertNotNull(result.getData());
    }

    private static UserController tenantUserController(List<UserTenant> bindings) {
        TenantService tenantService = mock(TenantService.class);
        UserService userService = mock(UserService.class);
        UserTenantService userTenantService = mock(UserTenantService.class);
        when(tenantService.getById(TENANT_ID)).thenReturn(new Tenant());
        when(userService.checkSuperAdmin(TENANT_MANAGER_ID)).thenReturn(false);
        when(userService.list()).thenReturn(Collections.emptyList());
        when(userService.getUserIdsByTenantId(TENANT_ID)).thenReturn(Collections.emptyList());
        when(userTenantService.getUserTenantByUserId(TENANT_MANAGER_ID)).thenReturn(bindings);
        return new UserController(userService, tenantService, userTenantService);
    }

    private static void loginAsTenantManager(int loginId) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/user/getUserListByTenantId");
        request.setServletPath("/api/user/getUserListByTenantId");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request, new MockHttpServletResponse()));
        SaManager.setSaTokenContext(new SaTokenContextForSpring());
        SaManager.setStpInterface(new StpInterface() {
            @Override
            public List<String> getPermissionList(Object loginId, String loginType) {
                return Collections.singletonList(PermissionConstants.AUTH_TENANT_ASSIGN_USER);
            }

            @Override
            public List<String> getRoleList(Object loginId, String loginType) {
                return Collections.emptyList();
            }
        });
        StpUtil.login(loginId);
    }

    @Test
    public void ldapImportUserDtoKeepsAcceptedFieldsOnly() {
        LdapImportUserDTO dto = new LdapImportUserDTO("ldap_user", "LDAP User");
        User user = dto.toUser();
        Assert.assertEquals("ldap_user", user.getUsername());
        Assert.assertEquals("LDAP User", user.getNickname());
        Assert.assertEquals(UserType.LDAP.getCode(), user.getUserType());
        Assert.assertTrue(user.getEnabled());
        Assert.assertFalse(user.getIsDelete());
        Assert.assertFalse(user.getSuperAdminFlag());
        Assert.assertNull(user.getId());
        Assert.assertNull(user.getPassword());
    }
}
