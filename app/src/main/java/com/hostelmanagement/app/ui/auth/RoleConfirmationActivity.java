package com.hostelmanagement.app.ui.auth;

import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.hostelmanagement.app.R;
import com.hostelmanagement.app.databinding.ActivityRoleConfirmationBinding;
import com.hostelmanagement.app.viewmodel.AuthViewModel;

public class RoleConfirmationActivity extends AppCompatActivity {
    private ActivityRoleConfirmationBinding binding;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRoleConfirmationBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        android.widget.TextView progressText =
                binding.getRoot().findViewById(R.id.authProgressText);
        LinearProgressIndicator progress =
                binding.getRoot().findViewById(R.id.authProgressIndicator);
        progressText.setText(R.string.auth_step_4);
        progress.setProgressCompat(100, true);

        AuthViewModel viewModel =
                new ViewModelProvider(this).get(AuthViewModel.class);
        binding.proceedButton.setOnClickListener(v ->
                viewModel.restoreSession());
        viewModel.getSessionEvents().observe(this, event -> {
            var resource = event.getContentIfNotHandled();
            if (resource != null && resource.isSuccess() && resource.data != null) {
                AuthNavigator.openHomeAfterConfirmation(this, resource.data);
            }
        });
    }
}
