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
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.ui.notifications.NotificationsFragment;
import com.example.smarttourismapp.utils.ProfilePreferences;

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
        String current = profilePrefs.getLanguage();
        int checkedIndex = 0;
        for (int i = 0; i < languages.length; i++) {
            if (languages[i].equals(current)) {
                checkedIndex = i;
                break;
            }
        }

        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.profile_menu_language_title)
                .setSingleChoiceItems(languages, checkedIndex, (dialog, which) -> {
                    String chosen = languages[which];
                    profilePrefs.setLanguage(chosen);
                    tvLanguageValue.setText(chosen);
                    showToast("Language set to " + chosen);
                    dialog.dismiss();
                })
                .setNegativeButton(R.string.saved_cancel_action, null)
                .show();
    }

    private void showAppearancePicker() {
        final String[] modes = new String[]{"Light", "Dark", "System"};
        String current = profilePrefs.getAppearance();
        int checkedIndex = 0;
        for (int i = 0; i < modes.length; i++) {
            if (modes[i].equals(current)) {
                checkedIndex = i;
                break;
            }
        }

        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.profile_menu_appearance_title)
                .setSingleChoiceItems(modes, checkedIndex, (dialog, which) -> {
                    String chosen = modes[which];
                    profilePrefs.setAppearance(chosen);
                    tvAppearanceValue.setText(chosen);
                    showToast("Appearance set to " + chosen);
                    dialog.dismiss();
                })
                .setNegativeButton(R.string.saved_cancel_action, null)
                .show();
    }

    private void showPrivacySecurityDialog() {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.profile_menu_privacy_title)
                .setMessage("Your contact details are private and encrypted.\n\nApp Lock: "
                        + (profilePrefs.isAppLockEnabled() ? "Enabled" : "Disabled"))
                .setPositiveButton("Open Settings", (dialog, which) -> openSettings())
                .setNegativeButton("Close", null)
                .show();
    }

    private void showHelpSupportDialog() {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.profile_menu_help_title)
                .setMessage("Need help with bookings, offline maps, or your Cambodia itinerary?\n\nEmail: support@smarttourism.kh\nHours: Daily 8:00 AM – 8:00 PM ICT")
                .setPositiveButton("OK", null)
                .show();
    }

    private void showAboutDialog() {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.profile_menu_about_title)
                .setMessage("Smart Tourism Cambodia\nVersion 1.0.0\n\nDiscover temples, islands, and curated travel experiences across Cambodia.")
                .setPositiveButton("OK", null)
                .show();
    }

    private void handleClearCache() {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.profile_cache_title)
                .setMessage("Clear 1.2 GB of offline island and temple maps?")
                .setNegativeButton(R.string.saved_cancel_action, null)
                .setPositiveButton(R.string.profile_cache_clear, (dialog, which) -> {
                    profilePrefs.setCacheCleared(true);
                    bindProfileData();
                    showToast("Offline map cache cleared");
                })
                .show();
    }

    private void showToast(String message) {
        if (getContext() != null) {
            Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
        }
    }
}
