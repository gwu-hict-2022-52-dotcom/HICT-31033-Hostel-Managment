package com.hostelmanagement.app.ui.admin;

import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.lifecycle.LiveData;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.color.MaterialColors;
import com.google.firebase.firestore.QuerySnapshot;
import com.hostelmanagement.app.R;
import com.hostelmanagement.app.ui.module.ModuleListActivity;

public class AdminReportsActivity extends ModuleListActivity {
    @Override protected boolean isAdminModule() { return true; }
    @Override protected int titleRes() { return R.string.admin_reports; }
    @Override protected void loadRecords() {
        viewModel.loadRooms();
    }
    @Override protected LiveData<QuerySnapshot> recordsStream() { return viewModel.getRoomRecords(); }
    @Override protected void renderRecords(QuerySnapshot snapshot) {
        if (snapshot == null) { showEmpty(true); return; }
        long capacity = 0;
        long occupied = 0;
        for (var document : snapshot) {
            Long roomCapacity = document.getLong("capacity");
            Long roomOccupied = document.getLong("occupied");
            capacity += roomCapacity == null ? 0 : roomCapacity;
            occupied += roomOccupied == null ? 0 : roomOccupied;
        }
        addOccupancyGraph(occupied, capacity);
        addCard(getString(R.string.report_room_capacity),
                getString(R.string.report_total_beds, capacity));
        addCard(getString(R.string.occupied_beds),
                getString(R.string.report_occupied_beds, occupied));
        addCard(getString(R.string.available_beds),
                getString(R.string.report_available_beds, Math.max(0, capacity - occupied)));
        long occupancyPercent = capacity == 0 ? 0 : Math.round(occupied * 100.0 / capacity);
        addCard(getString(R.string.report_occupancy_rate),
                getString(R.string.report_percent, occupancyPercent));
    }

    private void addOccupancyGraph(long occupied, long capacity) {
        MaterialCardView card = new MaterialCardView(this);
        card.setCardElevation(dp(2));
        card.setRadius(dp(16));
        card.setStrokeWidth(dp(1));
        card.setCardBackgroundColor(MaterialColors.getColor(
                card, com.google.android.material.R.attr.colorSurfaceContainerLow));
        card.setStrokeColor(MaterialColors.getColor(
                card, com.google.android.material.R.attr.colorPrimaryContainer));
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardParams.bottomMargin = dp(16);
        card.setLayoutParams(cardParams);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(16), dp(16), dp(8));

        android.widget.TextView title = new android.widget.TextView(this);
        title.setText(R.string.room_occupancy_chart);
        title.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleMedium);
        title.setTypeface(title.getTypeface(), android.graphics.Typeface.BOLD);
        content.addView(title);

        RoomOccupancyGraphView graph = new RoomOccupancyGraphView(this);
        graph.setValues(occupied, capacity);
        graph.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(220)));
        content.addView(graph);
        card.addView(content);
        binding.contentList.addView(card);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
