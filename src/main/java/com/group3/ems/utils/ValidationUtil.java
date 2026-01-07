package com.group3.ems.utils;

/**
 * @author group3
 */

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;


public final class ValidationUtil {

    private ValidationUtil() {
    }

    public static boolean isValidUsername(String username) {
        if (username == null) {
            return false;
        }
        String u = username.trim();
        if (u.isEmpty()) {
            return false;
        }
        // 3–50, alphanumeric + underscore
        return u.length() >= 3 && u.length() <= 50 && u.matches("^[A-Za-z0-9_]+$");
    }

    public static boolean isValidEmail(String email) {
        if (email == null || email.isBlank()) {
            return false;
        }
        String pattern = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";
        return email.matches(pattern);
    }

    public static boolean isValidPhone(String phone) {
        if (phone == null) {
            return false;
        }
        String p = phone.trim();
        if (p.isEmpty()) {
            return false;
        }
        // Basic but stronger than length-only:
        // allow digits, spaces, +, (), - ; must contain 8–15 digits total.
        if (!p.matches("^[0-9+()\\-\\s]{8,20}$")) {
            return false;
        }
        int digits = 0;
        for (int i = 0; i < p.length(); i++) {
            if (Character.isDigit(p.charAt(i))) digits++;
        }
        return digits >= 8 && digits <= 15;
    }

    public static boolean isValidPassword(String password) {
        if (password == null) {
            return false;
        }
        String pattern = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@#$!%*?&.])[A-Za-z\\d@#$!%*?&.]{8,15}$";
        return password.matches(pattern);
    }

    public static String requireNonBlank(String fieldName, String value) {
        if (value == null || value.trim().isBlank()) {
            throw validationFailed(fieldName, "must not be blank");
        }
        return value.trim();
    }

    public static String requireLengthBetween(String fieldName, String value, int min, int max) {
        String v = requireNonBlank(fieldName, value);
        int len = v.length();
        if (len < min || len > max) {
            throw validationFailed(fieldName, "length must be between " + min + " and " + max);
        }
        return v;
    }

    public static int requireMin(String fieldName, int number, int min) {
        if (number < min) {
            throw validationFailed(fieldName, "must be >= " + min);
        }
        return number;
    }

    public static long requireMin(String fieldName, long number, long min) {
        if (number < min) {
            throw validationFailed(fieldName, "must be >= " + min);
        }
        return number;
    }

    public static BigDecimal requireMin(String fieldName, BigDecimal number, BigDecimal min) {
        if (number == null) {
            throw validationFailed(fieldName, "must not be null");
        }
        if (min == null) {
            throw new IllegalArgumentException("min must not be null");
        }
        if (number.compareTo(min) < 0) {
            throw validationFailed(fieldName, "must be >= " + min.toPlainString());
        }
        return number;
    }

    /**
     * Validate date range: if both dates are present, end must be >= start.
     * (Allows end to be null, depending on feature rules.)
     */
    public static void requireDateRange(String fieldNameStart, LocalDate start,
                                        String fieldNameEnd, LocalDate end) {
        if (start != null && end != null && end.isBefore(start)) {
            throw validationFailed(fieldNameEnd, "must be on or after " + fieldNameStart);
        }
    }

    /**
     * Validate date-time range: start and end must be present and end must be strictly after start.
     */
    public static void requireDateTimeRange(LocalDateTime start, LocalDateTime end) {
        if (start == null) {
            throw validationFailed("startDateTime", "is required");
        }
        if (end == null) {
            throw validationFailed("endDateTime", "is required");
        }
        if (!end.isAfter(start)) {
            throw validationFailed("endDateTime", "must be after startDateTime");
        }
    }

    private static IllegalArgumentException validationFailed(String fieldName, String message) {
        String f = fieldName != null ? fieldName : "Field";
        String m = message != null ? message : "invalid";
        return new IllegalArgumentException("Validation failed: " + f + " - " + m);
    }
}

