package com.hostelmanagement.app.ui.student;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import com.hostelmanagement.app.R;
import com.hostelmanagement.app.databinding.ActivityStudentFinanceBinding;
import com.hostelmanagement.app.ui.module.ProfileActivity;
import com.hostelmanagement.app.viewmodel.HostelViewModel;

import java.util.Locale;

public class StudentFinanceActivity extends AppCompatActivity {
    private ActivityStudentFinanceBinding binding;
    private HostelViewModel viewModel;
    private String uid;
    private QuerySnapshot paymentRecords;
    private QuerySnapshot complaintRecords;
    private boolean showingComplaints;
    private String searchQuery = "";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityStudentFinanceBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        uid = FirebaseAuth.getInstance().getUid();
        viewModel = new ViewModelProvider(this).get(HostelViewModel.class);
        binding.backButton.setOnClickListener(v -> finish());
        binding.paymentsTab.setOnClickListener(v -> showPayments());
        binding.complaintsTab.setOnClickListener(v -> showComplaints());
        binding.newComplaintButton.setOnClickListener(v -> openComplaintDialog());
        binding.financeSearchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s.toString();
                if (showingComplaints) renderComplaints(complaintRecords);
                else renderPayments(paymentRecords);
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        viewModel.getPaymentRecords().observe(this, snapshot -> {
            paymentRecords = snapshot;
            if (!showingComplaints) renderPayments(snapshot);
        });
        viewModel.getComplaintRecords().observe(this, snapshot -> {
            complaintRecords = snapshot;
            if (showingComplaints) renderComplaints(snapshot);
        });
        setupBottomNavigation();
        showPayments();
    }

    private void setupBottomNavigation() {
        binding.studentBottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.studentNavDashboard) {
                startActivity(new Intent(this, StudentHomeActivity.class));
                finish();
            } else if (id == R.id.studentNavPayments) {
                showPayments();
            } else if (id == R.id.studentNavComplaints) {
                showComplaints();
            } else if (id == R.id.studentNavProfile) {
                startActivity(new Intent(this, ProfileActivity.class));
                finish();
            }
            return true;
        });
    }

    private void showPayments() {
        showingComplaints = false;
        binding.newComplaintButton.setVisibility(View.GONE);
        binding.financeContent.removeAllViews();
        if (uid != null) {
            viewModel.loadStudentPayments(uid);
        }
        if (paymentRecords != null) renderPayments(paymentRecords);
    }

    private void renderPayments(QuerySnapshot snapshot) {
        binding.financeContent.removeAllViews();
        if (snapshot == null || snapshot.isEmpty()) {
            addItem(searchQuery.trim().isEmpty()
                            ? "No payment history" : getString(R.string.no_search_results),
                    searchQuery.trim().isEmpty()
                            ? "Payment records will appear here." : "");
            return;
        }
        int visibleCount = 0;
        for (DocumentSnapshot document : snapshot) {
            String title = document.getString("title");
            String status = document.getString("status");
            String dueDate = document.getString("dueDate");
            Object rawAmount = document.get("amount");
            String amount = rawAmount instanceof Number
                    ? String.format("%.2f", ((Number) rawAmount).doubleValue())
                    : "—";
            if (matchesSearch(searchQuery, title, amount, status, dueDate)) {
                addItem(title, "₹" + amount + " • " + status + " • Due " + dueDate);
                visibleCount++;
            }
        }
        if (visibleCount == 0) addItem(getString(R.string.no_search_results), "");
    }

    private void showComplaints() {
        showingComplaints = true;
        binding.newComplaintButton.setVisibility(View.VISIBLE);
        binding.financeContent.removeAllViews();
        if (uid != null) viewModel.loadStudentComplaints(uid);
        if (complaintRecords != null) renderComplaints(complaintRecords);
    }

    private void renderComplaints(QuerySnapshot snapshot) {
        binding.financeContent.removeAllViews();
        if (snapshot == null || snapshot.isEmpty()) {
            addItem(searchQuery.trim().isEmpty()
                            ? "No complaints" : getString(R.string.no_search_results),
                    searchQuery.trim().isEmpty()
                            ? "Submit a maintenance complaint." : "");
            return;
        }
        int visibleCount = 0;
        for (DocumentSnapshot document : snapshot) {
            String title = document.getString("title");
            String status = document.getString("status");
            String description = document.getString("description");
            if (matchesSearch(searchQuery, title, status, description)) {
                addItem(title, status + " • " + description);
                visibleCount++;
            }
        }
        if (visibleCount == 0) addItem(getString(R.string.no_search_results), "");
    }

    private boolean matchesSearch(String query, String... values) {
        String normalizedQuery = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        if (normalizedQuery.isEmpty()) return true;
        for (String value : values) {
            if (value != null && value.toLowerCase(Locale.ROOT).contains(normalizedQuery)) {
                return true;
            }
        }
        return false;
    }

    private void openComplaintDialog() {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(24), dp(12), dp(24), 0);
        EditText title = new EditText(this);
        title.setHint(R.string.complaint_title);
        EditText description = new EditText(this);
        description.setHint(R.string.complaint_description);
        description.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        form.addView(title);
        form.addView(description);

        new AlertDialog.Builder(this)
                .setTitle(R.string.new_complaint)
                .setView(form)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.submit_complaint, (dialog, which) -> {
                    String titleText = title.getText().toString().trim();
                    String detailText = description.getText().toString().trim();
                    if (!titleText.isEmpty() && !detailText.isEmpty() && uid != null) {
                        viewModel.createComplaint(uid, titleText, detailText, this::showComplaints);
                    }
                }).show();
    }

    private void addItem(String title, String detail) {
        MaterialCardView card = new MaterialCardView(this);
        card.setCardElevation(dp(3));
        card.setRadius(dp(16));
        card.setStrokeWidth(dp(2));
        card.setCardBackgroundColor(com.google.android.material.color.MaterialColors.getColor(
                card, com.google.android.material.R.attr.colorSurfaceContainerLow));
        card.setStrokeColor(com.google.android.material.color.MaterialColors.getColor(
                card, com.google.android.material.R.attr.colorPrimaryContainer));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(10);
        card.setLayoutParams(params);

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(16), dp(14), dp(16), dp(14));
        TextView titleView = new TextView(this);
        titleView.setText(title);
        titleView.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleMedium);
        titleView.setTypeface(titleView.getTypeface(), android.graphics.Typeface.BOLD);
        TextView detailView = new TextView(this);
        detailView.setText(detail);
        detailView.setPadding(0, dp(5), 0, 0);
        body.addView(titleView);
        body.addView(detailView);
        card.addView(body);
        binding.financeContent.addView(card);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
