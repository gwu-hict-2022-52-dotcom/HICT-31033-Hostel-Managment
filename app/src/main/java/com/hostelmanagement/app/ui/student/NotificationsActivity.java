package com.hostelmanagement.app.ui.student;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.android.material.card.MaterialCardView;
import com.hostelmanagement.app.R;
import com.hostelmanagement.app.databinding.ActivityNotificationsBinding;
import com.hostelmanagement.app.viewmodel.HostelViewModel;

import java.util.ArrayList;
import java.util.List;

public class NotificationsActivity extends AppCompatActivity {
    private static final String PREFS = "hostel_notifications";
    private static final String QUEUE = "queued";

    private ActivityNotificationsBinding binding;
    private SharedPreferences prefs;
    private HostelViewModel viewModel;
    private QuerySnapshot notificationRecords;
    private String uid;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityNotificationsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE);

        binding.backButton.setOnClickListener(v -> finish());
        binding.markReadButton.setOnClickListener(v -> markAllRead());

        updateSyncStatus();
        viewModel = new ViewModelProvider(this).get(HostelViewModel.class);
        viewModel.getLoading().observe(this, loading ->
                binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE));
        viewModel.getError().observe(this, message -> {
            if (message != null && !message.trim().isEmpty()) {
                Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
            }
        });
        viewModel.getNotificationRecords().observe(this, this::renderNotifications);

        uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) {
            binding.emptyText.setText(R.string.notification_sign_in_required);
            binding.emptyText.setVisibility(View.VISIBLE);
        } else {
            viewModel.loadStudentNotifications(uid);
        }
    }

    private void updateSyncStatus() {
        ConnectivityManager manager =
                (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        boolean online = false;
        if (manager != null) {
            Network network = manager.getActiveNetwork();
            NetworkCapabilities capabilities =
                    network == null ? null : manager.getNetworkCapabilities(network);
            online = capabilities != null &&
                    capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
        }

        binding.connectivityText.setText(online
                ? getString(R.string.online)
                : getString(R.string.offline));
        int queued = prefs.getInt(QUEUE, 0);
        binding.queuedText.setText(queued == 0
                ? getString(R.string.sync_ready)
                : getString(R.string.sync_pending) + " (" + queued + ")");
    }

    private void renderNotifications(QuerySnapshot snapshot) {
        binding.notificationList.removeAllViews();
        notificationRecords = snapshot;
        if (snapshot == null) {
            binding.emptyText.setVisibility(View.GONE);
            binding.markReadButton.setEnabled(false);
            return;
        }
        if (snapshot.isEmpty()) {
            binding.emptyText.setText(R.string.no_notifications);
            binding.emptyText.setVisibility(View.VISIBLE);
            binding.markReadButton.setEnabled(false);
            return;
        }

        binding.emptyText.setVisibility(View.GONE);
        boolean hasUnread = false;
        for (DocumentSnapshot document : snapshot) {
            String title = document.getString("title");
            String body = document.getString("body");
            boolean unread = !Boolean.TRUE.equals(document.getBoolean("read"));
            hasUnread |= unread;
            addNotification(
                    title == null ? getString(R.string.notifications) : title,
                    body == null ? "" : body,
                    unread);
        }
        binding.markReadButton.setEnabled(hasUnread);
    }

    private void markAllRead() {
        if (uid == null || notificationRecords == null) return;
        List<String> unreadIds = new ArrayList<>();
        for (DocumentSnapshot document : notificationRecords) {
            if (!Boolean.TRUE.equals(document.getBoolean("read"))) {
                unreadIds.add(document.getId());
            }
        }
        if (unreadIds.isEmpty()) return;
        viewModel.markNotificationsRead(unreadIds, () -> {
            Snackbar.make(binding.getRoot(), R.string.notification_marked_read,
                    Snackbar.LENGTH_SHORT).show();
            viewModel.loadStudentNotifications(uid);
        });
    }

    private void addNotification(String title, String detail, boolean unread) {
        MaterialCardView card = new MaterialCardView(this);
        card.setCardElevation(dp(2));
        card.setRadius(dp(16));
        card.setStrokeWidth(dp(1));
        card.setCardBackgroundColor(com.google.android.material.color.MaterialColors.getColor(
                card, unread ? com.google.android.material.R.attr.colorPrimaryContainer
                        : com.google.android.material.R.attr.colorSurfaceContainerLow));
        card.setStrokeColor(com.google.android.material.color.MaterialColors.getColor(
                card, unread ? com.google.android.material.R.attr.colorPrimary
                        : com.google.android.material.R.attr.colorOutlineVariant));

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
        cardParams.bottomMargin = dp(10);
        card.setLayoutParams(cardParams);

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(16), dp(14), dp(16), dp(14));

        TextView titleView = new TextView(this);
        titleView.setText(title);
        titleView.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleMedium);
        titleView.setTypeface(titleView.getTypeface(), android.graphics.Typeface.BOLD);

        TextView detailView = new TextView(this);
        detailView.setText(detail);
        detailView.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_BodyMedium);
        detailView.setPadding(0, dp(5), 0, 0);

        body.addView(titleView);
        body.addView(detailView);
        card.addView(body);
        binding.notificationList.addView(card);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
