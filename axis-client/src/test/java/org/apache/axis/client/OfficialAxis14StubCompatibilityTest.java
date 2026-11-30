package org.apache.axis.client;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import org.apache.axis.AxisFault;
import org.apache.axis.EngineConfiguration;
import org.apache.axis.attachments.AttachmentPart;
import org.apache.axis.client.runtime.AxisClientConfig;
import org.apache.axis.client.runtime.AxisClientExchange;
import org.apache.axis.client.runtime.AxisClientFactory;
import org.apache.axis.client.runtime.AxisClientInterceptor;
import org.apache.axis.client.runtime.AxisEndpointConfig;
import org.apache.axis.client.runtime.AxisInterceptorConfig;
import org.apache.axis.client.runtime.AxisInterceptorRegistry;
import org.apache.axis.client.runtime.CorrelationInterceptor;
import org.apache.axis.client.runtime.SoapTraceInterceptor;
import org.apache.axis.configuration.BasicClientConfig;
import org.apache.axis.configuration.EngineConfigurationFactoryDefault;
import org.apache.axis.description.OperationDesc;
import org.apache.axis.description.ParameterDesc;
import org.apache.axis.handlers.LogHandler;
import org.apache.axis.message.SOAPHeaderElement;
import org.apache.axis.soap.SOAPConstants;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import javax.activation.DataHandler;
import javax.mail.util.ByteArrayDataSource;
import javax.xml.namespace.QName;
import javax.xml.rpc.ParameterMode;
import javax.xml.rpc.ServiceException;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Vector;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class OfficialAxis14StubCompatibilityTest {

    private HttpServer server;
    private String baseUrl;
    private final AtomicReference<String> lastRequestBody = new AtomicReference<String>();
    private final AtomicReference<String> lastSoapAction = new AtomicReference<String>();
    private final AtomicReference<String> lastCorrelationHeader = new AtomicReference<String>();
    private final AtomicReference<String> nextResponseBody = new AtomicReference<String>();
    private final AtomicReference<String> nextResponseContentType = new AtomicReference<String>("text/xml; charset=utf-8");
    private final AtomicReference<Integer> nextStatusCode = new AtomicReference<Integer>(Integer.valueOf(200));

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/services/SampleWS", new HttpHandler() {
            @Override
            public void handle(HttpExchange exchange) throws IOException {
                lastSoapAction.set(exchange.getRequestHeaders().getFirst("SOAPAction"));
                lastCorrelationHeader.set(exchange.getRequestHeaders().getFirst("X-Correlation-ID"));
                ByteArrayOutputStream reqBytes = new ByteArrayOutputStream();
                byte[] buf = new byte[4096];
                try (InputStream in = exchange.getRequestBody()) {
                    int n;
                    while ((n = in.read(buf)) != -1) {
                        reqBytes.write(buf, 0, n);
                    }
                }
                lastRequestBody.set(new String(reqBytes.toByteArray(), StandardCharsets.UTF_8));

                byte[] resp = nextResponseBody.get().getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", nextResponseContentType.get());
                exchange.sendResponseHeaders(nextStatusCode.get().intValue(), resp.length);
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(resp);
                }
            }
        });
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/services/SampleWS";
    }

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    /**
     * Official Apache Axis 1.4 generated stub pattern (no fork-specific constructors/methods).
     */
    public static class OfficialSampleStub extends Stub {
        private static final OperationDesc[] _operations = new OperationDesc[1];

        static {
            OperationDesc oper = new OperationDesc();
            oper.setName("echoVector");
            ParameterDesc param = new ParameterDesc(
                    new QName("", "input"),
                    ParameterDesc.IN,
                    new QName("http://www.w3.org/2001/XMLSchema", "string"),
                    String.class, false, false);
            oper.addParameter(param);
            oper.setReturnType(new QName("http://xml.apache.org/xml-soap", "Vector"));
            oper.setReturnClass(Vector.class);
            oper.setReturnQName(new QName("", "echoVectorReturn"));
            oper.setStyle(org.apache.axis.constants.Style.RPC);
            oper.setUse(org.apache.axis.constants.Use.ENCODED);
            _operations[0] = oper;
        }

        public OfficialSampleStub() throws AxisFault {
            this(null);
        }

        public OfficialSampleStub(javax.xml.rpc.Service service) throws AxisFault {
            if (service == null) {
                super.service = new Service();
            } else {
                super.service = service;
            }
            ((Service) super.service).setTypeMappingVersion("1.2");
        }

        @SuppressWarnings("rawtypes")
        public Vector echoVector(String input) throws java.rmi.RemoteException {
            if (super.cachedEndpoint == null) {
                throw new org.apache.axis.NoEndPointException();
            }
            Call _call = createCall();
            _call.setOperation(_operations[0]);
            _call.setUseSOAPAction(true);
            _call.setSOAPActionURI("urn:sample:echoVector");
            _call.setSOAPVersion(SOAPConstants.SOAP11_CONSTANTS);
            _call.setOperationName(new QName("urn:sample", "echoVector"));
            setRequestHeaders(_call);
            setAttachments(_call);
            Object _resp = _call.invoke(new Object[]{input});
            if (_resp instanceof java.rmi.RemoteException) {
                throw (java.rmi.RemoteException) _resp;
            }
            return (Vector) _resp;
        }

        private Call createCall() throws java.rmi.RemoteException {
            try {
                Call _call = super._createCall();
                if (super.maintainSessionSet) {
                    _call.setMaintainSession(super.maintainSession);
                }
                if (super.cachedTimeout != null) {
                    _call.setTimeout(super.cachedTimeout);
                }
                if (super.cachedEndpoint != null) {
                    _call.setTargetEndpointAddress(super.cachedEndpoint);
                }
                if (super.cachedPortName != null) {
                    _call.setPortName(super.cachedPortName);
                }
                return _call;
            } catch (Throwable t) {
                throw new AxisFault("Failure trying to get the Call object", t);
            }
        }
    }

    @Test
    void noWsddOrServiceLoaderOnClasspath() {
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        assertNull(cl.getResource("org/apache/axis/client/client-config.wsdd"));
        assertNull(cl.getResource("META-INF/services/org.apache.axis.EngineConfigurationFactory"));
        assertThrows(ClassNotFoundException.class, () ->
                Class.forName("org.apache.axis.deployment.wsdd.WSDDDocument"));
        assertThrows(ClassNotFoundException.class, () ->
                Class.forName("org.apache.axis.configuration.FileProvider"));
        assertThrows(ClassNotFoundException.class, () ->
                Class.forName("org.apache.axis.WSDDEngineConfiguration"));

        EngineConfiguration engineConfig = EngineConfigurationFactoryDefault.newFactory(null).getClientEngineConfig();
        assertTrue(engineConfig instanceof BasicClientConfig);
    }

    @Test
    void officialNoArgStubWorksWithRpcEncodedVectorXsiTypeSoapActionAndHeaders() throws Exception {
        nextResponseBody.set(
                "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                        + "<soapenv:Envelope xmlns:soapenv=\"http://schemas.xmlsoap.org/soap/envelope/\""
                        + " xmlns:xsd=\"http://www.w3.org/2001/XMLSchema\""
                        + " xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\""
                        + " xmlns:soapenc=\"http://schemas.xmlsoap.org/soap/encoding/\""
                        + " xmlns:ns1=\"http://xml.apache.org/xml-soap\">"
                        + "<soapenv:Body>"
                        + "<ns2:echoVectorResponse xmlns:ns2=\"urn:sample\" soapenv:encodingStyle=\"http://schemas.xmlsoap.org/soap/encoding/\">"
                        + "<echoVectorReturn xsi:type=\"ns1:Vector\">"
                        + "<item xsi:type=\"xsd:string\">hola</item>"
                        + "<item xsi:type=\"xsd:int\">42</item>"
                        + "</echoVectorReturn>"
                        + "</ns2:echoVectorResponse>"
                        + "</soapenv:Body>"
                        + "</soapenv:Envelope>");

        OfficialSampleStub stub = new OfficialSampleStub();
        stub._setProperty(javax.xml.rpc.Stub.ENDPOINT_ADDRESS_PROPERTY, baseUrl);
        stub.setTimeout(30000);
        stub.setHeader(new SOAPHeaderElement("urn:test", "ClientHeader", "abc-123"));

        @SuppressWarnings("rawtypes")
        Vector result = stub.echoVector("ping");

        assertEquals(2, result.size());
        assertEquals("hola", result.get(0));
        assertEquals(Integer.valueOf(42), result.get(1));
        assertEquals("\"urn:sample:echoVector\"", lastSoapAction.get());
        assertTrue(lastRequestBody.get().contains("ClientHeader"));
        assertTrue(lastRequestBody.get().contains("abc-123"));
    }

    @Test
    void factoryCreatesOfficialStubWithOrderedInterceptorsAndTraceLogging() throws Exception {
        nextResponseBody.set(
                "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                        + "<soapenv:Envelope xmlns:soapenv=\"http://schemas.xmlsoap.org/soap/envelope/\""
                        + " xmlns:xsd=\"http://www.w3.org/2001/XMLSchema\""
                        + " xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\""
                        + " xmlns:ns1=\"http://xml.apache.org/xml-soap\">"
                        + "<soapenv:Body>"
                        + "<ns2:echoVectorResponse xmlns:ns2=\"urn:sample\" soapenv:encodingStyle=\"http://schemas.xmlsoap.org/soap/encoding/\">"
                        + "<echoVectorReturn xsi:type=\"ns1:Vector\">"
                        + "<item xsi:type=\"xsd:string\">ok</item>"
                        + "</echoVectorReturn>"
                        + "</ns2:echoVectorResponse>"
                        + "</soapenv:Body>"
                        + "</soapenv:Envelope>");

        final List<String> order = new ArrayList<String>();
        AxisInterceptorRegistry registry = AxisInterceptorRegistry.builder()
                .register("first", () -> new AxisClientInterceptor() {
                    @Override public String name() { return "first"; }
                    @Override public void before(AxisClientExchange ex) { order.add("before:first"); }
                    @Override public void after(AxisClientExchange ex) { order.add("after:first"); }
                })
                .register("correlation", CorrelationInterceptor::new)
                .register("soap-trace", SoapTraceInterceptor::new)
                .build();

        AxisEndpointConfig endpointConfig = new AxisEndpointConfig(
                baseUrl, 15000, false, Arrays.asList("first", "correlation", "soap-trace"));
        Map<String, Object> traceProps = new LinkedHashMap<String, Object>();
        traceProps.put("logger", "org.apache.axis.client.soap.SampleWS");
        traceProps.put("level", "TRACE");

        AxisClientConfig config = new AxisClientConfig(
                Collections.singletonMap("sample", endpointConfig),
                Collections.singletonMap("soap-trace", new AxisInterceptorConfig(true, traceProps)));

        Logger traceLogger = (Logger) LoggerFactory.getLogger("org.apache.axis.client.soap.SampleWS");
        Level previousLevel = traceLogger.getLevel();
        traceLogger.setLevel(Level.TRACE);
        ListAppender<ILoggingEvent> appender = new ListAppender<ILoggingEvent>();
        appender.start();
        traceLogger.addAppender(appender);

        try {
            AxisClientFactory factory = new AxisClientFactory(config, registry);
            OfficialSampleStub stub = factory.createStub("sample", OfficialSampleStub.class);
            assertEquals(15000, stub.getTimeout());

            Vector<?> res = stub.echoVector("hello");
            assertEquals(Collections.singletonList("ok"), res);
            assertNotNull(lastCorrelationHeader.get());
            assertEquals(Arrays.asList("before:first", "after:first"), order);

            boolean hasStart = false;
            boolean hasEnd = false;
            for (ILoggingEvent event : appender.list) {
                if (event.getFormattedMessage().contains("AXIS SOAP MESSAGE START")) hasStart = true;
                if (event.getFormattedMessage().contains("AXIS SOAP MESSAGE END")) hasEnd = true;
            }
            assertTrue(hasStart && hasEnd, "Expected TRACE SOAP separators");

            appender.list.clear();
            traceLogger.setLevel(Level.INFO);
            stub.echoVector("hello2");
            assertTrue(appender.list.isEmpty(), "Expected no SOAP trace output when TRACE is disabled");
        } finally {
            traceLogger.detachAppender(appender);
            traceLogger.setLevel(previousLevel);
        }
    }

    @Test
    void soapFaultThrowsAxisFaultAndInvokesAfterWithFaultInExchange() throws Exception {
        nextStatusCode.set(Integer.valueOf(500));
        nextResponseBody.set(
                "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                        + "<soapenv:Envelope xmlns:soapenv=\"http://schemas.xmlsoap.org/soap/envelope/\">"
                        + "<soapenv:Body>"
                        + "<soapenv:Fault>"
                        + "<faultcode>soapenv:Server</faultcode>"
                        + "<faultstring>Boom fault</faultstring>"
                        + "</soapenv:Fault>"
                        + "</soapenv:Body>"
                        + "</soapenv:Envelope>");

        final AtomicReference<AxisFault> capturedFault = new AtomicReference<AxisFault>();
        AxisInterceptorRegistry registry = AxisInterceptorRegistry.builder()
                .register("capture", () -> new AxisClientInterceptor() {
                    @Override public String name() { return "capture"; }
                    @Override public void after(AxisClientExchange ex) { capturedFault.set(ex.getSoapFault()); }
                })
                .build();

        AxisEndpointConfig endpointConfig = new AxisEndpointConfig(
                baseUrl, 5000, false, Collections.singletonList("capture"));
        AxisClientFactory factory = new AxisClientFactory(
                new AxisClientConfig(Collections.singletonMap("sample", endpointConfig), null),
                registry);

        OfficialSampleStub stub = factory.createStub("sample", OfficialSampleStub.class);
        AxisFault fault = assertThrows(AxisFault.class, () -> stub.echoVector("fail"));
        assertEquals("Boom fault", fault.getFaultString());
        assertNotNull(capturedFault.get());
        assertEquals("Boom fault", capturedFault.get().getFaultString());
    }

    @Test
    void transportFailureInvokesOnErrorInReverseOrder() {
        final List<String> errors = new ArrayList<String>();
        AxisInterceptorRegistry registry = AxisInterceptorRegistry.builder()
                .register("one", () -> new AxisClientInterceptor() {
                    @Override public String name() { return "one"; }
                    @Override public void onError(AxisClientExchange ex, Throwable t) { errors.add("error:one"); }
                })
                .register("two", () -> new AxisClientInterceptor() {
                    @Override public String name() { return "two"; }
                    @Override public void onError(AxisClientExchange ex, Throwable t) { errors.add("error:two"); }
                })
                .build();

        AxisEndpointConfig endpointConfig = new AxisEndpointConfig(
                "http://127.0.0.1:1/unreachable", 1000, false, Arrays.asList("one", "two"));
        AxisClientFactory factory = new AxisClientFactory(
                new AxisClientConfig(Collections.singletonMap("sample", endpointConfig), null),
                registry);

        OfficialSampleStub stub = factory.createStub("sample", OfficialSampleStub.class);
        assertThrows(AxisFault.class, () -> stub.echoVector("fail"));
        assertEquals(Arrays.asList("error:two", "error:one"), errors);
    }

    @Test
    void mimeAttachmentIsSentOverWire() throws Exception {
        nextResponseBody.set(
                "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                        + "<soapenv:Envelope xmlns:soapenv=\"http://schemas.xmlsoap.org/soap/envelope/\""
                        + " xmlns:xsd=\"http://www.w3.org/2001/XMLSchema\""
                        + " xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\">"
                        + "<soapenv:Body>"
                        + "<echoStringResponse xmlns=\"urn:attach\">"
                        + "<return xsi:type=\"xsd:string\">received</return>"
                        + "</echoStringResponse>"
                        + "</soapenv:Body>"
                        + "</soapenv:Envelope>");

        Service service = new Service();
        Call call = (Call) service.createCall();
        call.setTargetEndpointAddress(baseUrl);
        call.setOperationName(new QName("urn:attach", "echoString"));
        call.addParameter("msg", new QName("http://www.w3.org/2001/XMLSchema", "string"), ParameterMode.IN);
        call.setReturnType(new QName("http://www.w3.org/2001/XMLSchema", "string"));

        AttachmentPart part = new AttachmentPart(new DataHandler(
                new ByteArrayDataSource("adjunto-contenido".getBytes(StandardCharsets.UTF_8), "text/plain")));
        call.addAttachmentPart(part);

        Object res = call.invoke(new Object[]{"hola"});
        assertEquals("received", res);
        assertTrue(lastRequestBody.get().contains("adjunto-contenido"));
    }

    @Test
    void logHandlerWarnsWhenTraceIsDisabled() throws ServiceException {
        Logger logHandlerLogger = (Logger) LoggerFactory.getLogger(LogHandler.class);
        Level prev = logHandlerLogger.getLevel();
        logHandlerLogger.setLevel(Level.INFO);
        ListAppender<ILoggingEvent> appender = new ListAppender<ILoggingEvent>();
        appender.start();
        logHandlerLogger.addAppender(appender);
        try {
            LogHandler handler = new LogHandler();
            handler.init();
            assertFalse(appender.list.isEmpty());
            assertEquals(Level.WARN, appender.list.get(0).getLevel());
        } finally {
            logHandlerLogger.detachAppender(appender);
            logHandlerLogger.setLevel(prev);
        }
    }

    @Test
    void multipleFactoriesAreIsolatedWithoutGlobalState() {
        AxisClientFactory f1 = new AxisClientFactory(
                new AxisClientConfig(Collections.singletonMap("a",
                        new AxisEndpointConfig("http://localhost:8001/a", 1000, false, null)), null),
                AxisInterceptorRegistry.empty());
        AxisClientFactory f2 = new AxisClientFactory(
                new AxisClientConfig(Collections.singletonMap("a",
                        new AxisEndpointConfig("http://localhost:8002/b", 2000, true, null)), null),
                AxisInterceptorRegistry.empty());

        assertEquals("http://localhost:8001/a", f1.endpointOf("a"));
        assertEquals(1000, f1.timeoutOf("a"));
        assertEquals("http://localhost:8002/b", f2.endpointOf("a"));
        assertEquals(2000, f2.timeoutOf("a"));
    }
}
