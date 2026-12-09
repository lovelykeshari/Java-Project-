package com.ems.util;

import com.ems.model.ValidationException;

import java.util.Locale;
import java.util.regex.Pattern;

/** Server-side input validation helpers. */
public final class ValidationUtil {
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");

    private ValidationUtil() {
    }

    public static String required(String value, String field) throws ValidationException {
        if (value == null || value.isBlank()) {
            throw new ValidationException(field + " is required.");
        }
        return value.trim();
    }

    public static String email(String value) throws ValidationException {
        String trimmed = required(value, "Email");
        if (!EMAIL_PATTERN.matcher(trimmed).matches()) {
            throw new ValidationException("Invalid email format: " + trimmed);
        }
        return trimmed.toLowerCase(Locale.ROOT);
    }

    public static void nonNegative(double value, String field) throws ValidationException {
        if (!Double.isFinite(value) || value < 0) {
            throw new ValidationException(field + " must be zero or more.");
        }
    }

    public static void maxLength(String value, int max, String field) throws ValidationException {
        if (value != null && value.length() > max) {
            throw new ValidationException(field + " must be at most " + max + " characters.");
        }
    }

    /** Luhn checksum validation for simulated card numbers. */
    public static boolean luhn(String number) {
        if (number == null || number.isEmpty()) {
            return false;
        }
        int sum = 0;
        boolean alt = false;
        for (int i = number.length() - 1; i >= 0; i--) {
            int digit = number.charAt(i) - '0';
            if (digit < 0 || digit > 9) {
                return false;
            }
            if (alt) {
                digit *= 2;
                if (digit > 9) {
                    digit -= 9;
                }
            }
            sum += digit;
            alt = !alt;
        }
        return sum % 10 == 0;
    }
}
