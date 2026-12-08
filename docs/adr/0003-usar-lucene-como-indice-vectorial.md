# 0003. Usar Apache Lucene como índice vectorial embebido

## Estado

Aceptado. Documentado el 08/12/2026.

## Contexto

La búsqueda semántica necesita recuperar los fragmentos cuyos embeddings sean más similares al de la pregunta y devolver el texto, la ruta y las líneas. Una opción era guardar los vectores como datos ordinarios y calcular las similitudes desde la aplicación. PostgreSQL con pgvector ofrecía otra vía de búsqueda vectorial, a cambio de añadir un servidor al entorno local.

## Decisión

Usamos Apache Lucene embebido porque proporciona campos vectoriales y consultas de vecinos más próximos en una biblioteca Java que podemos usar sin tener que desplegar un servidor adicional. Mantenemos un índice en disco por proyecto en `~/.argus/chunks/<projectId>` con la configuración predeterminada. Cada documento del índice representa un fragmento, guarda el texto y sus referencias y compara los embeddings con similitud coseno. [API de Lucene 10.5.1](https://lucene.apache.org/core/10_5_1/core/allclasses-index.html)

## Consecuencias

- Lucene reúne las operaciones de búsqueda por similitud y la lectura de las referencias del resultado en el mismo índice. El backend puede usar esas operaciones sin desplegar una base de datos adicional.
- El uso de una base de datos vectorial como Lucene permite optimizar la búsqueda top-k y el almacenamiento de vectores, a cambio de añadir una dependencia.