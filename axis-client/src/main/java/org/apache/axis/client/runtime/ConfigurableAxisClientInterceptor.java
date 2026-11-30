package org.apache.axis.client.runtime;

/**
 * Optional contract for {@link AxisClientInterceptor} implementations that
 * accept configuration from {@link AxisInterceptorConfig}.
 */
public interface ConfigurableAxisClientInterceptor extends AxisClientInterceptor {
    void configure(AxisInterceptorConfig config);
}
