package com.hostelmanagement.app.data.remote.firebase;

import android.app.Activity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GetTokenResult;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.auth.OAuthProvider;
import com.google.firebase.auth.UserInfo;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.hostelmanagement.app.data.model.AuthSession;
import com.hostelmanagement.app.utils.Role;

import java.util.HashMap;
import java.util.Map;

/**
 * Thin wrapper around Firebase Authentication and the users/{uid} profile document.
 * Only repositories talk to this class; Activities and ViewModels never see Firebase.
 */
public class AuthRemoteDataSource {

    public static final String USERS = "users";

    private final FirebaseAuth auth;
    private final FirebaseFirestore db;

    public AuthRemoteDataSource() {
        this.auth = FirebaseAuth.getInstance();
        this.db = FirebaseFirestore.getInstance();
    }

    @Nullable
    public FirebaseUser currentUser() {
        return auth.getCurrentUser();
    }

    public Task<AuthResult> signInWithEmail(@NonNull String email, @NonNull String password) {
        return auth.signInWithEmailAndPassword(email, password);
    }

    public Task<AuthResult> createUser(@NonNull String email, @NonNull String password) {
        return auth.createUserWithEmailAndPassword(email, password);
    }

    public Task<AuthResult> signInWithGoogleIdToken(@NonNull String idToken) {
        return auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null));
    }

    /**
     * GitHub sign-in through Firebase's OAuth flow. The GitHub client secret lives only in the
     * Firebase Console; the app never sees it.
     */
    public Task<AuthResult> signInWithGitHub(@NonNull Activity activity) {
        OAuthProvider.Builder provider = OAuthProvider.newBuilder("github.com");
        provider.addCustomParameter("allow_signup", "true");
        provider.setScopes(java.util.Collections.singletonList("user:email"));
        Task<AuthResult> pending = auth.getPendingAuthResult();
        if (pending != null) {
            return pending;
        }
        return auth.startActivityForSignInWithProvider(activity, provider.build());
    }

    public Task<Void> sendPasswordReset(@NonNull String email) {
        return auth.sendPasswordResetEmail(email);
    }

    public Task<Void> updateDisplayName(@NonNull FirebaseUser user, @NonNull String name) {
        return user.updateProfile(new UserProfileChangeRequest.Builder().setDisplayName(name).build());
    }

    public Task<Void> sendVerificationEmail(@NonNull FirebaseUser user) {
        return user.sendEmailVerification();
    }

    public Task<Void> reload(@NonNull FirebaseUser user) {
        return user.reload();
    }

    public void signOut() {
        auth.signOut();
    }

    /**
     * Creates users/{uid} only if it does not exist yet. Never writes a role: authorization is
     * carried by custom claims. Safe to call on every sign-in (also repairs a profile whose
     * creation failed during registration).
     */
    public Task<Void> ensureProfile(@NonNull FirebaseUser user,
                                    @Nullable String phone,
                                    @NonNull String provider) {
        final com.google.firebase.firestore.DocumentReference ref =
                db.collection(USERS).document(user.getUid());
        return ref.get().continueWithTask(task -> {
            if (!task.isSuccessful()) {
                return Tasks.<Void>forException(task.getException());
            }

            DocumentSnapshot snapshot = task.getResult();
            String fullName;
            Task<Void> profileWrite;
            if (snapshot != null && snapshot.exists()) {
                fullName = snapshot.getString("fullName");
                if (fullName == null || fullName.trim().isEmpty()) {
                    fullName = displayName(user);
                }
                profileWrite = Tasks.forResult(null);
            } else {
                fullName = displayName(user);
                Map<String, Object> data = new HashMap<>();
                data.put("fullName", fullName);
                data.put("email", user.getEmail() == null ? "" : user.getEmail());
                data.put("authProvider", provider);
                if (phone != null && !phone.isEmpty()) {
                    data.put("phone", phone);
                }
                data.put("createdAt", FieldValue.serverTimestamp());
                data.put("updatedAt", FieldValue.serverTimestamp());
                profileWrite = ref.set(data);
            }

            String directoryName = fullName;
            return profileWrite.continueWithTask(writeTask -> {
                if (!writeTask.isSuccessful()) {
                    return Tasks.forException(writeTask.getException());
                }
                Map<String, Object> directoryData = new HashMap<>();
                directoryData.put("userId", user.getUid());
                directoryData.put("fullName", directoryName);
                directoryData.put("updatedAt", FieldValue.serverTimestamp());
                return db.collection("students").document(user.getUid()).set(directoryData);
            });
        });
    }

    private String displayName(@NonNull FirebaseUser user) {
        String name = user.getDisplayName();
        return name == null || name.trim().isEmpty() ? "Student" : name.trim();
    }

    /**
     * Builds a routing session from the ID token. The role comes only from the "role" custom
     * claim. When forceRefresh is true the token is fetched from the server so a newly granted
     * claim takes effect.
     */
    public Task<AuthSession> buildSession(@NonNull FirebaseUser user, boolean forceRefresh) {
        return user.getIdToken(forceRefresh).continueWith(task -> {
            GetTokenResult result = task.getResult();
            String role = Role.fromClaim(result.getClaims().get(Role.CLAIM_KEY));
            boolean password = false;
            for (UserInfo info : user.getProviderData()) {
                if (EmailAuthProvider.PROVIDER_ID.equals(info.getProviderId())) {
                    password = true;
                }
            }
            return new AuthSession(
                    user.getUid(),
                    user.getEmail(),
                    user.getDisplayName(),
                    user.isEmailVerified(),
                    password,
                    role);
        });
    }
}
