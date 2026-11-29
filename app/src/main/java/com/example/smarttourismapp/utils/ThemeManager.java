package com.example.smarttourismapp.utils;

import android.app.UiModeManager;
import android.content.Context;
import android.content.res.Configuration;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatDelegate;

public final class ThemeManager {

    public static final String MODE_LIGHT = "Light";
    public static final String MODE_DARK = "Dark";
    public static final String MODE_SYSTEM = "System";

    private ThemeManager() {
    }

    public static void applySavedTheme(@NonNull Context context) {
        ProfilePreferences prefs = new ProfilePreferences(context);
        applyThemeMode(context, prefs.getAppearance());
    }

    public static void setThemeMode(@NonNull Context context, @NonNull String appearance) {
        new ProfilePreferences(context).setAppearance(appearance);
        applyThemeMode(context, appearance);
    }

    public static void applyThemeMode(@NonNull Context context, @NonNull String appearance) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            UiModeManager uiModeManager = context.getSystemService(UiModeManager.class);
            if (uiModeManager != null) {
                int appNightMode;
                if (MODE_DARK.equalsIgnoreCase(appearance)) {
                    appNightMode = UiModeManager.MODE_NIGHT_YES;
                } else if (MODE_SYSTEM.equalsIgnoreCase(appearance)) {
                    appNightMode = UiModeManager.MODE_NIGHT_AUTO;
                } else {
                    appNightMode = UiModeManager.MODE_NIGHT_NO;
                }
                uiModeManager.setApplicationNightMode(appNightMode);
                return;
            }
        }
        applyThemeMode(appearance);
    }

    public static void applyThemeMode(@NonNull String appearance) {
        int nightMode;
        if (MODE_DARK.equalsIgnoreCase(appearance)) {
            nightMode = AppCompatDelegate.MODE_NIGHT_YES;
        } else if (MODE_SYSTEM.equalsIgnoreCase(appearance)) {
            nightMode = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
        } else {
            nightMode = AppCompatDelegate.MODE_NIGHT_NO;
        }
        AppCompatDelegate.setDefaultNightMode(nightMode);
    }

    public static boolean isNightMode(@NonNull Context context) {
        int uiMode = context.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK;
        return uiMode == Configuration.UI_MODE_NIGHT_YES;
    }
}
