package org.apache.axis.client.runtime;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Root configuration model shared across programmatic setup, standalone YAML,
 * and Spring Boot {@code @ConfigurationProperties(prefix = "axis")}.
 */
public class AxisClientConfig {
    private Map<String, AxisEndpointConfig> clients = new LinkedHashMap<String, AxisEndpointConfig>();
    private Map<String, AxisInterceptorConfig> interceptors = new LinkedHashMap<String, AxisInterceptorConfig>();

    public AxisClientConfig() {
    }

    public AxisClientConfig(Map<String, AxisEndpointConfig> clients,
                            Map<String, AxisInterceptorConfig> interceptors) {
        if (clients != null) {
            this.clients = new LinkedHashMap<String, AxisEndpointConfig>(clients);
        }
        if (interceptors != null) {
            this.interceptors = new LinkedHashMap<String, AxisInterceptorConfig>(interceptors);
        }
    }

    public Map<String, AxisEndpointConfig> getClients() {
        return clients;
    }

    public void setClients(Map<String, AxisEndpointConfig> clients) {
        this.clients = clients == null
                ? new LinkedHashMap<String, AxisEndpointConfig>()
                : new LinkedHashMap<String, AxisEndpointConfig>(clients);
    }

    public Map<String, AxisInterceptorConfig> getInterceptors() {
        return interceptors;
    }

    public void setInterceptors(Map<String, AxisInterceptorConfig> interceptors) {
        this.interceptors = interceptors == null
                ? new LinkedHashMap<String, AxisInterceptorConfig>()
                : new LinkedHashMap<String, AxisInterceptorConfig>(interceptors);
    }

    public void validate() {
        validateClients();
        validateInterceptors();
    }

    private void validateClients() {
        if (clients == null) {
            return;
        }
        for (Map.Entry<String, AxisEndpointConfig> entry : clients.entrySet()) {
            String clientName = entry.getKey();
            String basePath = "axis.clients." + clientName;
            if (isBlank(clientName)) {
                throw new AxisConfigurationException("axis.clients", "Client name must not be blank");
            }
            if (entry.getValue() == null) {
                throw new AxisConfigurationException(basePath, "Client configuration must not be null");
            }
            entry.getValue().validate(basePath);
        }
    }

    private void validateInterceptors() {
        if (interceptors == null) {
            return;
        }
        for (Map.Entry<String, AxisInterceptorConfig> entry : interceptors.entrySet()) {
            String interceptorName = entry.getKey();
            String basePath = "axis.interceptors." + interceptorName;
            if (isBlank(interceptorName)) {
                throw new AxisConfigurationException("axis.interceptors", "Interceptor name must not be blank");
            }
            if (entry.getValue() == null) {
                throw new AxisConfigurationException(basePath, "Interceptor configuration must not be null");
            }
            entry.getValue().validate(basePath);
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AxisClientConfig)) return false;
        AxisClientConfig that = (AxisClientConfig) o;
        return Objects.equals(clients, that.clients)
                && Objects.equals(interceptors, that.interceptors);
    }

    @Override
    public int hashCode() {
        return Objects.hash(clients, interceptors);
    }

    @Override
    public String toString() {
        return "AxisClientConfig{" +
                "clients=" + clients +
                ", interceptors=" + interceptors +
                '}';
    }
}
