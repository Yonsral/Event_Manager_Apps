package com.example.adminapp.utils;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Pure Java validation helpers for Event and Session input forms.
 * Designed with no Android framework dependencies so every rule is unit-testable on JVM.
 */
public final class ValidationUtils {

    private static final Pattern DATE_PATTERN = Pattern.compile("^\\d{2}/\\d{2}/\\d{4}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    );
    private static final Pattern PHONE_ALLOWED_CHARS = Pattern.compile("^[+]?[0-9\\s\\-()]+$");
    private static final Pattern TIME_RANGE_PATTERN = Pattern.compile(
            "^([01]\\d|2[0-3]):[0-5]\\d(\\s*-\\s*([01]\\d|2[0-3]):[0-5]\\d)?$"
    );

    private ValidationUtils() {
        // Prevent instantiation
    }

    /**
     * Checks whether a string is non-null and contains non-whitespace characters.
     */
    public static boolean isNotBlank(String value) {
        return value != null && !value.trim().isEmpty();
    }

    /**
     * Trims a string safely, returning an empty string if null.
     */
    public static String safeTrim(String value) {
        return value == null ? "" : value.trim();
    }

    /**
     * Validates a date string strictly against DD/MM/YYYY format and real calendar validity
     * (e.g., rejects "31/02/2026" or "2026-12-25").
     */
    public static boolean isValidDate(String date) {
        if (!isNotBlank(date)) {
            return false;
        }
        String trimmed = date.trim();
        if (!DATE_PATTERN.matcher(trimmed).matches()) {
            return false;
        }
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.UK);
        sdf.setLenient(false);
        try {
            sdf.parse(trimmed);
            return true;
        } catch (ParseException e) {
            return false;
        }
    }

    /**
     * Validates an optional email field: valid if blank, or must match standard email syntax.
     */
    public static boolean isValidOptionalEmail(String email) {
        if (!isNotBlank(email)) {
            return true;
        }
        return EMAIL_PATTERN.matcher(email.trim()).matches();
    }

    /**
     * Validates an optional phone field: valid if blank, or must contain only valid phone
     * characters and between 7 and 15 digits.
     */
    public static boolean isValidOptionalPhone(String phone) {
        if (!isNotBlank(phone)) {
            return true;
        }
        String trimmed = phone.trim();
        if (!PHONE_ALLOWED_CHARS.matcher(trimmed).matches()) {
            return false;
        }
        String digitsOnly = trimmed.replaceAll("[^0-9]", "");
        return digitsOnly.length() >= 7 && digitsOnly.length() <= 15;
    }

    /**
     * Validates a session time string (accepts "HH:mm - HH:mm" or "HH:mm", and ensures
     * start time is strictly before end time when a range is supplied).
     */
    public static boolean isValidSessionTime(String time) {
        if (!isNotBlank(time)) {
            return false;
        }
        String trimmed = time.trim();
        if (!TIME_RANGE_PATTERN.matcher(trimmed).matches()) {
            return false;
        }
        if (trimmed.contains("-")) {
            String[] parts = trimmed.split("-");
            if (parts.length == 2) {
                int startMinutes = toMinutes(parts[0].trim());
                int endMinutes = toMinutes(parts[1].trim());
                return endMinutes > startMinutes;
            }
        }
        return true;
    }

    private static int toMinutes(String hhmm) {
        String[] hm = hhmm.split(":");
        return Integer.parseInt(hm[0]) * 60 + Integer.parseInt(hm[1]);
    }
}
