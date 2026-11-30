package org.apache.axis.client.runtime;

import org.apache.axis.EngineConfiguration;
import org.apache.axis.client.AxisClient;
import org.apache.axis.client.Service;
import org.apache.axis.configuration.BasicClientConfig;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Validated, immutable runtime holding resolved client endpoint configs
 * and ordered {@link AxisClientInterceptor} pipelines.
 */
public final class AxisClientRuntime {
    private final AxisClientConfig config;
    private final AxisInterceptorRegistry registry;
    private final Map<String, List<AxisClientInterceptor>> clientPipelines;

    public AxisClientRuntime(AxisClientConfig config, AxisInterceptorRegistry registry) {
        if (config == null) {
            throw new IllegalArgumentException("AxisClientConfig must not be null");
        }
        this.config = config;
        this.registry = registry != null ? registry : AxisInterceptorRegistry.empty();
        this.config.validate();
        this.clientPipelines = buildClientPipelines(this.config, this.registry);
    }

    private static Map<String, List<AxisClientInterceptor>> buildClientPipelines(
            AxisClientConfig clientConfig,
            AxisInterceptorRegistry interceptorRegistry) {
        Map<String, List<AxisClientInterceptor>> pipelines =
                new LinkedHashMap<String, List<AxisClientInterceptor>>();
        for (Map.Entry<String, AxisEndpointConfig> entry : clientConfig.getClients().entrySet()) {
            String clientName = entry.getKey();
            AxisEndpointConfig endpointConfig = entry.getValue();
            List<AxisClientInterceptor> pipeline =
                    resolvePipelineForClient(clientName, endpointConfig, clientConfig, interceptorRegistry);
            pipelines.put(clientName, Collections.unmodifiableList(pipeline));
        }
        return Collections.unmodifiableMap(pipelines);
    }

    private static List<AxisClientInterceptor> resolvePipelineForClient(
            String clientName,
            AxisEndpointConfig endpointConfig,
            AxisClientConfig clientConfig,
            AxisInterceptorRegistry interceptorRegistry) {
        List<AxisClientInterceptor> resolved = new ArrayList<AxisClientInterceptor>();
        for (String interceptorName : endpointConfig.getInterceptors()) {
            if (!interceptorRegistry.contains(interceptorName)) {
                throw new AxisConfigurationException(
                        "axis.clients." + clientName + ".interceptors",
                        "Interceptor '" + interceptorName + "' is not registered in AxisInterceptorRegistry");
            }
            AxisInterceptorConfig interceptorConfig = clientConfig.getInterceptors().get(interceptorName);
            boolean isDisabled = interceptorConfig != null && !interceptorConfig.isEnabled();
            if (isDisabled) {
                continue;
            }
            resolved.add(interceptorRegistry.create(interceptorName, interceptorConfig));
        }
        return resolved;
    }

    public AxisClientConfig getConfig() {
        return config;
    }

    public AxisInterceptorRegistry getRegistry() {
        return registry;
    }

    public AxisEndpointConfig getEndpointConfig(String clientName) {
        AxisEndpointConfig endpointConfig = config.getClients().get(clientName);
        if (endpointConfig == null) {
            throw new AxisConfigurationException(
                    "axis.clients." + clientName,
                    "No Axis client configured with name '" + clientName + "'");
        }
        return endpointConfig;
    }

    public List<AxisClientInterceptor> getInterceptors(String clientName) {
        getEndpointConfig(clientName);
        List<AxisClientInterceptor> list = clientPipelines.get(clientName);
        return list == null ? Collections.<AxisClientInterceptor>emptyList() : list;
    }

    public EngineConfiguration createEngineConfiguration() {
        return new BasicClientConfig();
    }

    public AxisClient createAxisClient(String clientName) {
        EngineConfiguration engineConfig = createEngineConfiguration();
        AxisClient axisClient = new AxisClient(engineConfig);
        axisClient.setClientRuntimeConfig(
                clientName,
                getInterceptors(clientName),
                config.getInterceptors());
        return axisClient;
    }

    public Service createService(String clientName) {
        AxisEndpointConfig endpointConfig = getEndpointConfig(clientName);
        EngineConfiguration engineConfig = createEngineConfiguration();
        AxisClient axisClient = new AxisClient(engineConfig);
        axisClient.setClientRuntimeConfig(
                clientName,
                getInterceptors(clientName),
                config.getInterceptors());
        Service service = new Service(engineConfig, axisClient);
        service.setMaintainSession(endpointConfig.isMaintainSession());
        return service;
    }
}
