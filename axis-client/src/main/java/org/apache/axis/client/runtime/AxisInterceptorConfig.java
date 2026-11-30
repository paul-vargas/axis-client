package org.apache.axis.client.runtime;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Configuration for a named interceptor under {@code axis.interceptors.<name>}.
 * Class names and dynamic instantiation properties are explicitly forbidden.
 */
public class AxisInterceptorConfig {
    private static final Set<String> FORBIDDEN_KEYS = Collections.unmodifiableSet(
            new HashSet<String>(Arrays.asList(
                    "class", "classname", "class-name", "type", "impl", "implementation"
            ))
    );

    private boolean enabled = true;
    private Map<String, Object> properties = new LinkedHashMap<String, Object>();

    public AxisInterceptorConfig() {
    }

    public AxisInterceptorConfig(boolean enabled, Map<String, Object> properties) {
        this.enabled = enabled;
        if (properties != null) {
            this.properties = new LinkedHashMap<String, Object>(properties);
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public Map<String, Object> getProperties() {
        return properties;
    }

    public void setProperties(Map<String, Object> properties) {
        this.properties = properties == null
                ? new LinkedHashMap<String, Object>()
                : new LinkedHashMap<String, Object>(properties);
    }

    public String getString(String key, String defaultValue) {
        Object value = properties.get(key);
        return value == null ? defaultValue : String.valueOf(value);
    }

    public boolean getBoolean(String key, boolean defaultValue) {
        Object value = properties.get(key);
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Boolean) {
            return ((Boolean) value).booleanValue();
        }
        return Boolean.parseBoolean(String.valueOf(value));
    }

    public int getInt(String key, int defaultValue) {
        Object value = properties.get(key);
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        return Integer.parseInt(String.valueOf(value));
    }

    public void validate(String basePath) {
        if (properties == null) {
            return;
        }
        for (String propertyKey : properties.keySet()) {
            validatePropertyKey(basePath, propertyKey);
        }
    }

    private static void validatePropertyKey(String basePath, String propertyKey) {
        if (propertyKey == null || propertyKey.trim().isEmpty()) {
            throw new AxisConfigurationException(basePath, "Interceptor property key must not be blank");
        }
        String normalizedKey = propertyKey.trim().toLowerCase();
        boolean isForbiddenClassKey = FORBIDDEN_KEYS.contains(normalizedKey);
        if (isForbiddenClassKey) {
            throw new AxisConfigurationException(
                    basePath + "." + propertyKey,
                    "Class or type selection via configuration is forbidden; register interceptors explicitly in AxisInterceptorRegistry");
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AxisInterceptorConfig)) return false;
        AxisInterceptorConfig that = (AxisInterceptorConfig) o;
        return enabled == that.enabled && Objects.equals(properties, that.properties);
    }

    @Override
    public int hashCode() {
        return Objects.hash(enabled, properties);
    }

    @Override
    public String toString() {
        return "AxisInterceptorConfig{" +
                "enabled=" + enabled +
                ", properties=" + properties +
                '}';
    }
}
