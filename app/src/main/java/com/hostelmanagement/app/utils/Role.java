package com.hostelmanagement.app.utils;

import androidx.annotation.Nullable;

/**
 * Application roles. The role is NEVER read from a Firestore document or chosen by the client.
 * It comes only from the "role" custom claim on the Firebase ID token, set by a trusted
 * process (see tools/set-admin-claim.js). A missing or unknown claim means STUDENT.
 */
public final class Role {

    public static final String ADMIN = "ADMIN";
    public static final String STUDENT = "STUDENT";
    public static final String CLAIM_KEY = "role";

    private Role() {
    }

    /** Accepts only the exact trusted ADMIN claim and defaults every other value to STUDENT. */
    public static String fromClaim(@Nullable Object claim) {
        if (claim instanceof String) {
            String normalized = ((String) claim).trim();
            if (ADMIN.equals(normalized)) {
                return ADMIN;
            }
        }
        return STUDENT;
    }
}
