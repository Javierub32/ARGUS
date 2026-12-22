package es.javierub.argus.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SearchReport {
    // The id from the chunk response
    private String chunkId;

    // The score from the response (delete if not useful)
    private float score;

    // The path from the file of the chunk.
    private String relativePath;

    private String rootPath;

    private Integer startLine;

    private Integer endLine;

    private String response;

    private SearchMetrics searchMetrics;

    // The report from the indexation (delete if not useful)
    private IndexReport indexReport;

    private List<SearchHit> hits;

}
