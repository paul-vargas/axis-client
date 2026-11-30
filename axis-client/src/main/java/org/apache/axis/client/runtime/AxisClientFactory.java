package org.apache.axis.client.runtime;

import org.apache.axis.client.Service;
import org.apache.axis.client.Stub;

import java.lang.reflect.Constructor;

/**
 * Factory for creating configured {@link Service} instances and official
 * Apache Axis 1.4 generated stubs without WSDD or global static configuration.
 */
public class AxisClientFactory {
    private final AxisClientRuntime runtime;

    public AxisClientFactory(AxisClientRuntime runtime) {
        if (runtime == null) {
            throw new IllegalArgumentException("AxisClientRuntime must not be null");
        }
        this.runtime = runtime;
    }

    public AxisClientFactory(AxisClientConfig config, AxisInterceptorRegistry registry) {
        this(new AxisClientRuntime(config, registry));
    }

    public AxisClientRuntime getRuntime() {
        return runtime;
    }

    public String endpointOf(String clientName) {
        return runtime.getEndpointConfig(clientName).getEndpoint();
    }

    public int timeoutOf(String clientName) {
        return runtime.getEndpointConfig(clientName).getTimeoutMs();
    }

    public boolean maintainSessionOf(String clientName) {
        return runtime.getEndpointConfig(clientName).isMaintainSession();
    }

    public Service createService(String clientName) {
        return runtime.createService(clientName);
    }

    /**
     * Instantiates an official Axis 1.4 generated stub class using its standard
     * {@code (javax.xml.rpc.Service)} constructor and applies endpoint, timeout,
     * and session settings.
     */
    public <T> T createStub(String clientName, Class<T> stubClass) {
        if (stubClass == null) {
            throw new IllegalArgumentException("stubClass must not be null");
        }
        AxisEndpointConfig endpointConfig = runtime.getEndpointConfig(clientName);
        Service service = createService(clientName);
        T stub = instantiateStub(clientName, stubClass, service);
        applyEndpointSettings(stub, endpointConfig);
        return stub;
    }

    private static <T> T instantiateStub(String clientName, Class<T> stubClass, Service service) {
        try {
            Constructor<T> serviceConstructor = stubClass.getConstructor(javax.xml.rpc.Service.class);
            return serviceConstructor.newInstance(service);
        } catch (NoSuchMethodException noServiceConstructor) {
            return instantiateDefaultStub(clientName, stubClass);
        } catch (Exception e) {
            throw new AxisConfigurationException(
                    "axis.clients." + clientName,
                    "Unable to instantiate stub class " + stubClass.getName(),
                    e);
        }
    }

    private static <T> T instantiateDefaultStub(String clientName, Class<T> stubClass) {
        try {
            Constructor<T> noArgConstructor = stubClass.getConstructor();
            return noArgConstructor.newInstance();
        } catch (Exception e) {
            throw new AxisConfigurationException(
                    "axis.clients." + clientName,
                    "Unable to instantiate stub class " + stubClass.getName(),
                    e);
        }
    }

    private static void applyEndpointSettings(Object stub, AxisEndpointConfig endpointConfig) {
        if (stub instanceof javax.xml.rpc.Stub) {
            javax.xml.rpc.Stub jaxrpcStub = (javax.xml.rpc.Stub) stub;
            jaxrpcStub._setProperty(javax.xml.rpc.Stub.ENDPOINT_ADDRESS_PROPERTY, endpointConfig.getEndpoint());
            jaxrpcStub._setProperty(javax.xml.rpc.Stub.SESSION_MAINTAIN_PROPERTY, Boolean.valueOf(endpointConfig.isMaintainSession()));
        }
        if (stub instanceof Stub) {
            ((Stub) stub).setTimeout(endpointConfig.getTimeoutMs());
        }
    }
}
