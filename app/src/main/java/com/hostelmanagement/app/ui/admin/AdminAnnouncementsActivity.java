package com.hostelmanagement.app.ui.admin;

import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;

import androidx.appcompat.app.AlertDialog;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.QuerySnapshot;
import com.hostelmanagement.app.R;
import com.hostelmanagement.app.ui.module.ModuleListActivity;

public class AdminAnnouncementsActivity extends ModuleListActivity {
    @Override protected boolean isAdminModule() { return true; }
    @Override protected int titleRes() { return R.string.hostel_announcements; }
    @Override protected void configureAddButton() { binding.addButton.setVisibility(View.VISIBLE); }
    @Override protected void loadRecords() { viewModel.loadAnnouncements(); }

    @Override
    protected void renderRecords(QuerySnapshot snapshot) {
        if (snapshot == null || snapshot.isEmpty()) {
            showEmpty(true);
            return;
        }
        snapshot.forEach(document -> addCard(
                document.getString("title"),
                document.getString("body")));
    }

    @Override
    protected void onAddClicked() {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (24 * getResources().getDisplayMetrics().density + 0.5f);
        form.setPadding(padding, padding / 2, padding, 0);

        EditText title = new EditText(this);
        title.setSingleLine(true);
        title.setHint(R.string.announcement_title);
        EditText body = new EditText(this);
        body.setHint(R.string.announcement_body);
        body.setMinLines(3);
        body.setGravity(android.view.Gravity.TOP | android.view.Gravity.START);
        body.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        form.addView(title);
        form.addView(body);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.publish_announcement)
                .setView(form)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.publish_announcement, null)
                .create();
        dialog.setOnShowListener(ignored ->
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view ->
                        publish(dialog, title, body)));
        dialog.show();
    }

    private void publish(AlertDialog dialog, EditText title, EditText body) {
        String titleText = title.getText().toString().trim();
        String bodyText = body.getText().toString().trim();
        if (titleText.isEmpty()) {
            title.setError(getString(R.string.announcement_title_required));
            return;
        }
        if (bodyText.isEmpty()) {
            body.setError(getString(R.string.announcement_body_required));
            return;
        }

        String adminUid = FirebaseAuth.getInstance().getUid();
        if (adminUid == null) {
            title.setError(getString(R.string.announcement_sign_in_required));
            return;
        }
        viewModel.createAnnouncement(adminUid, titleText, bodyText, this::loadRecords);
        dialog.dismiss();
    }
}
