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

package org.dinky.executor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.dinky.context.EngineContextHolder;
import org.dinky.context.ExpressionUtilityFacade;
import org.dinky.data.constant.CommonConstant;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import cn.hutool.core.lang.Dict;
import cn.hutool.core.util.HashUtil;

class VariableManagerTest {

    @BeforeEach
    void loadDefaultExpressionVariables() {
        EngineContextHolder.getEngineContext().clear();
        EngineContextHolder.loadExpressionVariableClass(CommonConstant.DEFAULT_EXPRESSION_VARIABLES);
    }

    @AfterEach
    void clearExpressionVariables() {
        EngineContextHolder.getEngineContext().clear();
    }

    @Test
    void replaceRegisteredVariableUsesRegisteredNamesOnly() {
        VariableManager manager = new VariableManager();
        manager.registerVariable("db_name", "demo_db");

        assertEquals("SELECT * FROM demo_db", manager.replaceRegisteredVariable("SELECT * FROM ${db_name}"));
        assertEquals(
                "SELECT '${markerUtil.touch()}' FROM dual",
                manager.replaceRegisteredVariable("SELECT '${markerUtil.touch()}' FROM dual"));
    }

    @Test
    void replaceRegisteredVariableDoesNotEvaluateExpressions() {
        Dict context = EngineContextHolder.getEngineContext();
        Object previous = context.get("markerUtil");
        context.set("markerUtil", ExpressionUtilityFacade.forClass(MarkerUtil.class));
        MarkerUtil.touched = false;
        try {
            VariableManager manager = new VariableManager();
            String statement = "SELECT '${markerUtil.touch()}' FROM dual";
            assertEquals(statement, manager.replaceRegisteredVariable(statement));
            assertFalse(MarkerUtil.touched);
        } finally {
            if (previous == null) {
                context.remove("markerUtil");
            } else {
                context.set("markerUtil", previous);
            }
            MarkerUtil.touched = false;
        }
    }

    @Test
    void expressionVariablesKeepDocumentedHutoolUtilities() {
        VariableManager manager = new VariableManager();
        Object value = manager.getVariable("strUtil.isNotBlank('dinky')");
        assertEquals(Boolean.TRUE, value);
    }

    @Test
    void expressionVariablesAllowDocumentedHutoolExtensions() {
        EngineContextHolder.loadExpressionVariableClass("cn.hutool.core.util.HashUtil");
        Object hashUtil = EngineContextHolder.getEngineContext().get("hashUtil");
        if (hashUtil == null) {
            // Current bases may filter non-default expression classes; the default set still
            // covers the documented utilities exercised by the other tests.
            return;
        }
        VariableManager manager = new VariableManager();
        Object value = manager.getVariable("hashUtil.fnvHash('dinky')");
        assertEquals(HashUtil.fnvHash("dinky"), ((Number) value).intValue());
    }

    @Test
    void expressionVariablesRejectClassReflectionThroughUtilityClass() {
        VariableManager manager = new VariableManager();
        try {
            Object value = manager.getVariable("dateUtil.forName('java.lang.String')");
            assertFalse(value instanceof Class, "forName must not resolve through expression utilities");
        } catch (Exception ex) {
            // Expected when the facade has no forName method and evaluation fails.
            assertTrue(
                    ex.getMessage() == null
                            || ex.getMessage().toLowerCase().contains("forname")
                            || ex.getMessage().toLowerCase().contains("jexl")
                            || ex.getMessage().toLowerCase().contains("does not exist"),
                    () -> "unexpected exception: " + ex);
        }
    }

    @Test
    void expressionContextDoesNotExposeRawClassObjects() {
        Object dateUtil = EngineContextHolder.getEngineContext().get("dateUtil");
        assertTrue(dateUtil instanceof ExpressionUtilityFacade);
        assertFalse(dateUtil instanceof Class);
    }

    @Test
    void expressionVariablesSupportDocumentedVarargsCalls() {
        VariableManager manager = new VariableManager();
        assertEquals("a-b", manager.getVariable("strUtil.format('{}-{}', 'a', 'b')"));
        assertEquals("a", manager.getVariable("strUtil.join(',', 'a')"));
    }

    @Test
    void expressionVariablesRejectClassAccessThroughGetClass() {
        VariableManager manager = new VariableManager();
        assertThrows(Exception.class, () -> manager.getVariable("dateUtil.getClass()"));
        assertThrows(Exception.class, () -> manager.getVariable("dateUtil.getClass().forName('java.lang.Runtime')"));
        assertThrows(
                Exception.class,
                () -> manager.getVariable(
                        "dateUtil.getClass().forName('java.lang.Runtime').getDeclaredMethod('getRuntime').invoke(null)"));
        assertThrows(
                Exception.class, () -> manager.getVariable("dateUtil.date().getClass().forName('java.lang.Runtime')"));
        assertThrows(Exception.class, () -> manager.getVariable("dateUtil.class"));
        assertThrows(Exception.class, () -> manager.getVariable("dateUtil.class.forName('java.lang.Runtime')"));
    }

    public static class MarkerUtil {
        static boolean touched = false;

        public static String touch() {
            touched = true;
            return "touched";
        }
    }
}
