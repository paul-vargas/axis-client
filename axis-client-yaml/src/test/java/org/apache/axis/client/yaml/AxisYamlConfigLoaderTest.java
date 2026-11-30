package org.apache.axis.client.yaml;

import org.apache.axis.client.runtime.AxisClientConfig;
import org.apache.axis.client.runtime.AxisClientFactory;
import org.apache.axis.client.runtime.AxisClientInterceptor;
import org.apache.axis.client.runtime.AxisClientRuntime;
import org.apache.axis.client.runtime.AxisConfigurationException;
import org.apache.axis.client.runtime.AxisEndpointConfig;
import org.apache.axis.client.runtime.AxisInterceptorConfig;
import org.apache.axis.client.runtime.AxisInterceptorRegistry;
import org.apache.axis.client.runtime.CorrelationInterceptor;
import org.apache.axis.client.runtime.SoapTraceInterceptor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AxisYamlConfigLoaderTest {

    @Test
    void loadsSharedApplicationYamlFromClasspathWithDefaults() throws Exception {
        AxisYamlConfigLoader loader = new AxisYamlConfigLoader(key -> null);
        AxisClientConfig config = loader.loadFromClasspath("application.yml");

        AxisEndpointConfig sample = config.getClients().get("sample");
        assertNotNull(sample);
        assertEquals("http://localhost:8002/sample/services/SampleWS", sample.getEndpoint());
        assertEquals(30000, sample.getTimeoutMs());
        assertFalse(sample.isMaintainSession());
        assertEquals(Arrays.asList("correlation", "soap-trace"), sample.getInterceptors());

        AxisInterceptorConfig correlation = config.getInterceptors().get("correlation");
        assertTrue(correlation.isEnabled());
        assertEquals("X-Correlation-ID", correlation.getString("header", null));

        AxisInterceptorConfig soapTrace = config.getInterceptors().get("soap-trace");
        assertFalse(soapTrace.isEnabled());
        assertEquals("org.apache.axis.client.soap.SampleWS", soapTrace.getString("logger", null));
        assertEquals("TRACE", soapTrace.getString("level", null));

        // Disabled soap-trace should not be included in runtime pipeline
        AxisInterceptorRegistry registry = AxisInterceptorRegistry.builder()
                .register("correlation", CorrelationInterceptor::new)
                .register("soap-trace", SoapTraceInterceptor::new)
                .build();
        AxisClientRuntime runtime = new AxisClientRuntime(config, registry);
        List<AxisClientInterceptor> pipeline = runtime.getInterceptors("sample");
        assertEquals(1, pipeline.size());
        assertEquals("correlation", pipeline.get(0).name());
    }

    @Test
    void loadsFromFileAndResolvesEnvironmentVariables(@TempDir Path tempDir) throws Exception {
        Path file = tempDir.resolve("axis-client.yml");
        String yaml =
                "axis:\n"
                + "  clients:\n"
                + "    sample:\n"
                + "      endpoint: ${SAMPLE_ENDPOINT:http://localhost:8002/default}\n"
                + "      timeout-ms: 12000\n"
                + "      interceptors:\n"
                + "        - correlation\n"
                + "        - soap-trace\n"
                + "  interceptors:\n"
                + "    soap-trace:\n"
                + "      enabled: ${AXIS_SOAP_TRACE:false}\n";
        Files.write(file, yaml.getBytes(StandardCharsets.UTF_8));

        Map<String, String> env = new HashMap<String, String>();
        env.put("SAMPLE_ENDPOINT", "https://prod.example.com/SampleWS");
        env.put("AXIS_SOAP_TRACE", "true");

        AxisYamlConfigLoader loader = new AxisYamlConfigLoader(env::get);
        AxisClientConfig config = loader.load(file);

        assertEquals("https://prod.example.com/SampleWS", config.getClients().get("sample").getEndpoint());
        assertTrue(config.getInterceptors().get("soap-trace").isEnabled());

        AxisInterceptorRegistry registry = AxisInterceptorRegistry.builder()
                .register("correlation", CorrelationInterceptor::new)
                .register("soap-trace", SoapTraceInterceptor::new)
                .build();
        AxisClientFactory factory = new AxisClientFactory(config, registry);
        assertEquals(2, factory.getRuntime().getInterceptors("sample").size());
        assertEquals("correlation", factory.getRuntime().getInterceptors("sample").get(0).name());
        assertEquals("soap-trace", factory.getRuntime().getInterceptors("sample").get(1).name());
    }

    @Test
    void rejectsUnknownKeysWithExactYamlPath() {
        AxisYamlConfigLoader loader = new AxisYamlConfigLoader();
        String yaml =
                "axis:\n"
                + "  clients:\n"
                + "    sample:\n"
                + "      endpoint: http://localhost:8002/ws\n"
                + "      unknownFlag: true\n";
        AxisConfigurationException ex = assertThrows(
                AxisConfigurationException.class,
                () -> loader.parse(yaml));
        assertEquals("axis.clients.sample.unknownFlag", ex.getPath());
    }

    @Test
    void rejectsInvalidYamlSyntaxAndInvalidTypes() {
        AxisYamlConfigLoader loader = new AxisYamlConfigLoader();
        assertThrows(AxisConfigurationException.class, () -> loader.parse("axis:\n  clients: [unclosed"));

        String badTimeout =
                "axis:\n"
                + "  clients:\n"
                + "    sample:\n"
                + "      endpoint: http://localhost:8002/ws\n"
                + "      timeout-ms: not-a-number\n";
        AxisConfigurationException ex = assertThrows(
                AxisConfigurationException.class,
                () -> loader.parse(badTimeout));
        assertEquals("axis.clients.sample.timeout-ms", ex.getPath());
    }

    @Test
    void rejectsClassNamesAndJavaTagsInYaml() {
        AxisYamlConfigLoader loader = new AxisYamlConfigLoader();

        String classPropYaml =
                "axis:\n"
                + "  interceptors:\n"
                + "    custom:\n"
                + "      enabled: true\n"
                + "      class: java.lang.Runtime\n";
        AxisConfigurationException ex = assertThrows(
                AxisConfigurationException.class,
                () -> loader.parse(classPropYaml));
        assertEquals("axis.interceptors.custom.class", ex.getPath());

        String javaTagYaml =
                "axis:\n"
                + "  clients:\n"
                + "    sample:\n"
                + "      endpoint: !!java.lang.String http://localhost:8002/ws\n";
        assertThrows(AxisConfigurationException.class, () -> loader.parse(javaTagYaml));
    }

    @Test
    void rejectsUnregisteredInterceptorWithoutDynamicClassLoading() {
        AxisYamlConfigLoader loader = new AxisYamlConfigLoader();
        String yaml =
                "axis:\n"
                + "  clients:\n"
                + "    sample:\n"
                + "      endpoint: http://localhost:8002/ws\n"
                + "      interceptors:\n"
                + "        - org.apache.axis.client.runtime.CorrelationInterceptor\n";
        AxisClientConfig config = loader.parse(yaml);
        assertThrows(AxisConfigurationException.class,
                () -> new AxisClientRuntime(config, AxisInterceptorRegistry.empty()));
    }

    @Test
    void rejectsMissingRequiredEnvVariableWithPath() {
        AxisYamlConfigLoader loader = new AxisYamlConfigLoader(key -> null);
        String yaml =
                "axis:\n"
                + "  clients:\n"
                + "    sample:\n"
                + "      endpoint: ${MISSING_ENDPOINT}\n";
        AxisConfigurationException ex = assertThrows(
                AxisConfigurationException.class,
                () -> loader.parse(yaml));
        assertEquals("axis.clients.sample.endpoint", ex.getPath());
    }
}
