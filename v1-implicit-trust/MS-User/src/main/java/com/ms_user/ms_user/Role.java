package com.ms_user.ms_user;

public enum Role {
    ADMIN,
    USER;

    public static Role fromNullable(String value) {
        if (value == null || value.isBlank()) {
            return USER;
        }

        try {
            return Role.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unknown role: " + value);
        }
    }
}
