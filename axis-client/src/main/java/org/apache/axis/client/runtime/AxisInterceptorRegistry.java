package org.apache.axis.client.runtime;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Explicit registry mapping logical interceptor names to typed factories.
 * Replaces WSDD class names, {@code Class.forName}, and {@code ServiceLoader}.
 */
public final class AxisInterceptorRegistry {
    private final Map<String, Function<AxisInterceptorConfig, AxisClientInterceptor>> factories;

    private AxisInterceptorRegistry(Map<String, Function<AxisInterceptorConfig, AxisClientInterceptor>> factories) {
        this.factories = Collections.unmodifiableMap(new LinkedHashMap<String, Function<AxisInterceptorConfig, AxisClientInterceptor>>(factories));
    }

    public static Builder builder() {
        return new Builder();
    }

    public static AxisInterceptorRegistry empty() {
        return new Builder().build();
    }

    public boolean contains(String name) {
        return name != null && factories.containsKey(name);
    }

    public Set<String> registeredNames() {
        return factories.keySet();
    }

    public AxisClientInterceptor create(String name, AxisInterceptorConfig config) {
        Function<AxisInterceptorConfig, AxisClientInterceptor> factory = factories.get(name);
        if (factory == null) {
            throw new AxisConfigurationException(
                    "axis.interceptors." + name,
                    "Interceptor '" + name + "' is not registered in AxisInterceptorRegistry");
        }
        AxisClientInterceptor instance = factory.apply(config != null ? config : new AxisInterceptorConfig());
        if (instance == null) {
            throw new AxisConfigurationException(
                    "axis.interceptors." + name,
                    "Factory for interceptor '" + name + "' returned null");
        }
        if (instance instanceof ConfigurableAxisClientInterceptor && config != null) {
            ((ConfigurableAxisClientInterceptor) instance).configure(config);
        }
        return instance;
    }

    public static final class Builder {
        private final Map<String, Function<AxisInterceptorConfig, AxisClientInterceptor>> factories =
                new LinkedHashMap<String, Function<AxisInterceptorConfig, AxisClientInterceptor>>();

        public Builder register(String name, final Supplier<? extends AxisClientInterceptor> supplier) {
            if (supplier == null) {
                throw new IllegalArgumentException("Interceptor supplier must not be null");
            }
            String registeredName = normalizeAndValidateName(name);
            factories.put(registeredName, new Function<AxisInterceptorConfig, AxisClientInterceptor>() {
                @Override
                public AxisClientInterceptor apply(AxisInterceptorConfig ignored) {
                    return supplier.get();
                }
            });
            return this;
        }

        public Builder register(String name, final Function<AxisInterceptorConfig, ? extends AxisClientInterceptor> factory) {
            if (factory == null) {
                throw new IllegalArgumentException("Interceptor factory must not be null");
            }
            String registeredName = normalizeAndValidateName(name);
            factories.put(registeredName, new Function<AxisInterceptorConfig, AxisClientInterceptor>() {
                @Override
                public AxisClientInterceptor apply(AxisInterceptorConfig config) {
                    return factory.apply(config);
                }
            });
            return this;
        }

        private String normalizeAndValidateName(String name) {
            if (name == null || name.trim().isEmpty()) {
                throw new IllegalArgumentException("Interceptor name must not be blank");
            }
            String normalizedName = name.trim();
            if (factories.containsKey(normalizedName)) {
                throw new IllegalArgumentException("Duplicate interceptor registration: " + normalizedName);
            }
            return normalizedName;
        }

        public AxisInterceptorRegistry build() {
            return new AxisInterceptorRegistry(factories);
        }
    }
}
