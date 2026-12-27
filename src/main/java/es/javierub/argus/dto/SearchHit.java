package es.javierub.argus.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.With;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SearchHit {
    private String referenceHitId;
    private String chunkId;
    private  float score;
    private  String relativePath;
    private  Integer startLine;
    private  Integer endLine;

    @With
    private  String content;
}
