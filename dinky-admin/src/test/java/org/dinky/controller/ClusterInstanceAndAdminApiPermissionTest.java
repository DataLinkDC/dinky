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

import org.dinky.data.constant.BaseConstant;
import org.dinky.data.constant.PermissionConstants;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.junit.Assert;
import org.junit.Test;

import com.fasterxml.jackson.databind.JsonNode;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.annotation.SaIgnore;
import cn.dev33.satoken.annotation.SaMode;
import cn.dev33.satoken.util.SaFoxUtil;
import cn.hutool.core.lang.Dict;

/**
 * Tests that cluster instance, system configuration, token, and system file APIs
 * use the same function-level permission checks as their sibling endpoints.
 */
public class ClusterInstanceAndAdminApiPermissionTest {

    @Test
    public void clusterInstanceListEndpointsRequireListPermission() throws Exception {
        for (java.lang.reflect.Method method : new java.lang.reflect.Method[] {
            ClusterInstanceController.class.getMethod("listClusterInstance", String.class, boolean.class),
            ClusterInstanceController.class.getMethod("listEnabledAllClusterInstance"),
            ClusterInstanceController.class.getMethod("listSessionEnable")
        }) {
            SaCheckPermission annotation = method.getAnnotation(SaCheckPermission.class);
            Assert.assertNotNull(method.getName(), annotation);
            Assert.assertTrue(
                    method.getName(),
                    Arrays.asList(annotation.value()).contains(PermissionConstants.REGISTRATION_CLUSTER_INSTANCE_LIST));
        }
    }

    @Test
    public void modifyConfigRequiresSettingsEditPermission() throws Exception {
        SaCheckPermission annotation =
                SysConfigController.class.getMethod("modifyConfig", Dict.class).getAnnotation(SaCheckPermission.class);
        Assert.assertNotNull(annotation);
        Set<String> values = new HashSet<>(Arrays.asList(annotation.value()));
        Assert.assertTrue(values.contains(PermissionConstants.SYSTEM_SETTING_GLOBAL_DINKY_EDIT));
        Assert.assertTrue(values.contains(PermissionConstants.SYSTEM_SETTING_GLOBAL_FLINK_EDIT));
        Assert.assertTrue(values.contains(PermissionConstants.SYSTEM_SETTING_GLOBAL_MAVEN_EDIT));
        Assert.assertTrue(values.contains(PermissionConstants.SYSTEM_SETTING_GLOBAL_DS_EDIT));
        Assert.assertTrue(values.contains(PermissionConstants.SYSTEM_SETTING_GLOBAL_LDAP_EDIT));
        Assert.assertTrue(values.contains(PermissionConstants.SYSTEM_SETTING_GLOBAL_METRICS_EDIT));
        Assert.assertTrue(values.contains(PermissionConstants.SYSTEM_SETTING_GLOBAL_RESOURCE_EDIT));

        Assert.assertTrue(values.contains(PermissionConstants.SYSTEM_SETTING_GLOBAL_APPROVAL_EDIT));
        Assert.assertEquals(SaMode.OR, annotation.mode());
    }

    @Test
    public void getNeededCfgAndSetInitConfigRemainIgnored() throws Exception {
        Assert.assertNotNull(SysConfigController.class.getMethod("getNeededCfg").getAnnotation(SaIgnore.class));
        Assert.assertNotNull(
                SysConfigController.class.getMethod("setInitConfig", Map.class).getAnnotation(SaIgnore.class));
    }

    @Test
    public void tokenListRequiresTokenMenuPermission() throws Exception {
        SaCheckPermission annotation =
                TokenController.class.getMethod("listToken", JsonNode.class).getAnnotation(SaCheckPermission.class);
        Assert.assertNotNull(annotation);
        Assert.assertTrue(Arrays.asList(annotation.value()).contains(PermissionConstants.AUTH_TOKEN_LIST));
        Assert.assertEquals("auth:token:list", PermissionConstants.AUTH_TOKEN_LIST);
        // Admin is granted *:*:*; Sa-Token vagueMatch requires the permission to contain two colons.
        Assert.assertTrue(SaFoxUtil.vagueMatch(BaseConstant.ALL_PERMISSION, PermissionConstants.AUTH_TOKEN_LIST));
        Assert.assertFalse(SaFoxUtil.vagueMatch(BaseConstant.ALL_PERMISSION, "auth:token"));
    }

    @Test
    public void readFileRequiresLogListPermission() throws Exception {
        SaCheckPermission annotation =
                SystemController.class.getMethod("readFile", String.class).getAnnotation(SaCheckPermission.class);
        Assert.assertNotNull(annotation);
        Assert.assertTrue(Arrays.asList(annotation.value()).contains(PermissionConstants.SYSTEM_SETTING_INFO_LOG_LIST));
    }
}
