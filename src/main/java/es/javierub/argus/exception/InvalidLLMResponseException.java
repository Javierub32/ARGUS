package es.javierub.argus.exception;

public class InvalidLLMResponseException extends RuntimeException {

    public InvalidLLMResponseException(String message) {
        super(message);
    }

    public InvalidLLMResponseException(String message, Throwable cause) {
        super(message, cause);
    }
}