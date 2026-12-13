# 0001. Ejecutar los modelos en local con Ollama

## Estado

Aceptado. Documentado el 08/12/2026.

## Contexto

ARGUS debe permitir consultar repositorios que pueden contener código privado. Para generar las respuestas necesita ejecutar modelos de IA, por lo que, aunque un proveedor remoto delegaría parte del trabajo, esto requeriría enviar parte del código fuera del equipo, perdiendo privacidad.

## Decisión

Usamos Ollama como servicio local para ejecutar los modelos de IA. El backend se integra mediante Spring AI. La indexación usa `embeddinggemma:300m` y `qwen2.5-coder:3b` para la generación de respuestas. La elección de modelos se revisará con los resultados de la evaluación.

## Consecuencias

- Con la configuración local, los fragmentos de código y las preguntas se procesan en el equipo del usuario.
- El usuario necesita ejecutar Ollama e instalar los modelos. El consumo de memoria, el rendimiento y el tiempo de arranque en frío dependen de su equipo y de los modelos elegidos.
- Cambiar el modelo de embeddings requiere reconstruir el índice para que no haya conflicto entre los nuevos vectores y los almacenados previamente.
