package es.javierub.argus.indexing;

import es.javierub.argus.dto.CodeChunk;
import es.javierub.argus.entity.IndexedFileEntity;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@AllArgsConstructor
public class ChunkerRouter {
    private final TreeSitterChunker treeSitterChunker;
    private final WholeFileChunker wholeFileChunker;

    public List<CodeChunk> chunk(IndexedFileEntity file, String content) {
        List<CodeChunk> chunks = treeSitterChunker.chunk(file, content);
        String strategy = "treeSitter";

        if (chunks == null || chunks.isEmpty()) {
            chunks = wholeFileChunker.chunk(file, content);
            strategy = "wholeFile";
        }

        log.debug("Chunking file: file={}, strategy={}", file.getRelativePath(), strategy);
        return chunks;
    }
}
