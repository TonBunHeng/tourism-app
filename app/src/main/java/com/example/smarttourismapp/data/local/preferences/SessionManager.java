package com.example.smarttourismapp.data.local.preferences;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.smarttourismapp.model.User;
import com.example.smarttourismapp.utils.ProfilePreferences;

public class SessionManager {

    private static final String PREF_NAME = "smart_tourism_session_prefs";

    private static final String KEY_TOKEN = "auth_token";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_USER_NAME = "user_name";
    private static final String KEY_USER_EMAIL = "user_email";
    private static final String KEY_USER_PHONE = "user_phone";
    private static final String KEY_USER_ROLE = "user_role";
    private static final String KEY_USER_AVATAR = "user_avatar";
    private static final String KEY_USER_LOCATION = "user_location";
    private static final String KEY_REMEMBER_ME = "remember_me";
    private static final String KEY_SAVED_EMAIL = "saved_login_email";

    private static volatile SessionManager instance;
    private final SharedPreferences prefs;
    private final Context appContext;
    private final MutableLiveData<User> userLiveData = new MutableLiveData<>();
    private volatile User cachedUser;

    private SessionManager(Context context) {
        this.appContext = context.getApplicationContext();
        this.prefs = appContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        this.userLiveData.setValue(getUser());
    }

    public static SessionManager getInstance(Context context) {
        if (instance == null) {
            synchronized (SessionManager.class) {
                if (instance == null) {
                    instance = new SessionManager(context);
                }
            }
        }
        return instance;
    }

    public void saveAuthSession(String token, User user) {
        SharedPreferences.Editor editor = prefs.edit();
        if (token != null) {
            editor.putString(KEY_TOKEN, token);
        }
        if (user != null) {
            editor.putLong(KEY_USER_ID, user.getId());
            editor.putString(KEY_USER_NAME, user.getName());
            editor.putString(KEY_USER_EMAIL, user.getEmail());
            editor.putString(KEY_USER_PHONE, user.getPhone());
            editor.putString(KEY_USER_ROLE, user.getRole());
            editor.putString(KEY_USER_AVATAR, user.getAvatar());
            editor.putString(KEY_USER_LOCATION, user.getLocation());
            syncToProfilePreferences(user);
        }
        editor.apply();
        if (user != null) {
            this.cachedUser = user;
            userLiveData.postValue(user);
        }
    }

    public void saveUser(User user) {
        if (user == null) {
            return;
        }
        prefs.edit()
                .putLong(KEY_USER_ID, user.getId())
                .putString(KEY_USER_NAME, user.getName())
                .putString(KEY_USER_EMAIL, user.getEmail())
                .putString(KEY_USER_PHONE, user.getPhone())
                .putString(KEY_USER_ROLE, user.getRole())
                .putString(KEY_USER_AVATAR, user.getAvatar())
                .putString(KEY_USER_LOCATION, user.getLocation())
                .apply();
        syncToProfilePreferences(user);
        this.cachedUser = user;
        userLiveData.postValue(user);
    }

    public LiveData<User> getUserLiveData() {
        return userLiveData;
    }

    private void syncToProfilePreferences(User user) {
        ProfilePreferences profilePrefs = new ProfilePreferences(appContext);
        String currentName = user.getName() != null && !user.getName().isEmpty()
                ? user.getName()
                : profilePrefs.getFullName();
        String currentEmail = user.getEmail() != null && !user.getEmail().isEmpty()
                ? user.getEmail()
                : profilePrefs.getEmail();

        String rawPhone = user.getPhone() != null ? user.getPhone().trim() : "";
        String countryCode = profilePrefs.getCountryCode();
        String localPhone = profilePrefs.getPhone();
        if (!rawPhone.isEmpty()) {
            String[] knownCodes = new String[]{"+855", "+66", "+84", "+65", "+1"};
            boolean matchedCode = false;
            for (String code : knownCodes) {
                if (rawPhone.startsWith(code)) {
                    countryCode = code;
                    localPhone = rawPhone.substring(code.length()).trim();
                    matchedCode = true;
                    break;
                }
            }
            if (!matchedCode) {
                localPhone = rawPhone;
            }
        }

        String username = currentEmail.contains("@")
                ? currentEmail.substring(0, currentEmail.indexOf('@'))
                : profilePrefs.getUsername();

        profilePrefs.saveProfile(
                currentName,
                username,
                profilePrefs.getDob(),
                profilePrefs.getGender(),
                currentEmail,
                countryCode,
                localPhone,
                profilePrefs.getPhotoUri()
        );
    }

    public String getToken() {
        return prefs.getString(KEY_TOKEN, null);
    }

    public boolean isLoggedIn() {
        String token = getToken();
        return token != null && !token.trim().isEmpty();
    }

    public User getUser() {
        if (!isLoggedIn()) {
            return null;
        }
        if (cachedUser != null) {
            return cachedUser;
        }
        return new User(
                prefs.getLong(KEY_USER_ID, 0),
                prefs.getString(KEY_USER_NAME, ""),
                prefs.getString(KEY_USER_EMAIL, ""),
                prefs.getString(KEY_USER_PHONE, ""),
                prefs.getString(KEY_USER_AVATAR, null),
                prefs.getString(KEY_USER_ROLE, "user"),
                prefs.getString(KEY_USER_LOCATION, null)
        );
    }

    public String getUserRole() {
        return prefs.getString(KEY_USER_ROLE, "user");
    }

    public boolean isBusinessOwner() {
        String role = getUserRole();
        return "business_owner".equalsIgnoreCase(role) || "owner".equalsIgnoreCase(role);
    }

    public void setRememberMe(boolean rememberMe, String email) {
        SharedPreferences.Editor editor = prefs.edit();
        editor.putBoolean(KEY_REMEMBER_ME, rememberMe);
        if (rememberMe && email != null) {
            editor.putString(KEY_SAVED_EMAIL, email);
        } else {
            editor.remove(KEY_SAVED_EMAIL);
        }
        editor.apply();
    }

    public boolean isRememberMe() {
        return prefs.getBoolean(KEY_REMEMBER_ME, false);
    }

    public String getSavedEmail() {
        return prefs.getString(KEY_SAVED_EMAIL, "");
    }

    public void clearSession() {
        boolean remember = isRememberMe();
        String savedEmail = getSavedEmail();

        prefs.edit()
                .remove(KEY_TOKEN)
                .remove(KEY_USER_ID)
                .remove(KEY_USER_NAME)
                .remove(KEY_USER_EMAIL)
                .remove(KEY_USER_PHONE)
                .remove(KEY_USER_ROLE)
                .remove(KEY_USER_AVATAR)
                .remove(KEY_USER_LOCATION)
                .apply();

        if (remember) {
            setRememberMe(true, savedEmail);
        }
        this.cachedUser = null;
        userLiveData.postValue(null);
    }
}
