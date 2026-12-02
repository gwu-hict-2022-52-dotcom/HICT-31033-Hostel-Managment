package com.hostelmanagement.app.ui.auth;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.hostelmanagement.app.R;
import com.hostelmanagement.app.data.model.AuthSession;
import com.hostelmanagement.app.utils.Resource;
import com.hostelmanagement.app.viewmodel.AuthViewModel;

/** Shows the brand for a moment, restores any existing session and routes by role. */
public class SplashActivity extends AppCompatActivity {

    private static final long MIN_SPLASH_MS = 700;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Resource<AuthSession> pending;
    private boolean minTimeElapsed = false;
    private boolean routed = false;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        AuthViewModel viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        viewModel.getSessionEvents().observe(this, event -> {
            Resource<AuthSession> resource = event.getContentIfNotHandled();
            if (resource != null) {
                pending = resource;
                routeIfReady();
            }
        });

        handler.postDelayed(() -> {
            minTimeElapsed = true;
            routeIfReady();
        }, MIN_SPLASH_MS);

        viewModel.restoreSession();
    }

    private void routeIfReady() {
        if (routed || !minTimeElapsed || pending == null) {
            return;
        }
        routed = true;
        if (pending.isSuccess() && pending.data != null) {
            AuthNavigator.openHome(this, pending.data);
        } else {
            // Signed out, or the session could not be restored: start at login.
            AuthNavigator.openLogin(this);
        }
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
