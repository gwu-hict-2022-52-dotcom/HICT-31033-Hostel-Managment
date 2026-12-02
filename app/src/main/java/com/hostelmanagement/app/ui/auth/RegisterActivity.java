package com.hostelmanagement.app.ui.auth;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.snackbar.Snackbar;
import com.hostelmanagement.app.R;
import com.hostelmanagement.app.data.model.AuthSession;
import com.hostelmanagement.app.databinding.ActivityRegisterBinding;
import com.hostelmanagement.app.utils.Resource;
import com.hostelmanagement.app.viewmodel.AuthViewModel;

/**
 * Student self-registration. There is no role selector: new accounts are always students.
 * Admin accounts are granted through a trusted process (custom claim), never from the app.
 */
public class RegisterActivity extends AppCompatActivity {

    private ActivityRegisterBinding binding;
    private AuthViewModel viewModel;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ((android.widget.TextView) binding.getRoot().findViewById(R.id.authProgressText))
                .setText(R.string.auth_step_1);
        ((com.google.android.material.progressindicator.LinearProgressIndicator)
                binding.getRoot().findViewById(R.id.authProgressIndicator))
                .setProgressCompat(25, true);

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        viewModel.getLoading().observe(this, loading -> {
            binding.progress.setVisibility(loading ? View.VISIBLE : View.INVISIBLE);
            binding.registerButton.setEnabled(!loading);
        });
        viewModel.getSessionEvents().observe(this, event -> {
            Resource<AuthSession> resource = event.getContentIfNotHandled();
            if (resource == null) {
                return;
            }
            if (resource.isSuccess() && resource.data != null) {
                AuthNavigator.openHome(this, resource.data);
            } else if (!resource.isSuccess()) {
                Snackbar.make(binding.getRoot(), resource.messageRes, Snackbar.LENGTH_LONG).show();
            }
        });

        binding.registerButton.setOnClickListener(v -> attemptRegister());
        binding.loginLinkButton.setOnClickListener(v -> finish());
    }

    private void attemptRegister() {
        if (!binding.termsCheckbox.isChecked()) {
            Snackbar.make(binding.getRoot(),
                    "Please agree to the Terms and Privacy Policy.",
                    Snackbar.LENGTH_SHORT).show();
            return;
        }
        String name = text(binding.nameInput.getText());
        String email = text(binding.emailInput.getText());
        String phone = text(binding.phoneInput.getText());
        String password = raw(binding.passwordInput.getText());
        String confirm = raw(binding.confirmInput.getText());

        AuthViewModel.FormErrors errors =
                viewModel.validateRegistration(name, email, phone, password, confirm);
        binding.nameLayout.setError(errors.name == 0 ? null : getString(errors.name));
        binding.emailLayout.setError(errors.email == 0 ? null : getString(errors.email));
        binding.phoneLayout.setError(errors.phone == 0 ? null : getString(errors.phone));
        binding.passwordLayout.setError(errors.password == 0 ? null : getString(errors.password));
        binding.confirmLayout.setError(errors.confirm == 0 ? null : getString(errors.confirm));
        if (errors.hasErrors()) {
            return;
        }
        viewModel.register(name, email, phone, password);
    }

    private static String text(@Nullable CharSequence value) {
        return value == null ? "" : value.toString().trim();
    }

    private static String raw(@Nullable CharSequence value) {
        return value == null ? "" : value.toString();
    }
}
