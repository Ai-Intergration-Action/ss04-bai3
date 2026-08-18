package com.example.booking.entity;

/**
 * Enumeration for incident urgency levels.
 */
public enum IncidentUrgency {
    LOW,
    MEDIUM,
    HIGH,
    CRITICAL;

    public static IncidentUrgency fromStringSafely(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return IncidentUrgency.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
