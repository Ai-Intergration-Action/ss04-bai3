package com.example.booking.entity;

public enum RoomType {
    SINGLE,
    DOUBLE,
    SUITE,
    DELUXE;

    public static boolean isValid(String value) {
        if (value == null) return false;
        try {
            RoomType.valueOf(value.toUpperCase().trim());
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
