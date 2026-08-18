package com.example.booking.validation;

import com.example.booking.dto.BookingExtraction;
import com.example.booking.entity.RoomType;
import com.example.booking.exception.BookingValidationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Defensive Validation Layer.
 * Validates raw data extracted by LLMs against strict domain constraints
 * before allowing database persistence via Spring Data JPA.
 */
@Component
public class DefensiveBookingValidator {

    private static final Logger log = LoggerFactory.getLogger(DefensiveBookingValidator.class);
    private static final String EMAIL_REGEX = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,6}$";
    private static final String PHONE_REGEX = "^[+]?[0-9\\s-]{8,20}$";

    /**
     * Validates a BookingExtraction Java Record defensively.
     * Throws BookingValidationException if any constraint is violated.
     *
     * @param extraction Extracted data record from LLM
     */
    public void validateOrThrow(BookingExtraction extraction) {
        log.info("Performing defensive domain validation on extracted booking for customer: [{}]", 
                extraction != null ? extraction.customerName() : "null");

        if (extraction == null) {
            throw new BookingValidationException(List.of("Extracted booking record is null."));
        }

        List<String> errors = new ArrayList<>();

        // 1. Customer Name Validation
        if (!StringUtils.hasText(extraction.customerName()) || extraction.customerName().trim().length() < 2) {
            errors.add("Customer name is required and must be at least 2 characters long.");
        }

        // 2. Customer Email Validation
        if (!StringUtils.hasText(extraction.customerEmail())) {
            errors.add("Customer email is required.");
        } else if (!extraction.customerEmail().matches(EMAIL_REGEX)) {
            errors.add("Invalid customer email format: " + extraction.customerEmail());
        }

        // 3. Customer Phone Validation
        if (!StringUtils.hasText(extraction.customerPhone())) {
            errors.add("Customer phone number is required.");
        } else if (!extraction.customerPhone().matches(PHONE_REGEX)) {
            errors.add("Invalid customer phone format: " + extraction.customerPhone());
        }

        // 4. Date Constraints Validation
        LocalDate now = LocalDate.now();
        if (extraction.checkInDate() == null) {
            errors.add("Check-in date is required.");
        } else if (extraction.checkInDate().isBefore(now)) {
            errors.add("Check-in date cannot be in the past: " + extraction.checkInDate());
        }

        if (extraction.checkOutDate() == null) {
            errors.add("Check-out date is required.");
        } else if (extraction.checkInDate() != null && !extraction.checkOutDate().isAfter(extraction.checkInDate())) {
            errors.add("Check-out date (" + extraction.checkOutDate() + ") must be after check-in date (" + extraction.checkInDate() + ").");
        }

        // 5. Number of Guests Validation
        if (extraction.numberOfGuests() == null) {
            errors.add("Number of guests is required.");
        } else if (extraction.numberOfGuests() < 1 || extraction.numberOfGuests() > 10) {
            errors.add("Number of guests must be between 1 and 10. Received: " + extraction.numberOfGuests());
        }

        // 6. Room Type Validation
        if (!StringUtils.hasText(extraction.roomType())) {
            errors.add("Room type is required.");
        } else if (!RoomType.isValid(extraction.roomType())) {
            errors.add("Invalid room type: '" + extraction.roomType() + "'. Allowed values: SINGLE, DOUBLE, SUITE, DELUXE.");
        }

        // If any error exists, throw validation exception
        if (!errors.isEmpty()) {
            log.warn("Defensive validation failed with {} errors: {}", errors.size(), errors);
            throw new BookingValidationException(errors);
        }

        log.info("Defensive validation passed successfully for customer: [{}]", extraction.customerName());
    }
}
