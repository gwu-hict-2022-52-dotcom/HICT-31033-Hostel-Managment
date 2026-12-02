package com.hostelmanagement.app.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.hostelmanagement.app.utils.Role;

/** Immutable snapshot of the signed-in user used for routing. Contains no credentials. */
public final class AuthSession {

    @NonNull public final String uid;
    @Nullable public final String email;
    @Nullable public final String displayName;
    public final boolean emailVerified;
    public final boolean usesPasswordProvider;
    @NonNull public final String role;

    public AuthSession(@NonNull String uid,
                       @Nullable String email,
                       @Nullable String displayName,
                       boolean emailVerified,
                       boolean usesPasswordProvider,
                       @NonNull String role) {
        this.uid = uid;
        this.email = email;
        this.displayName = displayName;
        this.emailVerified = emailVerified;
        this.usesPasswordProvider = usesPasswordProvider;
        this.role = role;
    }

    public boolean isAdmin() {
        return Role.ADMIN.equals(role);
    }

    /** Only email/password accounts must verify; Google and GitHub emails are provider-verified. */
    public boolean requiresEmailVerification() {
        return usesPasswordProvider && !emailVerified;
    }
}
