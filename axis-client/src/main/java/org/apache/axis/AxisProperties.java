/*
 * Copyright 2001-2004 The Apache Software Foundation.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 */
package org.apache.axis;

import java.util.Enumeration;
import java.util.Iterator;
import java.util.Map;
import java.util.Properties;

/**
 * Configuration properties for Axis.
 * Classpath/reflection-based SPI instantiation has been removed.
 */
public class AxisProperties {
    private static final Properties properties = new Properties();
    private static final Properties defaultProperties = new Properties();

    public static String getProperty(String propertyName) {
        String value = properties.getProperty(propertyName);
        if (value == null) {
            value = System.getProperty(propertyName);
        }
        if (value == null) {
            value = defaultProperties.getProperty(propertyName);
        }
        return value;
    }

    public static String getProperty(String propertyName, String defaultValue) {
        String value = getProperty(propertyName);
        return value == null ? defaultValue : value;
    }

    public static synchronized void setProperty(String propertyName,
                                                 String value) {
        setProperty(propertyName, value, false);
    }

    public static synchronized void setProperty(String propertyName,
                                                 String value,
                                                 boolean isDefault) {
        Properties target = isDefault ? defaultProperties : properties;
        if (value == null) {
            target.remove(propertyName);
        } else {
            target.setProperty(propertyName, value);
        }
    }

    public static synchronized void setProperties(Map newProperties) {
        setProperties(newProperties, false);
    }

    public static synchronized void setProperties(Map newProperties,
                                                   boolean isDefault) {
        Properties target = isDefault ? defaultProperties : properties;
        Iterator entries = newProperties.entrySet().iterator();
        while (entries.hasNext()) {
            Map.Entry entry = (Map.Entry) entries.next();
            if (entry.getValue() != null) {
                target.setProperty(String.valueOf(entry.getKey()),
                                   String.valueOf(entry.getValue()));
            }
        }
    }

    public static synchronized Enumeration propertyNames() {
        return getProperties().propertyNames();
    }

    public static synchronized Properties getProperties() {
        Properties result = new Properties();
        result.putAll(System.getProperties());
        result.putAll(defaultProperties);
        result.putAll(properties);
        return result;
    }
}