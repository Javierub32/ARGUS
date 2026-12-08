# 0002. Guardar el estado de los archivos en H2 embebido

## Estado

Aceptado. Documentado el 08/12/2026.

## Contexto

ARGUS necesita recordar entre arranques qué archivos ha indexado y qué hash tenía cada uno. La primera versión guardaba un JSON por proyecto, con la informacion de todos sus archivos. Ese formato se usó al comienzo como prototipo inicial, pero no era adecuado para grandes repositorios de código, ya que cada escritura implicaba leer y escribir todo el archivo.

## Decisión

Usamos H2 en modo embebido para el estado de los archivos. H2 encaja con el backend Java mediante JDBC y Spring Data JPA. Guardamos el estado en `~/.argus/argus.mv.db`. El repositorio de Spring Data permite consultar archivos por proyecto e identificador y localizar los que ya no aparecen en el escaneo. [Documentación de H2](https://h2database.com/html/features.html).  [Configuración de ARGUS](../../src/main/resources/application.properties)

## Consecuencias

- El estado sobrevive a reinicios y queda disponible para la siguiente indexación incremental. [ADR 0005](0005-reindexar-archivos-mediante-sha-256.md)
- Al usar H2 con JDBC y Spring Data JPA, el CRUD a la base de datos se facilita en comparación a la versión anterior con JSON.
- El estado de los archivos no se mantiene entre dispositivos. Si se quiere indexar el mismo proyecto en otro equipo, se debe reindexar desde cero.
