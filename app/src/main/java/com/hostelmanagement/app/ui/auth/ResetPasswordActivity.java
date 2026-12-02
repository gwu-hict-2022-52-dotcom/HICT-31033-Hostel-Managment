package com.hostelmanagement.app.ui.auth;

import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.hostelmanagement.app.R;
import com.hostelmanagement.app.databinding.ActivityResetPasswordBinding;

public class ResetPasswordActivity extends AppCompatActivity {
    private ActivityResetPasswordBinding binding;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityResetPasswordBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.resetPasswordButton.setOnClickListener(v -> {
            String password = binding.newPasswordInput.getText().toString();
            String confirm = binding.confirmPasswordInput.getText().toString();
            if (password.length() < 8) {
                binding.newPasswordInput.setError(getString(R.string.err_password_short));
                return;
            }
            if (!password.equals(confirm)) {
                binding.confirmPasswordInput.setError(getString(R.string.err_password_mismatch));
                return;
            }
            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
            if (user == null) {
                Snackbar.make(binding.getRoot(), R.string.profile_sign_in_required,
                        Snackbar.LENGTH_LONG).show();
                return;
            }
            user.updatePassword(password).addOnSuccessListener(unused ->
                            startActivity(new Intent(this, ResetSuccessActivity.class)))
                    .addOnFailureListener(error ->
                            Snackbar.make(binding.getRoot(), R.string.err_generic,
                                    Snackbar.LENGTH_LONG).show());
        });
    }
}
