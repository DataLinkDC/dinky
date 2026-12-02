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

package org.dinky.utils;

import org.dinky.data.exception.BusException;

import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Accepts only well-defined JDBC addresses for drivers that Dinky already supports, and
 * rejects unaccepted JDBC connection parameters.
 */
public final class JdbcAddress {

    public static final String NOT_WELL_DEFINED_MESSAGE = "JDBC address is not well-defined";

    public static final String CONNECTION_PARAMETER_NOT_ACCEPTED_MESSAGE = "JDBC connection parameter is not accepted";

    /**
     * Supported JDBC prefixes, longest first so the first match is the most specific.
     */
    private static final String[] SUPPORTED_PREFIXES = {
        "jdbc:postgresql:",
        "jdbc:sqlserver:",
        "jdbc:clickhouse:",
        "jdbc:greenplum:",
        "jdbc:phoenix:",
        "jdbc:oracle:",
        "jdbc:pivotal:",
        "jdbc:presto:",
        "jdbc:mysql:",
        "jdbc:hive2:"
    };

    /**
     * Connection parameter names that are not accepted on a data source JDBC URL.
     * Comparison is case-insensitive.
     */
    private static final Set<String> UNACCEPTED_PARAMETERS;

    static {
        Set<String> names = new HashSet<>();
        names.add("allowloadlocalinfile");
        names.add("allowloadlocalinfileinpath");
        names.add("allowurlinlocalinfile");
        names.add("autodeserialize");
        names.add("statementinterceptors");
        names.add("exceptioninterceptors");
        names.add("queryinterceptors");
        names.add("connectionlifecycleinterceptors");
        names.add("propertiestransform");
        names.add("socketfactory");
        names.add("socketfactoryarg");
        names.add("sslsocketfactory");
        names.add("sslfactory");
        names.add("sslfactoryarg");
        names.add("sslhostnameverifier");
        names.add("sslpasswordcallback");
        names.add("clientinfoprovider");
        names.add("authenticationplugins");
        names.add("disabledauthenticationplugins");
        names.add("useconfigs");
        names.add("socksproxyhost");
        names.add("socksproxyport");
        names.add("accesstokencallbackclassname");
        UNACCEPTED_PARAMETERS = Collections.unmodifiableSet(names);
    }

    private JdbcAddress() {}

    /**
     * Whether {@code address} is a well-defined JDBC URL for a supported driver, without
     * unaccepted connection parameters.
     */
    public static boolean isWellDefined(String address) {
        return hasSupportedAddress(address) && findUnacceptedParameter(address) == null;
    }

    /**
     * Reject blank, malformed, or unexpected-scheme JDBC addresses, and unaccepted connection
     * parameters.
     */
    public static void requireWellDefined(String address) {
        if (!hasSupportedAddress(address)) {
            throw new BusException(NOT_WELL_DEFINED_MESSAGE);
        }
        String parameter = findUnacceptedParameter(address);
        if (parameter != null) {
            throw new BusException(CONNECTION_PARAMETER_NOT_ACCEPTED_MESSAGE + ": " + parameter);
        }
    }

    /**
     * When a connect config carries a JDBC {@code url}, require that it is well-defined.
     *
     * @return {@code true} if a {@code url} was present and accepted
     */
    public static boolean requireWellDefinedUrlIfPresent(Map<String, ?> connectConfig) {
        if (connectConfig == null || !connectConfig.containsKey("url")) {
            return false;
        }
        Object url = connectConfig.get("url");
        requireWellDefined(url == null ? null : String.valueOf(url));
        return true;
    }

    private static boolean hasSupportedAddress(String address) {
        if (address == null) {
            return false;
        }
        String trimmed = address.trim();
        if (trimmed.isEmpty()) {
            return false;
        }
        String lower = trimmed.toLowerCase(Locale.ROOT);
        for (String prefix : SUPPORTED_PREFIXES) {
            if (lower.startsWith(prefix)) {
                return hasDefinedTarget(prefix, trimmed.substring(prefix.length()));
            }
        }
        return false;
    }

    private static String findUnacceptedParameter(String address) {
        for (String name : parameterNames(address)) {
            if (UNACCEPTED_PARAMETERS.contains(name.toLowerCase(Locale.ROOT))) {
                return name;
            }
        }
        return null;
    }

    private static List<String> parameterNames(String address) {
        List<String> names = new ArrayList<>();
        String trimmed = address.trim();
        int query = trimmed.indexOf('?');
        if (query >= 0) {
            addParameterNames(trimmed.substring(query + 1), names);
            addSemicolonParameterNames(trimmed.substring(0, query), names);
        } else {
            addSemicolonParameterNames(trimmed, names);
        }
        return names;
    }

    private static void addSemicolonParameterNames(String value, List<String> names) {
        int semicolon = value.indexOf(';');
        if (semicolon >= 0) {
            addParameterNames(value.substring(semicolon + 1), names);
        }
    }

    private static void addParameterNames(String segment, List<String> names) {
        for (String part : segment.split("[&;]")) {
            if (part.isEmpty()) {
                continue;
            }
            int equals = part.indexOf('=');
            String rawName = equals < 0 ? part : part.substring(0, equals);
            String name = decodeParameterName(rawName);
            if (!name.isEmpty()) {
                names.add(name);
            }
        }
    }

    private static String decodeParameterName(String raw) {
        String current = raw.replace('+', ' ').trim();
        try {
            return URLDecoder.decode(current, "UTF-8").trim();
        } catch (IllegalArgumentException | UnsupportedEncodingException ex) {
            return current;
        }
    }

    private static boolean hasDefinedTarget(String prefix, String rest) {
        if (rest.isEmpty()) {
            return false;
        }
        if ("jdbc:oracle:".equals(prefix)) {
            int at = rest.indexOf('@');
            if (at < 1) {
                return false;
            }
            return hasHostToken(stripLeadingSlashes(rest.substring(at + 1)));
        }
        if ("jdbc:phoenix:".equals(prefix)) {
            return hasHostToken(stripLeadingSlashes(rest));
        }
        int slashSlash = rest.indexOf("//");
        if (slashSlash < 0) {
            return false;
        }
        String before = rest.substring(0, slashSlash);
        if (!before.isEmpty() && !before.matches("[A-Za-z0-9._-]+:")) {
            return false;
        }
        return hasHostToken(rest.substring(slashSlash + 2));
    }

    private static String stripLeadingSlashes(String value) {
        int index = 0;
        while (index < value.length() && value.charAt(index) == '/') {
            index++;
        }
        return value.substring(index);
    }

    private static boolean hasHostToken(String target) {
        if (target == null || target.isEmpty()) {
            return false;
        }
        if (target.charAt(0) == '[') {
            int close = target.indexOf(']');
            return close > 1;
        }
        char first = target.charAt(0);
        if (!Character.isLetterOrDigit(first) && first != '_') {
            return false;
        }
        int end = 0;
        while (end < target.length()) {
            char current = target.charAt(end);
            if (current == '/' || current == '?' || current == ';' || current == ':') {
                break;
            }
            end++;
        }
        return end > 0;
    }
}
