workspace "ARGUS" "Diagramas de contexto y contenedores de ARGUS" {
    model {
        developer = person "Persona desarrolladora" "Solicita la indexación de un repositorio local."

        ollama = softwareSystem "Ollama" "Ejecuta el modelo local que genera los embeddings." {
            tags "Externo"
        }

        argus = softwareSystem "ARGUS" "Indexa repositorios de código y prepara sus fragmentos para la recuperación semántica." {
            backend = container "Backend ARGUS" "Expone la API REST y coordina la indexación incremental." "Java / Spring Boot"

            h2 = container "Estado de archivos" "Conserva los metadatos y hashes de cada proyecto." "H2 embebido" {
                tags "Almacén"
            }

            lucene = container "Índice vectorial" "Conserva los fragmentos de código y sus vectores por proyecto." "Apache Lucene embebido" {
                tags "Almacén"
            }
        }

        developer -> argus "Solicita la indexación de un repositorio local"
        argus -> ollama "Solicita embeddings de los fragmentos de código"

        developer -> backend "Indica la ruta local del repositorio" "POST /api/index · JSON"
        backend -> ollama "Solicita embeddings de los fragmentos" "HTTP / JSON"
        backend -> h2 "Lee y actualiza los metadatos y hashes" "JDBC embebido"
        backend -> lucene "Guarda, reemplaza y elimina fragmentos y vectores" "API de Lucene / archivos locales"
    }

    views {
        systemContext argus "C1-Contexto" {
            title "C1 · Contexto de ARGUS"
            include *
            autoLayout lr
        }

        container argus "C2-Contenedores" {
            title "C2 · Contenedores de ARGUS"
            include *
            autoLayout lr
        }

        styles {
            element "Person" {
                shape Person
                background #16324f
                color #ffffff
            }
            element "Externo" {
                background #5b6270
                color #ffffff
            }
            element "Container" {
                background #28768b
                color #ffffff
            }
            element "Almacén" {
                shape Cylinder
            }
        }
    }
}
