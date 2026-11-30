# Apache Axis 1.4 client — edición modernizada

Fork centrado en el **cliente Java de Apache Axis 1.4** y su generador **WSDL2Java**.
Conserva la compatibilidad binaria y de protocolo con clientes y stubs generados por Apache Axis 1.4 oficial, eliminando WSDD, `ServiceLoader`/discovery dinámico y dependencias legadas de servidor.

## Base histórica y migraciones

Este repositorio parte del código de **Apache Axis 1.4** e incluye la evolución consolidada hasta el commit `4be223c`:

- Migración mínima del código fuente a Java 6, 7 y 8.
- Conversión del proyecto a **Maven** y normalización de la estructura estándar (`src/main/java`, `src/main/resources`).
- Eliminación de librerías y clases de servidor no necesarias para el cliente.
- Retirada de **Commons Discovery** y sustitución de **Commons Logging** por **SLF4J**.
- Mejoras en el código generado por **WSDL2Java** (genéricos en colecciones, `serialVersionUID = 1L`, `equals`/`hashCode`, helpers en stubs).
- Cambio de codificación del proyecto a **UTF-8**.
- Logging SOAP request/response mediante SLF4J (`LogHandler` a nivel `TRACE`, sin serializar XML cuando `TRACE` está deshabilitado, sin escritura directa a consola/archivos, con separadores y advertencia si `TRACE` está deshabilitado).

Sobre esa base, la modernización de configuración y pipeline agrega tres módulos Maven:

| Módulo | Artefacto | Responsabilidad |
| --- | --- | --- |
| `axis-client` | `org.apache.axis:axis-client` | Runtime cliente puro (`target/axis.jar`), WSDL2Java, API de interceptores (`AxisClientInterceptor`, `AxisClientRuntime`, `AxisClientFactory`). **Sin Spring ni dependencias YAML.** |
| `axis-client-yaml` | `org.apache.axis:axis-client-yaml` | Carga segura de YAML standalone (`AxisYamlConfigLoader`) con Jackson YAML, validación estricta y `${VARIABLE:valor}`. |
| `axis-client-spring-boot` | `org.apache.axis:axis-client-spring-boot` | Integración opcional con Spring Boot mediante `@ConfigurationProperties(prefix = "axis")` y auto-configuración de `AxisClientFactory`. |

## Decisiones de arquitectura y eliminaciones

- **Sin WSDD en cliente**: se eliminaron `client-config.wsdd`, `axis.ClientConfigFile`, `FileProvider`, `XMLStringProvider`, `DirProvider`, `WSDDEngineConfiguration` y el paquete `org.apache.axis.deployment.wsdd`.
- **Sin `ServiceLoader` ni discovery dinámico**: se eliminó la resolución por `META-INF/services`, `Class.forName` y selección por propiedades de clase (`AxisProperties.newInstance`).
- **Configuración programática explícita**: `EngineConfigurationFactoryDefault` entrega directamente `BasicClientConfig` (`HTTPSender` sobre HTTP/HTTPS, `disablePrettyXML=true`, `enableNamespacePrefixOptimization=false`) sin leer recursos del JAR.
- **Sin carga de clases desde YAML**: el YAML únicamente activa, ordena y configura nombres registrados explícitamente en `AxisInterceptorRegistry`. Las claves `class`, `className`, `type`, `impl`, `implementation` y las etiquetas YAML personalizadas/Java (`!!`) son rechazadas.
- **No combinar dos `axis.jar` en el mismo classloader**: este fork conserva los paquetes `org.apache.axis.*` para mantener compatibilidad con stubs oficiales; incluir el `axis.jar` oficial de Apache y este `axis.jar` en el mismo cargador de clases provoca conflictos dependientes del orden del classpath.

## Registro explícito e interceptores tipados

`AxisClientInterceptor` reemplaza la semántica acoplada a `getPastPivot()` con un modelo middleware/decorador:

- `before(AxisClientExchange)` se ejecuta en orden configurado (`0 .. n-1`).
- `after(AxisClientExchange)` se ejecuta en **orden inverso** (`n-1 .. 0`) para preservar la semántica middleware/decorador.
- `onError(AxisClientExchange, Throwable)` se ejecuta en orden inverso ante fallos de transporte o de interceptores.

```java
AxisInterceptorRegistry registry =
    AxisInterceptorRegistry.builder()
        .register("correlation", CorrelationInterceptor::new)
        .register("soap-trace", SoapTraceInterceptor::new)
        .build();
```

Interceptores incluidos en `axis-client`:
- `correlation` (`CorrelationInterceptor`): propaga o genera el encabezado HTTP configurado (por defecto `X-Correlation-ID`).
- `soap-trace` (`SoapTraceInterceptor`): registra request/response SOAP vía SLF4J únicamente cuando el nivel configurado (por defecto `TRACE`) está habilitado.

