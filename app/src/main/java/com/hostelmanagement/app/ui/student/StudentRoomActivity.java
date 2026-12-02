package com.hostelmanagement.app.ui.student;

import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.DocumentSnapshot;
import androidx.lifecycle.LiveData;
import com.hostelmanagement.app.R;
import com.hostelmanagement.app.ui.module.ModuleListActivity;

public class StudentRoomActivity extends ModuleListActivity {
    private QuerySnapshot roomRecords;
    private QuerySnapshot allocationRecords;
    private DocumentSnapshot roomRequestRecord;

    @Override protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding.searchContainer.setHint(R.string.search_available_rooms);
        binding.searchInput.setHint(R.string.search_available_rooms);
        viewModel.getAllocationRecords().observe(this, snapshot -> {
            allocationRecords = snapshot;
            renderFilteredRecords();
        });
        viewModel.getStudentRoomRequest().observe(this, snapshot -> {
            roomRequestRecord = snapshot;
            renderFilteredRecords();
        });
    }

    @Override protected int titleRes() { return R.string.student_room; }
    @Override protected boolean supportsSearch() { return true; }
    @Override protected LiveData<QuerySnapshot> recordsStream() {
        return viewModel.getRoomRecords();
    }
    @Override protected void loadRecords() {
        viewModel.loadRooms();
        if (uid != null) {
            viewModel.loadStudentAllocation(uid);
            viewModel.loadStudentRoomRequest(uid);
        }
    }
    @Override protected void renderRecords(QuerySnapshot snapshot) {
        roomRecords = snapshot;
        renderFilteredRecords();
    }

    @Override protected void onSearchQueryChanged(String query) {
        renderFilteredRecords();
    }

    private void renderFilteredRecords() {
        binding.contentList.removeAllViews();
        if (roomRecords == null) {
            showEmpty(false);
            return;
        }

        String query = binding.searchInput.getText().toString();
        int visibleCount = 0;
        visibleCount += renderRoomRequest(query);
        visibleCount += renderCurrentAllocation(query);

        int availableRoomCount = 0;
        for (DocumentSnapshot document : roomRecords) {
            Long capacity = document.getLong("capacity");
            Long occupied = document.getLong("occupied");
            String status = document.getString("status");
            if (capacity == null || occupied == null || occupied >= capacity
                    || !("AVAILABLE".equalsIgnoreCase(status)
                    || "OCCUPIED".equalsIgnoreCase(status))) {
                continue;
            }

            String roomNumber = document.getString("roomNumber");
            String block = document.getString("block");
            Long floor = document.getLong("floor");
            String displayedRoomNumber = roomNumber == null || roomNumber.trim().isEmpty()
                    ? "—" : roomNumber.trim();
            String displayedBlock = block == null || block.trim().isEmpty()
                    ? "—" : block.trim();
            int displayedFloor = floor == null ? 0 : floor.intValue();
            String roomTitle = getString(R.string.room_card_title, displayedRoomNumber);
            String roomDetails = getString(R.string.room_available_detail,
                    displayedBlock, displayedFloor, capacity - occupied);
            availableRoomCount++;
            if (matchesSearch(query, roomTitle, displayedRoomNumber, displayedBlock,
                    String.valueOf(displayedFloor), roomDetails,
                    getString(R.string.available_rooms).replace("\n", " "))) {
                addAvailableRoomCard(document.getId(), roomTitle, roomDetails);
                visibleCount++;
            }
        }
        binding.moduleSubtitle.setText(getString(R.string.rooms_count_subtitle,
                roomRecords.size(), availableRoomCount));

        if (visibleCount == 0) {
            if (query.trim().isEmpty()) {
                binding.emptyText.setText(R.string.no_available_rooms);
                showEmpty(true);
            } else {
                showSearchEmpty(query);
            }
        }
    }

    private int renderRoomRequest(String query) {
            if (roomRequestRecord == null || !roomRequestRecord.exists()) return 0;

            String status = roomRequestRecord.getString("status");
            String roomNumber = roomRequestRecord.getString("roomNumber");
            String block = roomRequestRecord.getString("block");
            String bedNumber = fieldText(roomRequestRecord, "bedNumber");
            String roomLabel = roomNumber == null ? "" : "Room " + roomNumber;
            String blockLabel = block == null ? "" : "Block " + block;
            String bedLabel = bedNumber == null ? "" : "Bed " + bedNumber;
            String title = getString(R.string.room_request_status_title,
                    status == null ? "PENDING" : status);
            String details = roomLabel;
            if (!blockLabel.isEmpty()) details += " • " + blockLabel;
            if (!bedLabel.isEmpty()) details += " • " + bedLabel;
            if (matchesSearch(query, title, roomLabel, blockLabel, bedLabel)) {
                addCard(title, details);
                return 1;
            }
            return 0;
        }

    private int renderCurrentAllocation(String query) {
            if (allocationRecords == null || allocationRecords.isEmpty()) return 0;

            DocumentSnapshot allocation = allocationRecords.getDocuments().get(0);
            String roomNumber = allocation.getString("roomNumber");
            String block = allocation.getString("block");
            String bedNumber = fieldText(allocation, "bedNumber");
            String roomLabel = roomNumber == null || roomNumber.trim().isEmpty()
                    ? "Room —" : "Room " + roomNumber.trim();
            String blockLabel = block == null || block.trim().isEmpty()
                    ? "" : "Block " + block.trim();
            String bedLabel = bedNumber == null || bedNumber.trim().isEmpty()
                    ? "" : "Bed " + bedNumber.trim();
            if (!matchesSearch(query, getString(R.string.assigned_room), roomLabel,
                    blockLabel, bedLabel)) {
                return 0;
            }

            String details = blockLabel;
            if (!bedLabel.isEmpty()) details = details.isEmpty() ? bedLabel : details + " • " + bedLabel;
            addCard(getString(R.string.assigned_room) + ": " + roomLabel, details);
            return 1;
        }

    private void addAvailableRoomCard(String roomId, String title, String details) {
            MaterialCardView card = new MaterialCardView(this);
            card.setCardElevation(dp(2));
            card.setRadius(dp(16));
            card.setStrokeWidth(dp(1));
            card.setCardBackgroundColor(com.google.android.material.color.MaterialColors.getColor(
                    card, com.google.android.material.R.attr.colorSurfaceContainerLow));
            card.setStrokeColor(com.google.android.material.color.MaterialColors.getColor(
                    card, com.google.android.material.R.attr.colorPrimaryContainer));
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            cardParams.bottomMargin = dp(12);
            card.setLayoutParams(cardParams);

            LinearLayout body = new LinearLayout(this);
            body.setOrientation(LinearLayout.VERTICAL);
            body.setPadding(dp(16), dp(16), dp(16), dp(12));

            TextView titleView = new TextView(this);
            titleView.setText(title);
            titleView.setTextAppearance(
                    com.google.android.material.R.style.TextAppearance_Material3_TitleMedium);
            titleView.setTypeface(titleView.getTypeface(), android.graphics.Typeface.BOLD);

            TextView detailsView = new TextView(this);
            detailsView.setText(details);
            detailsView.setTextAppearance(
                    com.google.android.material.R.style.TextAppearance_Material3_BodyMedium);
            detailsView.setPadding(0, dp(6), 0, dp(8));

            MaterialButton requestButton = new MaterialButton(this);
            requestButton.setText(roomRequestButtonText());
            requestButton.setEnabled(canRequestRoom());
            requestButton.setOnClickListener(v -> confirmRoomRequest(roomId, title));

            body.addView(titleView);
            body.addView(detailsView);
            body.addView(requestButton);
            card.addView(body);
            binding.contentList.addView(card);
            showEmpty(false);
        }

    private int roomRequestButtonText() {
            if (allocationRecords != null && !allocationRecords.isEmpty()) {
                return R.string.room_already_assigned;
            }
            if (roomRequestRecord != null && roomRequestRecord.exists()) {
                String status = roomRequestRecord.getString("status");
                if ("PENDING".equals(status)) return R.string.room_request_pending;
                if ("APPROVED".equals(status)) return R.string.room_already_assigned;
            }
            return R.string.request_room;
        }

    private boolean canRequestRoom() {
            if (uid == null || allocationRecords == null || !allocationRecords.isEmpty()
                    || roomRequestRecord == null) {
                return false;
            }
            if (!roomRequestRecord.exists()) return true;
            return "REJECTED".equals(roomRequestRecord.getString("status"));
        }

    private void confirmRoomRequest(String roomId, String roomTitle) {
            if (!canRequestRoom()) return;
            new AlertDialog.Builder(this)
                    .setTitle(R.string.request_room)
                    .setMessage(getString(R.string.confirm_room_request, roomTitle))
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(R.string.request_room, (dialog, which) ->
                            viewModel.submitRoomRequest(roomId, () -> {
                                Snackbar.make(binding.getRoot(), R.string.room_request_submitted,
                                        Snackbar.LENGTH_LONG).show();
                                loadRecords();
                            }))
                    .show();
        }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private String fieldText(DocumentSnapshot document, String field) {
        Object value = document.get(field);
        return value == null ? "" : String.valueOf(value);
    }
}
