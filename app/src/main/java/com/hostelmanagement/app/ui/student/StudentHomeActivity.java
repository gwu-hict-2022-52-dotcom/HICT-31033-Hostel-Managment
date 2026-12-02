package com.hostelmanagement.app.ui.student;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import com.hostelmanagement.app.R;
import com.hostelmanagement.app.viewmodel.HostelViewModel;
import com.hostelmanagement.app.ui.module.ProfileActivity;
import com.hostelmanagement.app.ui.auth.RoleHomeActivity;

/** Student landing screen. The full dashboard is built in the student-modules stage. */
public class StudentHomeActivity extends RoleHomeActivity {
    private HostelViewModel hostelViewModel;
    private String studentUid;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        hostelViewModel = new ViewModelProvider(this).get(HostelViewModel.class);

        binding.notificationButton.setOnClickListener(v ->
                startActivity(new Intent(this, NotificationsActivity.class)));
        binding.studentBottomNav.setSelectedItemId(R.id.studentNavDashboard);
        binding.studentBottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.studentNavPayments) {
                startActivity(new Intent(this, StudentFinanceActivity.class));
            } else if (id == R.id.studentNavComplaints) {
                startActivity(new Intent(this, StudentComplaintsActivity.class));
            } else if (id == R.id.studentNavProfile) {
                startActivity(new Intent(this, ProfileActivity.class));
            }
            return true;
        });
        binding.dashboardProfileCard.setOnClickListener(v ->
                startActivity(new Intent(this, StudentFinanceActivity.class)));
        binding.dashboardRoomCard.setOnClickListener(v ->
                startActivity(new Intent(this, StudentRoomActivity.class)));
        binding.getRoomButton.setOnClickListener(v ->
                startActivity(new Intent(this, StudentRoomActivity.class)));
        binding.dashboardSearchCard.setOnClickListener(v ->
                startActivity(new Intent(this, StudentRoomActivity.class)));
        binding.dashboardPaymentCard.setOnClickListener(v ->
                startActivity(new Intent(this, StudentFinanceActivity.class)));
        binding.dashboardBalanceCard.setOnClickListener(v ->
                startActivity(new Intent(this, StudentFinanceActivity.class)));
        binding.dashboardLatestCard.setOnClickListener(v ->
                startActivity(new Intent(this, NotificationsActivity.class)));
        binding.dashboardComplaintCard.setOnClickListener(v ->
                startActivity(new Intent(this, StudentComplaintsActivity.class)));

        hostelViewModel.getLatestAnnouncement().observe(this, announcement -> {
            if (announcement == null) return;
            String title = announcement.getString("title");
            String body = announcement.getString("body");
            if (title != null && !title.trim().isEmpty()) {
                binding.latestAnnouncementText.setText(title.trim());
            }
            if (body != null && !body.trim().isEmpty()) {
                binding.latestAnnouncementBody.setText(body.trim());
            }
        });
        hostelViewModel.getError().observe(this, message -> {
            if (message != null && !message.trim().isEmpty()) {
                Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
            }
        });
        hostelViewModel.loadLatestAnnouncement();

        studentUid = com.google.firebase.auth.FirebaseAuth.getInstance().getUid();
        if (studentUid == null) return;

        hostelViewModel.getAllocationRecords().observe(this, snapshot ->
                renderAllocation(snapshot));
        hostelViewModel.getStudentRoomRequest().observe(this, this::renderRoomRequestStatus);
        hostelViewModel.getPaymentRecords().observe(this, snapshot ->
                renderPayments(snapshot));
        hostelViewModel.getComplaintRecords().observe(this, snapshot ->
                renderComplaints(snapshot));
        hostelViewModel.loadStudentPayments(studentUid);
        hostelViewModel.loadStudentComplaints(studentUid);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (hostelViewModel != null && studentUid != null) {
            hostelViewModel.loadStudentAllocation(studentUid);
            hostelViewModel.loadStudentRoomRequest(studentUid);
        }
    }

    @Override
    protected boolean expectsAdmin() {
        return false;
    }

    @Override
    protected int titleRes() {
        return R.string.student_home_title;
    }

    @Override
    protected int[] actionTitles() {
        return new int[] {
                R.string.student_room,
                R.string.student_payments,
                R.string.student_complaints,
                R.string.student_profile
        };
    }

    @Override
    protected int[] actionDescriptions() {
        return new int[] {
                R.string.student_room_desc,
                R.string.student_payments_desc,
                R.string.student_complaints_desc,
                R.string.student_profile_desc
        };
    }

    @Override
    protected void openAction(int index) {
        Class<?> target;
        switch (index) {
            case 0: target = StudentRoomActivity.class; break;
            case 1: target = StudentFinanceActivity.class; break;
            case 2: target = StudentComplaintsActivity.class; break;
            default: target = ProfileActivity.class;
        }
        startActivity(new Intent(this, target));
    }

    private void renderAllocation(QuerySnapshot snapshot) {
        if (snapshot == null || snapshot.isEmpty()) {
            binding.roomNumberText.setText(R.string.not_assigned);
            binding.roomDetailsText.setText(R.string.no_room_allocation);
            binding.roomAllocationStatus.setVisibility(View.GONE);
            binding.getRoomButton.setVisibility(View.VISIBLE);
            return;
        }

        binding.getRoomButton.setVisibility(View.GONE);
        DocumentSnapshot allocation = snapshot.getDocuments().get(0);
        String roomNumber = allocation.getString("roomNumber");
        String block = allocation.getString("block");
        String bedNumber = fieldText(allocation, "bedNumber");
        boolean hasRoomNumber = roomNumber != null && !roomNumber.trim().isEmpty();
        if (hasRoomNumber) {
            binding.roomNumberText.setText("Room " + roomNumber.trim());
        } else {
            binding.roomNumberText.setText(R.string.not_assigned);
        }

        StringBuilder details = new StringBuilder();
        if (block != null && !block.trim().isEmpty()) {
            details.append("Block ").append(block.trim());
        }
        if (bedNumber != null && !bedNumber.trim().isEmpty()) {
            if (details.length() > 0) details.append(" • ");
            details.append("Bed ").append(bedNumber.trim());
        }
        if (details.length() == 0) {
            binding.roomDetailsText.setText(R.string.no_room_allocation);
        } else {
            binding.roomDetailsText.setText(details.toString());
        }
        binding.roomAllocationStatus.setVisibility(hasRoomNumber
                ? View.VISIBLE : View.GONE);
    }

    private void renderRoomRequestStatus(DocumentSnapshot request) {
        if (request == null || !request.exists()) {
            binding.roomRequestStatusText.setVisibility(View.GONE);
            return;
        }

        String status = request.getString("status");
        if (status == null || status.trim().isEmpty()) {
            binding.roomRequestStatusText.setVisibility(View.GONE);
            return;
        }
        binding.roomRequestStatusText.setText(
                getString(R.string.room_request_status_title, status));
        binding.roomRequestStatusText.setVisibility(View.VISIBLE);
    }

    private String fieldText(DocumentSnapshot document, String field) {
        Object value = document.get(field);
        return value == null ? "" : String.valueOf(value);
    }

    private void renderPayments(QuerySnapshot snapshot) {
        if (snapshot == null || snapshot.isEmpty()) {
            binding.paymentStatusText.setText(R.string.pending);
            binding.paymentAmountText.setText(R.string.pending_balance);
            binding.latestPaymentTitle.setText(R.string.no_payment_record);
            return;
        }
        snapshot.forEach(document -> {
            String status = document.getString("status");
            Double amount = document.getDouble("amount");
            binding.paymentStatusText.setText(status == null ? "Pending" : status);
            binding.paymentAmountText.setText(amount == null
                    ? "₹0.00"
                    : "₹" + String.format("%.2f", amount));
            binding.latestPaymentTitle.setText(
                    "Latest: " + (document.getString("title") == null
                            ? "Payment" : document.getString("title")));
        });
    }

    private void renderComplaints(QuerySnapshot snapshot) {
        if (snapshot == null || snapshot.isEmpty()) {
            binding.complaintStatusText.setText(R.string.no_complaints);
            return;
        }
        snapshot.forEach(document -> {
            String status = document.getString("status");
            binding.complaintStatusText.setText(status == null ? "OPEN" : status);
        });
    }
}
