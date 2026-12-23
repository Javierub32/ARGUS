package es.javierub.argus;

import es.javierub.argus.dto.SearchHit;
import es.javierub.argus.dto.SearchReport;
import es.javierub.argus.indexing.Hasher;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.FieldInfos;
import org.apache.lucene.store.FSDirectory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.server.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@EnabledIfEnvironmentVariable(named = "ARGUS_TEST_OLLAMA_URL", matches = "https?://.+")
class EmbeddingModelReindexTest {
    private static final String EMBEDDING_GEMMA = "embeddinggemma:300m";
    private static final String MINILM = "all-minilm:l6";

    @TempDir
    Path testDirectory;

    @Test
    void rebuildsWithTheNewModelAndThenResumesIncrementalIndexing() throws Exception {
        Path project = Files.createDirectory(testDirectory.resolve("project"));
        Path calculator = project.resolve("Calculator.java");
        Path obsolete = project.resolve("Obsolete.java");
        Files.writeString(calculator,
                "class Calculator { int add(int left, int right) { return left + right; } }");
        Files.writeString(project.resolve("Converter.java"),
                "class Converter { int seconds(int minutes) { return minutes * 60; } }");
        Files.writeString(obsolete, "class Obsolete { int oldValue() { return 7; } }");

        try (ConfigurableApplicationContext application = startArgus(EMBEDDING_GEMMA)) {
            RestClient api = client(application);
            SearchReport firstSearch = search(api, project);
            assertEquals(3, firstSearch.getIndexReport().getProcessedFiles());
            assertHitsFrom(firstSearch, Set.of("Calculator.java", "Converter.java", "Obsolete.java"));
            assertIndexModel(project, EMBEDDING_GEMMA, 768);
            assertEquals(0, search(api, project).getIndexReport().getProcessedFiles());
        }

        Files.delete(obsolete);
        try (ConfigurableApplicationContext application = startArgus(MINILM)) {
            RestClient api = client(application);
            SearchReport rebuiltSearch = search(api, project);
            assertEquals(2, rebuiltSearch.getIndexReport().getProcessedFiles());
            assertEquals(0, rebuiltSearch.getIndexReport().getModifiedFiles());
            assertEquals(1, rebuiltSearch.getIndexReport().getDeletedFiles());
            assertHitsFrom(rebuiltSearch, Set.of("Calculator.java", "Converter.java"));
            assertIndexModel(project, MINILM, 384);
            assertEquals(0, search(api, project).getIndexReport().getProcessedFiles());

            Files.writeString(calculator,
                    "class Calculator { int addThree(int a, int b, int c) { return a + b + c; } }");
            SearchReport editedSearch = search(api, project);
            assertEquals(1, editedSearch.getIndexReport().getProcessedFiles());
            assertEquals(1, editedSearch.getIndexReport().getModifiedFiles());
            assertHitsFrom(editedSearch, Set.of("Calculator.java", "Converter.java"));
            assertTrue(editedSearch.getHits().stream().anyMatch(hit -> hit.getContent().contains("addThree")));
            assertIndexModel(project, MINILM, 384);
        }
    }

    private ConfigurableApplicationContext startArgus(String model) {
        return new SpringApplicationBuilder(ArgusBackendApplication.class).run(
                "--server.address=127.0.0.1",
                "--server.port=0",
                "--spring.datasource.url=jdbc:h2:file:" + testDirectory.resolve("argus").toString().replace('\\', '/'),
                "--spring.ai.ollama.base-url=" + System.getenv("ARGUS_TEST_OLLAMA_URL"),
                "--spring.ai.ollama.embedding.model=" + model,
                "--app.chunks-root=" + testDirectory.resolve("chunks"),
                "--app.indexed-files-root=" + testDirectory.resolve("indexed"),
                "--app.json-root=" + testDirectory.resolve("debug")
        );
    }

    private RestClient client(ConfigurableApplicationContext application) {
        int port = ((WebServerApplicationContext) application).getWebServer().getPort();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory();
        requestFactory.setReadTimeout(Duration.ofMinutes(3));
        return RestClient.builder()
                .baseUrl("http://127.0.0.1:" + port)
                .requestFactory(requestFactory)
                .build();
    }

    private SearchReport search(RestClient api, Path project) {
        SearchReport report = api.post()
                .uri("/api/search")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("projectRoot", project.toString(), "question", "How do I add integers?", "k", 10))
                .retrieve()
                .body(SearchReport.class);
        assertNotNull(report);
        return report;
    }

    private void assertHitsFrom(SearchReport report, Set<String> expectedFiles) {
        assertEquals(expectedFiles, report.getHits().stream()
                .map(SearchHit::getRelativePath)
                .collect(Collectors.toSet()));
        for (SearchHit hit : report.getHits()) {
            assertTrue(Float.isFinite(hit.getScore()));
            assertTrue(hit.getStartLine() >= 1);
            assertTrue(hit.getEndLine() >= hit.getStartLine());
        }
    }

    private void assertIndexModel(Path project, String expectedModel, int expectedDimensions) throws Exception {
        String projectId = Hasher.sha256(project.toAbsolutePath().normalize().toString().replace('\\', '/'));
        try (var directory = FSDirectory.open(testDirectory.resolve("chunks").resolve(projectId));
             var reader = DirectoryReader.open(directory)) {
            assertEquals(expectedModel, reader.getIndexCommit().getUserData().get("embedding.model"));
            assertEquals(expectedDimensions,
                    FieldInfos.getMergedFieldInfos(reader).fieldInfo("embedding").getVectorDimension());
        }
    }
}
