# ARGUS

ARGUS es un backend local que indexa repositorios de código para preparar su recuperación semántica. Genera embeddings con Ollama, conserva el estado de los
archivos en H2 y guarda los fragmentos y sus vectores en Lucene.

La versión actual entrega la indexación incremental mediante `POST /api/index`. La
búsqueda semántica y la generación de respuestas están pendientes. La ampliación
de la recuperación vectorial con un grafo de código Java se recoge en el
[ADR 0007](docs/adr/0007-ampliar-la-recuperacion-vectorial-con-el-grafo.md).

## Inicio rápido

Los comandos están pensados para PowerShell en Windows x64. Necesitas JDK 25
y [Ollama](https://ollama.com/) en ejecución. Maven Wrapper utiliza la
versión configurada en el repositorio. El repositorio incluye las DLL del
runtime y de la gramática Java de Tree-sitter para Windows x64.

Desde la raíz del repositorio, verifica la versión de Java que usa Maven y
descarga el modelo de embeddings. Si Ollama está detenido, inícialo con
`ollama serve` en otra terminal.

```powershell
.\mvnw.cmd -version
ollama pull embeddinggemma:300m
.\mvnw.cmd spring-boot:run
```

En otra terminal, crea un directorio de prueba con un archivo Java e indexa
su contenido dos veces con `POST /api/index`. En una petición real,
`projectRoot` debe apuntar a un directorio accesible desde el backend.

```powershell
$demo = Join-Path ([System.IO.Path]::GetTempPath()) "argus-demo-$([guid]::NewGuid())"
New-Item -ItemType Directory -Path $demo | Out-Null
@'
public class Demo {
    public int sumar(int a, int b) {
        return a + b;
    }
}
'@ | Set-Content -LiteralPath (Join-Path $demo 'Demo.java') -Encoding ascii

$request = @{
    Method      = 'Post'
    Uri         = 'http://localhost:8081/api/index'
    ContentType = 'application/json'
    Body        = @{ projectRoot = $demo } | ConvertTo-Json
}
Invoke-RestMethod @request
Invoke-RestMethod @request
```

La primera petición devuelve `200 OK` con un informe que incluye la ruta
normalizada, los archivos nuevos, modificados, retirados y sin cambios, y los
totales procesados. En este ejemplo, `processedFiles` vale `1` y
`processedChunks` vale `2`, uno por la clase y otro por el método. Si el
directorio sigue igual, en la segunda petición ambos contadores valen `0` y
`unchangedFiles` vale `1`.

`durationMs` mide la duración total de la indexación. `durationEmbeddingMs`
acumula el tiempo dedicado a fragmentar, generar embeddings y escribir en
Lucene para los archivos procesados.

## Cómo funciona la indexación

1. El escáner recorre el directorio, omite enlaces simbólicos y directorios
   como `.git`, `target` y `node_modules`, y filtra por tamaño y contenido UTF-8.
2. ARGUS compara el SHA-256 de cada archivo con el guardado en H2. Procesa los
   archivos nuevos y modificados, conserva los que siguen iguales y retira del
   índice los que ya no aparecen en el escaneo.
3. Tree-sitter extrae declaraciones Java como clases, métodos y constructores
   con su rango de líneas. Si el analizador no devuelve fragmentos, ARGUS
   indexa el archivo completo como un único fragmento. Ese es el caso de los
   archivos sin una gramática configurada.
4. Ollama genera un embedding por fragmento. Lucene guarda los fragmentos con
   su texto, ubicación y vector en un índice por proyecto.

## Arquitectura y estructura

![Diagrama C4 de contenedores de ARGUS](docs/c4/C2-Contenedores.svg)

El [diagrama de contexto](docs/c4/C1-Contexto.svg) muestra cómo interactúan
la persona desarrolladora, ARGUS y Ollama. Los dos diagramas se definen en
[Structurizr DSL](docs/c4/workspace.dsl).

| Ruta | Contenido |
| --- | --- |
| [`src/main/java/es/javierub/argus`](src/main/java/es/javierub/argus) | `controller/rest` expone la API, `service` coordina la indexación, `indexing` contiene el escaneo y la fragmentación, y `dao` gestiona la persistencia. |
| [`src/test/java`](src/test/java) | Pruebas de la API, la indexación y la persistencia. |
| [`native/dist/windows-x64`](native/dist/windows-x64) | Bibliotecas de Tree-sitter y de la gramática Java para Windows x64. |
| [`native/vendor`](native/vendor) | Submódulos con el código fuente del runtime y la gramática. |
| [`docs/adr`](docs/adr) y [`docs/c4`](docs/c4) | Decisiones de arquitectura y diagramas C4. |

## Configuración

La configuración principal está en
[`application.properties`](src/main/resources/application.properties).

| Propiedad | Valor predeterminado |
| --- | --- |
| `server.port` | `8081` |
| `spring.ai.ollama.base-url` | `http://localhost:11434` |
| `spring.ai.ollama.embedding.model` | `embeddinggemma:300m` |
| `spring.ai.ollama.chat.model` | `qwen2.5-coder:3b`, configurado para la futura fase de consultas |
| `spring.datasource.url` | `jdbc:h2:file:~/.argus/argus;DB_CLOSE_ON_EXIT=FALSE`, que persiste en `~/.argus/argus.mv.db` |
| `app.chunks-root` | `~/.argus/chunks`, con un subdirectorio por proyecto |
| `app.indexing.max-file-size-bytes` | `3145728` (3 MiB) |
| `app.tree-sitter.native-dir` | `native/dist/windows-x64`, resuelto desde el directorio de trabajo |
| `app.json-root` | `~/.argus/debug`, para las exportaciones de depuración |

Si cambias el modelo de embeddings o la estrategia de fragmentación, tienes
que reconstruir el índice y el estado de indexación del proyecto. Los hashes
del código siguen siendo los mismos y el escaneo incremental conservaría los
fragmentos anteriores.

## Logging

ARGUS muestra los logs en la consola y los guarda en
`~/.argus/logs/argus.log`. Los niveles de log definidos son:
- `INFO` incluye los resúmenes de indexación, búsqueda y generación de
  respuestas, además de las advertencias y los errores.
- `DEBUG` añade los detalles de cada archivo: la estrategia de fragmentación
  utilizada, el número de fragmentos generados y el tiempo de procesamiento.

El sistema archiva y comprime el fichero de logs al cambiar de día o cuando alcanza
los 10 MB. Conserva hasta 30 días de historial. Si los archivos comprimidos
superan en conjunto los 500 MB, elimina los más antiguos.

## Decisiones de arquitectura

- Aceptados. [0001 · Ollama local](docs/adr/0001-ejecutar-los-modelos-en-local.md),
  [0002 · H2 embebido](docs/adr/0002-guardar-el-estado-de-los-archivos-en-h2.md),
  [0003 · Lucene](docs/adr/0003-usar-lucene-como-indice-vectorial.md),
  [0004 · Detección por contenido](docs/adr/0004-detectar-los-archivos-indexables.md),
  [0005 · Reindexación con SHA-256](docs/adr/0005-reindexar-archivos-mediante-sha-256.md),
  [0006 · Fragmentación de Java con Tree-sitter](docs/adr/0006-fragmentar-java-con-tree-sitter.md)
  y [0008 · Logs locales de ARGUS](docs/adr/0008-registrar-la-actividad-de-argus-mediante-logs-locales.md).
- Propuesto. [0007 · Ampliación de la recuperación vectorial con el grafo Java](docs/adr/0007-ampliar-la-recuperacion-vectorial-con-el-grafo.md).

## Pruebas y empaquetado

Ejecuta estos comandos desde la raíz con JDK 25.

```powershell
.\mvnw.cmd test
.\mvnw.cmd package '-DskipTests'
java -jar .\target\argus-0.0.1-SNAPSHOT.jar
```

Para compilar el ejecutable de Windows se requiere GraalVM 25 con
`native-image` y una terminal de Visual Studio con MSVC (`cl.exe`) y el
Windows SDK disponibles. Configura `JAVA_HOME` para que apunte a GraalVM.

```powershell
native-image --version
where.exe cl
.\mvnw.cmd -Pnative native:compile '-DskipTests'
```

El objetivo del comando es generar `target\argus.exe`.
