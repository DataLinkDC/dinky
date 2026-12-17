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

import org.junit.Assert;
import org.junit.Test;

import cn.hutool.core.util.DesensitizedUtil;

/**
 * Tests SystemConfiguration detection of masked secret submissions.
 */
public class SystemConfigurationDesensitizedSubmissionTest {

    @Test
    public void dinkyTokenMaskIsDetectedAndRealValueIsNot() {
        SystemConfiguration configuration = SystemConfiguration.getInstances();
        Configuration<String> dinkyToken = configuration.getDinkyToken();
        String original = dinkyToken.getValue();
        String sample = "efda1551-7958-4e0f-80a8-dfd107df3e38";
        try {
            dinkyToken.setValue(sample);
            String masked = DesensitizedUtil.password(sample);
            Assert.assertTrue(configuration.isDesensitizedSubmission(dinkyToken.getKey(), masked));
            Assert.assertFalse(configuration.isDesensitizedSubmission(dinkyToken.getKey(), sample));
            Assert.assertFalse(configuration.isDesensitizedSubmission(dinkyToken.getKey(), "replacement-token"));
        } finally {
            dinkyToken.setValue(original);
        }
    }
}
