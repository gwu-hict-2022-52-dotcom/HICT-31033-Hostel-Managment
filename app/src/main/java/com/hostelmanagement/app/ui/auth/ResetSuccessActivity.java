package com.hostelmanagement.app.ui.auth;

import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.hostelmanagement.app.databinding.ActivityResetSuccessBinding;

public class ResetSuccessActivity extends AppCompatActivity {
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivityResetSuccessBinding binding =
                ActivityResetSuccessBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.backToSignInButton.setOnClickListener(v ->
                AuthNavigator.openLogin(this));
    }
}
