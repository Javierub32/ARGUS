# Problema 001 · Las citas de la respuesta no coinciden con las citas declaradas

## Resumen

Al enviar una pregunta a ARGUS, el backend a veces responde con HTTP 502 y muestra un error de respuesta inválida del LLM. Si se reenvía la misma pregunta, puede fallar de nuevo o funcionar. El problema observado apunta a que la respuesta del modelo incluye marcadores de cita distintos de los que declara en el campo JSON `citations`.

El objetivo de la investigación es entender por qué aparece esa discrepancia y elegir una solución que conserve la comprobación de que las citas pertenecen a los fragmentos recuperados. No se debe quitar la validación sin sustituirla por una comprobación equivalente.

## Síntoma observado

- La pregunta se puede repetir sin cambiarla.
- Algunas peticiones fallan con `Error del backend de ARGUS (502)`.
- Otra petición de la misma pregunta puede devolver una respuesta normal.
- La captura adjunta a la conversación muestra varios mensajes de error 502 y una respuesta posterior correcta.
- El fallo se produce en generación/validación de la respuesta. Aún no hay evidencia de que falle la indexación o la búsqueda semántica.

## Excepción aportada

```text
es.javierub.argus.exception.InvalidLLMResponseException:
Answer citations do not match declared citations
    at es.javierub.argus.service.AnswerValidationService.validateCitations(AnswerValidationService.java:91)
    at es.javierub.argus.service.AnswerValidationService.validate(AnswerValidationService.java:36)
    at es.javierub.argus.service.ProjectAnswerService.answer(ProjectAnswerService.java:75)
    at es.javierub.argus.controller.rest.ProjectIndexRestController.answer(ProjectIndexRestController.java:77)
```

La excepción la convierte en HTTP 502 el manejador global. La traza aportada procede del ejecutable nativo `argus.exe`, con Java 25.0.2 y Spring Framework 7.0.9 en las líneas mostradas.

## Flujo actual

1. `POST /api/answer` llama a `ProjectIndexService.index(projectRoot)`.
2. `ProjectSearchService.search(...)` devuelve los fragmentos más relevantes.
3. `ChunkRepository.search(...)` asigna a cada resultado un identificador como `H1`, `H2` o `H3` según su posición en esa búsqueda.
4. `ProjectAnswerService.buildContext(...)` incluye cada identificador, archivo, líneas y contenido en el contexto enviado al modelo.
5. El prompt solicita un JSON con `answer`, `citations` y `sufficientEvidence`. Pide que las afirmaciones usen marcadores como `[H1]` y que `citations` contenga los identificadores usados.
6. Spring AI convierte la salida a `LLMReport` mediante `.entity(LLMReport.class)`.
7. `AnswerValidationService.validate(...)` compara las citas extraídas del texto con las citas declaradas en JSON.
8. Si los conjuntos son diferentes, se lanza `InvalidLLMResponseException`, que se traduce en HTTP 502.

## Comprobación que falla

En `AnswerValidationService` se extraen del texto los marcadores que coinciden exactamente con esta expresión:

```java
Pattern.compile("\\[(H[1-9]\\d*)\\]")
```

Por ejemplo, de `"Primera afirmación [H1]. Segunda [H2]."` se obtiene el conjunto `{H1, H2}`.

El validador convierte el array JSON `citations` en un `HashSet` y compara ambos conjuntos:

```java
if (!answerCitations.equals(citations)) {
    throw new InvalidLLMResponseException(
        "Answer citations do not match declared citations"
    );
}
```

El orden y las repeticiones no importan porque se comparan conjuntos. El error ocurre si falta un identificador en un lado, sobra en el otro o el marcador no coincide con el formato reconocido.

Ejemplo de respuesta inválida:

```json
{
  "answer": "La clase hace el trabajo [H1]. También valida la salida [H2].",
  "citations": ["H1"],
  "sufficientEvidence": true
}
```

El texto contiene `H1` y `H2`, pero el array declara solamente `H1`.

## Archivos relevantes

| Archivo | Función actual |
|---|---|
| `src/main/java/es/javierub/argus/service/AnswerValidationService.java` | Comprueba estructura, formato, pertenencia y coincidencia de las citas. La discrepancia observada se lanza alrededor de la línea 91. |
| `src/main/java/es/javierub/argus/service/ProjectAnswerService.java` | Define el prompt, genera una respuesta por petición, valida la respuesta y construye el informe. La validación ocurre alrededor de la línea 75. |
| `src/main/java/es/javierub/argus/dto/LLMReport.java` | DTO que recibe `answer`, `citations` y `sufficientEvidence`. |
| `src/main/java/es/javierub/argus/dto/SearchHit.java` | DTO de los fragmentos recuperados, incluido `referenceHitId`. |
| `src/main/java/es/javierub/argus/dao/ChunkRepository.java` | Asigna `H1`, `H2`, etc. a los resultados de la búsqueda. |
| `src/main/java/es/javierub/argus/exception/GlobalExceptionHandler.java` | Convierte `InvalidLLMResponseException` en HTTP 502 con código `INVALID_LLM_RESPONSE`. |
| `src/main/java/es/javierub/argus/config/ChatClientConfig.java` | Crea el `ChatClient` mediante `builder.build()`. |
| `src/main/resources/application.properties` | Configura Ollama. El modelo de chat por defecto es `qwen3:8b`. |
| `src/test/java/es/javierub/argus/service/AnswerValidationServiceTest.java` | Prueba la igualdad de conjuntos, respuestas sin evidencia y salidas inválidas. |
| `src/test/java/es/javierub/argus/controller/rest/ProjectAnswerEndpointTest.java` | Prueba el endpoint con respuestas simuladas del modelo. |

