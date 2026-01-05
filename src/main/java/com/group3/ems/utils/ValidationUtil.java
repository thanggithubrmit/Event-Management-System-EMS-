package com.group3.ems.utils;

/**
 * @author group3
 */


public final class ValidationUtil {

    private ValidationUtil() {
    }

    public static boolean isValidEmail(String email) {
        if (email == null || email.isBlank()) {
            return false;
        }
        String pattern = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";
        return email.matches(pattern);
    }

    public static boolean isValidPhone(String phone) {
        return phone != null && phone.length() >= 8;
    }

    public static boolean isValidPassword(String password) {
        if (password == null) {
            return false;
        }
        String pattern = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@#$!%*?&.])[A-Za-z\\d@#$!%*?&.]{8,15}$";
        return password.matches(pattern);
    }
}

