# Proyecto autocontenido de `axis.jar`

Este directorio separa el codigo y los recursos propios del JAR `axis.jar`
de Apache Axis 1.4. Las fuentes de JAX-RPC, SAAJ, Axis Ant y XMLBeans no forman
parte de este proyecto; sus binarios necesarios para compilar permanecen en
`lib/`.

Es un proyecto Java de Eclipse listo para importar con
`File > Import > Existing Projects into Workspace`. Eclipse usa `src` como
carpeta de fuentes y `bin` como salida.

## Requisitos

- Ant 1.8 o posterior para ejecutar el build.
- Un compilador compatible con Java 1.4. La version 1.4.2 de `javac` es la
  opcion recomendada para reproducir el bytecode historico. El build solicita
  `-source 1.3 -target 1.3`, igual que el build original de Axis 1.4.

## Compilar y generar el JAR

Con `javac` disponible en `PATH`:

```bat
ant jar
```

Con un compilador especifico:

```bat
ant jar -Djavac.executable=C:\ruta\jdk1.4\bin\javac.exe
```

El build muestra las rutas usadas, borra la salida anterior, compila 636
fuentes de Axis, copia los recursos, sustituye la fecha/version en los
recursos i18n y genera `dist\axis.jar`.

La comparacion oficial de referencia es
`axis-1_4\lib\axis.jar` dentro de `C:\Users\paul\Downloads\axis-bin-1_4.zip`.
Contiene 780 entradas y bytecode Java 1.3 (`class major 47`). El manifest del
archivo publicado incluye la fecha y hora originales; el JAR recien generado
incluye metadatos de la ejecucion actual salvo que se configure
`-Dimplementation.version`. Para reproducir los valores del JAR oficial:

```bat
ant jar -Djavac.executable=C:\ruta\jdk1.4\bin\javac.exe ^
  "-Dbuild.time=Apr 22, 2006 (06:55:48 PDT)" ^
  "-Dimplementation.version=1.4 1855 April 22 2006"
```

El bytecode compilado con el JDK 1.4.2 indicado coincide byte a byte con
las 771 clases del JAR oficial. Los unicos contenidos variables son las dos
propiedades i18n con la fecha anterior y el manifest; los nombres de las 780
entradas no presentan faltantes ni extras.

Para borrar las salidas:

```bat
ant clean
```

## Alcance

Se omiten las diez implementaciones opcionales que no aparecen en el
`axis.jar` historico incluido en el repositorio:

- `ComProvider` y `COMBridge`.
- adaptadores IBM JSSE y SonicMQ.
- `JettyAxisServer`.
- cuatro serializadores XMLBeans.

Las dependencias externas estan aisladas en `lib/` y nunca se agregan al JAR
de salida. El build mantiene la separacion original entre `axis.jar`,
`jaxrpc.jar` y `saaj.jar`.
