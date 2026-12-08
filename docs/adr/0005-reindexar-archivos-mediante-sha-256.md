# 0005. Reindexar por archivo mediante SHA-256

## Estado

Aceptado. Documentado el 08/12/2026.

## Contexto

Generar embeddings para todos los fragmentos de cada archivo en cada indexación repetiría calculos innecesarios sobre código que no se ha modificado. Se necesita alguna forma de detectar si un archivo ha cambiado desde la última indexación para evitar recalcular embeddings de fragmentos que no han sido modificados.

## Decisión

Usamos el contenido del archivo para ver si se debe reindexar. Comparamos el SHA-256 de su contenido con el valor guardado en H2. Generamos los fragmentos y embeddings de los archivos nuevos o modificados, retiramos los de los archivos borrados y conservamos los de los archivos intactos. Al modificar un archivo, reemplazamos su conjunto completo de fragmentos.

## Consecuencias

- Una segunda indexación con el mismo contenido evita generar embeddings. El escaneo sigue recorriendo los archivos admitidos y calcula sus hashes.
- Un cambio pequeño en un archivo vuelve a generar los embeddings de todos sus fragmentos. Esta decisión simplifica la reindexación, pero tiene un coste mayor en archivos con muchos fragmentos.
- Los cambios de modelo de embeddings o estrategia de fragmentación requieren reconstruir el índice y actualizar el estado de indexación, porque el hash del código permanece igual.
