package com.hostelmanagement.app.ui.student;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import androidx.lifecycle.LiveData;
import com.hostelmanagement.app.R;
import com.hostelmanagement.app.ui.module.ModuleListActivity;

public class StudentPaymentsActivity extends ModuleListActivity {
    private QuerySnapshot paymentRecords;

    @Override protected int titleRes() { return R.string.student_payments; }
    @Override protected boolean supportsSearch() { return true; }
    @Override protected LiveData<QuerySnapshot> recordsStream() {
        return viewModel.getPaymentRecords();
    }
    @Override protected void loadRecords() {
        if (uid != null) viewModel.loadStudentPayments(uid);
    }
    @Override protected void renderRecords(QuerySnapshot snapshot) {
        paymentRecords = snapshot;
        renderFilteredRecords();
    }

    @Override protected void onSearchQueryChanged(String query) {
        renderFilteredRecords();
    }

    private void renderFilteredRecords() {
        binding.contentList.removeAllViews();
        if (paymentRecords == null || paymentRecords.isEmpty()) {
            showSearchEmpty(binding.searchInput.getText().toString());
            return;
        }

        String query = binding.searchInput.getText().toString();
        int visibleCount = 0;
        for (DocumentSnapshot document : paymentRecords) {
            String title = document.getString("title");
            String status = document.getString("status");
            String dueDate = document.getString("dueDate");
            Object rawAmount = document.get("amount");
            String amount = rawAmount instanceof Number
                    ? String.format("%.2f", ((Number) rawAmount).doubleValue())
                    : "—";
            if (matchesSearch(query, title, amount, status, dueDate)) {
                addCard(title, "₹" + amount + " • " + status + " • Due " + dueDate);
                visibleCount++;
            }
        }
        if (visibleCount == 0) showSearchEmpty(query);
    }
}
