package com.example.booking.dto;

import java.time.LocalDate;

/**
 * Java Record representing normalized structured output extracted by LLM (via BeanOutputConverter).
 *
 * @param customerName Full name of the primary guest
 * @param customerEmail Email address of the guest
 * @param customerPhone Phone number of the guest
 * @param checkInDate ISO-8601 Check-in date (yyyy-MM-dd)
 * @param checkOutDate ISO-8601 Check-out date (yyyy-MM-dd)
 * @param numberOfGuests Total number of guests
 * @param roomType Room category requested (SINGLE, DOUBLE, SUITE, DELUXE)
 * @param specialRequests Any extra notes or special instructions
 */
public record BookingExtraction(
        String customerName,
        String customerEmail,
        String customerPhone,
        LocalDate checkInDate,
        LocalDate checkOutDate,
        Integer numberOfGuests,
        String roomType,
        String specialRequests
) {}
