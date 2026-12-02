package com.hostelmanagement.app.data.repository;

import android.app.Activity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.android.gms.tasks.Task;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseUser;
import com.hostelmanagement.app.R;
import com.hostelmanagement.app.data.model.AuthSession;
import com.hostelmanagement.app.data.remote.firebase.AuthRemoteDataSource;
import com.hostelmanagement.app.utils.Resource;
import com.hostelmanagement.app.utils.Validators;

/**
 * Single source of truth for authentication. Each call returns a LiveData that is set exactly
 * once with a Resource (success or error).
 */
public class AuthRepository {

    private static volatile AuthRepository instance;

    private final AuthRemoteDataSource remote;

    private AuthRepository(AuthRemoteDataSource remote) {
        this.remote = remote;
    }

    public static AuthRepository getInstance() {
        if (instance == null) {
            synchronized (AuthRepository.class) {
                if (instance == null) {
                    instance = new AuthRepository(new AuthRemoteDataSource());
                }
            }
        }
        return instance;
    }

    // ---------------------------------------------------------------- session

    /** Success with null data means nobody is signed in. */
    public LiveData<Resource<AuthSession>> restoreSession() {
        MutableLiveData<Resource<AuthSession>> out = new MutableLiveData<>();
        FirebaseUser user = remote.currentUser();
        if (user == null) {
            out.setValue(Resource.success(null));
            return out;
        }
        // Prefer a fresh token so a newly granted admin claim applies; fall back to the
        // cached token when offline.
        remote.buildSession(user, true).addOnCompleteListener(fresh -> {
            if (fresh.isSuccessful()) {
                out.setValue(Resource.success(fresh.getResult()));
            } else {
                remote.buildSession(user, false).addOnCompleteListener(cached -> {
                    if (cached.isSuccessful()) {
                        out.setValue(Resource.success(cached.getResult()));
                    } else {
                        out.setValue(Resource.error(mapError(cached.getException())));
                    }
                });
            }
        });
        return out;
    }

    public void signOut() {
        remote.signOut();
    }

    // ------------------------------------------------------------ email/password

    public LiveData<Resource<AuthSession>> login(@NonNull String email, @NonNull String password) {
        MutableLiveData<Resource<AuthSession>> out = new MutableLiveData<>();
        remote.signInWithEmail(email.trim(), password)
                .addOnSuccessListener(result -> {
                    FirebaseUser user = result.getUser();
                    if (user == null) {
                        out.setValue(Resource.error(R.string.err_generic));
                        return;
                    }
                    // Best effort: repairs a missing profile document, never blocks sign-in.
                    remote.ensureProfile(user, null, "password")
                            .addOnCompleteListener(t -> finishWithSession(user, out));
                })
                .addOnFailureListener(e -> out.setValue(Resource.error(mapError(e))));
        return out;
    }

    public LiveData<Resource<AuthSession>> register(@NonNull String fullName,
                                                    @NonNull String email,
                                                    @Nullable String phone,
                                                    @NonNull String password) {
        MutableLiveData<Resource<AuthSession>> out = new MutableLiveData<>();
        final String name = fullName.trim();
        final String cleanPhone = Validators.normalizePhone(phone);
        remote.createUser(email.trim(), password)
                .addOnSuccessListener(result -> {
                    FirebaseUser user = result.getUser();
                    if (user == null) {
                        out.setValue(Resource.error(R.string.err_generic));
                        return;
                    }
                    // The account exists now. A failed profile write or verification email does
                    // not undo it: ensureProfile() repairs the profile at next sign-in and the
                    // verification email can be resent from the verify screen.
                    remote.updateDisplayName(user, name).addOnCompleteListener(t1 ->
                            remote.ensureProfile(user, cleanPhone, "password").addOnCompleteListener(t2 ->
                                    remote.sendVerificationEmail(user).addOnCompleteListener(t3 ->
                                            finishWithSession(user, out))));
                })
                .addOnFailureListener(e -> out.setValue(Resource.error(mapError(e))));
        return out;
    }

