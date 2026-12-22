package es.javierub.argus.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SearchMetrics {
    private long embeddingQuestionMs;

    private long openingIndexMs;

    private long topkSearchMs;

    private long searchingTimeMs;

    private long durationMs;
}