## Uso con stubs oficiales de Apache Axis 1.4

Los stubs generados por Apache Axis 1.4 oficial funcionan sin regeneración ni modificaciones:

```java
// 1. Uso directo legado (sin WSDD ni client-config.wsdd)
SampleWSSoapBindingStub stub = new SampleWSSoapBindingStub();
stub._setProperty(Stub.ENDPOINT_ADDRESS_PROPERTY, "http://servidor/servicio");
stub.setTimeout(30000);

// 2. Creación tipada mediante AxisClientFactory
SampleWSSoapBindingStub managedStub =
    axisClientFactory.createStub("sample", SampleWSSoapBindingStub.class);

// 3. Creación explícita con Service
Service service = axisClientFactory.createService("sample");
SampleWSSoapBindingStub manualStub = new SampleWSSoapBindingStub(service);
manualStub._setProperty(Stub.ENDPOINT_ADDRESS_PROPERTY, axisClientFactory.endpointOf("sample"));
manualStub.setTimeout(axisClientFactory.timeoutOf("sample"));
```

## Configuración YAML standalone y Spring Boot

Ambos módulos comparten el mismo archivo `application.yml` y producen exactamente el mismo modelo `AxisClientConfig`:

```yaml
server:
  port: 8080

spring:
  application:
    name: sample-consumer

axis:
  clients:
    sample:
      endpoint: ${SAMPLE_ENDPOINT:http://localhost:8002/sample/services/SampleWS}
      timeout-ms: 30000
      maintain-session: false
      interceptors:
        - correlation
        - soap-trace

  interceptors:
    correlation:
      enabled: true
      header: X-Correlation-ID

    soap-trace:
      enabled: ${AXIS_SOAP_TRACE:false}
      logger: org.apache.axis.client.soap.SampleWS
      level: TRACE
```

### Standalone (`axis-client-yaml`)

```java
AxisYamlConfigLoader loader = new AxisYamlConfigLoader();
AxisClientConfig config = loader.loadFromClasspath("application.yml");
AxisClientFactory factory = new AxisClientFactory(config, registry);
```

### Spring Boot opcional (`axis-client-spring-boot`)

`AxisClientAutoConfiguration` enlaza `axis.*` con `@ConfigurationProperties(prefix = "axis")` mediante `AxisClientProperties`, valida con las mismas reglas que el cargador standalone y registra `AxisClientConfig`, `AxisInterceptorRegistry`, `AxisClientRuntime` y `AxisClientFactory`. No auto-activa interceptores presentes en el classpath si no están explícitamente configurados.

```java
@Bean
public SampleWSSoapBindingStub sampleStub(AxisClientFactory axisClientFactory) {
    return axisClientFactory.createStub("sample", SampleWSSoapBindingStub.class);
}
```

## Guía de migración desde Axis 1.4

| Mecanismo legado | Reemplazo en esta edición |
| --- | --- |
| `client-config.wsdd` | Configuración programática (`AxisClientConfig` / `BasicClientConfig`), `axis-client-yaml` o `application.yml` en Spring Boot. |
| `-Daxis.ClientConfigFile=...` | Eliminado. Use `AxisYamlConfigLoader.load(Path)` o `@ConfigurationProperties(prefix = "axis")`. |
| Handlers JAX-RPC / `BasicHandler` en WSDD | `AxisClientInterceptor` registrado explícitamente en `AxisInterceptorRegistry` y activado por cliente en `axis.clients.<nombre>.interceptors`. |
| `LogHandler.writeToConsole` / `LogHandler.fileName` | Eliminados. Configure su backend SLF4J (Logback, Log4j 2) y use `soap-trace` o `LogHandler` a nivel `TRACE`. |

## Capacidades conservadas vs eliminadas

- **Conservadas**: paquetes `org.apache.axis.*`, SOAP 1.1/1.2, RPC/encoded, JAX-RPC (`Service`, `Call`, `Stub`), `SOAPFault`/`AxisFault`, headers SOAP y HTTP, attachments MIME/SwA, `TypeMapping` cliente (`apachesoap:Vector` con `xsi:type`), generador `WSDL2Java` y compatibilidad sin backend SLF4J.
- **Eliminadas**: infraestructura de servidor, servlets, JMS, CORBA/EJB/RMI, `client-config.wsdd`, `FileProvider`, `XMLStringProvider`, `WSDDEngineConfiguration`, `org.apache.axis.deployment.wsdd`, `ServiceLoader` y discovery dinámico por classpath.

## Compilación y pruebas

Requisitos: **JDK 8+** y **Maven 3.6+**.

```powershell
mvn clean test
mvn clean package
```

El artefacto principal queda en `axis-client\target\axis.jar`.

## Licencia y atribución

Este fork deriva de Apache Axis 1.4 y conserva [`LICENSE`](LICENSE) y [`NOTICE`](NOTICE).
