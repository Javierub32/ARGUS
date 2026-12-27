package es.javierub.argus.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Set;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AnswerReport {
    private String question;
    private String answer;
    private boolean sufficientEvidence;
    private Set<String> citations;


    private IndexReport indexReport;
    private SearchMetrics searchMetrics;
    private AnswerMetrics answerMetrics;

    private List<SearchHit> references;


}
