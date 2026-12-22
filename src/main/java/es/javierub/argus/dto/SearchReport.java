package es.javierub.argus.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SearchReport {
    // The id from the chunk response
    private Integer chunkId;

    // The score from the response (delete if not useful)
    private Integer score;

    // The path from the file of the chunk.
    private String relativePath;

    private String rootPath;

    private Integer startLine;

    private Integer endLine;

    private String response;

    private SearchMetrics searchMetrics;

}
