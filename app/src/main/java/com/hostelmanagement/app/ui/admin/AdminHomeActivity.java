package com.hostelmanagement.app.ui.admin;

import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.snackbar.Snackbar;
import com.hostelmanagement.app.R;
import com.hostelmanagement.app.databinding.ActivityAdminDashboardBinding;
import com.hostelmanagement.app.ui.auth.AuthNavigator;
import com.hostelmanagement.app.ui.module.ProfileActivity;
import com.hostelmanagement.app.ui.student.NotificationsActivity;
import com.hostelmanagement.app.viewmodel.AuthViewModel;
import com.hostelmanagement.app.viewmodel.HostelViewModel;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class AdminHomeActivity extends AppCompatActivity {
    private ActivityAdminDashboardBinding binding;
    private HostelViewModel hostelViewModel;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminDashboardBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        AuthViewModel authViewModel =
                new ViewModelProvider(this).get(AuthViewModel.class);
        authViewModel.getSessionEvents().observe(this, event -> {
            var resource = event.getContentIfNotHandled();
            if (resource == null) return;
            if (!resource.isSuccess() || resource.data == null) {
                AuthNavigator.openLogin(this);
            } else if (!resource.data.isAdmin()) {
                AuthNavigator.openHome(this, resource.data);
            }
        });
        authViewModel.restoreSession();

        binding.adminDateText.setText(
                new SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault())
                        .format(new Date()));

        hostelViewModel = new ViewModelProvider(this).get(HostelViewModel.class);
        binding.statStudents.statLabel.setText(R.string.total_students);
        binding.statRooms.statLabel.setText(R.string.total_rooms);
        binding.statAvailable.statLabel.setText(R.string.available_rooms);
        binding.statOccupied.statLabel.setText(R.string.occupied_rooms);
        binding.statPayments.statLabel.setText(R.string.pending_payments);
        binding.statComplaints.statLabel.setText(R.string.open_complaints);
        binding.statStudents.statDetail.setText(R.string.total);
        binding.statRooms.statDetail.setText(R.string.total);
        binding.statAvailable.statDetail.setText(R.string.door_open);
        binding.statOccupied.statDetail.setText(R.string.door_closed);
        binding.statPayments.statDetail.setText(R.string.pending);
        binding.statComplaints.statDetail.setText(R.string.pending);

        setupActions();
        setupBottomNavigation();
        loadDashboardData();
    }

    private void setupActions() {
        setAction(binding.actionStudents.actionIcon, binding.actionStudents.actionTitle,
                R.drawable.ic_people, R.string.admin_students, AdminStudentsActivity.class);
        setAction(binding.actionRooms.actionIcon, binding.actionRooms.actionTitle,
                R.drawable.ic_room, R.string.admin_rooms, AdminRoomsActivity.class);
        setAction(binding.actionPayments.actionIcon, binding.actionPayments.actionTitle,
                R.drawable.ic_payment, R.string.student_payments, AdminPaymentsActivity.class);
        setAction(binding.actionComplaints.actionIcon, binding.actionComplaints.actionTitle,
                R.drawable.ic_complaint, R.string.admin_complaints, AdminComplaintsActivity.class);
        setAction(binding.actionAnnouncements.actionIcon, binding.actionAnnouncements.actionTitle,
                R.drawable.ic_notifications, R.string.hostel_announcements,
                AdminAnnouncementsActivity.class);
        setAction(binding.actionReports.actionIcon, binding.actionReports.actionTitle,
                R.drawable.ic_report, R.string.admin_reports, AdminReportsActivity.class);
        setAction(binding.actionRoomRequests.actionIcon, binding.actionRoomRequests.actionTitle,
                R.drawable.ic_room, R.string.room_requests, AdminRoomRequestsActivity.class);

        binding.adminNotificationButton.setOnClickListener(v ->
                startActivity(new Intent(this, NotificationsActivity.class)));
        binding.adminSettingsButton.setOnClickListener(v ->
                startActivity(new Intent(this, ProfileActivity.class)));
    }

    private void setAction(android.widget.TextView icon, android.widget.TextView title,
                           int iconRes, int titleRes, @Nullable Class<?> target) {
        icon.setText("");
        icon.setCompoundDrawablesRelativeWithIntrinsicBounds(
                0, iconRes, 0, 0);
        title.setText(titleRes);
        android.view.View card = null;
        if (icon.getParent() instanceof android.view.ViewGroup) {
            android.view.ViewGroup body = (android.view.ViewGroup) icon.getParent();
            if (body.getParent() instanceof android.view.View) {
                card = (android.view.View) body.getParent();
            }
        }
        if (card != null) {
            card.setOnClickListener(v -> {
                if (target != null) startActivity(new Intent(this, target));
                else Snackbar.make(binding.getRoot(),
                        getString(R.string.dashboard_action_message, getString(titleRes)),
                        Snackbar.LENGTH_SHORT).show();
            });
        }
    }

    private void setupBottomNavigation() {
        binding.adminBottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.adminNavHome) {
                binding.getRoot().scrollTo(0, 0);
            } else if (id == R.id.adminNavStudents) {
                startActivity(new Intent(this, AdminStudentsActivity.class));
            } else if (id == R.id.adminNavRooms) {
                startActivity(new Intent(this, AdminRoomsActivity.class));
            } else if (id == R.id.adminNavProfile) {
                startActivity(new Intent(this, ProfileActivity.class));
            }
            return true;
        });
    }

    private void loadDashboardData() {
        hostelViewModel.loadUsers();
        hostelViewModel.loadRooms();
        hostelViewModel.loadAllPayments();
        hostelViewModel.loadAllComplaints();

        hostelViewModel.getUserRecords().observe(this, snapshot ->
                binding.statStudents.statValue.setText(String.valueOf(
                        snapshot == null ? 0 : snapshot.size())));
        hostelViewModel.getRoomRecords().observe(this, snapshot -> {
            if (snapshot == null) return;
            int occupied = 0;
            int available = 0;
            for (var document : snapshot) {
                Long capacity = document.getLong("capacity");
                Long roomOccupied = document.getLong("occupied");
                int c = capacity == null ? 0 : capacity.intValue();
                int o = roomOccupied == null ? 0 : roomOccupied.intValue();
                occupied += o;
                if (c > o) available++;
            }
            binding.statRooms.statValue.setText(String.valueOf(snapshot.size()));
            binding.statAvailable.statValue.setText(String.valueOf(available));
            binding.statOccupied.statValue.setText(String.valueOf(occupied));
        });
        hostelViewModel.getPaymentRecordsAll().observe(this, snapshot -> {
            int pending = 0;
            if (snapshot != null) {
                for (var document : snapshot) {
                    if (!"PAID".equalsIgnoreCase(document.getString("status"))) pending++;
                }
            }
            binding.statPayments.statValue.setText(String.valueOf(pending));
        });
        hostelViewModel.getRecords().observe(this, snapshot -> {
            int open = 0;
            if (snapshot != null) {
                for (var document : snapshot) {
                    String status = document.getString("status");
                    if (!"RESOLVED".equalsIgnoreCase(status)) open++;
                }
            }
            binding.statComplaints.statValue.setText(String.valueOf(open));
        });
    }
}
