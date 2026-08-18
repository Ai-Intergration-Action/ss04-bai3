package com.example.booking.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.ai.retry.NonTransientAiException;
import org.springframework.ai.retry.TransientAiException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.net.URI;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * Centralized Exception Handler converting application & AI runtime exceptions into structured HTTP responses.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BookingValidationException.class)
    public ResponseEntity<ProblemDetail> handleBookingValidationException(BookingValidationException ex) {
        log.error("Validation error caught: {}", ex.getMessage());

        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problemDetail.setTitle("Defensive Validation Failure");
        problemDetail.setType(URI.create("https://example.com/errors/validation-failed"));
        problemDetail.setProperty("timestamp", Instant.now());
        problemDetail.setProperty("errors", ex.getValidationErrors());

        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .contentType(MediaType.APPLICATION_JSON)
                .body(problemDetail);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleMethodArgumentNotValidException(MethodArgumentNotValidException ex) {
        log.error("Request payload validation failed: {}", ex.getMessage());
        Map<String, String> fieldErrors = new HashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.put(error.getField(), error.getDefaultMessage());
        }

        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "error", "Invalid Request Payload",
                        "fieldErrors", fieldErrors,
                        "timestamp", Instant.now()
                ));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> handleHttpMessageNotReadableException(HttpMessageNotReadableException ex) {
        log.error("Required request body is missing or unreadable: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "error", "Bad Request",
                        "message", "Required request body is missing or invalid. Please provide a JSON payload body (e.g., {\"prompt\": \"Your query here\"}).",
                        "timestamp", Instant.now()
                ));
    }

    @ExceptionHandler({NonTransientAiException.class, TransientAiException.class})
    public ResponseEntity<Map<String, Object>> handleSpringAiException(Exception ex) {
        log.error("Spring AI Runtime Error: {}", ex.getMessage());
        boolean isNotFound = ex.getMessage() != null && ex.getMessage().contains("404");
        HttpStatus status = isNotFound ? HttpStatus.NOT_FOUND : HttpStatus.SERVICE_UNAVAILABLE;

        return ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "error", isNotFound ? "LLM Model Not Found (404)" : "LLM Service Error",
                        "message", ex.getMessage() != null ? ex.getMessage() : "Spring AI Exception",
                        "suggestion", "Please verify base-url and model name in application-cloud.yml (e.g. 'gemini', 'openai-gpt', 'ollama').",
                        "timestamp", Instant.now()
                ));
    }

    @ExceptionHandler(WebClientResponseException.NotFound.class)
    public ResponseEntity<Map<String, Object>> handleNotFoundException(WebClientResponseException.NotFound ex) {
        log.error("LLM Model Not Found (404): {}", ex.getResponseBodyAsString());
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "error", "LLM Model Not Found (404)",
                        "details", ex.getResponseBodyAsString(),
                        "suggestion", "The requested LLM model was not found (404). Please verify model configuration in application-cloud.yml (e.g. 'gemini', 'openai-gpt', 'ollama') or application-local.yml (e.g. 'qwen2.5:1.5b').",
                        "timestamp", Instant.now()
                ));
    }

    @ExceptionHandler(WebClientResponseException.class)
    public ResponseEntity<Map<String, Object>> handleWebClientException(WebClientResponseException ex) {
        log.error("LLM Provider API Error ({} {}): {}", ex.getStatusCode(), ex.getStatusText(), ex.getResponseBodyAsString());
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "error", "LLM Provider Error",
                        "status", ex.getStatusCode().value(),
                        "details", ex.getResponseBodyAsString(),
                        "suggestion", "Please verify that your Ollama server is running on http://localhost:11434 and the model is pulled using 'ollama pull <model_name>'",
                        "timestamp", Instant.now()
                ));
    }

    @ExceptionHandler({WebClientRequestException.class, ResourceAccessException.class, RestClientException.class})
    public ResponseEntity<Map<String, Object>> handleConnectionException(Exception ex) {
        log.error("Failed to connect to LLM Provider service: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "error", "LLM Service Connection Failed",
                        "message", "Could not connect to LLM server. Please check base-url in application-cloud.yml (https://api.9router.com) or ensure local Ollama (http://localhost:11434) is running.",
                        "details", ex.getMessage() != null ? ex.getMessage() : "Connection refused",
                        "timestamp", Instant.now()
                ));
    }

    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    public ResponseEntity<Map<String, Object>> handleHttpMediaTypeNotAcceptableException(HttpMediaTypeNotAcceptableException ex) {
        log.warn("Media type not acceptable: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_ACCEPTABLE)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "error", "Not Acceptable Media Type",
                        "message", "The requested media type is not acceptable. Supported types: " + ex.getSupportedMediaTypes(),
                        "timestamp", Instant.now()
                ));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalArgumentException(IllegalArgumentException ex) {
        log.error("Illegal argument error: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "error", "Bad Request",
                        "message", ex.getMessage(),
                        "timestamp", Instant.now()
                ));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGeneralException(Exception ex) {
        log.error("Unhandled internal server error: ", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "error", "Internal Server Error",
                        "message", ex.getMessage() != null ? ex.getMessage() : "An unexpected error occurred",
                        "timestamp", Instant.now()
                ));
    }
}

