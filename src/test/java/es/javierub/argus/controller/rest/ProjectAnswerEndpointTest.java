package es.javierub.argus.controller.rest;

import es.javierub.argus.dto.IndexReport;
import es.javierub.argus.dto.SearchHit;
import es.javierub.argus.dto.SearchMetrics;
import es.javierub.argus.dto.SearchReport;
import es.javierub.argus.exception.GlobalExceptionHandler;
import es.javierub.argus.service.AnswerValidationService;
import es.javierub.argus.service.ProjectAnswerService;
import es.javierub.argus.service.ProjectIndexService;
import es.javierub.argus.service.ProjectSearchService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.ObjectMapper;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ProjectAnswerEndpointTest {

    @TempDir Path root;
    private final ChatModel model = mock(ChatModel.class);
    private final SearchReport search = new SearchReport();
    private final SearchHit first = new SearchHit("H1", "a", 1f, "A.java", 1, 2, "class A {}");
    private final SearchHit second = new SearchHit("H2", "b", 0.9f, "B.java", 7, 9, "class B {}");
    private MockMvc mvc;

    @BeforeEach
    void setUp() throws Exception {
        when(model.getOptions()).thenReturn(ChatOptions.builder().build());
        var indexer = mock(ProjectIndexService.class);
        var searcher = mock(ProjectSearchService.class);
        var answer = new ProjectAnswerService(ChatClient.create(model), new AnswerValidationService());
        var index = new IndexReport();
        var metrics = new SearchMetrics();
        metrics.setDurationMs(42);
        search.setIndexReport(index);
        search.setSearchMetrics(metrics);
        search.setHits(List.of(first, second));
        when(indexer.index(root.toString())).thenReturn(index);
        when(searcher.search(root.toString(), "Where is B?", 2, index)).thenReturn(search);
        mvc = MockMvcBuilders.standaloneSetup(new ProjectIndexRestController(indexer, searcher, answer))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    private ResultActions ask(int k) throws Exception {
        var body = Map.of("projectRoot", root.toString(), "question", "Where is B?", "k", k);
        return mvc.perform(post("/api/answer").contentType(MediaType.APPLICATION_JSON)
                .content(new ObjectMapper().writeValueAsBytes(body)));
    }

    private void reply(String json) {
        var generation = new Generation(new AssistantMessage(json));
        when(model.call(any(Prompt.class))).thenReturn(new ChatResponse(List.of(generation)));
    }

    @Test
    void returnsCitedLocationAndAllRankedHitsWithoutChangingOriginals() throws Exception {
        reply("""
                {"answer":"In B.java [H2]","citations":["H2"],"sufficientEvidence":true}
                """);
        ask(2).andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("In B.java [H2]"))
                .andExpect(jsonPath("$.sufficientEvidence").value(true))
                .andExpect(jsonPath("$.citations", hasSize(1)))
                .andExpect(jsonPath("$.citations[0]").value("H2"))
                .andExpect(jsonPath("$.references", hasSize(2)))
                .andExpect(jsonPath("$.references[0].referenceHitId").value("H1"))
                .andExpect(jsonPath("$.references[1].referenceHitId").value("H2"))
                .andExpect(jsonPath("$.references[1].relativePath").value("B.java"))
                .andExpect(jsonPath("$.references[1].startLine").value(7))
                .andExpect(jsonPath("$.references[1].endLine").value(9))
                .andExpect(jsonPath("$.references[0].content").doesNotExist())
                .andExpect(jsonPath("$.references[1].content").doesNotExist());
        assertEquals("class A {}", first.getContent());
        assertEquals("class B {}", second.getContent());
    }

    @Test
    void keepsSearchResultsWhenModelAbstains() throws Exception {
        reply("""
                {"answer":"Not enough evidence","citations":[],"sufficientEvidence":false}
                """);
        ask(2).andExpect(status().isOk())
                .andExpect(jsonPath("$.sufficientEvidence").value(false))
                .andExpect(jsonPath("$.citations").isEmpty())
                .andExpect(jsonPath("$.references", hasSize(2)))
                .andExpect(jsonPath("$.references[1].content").doesNotExist())
                .andExpect(jsonPath("$.indexReport").exists())
                .andExpect(jsonPath("$.searchMetrics.durationMs").value(42));
    }

    @Test
    void skipsGenerationForMissingHits() throws Exception {
        search.setHits(null);
        assertNoEvidenceWithoutGeneration();
    }

    @Test
    void skipsGenerationForEmptySearch() throws Exception {
        search.setHits(List.of());
        assertNoEvidenceWithoutGeneration();
    }

    private void assertNoEvidenceWithoutGeneration() throws Exception {
        ask(2).andExpect(status().isOk())
                .andExpect(jsonPath("$.sufficientEvidence").value(false))
                .andExpect(jsonPath("$.references").isEmpty())
                .andExpect(jsonPath("$.citations").isEmpty());
        verify(model, never()).call(any(Prompt.class));
    }

    @Test
    void rejectsInventedCitationsWithSpecificDetail() throws Exception {
        reply("""
                {"answer":"In C [H3]","citations":["H3"],"sufficientEvidence":true}
                """);
        ask(2).andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.code").value("INVALID_LLM_RESPONSE"))
                .andExpect(jsonPath("$.detail").value("The answer contains unknown references"));
    }

    @Test
    void translatesMalformedModelJsonToBadGateway() throws Exception {
        reply("{broken");
        ask(2).andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.code").value("INVALID_LLM_RESPONSE"))
                .andExpect(jsonPath("$.detail").value("The LLM returned an invalid JSON response"));
    }

    @Test
    void rejectsInvalidKBeforeGeneration() throws Exception {
        ask(0).andExpect(status().isBadRequest());
        verify(model, never()).call(any(Prompt.class));
    }
}
