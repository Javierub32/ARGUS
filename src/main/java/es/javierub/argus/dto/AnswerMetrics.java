package es.javierub.argus.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AnswerMetrics {
    //Todo: Think about if all of these metrics are useful, delete if not
    private long contextBuildingMs;
    private long generationMs;
    private long validationMs;
    private long durationMs;

    private int contextChunks;
    private int validatedReferences;
}
