package com.hostelmanagement.app.utils;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

public final class LocaleManager {
    private static final String PREFS = "hostel_settings";
    private static final String LANGUAGE = "language";

    private LocaleManager() {}

    public static String getLanguage(Context context) {
        SharedPreferences prefs =
                context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return prefs.getString(LANGUAGE, "en");
    }

    public static void setLanguage(Context context, String language) {
        String normalized = "ta".equals(language) ? "ta" : "en";
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(LANGUAGE, normalized)
                .apply();
        AppCompatDelegate.setApplicationLocales(
                LocaleListCompat.forLanguageTags(normalized));
    }

    public static void applySavedLanguage(Context context) {
        setLanguage(context, getLanguage(context));
    }
}
