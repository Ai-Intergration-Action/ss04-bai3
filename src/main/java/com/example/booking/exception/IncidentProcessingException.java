package com.example.booking.exception;

import lombok.Getter;

import java.util.Collections;
import java.util.List;

/**
 * Custom Exception thrown when error occurs in the Incident ETL pipeline.
 */
@Getter
public class IncidentProcessingException extends RuntimeException {

    private final List<String> errors;

    public IncidentProcessingException(String message) {
        super(message);
        this.errors = Collections.singletonList(message);
    }

    public IncidentProcessingException(String message, Throwable cause) {
        super(message, cause);
        this.errors = Collections.singletonList(message);
    }

    public IncidentProcessingException(String message, List<String> errors) {
        super(message);
        this.errors = errors != null ? Collections.unmodifiableList(errors) : Collections.emptyList();
    }
}
