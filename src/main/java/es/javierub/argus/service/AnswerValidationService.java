package es.javierub.argus.service;

import es.javierub.argus.dto.LLMReport;
import es.javierub.argus.dto.SearchHit;
import es.javierub.argus.exception.InvalidLLMResponseException;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class AnswerValidationService {

    private static final Pattern CITATION_PATTERN = Pattern.compile("\\[(H[1-9]\\d*)\\]");

    private static final Pattern REFERENCE_ID_PATTERN = Pattern.compile("H[1-9]\\d*");

    public Set<String> validate(LLMReport report, List<SearchHit> hits) {

        validateReportStructure(report);

        Set<String> citations = new HashSet<>(report.getCitations());

        Set<String> answerCitations = extractAnswerCitations(report.getAnswer());

        if (!report.getSufficientEvidence()) {
            validateInsufficientEvidence(citations, answerCitations);
            return Set.of();
        }

        validateCitations(citations, answerCitations, hits);

        return citations;
    }

    private void validateReportStructure(LLMReport report) {

        if (report == null) {
            throw new InvalidLLMResponseException("The LLM returned a null response");
        }

        if (report.getAnswer() == null || report.getAnswer().isBlank()) {
            throw new InvalidLLMResponseException("The LLM returned an empty answer");
        }

        if (report.getSufficientEvidence() == null) {
            throw new InvalidLLMResponseException("Missing sufficientEvidence field");
        }

        if (report.getCitations() == null) {
            throw new InvalidLLMResponseException("Missing citations field");
        }
    }

    private void validateInsufficientEvidence(Set<String> citations, Set<String> answerCitations) {

        if (!citations.isEmpty() || !answerCitations.isEmpty()) {
            throw new InvalidLLMResponseException("An insufficient evidence response contains citations");
        }
    }

    private void validateCitations(Set<String> citations, Set<String> answerCitations, List<SearchHit> hits) {

        if (citations.isEmpty()) {
            throw new InvalidLLMResponseException("The answer does not contain citations");
        }

        boolean invalidFormat = citations.stream()
                .anyMatch(citation ->
                        citation == null || !REFERENCE_ID_PATTERN.matcher(citation).matches()
                );

        if (invalidFormat) {
            throw new InvalidLLMResponseException("The answer contains malformed citation identifiers");
        }

        Set<String> availableReferences = hits.stream()
                .map(SearchHit::getReferenceHitId)
                .collect(Collectors.toSet());

        if (!availableReferences.containsAll(citations)) {
            throw new InvalidLLMResponseException("The answer contains unknown references");
        }

        if (!answerCitations.equals(citations)) {
            throw new InvalidLLMResponseException("Answer citations do not match declared citations");
        }
    }

    private Set<String> extractAnswerCitations(String answer) {

        Set<String> citations = new LinkedHashSet<>();

        Matcher matcher = CITATION_PATTERN.matcher(answer);

        while (matcher.find()) {
            citations.add(matcher.group(1));
        }

        return citations;
    }
}