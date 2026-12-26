package es.javierub.argus.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AnswerMetrics {
    private long contextBuildingMs;
    private long generationMs;
    private long validationMs;
    private long durationMs;

    private int contextChunks;
    private int validatedReferences;
}
