package com.hostelmanagement.app.ui.admin;

import androidx.lifecycle.LiveData;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import com.hostelmanagement.app.R;
import com.hostelmanagement.app.ui.module.ModuleListActivity;

import java.util.Locale;

public class AdminPaymentsActivity extends ModuleListActivity {
    private QuerySnapshot paymentsSnapshot;

    @Override protected boolean isAdminModule() { return true; }
    @Override protected int titleRes() { return R.string.student_payments; }
    @Override protected boolean supportsSearch() { return true; }
    @Override protected void onSearchQueryChanged(String query) { renderFilteredRecords(); }
    @Override protected void loadRecords() { viewModel.loadAllPayments(); }
    @Override protected LiveData<QuerySnapshot> recordsStream() { return viewModel.getPaymentRecordsAll(); }

    @Override
    protected void renderRecords(QuerySnapshot snapshot) {
        paymentsSnapshot = snapshot;
        int pending = 0;
        if (snapshot != null) {
            for (DocumentSnapshot document : snapshot) {
                if (!"PAID".equalsIgnoreCase(document.getString("status"))) pending++;
            }
        }
        binding.moduleSubtitle.setText(getString(R.string.pending_payment_count, pending));
        renderFilteredRecords();
    }

    private void renderFilteredRecords() {
        binding.contentList.removeAllViews();
        String query = binding.searchInput.getText().toString();
        if (paymentsSnapshot == null || paymentsSnapshot.isEmpty()) {
            showSearchEmpty(query);
            return;
        }

        int visibleCount = 0;
        for (DocumentSnapshot document : paymentsSnapshot) {
            String title = document.getString("title");
            String studentId = document.getString("userId");
            String status = document.getString("status");
            String dueDate = document.getString("dueDate");
            Object rawAmount = document.get("amount");
            String amount = rawAmount instanceof Number
                    ? String.format(Locale.getDefault(), "%,.2f",
                    ((Number) rawAmount).doubleValue())
                    : "—";

            if (matchesSearch(query, title, studentId, status, dueDate, amount)) {
                addCard(
                        title == null || title.trim().isEmpty()
                                ? getString(R.string.student_payments) : title,
                        getString(R.string.admin_payment_details,
                                valueOrDash(studentId), amount, valueOrDash(status), valueOrDash(dueDate)));
                visibleCount++;
            }
        }
        if (visibleCount == 0) showSearchEmpty(query);
    }

    private String valueOrDash(String value) {
        return value == null || value.trim().isEmpty() ? "—" : value;
    }
}
