package com.hostelmanagement.app.ui.auth;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.snackbar.Snackbar;
import com.hostelmanagement.app.R;
import com.hostelmanagement.app.data.model.AuthSession;
import com.hostelmanagement.app.databinding.ActivityRoleHomeBinding;
import com.hostelmanagement.app.databinding.ItemDashboardActionBinding;
import com.hostelmanagement.app.utils.Resource;
import com.hostelmanagement.app.viewmodel.AuthViewModel;

/**
 * Base for the role landing screens. It re-checks the session so a student can never sit on the
 * admin screen (and vice versa) in the UI. Real data protection is enforced by Firestore
 * Security Rules, not by this navigation.
 */
public abstract class RoleHomeActivity extends AppCompatActivity {

    protected ActivityRoleHomeBinding binding;
    private AuthViewModel viewModel;

    protected abstract boolean expectsAdmin();

    @StringRes
    protected abstract int titleRes();

    @StringRes
    protected abstract int[] actionTitles();

    @StringRes
    protected abstract int[] actionDescriptions();

    protected abstract void openAction(int index);

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRoleHomeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        binding.homeTitle.setText(titleRes());
        configureDashboard();

        viewModel.getSessionEvents().observe(this, event -> {
            Resource<AuthSession> resource = event.getContentIfNotHandled();
            if (resource == null) {
                return;
            }
            if (!resource.isSuccess() || resource.data == null) {
                AuthNavigator.openLogin(this);
                return;
            }
            onSession(resource.data);
        });

        binding.logoutButton.setOnClickListener(v -> {
            viewModel.signOut();
            AuthNavigator.openLogin(this);
        });

        viewModel.restoreSession();
    }

    private void onSession(@NonNull AuthSession session) {
        if (session.requiresEmailVerification() || session.isAdmin() != expectsAdmin()) {
            AuthNavigator.openHome(this, session);
            return;
        }
        String who = session.displayName != null && !session.displayName.isEmpty()
                ? session.displayName : session.email;
        binding.homeSubtitle.setText(getString(R.string.signed_in_as, who));
        binding.profileName.setText(who);
        binding.profileMeta.setText(session.email);
        if (!expectsAdmin()) {
            String firstName = who == null || who.isEmpty()
                    ? "Student"
                    : who.trim().split("\\s+")[0];
            binding.homeTitle.setText(getString(R.string.welcome_name, firstName));
        }
    }

    private void configureDashboard() {
        int[] titles = actionTitles();
        int[] descriptions = actionDescriptions();
        ItemDashboardActionBinding[] cards = {
                binding.actionCardOne,
                binding.actionCardTwo,
                binding.actionCardThree,
                binding.actionCardFour
        };

        for (int i = 0; i < cards.length; i++) {
            cards[i].actionTitle.setText(titles[i]);
            cards[i].actionDescription.setText(descriptions[i]);

            int index = i;
            cards[i].getRoot().setOnClickListener(v ->
                    openAction(index)
            );
        }
    }
}