## Estado de pruebas relevante

`AnswerValidationServiceTest.matchesRepeatedAndAdjacentCitationsRegardlessOfOrder` confirma que se aceptan citas adyacentes, repetidas en el texto y en distinto orden.

La fuente de informes inválidos contiene casos donde las citas del texto y el array JSON difieren. Estos casos prueban que el validador rechaza la discrepancia, pero no explican por qué el modelo la produce de forma intermitente.

`ProjectAnswerEndpointTest` usa respuestas de modelo controladas mediante mocks. No reproduce la variación de salida de Ollama ni mide la frecuencia de este fallo con el modelo real.

En el flujo de aplicación observado, `ProjectAnswerService.generateAnswer(...)` solicita una respuesta al modelo y valida ese resultado. No hay un bucle explícito de reintento de generación en el código de aplicación inspeccionado.

## Lo que sabemos y lo que falta confirmar

### Confirmado

- La causa inmediata del 502 es que los conjuntos extraídos de `answer` y `citations` no son iguales.
- Los IDs válidos se originan en los resultados de búsqueda y se pasan al LLM dentro del contexto.
- El modelo configurado por defecto es `qwen3:8b`.
- El modelo puede producir una respuesta diferente en una petición posterior, por lo que un reenvío puede pasar la validación.

### Pendiente de observar

- La salida JSON exacta del LLM en una petición fallida.
- Qué conjunto se extrajo del texto y qué conjunto se leyó del campo `citations` en ese caso.
- Si los marcadores aparecen con una forma no reconocida, por ejemplo separados por comas dentro del mismo par de corchetes, con espacios o con formato Markdown diferente.
- Si el fallo se reproduce con distintos modelos, parámetros de generación o versiones de Spring AI.
- Si existe alguna configuración o comportamiento de reintento por debajo del código de aplicación. La configuración inspeccionada no define una política explícita propia.

## Próximos pasos de investigación

1. Añadir diagnóstico temporal y seguro alrededor de la validación. Registrar los IDs extraídos del texto, los IDs declarados y los IDs disponibles en el contexto. Evitar registrar el contexto completo o fragmentos de código del usuario.
2. Repetir una misma petición con el backend actual y guardar cada salida del modelo que falle, junto con los tres conjuntos de IDs.
3. Separar las categorías de fallo en métricas o logs: JSON no parseable, cita desconocida, discrepancia entre campos y respuesta sin evidencia mal formada.
4. Añadir pruebas unitarias para cada forma real de salida observada. Mantener pruebas que comprueben que una cita desconocida no se acepta.
5. Comparar alternativas antes de implementar una solución:
   - derivar el array `citations` del texto de respuesta para que exista una única fuente de verdad, conservando la comprobación de que cada ID está entre los hits;
   - ajustar el formato de salida solicitado al modelo y estudiar salida estructurada;
   - reintentar de manera limitada y observable solo los fallos recuperables de formato o consistencia.
6. Comparar cada alternativa por tasa de fallos, latencia, coste de inferencia, trazabilidad de las citas y riesgo de aceptar una afirmación sin referencia válida.

No se ha elegido todavía una solución. Bajar la temperatura, reforzar el prompt o reintentar puede servir como experimento, pero ninguna de esas medidas debe darse por eficaz sin reproducir y medir el fallo.

## Criterios para considerar resuelto el problema

- La misma pregunta no debería fallar de forma intermitente por una discrepancia evitable entre dos representaciones de las citas.
- Las citas que finalmente se muestran deben corresponder a referencias realmente recuperadas para esa petición.
- Una referencia inexistente o mal formada debe seguir detectándose y no convertirse silenciosamente en una cita válida.
- Los errores agotados deben ser diagnosticables sin exponer el código fuente del proyecto en logs.
- Las pruebas deben cubrir salidas válidas, discrepancias entre `answer` y `citations`, citas desconocidas, abstención sin citas y el comportamiento elegido ante un fallo recuperable.

## Contexto de producto

ARGUS es una extensión local de VS Code con backend Spring Boot y Ollama. El backend indexa de forma incremental el proyecto al ejecutar `POST /api/answer`, busca fragmentos con Lucene y genera una respuesta con referencias.

La interfaz muestra 502 como `Error del backend de ARGUS (502)`. Las peticiones repetidas visibles en la captura son reintentos manuales de la misma pregunta. Una respuesta posterior satisfactoria indica que el problema es intermitente en la salida o validación, no que la primera pregunta sea necesariamente inválida.
