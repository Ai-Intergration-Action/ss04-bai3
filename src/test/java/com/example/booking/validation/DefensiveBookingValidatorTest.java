package com.example.booking.validation;

import com.example.booking.dto.BookingExtraction;
import com.example.booking.exception.BookingValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class DefensiveBookingValidatorTest {

    private DefensiveBookingValidator validator;

    @BeforeEach
    void setUp() {
        validator = new DefensiveBookingValidator();
    }

    @Test
    @DisplayName("Valid extraction should pass defensive validation without throwing exceptions")
    void validateOrThrow_ValidData_Success() {
        BookingExtraction validExtraction = new BookingExtraction(
                "Nguyen Van A",
                "nguyenvana@gmail.com",
                "+84901234567",
                LocalDate.now().plusDays(2),
                LocalDate.now().plusDays(5),
                2,
                "DELUXE",
                "High floor, quiet room"
        );

        assertDoesNotThrow(() -> validator.validateOrThrow(validExtraction));
    }

    @Test
    @DisplayName("Invalid email and past check-in date should trigger BookingValidationException with multi-field errors")
    void validateOrThrow_InvalidEmailAndDates_ThrowsException() {
        BookingExtraction invalidExtraction = new BookingExtraction(
                "A",
                "invalid-email-address",
                "123",
                LocalDate.now().minusDays(1), // Past date
                LocalDate.now().minusDays(2), // Check-out before check-in
                0, // Invalid guest count
                "UNKNOWN_ROOM", // Invalid room type
                null
        );

        BookingValidationException exception = assertThrows(
                BookingValidationException.class,
                () -> validator.validateOrThrow(invalidExtraction)
        );

        assertTrue(exception.getValidationErrors().size() >= 5);
        assertTrue(exception.getValidationErrors().stream().anyMatch(e -> e.contains("email format")));
        assertTrue(exception.getValidationErrors().stream().anyMatch(e -> e.contains("past")));
    }
}
