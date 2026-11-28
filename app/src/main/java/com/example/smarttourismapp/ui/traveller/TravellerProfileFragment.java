package com.example.smarttourismapp.ui.traveller;

import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.ui.common.dialog.ModernDialog;
import com.example.smarttourismapp.ui.notifications.NotificationsFragment;
import com.example.smarttourismapp.utils.LocaleHelper;
import com.example.smarttourismapp.utils.ProfilePreferences;
import com.example.smarttourismapp.utils.ThemeManager;

import java.io.File;

public class TravellerProfileFragment extends Fragment {

    private ProfilePreferences profilePrefs;

    private ImageView ivProfileAvatar;
    private TextView tvProfileEmail;
    private TextView tvLanguageValue;
    private TextView tvAppearanceValue;
    private TextView tvCacheSize;
    private TextView btnClearCache;

    public TravellerProfileFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_traveller_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        profilePrefs = new ProfilePreferences(requireContext());

        ivProfileAvatar = view.findViewById(R.id.ivProfileAvatar);
        tvProfileEmail = view.findViewById(R.id.tvProfileEmail);
        tvLanguageValue = view.findViewById(R.id.tvLanguageValue);
        tvAppearanceValue = view.findViewById(R.id.tvAppearanceValue);
        tvCacheSize = view.findViewById(R.id.tvCacheSize);
        btnClearCache = view.findViewById(R.id.btnClearCache);

        ImageButton btnNotification = view.findViewById(R.id.btnNotification);
        View rowAccountInfo = view.findViewById(R.id.rowAccountInfo);
        View rowSettings = view.findViewById(R.id.rowSettings);
        View rowPrivacySecurity = view.findViewById(R.id.rowPrivacySecurity);
        View rowNotifications = view.findViewById(R.id.rowNotifications);
        View rowLanguage = view.findViewById(R.id.rowLanguage);
        View rowAppearance = view.findViewById(R.id.rowAppearance);
        View rowHelpSupport = view.findViewById(R.id.rowHelpSupport);
        View rowAbout = view.findViewById(R.id.rowAbout);

        getParentFragmentManager().setFragmentResultListener(
                TravellerEditProfileFragment.RESULT_PROFILE_UPDATED,
                getViewLifecycleOwner(),
                (requestKey, result) -> bindProfileData()
        );

        btnNotification.setOnClickListener(v -> openNotifications());
        rowAccountInfo.setOnClickListener(v -> openEditProfile());
        rowSettings.setOnClickListener(v -> openSettings());
        rowPrivacySecurity.setOnClickListener(v -> showPrivacySecurityDialog());
        rowNotifications.setOnClickListener(v -> openNotifications());
        rowLanguage.setOnClickListener(v -> showLanguagePicker());
        rowAppearance.setOnClickListener(v -> showAppearancePicker());
        rowHelpSupport.setOnClickListener(v -> showHelpSupportDialog());
        rowAbout.setOnClickListener(v -> showAboutDialog());
        btnClearCache.setOnClickListener(v -> handleClearCache());

