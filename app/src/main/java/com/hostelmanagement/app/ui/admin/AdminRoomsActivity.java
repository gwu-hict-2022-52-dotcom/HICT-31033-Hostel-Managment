package com.hostelmanagement.app.ui.admin;

import android.text.InputType;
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

public class AdminRoomsActivity extends ModuleListActivity {
    private QuerySnapshot roomsSnapshot;

    @Override protected boolean isAdminModule() { return true; }
    @Override protected int adminNavItemId() { return R.id.adminNavRooms; }
    @Override protected int titleRes() { return R.string.admin_rooms; }
    @Override protected boolean supportsSearch() { return true; }
    @Override protected void onSearchQueryChanged(String query) { renderFilteredRecords(); }
    @Override protected void configureAddButton() { binding.addButton.setVisibility(View.VISIBLE); }
    @Override protected void loadRecords() { viewModel.loadRooms(); }
    @Override protected LiveData<QuerySnapshot> recordsStream() { return viewModel.getRoomRecords(); }
    @Override protected void onAddClicked() { showRoomForm(null); }

    @Override
    protected void renderRecords(QuerySnapshot snapshot) {
        roomsSnapshot = snapshot;
        int total = snapshot == null ? 0 : snapshot.size();
        int available = 0;
        if (snapshot != null) {
            for (DocumentSnapshot room : snapshot) {
                Long capacity = room.getLong("capacity");
                Long occupied = room.getLong("occupied");
                int c = capacity == null ? 0 : capacity.intValue();
                int o = occupied == null ? 0 : occupied.intValue();
                if (o < c) available++;
            }
        }
        binding.moduleSubtitle.setText(getString(R.string.rooms_count_subtitle, total, available));
        renderFilteredRecords();
    }

    private void renderFilteredRecords() {
        binding.contentList.removeAllViews();
        String query = binding.searchInput.getText().toString();
        if (roomsSnapshot == null || roomsSnapshot.isEmpty()) {
            showSearchEmpty(query);
            return;
        }

        int visibleCount = 0;
        for (DocumentSnapshot room : roomsSnapshot) {
            String roomNumber = valueOrDash(room.getString("roomNumber"));
            String block = valueOrDash(room.getString("block"));
            String status = valueOrDash(room.getString("status"));
            Long floor = room.getLong("floor");
            Long occupied = room.getLong("occupied");
            Long capacity = room.getLong("capacity");

            if (matchesSearch(query, roomNumber, block, status,
                    String.valueOf(floor), String.valueOf(occupied), String.valueOf(capacity))) {
                addCard(
                        getString(R.string.room_card_title, roomNumber),
                        getString(R.string.room_card_detail,
                                block,
                                floor == null ? 0 : floor,
                                occupied == null ? 0 : occupied,
                                capacity == null ? 0 : capacity,
                                status),
                        () -> showRoomActions(room));
                visibleCount++;
            }
        }
        if (visibleCount == 0) showSearchEmpty(query);
    }

    private void showRoomActions(DocumentSnapshot room) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.room_options)
                .setItems(new CharSequence[]{
                        getString(R.string.edit_room),
                        getString(R.string.delete_room)
                }, (dialog, which) -> {
                    if (which == 0) {
                        showRoomForm(room);
                    } else {
                        confirmDelete(room);
                    }
                })
                .show();
    }

    private void showRoomForm(DocumentSnapshot room) {
        boolean editing = room != null;
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(24), dp(12), dp(24), 0);

        EditText number = new EditText(this);
        number.setSingleLine(true);
        number.setHint(R.string.room_number);
        EditText block = new EditText(this);
        block.setSingleLine(true);
        block.setHint(R.string.block_name);
        EditText floor = new EditText(this);
        floor.setSingleLine(true);
        floor.setHint(R.string.floor_number);
        floor.setInputType(InputType.TYPE_CLASS_NUMBER);
        EditText capacity = new EditText(this);
        capacity.setSingleLine(true);
        capacity.setHint(R.string.room_capacity);
        capacity.setInputType(InputType.TYPE_CLASS_NUMBER);

        if (editing) {
            number.setText(room.getString("roomNumber"));
            block.setText(room.getString("block"));
            Long currentFloor = room.getLong("floor");
            Long currentCapacity = room.getLong("capacity");
            floor.setText(currentFloor == null ? "" : String.valueOf(currentFloor));
            capacity.setText(currentCapacity == null ? "" : String.valueOf(currentCapacity));
        }

        form.addView(number);
        form.addView(block);
        form.addView(floor);
        form.addView(capacity);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(editing ? R.string.edit_room : R.string.create_room)
                .setView(form)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(editing ? R.string.save_room : R.string.create_room, null)
                .create();
        dialog.setOnShowListener(ignored ->
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view ->
                        saveRoom(dialog, room, number, block, floor, capacity)));
        dialog.show();
    }

    private void saveRoom(AlertDialog dialog, DocumentSnapshot room,
                          EditText number, EditText block, EditText floor, EditText capacity) {
        String roomNumber = number.getText().toString().trim();
        String blockName = block.getText().toString().trim();
        if (roomNumber.isEmpty()) {
            number.setError(getString(R.string.room_number_required));
            return;
        }
        if (blockName.isEmpty()) {
            block.setError(getString(R.string.block_required));
            return;
        }

        final int floorNumber;
        final int roomCapacity;
        try {
            floorNumber = Integer.parseInt(floor.getText().toString().trim());
        } catch (NumberFormatException exception) {
            floor.setError(getString(R.string.invalid_floor));
            return;
        }
        try {
            roomCapacity = Integer.parseInt(capacity.getText().toString().trim());
        } catch (NumberFormatException exception) {
            capacity.setError(getString(R.string.invalid_capacity));
            return;
        }
        if (floorNumber < 0) {
            floor.setError(getString(R.string.invalid_floor));
            return;
        }
        if (roomCapacity <= 0) {
            capacity.setError(getString(R.string.invalid_capacity));
            return;
        }

        if (room != null) {
            Long occupied = room.getLong("occupied");
            if (occupied != null && roomCapacity < occupied) {
                capacity.setError(getString(R.string.room_capacity_below_occupancy, occupied));
                return;
            }
            viewModel.updateRoom(room.getId(), roomNumber, blockName, floorNumber,
                    roomCapacity, this::loadRecords);
        } else {
            viewModel.createRoom(roomNumber, blockName, floorNumber, roomCapacity,
                    this::loadRecords);
        }
        dialog.dismiss();
    }

    private void confirmDelete(DocumentSnapshot room) {
        Long occupied = room.getLong("occupied");
        if (occupied != null && occupied > 0) {
            Snackbar.make(binding.getRoot(), R.string.room_occupied_delete, Snackbar.LENGTH_LONG)
                    .show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_room)
                .setMessage(getString(R.string.confirm_delete_room,
                        valueOrDash(room.getString("roomNumber"))))
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.delete_room, (dialog, which) ->
                        viewModel.deleteRoom(room.getId(), this::loadRecords))
                .show();
    }

    private String valueOrDash(String value) {
        return value == null || value.trim().isEmpty() ? "—" : value;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
