package org.apache.axis.client.spring;

import org.apache.axis.AxisFault;
import org.apache.axis.client.Service;
import org.apache.axis.client.Stub;
import org.apache.axis.client.runtime.AxisClientConfig;
import org.apache.axis.client.runtime.AxisClientFactory;
import org.apache.axis.client.runtime.AxisClientInterceptor;
import org.apache.axis.client.runtime.AxisClientRuntime;
import org.apache.axis.client.runtime.AxisConfigurationException;
import org.apache.axis.client.yaml.AxisYamlConfigLoader;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = AxisClientSpringBootTest.TestApp.class)
class AxisClientSpringBootTest {

    @Configuration
    @EnableAutoConfiguration
    static class TestApp {
        @Bean
        public SampleOfficialStub sampleOfficialStub(AxisClientFactory axisClientFactory) {
            return axisClientFactory.createStub("sample", SampleOfficialStub.class);
        }

        // Unregistered classpath bean must NOT be auto-activated
        @Bean
        public AxisClientInterceptor unconfiguredClasspathInterceptor() {
            return new AxisClientInterceptor() {
                @Override
                public String name() {
                    return "unconfigured-classpath";
                }
            };
        }
    }

    public static class SampleOfficialStub extends Stub {
        public SampleOfficialStub() throws AxisFault {
            this(null);
        }

        public SampleOfficialStub(javax.xml.rpc.Service service) throws AxisFault {
            super.service = service != null ? service : new Service();
        }
    }

    @Autowired
    private AxisClientConfig springConfig;

    @Autowired
    private AxisClientRuntime runtime;

    @Autowired
    private AxisClientFactory factory;

    @Autowired
    private SampleOfficialStub stub;

    @Test
    void springBootAndStandaloneYamlProduceIdenticalConfigModel() throws Exception {
        AxisYamlConfigLoader loader = new AxisYamlConfigLoader(key -> null);
        AxisClientConfig yamlConfig = loader.loadFromClasspath("application.yml");

        assertEquals(yamlConfig, springConfig);
        assertEquals("http://localhost:8002/sample/services/SampleWS", factory.endpointOf("sample"));
        assertEquals(30000, factory.timeoutOf("sample"));
        assertFalse(factory.maintainSessionOf("sample"));

        assertNotNull(stub);
        assertEquals(30000, stub.getTimeout());
        assertEquals("http://localhost:8002/sample/services/SampleWS",
                stub._getProperty(javax.xml.rpc.Stub.ENDPOINT_ADDRESS_PROPERTY));

        // Only correlation is enabled (soap-trace is false, unconfigured-classpath is not activated)
        assertEquals(1, runtime.getInterceptors("sample").size());
        assertEquals("correlation", runtime.getInterceptors("sample").get(0).name());
    }

    @Test
    void springBootValidatesSameRulesAsStandaloneYaml() {
        new ApplicationContextRunner()
                .withUserConfiguration(AxisClientAutoConfiguration.class)
                .withPropertyValues(
                        "axis.clients.sample.endpoint=http://localhost:8002/ws",
                        "axis.interceptors.bad.class=java.lang.Runtime")
                .run(context -> {
                    assertNotNull(context.getStartupFailure());
                    Throwable root = context.getStartupFailure();
                    while (root.getCause() != null && !(root instanceof AxisConfigurationException)) {
                        root = root.getCause();
                    }
                    assertTrue(root instanceof AxisConfigurationException);
                    assertEquals("axis.interceptors.bad.class", ((AxisConfigurationException) root).getPath());
                });
    }
}
