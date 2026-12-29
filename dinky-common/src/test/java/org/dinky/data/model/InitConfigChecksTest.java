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

import org.junit.Assert;
import org.junit.Test;

/**
 * Tests for {@link InitConfigChecks}.
 */
public class InitConfigChecksTest {

    @Test
    public void allowlistContainsWelcomeSetupKeysOnly() {
        Assert.assertTrue(InitConfigChecks.isAllowedInitKey(Status.SYS_ENV_SETTINGS_DINKYADDR.getKey()));
        Assert.assertTrue(
                InitConfigChecks.isAllowedInitKey(Status.SYS_ENV_SETTINGS_TASK_OWNER_LOCK_STRATEGY.getKey()));
        Assert.assertTrue(InitConfigChecks.isAllowedInitKey(Status.SYS_FLINK_SETTINGS_JOBIDWAIT.getKey()));
        Assert.assertTrue(
                InitConfigChecks.isAllowedInitKey(Status.SYS_FLINK_SETTINGS_USE_FLINK_HISTORY_SERVER.getKey()));
        Assert.assertTrue(
                InitConfigChecks.isAllowedInitKey(Status.SYS_FLINK_SETTINGS_FLINK_HISTORY_SERVER_PORT.getKey()));

        Assert.assertFalse(InitConfigChecks.isAllowedInitKey(Status.SYS_GLOBAL_IS_FIRST.getKey()));
        Assert.assertFalse(InitConfigChecks.isAllowedInitKey(Status.SYS_ENV_SETTINGS_EXPRESSION_VARIABLE.getKey()));
        Assert.assertFalse(InitConfigChecks.isAllowedInitKey("password"));
        Assert.assertFalse(InitConfigChecks.isAllowedInitKey(null));
        Assert.assertTrue(InitConfigChecks.isPasswordParam("password"));
        Assert.assertFalse(InitConfigChecks.isPasswordParam(Status.SYS_ENV_SETTINGS_DINKYADDR.getKey()));
    }
}
