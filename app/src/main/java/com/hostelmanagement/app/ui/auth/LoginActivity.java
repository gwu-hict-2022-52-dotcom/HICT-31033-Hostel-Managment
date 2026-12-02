
package com.hostelmanagement.app.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.GetCredentialException;
import androidx.credentials.exceptions.GetCredentialUnsupportedException;
import androidx.credentials.exceptions.NoCredentialException;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.libraries.identity.googleid.GetGoogleIdOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.android.material.snackbar.Snackbar;

import com.hostelmanagement.app.R;
import com.hostelmanagement.app.data.model.AuthSession;
import com.hostelmanagement.app.databinding.ActivityLoginBinding;
import com.hostelmanagement.app.utils.Resource;
import com.hostelmanagement.app.viewmodel.AuthViewModel;

public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;
    private AuthViewModel viewModel;
    private CredentialManager credentialManager;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ((android.widget.TextView) binding.getRoot().findViewById(R.id.authProgressText))
                .setText(R.string.auth_step_2);
        ((com.google.android.material.progressindicator.LinearProgressIndicator)
                binding.getRoot().findViewById(R.id.authProgressIndicator))
                .setProgressCompat(50, true);

        viewModel = new ViewModelProvider(this)
                .get(AuthViewModel.class);

        credentialManager = CredentialManager.create(this);

        // Observe loading state
        viewModel.getLoading().observe(this, this::setLoading);

        // Observe authentication result
        viewModel.getSessionEvents().observe(this, event -> {

            Resource<AuthSession> resource =
                    event.getContentIfNotHandled();

            if (resource == null) {
                return;
            }

            if (resource.isSuccess() && resource.data != null) {

                AuthNavigator.openHome(this, resource.data);

            } else if (!resource.isSuccess()) {

                showMessage(resource.messageRes);
            }
        });

        // Login button
        binding.loginButton.setOnClickListener(v -> attemptLogin());

        // Google button
        binding.googleButton.setOnClickListener(v -> startGoogleSignIn());

        // GitHub button
        binding.githubButton.setOnClickListener(
                v -> viewModel.signInWithGitHub(this)
        );

        // Forgot password
        binding.forgotButton.setOnClickListener(v ->
                startActivity(
                        new Intent(this, ForgotPasswordActivity.class)
                )
        );

        // Register
        binding.registerButton.setOnClickListener(v ->
                startActivity(
                        new Intent(this, RegisterActivity.class)
                )
        );

    }

    // ==========================================
    // EMAIL AND PASSWORD LOGIN
    // ==========================================

    private void attemptLogin() {

        String email = text(binding.emailInput.getText());

        String password = binding.passwordInput.getText() == null
                ? ""
                : binding.passwordInput.getText().toString();

        AuthViewModel.FormErrors errors =
                viewModel.validateLogin(email, password);

        binding.emailLayout.setError(
                errors.email == 0
                        ? null
                        : getString(errors.email)
        );

        binding.passwordLayout.setError(
                errors.password == 0
                        ? null
                        : getString(errors.password)
        );

        if (errors.hasErrors()) {
            return;
        }

        viewModel.login(email, password);
    }

    // ==========================================
    // GOOGLE SIGN-IN
    // ==========================================

    private void startGoogleSignIn() {

        try {

            GetGoogleIdOption option =
                    new GetGoogleIdOption.Builder()

                            .setFilterByAuthorizedAccounts(false)

                            // Firebase-generated Web Client ID
                            .setServerClientId(
                                    getString(R.string.default_web_client_id)
                            )

                            .setAutoSelectEnabled(false)
                            .build();

            GetCredentialRequest request =
                    new GetCredentialRequest.Builder()
                            .addCredentialOption(option)
                            .build();

            credentialManager.getCredentialAsync(

                    this,

                    request,

                    new CancellationSignal(),

                    ContextCompat.getMainExecutor(this),

                    new CredentialManagerCallback<>() {

                        @Override
                        public void onResult(
                                GetCredentialResponse response) {

                            handleGoogleCredential(
                                    response.getCredential()
                            );
                        }

                        @Override
                        public void onError(
                                @NonNull GetCredentialException e) {
                            if (e instanceof GetCredentialCancellationException) {
                                viewModel.reportError(R.string.err_google_cancelled);
                            } else if (e instanceof NoCredentialException) {
                                viewModel.reportError(R.string.err_google_no_account);
                            } else if (e instanceof GetCredentialUnsupportedException) {
                                viewModel.reportError(R.string.err_google_play_services);
                            } else {
                                viewModel.reportError(R.string.err_google_failed);
                            }
                        }
                    }
            );

        } catch (RuntimeException e) {
            viewModel.reportError(R.string.err_google_failed);
        }
    }

    // ==========================================
    // HANDLE GOOGLE CREDENTIAL
    // ==========================================

    private void handleGoogleCredential(Credential credential) {

        if (credential instanceof CustomCredential
                && GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                .equals(credential.getType())) {

            try {

                GoogleIdTokenCredential google =
                        GoogleIdTokenCredential.createFrom(
                                credential.getData()
                        );

                String idToken = google.getIdToken();

                if (idToken.isEmpty()) {

                    viewModel.reportError(
                            R.string.err_google_failed
                    );

                    return;
                }

                // Send Google ID Token to Firebase Auth ViewModel
                viewModel.signInWithGoogleIdToken(idToken);

            } catch (RuntimeException e) {

                viewModel.reportError(
                        R.string.err_google_failed
                );
            }

        } else {

            viewModel.reportError(
                    R.string.err_google_failed
            );
        }
    }

    // ==========================================
    // LOADING STATE
    // ==========================================

    private void setLoading(boolean loading) {

        binding.progress.setVisibility(
                loading ? View.VISIBLE : View.INVISIBLE
        );

        binding.loginButton.setEnabled(!loading);
        binding.googleButton.setEnabled(!loading);
        binding.githubButton.setEnabled(!loading);
    }

    // ==========================================
    // ERROR MESSAGE
    // ==========================================

    private void showMessage(int messageRes) {

        Snackbar.make(
                binding.getRoot(),
                messageRes,
                Snackbar.LENGTH_LONG
        ).show();
    }

    // ==========================================
    // TEXT HELPER
    // ==========================================

    private static String text(@Nullable CharSequence value) {

        return value == null
                ? ""
                : value.toString().trim();
    }
}
