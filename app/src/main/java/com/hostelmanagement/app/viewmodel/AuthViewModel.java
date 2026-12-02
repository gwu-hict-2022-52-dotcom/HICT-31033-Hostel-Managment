package com.hostelmanagement.app.viewmodel;

import android.app.Activity;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.hostelmanagement.app.R;
import com.hostelmanagement.app.data.model.AuthSession;
import com.hostelmanagement.app.data.repository.AuthRepository;
import com.hostelmanagement.app.utils.Event;
import com.hostelmanagement.app.utils.Resource;
import com.hostelmanagement.app.utils.Validators;

/**
 * Authentication state for all auth screens. Views observe one-shot events and a loading flag;
 * they never touch Firebase.
 */
public class AuthViewModel extends ViewModel {

    /** Field-level validation result for forms. 0 means the field is valid. */
    public static final class FormErrors {
        public int name;
        public int email;
        public int phone;
        public int password;
        public int confirm;

        public boolean hasErrors() {
            return name != 0 || email != 0 || phone != 0 || password != 0 || confirm != 0;
        }
    }

    private final AuthRepository repository;

    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MediatorLiveData<Event<Resource<AuthSession>>> sessionEvents = new MediatorLiveData<>();
    private final MediatorLiveData<Event<Resource<Boolean>>> messageEvents = new MediatorLiveData<>();

    public AuthViewModel() {
        this(AuthRepository.getInstance());
    }

    AuthViewModel(AuthRepository repository) {
        this.repository = repository;
    }

    public LiveData<Boolean> getLoading() {
        return loading;
    }

    public LiveData<Event<Resource<AuthSession>>> getSessionEvents() {
        return sessionEvents;
    }

    public LiveData<Event<Resource<Boolean>>> getMessageEvents() {
        return messageEvents;
    }

    // ------------------------------------------------------------ validation

    public FormErrors validateLogin(String email, String password) {
        FormErrors errors = new FormErrors();
        if (Validators.isEmpty(email)) {
            errors.email = R.string.err_email_required;
        } else if (!Validators.isValidEmail(email)) {
            errors.email = R.string.err_email_invalid;
        }
        if (password == null || password.isEmpty()) {
            errors.password = R.string.err_password_required;
        }
        return errors;
    }

    public FormErrors validateRegistration(String name, String email, String phone,
                                           String password, String confirm) {
        FormErrors errors = new FormErrors();
        if (!Validators.isValidName(name)) {
            errors.name = R.string.err_name_required;
        }
        if (Validators.isEmpty(email)) {
            errors.email = R.string.err_email_required;
        } else if (!Validators.isValidEmail(email)) {
            errors.email = R.string.err_email_invalid;
        }
        if (!Validators.isValidOptionalPhone(phone)) {
            errors.phone = R.string.err_phone_invalid;
        }
        if (password == null || password.isEmpty()) {
            errors.password = R.string.err_password_required;
        } else if (!Validators.isPasswordLongEnough(password)) {
            errors.password = R.string.err_password_short;
        } else if (!Validators.isPasswordStrongEnough(password)) {
            errors.password = R.string.err_password_weak;
        }
        if (confirm == null || !confirm.equals(password)) {
            errors.confirm = R.string.err_password_mismatch;
        }
        return errors;
    }

    public int validateEmailOnly(String email) {
        if (Validators.isEmpty(email)) {
            return R.string.err_email_required;
        }
        return Validators.isValidEmail(email) ? 0 : R.string.err_email_invalid;
    }

    // --------------------------------------------------------------- actions

    public void restoreSession() {
        runSession(repository.restoreSession());
    }

    public void login(@NonNull String email, @NonNull String password) {
        runSession(repository.login(email, password));
    }

    public void register(@NonNull String name, @NonNull String email, String phone,
                         @NonNull String password) {
        runSession(repository.register(name, email, phone, password));
    }

    public void signInWithGoogleIdToken(@NonNull String idToken) {
        runSession(repository.signInWithGoogle(idToken));
    }

    public void signInWithGitHub(@NonNull Activity activity) {
        runSession(repository.signInWithGitHub(activity));
    }

    public void refreshVerification() {
        runSession(repository.refreshVerification());
    }

    public void sendPasswordReset(@NonNull String email) {
        runMessage(repository.sendPasswordReset(email));
    }

    public void resendVerificationEmail() {
        runMessage(repository.resendVerificationEmail());
    }

    public void signOut() {
        repository.signOut();
    }

    /** Reports a failure that happened in the UI layer (e.g. Google picker cancelled). */
    public void reportError(int messageRes) {
        sessionEvents.setValue(new Event<>(Resource.<AuthSession>error(messageRes)));
    }

    // --------------------------------------------------------------- helpers

    private void runSession(LiveData<Resource<AuthSession>> source) {
        loading.setValue(true);
        sessionEvents.addSource(source, resource -> {
            sessionEvents.removeSource(source);
            loading.setValue(false);
            sessionEvents.setValue(new Event<>(resource));
        });
    }

    private void runMessage(LiveData<Resource<Boolean>> source) {
        loading.setValue(true);
        messageEvents.addSource(source, resource -> {
            messageEvents.removeSource(source);
            loading.setValue(false);
            messageEvents.setValue(new Event<>(resource));
        });
    }
}
