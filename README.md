# ARGUS

ARGUS es un backend local que permite indexar repositorios de código,
realizar búsquedas semánticas y generar respuestas utilizando el contexto
recuperado del propio repositorio. Genera embeddings y respuestas con
Ollama, conserva el estado de los archivos en H2 y guarda los fragmentos
y sus vectores en Lucene.

Actualmente dispone de los siguientes endpoints.

| Método | Endpoint | Descripción |
| --- | --- | --- |
| `POST` | `/api/index` | Indexación incremental de un repositorio. |
| `POST` | `/api/search` | Búsqueda semántica de fragmentos de código. |
| `POST` | `/api/answer` | Generación de respuestas con referencias al código fuente. |
| `GET` | `/actuator/health` | Estado del backend. |

## Inicio rápido

Los comandos están pensados para PowerShell en Windows x64. ARGUS
necesita [Ollama](https://ollama.com/) en ejecución y los modelos
de embeddings y generación de respuestas configurados.

Descarga los modelos utilizados por defecto.

```powershell
ollama pull embeddinggemma:300m
ollama pull qwen3:8b
```

Si Ollama está detenido, inícialo con `ollama serve` en otra terminal.

### Ejecución mediante el ejecutable nativo

Descomprime el archivo `ARGUS-windows-x64.zip` conservando su estructura
de directorios y ejecuta el backend.

```powershell
.\ARGUS\argus.exe
```

Esta opción no requiere tener Java instalado.

### Ejecución desde el código fuente

Necesitas JDK 25. El repositorio incluye Maven Wrapper y las bibliotecas
del runtime y de la gramática Java de Tree-sitter para Windows x64.

Desde la raíz del repositorio, verifica la versión de Java que utiliza
Maven y arranca la aplicación.

```powershell
.\mvnw.cmd -version
.\mvnw.cmd spring-boot:run
```

### Comprobación del estado del backend

Una vez iniciada la aplicación, puedes comprobar su disponibilidad
desde otra terminal mediante el endpoint de salud.

```powershell
Invoke-RestMethod http://localhost:8081/actuator/health
```

El estado esperado es `UP`.

### Ejemplo de indexación

Crea un directorio de prueba con un archivo Java e indexa su contenido
dos veces mediante `POST /api/index`. La variable `$demo` almacena la
ruta del proyecto de prueba y se reutiliza en los siguientes ejemplos.

En una petición real, `projectRoot` debe apuntar al directorio del
proyecto que se quiere indexar.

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

`durationMs` mide la duración total de la indexación. `durationEmbeddingMs` acumula el tiempo usado en la generación de los embeddings de todos los archivos procesados en esta petición.

### Ejemplo de búsqueda y generación de respuestas

Desde la misma terminal de PowerShell, utiliza la variable `$demo`
definida en el ejemplo anterior para consultar el proyecto mediante
los endpoints `/api/search` y `/api/answer`.

```powershell
$query = @{
    Method      = 'Post'
    ContentType = 'application/json; charset=utf-8'
    Body        = @{
        projectRoot = $demo
        question    = "¿Cómo se suman dos números?"
        k           = 5
    } | ConvertTo-Json
}

Invoke-RestMethod @query -Uri 'http://localhost:8081/api/search'

Invoke-RestMethod @query -Uri 'http://localhost:8081/api/answer'
```

El parámetro `k` indica el número máximo de fragmentos que se recuperan.

La búsqueda semántica devuelve los fragmentos más relevantes para la
pregunta. La generación de respuestas utiliza esos fragmentos como contexto
para el modelo de lenguaje e incluye referencias al código fuente y un
indicador de si se ha encontrado suficiente evidencia.

Ambos endpoints actualizan previamente el índice del proyecto para
incorporar los cambios detectados.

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
| [`src/main/java/es/javierub/argus`](src/main/java/es/javierub/argus) | `controller/rest` expone la API, `service` coordina la lógica de negocio, `indexing` contiene el escaneo y la fragmentación, y `dao` gestiona la persistencia. |
| [`src/main/resources`](src/main/resources) | Configuración de la aplicación y recursos necesarios durante la ejecución. |
| [`src/main/resources/META-INF/native-image`](src/main/resources/META-INF/native-image) | Metadatos de las llamadas nativas de Tree-sitter necesarios para compilar ARGUS con GraalVM. |
| [`src/test/java`](src/test/java) | Pruebas de la API, la indexación y la persistencia. |
| [`native/dist/windows-x64`](native/dist/windows-x64) | Bibliotecas de Tree-sitter y de la gramática Java para Windows x64. |
| [`native/vendor`](native/vendor) | Submódulos con el código fuente del runtime y la gramática. |
| [`docs/adr`](docs/adr) y [`docs/c4`](docs/c4) | Decisiones de arquitectura y diagramas C4. |

## Configuración

La configuración principal está en
[`application.properties`](src/main/resources/application.properties).

Las siguientes variables de entorno permiten modificar la configuración
sin necesidad de recompilar ARGUS.

| Variable | Valor predeterminado | Descripción |
| --- | --- | --- |
| `ARGUS_HOME` | `~/.argus` | Directorio de almacenamiento de los datos. |
| `ARGUS_NATIVE_DIR` | Detección automática | Directorio de las bibliotecas de Tree-sitter. |
| `SERVER_PORT` | `8081` | Puerto del backend. |
| `OLLAMA_BASE_URL` | `http://localhost:11434` | Dirección del servidor Ollama. |
| `OLLAMA_EMBEDDING_MODEL` | `embeddinggemma:300m` | Modelo de embeddings. |
| `OLLAMA_CHAT_MODEL` | `qwen3:8b` | Modelo de generación de respuestas. |

Por ejemplo, para modificar el directorio de almacenamiento y el puerto
antes de arrancar la aplicación:

```powershell
$env:ARGUS_HOME = "D:\Datos ARGUS"
$env:SERVER_PORT = "9090"
```
### Almacenamiento de datos

Por defecto, ARGUS guarda los datos en la carpeta `.argus` del usuario.

```text
.argus/
├── argus.mv.db
├── chunks/
├── indexed-files/
├── debug/
└── logs/
    └── argus.log
```

| Archivo o directorio | Contenido |
| --- | --- |
| `argus.mv.db` | Base de datos H2 con el estado de los proyectos y archivos indexados. |
| `chunks/` | Índices de Apache Lucene organizados por proyecto. |
| `indexed-files/` | Archivos auxiliares de la indexación. |
| `debug/` | Exportaciones de datos para depuración. |
| `logs/` | Registros de actividad de la aplicación. |

Para trasladar los datos a otra ubicación, detén ARGUS, copia el contenido
del directorio y configura `ARGUS_HOME` con la nueva ruta.

### Bibliotecas de Tree-sitter

ARGUS necesita `tree-sitter.dll` y `tree-sitter-java.dll` para analizar
código Java. Ambas bibliotecas se incluyen en la distribución de Windows.

Por defecto, ARGUS busca las bibliotecas en `native/dist/windows-x64`
tomando como referencia la ubicación del ejecutable o del JAR. Durante
el desarrollo utiliza el directorio de trabajo del proyecto.

Puedes modificar esta ubicación mediante `ARGUS_NATIVE_DIR`.

```powershell
$env:ARGUS_NATIVE_DIR = "D:\ARGUS\native\dist\windows-x64"
```

Si alguna biblioteca no está disponible, ARGUS indica el nombre del
archivo y la ruta en la que esperaba encontrarlo.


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

Las decisiones de arquitectura del proyecto se documentan mediante
Architecture Decision Records (ADR) en el directorio
[`docs/adr`](docs/adr).

| ADR | Decisión | Estado |
| --- | --- | --- |
| [0001](docs/adr/0001-ejecutar-los-modelos-en-local.md) | Ejecutar los modelos en local con Ollama | Aceptado |
| [0002](docs/adr/0002-guardar-el-estado-de-los-archivos-en-h2.md) | Guardar el estado de los archivos en H2 embebido | Aceptado |
| [0003](docs/adr/0003-usar-lucene-como-indice-vectorial.md) | Usar Apache Lucene como índice vectorial embebido | Aceptado |
| [0004](docs/adr/0004-detectar-los-archivos-indexables.md) | Detectar los archivos indexables por su contenido | Aceptado |
| [0005](docs/adr/0005-reindexar-archivos-mediante-sha-256.md) | Reindexar por archivo mediante SHA-256 | Aceptado |
| [0006](docs/adr/0006-fragmentar-java-con-tree-sitter.md) | Fragmentar Java con Tree-sitter y usar el archivo completo como respaldo | Aceptado |
| [0007](docs/adr/0007-ampliar-la-recuperacion-vectorial-con-el-grafo.md) | Ampliar la recuperación vectorial con el grafo de código Java | Propuesto |
| [0008](docs/adr/0008-registrar-la-actividad-de-argus-mediante-logs-locales.md) | Registrar la actividad de ARGUS mediante logs locales | Aceptado |
| [0009](docs/adr/0009-distribuir-argus-como-ejecutable-nativo.md) | Distribuir ARGUS como ejecutable nativo mediante GraalVM | Aceptado |

## Pruebas y empaquetado

### Pruebas y generación del JAR

Ejecuta estos comandos desde la raíz del repositorio con JDK 25.

```powershell
.\mvnw.cmd test
.\mvnw.cmd package '-DskipTests'
```

Para ejecutar el JAR generado utilizando las bibliotecas de Tree-sitter
del repositorio:

```powershell
$env:ARGUS_NATIVE_DIR = "$PWD\native\dist\windows-x64"

java --enable-native-access=ALL-UNNAMED `
    -jar .\target\argus-0.0.1-SNAPSHOT.jar
```

### Generación del ejecutable para Windows x64

La compilación nativa requiere GraalVM 25 con `native-image` y Visual
Studio Build Tools con la carga de trabajo de desarrollo para el
escritorio con C++, incluyendo MSVC y Windows SDK.

Desde Developer PowerShell de Visual Studio, comprueba que Maven utiliza
GraalVM y que las herramientas de compilación están disponibles.

```powershell
.\mvnw.cmd -version
native-image --version
where.exe cl
```

Si GraalVM no es el JDK predeterminado del sistema, configura `JAVA_HOME`
y `Path` para la sesión actual de PowerShell, adaptando la ruta a tu equipo.

```powershell
$env:JAVA_HOME = "C:\ruta\graalvm-ce-25.0.2"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
```

El perfil `native` de Maven automatiza la compilación del ejecutable,
la copia de las bibliotecas necesarias y la generación del ZIP.

```powershell
.\mvnw.cmd -Pnative clean verify '-DskipTests'
```

La distribución generada tiene la siguiente estructura.

```text
target/
├── ARGUS/
│   ├── argus.exe
│   ├── *.dll
│   └── native/
│       └── dist/
│           └── windows-x64/
│               ├── tree-sitter.dll
│               └── tree-sitter-java.dll
└── ARGUS-windows-x64.zip
```

Para ejecutar la distribución recién compilada:

```powershell
.\target\ARGUS\argus.exe
```

> [!IMPORTANT]
> Maven también genera un ejecutable intermedio en `target/argus.exe`.
> Utiliza el ejecutable de `target/ARGUS/`, ya que esta carpeta contiene
> las bibliotecas necesarias para el funcionamiento de Tree-sitter.

El archivo `ARGUS-windows-x64.zip` contiene la distribución preparada
para su instalación en otros equipos.
