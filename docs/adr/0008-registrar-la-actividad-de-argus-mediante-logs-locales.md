# 0008. Registrar la actividad de ARGUS mediante logs locales

## Estado

Aceptado. Documentado el 27/12/2026.

## Contexto

Una consulta a ARGUS puede requerir actualizar el índice, buscar fragmentos de código y generar una respuesta. Si la consulta falla o tarda demasiado, necesitamos identificar en qué fase se ha producido el problema. Los mensajes de depuración por consola son una opción pero se pierden al cerrar la sesión.

Además, necesitamos una herramienta que nos facilite la eliminación de los logs en la consola cuando no se quieran ver sin tener que eliminar código fuente. Si usasemos ``println()`` tendríamos que eliminar todos los ``println()`` del código cada vez que quisiesemos lanzar una versión a producción.

## Decisión

Usamos SLF4J con Logback a través de Spring Boot. Registramos en `INFO` el resultado y la duración de las operaciones y reservamos `DEBUG` para los detalles de cada archivo, como la estrategia de fragmentación y el número de fragmentos generados. Evitamos incluir código fuente, preguntas y respuestas completas en las trazas.

Mostramos los logs en consola y los guardamos en un fichero local. Logback rota los ficheros por fecha y tamaño y limita el historial por antigüedad y espacio ocupado.

## Consecuencias

- Podemos consultar el historial después de cerrar ARGUS e identificar posibles problemas.
- Los registros más antiguos pueden eliminarse antes de que venza el plazo de retención si el historial alcanza el límite de espacio.
