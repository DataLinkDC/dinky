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

import org.dinky.data.constant.PermissionConstants;
import org.dinky.data.dto.LdapImportUserDTO;
import org.dinky.data.dto.LoginDTO;
import org.dinky.data.enums.UserType;
import org.dinky.data.model.rbac.User;

import java.util.Arrays;
import java.util.List;

import org.junit.Assert;
import org.junit.Test;

import cn.dev33.satoken.annotation.SaCheckPermission;

/**
 * Tests that LDAP admin APIs and tenant user listing use the same function-level
 * checks as their sibling endpoints, and that import mapping keeps only the
 * accepted LDAP fields.
 */
public class LdapAndTenantUserApiPermissionTest {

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
                    Arrays.asList(annotation.value())
                            .contains(PermissionConstants.SYSTEM_SETTING_GLOBAL_LDAP_EDIT));
        }
    }

    @Test
    public void getUserListByTenantIdRequiresAssignUserPermission() throws Exception {
        SaCheckPermission annotation = UserController.class
                .getMethod("getUserListByTenantId", Integer.class)
                .getAnnotation(SaCheckPermission.class);
        Assert.assertNotNull(annotation);
        Assert.assertTrue(
                Arrays.asList(annotation.value()).contains(PermissionConstants.AUTH_TENANT_ASSIGN_USER));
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
