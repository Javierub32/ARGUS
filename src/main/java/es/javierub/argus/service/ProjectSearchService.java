package es.javierub.argus.service;


import es.javierub.argus.dao.ChunkRepository;
import es.javierub.argus.dto.IndexReport;
import es.javierub.argus.dto.SearchHit;
import es.javierub.argus.dto.SearchMetrics;
import es.javierub.argus.dto.SearchReport;
import es.javierub.argus.indexing.Hasher;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.extern.slf4j.Slf4j;
import lombok.AllArgsConstructor;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Path;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@AllArgsConstructor
public class ProjectSearchService {
    private final EmbeddingModel embeddingModel;
    private final ChunkRepository chunkRepository;

    public SearchReport search(String projectRoot, String question, Integer k, IndexReport indexReport) throws NoSuchAlgorithmException, IOException {
        SearchReport searchReport = new SearchReport();
        searchReport.setIndexReport(indexReport);

        SearchMetrics searchMetrics = new SearchMetrics();
        searchReport.setSearchMetrics(searchMetrics);

        Path root = Path.of(projectRoot).toAbsolutePath().normalize();
        String projectId = Hasher.sha256(root.toString().replace('\\', '/'));

        log.debug("Starting semantic search: k={}", k);
        long initDuration = System.nanoTime();

        // We init the embeding of the question
        long initEmbedingQuestion = System.nanoTime();

        float[] questionVector = embeddingModel.embed(question);

        long embeddingQuestionMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - initEmbedingQuestion);
        searchMetrics.setEmbeddingQuestionMs(embeddingQuestionMs);


        // We init the searching of the chunks
        long initSearching = System.nanoTime();

        var searchResult = chunkRepository.search(projectId, questionVector, k);
        long searchingTime = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - initSearching);
        searchMetrics.setSearchingTimeMs(searchingTime);

        searchMetrics.setOpeningIndexMs(searchResult.openingIndexMs());
        searchMetrics.setTopkSearchMs(searchResult.topkSearchMs());
        completeSearchReport(searchReport, projectRoot, searchResult.hits());

        // We finish by reporting the data
        long durationTime = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - initDuration);
        searchMetrics.setDurationMs(durationTime);

        log.info("Semantic search completed: k={}, hits={}, embeddingMs={}, searchMs={}, durationMs={}",
                k, searchResult.hits().size(), embeddingQuestionMs, searchingTime, durationTime);
        return searchReport;
    }

    private void completeSearchReport(SearchReport searchReport, String projectRoot, List<SearchHit> hits) {
        Path root = Path.of(projectRoot).toAbsolutePath().normalize();
        searchReport.setHits(hits);

        if (!hits.isEmpty()) {
            SearchHit bestHit = hits.getFirst(); // Todo Change when using GraphRag

            searchReport.setChunkId(bestHit.getChunkId());
            searchReport.setScore(bestHit.getScore());
            searchReport.setRelativePath(bestHit.getRelativePath());
            searchReport.setRootPath(root.resolve(bestHit.getRelativePath()).normalize().toString());
            searchReport.setStartLine(bestHit.getStartLine());
            searchReport.setEndLine(bestHit.getEndLine());
        }
    }
}
