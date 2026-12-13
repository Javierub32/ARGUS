# 0006. Fragmentar Java con Tree-sitter y usar el archivo completo como respaldo

## Estado

Aceptado. Documentado el 08/12/2026.

## Contexto

La estrategia inicial producía un fragmento por archivo. Esto permite usar la herramienta, pero un archivo puede reunir varias responsabilidades y ser muy largo, por lo que la recuperación puede ser menos precisa. ARGUS necesita una estrategia de fragmentación que divida el código en unidades más pequeñas y con significado semántico, como clases y métodos.

## Decisión

Usamos Tree-sitter para extraer fragmentos de declaraciones Java, como clases, métodos y constructores, con su contenido y rango de líneas. ARGUS utiliza el archivo completo como respaldo cuando Tree-sitter devuelve una lista vacía de fragmentos, lo que cubre los archivos sin una gramática configurada. Para cada fragmento, se calcula su embedding y se almacena en Lucene junto con su ubicación y el hash del archivo. 

## Consecuencias

- La división por declaraciones permite recuperar fragmentos más relevantes y con menos contexto innecesario. 
- Los archivos que no tengan una gramática configurada (por ahora solo .java) también funcionan, pero se indexan como un único fragmento. Esto permite que ARGUS funcione con cualquier tipo de archivo, aunque la recuperación puede ser menos precisa.
- Una clase y sus métodos pueden generar fragmentos solapados. Eso puede aumentar el número de embeddings y repetir parte del contexto recuperado.
- El análisis Java depende del runtime de Tree-sitter y de la biblioteca de su gramática. En Windows, el cargador necesita localizar ambas DLL durante la ejecución.