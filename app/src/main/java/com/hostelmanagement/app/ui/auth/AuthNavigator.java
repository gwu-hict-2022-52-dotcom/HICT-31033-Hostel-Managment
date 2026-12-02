package com.hostelmanagement.app.ui.auth;

import android.app.Activity;
import android.content.Intent;

import androidx.annotation.NonNull;

import com.hostelmanagement.app.data.model.AuthSession;
import com.hostelmanagement.app.ui.admin.AdminHomeActivity;
import com.hostelmanagement.app.ui.student.StudentHomeActivity;

/** Role-based navigation. The destination is decided only by the verified token claim. */
public final class AuthNavigator {

    private AuthNavigator() {
    }

    public static void openHome(@NonNull Activity from, @NonNull AuthSession session) {
        Class<?> target;
        if (session.requiresEmailVerification()) {
            target = VerifyEmailActivity.class;
        } else {
            target = RoleConfirmationActivity.class;
        }
        start(from, target);
    }

    public static void openHomeAfterConfirmation(@NonNull Activity from,
                                                  @NonNull AuthSession session) {
        Class<?> target = session.isAdmin()
                ? AdminHomeActivity.class
                : StudentHomeActivity.class;
        start(from, target);
    }

    public static void openLogin(@NonNull Activity from) {
        start(from, LoginActivity.class);
    }

    private static void start(Activity from, Class<?> target) {
        Intent intent = new Intent(from, target);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        from.startActivity(intent);
        from.finish();
    }
}
