package es.javierub.argus.controller.rest;

import es.javierub.argus.dto.IndexReport;
import es.javierub.argus.dto.IndexRequest;
import es.javierub.argus.service.ProjectAnswerService;
import es.javierub.argus.service.ProjectIndexService;
import es.javierub.argus.service.ProjectSearchService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for the project-indexing REST controller.
 */
class ProjectIndexRestControllerTest {

    private final ProjectIndexService service = mock(ProjectIndexService.class);
    private final ProjectIndexRestController controller =
            new ProjectIndexRestController(service, mock(ProjectSearchService.class),
                    mock(ProjectAnswerService.class));

    /** Verifies that a valid path is delegated to the indexing service. */
    @Test
    void delegatesIndexingForAnExistingDirectory(@TempDir Path temporaryDirectory)
            throws Exception {
        IndexRequest request = new IndexRequest(temporaryDirectory.toString());
        IndexReport expected = new IndexReport(
                temporaryDirectory.toString(),
                1, 0, 0, 0, 1, 1, 10, 5
        );
        when(service.index(request.getProjectRoot())).thenReturn(expected);

        IndexReport result = controller.index(request);

        assertSame(expected, result);
        verify(service).index(request.getProjectRoot());
    }

    /** Verifies that a path that does not exist is rejected. */
    @Test
    void rejectsANonExistingDirectory(@TempDir Path temporaryDirectory) {
        String missingPath = temporaryDirectory.resolve("missing").toString();

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> controller.index(new IndexRequest(missingPath))
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    /** Verifies that a file is rejected when a directory is expected. */
    @Test
    void rejectsAFileInsteadOfADirectory(@TempDir Path temporaryDirectory)
            throws Exception {
        Path file = temporaryDirectory.resolve("not-a-directory.txt");
        Files.writeString(file, "content");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> controller.index(new IndexRequest(file.toString()))
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }
}
