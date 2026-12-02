package com.hostelmanagement.app.ui.student;

import android.text.InputType;
import android.text.InputFilter;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;

import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.LiveData;

import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import com.hostelmanagement.app.R;
import com.hostelmanagement.app.ui.module.ModuleListActivity;

public class StudentComplaintsActivity extends ModuleListActivity {
    private QuerySnapshot complaintRecords;

    @Override protected int titleRes() { return R.string.student_complaints; }
    @Override protected boolean supportsSearch() { return true; }
    @Override protected LiveData<QuerySnapshot> recordsStream() {
        return viewModel.getComplaintRecords();
    }
    @Override protected void configureAddButton() {
        binding.addButton.setVisibility(View.VISIBLE);
    }
    @Override protected void loadRecords() {
        if (uid != null) viewModel.loadStudentComplaints(uid);
    }
    @Override protected void onAddClicked() {
        showComplaintForm(null);
    }

    private void showComplaintForm(DocumentSnapshot complaint) {
        boolean editing = complaint != null;
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(48, 24, 48, 0);
        EditText title = new EditText(this);
        title.setHint(R.string.complaint_title);
        title.setInputType(InputType.TYPE_CLASS_TEXT);
        title.setFilters(new InputFilter[] { new InputFilter.LengthFilter(120) });
        EditText description = new EditText(this);
        description.setHint(R.string.complaint_description);
        description.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        description.setFilters(new InputFilter[] { new InputFilter.LengthFilter(2000) });
        if (editing) {
            title.setText(complaint.getString("title"));
            description.setText(complaint.getString("description"));
        }
        form.addView(title);
        form.addView(description);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(editing ? R.string.edit_complaint : R.string.submit_complaint)
                .setView(form)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(editing ? R.string.save_complaint : R.string.submit_complaint, null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    String complaintTitle = title.getText().toString().trim();
                    String complaintDescription = description.getText().toString().trim();
                    if (complaintTitle.isEmpty()) {
                        title.setError(getString(R.string.complaint_required_title));
                        return;
                    }
                    if (complaintDescription.isEmpty()) {
                        description.setError(getString(R.string.complaint_required_description));
                        return;
                    }
                    if (uid == null) return;

                    Runnable success = () -> {
                        dialog.dismiss();
                        loadRecords();
                        Snackbar.make(binding.getRoot(), editing
                                ? R.string.complaint_updated : R.string.complaint_submitted,
                                Snackbar.LENGTH_SHORT).show();
                    };
                    if (editing) {
                        viewModel.updateComplaint(complaint.getId(), complaintTitle,
                                complaintDescription, success);
                    } else {
                        viewModel.createComplaint(uid, complaintTitle, complaintDescription, success);
                    }
                }));
        dialog.show();
    }

    @Override protected void renderRecords(QuerySnapshot snapshot) {
        complaintRecords = snapshot;
        renderFilteredRecords();
    }

    @Override protected void onSearchQueryChanged(String query) {
        renderFilteredRecords();
    }

    private void renderFilteredRecords() {
        binding.contentList.removeAllViews();
        if (complaintRecords == null || complaintRecords.isEmpty()) {
            showSearchEmpty(binding.searchInput.getText().toString());
            return;
        }

        String query = binding.searchInput.getText().toString();
        int visibleCount = 0;
        for (DocumentSnapshot document : complaintRecords) {
            String title = document.getString("title");
            String status = document.getString("status");
            String description = document.getString("description");
            if (matchesSearch(query, title, status, description)) {
                String detail = status + " • " + description;
                if ("OPEN".equalsIgnoreCase(status)) {
                    addCard(title, detail, () -> showComplaintOptions(document));
                } else {
                    addCard(title, detail);
                }
                visibleCount++;
            }
        }
        if (visibleCount == 0) showSearchEmpty(query);
    }

    private void showComplaintOptions(DocumentSnapshot complaint) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.complaint_options)
                .setItems(new CharSequence[] {
                        getString(R.string.edit_complaint),
                        getString(R.string.delete_complaint)
                }, (dialog, which) -> {
                    if (which == 0) {
                        showComplaintForm(complaint);
                    } else {
                        confirmDelete(complaint);
                    }
                })
                .show();
    }

    private void confirmDelete(DocumentSnapshot complaint) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_complaint)
                .setMessage(R.string.confirm_delete_complaint)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.delete_complaint, (dialog, which) ->
                        viewModel.deleteComplaint(complaint.getId(), () -> {
                            loadRecords();
                            Snackbar.make(binding.getRoot(), R.string.complaint_deleted,
                                    Snackbar.LENGTH_SHORT).show();
                        }))
                .show();
    }
}
