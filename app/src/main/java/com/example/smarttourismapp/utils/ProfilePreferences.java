package com.example.smarttourismapp.utils;

import android.content.Context;
import android.content.SharedPreferences;

public class ProfilePreferences {

    private static final String PREF_NAME = "traveller_profile_prefs";

    private static final String KEY_FULL_NAME = "full_name";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_DOB = "dob";
    private static final String KEY_GENDER = "gender";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_COUNTRY_CODE = "country_code";
    private static final String KEY_PHONE = "phone";
    private static final String KEY_PHOTO_URI = "photo_uri";
    private static final String KEY_LANGUAGE = "language";
    private static final String KEY_APPEARANCE = "appearance";
    private static final String KEY_CACHE_CLEARED = "cache_cleared";

    private static final String KEY_PUSH_NOTIF = "push_notif";
    private static final String KEY_LOCATION_SERVICES = "location_services";
    private static final String KEY_AUTO_OFFLINE_MAPS = "auto_offline_maps";
    private static final String KEY_APP_LOCK = "app_lock";

    public static final String PHOTO_DEFAULT = "";
    public static final String PHOTO_REMOVED = "REMOVED";

    private final SharedPreferences prefs;

    public ProfilePreferences(Context context) {
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public String getFullName() {
        return prefs.getString(KEY_FULL_NAME, "Sreylin Ou");
    }

    public String getUsername() {
        return prefs.getString(KEY_USERNAME, "linart_travels");
    }

    public String getDob() {
        return prefs.getString(KEY_DOB, "14 Aug 1998");
    }

    public String getGender() {
        return prefs.getString(KEY_GENDER, "Female");
    }

    public String getEmail() {
        return prefs.getString(KEY_EMAIL, "sreylinou6@gmail.com");
    }

    public String getCountryCode() {
        return prefs.getString(KEY_COUNTRY_CODE, "+855");
    }

    public String getPhone() {
        return prefs.getString(KEY_PHONE, "012 345 678");
    }

    public String getPhotoUri() {
        return prefs.getString(KEY_PHOTO_URI, PHOTO_DEFAULT);
    }

    public void setPhotoUri(String photoUri) {
        prefs.edit().putString(KEY_PHOTO_URI, photoUri == null ? PHOTO_DEFAULT : photoUri).apply();
    }

    public void saveProfile(
            String fullName,
            String username,
            String dob,
            String gender,
            String email,
            String countryCode,
            String phone,
            String photoUri
    ) {
        prefs.edit()
                .putString(KEY_FULL_NAME, fullName)
                .putString(KEY_USERNAME, username)
                .putString(KEY_DOB, dob)
                .putString(KEY_GENDER, gender)
                .putString(KEY_EMAIL, email)
                .putString(KEY_COUNTRY_CODE, countryCode)
                .putString(KEY_PHONE, phone)
                .putString(KEY_PHOTO_URI, photoUri == null ? PHOTO_DEFAULT : photoUri)
                .apply();
    }

    public String getLanguage() {
        return prefs.getString(KEY_LANGUAGE, "English");
    }

    public void setLanguage(String language) {
        prefs.edit().putString(KEY_LANGUAGE, language).apply();
    }

    public String getAppearance() {
        return prefs.getString(KEY_APPEARANCE, ThemeManager.MODE_SYSTEM);
    }

    public void setAppearance(String appearance) {
        prefs.edit().putString(KEY_APPEARANCE, appearance).apply();
    }

    public boolean isCacheCleared() {
        return prefs.getBoolean(KEY_CACHE_CLEARED, false);
    }

    public void setCacheCleared(boolean cleared) {
        prefs.edit().putBoolean(KEY_CACHE_CLEARED, cleared).apply();
    }

    public boolean isPushNotifEnabled() {
        return prefs.getBoolean(KEY_PUSH_NOTIF, true);
    }

    public void setPushNotifEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_PUSH_NOTIF, enabled).apply();
    }

    public boolean isLocationServicesEnabled() {
        return prefs.getBoolean(KEY_LOCATION_SERVICES, true);
    }

    public void setLocationServicesEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_LOCATION_SERVICES, enabled).apply();
    }

    public boolean isAutoOfflineMapsEnabled() {
        return prefs.getBoolean(KEY_AUTO_OFFLINE_MAPS, false);
    }

    public void setAutoOfflineMapsEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_AUTO_OFFLINE_MAPS, enabled).apply();
    }

    public boolean isAppLockEnabled() {
        return prefs.getBoolean(KEY_APP_LOCK, false);
    }

    public void setAppLockEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_APP_LOCK, enabled).apply();
    }
}