    public LiveData<Resource<Boolean>> sendPasswordReset(@NonNull String email) {
        MutableLiveData<Resource<Boolean>> out = new MutableLiveData<>();
        remote.sendPasswordReset(email.trim()).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                out.setValue(Resource.success(true, R.string.msg_reset_sent));
                return;
            }
            Exception e = task.getException();
            // Do not reveal whether an email is registered (account enumeration).
            if (e instanceof FirebaseAuthInvalidUserException) {
                out.setValue(Resource.success(true, R.string.msg_reset_sent));
            } else {
                out.setValue(Resource.error(mapError(e)));
            }
        });
        return out;
    }

    // ----------------------------------------------------------------- verification

    public LiveData<Resource<Boolean>> resendVerificationEmail() {
        MutableLiveData<Resource<Boolean>> out = new MutableLiveData<>();
        FirebaseUser user = remote.currentUser();
        if (user == null) {
            out.setValue(Resource.error(R.string.err_generic));
            return out;
        }
        remote.sendVerificationEmail(user).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                out.setValue(Resource.success(true, R.string.msg_verification_sent));
            } else {
                out.setValue(Resource.error(mapError(task.getException())));
            }
        });
        return out;
    }

    /** Reloads the user from the server and returns the refreshed session. */
    public LiveData<Resource<AuthSession>> refreshVerification() {
        MutableLiveData<Resource<AuthSession>> out = new MutableLiveData<>();
        FirebaseUser user = remote.currentUser();
        if (user == null) {
            out.setValue(Resource.error(R.string.err_generic));
            return out;
        }
        remote.reload(user).addOnCompleteListener(task -> {
            if (!task.isSuccessful()) {
                out.setValue(Resource.error(mapError(task.getException())));
                return;
            }
            FirebaseUser refreshed = remote.currentUser();
            if (refreshed == null) {
                out.setValue(Resource.error(R.string.err_generic));
                return;
            }
            finishWithSession(refreshed, out);
        });
        return out;
    }

    // ------------------------------------------------------------------ social

    public LiveData<Resource<AuthSession>> signInWithGoogle(@NonNull String idToken) {
        MutableLiveData<Resource<AuthSession>> out = new MutableLiveData<>();
        remote.signInWithGoogleIdToken(idToken)
                .addOnSuccessListener(result -> onSocialSuccess(result.getUser(), "google.com", out))
                .addOnFailureListener(e -> out.setValue(Resource.error(mapError(e))));
        return out;
    }

    public LiveData<Resource<AuthSession>> signInWithGitHub(@NonNull Activity activity) {
        MutableLiveData<Resource<AuthSession>> out = new MutableLiveData<>();
        remote.signInWithGitHub(activity)
                .addOnSuccessListener(result -> onSocialSuccess(result.getUser(), "github.com", out))
                .addOnFailureListener(e -> {
                    if (e instanceof FirebaseAuthException) {
                        String code = ((FirebaseAuthException) e).getErrorCode();
                        if ("ERROR_OPERATION_NOT_ALLOWED".equals(code)) {
                            out.setValue(Resource.error(R.string.err_github_provider_disabled));
                        } else if ("ERROR_CANCELLED_BY_USER".equals(code)
                                || "WEB_CONTEXT_CANCELED".equals(code)) {
                            out.setValue(Resource.error(R.string.err_github_cancelled));
                        } else if ("ERROR_INVALID_OAUTH_CLIENT_ID".equals(code)
                                || "ERROR_INVALID_OAUTH_PROVIDER".equals(code)
                                || "ERROR_INVALID_CREDENTIAL".equals(code)) {
                            out.setValue(Resource.error(R.string.err_github_provider));
                        } else {
                            out.setValue(Resource.error(mapError(e)));
                        }
                    } else if (e instanceof FirebaseNetworkException) {
                        out.setValue(Resource.error(R.string.err_network));
                    } else {
                        out.setValue(Resource.error(R.string.err_github_failed));
                    }
                });
        return out;
    }

    // ----------------------------------------------------------------- helpers

    private void onSocialSuccess(@Nullable FirebaseUser user,
                                 @NonNull String provider,
                                 @NonNull MutableLiveData<Resource<AuthSession>> out) {
        if (user == null) {
            out.setValue(Resource.error(R.string.err_generic));
            return;
        }
        remote.ensureProfile(user, null, provider)
                .addOnCompleteListener(t -> finishWithSession(user, out));
    }

    private void finishWithSession(@NonNull FirebaseUser user,
                                   @NonNull MutableLiveData<Resource<AuthSession>> out) {
        Task<AuthSession> task = remote.buildSession(user, true);
        task.addOnCompleteListener(t -> {
            if (t.isSuccessful()) {
                out.setValue(Resource.success(t.getResult()));
            } else {
                out.setValue(Resource.error(mapError(t.getException())));
            }
        });
    }

    static int mapError(@Nullable Exception e) {
        if (e instanceof FirebaseNetworkException) {
            return R.string.err_network;
        }
        if (e instanceof FirebaseTooManyRequestsException) {
            return R.string.err_too_many_requests;
        }
        if (e instanceof FirebaseAuthUserCollisionException) {
            String code = ((FirebaseAuthUserCollisionException) e).getErrorCode();
            return "ERROR_EMAIL_ALREADY_IN_USE".equals(code)
                    ? R.string.err_email_in_use
                    : R.string.err_account_exists_other_provider;
        }
        if (e instanceof FirebaseAuthInvalidUserException) {
            String code = ((FirebaseAuthInvalidUserException) e).getErrorCode();
            return "ERROR_USER_DISABLED".equals(code)
                    ? R.string.err_account_disabled
                    : R.string.err_invalid_credentials;
        }
        if (e instanceof FirebaseAuthInvalidCredentialsException) {
            return R.string.err_invalid_credentials;
        }
        return R.string.err_generic;
    }
}
