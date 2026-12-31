# 0009. Distribuir ARGUS como ejecutable nativo mediante GraalVM

## Estado

Aceptado. Documentado el 30/12/2026.

## Contexto

La extensión de Visual Studio Code necesita descargar y ejecutar el backend de ARGUS en el equipo del usuario. Distribuir la aplicación mediante un JAR requeriría que el usuario tuviese instalada una versión compatible de Java.

En caso de usar una imagen de Docker, el usuario necesitaría tener Docker Desktop encendido solo para esto, consumiento mucha RAM.

Además, la segmentación del código Java mediante Tree-sitter requiere bibliotecas nativas que deben poder localizarse independientemente del directorio desde el que se ejecute ARGUS. [ADR 0006](0006-fragmentar-java-con-tree-sitter.md)

## Decisión

Usamos GraalVM Native Image para compilar ARGUS como un ejecutable nativo para Windows x64. Con Maven automatizamos la generación de un archivo ZIP que contiene el ejecutable y las bibliotecas necesarias para su funcionamiento.

Localizamos las bibliotecas tomando como referencia la ubicación del ejecutable y almacenamos los datos del usuario en `~/.argus` por defecto. Ambas ubicaciones pueden configurarse mediante variables de entorno.

## Consecuencias

- El usuario puede ejecutar ARGUS sin tener que instalar Java.
- El ejecutable tiene un consumo de memoria RAM menor al del JAR.
- Podemos actualizar el backend sin perder los proyectos indexados ni los datos almacenados.
- La compilación nativa requiere más tiempo y recursos que la generación de un JAR.
- Incorporar nuevas llamadas nativas o clases que utilicen reflexión puede requerir actualizar los metadatos de GraalVM y comprobar su funcionamiento en el ejecutable.