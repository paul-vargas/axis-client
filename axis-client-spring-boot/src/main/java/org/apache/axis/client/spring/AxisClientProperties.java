package org.apache.axis.client.spring;

import org.apache.axis.client.runtime.AxisClientConfig;
import org.apache.axis.client.runtime.AxisConfigurationException;
import org.apache.axis.client.runtime.AxisEndpointConfig;
import org.apache.axis.client.runtime.AxisInterceptorConfig;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Spring Boot {@code @ConfigurationProperties(prefix = "axis")} binding
 * directly to the shared {@link AxisClientConfig} model without re-reading
 * or re-parsing {@code application.yml}.
 */
@ConfigurationProperties(prefix = "axis")
public class AxisClientProperties {
    private Map<String, AxisEndpointConfig> clients = new LinkedHashMap<String, AxisEndpointConfig>();
    private Map<String, Map<String, Object>> interceptors = new LinkedHashMap<String, Map<String, Object>>();

    public Map<String, AxisEndpointConfig> getClients() {
        return clients;
    }

    public void setClients(Map<String, AxisEndpointConfig> clients) {
        this.clients = clients == null
                ? new LinkedHashMap<String, AxisEndpointConfig>()
                : new LinkedHashMap<String, AxisEndpointConfig>(clients);
    }

    public Map<String, Map<String, Object>> getInterceptors() {
        return interceptors;
    }

    public void setInterceptors(Map<String, Map<String, Object>> interceptors) {
        this.interceptors = interceptors == null
                ? new LinkedHashMap<String, Map<String, Object>>()
                : new LinkedHashMap<String, Map<String, Object>>(interceptors);
    }

    public AxisClientConfig toAxisClientConfig() {
        Map<String, AxisInterceptorConfig> convertedInterceptors = convertInterceptorConfigs();
        AxisClientConfig config = new AxisClientConfig(clients, convertedInterceptors);
        config.validate();
        return config;
    }

    private Map<String, AxisInterceptorConfig> convertInterceptorConfigs() {
        Map<String, AxisInterceptorConfig> converted = new LinkedHashMap<String, AxisInterceptorConfig>();
        if (interceptors == null) {
            return converted;
        }
        for (Map.Entry<String, Map<String, Object>> entry : interceptors.entrySet()) {
            String name = entry.getKey();
            converted.put(name, convertInterceptorEntry("axis.interceptors." + name, entry.getValue()));
        }
        return converted;
    }

    private static AxisInterceptorConfig convertInterceptorEntry(String basePath, Map<String, Object> raw) {
        if (raw == null) {
            throw new AxisConfigurationException(basePath, "Interceptor configuration must not be null");
        }
        boolean enabled = true;
        Map<String, Object> props = new LinkedHashMap<String, Object>();
        for (Map.Entry<String, Object> prop : raw.entrySet()) {
            String key = prop.getKey();
            Object value = prop.getValue();
            if ("enabled".equals(key)) {
                enabled = parseBoolean(value, basePath + ".enabled");
            } else {
                props.put(key, value);
            }
        }
        return new AxisInterceptorConfig(enabled, props);
    }

    private static boolean parseBoolean(Object value, String path) {
        if (value == null) {
            throw new AxisConfigurationException(path, "Expected a boolean value");
        }
        if (value instanceof Boolean) {
            return ((Boolean) value).booleanValue();
        }
        String text = String.valueOf(value).trim();
        if ("true".equalsIgnoreCase(text)) {
            return true;
        }
        if ("false".equalsIgnoreCase(text)) {
            return false;
        }
        throw new AxisConfigurationException(path, "Invalid boolean value '" + text + "'");
    }
}
