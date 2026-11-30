package org.apache.axis.client.runtime;

import org.apache.axis.Message;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Built-in SLF4J SOAP request/response tracing interceptor.
 * Avoids XML serialization when the configured log level is disabled.
 */
public class SoapTraceInterceptor implements ConfigurableAxisClientInterceptor {
    public static final String NAME = "soap-trace";
    public static final String DEFAULT_LOGGER = "org.apache.axis.client.soap";
    public static final String DEFAULT_LEVEL = "TRACE";

    private volatile String loggerName = DEFAULT_LOGGER;
    private volatile String level = DEFAULT_LEVEL;

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void configure(AxisInterceptorConfig config) {
        if (config != null) {
            String configuredLogger = config.getString("logger", DEFAULT_LOGGER);
            if (configuredLogger != null && !configuredLogger.trim().isEmpty()) {
                this.loggerName = configuredLogger.trim();
            }
            String configuredLevel = config.getString("level", DEFAULT_LEVEL);
            if (configuredLevel != null && !configuredLevel.trim().isEmpty()) {
                this.level = configuredLevel.trim().toUpperCase();
            }
        }
    }

    @Override
    public void after(AxisClientExchange exchange) {
        logExchange(exchange, exchange.getFailure());
    }

    @Override
    public void onError(AxisClientExchange exchange, Throwable failure) {
        logExchange(exchange, failure);
    }

    private void logExchange(AxisClientExchange exchange, Throwable failure) {
        AxisInterceptorConfig config = exchange.getInterceptorConfig(NAME);
        String effectiveLoggerName = config != null ? config.getString("logger", loggerName) : loggerName;
        String effectiveLevelName = config != null ? config.getString("level", level) : level;
        Logger targetLogger = LoggerFactory.getLogger(effectiveLoggerName);
        if (!isLevelEnabled(targetLogger, effectiveLevelName)) {
            return;
        }

        try {
            emitExchangeTrace(targetLogger, effectiveLevelName, exchange, failure);
        } catch (Exception e) {
            targetLogger.warn("Failed to serialize SOAP message for trace logging: {}", e.getMessage(), e);
        }
    }

    private static void emitExchangeTrace(Logger targetLogger,
                                          String levelName,
                                          AxisClientExchange exchange,
                                          Throwable failure) throws Exception {
        String requestXml = extractSoapXml(exchange.getRequestMessage());
        String responseXml = extractSoapXml(exchange.getResponseMessage());

        emit(targetLogger, levelName, "========== AXIS SOAP MESSAGE START ==========");
        emit(targetLogger, levelName, "Client=" + exchange.getClientName()
                + " Endpoint=" + exchange.getEndpoint()
                + " ElapsedMs=" + exchange.getElapsedMillis());
        emit(targetLogger, levelName, "Request: " + requestXml);
        emit(targetLogger, levelName, "Response: " + responseXml);
        if (failure != null) {
            emit(targetLogger, levelName, "Failure: " + failure.getClass().getName() + ": " + failure.getMessage());
        }
        emit(targetLogger, levelName, "========== AXIS SOAP MESSAGE END ==========");
    }

    private static String extractSoapXml(Message message) throws Exception {
        return message == null ? "null" : message.getSOAPPartAsString();
    }

    private static boolean isLevelEnabled(Logger log, String levelName) {
        if ("DEBUG".equalsIgnoreCase(levelName)) {
            return log.isDebugEnabled();
        }
        if ("INFO".equalsIgnoreCase(levelName)) {
            return log.isInfoEnabled();
        }
        if ("WARN".equalsIgnoreCase(levelName)) {
            return log.isWarnEnabled();
        }
        if ("ERROR".equalsIgnoreCase(levelName)) {
            return log.isErrorEnabled();
        }
        return log.isTraceEnabled();
    }

    private static void emit(Logger log, String levelName, String message) {
        if ("DEBUG".equalsIgnoreCase(levelName)) {
            log.debug(message);
        } else if ("INFO".equalsIgnoreCase(levelName)) {
            log.info(message);
        } else if ("WARN".equalsIgnoreCase(levelName)) {
            log.warn(message);
        } else if ("ERROR".equalsIgnoreCase(levelName)) {
            log.error(message);
        } else {
            log.trace(message);
        }
    }
}
