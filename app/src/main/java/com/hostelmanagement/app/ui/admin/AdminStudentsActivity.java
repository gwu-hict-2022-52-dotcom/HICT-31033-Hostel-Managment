package com.hostelmanagement.app.ui.admin;

import com.google.firebase.firestore.DocumentSnapshot;
import androidx.lifecycle.LiveData;

import com.google.firebase.firestore.QuerySnapshot;
import com.hostelmanagement.app.R;
import com.hostelmanagement.app.ui.module.ModuleListActivity;

public class AdminStudentsActivity extends ModuleListActivity {
    private QuerySnapshot userRecords;

    @Override protected boolean isAdminModule() { return true; }
    @Override protected int adminNavItemId() { return R.id.adminNavStudents; }
    @Override protected int titleRes() { return R.string.admin_students; }
    @Override protected boolean supportsSearch() { return true; }
    @Override protected void onSearchQueryChanged(String query) { renderFilteredRecords(); }
    @Override protected void loadRecords() { viewModel.loadUsers(); }
    @Override protected LiveData<QuerySnapshot> recordsStream() { return viewModel.getUserRecords(); }
    @Override protected void renderRecords(QuerySnapshot snapshot) {
        userRecords = snapshot;
        int count = snapshot == null ? 0 : snapshot.size();
        binding.moduleSubtitle.setText(getResources().getQuantityString(
                R.plurals.registered_student_count, count, count));
        renderFilteredRecords();
    }

    private void renderFilteredRecords() {
        binding.contentList.removeAllViews();
        String query = binding.searchInput.getText().toString();
        if (userRecords == null || userRecords.isEmpty()) {
            showSearchEmpty(query);
            return;
        }

        int visibleCount = 0;
        for (DocumentSnapshot document : userRecords) {
            String name = document.getString("fullName");
            String studentId = document.getString("userId");
            if (matchesSearch(query, name, studentId)) {
                addCard(name, "Student ID: " + studentId);
                visibleCount++;
            }
        }
        if (visibleCount == 0) showSearchEmpty(query);
    }
}
