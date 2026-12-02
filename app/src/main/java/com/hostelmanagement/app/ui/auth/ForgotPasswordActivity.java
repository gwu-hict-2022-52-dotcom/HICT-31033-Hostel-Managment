package com.hostelmanagement.app.ui.auth;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.snackbar.Snackbar;
import com.hostelmanagement.app.databinding.ActivityForgotPasswordBinding;
import com.hostelmanagement.app.utils.Resource;
import com.hostelmanagement.app.viewmodel.AuthViewModel;

public class ForgotPasswordActivity extends AppCompatActivity {

    private ActivityForgotPasswordBinding binding;
    private AuthViewModel viewModel;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityForgotPasswordBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        viewModel.getLoading().observe(this, loading -> {
            binding.progress.setVisibility(loading ? View.VISIBLE : View.INVISIBLE);
            binding.sendButton.setEnabled(!loading);
        });
        viewModel.getMessageEvents().observe(this, event -> {
            Resource<Boolean> resource = event.getContentIfNotHandled();
            if (resource != null) {
                Snackbar.make(binding.getRoot(), resource.messageRes, Snackbar.LENGTH_LONG).show();
            }
        });

        binding.sendButton.setOnClickListener(v -> {
            String email = binding.emailInput.getText() == null
                    ? "" : binding.emailInput.getText().toString().trim();
            int error = viewModel.validateEmailOnly(email);
            binding.emailLayout.setError(error == 0 ? null : getString(error));
            if (error == 0) {
                viewModel.sendPasswordReset(email);
            }
        });
        binding.backButton.setOnClickListener(v -> finish());
        binding.topBackButton.setOnClickListener(v -> finish());
    }
}
