package com.example.smarttourismapp.utils;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

public final class LocaleHelper {

    public static final String LANG_ENGLISH = "English";
    public static final String LANG_KHMER = "ភាសាខ្មែរ";
    public static final String LANG_FRENCH = "Français";

    private LocaleHelper() {
    }

    /**
     * Converts display name or language code to language tag.
     */
    @NonNull
    public static String getLanguageTag(@NonNull String language) {
        if (LANG_KHMER.equalsIgnoreCase(language) || "km".equalsIgnoreCase(language)) {
            return "km";
//        } else if (LANG_FRENCH.equalsIgnoreCase(language) || "fr".equalsIgnoreCase(language)) {
//            return "fr";
        } else {
            return "en";
        }
    }

    /**
     * Applies the language using AndroidX AppCompatDelegate (per-app language preferences).
     * This automatically updates resources and recreates visible activities if needed.
     */
    public static void applyLanguage(@NonNull Context context, @NonNull String language) {
        new ProfilePreferences(context).setLanguage(language);
        String languageTag = getLanguageTag(language);
        LocaleListCompat appLocale = LocaleListCompat.forLanguageTags(languageTag);
        AppCompatDelegate.setApplicationLocales(appLocale);
    }

    /**
     * Call this in Application onCreate() to ensure saved language is restored on app cold start.
     */
    public static void applySavedLocale(@NonNull Context context) {
        String saved = new ProfilePreferences(context).getLanguage();
        String languageTag = getLanguageTag(saved);
        LocaleListCompat current = AppCompatDelegate.getApplicationLocales();
        if (current.isEmpty() || !languageTag.equals(current.toLanguageTags())) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(languageTag));
        }
    }
}
