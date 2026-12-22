package es.javierub.argus.service;


import es.javierub.argus.dto.SearchMetrics;
import es.javierub.argus.dto.SearchReport;
import es.javierub.argus.indexing.Hasher;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

@Service
@AllArgsConstructor
public class ProjectSearchService {
    private final EmbeddingModel embeddingModel;

    public SearchReport search(String projectRoot, String question, Integer k) throws NoSuchAlgorithmException {
        SearchReport report = new SearchReport();
        Path root = Path.of(projectRoot).toAbsolutePath().normalize();
        String projectId = Hasher.sha256(root.toString().replace('\\', '/'));

        long initSearching = System.nanoTime();
        long initIndexingQuestion = System.nanoTime();

        float[] questionVector = embeddingModel.embed(question);

        long embeddingQuestionMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - initIndexingQuestion);
        report.setSearchMetrics(new SearchMetrics(embeddingQuestionMs));

        return report;
    }
}
