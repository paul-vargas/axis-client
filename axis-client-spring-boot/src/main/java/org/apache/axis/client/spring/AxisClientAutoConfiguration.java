package org.apache.axis.client.spring;

import org.apache.axis.client.runtime.AxisClientConfig;
import org.apache.axis.client.runtime.AxisClientFactory;
import org.apache.axis.client.runtime.AxisClientRuntime;
import org.apache.axis.client.runtime.AxisInterceptorRegistry;
import org.apache.axis.client.runtime.CorrelationInterceptor;
import org.apache.axis.client.runtime.SoapTraceInterceptor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Optional Spring Boot auto-configuration that builds {@link AxisClientConfig},
 * {@link AxisClientRuntime}, and {@link AxisClientFactory} from {@link AxisClientProperties}.
 * Does not scan or auto-enable classpath interceptors.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(AxisClientProperties.class)
public class AxisClientAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public AxisClientConfig axisClientConfig(AxisClientProperties properties) {
        return properties.toAxisClientConfig();
    }

    @Bean
    @ConditionalOnMissingBean
    public AxisInterceptorRegistry axisInterceptorRegistry() {
        return AxisInterceptorRegistry.builder()
                .register(CorrelationInterceptor.NAME, CorrelationInterceptor::new)
                .register(SoapTraceInterceptor.NAME, SoapTraceInterceptor::new)
                .build();
    }

    @Bean
    @ConditionalOnMissingBean
    public AxisClientRuntime axisClientRuntime(AxisClientConfig config,
                                               AxisInterceptorRegistry registry) {
        return new AxisClientRuntime(config, registry);
    }

    @Bean
    @ConditionalOnMissingBean
    public AxisClientFactory axisClientFactory(AxisClientRuntime runtime) {
        return new AxisClientFactory(runtime);
    }
}
