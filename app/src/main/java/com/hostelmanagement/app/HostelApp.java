package com.hostelmanagement.app;

import android.app.Application;

import androidx.appcompat.app.AppCompatDelegate;
import com.hostelmanagement.app.utils.LocaleManager;
import com.hostelmanagement.app.utils.ThemeManager;


public class HostelApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        ThemeManager.applySavedTheme(this);
        LocaleManager.applySavedLanguage(this);
    }
}
