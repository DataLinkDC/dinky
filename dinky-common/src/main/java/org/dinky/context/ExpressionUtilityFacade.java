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

package org.dinky.context;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Exposes only public static methods of a utility class to expression evaluation.
 * The facade is a map of method name to callable so expressions keep the
 * {@code util.method(...)} form without placing raw {@link Class} objects in the
 * expression context.
 */
public final class ExpressionUtilityFacade extends ConcurrentHashMap<String, Object> {

    private static final long serialVersionUID = 1L;

    private ExpressionUtilityFacade() {}

    public static ExpressionUtilityFacade forClass(Class<?> type) {
        ExpressionUtilityFacade facade = new ExpressionUtilityFacade();
        if (type == null) {
            return facade;
        }
        ConcurrentHashMap<String, List<Method>> overloads = new ConcurrentHashMap<>();
        for (Method method : type.getMethods()) {
            if (!Modifier.isStatic(method.getModifiers())
                    || !Modifier.isPublic(method.getModifiers())
                    || method.getDeclaringClass() == Object.class) {
                continue;
            }
            overloads
                    .computeIfAbsent(method.getName(), key -> new ArrayList<>())
                    .add(method);
        }
        for (java.util.Map.Entry<String, List<Method>> entry : overloads.entrySet()) {
            facade.put(entry.getKey(), new StaticMethodFunction(entry.getValue()));
        }
        return facade;
    }

    /**
     * Callable wrapper used by JEXL when resolving {@code facade.method(args)}.
     */
    public static final class StaticMethodFunction {
        private final List<Method> methods;

        private StaticMethodFunction(List<Method> methods) {
            this.methods = methods;
        }

        public Object call(Object... args) throws Exception {
            Object[] callArgs = args == null ? new Object[0] : args;
            Method matched = null;
            for (Method method : methods) {
                if (isCompatible(method, callArgs)) {
                    matched = method;
                    break;
                }
            }
            if (matched == null) {
                throw new IllegalArgumentException(
                        "no matching static method for arguments, candidates=" + methods.size());
            }
            return matched.invoke(null, callArgs);
        }
    }

    private static boolean isCompatible(Method method, Object[] args) {
        Class<?>[] parameterTypes = method.getParameterTypes();
        if (parameterTypes.length != args.length) {
            return false;
        }
        for (int i = 0; i < parameterTypes.length; i++) {
            Object arg = args[i];
            Class<?> parameterType = parameterTypes[i];
            if (arg == null) {
                if (parameterType.isPrimitive()) {
                    return false;
                }
                continue;
            }
            Class<?> argType = arg.getClass();
            if (parameterType.isPrimitive()) {
                if (!matchesPrimitive(parameterType, argType)) {
                    return false;
                }
            } else if (!parameterType.isAssignableFrom(argType)) {
                // Allow common JEXL number widening into String-accepting methods only when exact
                // reference types match through assignability above.
                return false;
            }
        }
        return true;
    }

    private static boolean matchesPrimitive(Class<?> primitive, Class<?> argType) {
        if (primitive == int.class) {
            return argType == Integer.class || Number.class.isAssignableFrom(argType);
        }
        if (primitive == long.class) {
            return argType == Long.class || Number.class.isAssignableFrom(argType);
        }
        if (primitive == double.class) {
            return argType == Double.class || Number.class.isAssignableFrom(argType);
        }
        if (primitive == float.class) {
            return argType == Float.class || Number.class.isAssignableFrom(argType);
        }
        if (primitive == boolean.class) {
            return argType == Boolean.class;
        }
        if (primitive == short.class) {
            return argType == Short.class || Number.class.isAssignableFrom(argType);
        }
        if (primitive == byte.class) {
            return argType == Byte.class || Number.class.isAssignableFrom(argType);
        }
        if (primitive == char.class) {
            return argType == Character.class;
        }
        return false;
    }
}
