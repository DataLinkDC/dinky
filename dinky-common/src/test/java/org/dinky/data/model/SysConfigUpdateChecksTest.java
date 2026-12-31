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

package org.dinky.data.model;

import org.dinky.context.EngineContextHolder;
import org.dinky.data.constant.CommonConstant;
import org.dinky.data.constant.PermissionConstants;
import org.dinky.data.enums.Status;
import org.dinky.data.exception.BusException;

import java.util.List;

import org.junit.Assert;
import org.junit.Test;

import cn.hutool.core.lang.Dict;

/**
 * Tests system configuration update grouping, initialization-flag and expression-variable checks.
 */
public class SysConfigUpdateChecksTest {

    @Test
    public void resolveEditPermissionMapsKnownGroups() {
        Assert.assertEquals(
                PermissionConstants.SYSTEM_SETTING_GLOBAL_DINKY_EDIT,
                SysConfigUpdateChecks.resolveEditPermission("sys.env.settings.dinkyToken"));
        Assert.assertEquals(
                PermissionConstants.SYSTEM_SETTING_GLOBAL_FLINK_EDIT,
                SysConfigUpdateChecks.resolveEditPermission("sys.flink.settings.useRestAPI"));
        Assert.assertEquals(
                PermissionConstants.SYSTEM_SETTING_GLOBAL_MAVEN_EDIT,
                SysConfigUpdateChecks.resolveEditPermission("sys.maven.settings.settingsFilePath"));
        Assert.assertEquals(
                PermissionConstants.SYSTEM_SETTING_GLOBAL_DS_EDIT,
                SysConfigUpdateChecks.resolveEditPermission("sys.dolphinscheduler.settings.enable"));
        Assert.assertEquals(
                PermissionConstants.SYSTEM_SETTING_GLOBAL_LDAP_EDIT,
                SysConfigUpdateChecks.resolveEditPermission("sys.ldap.settings.url"));
        Assert.assertEquals(
                PermissionConstants.SYSTEM_SETTING_GLOBAL_METRICS_EDIT,
                SysConfigUpdateChecks.resolveEditPermission("sys.metrics.settings.sys.enable"));
        Assert.assertEquals(
                PermissionConstants.SYSTEM_SETTING_GLOBAL_RESOURCE_EDIT,
                SysConfigUpdateChecks.resolveEditPermission("sys.resource.settings.base.upload.base.path"));
        Assert.assertEquals(
                PermissionConstants.SYSTEM_SETTING_GLOBAL_APPROVAL_EDIT,
                SysConfigUpdateChecks.resolveEditPermission("sys.approval.settings.enableTaskSubmitReview"));
    }

    @Test
    public void resolveEditPermissionRejectsInitializationAndUnknownGroups() {
        Assert.assertNull(SysConfigUpdateChecks.resolveEditPermission(Status.SYS_GLOBAL_IS_FIRST.getKey()));
        Assert.assertNull(SysConfigUpdateChecks.resolveEditPermission("sys.unknown.settings.demo"));
        Assert.assertNull(SysConfigUpdateChecks.resolveEditPermission(""));
        Assert.assertNull(SysConfigUpdateChecks.resolveEditPermission(null));
    }

    @Test
    public void initializationFlagCannotBeResetAfterInitialization() {
        SysConfigUpdateChecks.validateInitializationFlagUpdate(Status.SYS_GLOBAL_IS_FIRST.getKey(), "false", false);
        SysConfigUpdateChecks.validateInitializationFlagUpdate(Status.SYS_GLOBAL_IS_FIRST.getKey(), "true", true);
        try {
            SysConfigUpdateChecks.validateInitializationFlagUpdate(Status.SYS_GLOBAL_IS_FIRST.getKey(), "true", false);
            Assert.fail("expected BusException");
        } catch (BusException ex) {
            Assert.assertTrue(ex.getMessage().contains("initialization flag"));
        }
        SysConfigUpdateChecks.validateInitializationFlagUpdate("sys.env.settings.dinkyToken", "true", false);
    }

    @Test
    public void expressionVariableAllowlistAcceptsDefaultsAndRejectsOthers() {
        SysConfigUpdateChecks.validateExpressionVariableClasses(CommonConstant.DEFAULT_EXPRESSION_VARIABLES);
        try {
            SysConfigUpdateChecks.validateExpressionVariableClasses(
                    CommonConstant.DEFAULT_EXPRESSION_VARIABLES + ",java.lang.Runtime");
            Assert.fail("expected BusException");
        } catch (BusException ex) {
            Assert.assertTrue(ex.getMessage().contains("java.lang.Runtime"));
        }
        List<String> filtered = SysConfigUpdateChecks.filterAllowedExpressionVariableClasses(
                "cn.hutool.core.date.DateUtil,java.lang.Runtime");
        Assert.assertEquals(1, filtered.size());
        Assert.assertEquals("cn.hutool.core.date.DateUtil", filtered.get(0));
    }

    @Test
    public void expressionVariableLoaderSkipsClassesOutsideAllowlist() {
        Dict context = EngineContextHolder.getEngineContext();
        context.clear();
        EngineContextHolder.loadExpressionVariableClass("cn.hutool.core.util.IdUtil,java.lang.Runtime");
        Assert.assertTrue(context.containsKey("idUtil"));
        Assert.assertFalse(context.containsKey("runtime"));
        Assert.assertTrue(context.get("idUtil") instanceof org.dinky.context.ExpressionUtilityFacade);
        Assert.assertFalse(context.get("idUtil") instanceof Class);
    }
}
