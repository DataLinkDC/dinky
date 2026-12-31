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

import org.dinky.data.enums.Status;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Helpers for first-time initialization configuration updates.
 */
public final class InitConfigChecks {

    public static final String PASSWORD_PARAM = "password";

    private static final Set<String> ALLOWED_INIT_KEYS = Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList(
            Status.SYS_ENV_SETTINGS_DINKYADDR.getKey(),
            Status.SYS_ENV_SETTINGS_TASK_OWNER_LOCK_STRATEGY.getKey(),
            Status.SYS_FLINK_SETTINGS_JOBIDWAIT.getKey(),
            Status.SYS_FLINK_SETTINGS_USE_FLINK_HISTORY_SERVER.getKey(),
            Status.SYS_FLINK_SETTINGS_FLINK_HISTORY_SERVER_PORT.getKey())));

    private InitConfigChecks() {}

    public static Set<String> allowedInitKeys() {
        return ALLOWED_INIT_KEYS;
    }

    public static boolean isAllowedInitKey(String key) {
        return key != null && ALLOWED_INIT_KEYS.contains(key);
    }

    public static boolean isPasswordParam(String key) {
        return PASSWORD_PARAM.equals(key);
    }
}
