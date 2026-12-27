package es.javierub.argus.service;

import es.javierub.argus.dao.ChunkRepository;
import es.javierub.argus.dao.CodeChunkRepository;
import es.javierub.argus.dao.IndexedFileRepository;
import es.javierub.argus.debug.JsonWriter;
import es.javierub.argus.dto.CodeChunk;
import es.javierub.argus.dto.IndexReport;
import es.javierub.argus.dto.IndexedFile;
import es.javierub.argus.entity.IndexedFileEntity;
import es.javierub.argus.indexing.*;
import es.javierub.argus.mapper.CodeChunkMapper;
import es.javierub.argus.mapper.IndexedFileMapper;
import lombok.extern.slf4j.Slf4j;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

/**
 * Coordinates the incremental indexing of a project.
 *
 * <p>The service scans project files, compares their identifiers and hashes
 * with metadata from the previous indexing operation, and only processes new
 * or modified files. Deleted files are also removed from the chunk index.</p>
 *
 * <p>For each file that must be processed, {@link WholeFileChunker} generates
 * its chunks and embeddings. The chunks are stored through
 * {@link ChunkRepository}, and file metadata is updated through
 * {@link IndexedFileRepository}.</p>
 *
 * @see FileScanner
 * @see IndexReport
 */
@Slf4j
@Service
@AllArgsConstructor
public class ProjectIndexService {
    private final FileScanner fileScanner;
    private final IndexedFileRepository indexedFileRepository;
    private final ChunkRepository chunkRepository;
    private final IndexedFileService indexedFileService;
    private final CodeChunkService codeChunkService;
    private final ChunkerRouter chunkerRouter;

    private final JsonWriter jsonWriter;

    /**
     * Indexes a project incrementally.
     *
     * <p>The first execution processes all files accepted by
     * {@link FileScanner}. On subsequent executions, each file's content is
     * compared using SHA-256 to avoid reprocessing unchanged files. New and
     * modified files are split into chunks, their embeddings are generated, and
     * the chunks are stored in the index. Files that no longer exist are
     * removed from the index.</p>
     *
     * @param projectRoot path to the root directory of the project to index
     * @return report containing detected files, processed chunks, and indexing
     *         durations
     * @throws IOException if the project cannot be scanned, a file cannot be
     *         read, or the index cannot be updated
     * @throws NoSuchAlgorithmException if SHA-256 is not available in the JVM
     */
    public IndexReport index(String projectRoot) throws IOException, NoSuchAlgorithmException {
        Path root = Path.of(projectRoot).toAbsolutePath().normalize();
        String projectId = Hasher.sha256(root.toString().replace('\\', '/'));
        boolean fullReindex = chunkRepository.requiresFullReindex(projectId);

        log.debug("Starting project indexing: projectId={}, fullReindex={}", projectId, fullReindex);
        long initIndexing = System.nanoTime();

        int newFiles = 0;
        int editedFiles = 0;

        List<Path> paths = fileScanner.scan(root);
        log.debug("Project scan completed: filesDetected={}", paths.size());

        List<IndexedFileEntity> filesToIndex = new ArrayList<>();
        List<IndexedFileEntity> oldFiles = new ArrayList<>();
        List<String> currentFilesIds = new ArrayList<>();
        List<IndexedFileEntity> deletedFiles;


        for (Path path: paths) {
            IndexedFileEntity file = indexedFileService.createIndexedFile(root, projectId, path);

            Optional<IndexedFileEntity> prevFile = indexedFileRepository.findByProjectIdAndFileId(projectId, file.getFileId());
            // If the file does not exist, it is new and must be indexed.
            if (prevFile.isEmpty()) {
                log.debug("New file detected: {}", file.getRelativePath());
                newFiles++;
                filesToIndex.add(file);
                currentFilesIds.add(file.getFileId());

            // If the file exists but its hash has changed, index it again.
            } else if (prevFile.isPresent() && !prevFile.get().getSha256().equals(file.getSha256())){
                log.debug("Modified file detected: {}", file.getRelativePath());
                editedFiles++;
                filesToIndex.add(file);
                currentFilesIds.add(file.getFileId());

            // If the embedding model has changed
            } else if (fullReindex) {
                log.debug("File scheduled for full reindex: {}", file.getRelativePath());
                filesToIndex.add(file);
                currentFilesIds.add(file.getFileId());

            // If the file hasn't change, we don't index it again.
            } else {
                oldFiles.add(prevFile.get());
                currentFilesIds.add(prevFile.get().getFileId());
            }
        }

        if (currentFilesIds.isEmpty()) {
            deletedFiles = indexedFileRepository.findAllByProjectId(projectId);
        } else {
            deletedFiles = indexedFileRepository.findDeletedFiles(projectId, currentFilesIds);
        }

        List<CodeChunk> chunks = new ArrayList<>();
        for (IndexedFileEntity file: filesToIndex) {
            List<CodeChunk> fileChunks;
            String fileContent = Files.readString(Path.of(file.getAbsolutePath()), StandardCharsets.UTF_8);
            long initChunking = System.nanoTime();

            fileChunks = chunkerRouter.chunk(file, fileContent);
            if (!fullReindex) {
                chunkRepository.addOrReplaceFileChunks(
                        projectId, file.getFileId(), fileChunks
                );
            }
            long chunkingMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - initChunking);

            file.setChunkCount(fileChunks.size());
            file.setIndexationMs(chunkingMs);
            chunks.addAll(fileChunks);
            log.debug("File processed: file={}, chunks={}, durationMs={}",
                    file.getRelativePath(), fileChunks.size(), chunkingMs);

            // To debug: Delete before project submit
            codeChunkService.replaceFile(projectId, file.getFileId(), fileChunks);
        }

        if (fullReindex) {
            chunkRepository.replaceProjectChunks(projectId, chunks);
        }

        for (IndexedFileEntity file : deletedFiles) {
            log.debug("Removing deleted file from index: {}", file.getRelativePath());
            if (!fullReindex) {
                chunkRepository.deleteFileChunks(projectId, file.getFileId());
            }
            codeChunkService.deleteFile(projectId, file.getFileId());
        }

        long indexTime = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - initIndexing);
        long embeddingTime = filesToIndex.stream()
                .map(file -> file.getIndexationMs())
                .reduce(0L, (acc, time) ->  acc + time);

        int processedChunks = filesToIndex.stream()
                .map(file -> file.getChunkCount())
                .reduce(0, (acc, chunksSize) -> acc + chunksSize);


        List<IndexedFileEntity> currentFiles = new ArrayList<>(filesToIndex);
        currentFiles.addAll(oldFiles);

        // To debug: Delete before project submit
        jsonWriter.write(projectId, "indexed-files", currentFiles);
        jsonWriter.write(projectId, "chunks", chunks);

        indexedFileService.replaceProject(projectId, currentFiles);

        log.info("Indexing completed: projectId={}, detected={}, new={}, modified={}, unchanged={}, "
                        + "deleted={}, chunks={}, durationMs={}",
                projectId, paths.size(), newFiles, editedFiles, paths.size() - newFiles - editedFiles,
                deletedFiles.size(), processedChunks, indexTime);

        return new IndexReport(
                root.toString(),
                newFiles,
                editedFiles,
                deletedFiles.size(),
                currentFilesIds.size() - newFiles - editedFiles,
                filesToIndex.size(),
                processedChunks,
                indexTime,
                embeddingTime
        );
    }


}
