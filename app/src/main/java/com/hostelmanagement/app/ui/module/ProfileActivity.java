package com.hostelmanagement.app.ui.module;

import android.os.Bundle;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.color.MaterialColors;
import com.google.android.material.shape.ShapeAppearanceModel;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseAuth;
import com.hostelmanagement.app.R;
import com.hostelmanagement.app.databinding.ActivityProfileBinding;
import com.hostelmanagement.app.viewmodel.HostelViewModel;
import com.hostelmanagement.app.ui.auth.AuthNavigator;
import com.hostelmanagement.app.utils.LocaleManager;
import com.hostelmanagement.app.utils.ThemeManager;
import com.hostelmanagement.app.utils.Validators;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

public class ProfileActivity extends AppCompatActivity {
    private static final String PROFILE_IMAGE_KEY = "profile_photo_file";
    private static final int MAX_PROFILE_IMAGE_SIZE = 640;

    private ActivityProfileBinding binding;
    private HostelViewModel viewModel;
    private SharedPreferences profilePrefs;
    private ActivityResultLauncher<String> photoPicker;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.profileImage.setShapeAppearanceModel(ShapeAppearanceModel.builder()
                .setAllCornerSizes(56 * getResources().getDisplayMetrics().density)
                .build());

        photoPicker = registerForActivityResult(
                new ActivityResultContracts.GetContent(), this::saveProfilePhoto);
        viewModel = new ViewModelProvider(this).get(HostelViewModel.class);
        binding.backButton.setOnClickListener(v -> finish());
        binding.changePhotoButton.setOnClickListener(v -> photoPicker.launch("image/*"));

        String savedLanguage = LocaleManager.getLanguage(this);
        if ("ta".equals(savedLanguage)) {
            binding.languageToggle.check(R.id.tamilButton);
        } else {
            binding.languageToggle.check(R.id.englishButton);
        }
        binding.englishButton.setOnClickListener(v ->
                LocaleManager.setLanguage(this, "en"));
        binding.tamilButton.setOnClickListener(v ->
                LocaleManager.setLanguage(this, "ta"));

        String savedTheme = ThemeManager.getTheme(this);
        if (ThemeManager.LIGHT.equals(savedTheme)) {
            binding.themeToggle.check(R.id.lightThemeButton);
        } else if (ThemeManager.DARK.equals(savedTheme)) {
            binding.themeToggle.check(R.id.darkThemeButton);
        } else {
            binding.themeToggle.check(R.id.systemThemeButton);
        }
        binding.systemThemeButton.setOnClickListener(v ->
                ThemeManager.setTheme(this, ThemeManager.SYSTEM));
        binding.lightThemeButton.setOnClickListener(v ->
                ThemeManager.setTheme(this, ThemeManager.LIGHT));
        binding.darkThemeButton.setOnClickListener(v ->
                ThemeManager.setTheme(this, ThemeManager.DARK));

        String uid = FirebaseAuth.getInstance().getUid();
        String email = FirebaseAuth.getInstance().getCurrentUser() == null
                ? "" : FirebaseAuth.getInstance().getCurrentUser().getEmail();
        binding.emailText.setText(email == null ? "" : email);
        profilePrefs = getSharedPreferences("hostel_profile", Context.MODE_PRIVATE);
        binding.emergencyInput.setText(profilePrefs.getString("emergency_contact", ""));
        loadSavedProfilePhoto();
        binding.profileRoomText.setText(R.string.no_room_allocation);
        binding.profileRoommatesText.setText(R.string.roommate_pending);

