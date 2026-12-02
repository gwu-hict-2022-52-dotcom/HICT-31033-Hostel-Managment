package com.hostelmanagement.app.ui.auth;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.snackbar.Snackbar;
import com.hostelmanagement.app.R;
import com.hostelmanagement.app.data.model.AuthSession;
import com.hostelmanagement.app.databinding.ActivityVerifyEmailBinding;
import com.hostelmanagement.app.utils.Resource;
import com.hostelmanagement.app.viewmodel.AuthViewModel;

/** Blocks email/password accounts from the app until their email address is verified. */
public class VerifyEmailActivity extends AppCompatActivity {

    private ActivityVerifyEmailBinding binding;
    private AuthViewModel viewModel;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityVerifyEmailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ((android.widget.TextView) binding.getRoot().findViewById(R.id.authProgressText))
                .setText(R.string.auth_step_3);
        ((com.google.android.material.progressindicator.LinearProgressIndicator)
                binding.getRoot().findViewById(R.id.authProgressIndicator))
                .setProgressCompat(75, true);

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        viewModel.getLoading().observe(this, loading -> {
            binding.progress.setVisibility(loading ? View.VISIBLE : View.INVISIBLE);
            binding.verifiedButton.setEnabled(!loading);
            binding.resendButton.setEnabled(!loading);
        });

        viewModel.getSessionEvents().observe(this, event -> {
            Resource<AuthSession> resource = event.getContentIfNotHandled();
            if (resource == null) {
                return;
            }
            if (!resource.isSuccess()) {
                Snackbar.make(binding.getRoot(), resource.messageRes, Snackbar.LENGTH_LONG).show();
            } else if (resource.data != null && resource.data.requiresEmailVerification()) {
                Snackbar.make(binding.getRoot(), R.string.msg_not_verified_yet,
                        Snackbar.LENGTH_LONG).show();
            } else if (resource.data != null) {
                AuthNavigator.openHome(this, resource.data);
            }
        });

        viewModel.getMessageEvents().observe(this, event -> {
            Resource<Boolean> resource = event.getContentIfNotHandled();
            if (resource != null) {
                Snackbar.make(binding.getRoot(), resource.messageRes, Snackbar.LENGTH_LONG).show();
            }
        });

        binding.verifyMessage.setText(R.string.verify_message);
        binding.verifiedButton.setOnClickListener(v -> viewModel.refreshVerification());
        binding.resendButton.setOnClickListener(v -> viewModel.resendVerificationEmail());
        binding.logoutButton.setOnClickListener(v -> {
            viewModel.signOut();
            AuthNavigator.openLogin(this);
        });
    }
}
