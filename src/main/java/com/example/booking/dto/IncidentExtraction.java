package com.example.booking.dto;

/**
 * Immutable Java Record for extracting raw incident data from driver messages.
 */
public record IncidentExtraction(
        String orderCode,
        String licensePlate,
        String incidentType,
        String urgency,
        String description,
        String location
) {
    public IncidentExtraction {
        orderCode = orderCode != null ? orderCode.trim() : null;
        licensePlate = licensePlate != null ? licensePlate.trim().toUpperCase() : null;
        incidentType = incidentType != null ? incidentType.trim() : null;
        urgency = urgency != null ? urgency.trim().toUpperCase() : null;
        description = description != null ? description.trim() : null;
        location = location != null ? location.trim() : null;
    }
}
