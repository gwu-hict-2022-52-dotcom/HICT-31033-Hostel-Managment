package com.hostelmanagement.app.utils;

import androidx.annotation.Nullable;

import java.util.regex.Pattern;

/** Pure-Java input validation (no Android dependencies, so it is unit-testable on the JVM). */
public final class Validators {

    private static final Pattern EMAIL =
            Pattern.compile("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE = Pattern.compile("^\\+?[0-9]{7,15}$");

    public static final int MIN_PASSWORD_LENGTH = 8;

    private Validators() {
    }

    public static boolean isEmpty(@Nullable String value) {
        return value == null || value.trim().isEmpty();
    }

    public static boolean isValidEmail(@Nullable String email) {
        return email != null && email.length() <= 254 && EMAIL.matcher(email.trim()).matches();
    }

    public static boolean isPasswordLongEnough(@Nullable String password) {
        return password != null && password.length() >= MIN_PASSWORD_LENGTH;
    }

    /** At least one letter and one digit. */
    public static boolean isPasswordStrongEnough(@Nullable String password) {
        if (password == null) {
            return false;
        }
        boolean letter = false;
        boolean digit = false;
        for (int i = 0; i < password.length(); i++) {
            char c = password.charAt(i);
            if (Character.isLetter(c)) {
                letter = true;
            } else if (Character.isDigit(c)) {
                digit = true;
            }
        }
        return letter && digit;
    }

    /** Phone is optional; when present it must be 7-15 digits with an optional leading +. */
    public static boolean isValidOptionalPhone(@Nullable String phone) {
        if (isEmpty(phone)) {
            return true;
        }
        String compact = phone.trim().replaceAll("[\\s\\-()]", "");
        return PHONE.matcher(compact).matches();
    }

    public static String normalizePhone(@Nullable String phone) {
        return phone == null ? "" : phone.trim().replaceAll("[\\s\\-()]", "");
    }

    public static boolean isValidName(@Nullable String name) {
        return name != null && name.trim().length() >= 2 && name.trim().length() <= 80;
    }
}
