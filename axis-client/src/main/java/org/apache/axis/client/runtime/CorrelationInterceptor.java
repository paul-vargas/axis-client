package org.apache.axis.client.runtime;

import java.util.UUID;

/**
 * Built-in interceptor that propagates or generates a correlation ID HTTP header.
 */
public class CorrelationInterceptor implements ConfigurableAxisClientInterceptor {
    public static final String NAME = "correlation";
    public static final String DEFAULT_HEADER = "X-Correlation-ID";
    public static final String ATTR_CORRELATION_ID = "correlationId";

    private volatile String headerName = DEFAULT_HEADER;

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void configure(AxisInterceptorConfig config) {
        if (config != null) {
            String configured = config.getString("header", DEFAULT_HEADER);
            if (configured != null && !configured.trim().isEmpty()) {
                this.headerName = configured.trim();
            }
        }
    }

    @Override
    public void before(AxisClientExchange exchange) {
        String header = resolveHeaderName(exchange);
        String existingHeader = exchange.getRequestHeaders().get(header);
        boolean hasHeaderValue = existingHeader != null && !existingHeader.trim().isEmpty();
        if (hasHeaderValue) {
            exchange.setAttribute(ATTR_CORRELATION_ID, existingHeader);
            return;
        }
        String correlationId = resolveOrGenerateCorrelationId(exchange);
        exchange.setRequestHeader(header, correlationId);
        exchange.setAttribute(ATTR_CORRELATION_ID, correlationId);
    }

    private String resolveHeaderName(AxisClientExchange exchange) {
        AxisInterceptorConfig config = exchange.getInterceptorConfig(NAME);
        String configured = config != null ? config.getString("header", headerName) : headerName;
        if (configured == null || configured.trim().isEmpty()) {
            return DEFAULT_HEADER;
        }
        return configured.trim();
    }

    private static String resolveOrGenerateCorrelationId(AxisClientExchange exchange) {
        Object existingAttribute = exchange.getAttribute(ATTR_CORRELATION_ID);
        if (existingAttribute != null) {
            return String.valueOf(existingAttribute);
        }
        return UUID.randomUUID().toString();
    }
}
