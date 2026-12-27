package es.javierub.argus.controller.rest;

import es.javierub.argus.dto.*;
import es.javierub.argus.service.ProjectAnswerService;
import es.javierub.argus.service.ProjectIndexService;
import es.javierub.argus.service.ProjectSearchService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.NoSuchAlgorithmException;

/**
 * Exposes HTTP operations related to project indexing.
 *
 * <p>Request-body validation is delegated to Jakarta Validation, while the
 * indexing operation is delegated to {@link ProjectIndexService}.</p>
 */
@RestController
@AllArgsConstructor
@RequestMapping("/api")
public class ProjectIndexRestController {
    private final ProjectIndexService projectIndexService;
    private final ProjectSearchService projectSearchService;
    private final ProjectAnswerService projectAnswerService;

    /**
     * Indexes the project specified in the request.
     *
     * <p>This endpoint is available as {@code POST /api/index} and requires the
     * supplied path to exist and be a directory.</p>
     *
     * @param request validated request containing the project's root path
     * @return report containing the indexing result
     * @throws IOException if the project cannot be read or the index cannot be updated
     * @throws NoSuchAlgorithmException if SHA-256 is not available in the JVM
     * @throws IllegalArgumentException if the path does not exist or is not a directory
     */
    @PostMapping("/index")
    public IndexReport index(@Valid @RequestBody IndexRequest request) throws IOException, NoSuchAlgorithmException {
        this.validateProjectRoot(request.getProjectRoot());

        System.out.println("Petición recibida"); // To debug

        return projectIndexService.index(request.getProjectRoot());
    }

    @PostMapping("/search")
    public SearchReport search(@Valid @RequestBody SearchRequest request) throws IOException, NoSuchAlgorithmException {
        String projectRoot = request.getProjectRoot();
        String question = request.getQuestion();
        Integer k = request.getK();

        this.validateProjectRoot(projectRoot);

        System.out.println("Petición recibida"); // To debug

        IndexReport indexReport = projectIndexService.index(request.getProjectRoot());

        System.out.println("Indexación completa"); // To debug

        SearchReport searchReport = projectSearchService.search(projectRoot, question, k, indexReport);

        System.out.println("Búsqueda top-k hecha"); // To debug, delete and return directly the searchReport

        return searchReport;
    }

    @PostMapping("/answer")
    public AnswerReport answer(@Valid @RequestBody SearchRequest request) throws IOException, NoSuchAlgorithmException {
        String projectRoot = request.getProjectRoot();
        String question = request.getQuestion();
        Integer k = request.getK();

        this.validateProjectRoot(projectRoot);

        System.out.println("Petición recibida"); // To debug

        IndexReport indexReport = projectIndexService.index(request.getProjectRoot());

        System.out.println("Indexación completa"); // To debug

        SearchReport searchReport = projectSearchService.search(projectRoot, question, k, indexReport);

        System.out.println("Búsqueda top-k hecha"); // To debug, delete and return directly the searchReport

        AnswerReport answerReport = projectAnswerService.answer(question, searchReport);

        System.out.println("Respuesta del LLM conseguida, devolviendo resultados..."); // To debug, delete and return directly the searchReport

        return answerReport;
    }

    private void validateProjectRoot(String projectRoot) {
        Path root = Path.of(projectRoot).toAbsolutePath().normalize();

        if (!Files.isDirectory(root)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "projectRoot debe apuntar a un directorio existente"
            );
        }
    }

}
