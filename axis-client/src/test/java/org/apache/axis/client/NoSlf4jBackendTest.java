package org.apache.axis.client;

import org.apache.axis.client.runtime.AxisClientConfig;
import org.apache.axis.client.runtime.AxisClientFactory;
import org.apache.axis.client.runtime.AxisEndpointConfig;
import org.apache.axis.client.runtime.AxisInterceptorRegistry;
import org.apache.axis.client.runtime.SoapTraceInterceptor;
import org.apache.axis.handlers.LogHandler;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Verifies that the core runtime, SoapTraceInterceptor, and LogHandler
 * operate cleanly when no SLF4J backend implementation is on the classpath.
 */
class NoSlf4jBackendTest {

    @Test
    void worksWithoutSlf4jBackendOnClasspath() throws Exception {
        String classpath = System.getProperty("java.class.path");
        String[] entries = classpath.split(File.pathSeparator);
        List<URL> filtered = new ArrayList<URL>();
        for (String entry : entries) {
            if (entry.toLowerCase().contains("logback")) {
                continue;
            }
            filtered.add(new File(entry).toURI().toURL());
        }

        try (URLClassLoader cl = new URLClassLoader(filtered.toArray(new URL[0]), ClassLoader.getSystemClassLoader().getParent())) {
            Class<?> runner = cl.loadClass(NoSlf4jRunner.class.getName());
            String result = (String) runner.getMethod("runCheck").invoke(null);
            assertEquals("OK", result);
        }
    }

    public static class NoSlf4jRunner {
        public static String runCheck() {
            LogHandler handler = new LogHandler();
            handler.init();

            AxisInterceptorRegistry registry = AxisInterceptorRegistry.builder()
                    .register("soap-trace", SoapTraceInterceptor::new)
                    .build();
            AxisEndpointConfig endpoint = new AxisEndpointConfig(
                    "http://localhost:8080/ws", 5000, false, Collections.singletonList("soap-trace"));
            AxisClientFactory factory = new AxisClientFactory(
                    new AxisClientConfig(Collections.singletonMap("test", endpoint), null),
                    registry);
            Service svc = factory.createService("test");
            if (svc == null) {
                throw new IllegalStateException("Service was null");
            }
            return "OK";
        }
    }
}
