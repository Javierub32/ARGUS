package es.javierub.argus.service;

import es.javierub.argus.dto.LLMReport;
import es.javierub.argus.dto.SearchHit;
import es.javierub.argus.exception.InvalidLLMResponseException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class AnswerValidationServiceTest {

    private final AnswerValidationService validator = new AnswerValidationService();
    private final List<SearchHit> hits = List.of(
            new SearchHit("H1", "a", 1f, "A.java", 1, 4, "class A {}"),
            new SearchHit("H12", "b", 0.8f, "B.java", 1, 4, "class B {}"));

    @Test
    void matchesRepeatedAndAdjacentCitationsRegardlessOfOrder() {
        var report = new LLMReport("A [H1][H12] and B [H1]", List.of("H12", "H1", "H1"), true);
        assertEquals(Set.of("H1", "H12"), validator.validate(report, hits));
    }

    @Test
    void acceptsAbstentionWithoutCitations() {
        var report = new LLMReport("Insufficient evidence", List.of(), false);
        assertTrue(validator.validate(report, hits).isEmpty());
    }

    static Stream<LLMReport> invalidReports() {
        return Stream.of(
                (LLMReport) null,
                new LLMReport(null, List.of(), false),
                new LLMReport("  ", List.of(), false),
                new LLMReport("A [H1]", List.of("H1"), null),
                new LLMReport("A [H1]", null, true),
                new LLMReport("A", Collections.singletonList(null), true),
                new LLMReport("A [H0]", List.of("H0"), true),
                new LLMReport("A [H9]", List.of("H9"), true),
                new LLMReport("A", List.of(), true),
                new LLMReport("A", List.of("H1"), true),
                new LLMReport("A [H12]", List.of("H1"), true),
                new LLMReport("A [H1][H12]", List.of("H1"), true),
                new LLMReport("A [H1]", List.of(), false),
                new LLMReport("A", List.of("H1"), false));
    }

    @ParameterizedTest
    @MethodSource("invalidReports")
    void rejectsInvalidOutput(LLMReport report) {
        assertThrows(InvalidLLMResponseException.class, () -> validator.validate(report, hits));
    }
}