        viewModel.getLoading().observe(this, loading ->
                binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE));
        viewModel.getError().observe(this, message -> {
            if (message != null) Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
        });
        viewModel.getProfile().observe(this, snapshot -> {
            if (snapshot == null || !snapshot.exists()) return;
            binding.nameInput.setText(snapshot.getString("fullName"));
            binding.phoneInput.setText(snapshot.getString("phone"));
        });

        viewModel.getAllocationRecords().observe(this, snapshot -> {
            if (snapshot == null || snapshot.isEmpty()) return;
            snapshot.forEach(document -> {
                binding.profileRoomText.setText(
                        "Room " + document.getString("roomNumber") +
                                " • Block " + document.getString("block"));
                binding.profileRoommatesText.setText(R.string.roommate_managed);
            });
        });

        if (uid != null) {
            viewModel.loadProfile(uid);
            viewModel.loadStudentAllocation(uid);
        }
        binding.saveButton.setOnClickListener(v -> {
            String name = binding.nameInput.getText() == null ? "" : binding.nameInput.getText().toString().trim();
            String phone = binding.phoneInput.getText() == null ? "" : binding.phoneInput.getText().toString().trim();
            String emergencyContact = binding.emergencyInput.getText() == null
                    ? "" : binding.emergencyInput.getText().toString().trim();
            if (name.isEmpty()) {
                binding.nameInput.setError(getString(R.string.err_name_required));
                return;
            }
            if (!Validators.isValidOptionalPhone(phone)) {
                binding.phoneInput.setError(getString(R.string.err_phone_invalid));
                return;
            }
            if (!Validators.isValidOptionalPhone(emergencyContact)) {
                binding.emergencyInput.setError(getString(R.string.err_phone_invalid));
                return;
            }
            if (uid == null) {
                Snackbar.make(binding.getRoot(), R.string.profile_sign_in_required,
                        Snackbar.LENGTH_LONG).show();
                return;
            }
            viewModel.updateProfile(uid, name, phone, () -> {
                profilePrefs.edit()
                        .putString("emergency_contact", emergencyContact)
                        .apply();
                Snackbar.make(binding.getRoot(), R.string.profile_updated,
                        Snackbar.LENGTH_LONG).show();
            });
        });

        binding.logoutButton.setOnClickListener(v ->
                new androidx.appcompat.app.AlertDialog.Builder(this)
                        .setTitle(R.string.logout_confirm_title)
                        .setMessage(R.string.logout_confirm_message)
                        .setNegativeButton(R.string.cancel, null)
                        .setPositiveButton(R.string.logout, (dialog, which) -> {
                            FirebaseAuth.getInstance().signOut();
                            AuthNavigator.openLogin(this);
                        })
                        .show());
    }

    private void loadSavedProfilePhoto() {
        File profileDirectory = new File(getFilesDir(), "profile-images");
        String fileName = profilePrefs.getString(PROFILE_IMAGE_KEY, null);
        if (fileName == null) {
            showProfilePlaceholder();
            return;
        }

        File image = new File(profileDirectory, fileName);
        if (image.isFile()) {
            binding.profileImage.setImageTintList(null);
            binding.profileImage.setImageURI(Uri.fromFile(image));
        } else {
            profilePrefs.edit().remove(PROFILE_IMAGE_KEY).apply();
            showProfilePlaceholder();
        }
    }

    private void showProfilePlaceholder() {
        binding.profileImage.setImageResource(R.drawable.ic_profile_placeholder);
        binding.profileImage.setImageTintList(android.content.res.ColorStateList.valueOf(
                MaterialColors.getColor(binding.profileImage,
                        com.google.android.material.R.attr.colorOnPrimaryContainer)));
    }

    private void saveProfilePhoto(@Nullable Uri source) {
        if (source == null) return;

        File profileDirectory = new File(getFilesDir(), "profile-images");
        if (!profileDirectory.exists() && !profileDirectory.mkdirs()) {
            showProfilePhotoError();
            return;
        }

        File imageFile = new File(profileDirectory, "avatar-" + System.currentTimeMillis() + ".jpg");
        Bitmap bitmap = null;
        try {
            bitmap = decodeProfilePhoto(source);
            try (FileOutputStream output = new FileOutputStream(imageFile)) {
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 86, output)) {
                    throw new IOException("Unable to encode the selected profile image.");
                }
            }
            String previousFile = profilePrefs.getString(PROFILE_IMAGE_KEY, null);
            profilePrefs.edit().putString(PROFILE_IMAGE_KEY, imageFile.getName()).apply();
            binding.profileImage.setImageTintList(null);
            binding.profileImage.setImageURI(Uri.fromFile(imageFile));
            if (previousFile != null && !previousFile.equals(imageFile.getName())) {
                File oldImage = new File(profileDirectory, previousFile);
                if (oldImage.getParentFile().equals(profileDirectory)) oldImage.delete();
            }
        } catch (IOException exception) {
            if (imageFile.exists()) imageFile.delete();
            showProfilePhotoError();
        } finally {
            if (bitmap != null) bitmap.recycle();
        }
    }

    private Bitmap decodeProfilePhoto(Uri source) throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream input = getContentResolver().openInputStream(source)) {
            if (input == null) throw new IOException("Unable to read the selected image.");
            BitmapFactory.decodeStream(input, null, bounds);
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw new IOException("The selected file is not a supported image.");
        }

        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = 1;
        while (bounds.outWidth / options.inSampleSize > MAX_PROFILE_IMAGE_SIZE
                || bounds.outHeight / options.inSampleSize > MAX_PROFILE_IMAGE_SIZE) {
            options.inSampleSize *= 2;
        }
        try (InputStream input = getContentResolver().openInputStream(source)) {
            if (input == null) throw new IOException("Unable to read the selected image.");
            Bitmap bitmap = BitmapFactory.decodeStream(input, null, options);
            if (bitmap == null) throw new IOException("The selected file is not a supported image.");
            return bitmap;
        }
    }

    private void showProfilePhotoError() {
        Snackbar.make(binding.getRoot(), R.string.profile_image_save_failed,
                Snackbar.LENGTH_LONG).show();
    }
}
