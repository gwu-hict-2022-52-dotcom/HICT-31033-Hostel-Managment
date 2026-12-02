package com.hostelmanagement.app.ui.module;

import android.os.Bundle;
import android.view.View;
import android.content.Intent;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.QuerySnapshot;
import com.hostelmanagement.app.R;
import com.hostelmanagement.app.databinding.ActivityModuleBinding;
import com.hostelmanagement.app.viewmodel.HostelViewModel;
import com.hostelmanagement.app.ui.student.StudentHomeActivity;
import com.hostelmanagement.app.ui.student.StudentFinanceActivity;
import com.hostelmanagement.app.ui.student.StudentComplaintsActivity;
import com.hostelmanagement.app.ui.admin.AdminHomeActivity;
import com.hostelmanagement.app.ui.admin.AdminStudentsActivity;
import com.hostelmanagement.app.ui.admin.AdminRoomsActivity;

import java.util.Locale;

public abstract class ModuleListActivity extends AppCompatActivity {
    protected ActivityModuleBinding binding;
    protected HostelViewModel viewModel;
    protected final String uid = FirebaseAuth.getInstance().getUid();

    @StringRes
    protected abstract int titleRes();

    protected abstract void loadRecords();
    protected abstract void renderRecords(QuerySnapshot snapshot);
    protected void onAddClicked() {}
    protected boolean supportsSearch() { return false; }
    protected boolean isAdminModule() { return false; }
    protected int adminNavItemId() { return R.id.adminNavHome; }
    protected void onSearchQueryChanged(String query) {}

    protected boolean matchesSearch(String query, String... values) {
        String normalizedQuery = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        if (normalizedQuery.isEmpty()) return true;
        for (String value : values) {
            if (value != null && value.toLowerCase(Locale.ROOT).contains(normalizedQuery)) {
                return true;
            }
        }
        return false;
    }

    protected void showSearchEmpty(String query) {
        binding.emptyText.setText(query == null || query.trim().isEmpty()
                ? R.string.no_records : R.string.no_search_results);
        showEmpty(true);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityModuleBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.moduleTitle.setText(titleRes());
        if (!isAdminModule()) {
            binding.adminBottomNav.setVisibility(View.GONE);
            binding.studentBottomNav.setVisibility(View.VISIBLE);
        } else {
            binding.studentBottomNav.setVisibility(View.GONE);
            binding.adminBottomNav.setVisibility(View.VISIBLE);
            binding.adminBottomNav.setSelectedItemId(adminNavItemId());
        }
        binding.backButton.setOnClickListener(v -> finish());
        binding.addButton.setOnClickListener(v -> onAddClicked());
        if (isAdminModule()) {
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
        } else {
            binding.studentBottomNav.setOnItemSelectedListener(item -> {
                int id = item.getItemId();
                if (id == R.id.studentNavDashboard) {
                    startActivity(new Intent(this, StudentHomeActivity.class));
                } else if (id == R.id.studentNavPayments) {
                    startActivity(new Intent(this, StudentFinanceActivity.class));
                } else if (id == R.id.studentNavComplaints) {
                    startActivity(new Intent(this, StudentComplaintsActivity.class));
                } else if (id == R.id.studentNavProfile) {
                    startActivity(new Intent(this, ProfileActivity.class));
                }
                finish();
                return true;
            });
        }

        if (supportsSearch()) {
            binding.searchContainer.setVisibility(View.VISIBLE);
            binding.searchInput.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                    onSearchQueryChanged(s.toString());
                }
                @Override public void afterTextChanged(Editable s) {}
            });
        }

        viewModel = new ViewModelProvider(this).get(HostelViewModel.class);
        viewModel.getLoading().observe(this, loading ->
                binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE));
        viewModel.getError().observe(this, message -> {
            if (message != null) {
                Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
            }
        });
        recordsStream().observe(this, snapshot -> {
            binding.contentList.removeAllViews();
            renderRecords(snapshot);
        });

        configureAddButton();
        loadRecords();
    }

    protected void configureAddButton() {
        binding.addButton.setVisibility(View.GONE);
    }

    protected LiveData<QuerySnapshot> recordsStream() {
        return viewModel.getRecords();
    }

    protected void showEmpty(boolean show) {
        binding.emptyText.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    protected void addCard(String title, String detail) {
        addCard(title, detail, null);
    }

    protected void addCard(String title, String detail, @Nullable Runnable action) {
        showEmpty(false);
        MaterialCardView card = new MaterialCardView(this);
        card.setCardElevation(dp(2));
        card.setRadius(dp(16));
        card.setStrokeWidth(dp(1));
        card.setCardBackgroundColor(com.google.android.material.color.MaterialColors.getColor(
                card, com.google.android.material.R.attr.colorSurfaceContainerLow));
        card.setStrokeColor(com.google.android.material.color.MaterialColors.getColor(
                card, com.google.android.material.R.attr.colorPrimaryContainer));
        card.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) card.getLayoutParams();
        params.bottomMargin = dp(12);

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(16), dp(16), dp(16), dp(16));

        TextView titleView = new TextView(this);
        titleView.setText(title);
        titleView.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleMedium);
        titleView.setTypeface(titleView.getTypeface(), android.graphics.Typeface.BOLD);

        TextView detailView = new TextView(this);
        detailView.setText(detail);
        detailView.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_BodyMedium);
        detailView.setPadding(0, dp(6), 0, 0);

        body.addView(titleView);
        body.addView(detailView);
        card.addView(body);
        if (action != null) {
            card.setClickable(true);
            card.setFocusable(true);
            card.setOnClickListener(v -> action.run());
        }
        binding.contentList.addView(card);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
