package org.apache.axis.client.runtime;

/**
 * Exception thrown when programmatic, YAML, or Spring Boot Axis client
 * configuration is invalid, contains unknown keys, or references
 * unregistered interceptors.
 */
public class AxisConfigurationException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    private final String path;

    public AxisConfigurationException(String message) {
        super(message);
        this.path = null;
    }

    public AxisConfigurationException(String path, String message) {
        super(path != null && !path.isEmpty() ? path + ": " + message : message);
        this.path = path;
    }

    public AxisConfigurationException(String path, String message, Throwable cause) {
        super(path != null && !path.isEmpty() ? path + ": " + message : message, cause);
        this.path = path;
    }

    public String getPath() {
        return path;
    }
}
