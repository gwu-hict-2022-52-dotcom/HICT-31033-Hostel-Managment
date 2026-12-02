package com.hostelmanagement.app.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.snackbar.Snackbar;
import com.hostelmanagement.app.R;
import com.hostelmanagement.app.data.model.RoomRequest;
import com.hostelmanagement.app.databinding.ActivityAdminRoomRequestsBinding;
import com.hostelmanagement.app.viewmodel.HostelViewModel;
import com.hostelmanagement.app.ui.module.ProfileActivity;
import com.hostelmanagement.app.ui.admin.AdminHomeActivity;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AdminRoomRequestsActivity extends AppCompatActivity {
    private ActivityAdminRoomRequestsBinding binding;
    private HostelViewModel viewModel;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminRoomRequestsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.moduleTitle.setText(R.string.room_requests);
        binding.backButton.setOnClickListener(v -> finish());
        binding.adminBottomNav.setSelectedItemId(R.id.adminNavRooms);
        binding.adminBottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.adminNavHome) {
                startActivity(new Intent(this, AdminHomeActivity.class));
            } else if (id == R.id.adminNavStudents) {
                startActivity(new Intent(this, AdminStudentsActivity.class));
            } else if (id == R.id.adminNavRooms) {
                startActivity(new Intent(this, AdminRoomsActivity.class));
            } else if (id == R.id.adminNavProfile) {
                startActivity(new Intent(this, ProfileActivity.class));
            }
            finish();
            return true;
        });

        viewModel = new ViewModelProvider(this).get(HostelViewModel.class);
        viewModel.getLoading().observe(this, loading ->
                binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE));
        viewModel.getError().observe(this, message -> {
            if (message != null && !message.trim().isEmpty()) {
                Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
            }
        });
        viewModel.getRoomRequestRecords().observe(this, this::renderRequests);
        viewModel.listenAllRoomRequests();
    }

    private void renderRequests(List<RoomRequest> requests) {
        binding.contentList.removeAllViews();
        if (requests == null || requests.isEmpty()) {
            binding.emptyText.setText(R.string.no_room_requests);
            binding.emptyText.setVisibility(View.VISIBLE);
            return;
        }

        binding.emptyText.setVisibility(View.GONE);
        for (RoomRequest request : requests) addRequestCard(request);
    }

    private void addRequestCard(RoomRequest request) {
        MaterialCardView card = new MaterialCardView(this);
        card.setCardElevation(dp(2));
        card.setRadius(dp(16));
        card.setStrokeWidth(dp(1));
        card.setCardBackgroundColor(com.google.android.material.color.MaterialColors.getColor(
                card, com.google.android.material.R.attr.colorSurfaceContainerLow));
        card.setStrokeColor(com.google.android.material.color.MaterialColors.getColor(
                card, com.google.android.material.R.attr.colorOutlineVariant));
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardParams.bottomMargin = dp(12);
        card.setLayoutParams(cardParams);

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(16), dp(16), dp(16), dp(16));

        addText(body, getString(R.string.room_request_from_student, request.studentName), true);
        addText(body, getString(R.string.room_request_student_details, request.studentId), false);
        addText(body, getString(R.string.room_request_room_details,
                request.roomNumber, request.block, request.floor), false);
        addText(body, getString(R.string.room_request_date, formatDate(request.requestedAtMillis)),
                false);
        addText(body, request.status, true);

        if ("PENDING".equals(request.status)) {
            LinearLayout actions = new LinearLayout(this);
            actions.setOrientation(LinearLayout.HORIZONTAL);

            MaterialButton approve = new MaterialButton(this);
            approve.setText(R.string.approve);
            MaterialButton reject = new MaterialButton(this);
            reject.setText(R.string.reject);

            LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            actionParams.setMarginEnd(dp(8));
            actions.addView(approve, actionParams);
            LinearLayout.LayoutParams rejectParams = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            actions.addView(reject, rejectParams);
            body.addView(actions);

            approve.setOnClickListener(v -> confirmReview(request, true));
            reject.setOnClickListener(v -> confirmReview(request, false));
        }

        card.addView(body);
        binding.contentList.addView(card);
    }

    private void addText(LinearLayout parent, String value, boolean emphasized) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextAppearance(emphasized
                ? com.google.android.material.R.style.TextAppearance_Material3_TitleMedium
                : com.google.android.material.R.style.TextAppearance_Material3_BodyMedium);
        if (emphasized) text.setTypeface(text.getTypeface(), android.graphics.Typeface.BOLD);
        parent.addView(text);
    }

    private void confirmReview(RoomRequest request, boolean approve) {
        int message = approve
                ? R.string.confirm_approve_room_request
                : R.string.confirm_reject_room_request;
        new AlertDialog.Builder(this)
                .setTitle(approve ? R.string.approve : R.string.reject)
                .setMessage(getString(message, request.studentName))
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(approve ? R.string.approve : R.string.reject,
                        (dialog, which) -> {
                            Runnable success = () -> {
                                Snackbar.make(binding.getRoot(),
                                        approve ? R.string.room_request_approved
                                                : R.string.room_request_rejected,
                                        Snackbar.LENGTH_LONG).show();
                            };
                            if (approve) {
                                viewModel.approveRoomRequest(request.studentId, success);
                            } else {
                                viewModel.rejectRoomRequest(request.studentId, success);
                            }
                        })
                .show();
    }

    private String formatDate(long timestampMillis) {
        if (timestampMillis <= 0) return getString(R.string.requested_date_unavailable);
        return new SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
                .format(new Date(timestampMillis));
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
