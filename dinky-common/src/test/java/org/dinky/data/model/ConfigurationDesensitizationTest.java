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
 * Tests that desensitized configuration values can be detected so masked placeholders
 * are not persisted over real secrets.
 */
public class ConfigurationDesensitizationTest {

    private static final String SAMPLE_TOKEN = "efda1551-7958-4e0f-80a8-dfd107df3e38";

    @Test
    public void matchesDesensitizedDisplayWhenCandidateEqualsMaskedValue() {
        Configuration<String> configuration = Configuration.key("sys.env.settings.dinkyToken")
                .stringType()
                .defaultValue(SAMPLE_TOKEN)
                .desensitizedHandler(DesensitizedUtil::password);
        configuration.setValue(SAMPLE_TOKEN);

        String masked = DesensitizedUtil.password(SAMPLE_TOKEN);
        Assert.assertEquals("************************************", masked);
        Assert.assertTrue(configuration.matchesDesensitizedDisplay(masked));
        Assert.assertTrue(
                configuration.matchesDesensitizedDisplay(configuration.show().getValue()));
    }

    @Test
    public void doesNotMatchRealOrDifferentSecret() {
        Configuration<String> configuration = Configuration.key("sys.env.settings.dinkyToken")
                .stringType()
                .defaultValue(SAMPLE_TOKEN)
                .desensitizedHandler(DesensitizedUtil::password);
        configuration.setValue(SAMPLE_TOKEN);

        Assert.assertFalse(configuration.matchesDesensitizedDisplay(SAMPLE_TOKEN));
        Assert.assertFalse(configuration.matchesDesensitizedDisplay("new-token-value"));
        Assert.assertFalse(configuration.matchesDesensitizedDisplay(null));
        Assert.assertFalse(configuration.matchesDesensitizedDisplay("***"));
    }

    @Test
    public void withoutDesensitizedHandlerNeverMatches() {
        Configuration<String> configuration =
                Configuration.key("sys.env.settings.pythonHome").stringType().defaultValue("python3");
        configuration.setValue("python3");
        Assert.assertFalse(configuration.matchesDesensitizedDisplay("python3"));
        Assert.assertFalse(configuration.matchesDesensitizedDisplay("***"));
    }
}
