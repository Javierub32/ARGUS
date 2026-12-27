package es.javierub.argus.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(InvalidLLMResponseException.class)
    public ProblemDetail handleInvalidLLMResponse(InvalidLLMResponseException e) {
        log.warn("Invalid LLM response", e);

        return buildProblem(
                HttpStatus.BAD_GATEWAY,
                "Invalid LLM response",
                e.getMessage(),
                "INVALID_LLM_RESPONSE"
        );
    }


    private ProblemDetail buildProblem(HttpStatus status, String title, String detail, String code) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);

        problem.setTitle(title);
        problem.setProperty("code", code);

        return problem;
    }
}