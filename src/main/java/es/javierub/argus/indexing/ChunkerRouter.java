package es.javierub.argus.indexing;

import es.javierub.argus.dto.CodeChunk;
import es.javierub.argus.entity.IndexedFileEntity;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@AllArgsConstructor
public class ChunkerRouter {
    private final TreeSitterChunker treeSitterChunker;
    private final WholeFileChunker wholeFileChunker;

    public List<CodeChunk> chunk(IndexedFileEntity file, String content) {
        List<CodeChunk> chunks;

        chunks = treeSitterChunker.chunk(file, content);

        if (chunks == null || chunks.isEmpty()) {
            chunks = wholeFileChunker.chunk(file, content);
        }

        return chunks;
    }
}
