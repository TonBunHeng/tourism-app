package com.example.smarttourismapp.utils;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

import java.util.Locale;

public final class LocaleHelper {

    public static final String LANG_ENGLISH = "English";
    public static final String LANG_KHMER = "ភាសាខ្មែរ";

    /** Language codes expected by the AI backend (`language` field). */
    public static final String LANG_CODE_ENGLISH = "en";
    public static final String LANG_CODE_KHMER = "km";

    private LocaleHelper() {
    }

    /**
     * Converts display name, language code or language tag ("km", "km-KH") to a language tag.
     */
    @NonNull
    public static String getLanguageTag(@NonNull String language) {
        String normalized = language.trim().toLowerCase(Locale.ROOT);
        if (LANG_KHMER.equalsIgnoreCase(language)
                || normalized.equals(LANG_CODE_KHMER)
                || normalized.startsWith("km-")
                || normalized.startsWith("km_")) {
            return LANG_CODE_KHMER;
        }
        return LANG_CODE_ENGLISH;
    }

    /**
     * Resolves the language currently applied to the app, so network calls can ask the backend for
     * content in that language. Falls back to the device locale and finally the saved preference.
     */
    @NonNull
    public static String getCurrentLanguageTag(@Nullable Context context) {
        LocaleListCompat appLocales = AppCompatDelegate.getApplicationLocales();
        if (!appLocales.isEmpty()) {
            String tag = appLocales.toLanguageTags();
            if (tag != null && !tag.isEmpty()) {
                return getLanguageTag(tag);
            }
        }
        if (context != null) {
            Context appContext = context.getApplicationContext();
            Locale locale = appContext.getResources().getConfiguration().getLocales().get(0);
            if (locale != null) {
                return getLanguageTag(locale.getLanguage());
            }
            return getLanguageTag(new ProfilePreferences(appContext).getLanguage());
        }
        return LANG_CODE_ENGLISH;
    }

    /**
     * True when the app is currently running in Khmer.
     */
    public static boolean isKhmer(@Nullable Context context) {
        return LANG_CODE_KHMER.equals(getCurrentLanguageTag(context));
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
