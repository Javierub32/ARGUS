package es.javierub.argus.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AnswerReport {
    private String question;
    private String answer;
    private boolean sufficientEvidence;

    private IndexReport indexReport;
    private SearchMetrics searchMetrics;
    private AnswerMetrics answerMetrics;

    // Todo: Put "content" to null before return the DTO
    private List<SearchHit> references;

}
