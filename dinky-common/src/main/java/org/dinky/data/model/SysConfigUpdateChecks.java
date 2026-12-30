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

import org.dinky.data.constant.CommonConstant;
import org.dinky.data.constant.PermissionConstants;
import org.dinky.data.enums.Status;
import org.dinky.data.exception.BusException;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import cn.hutool.core.util.StrUtil;

/**
 * Shared checks for system configuration updates.
 */
public final class SysConfigUpdateChecks {

    private static final Map<String, String> GROUP_EDIT_PERMISSIONS = buildGroupEditPermissions();

    private static final Set<String> EXPRESSION_VARIABLE_ALLOWLIST = Collections.unmodifiableSet(
            new LinkedHashSet<>(Arrays.asList(CommonConstant.DEFAULT_EXPRESSION_VARIABLES.split(","))));

    private SysConfigUpdateChecks() {}

    private static Map<String, String> buildGroupEditPermissions() {
        Map<String, String> groupPermissions = new HashMap<>();
        groupPermissions.put("env", PermissionConstants.SYSTEM_SETTING_GLOBAL_DINKY_EDIT);
        groupPermissions.put("flink", PermissionConstants.SYSTEM_SETTING_GLOBAL_FLINK_EDIT);
        groupPermissions.put("maven", PermissionConstants.SYSTEM_SETTING_GLOBAL_MAVEN_EDIT);
        groupPermissions.put("dolphinscheduler", PermissionConstants.SYSTEM_SETTING_GLOBAL_DS_EDIT);
        groupPermissions.put("ldap", PermissionConstants.SYSTEM_SETTING_GLOBAL_LDAP_EDIT);
        groupPermissions.put("metrics", PermissionConstants.SYSTEM_SETTING_GLOBAL_METRICS_EDIT);
        groupPermissions.put("resource", PermissionConstants.SYSTEM_SETTING_GLOBAL_RESOURCE_EDIT);
        groupPermissions.put("approval", PermissionConstants.SYSTEM_SETTING_GLOBAL_APPROVAL_EDIT);
        return Collections.unmodifiableMap(groupPermissions);
    }

    /**
     * Resolve the edit permission required to change the given configuration key.
     *
     * @param key configuration key such as {@code sys.env.settings.dinkyToken}
     * @return the matching edit permission, or {@code null} when the key has no updatable group
     */
    public static String resolveEditPermission(String key) {
        String group = configGroupOf(key);
        if (group == null) {
            return null;
        }
        return GROUP_EDIT_PERMISSIONS.get(group);
    }

    /**
     * Return the configuration group segment used by the settings overview, or {@code null}.
     */
    public static String configGroupOf(String key) {
        if (StrUtil.isBlank(key)) {
            return null;
        }
        List<String> parts = StrUtil.split(key, '.');
        if (parts.size() < 2 || StrUtil.isBlank(parts.get(1))) {
            return null;
        }
        return parts.get(1);
    }

    /**
     * Refuse resetting the initialization flag after the system has already been initialized.
     */
    public static void validateInitializationFlagUpdate(String key, String value, Boolean currentlyFirst) {
        if (!Status.SYS_GLOBAL_IS_FIRST.getKey().equals(key)) {
            return;
        }
        boolean requestedFirst = Boolean.parseBoolean(value);
        if (requestedFirst && Boolean.FALSE.equals(currentlyFirst)) {
            throw BusException.of("System initialization flag cannot be reset after initialization");
        }
    }

    /**
     * Ensure every expression-variable class is in the built-in allowlist.
     */
    public static void validateExpressionVariableClasses(String variables) {
        for (String className : splitClassNames(variables)) {
            if (!EXPRESSION_VARIABLE_ALLOWLIST.contains(className)) {
                throw BusException.of("Unsupported expression variable class: " + className);
            }
        }
    }

    /**
     * Keep only allowlisted expression-variable class names.
     */
    public static List<String> filterAllowedExpressionVariableClasses(String variables) {
        List<String> allowed = new ArrayList<>();
        for (String className : splitClassNames(variables)) {
            if (EXPRESSION_VARIABLE_ALLOWLIST.contains(className)) {
                allowed.add(className);
            }
        }
        return allowed;
    }

    public static Set<String> expressionVariableAllowlist() {
        return EXPRESSION_VARIABLE_ALLOWLIST;
    }

    private static List<String> splitClassNames(String variables) {
        if (StrUtil.isBlank(variables)) {
            return Collections.emptyList();
        }
        List<String> classNames = new ArrayList<>();
        for (String part : variables.split(",")) {
            String className = part.trim();
            if (!className.isEmpty()) {
                classNames.add(className);
            }
        }
        return classNames;
    }
}
