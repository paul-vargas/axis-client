/*
 * Copyright 2001-2004 The Apache Software Foundation.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 */
package org.apache.axis;

import org.apache.axis.components.logger.LogFactory;
import org.apache.axis.utils.ClassUtils;
import org.apache.axis.utils.Messages;
import org.slf4j.Logger;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.security.AccessController;
import java.security.PrivilegedAction;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * Configuration properties and direct implementation defaults for Axis.
 */
public class AxisProperties {
    protected static Logger log =
        LogFactory.getLog(AxisProperties.class.getName());

    private static final Properties properties = new Properties();
    private static final Properties defaultProperties = new Properties();
    private static final Map overrideProperties = new HashMap();
    private static final Map classDefaults = new HashMap();

    public static synchronized void setClassOverrideProperty(
            Class clazz, String propertyName) {
        overrideProperties.put(clazz.getName(), propertyName);
    }

    public static synchronized void setClassDefault(
            Class clazz, String defaultName) {
        classDefaults.put(clazz.getName(),
                          Collections.singletonList(defaultName));
    }

    public static synchronized void setClassDefaults(
            Class clazz, String[] defaultNames) {
        List names = new ArrayList();
        for (int i = 0; i < defaultNames.length; i++) {
            names.add(defaultNames[i]);
        }
        classDefaults.put(clazz.getName(), names);
    }

    public static Object newInstance(Class spiClass) {
        return newInstance(spiClass, null, null);
    }

    public static Object newInstance(final Class spiClass,
                                     final Class constructorParamTypes[],
                                     final Object constructorParams[]) {
        return AccessController.doPrivileged(new PrivilegedAction() {
            public Object run() {
                List classNames = getClassNames(spiClass);
                for (int i = 0; i < classNames.size(); i++) {
                    try {
                        Class implementation =
                                ClassUtils.forName((String) classNames.get(i));
                        if (!spiClass.isAssignableFrom(implementation)) {
                            continue;
                        }
                        return createInstance(implementation,
                                              constructorParamTypes,
                                              constructorParams);
                    } catch (InvocationTargetException e) {
                        Throwable target = e.getTargetException();
                        if (!(target instanceof NoClassDefFoundError)) {
                            log.warn(Messages.getMessage("exception00"), e);
                        } else {
                            log.debug(Messages.getMessage("exception00"), e);
                        }
                    } catch (Exception e) {
                        log.debug(Messages.getMessage("exception00"), e);
                    }
                }
                return null;
            }
        });
    }

    public static Object newInstance(Class spiClass, Class defaultClass) {
        return newInstance(spiClass, defaultClass == null
                ? null : new String[] { defaultClass.getName() });
    }

    private static Object newInstance(Class spiClass, String[] defaults) {
        String propertyName = getOverrideProperty(spiClass);
        String override = propertyName == null ? null : getProperty(propertyName);
        if (override == null) {
            override = getProperty(spiClass.getName());
        }

        List names = new ArrayList();
        if (override != null && override.length() > 0) {
            names.add(override);
        }
        if (defaults != null) {
            for (int i = 0; i < defaults.length; i++) {
                names.add(defaults[i]);
            }
        }

        for (int i = 0; i < names.size(); i++) {
            try {
                Class implementation =
                        ClassUtils.forName((String) names.get(i));
                if (spiClass.isAssignableFrom(implementation)) {
                    return implementation.newInstance();
                }
            } catch (Throwable e) {
                log.debug(Messages.getMessage("exception00"), e);
            }
        }
        return null;
    }

    private static synchronized List getClassNames(Class spiClass) {
        List names = new ArrayList();
        String propertyName = getOverrideProperty(spiClass);
        String override = propertyName == null ? null : getProperty(propertyName);
        if (override == null) {
            override = getProperty(spiClass.getName());
        }
        if (override != null && override.length() > 0) {
            names.add(override);
        }
        List defaults = (List) classDefaults.get(spiClass.getName());
        if (defaults != null) {
            names.addAll(defaults);
        }
        return names;
    }

    private static String getOverrideProperty(Class spiClass) {
        return (String) overrideProperties.get(spiClass.getName());
    }

    private static Object createInstance(Class implementation,
                                         Class[] parameterTypes,
                                         Object[] parameters)
            throws Exception {
        if (parameterTypes == null) {
            return implementation.newInstance();
        }
        Constructor constructor =
                implementation.getConstructor(parameterTypes);
        return constructor.newInstance(parameters);
    }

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


