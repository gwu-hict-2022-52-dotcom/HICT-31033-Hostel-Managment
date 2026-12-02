package com.hostelmanagement.app.ui.admin;

import com.google.firebase.firestore.DocumentSnapshot;
import androidx.appcompat.app.AlertDialog;

import com.google.firebase.firestore.QuerySnapshot;
import com.hostelmanagement.app.R;
import com.hostelmanagement.app.ui.module.ModuleListActivity;

public class AdminComplaintsActivity extends ModuleListActivity {
    private QuerySnapshot complaintsSnapshot;

    @Override protected boolean isAdminModule() { return true; }
    @Override protected int titleRes() { return R.string.admin_complaints; }
    @Override protected boolean supportsSearch() { return true; }
    @Override protected void onSearchQueryChanged(String query) { renderFilteredRecords(); }
    @Override protected void loadRecords() { viewModel.loadAllComplaints(); }
    @Override protected void renderRecords(QuerySnapshot snapshot) {
        complaintsSnapshot = snapshot;
        int open = 0;
        if (snapshot != null) {
            for (DocumentSnapshot document : snapshot) {
                if (!"RESOLVED".equalsIgnoreCase(document.getString("status"))) open++;
            }
        }
        binding.moduleSubtitle.setText(getString(R.string.open_complaint_count, open));
        renderFilteredRecords();
    }

    private void renderFilteredRecords() {
        binding.contentList.removeAllViews();
        String query = binding.searchInput.getText().toString();
        if (complaintsSnapshot == null || complaintsSnapshot.isEmpty()) {
            showSearchEmpty(query);
            return;
        }

        int visibleCount = 0;
        for (DocumentSnapshot document : complaintsSnapshot) {
            String id = document.getId();
            String title = document.getString("title");
            String status = document.getString("status");
            String description = document.getString("description");
            if (matchesSearch(query, title, status, description)) {
                addCard(title,
                        status + " • " + description,
                        () -> new AlertDialog.Builder(this)
                                .setTitle(R.string.admin_complaints)
                                .setItems(new String[]{"OPEN", "IN_PROGRESS", "RESOLVED"}, (dialog, which) -> {
                                    String updatedStatus = which == 0 ? "OPEN"
                                            : which == 1 ? "IN_PROGRESS" : "RESOLVED";
                                    viewModel.updateComplaintStatus(id, updatedStatus);
                                    binding.getRoot().postDelayed(this::loadRecords, 300);
                                }).show());
                visibleCount++;
            }
        }
        if (visibleCount == 0) showSearchEmpty(query);
    }
}
