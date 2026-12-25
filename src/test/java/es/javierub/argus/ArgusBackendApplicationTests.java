package es.javierub.argus;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.nio.file.Path;
import java.util.Map;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifies that the main ARGUS application context can be initialized.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:argus-context-test;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class ArgusBackendApplicationTests {

    @TempDir
    static Path storage;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private EmbeddingModel embeddingModel;

    @DynamicPropertySource
    static void configureStorage(DynamicPropertyRegistry registry) {
        registry.add("app.chunks-root", () -> storage.resolve("chunks").toString());
        registry.add("app.json-root", () -> storage.resolve("debug").toString());
    }

    /** Verifies that the application loads without configuration errors. */
    @Test
    void contextLoads() {
    }

    @Test
    void returnsNoHitsForAnEmptyProjectWithoutAnIndex(@TempDir Path projectRoot)
            throws Exception {
        String question = "Which method converts Celsius to Fahrenheit?";
        when(embeddingModel.embed(question)).thenReturn(new float[]{1.0f, 0.0f});

        mockMvc.perform(post("/api/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "projectRoot", projectRoot.toString(),
                                "question", question))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hits").value(hasSize(0)))
                .andExpect(jsonPath("$.indexReport.processedFiles").value(0));
    }

}
