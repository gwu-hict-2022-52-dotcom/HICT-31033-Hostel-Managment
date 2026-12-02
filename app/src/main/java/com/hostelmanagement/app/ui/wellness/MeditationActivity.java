package com.hostelmanagement.app.ui.wellness;

import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.snackbar.Snackbar;
import com.hostelmanagement.app.R;
import com.hostelmanagement.app.databinding.ActivityMeditationBinding;

public class MeditationActivity extends AppCompatActivity {
    private ActivityMeditationBinding binding;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMeditationBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.meditationBackButton.setOnClickListener(v -> finish());
        binding.startMeditationButton.setOnClickListener(v ->
                Snackbar.make(binding.getRoot(),
                        "Meditation session started",
                        Snackbar.LENGTH_SHORT).show());
    }
}
