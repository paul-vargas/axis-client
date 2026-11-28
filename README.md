# Apache Axis 1.4 client — edición modernizada

Fork centrado en el **cliente Java de Apache Axis 1.4** y en su generador
**WSDL2Java**. El objetivo de este repositorio es facilitar la compilación y el
uso de `axis.jar` con Maven y JDK modernos, sin cambiar el protocolo ni las APIs
SOAP/JAX-RPC que consumen los clientes existentes.

El proyecto se basa en el `axis.jar` publicado originalmente por el proyecto
Apache Axis 1.4. La variante histórica completa queda representada por el
commit inicial de este repositorio; los cambios posteriores modernizan el código
cliente, el empaquetado y la salida de WSDL2Java. Este repositorio **no es una
distribución oficial de Apache** ni reemplaza el mantenimiento o el soporte del
proyecto original.

## Relación con Apache Axis 1.4

Esta edición conserva:

- Los paquetes `org.apache.axis.*`.
- El modelo SOAP 1.1/SOAP 1.2 y JAX-RPC del Axis 1.4 original.
- La interoperabilidad con clientes, stubs y servicios generados para Axis 1.4.
- Los artefactos externos de JAX-RPC, SAAJ, WSDL4J, Activation y Mail como
  dependencias separadas.

Por tanto, debe considerarse una **alternativa modernizada al `axis.jar`
original**, no una nueva versión de Axis. La funcionalidad implementada en
`org.apache.axis` mantiene esa identidad para poder sustituir el JAR en
aplicaciones legadas.

No se deben incluir a la vez el `axis.jar` oficial y el generado por este
repositorio dentro del mismo cargador de clases: ambos contienen las mismas
clases plenamente cualificadas y podrían producir comportamientos dependientes
del orden del classpath. Sí puede reutilizarse la distribución original para
obtener componentes complementarios o comparar clientes:

- Dependencias como `jaxrpc.jar` y `saaj.jar`.
- WSDLs y configuración existentes.
- Clientes o stubs previamente generados.
- Clientes generados con esta edición y ejecutados, cuando sean compatibles con
  las versiones de Java usadas, con las APIs del Axis 1.4 original.

Para una aplicación nueva es preferible elegir una sola variante de
`org.apache.axis` en todo el classloader.

## Diferencias principales

| Área | Axis 1.4 original | Esta edición |
| --- | --- | --- |
| Construcción | Ant y dependencias históricas incluidas en `lib/` | Maven y dependencias resueltas desde repositorios Maven |
| Nivel de Java del proyecto | Código y bytecode históricos | Compilación objetivo Java 8 |
| Alcance | JAR completo con componentes cliente, servidor y extensiones opcionales | Núcleo cliente de Axis y herramientas necesarias para WSDL2Java |
| Registro | Commons Logging/Discovery | SLF4J API |
| Colecciones generadas | Tipos crudos (`Vector`, `HashMap`) | Tipos genéricos cuando el contrato permite conocer el componente; `Object` cuando no está definido |
| Beans generados | Sin `serialVersionUID` estable | `serialVersionUID = 1L` |
| `equals`/`hashCode` | Implementación histórica | Comparaciones de coma flotante, colecciones profundas y composición de hash modernas |
| Stubs generados | Repetición de configuración y vectores paralelos | Metadatos de operación y mapeos encapsulados en helpers tipados |
| Compatibilidad con Jakarta EE | Usa JAX-RPC/SAAJ de paquetes `javax.*` | Sin cambios: continúa siendo una edición `javax.*` |

El recorte a cliente elimina componentes del JAR oficial que no son necesarios
para esta finalidad, incluyendo infraestructura de servidor, servlet, JMS,
CORBA/EJB/RMI, monitorización y varios adaptadores opcionales. No se
distribuyen los JARs históricos ni extensiones propietarias desde `lib/`.

### Posibles beneficios

- Construcción reproducible con un único `pom.xml`.
- Menor dependencia de binarios heredados almacenados en el repositorio.
- Integración sencilla con IDEs y pipelines que ya usan Maven.
- Compatibilidad con compiladores y JDK actuales mediante bytecode Java 8.
- Clientes WSDL2Java más legibles y con mejor tipado de colecciones y beans.
- Integración del registro con Logback, Log4j 2 u otro backend SLF4J elegido por
  la aplicación.
- Posibilidad de reutilizar el runtime oficial de Axis 1.4 para código
  generado, manteniendo separados el generador moderno y el runtime legado.

Estas mejoras no convierten Axis 1.4 en una pila SOAP moderna ni solucionan por
sí mismas vulnerabilidades históricas. Axis 1.4 está retirado y debe evaluarse
su uso en aplicaciones heredadas dentro de un entorno controlado.

## Requisitos

- JDK 8 o posterior.
- Maven 3.6 o posterior.
- Una implementación SLF4J en la aplicación si se desean registros en
  ejecución; el API de SLF4J ya está declarada como dependencia.

## Compilar

```powershell
mvn clean package
```

El artefacto se genera en:

```text
target\axis.jar
```

El proyecto conserva las dependencias JAX-RPC, SAAJ y WSDL4J fuera del JAR. Al
generar clientes, se deben incluir estas dependencias en el classpath o en el
proyecto consumidor:

```powershell
mvn dependency:copy-dependencies "-DoutputDirectory=target\lib"
```

Para usar esta edición desde otro proyecto Maven sin publicar un artefacto en un
repositorio remoto, puede instalarse localmente:

```powershell
mvn clean install
```

## Usar WSDL2Java

Ejemplo en Windows con las dependencias copiadas:

```powershell
java -cp "target\classes;target\lib\*" org.apache.axis.wsdl.WSDL2Java `
  -o generated-client ruta\servicio.wsdl
```

Después puede compilarse el cliente con Java 8 o posterior junto con `axis.jar`
de este repositorio y sus dependencias. WSDL2Java conserva los metadatos del
WSDL; por ejemplo, una colección declarada como `apachesoap:Vector` de
elementos `xsd:anyType` se genera como `Vector<Object>`, aunque sus elementos
puedan deserializarse en tipos concretos cuando la respuesta SOAP incluye el
`xsi:type` correspondiente.

## Licencia y atribución

Este fork deriva del código Apache Axis 1.4 y conserva sus archivos
[`LICENSE`](LICENSE) y [`NOTICE`](NOTICE). Apache y Axis son marcas o proyectos
de sus respectivos propietarios; esta edición no implica afiliación, respaldo
ni soporte por parte de la Apache Software Foundation.
