# 0007. Ampliar la recuperación vectorial con el grafo de código Java

## Estado

Propuesto el 2026-12-08. El diseño se validará al implementar el grafo y la ampliación del contexto. [Issue #4](https://github.com/Javierub32/ARGUS/issues/4) · [Issue #5](https://github.com/Javierub32/ARGUS/issues/5)

## Contexto

Una pregunta puede requerir código repartido entre varias clases. La similitud vectorial puede recuperar un método relacionado con la pregunta y dejar fuera otro al que llama. Expandir el contexto por todas las relaciones podría incorporar código irrelevante y aumentar el coste de generación. La evaluación del TFG necesita una referencia vectorial para medir qué aporta el grafo.

## Decisión

Proponemos usar los fragmentos del top-k vectorial como punto de partida y ampliar el contexto un salto mediante relaciones de contención y llamadas Java que puedan resolverse con claridad. Se incluiran los fragmentos relacionados sin duplicados y con un nivel de profundidad explícito. Conservaremos una variante que usa solo recuperación vectorial para comparar ambas configuraciones.

## Consecuencias

- Las relaciones podrán añadir evidencia útil en preguntas que cruzan clases.
- El backend tendrá que mantener las relaciones al modificar o borrar archivos. La utilidad del grafo dependerá de qué llamadas puedan resolverse y del equilibrio entre los fragmentos iniciales y los añadidos.
- El alcance inicial se limita a Java y a un salto. Las mediciones de calidad y latencia permitirán valorar si merece la pena ampliar ese alcance. [Issue #7](https://github.com/Javierub32/ARGUS/issues/7)
