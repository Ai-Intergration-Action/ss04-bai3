package com.example.booking.exception;

import java.util.List;

/**
 * Custom runtime exception thrown when extracted AI data fails defensive domain validation.
 */
public class BookingValidationException extends RuntimeException {

    private final List<String> validationErrors;

    public BookingValidationException(String message, List<String> validationErrors) {
        super(message);
        this.validationErrors = validationErrors;
    }

    public BookingValidationException(List<String> validationErrors) {
        super("Defensive validation failed for AI extracted booking: " + String.join("; ", validationErrors));
        this.validationErrors = validationErrors;
    }

    public List<String> getValidationErrors() {
        return validationErrors;
    }
}
