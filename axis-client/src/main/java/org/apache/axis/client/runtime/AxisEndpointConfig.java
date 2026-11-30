package org.apache.axis.client.runtime;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Endpoint and pipeline configuration for a logical Axis client under {@code axis.clients.<name>}.
 */
public class AxisEndpointConfig {
    public static final int DEFAULT_TIMEOUT_MS = 30000;

    private String endpoint;
    private int timeoutMs = DEFAULT_TIMEOUT_MS;
    private boolean maintainSession = false;
    private List<String> interceptors = new ArrayList<String>();

    public AxisEndpointConfig() {
    }

    public AxisEndpointConfig(String endpoint, int timeoutMs, boolean maintainSession, List<String> interceptors) {
        this.endpoint = endpoint;
        this.timeoutMs = timeoutMs;
        this.maintainSession = maintainSession;
        if (interceptors != null) {
            this.interceptors = new ArrayList<String>(interceptors);
        }
    }

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public int getTimeoutMs() {
        return timeoutMs;
    }

    public void setTimeoutMs(int timeoutMs) {
        this.timeoutMs = timeoutMs;
    }

    public boolean isMaintainSession() {
        return maintainSession;
    }

    public void setMaintainSession(boolean maintainSession) {
        this.maintainSession = maintainSession;
    }

    public List<String> getInterceptors() {
        return interceptors;
    }

    public void setInterceptors(List<String> interceptors) {
        this.interceptors = interceptors == null
                ? new ArrayList<String>()
                : new ArrayList<String>(interceptors);
    }

    public void validate(String basePath) {
        validateEndpointUrl(basePath + ".endpoint");
        validateTimeout(basePath + ".timeout-ms");
        validateInterceptorNames(basePath + ".interceptors");
    }

    private void validateEndpointUrl(String endpointPath) {
        if (endpoint == null || endpoint.trim().isEmpty()) {
            throw new AxisConfigurationException(endpointPath, "Endpoint URL is required");
        }
        try {
            URL parsedUrl = new URL(endpoint.trim());
            String protocol = parsedUrl.getProtocol();
            boolean isSupportedHttpProtocol =
                    "http".equalsIgnoreCase(protocol) || "https".equalsIgnoreCase(protocol);
            if (!isSupportedHttpProtocol) {
                throw new AxisConfigurationException(
                        endpointPath,
                        "Unsupported endpoint protocol '" + protocol + "' (expected http or https)");
            }
        } catch (MalformedURLException e) {
            throw new AxisConfigurationException(
                    endpointPath,
                    "Invalid endpoint URL '" + endpoint + "': " + e.getMessage(),
                    e);
        }
    }

    private void validateTimeout(String timeoutPath) {
        if (timeoutMs <= 0) {
            throw new AxisConfigurationException(
                    timeoutPath,
                    "timeout-ms must be greater than 0 (got " + timeoutMs + ")");
        }
    }

    private void validateInterceptorNames(String interceptorsPath) {
        if (interceptors == null) {
            return;
        }
        for (int i = 0; i < interceptors.size(); i++) {
            String interceptorName = interceptors.get(i);
            if (interceptorName == null || interceptorName.trim().isEmpty()) {
                throw new AxisConfigurationException(
                        interceptorsPath + "[" + i + "]",
                        "Interceptor name must not be blank");
            }
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AxisEndpointConfig)) return false;
        AxisEndpointConfig that = (AxisEndpointConfig) o;
        return timeoutMs == that.timeoutMs
                && maintainSession == that.maintainSession
                && Objects.equals(endpoint, that.endpoint)
                && Objects.equals(interceptors, that.interceptors);
    }

    @Override
    public int hashCode() {
        return Objects.hash(endpoint, timeoutMs, maintainSession, interceptors);
    }

    @Override
    public String toString() {
        return "AxisEndpointConfig{" +
                "endpoint='" + endpoint + '\'' +
                ", timeoutMs=" + timeoutMs +
                ", maintainSession=" + maintainSession +
                ", interceptors=" + interceptors +
                '}';
    }
}
