# 0004. Detectar los archivos indexables por su contenido

## Estado

Aceptado. Documentado el 08/12/2026.

## Contexto

Un repositorio puede mezclar código, documentación y configuración con binarios, dependencias y artefactos generados. Una lista de extensiones permitidas dejaría fuera texto útil como `Dockerfile` o `Makefile` y tendría que ampliarse para cada formato. Leer todos los archivos completos solo para clasificarlos aumentaría el coste del escaneo.

## Decisión

Seleccionamos los archivos por su contenido y aplicamos primero exclusiones de ruta y tamaño:

1. `FileScanner` recorre el directorio de forma recursiva. Omite enlaces simbólicos, subdirectorios excluidos por nombre como `.git`, `target` y `node_modules`. Solo envía archivos regulares al detector. 
2. `FileContentDetector` descarta los archivos que superan un tamaño máximo de **3 MiB**  y, para los demás, lee hasta **64 KiB** como muestra.
3. La muestra debe superar tres comprobaciones: ausencia de firmas binarias conocidas, ausencia de bytes nulos y decodificación estricta como UTF-8. [Detector de contenido](../../src/main/java/es/javierub/argus/indexing/FileContentDetector.java)

## Consecuencias

- El filtro admite texto UTF-8 con extensión desconocida o sin extensión. El lenguaje se considera después, al elegir la estrategia de fragmentación. [ADR 0006](0006-fragmentar-java-con-tree-sitter.md)
- El filtro podría dejar pasar archivos con una firma binaria desconocida.
- El filtro nos permite descartar archivos grandes y binarios sin leerlos completamente, ahorrando tener que hacer una lista con todas las extensiones compatibles.
