package com.hostelmanagement.app.utils;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

public final class ThemeManager {
    private static final String PREFS = "hostel_settings";
    private static final String THEME = "theme";

    public static final String SYSTEM = "system";
    public static final String LIGHT = "light";
    public static final String DARK = "dark";

    private ThemeManager() {}

    public static String getTheme(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(THEME, SYSTEM);
    }

    public static void setTheme(Context context, String theme) {
        String normalized;
        int mode;
        switch (theme) {
            case LIGHT:
                normalized = LIGHT;
                mode = AppCompatDelegate.MODE_NIGHT_NO;
                break;
            case DARK:
                normalized = DARK;
                mode = AppCompatDelegate.MODE_NIGHT_YES;
                break;
            default:
                normalized = SYSTEM;
                mode = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
                break;
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(THEME, normalized)
                .apply();
        AppCompatDelegate.setDefaultNightMode(mode);
    }

    public static void applySavedTheme(Context context) {
        setTheme(context, getTheme(context));
    }
}
