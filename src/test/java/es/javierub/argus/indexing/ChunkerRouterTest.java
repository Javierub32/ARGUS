package es.javierub.argus.indexing;

import es.javierub.argus.dto.CodeChunk;
import es.javierub.argus.entity.IndexedFileEntity;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ChunkerRouterTest {

    private final TreeSitterChunker treeSitterChunker = mock(TreeSitterChunker.class);
    private final WholeFileChunker wholeFileChunker = mock(WholeFileChunker.class);
    private final ChunkerRouter router = new ChunkerRouter(
            treeSitterChunker,
            wholeFileChunker
    );
    private final IndexedFileEntity file = indexedFile();

    @Test
    void fallsBackToWholeFileWhenTreeSitterReturnsNull() {
        String content = "class Demo {}";
        List<CodeChunk> fallbackChunks = List.of(chunk("file-1:0"));
        when(treeSitterChunker.chunk(file, content)).thenReturn(null);
        when(wholeFileChunker.chunk(file, content)).thenReturn(fallbackChunks);

        List<CodeChunk> result = router.chunk(file, content);

        assertSame(fallbackChunks, result);
        verify(treeSitterChunker).chunk(file, content);
        verify(wholeFileChunker).chunk(file, content);
    }

    @Test
    void fallsBackToWholeFileWhenTreeSitterReturnsAnEmptyList() {
        String content = "// only a comment\n";
        List<CodeChunk> fallbackChunks = List.of(chunk("file-1:0"));
        when(treeSitterChunker.chunk(file, content)).thenReturn(List.of());
        when(wholeFileChunker.chunk(file, content)).thenReturn(fallbackChunks);

        List<CodeChunk> result = router.chunk(file, content);

        assertSame(fallbackChunks, result);
        verify(treeSitterChunker).chunk(file, content);
        verify(wholeFileChunker).chunk(file, content);
    }

    @Test
    void keepsTreeSitterChunksWhenTheyAreAvailable() {
        String content = "class Demo {}";
        List<CodeChunk> treeSitterChunks = List.of(chunk("file-1:class"));
        when(treeSitterChunker.chunk(file, content)).thenReturn(treeSitterChunks);

        List<CodeChunk> result = router.chunk(file, content);

        assertSame(treeSitterChunks, result);
        verify(treeSitterChunker).chunk(file, content);
        verifyNoInteractions(wholeFileChunker);
    }

    private IndexedFileEntity indexedFile() {
        return new IndexedFileEntity(
                null,
                "project-1",
                "file-1",
                "file-sha",
                Path.of("project", "Demo.java").toString(),
                "Demo.java",
                0,
                0,
                Instant.parse("2026-01-01T00:00:00Z"),
                Instant.parse("2026-01-01T00:00:00Z"),
                0
        );
    }

    private CodeChunk chunk(String chunkId) {
        CodeChunk chunk = new CodeChunk();
        chunk.setChunkId(chunkId);
        chunk.setFileId(file.getFileId());
        chunk.setContent("content");
        return chunk;
    }
}