        bindProfileData();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (profilePrefs != null) {
            bindProfileData();
        }
    }

    private void bindProfileData() {
        tvProfileEmail.setText(profilePrefs.getEmail());
        tvLanguageValue.setText(profilePrefs.getLanguage());
        tvAppearanceValue.setText(profilePrefs.getAppearance());

        String photoUri = profilePrefs.getPhotoUri();
        if (ProfilePreferences.PHOTO_REMOVED.equals(photoUri)) {
            ivProfileAvatar.setImageResource(R.drawable.ic_user_avatar);
        } else if (!photoUri.isEmpty()) {
            File file = new File(photoUri);
            if (file.exists()) {
                ivProfileAvatar.setImageURI(null);
                ivProfileAvatar.setImageURI(Uri.fromFile(file));
            } else {
                ivProfileAvatar.setImageResource(R.drawable.img_avatar_cat);
            }
        } else {
            ivProfileAvatar.setImageResource(R.drawable.img_avatar_cat);
        }

        boolean cleared = profilePrefs.isCacheCleared();
        tvCacheSize.setText(cleared ? "0 MB" : "1.2 GB");
        btnClearCache.setVisibility(cleared ? View.GONE : View.VISIBLE);
    }

    private void openEditProfile() {
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.navHostFragment, new TravellerEditProfileFragment(), "EDIT_PROFILE")
                .addToBackStack("EDIT_PROFILE")
                .commit();
    }

    private void openSettings() {
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.navHostFragment, new TravellerSettingsFragment(), "SETTINGS")
                .addToBackStack("SETTINGS")
                .commit();
    }

    private void openNotifications() {
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.navHostFragment, NotificationsFragment.newInstance(), "NOTIFICATIONS")
                .addToBackStack("NOTIFICATIONS")
                .commit();
    }

    private void showLanguagePicker() {
        final String[] languages = new String[]{"English", "ភាសាខ្មែរ", "Français"};
//        final String[] languages = new String[]{"English", "ភាសាខ្មែរ"};
        final String[] subtitles = new String[]{
                "International English interface",
                "Khmer script & Cambodia localization",
                "French travel guide support"
        };
        String current = profilePrefs.getLanguage();
        int checkedIndex = 0;
        for (int i = 0; i < languages.length; i++) {
            if (languages[i].equals(current)) {
                checkedIndex = i;
                break;
            }
        }

        ModernDialog.showSingleChoiceSheet(
                requireContext(),
                getString(R.string.profile_menu_language_title),
                getString(R.string.profile_menu_language_subtitle),
                languages,
                subtitles,
                checkedIndex,
                index -> {
                    String chosen = languages[index];
                    profilePrefs.setLanguage(chosen);
                    tvLanguageValue.setText(chosen);
                    showToast("Language set to " + chosen);
                    LocaleHelper.applyLanguage(requireContext(), chosen);
                }
        );
    }

    private void showAppearancePicker() {
        final String[] modes = new String[]{
                ThemeManager.MODE_LIGHT,
                ThemeManager.MODE_DARK,
                ThemeManager.MODE_SYSTEM
        };
        final String[] subtitles = new String[]{
                "Crisp bright surfaces for daytime travel",
                "Easy on eyes in low-light environments",
                "Automatically match device theme"
        };
        String current = profilePrefs.getAppearance();
        int checkedIndex = 0;
        for (int i = 0; i < modes.length; i++) {
            if (modes[i].equals(current)) {
                checkedIndex = i;
                break;
            }
        }

        ModernDialog.showSingleChoiceSheet(
                requireContext(),
                getString(R.string.profile_menu_appearance_title),
                getString(R.string.profile_menu_appearance_subtitle),
                modes,
                subtitles,
                checkedIndex,
                index -> {
                    String chosen = modes[index];
                    tvAppearanceValue.setText(chosen);
                    ThemeManager.setThemeMode(requireContext(), chosen);
                    showToast("Appearance set to " + chosen);
                }
        );
    }

    private void showPrivacySecurityDialog() {
        String appLockStatus = profilePrefs.isAppLockEnabled() ? "Enabled" : "Disabled";
        ModernDialog.showInfoDialog(
                requireContext(),
                R.drawable.ic_profile_shield,
                "PRIVACY & SECURITY",
                getString(R.string.profile_menu_privacy_title),
                "Your personal and contact details are encrypted and protected.",
                new String[]{
                        "App Lock & Biometrics: " + appLockStatus,
                        "Account Email: " + profilePrefs.getEmail()
                },
                "Open Settings",
                this::openSettings,
                "Close",
                false
        );
    }

    private void showHelpSupportDialog() {
        ModernDialog.showInfoDialog(
                requireContext(),
                R.drawable.ic_profile_support,
                "TRAVELLER SUPPORT",
                getString(R.string.profile_menu_help_title),
                "Need help with bookings, offline maps, or your Cambodia itinerary?",
                new String[]{
                        "Email: support@smarttourism.kh",
                        "Hours: Daily 8:00 AM – 8:00 PM ICT"
                },
                "Got it",
                null,
                null,
                false
        );
    }

    private void showAboutDialog() {
        ModernDialog.showInfoDialog(
                requireContext(),
                R.drawable.ic_profile_info,
                "ABOUT APP",
                getString(R.string.profile_menu_about_title),
                "Discover temples, islands, and curated travel experiences across Cambodia.",
                new String[]{
                        "Smart Tourism Cambodia",
                        "Version 1.0.0"
                },
                "OK",
                null,
                null,
                false
        );
    }

    private void handleClearCache() {
        ModernDialog.showInfoDialog(
                requireContext(),
                R.drawable.ic_profile_map,
                "OFFLINE STORAGE",
                getString(R.string.profile_cache_title),
                "Clear 1.2 GB of cached offline island and temple maps from your device?",
                new String[]{
                        "You can re-download maps anytime over Wi-Fi."
                },
                getString(R.string.profile_cache_clear),
                () -> {
                    profilePrefs.setCacheCleared(true);
                    bindProfileData();
                    showToast("Offline map cache cleared");
                },
                getString(R.string.saved_cancel_action),
                true
        );
    }

    private void showToast(String message) {
        if (getContext() != null) {
            Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
        }
    }
}
