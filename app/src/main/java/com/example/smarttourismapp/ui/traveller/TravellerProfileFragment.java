package com.example.smarttourismapp.ui.traveller;

import com.example.smarttourismapp.ui.traveller.account.AchievementsFragment;
import com.example.smarttourismapp.ui.traveller.account.PrivacySecurityFragment;
import com.example.smarttourismapp.ui.traveller.account.HelpCenterFragment;
import com.example.smarttourismapp.ui.traveller.base.TravellerNav;
import com.example.smarttourismapp.ui.traveller.booking.BookingsFragment;
import com.example.smarttourismapp.ui.traveller.booking.PaymentsFragment;
import com.example.smarttourismapp.ui.traveller.trips.TripsFragment;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.ui.traveller.map.MapTileCache;
import com.example.smarttourismapp.data.local.preferences.SessionManager;
import com.example.smarttourismapp.data.repository.AuthRepository;
import com.example.smarttourismapp.model.User;
import com.example.smarttourismapp.ui.auth.SignInActivity;
import com.example.smarttourismapp.ui.common.dialog.ModernDialog;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.notifications.NotificationBadge;
import com.example.smarttourismapp.ui.notifications.NotificationsFragment;
import com.example.smarttourismapp.utils.LocaleHelper;
import com.example.smarttourismapp.utils.ProfilePreferences;
import com.example.smarttourismapp.utils.ThemeManager;
import com.example.smarttourismapp.utils.UserUiHelper;

public class TravellerProfileFragment extends Fragment {

    private ProfilePreferences profilePrefs;

    private ImageView ivProfileAvatar;
    private TextView tvProfileName;
    private TextView tvProfileEmail;
    private TextView tvLanguageValue;
    private TextView tvAppearanceValue;
    private TextView tvCacheSize;
    private TextView tvSignOut;
    private long cacheBytes = -1;
    /**
     * Shared and never shut down: the tab bar re-attaches this same fragment instance, so a
     * per-instance executor stopped in onDestroy would reject work when the tab is reopened.
     */
    private static final java.util.concurrent.ExecutorService CACHE_EXECUTOR =
            java.util.concurrent.Executors.newSingleThreadExecutor();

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
        tvProfileName = view.findViewById(R.id.tvProfileName);
        tvProfileEmail = view.findViewById(R.id.tvProfileEmail);
        tvLanguageValue = view.findViewById(R.id.tvLanguageValue);
        tvAppearanceValue = view.findViewById(R.id.tvAppearanceValue);
        tvCacheSize = view.findViewById(R.id.tvCacheSize);
        tvSignOut = view.findViewById(R.id.tvSignOut);
        ((TextView) view.findViewById(R.id.tvAppVersion)).setText(getString(R.string.ix_app_version, appVersion()));

        ImageButton btnNotification = view.findViewById(R.id.btnNotification);
        View rowAccountInfo = view.findViewById(R.id.rowAccountInfo);
        View rowSettings = view.findViewById(R.id.rowSettings);
        View rowPrivacySecurity = view.findViewById(R.id.rowPrivacySecurity);
        View rowLanguage = view.findViewById(R.id.rowLanguage);
        View rowAppearance = view.findViewById(R.id.rowAppearance);
        View rowHelpSupport = view.findViewById(R.id.rowHelpSupport);
        View rowAbout = view.findViewById(R.id.rowAbout);
        View cardSignOut = view.findViewById(R.id.cardSignOut);

        getParentFragmentManager().setFragmentResultListener(
                TravellerEditProfileFragment.RESULT_PROFILE_UPDATED,
                getViewLifecycleOwner(),
                (requestKey, result) -> bindProfileData()
        );

        SessionManager.getInstance(requireContext())
                .getUserLiveData()
                .observe(getViewLifecycleOwner(), user -> bindProfileData());

        btnNotification.setOnClickListener(v -> openNotifications());
        NotificationBadge.bind(this, view);
        rowAccountInfo.setOnClickListener(v -> openEditProfile());
        view.findViewById(R.id.cardProfileSummary).setOnClickListener(v -> openEditProfile());
        rowSettings.setOnClickListener(v -> openSettings());
        rowPrivacySecurity.setOnClickListener(v -> TravellerNav.push(this, PrivacySecurityFragment.newInstance()));
        rowLanguage.setOnClickListener(v -> showLanguagePicker());
        rowAppearance.setOnClickListener(v -> showAppearancePicker());
        rowHelpSupport.setOnClickListener(v -> TravellerNav.push(this, HelpCenterFragment.newInstance()));
        view.findViewById(R.id.rowMyBookings).setOnClickListener(v -> TravellerNav.pushSignedIn(this, new BookingsFragment()));
        view.findViewById(R.id.rowMyTrips).setOnClickListener(v -> TravellerNav.pushSignedIn(this, new TripsFragment()));
        view.findViewById(R.id.rowPaymentHistory).setOnClickListener(v -> TravellerNav.pushSignedIn(this, new PaymentsFragment()));
        // Guests see the badge catalog; signed-in travellers their progress.
        view.findViewById(R.id.rowAchievements).setOnClickListener(v -> TravellerNav.push(this, new AchievementsFragment()));
        view.findViewById(R.id.rowSavedPlaces).setOnClickListener(v -> TravellerNav.push(this, new TravellerSavedFragment()));
        view.findViewById(R.id.rowAiTools).setOnClickListener(v -> TravellerNav.push(this,
                com.example.smarttourismapp.ui.traveller.ai.AiToolsFragment.newInstance(null)));
        view.findViewById(R.id.rowTravelTools).setOnClickListener(v -> TravellerNav.push(this,
                new com.example.smarttourismapp.ui.traveller.tools.TravelToolsFragment()));
        view.findViewById(R.id.rowAiChat).setOnClickListener(v -> {
            if (getActivity() instanceof TravellerMainActivity) {
                ((TravellerMainActivity) getActivity()).openChatTab();
            }
        });
        view.findViewById(R.id.rowNotifSettings).setOnClickListener(v -> TravellerNav.pushSignedIn(this,
                new com.example.smarttourismapp.ui.notifications.NotificationSettingsFragment()));
        rowAbout.setOnClickListener(v -> showAboutDialog());
        view.findViewById(R.id.rowOfflineMaps).setOnClickListener(v -> handleClearCache());
        if (cardSignOut != null) {
            cardSignOut.setOnClickListener(v -> handleSignOut());
        }

        bindProfileData();
        refreshRemoteProfile();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (profilePrefs != null) {
            bindProfileData();
        }
        NotificationBadge.refresh(false);
    }

    private void refreshRemoteProfile() {
        if (getContext() == null || !SessionManager.getInstance(requireContext()).isLoggedIn()) {
            return;
        }
        new AuthRepository(requireContext()).fetchMe(new AuthRepository.AuthCallback<>() {
            @Override
            public void onSuccess(User data) {
                if (isAdded()) {
                    bindProfileData();
                }
            }

            @Override
            public void onError(String message) {
                // Keep cached SessionManager / ProfilePreferences values
            }
        });
    }

    private void bindProfileData() {
        if (getContext() == null) {
            return;
        }
        User user = SessionManager.getInstance(requireContext()).getUser();
        if (tvProfileName != null) {
            tvProfileName.setText(UserUiHelper.getDisplayName(requireContext()));
        }
        String email = (user != null && user.getEmail() != null && !user.getEmail().isEmpty())
                ? user.getEmail()
                : profilePrefs.getEmail();
        tvProfileEmail.setText(email);
        tvLanguageValue.setText(profilePrefs.getLanguage());
        tvAppearanceValue.setText(appearanceLabel(profilePrefs.getAppearance()));
        boolean signedIn = SessionManager.getInstance(requireContext()).isLoggedIn();
        if (tvSignOut != null) {
            tvSignOut.setText(signedIn ? R.string.settings_sign_out : R.string.common_btn_sign_in);
        }

        UserUiHelper.bindAvatar(requireContext(), ivProfileAvatar);

        refreshCacheSize();
    }

    /** Reads the real size of the map tile cache off the main thread. */
    private void refreshCacheSize() {
        android.content.Context app = requireContext().getApplicationContext();
        CACHE_EXECUTOR.execute(() -> {
            long bytes = MapTileCache.sizeBytes(app);
            if (tvCacheSize != null) {
                tvCacheSize.post(() -> {
                    if (!isAdded()) return;
                    cacheBytes = bytes;
                    tvCacheSize.setText(android.text.format.Formatter.formatShortFileSize(requireContext(), bytes));
                });
            }
        });
    }

    private String appVersion() {
        try {
            String name = requireContext().getPackageManager()
                    .getPackageInfo(requireContext().getPackageName(), 0).versionName;
            return name != null ? name : "";
        } catch (android.content.pm.PackageManager.NameNotFoundException e) {
            return "";
        }
    }

    private String appearanceLabel(String mode) {
        if (ThemeManager.MODE_DARK.equalsIgnoreCase(mode)) return getString(R.string.ix_theme_dark);
        if (ThemeManager.MODE_LIGHT.equalsIgnoreCase(mode)) return getString(R.string.ix_theme_light);
        return getString(R.string.ix_theme_system);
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
        final String[] languages = new String[]{"English", "ភាសាខ្មែរ"};
        final String[] subtitles = new String[]{
                getString(R.string.ix_lang_en_sub),
                getString(R.string.ix_lang_km_sub)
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
                    ActionMessage.showSuccess(this, getString(R.string.toast_language_set, chosen));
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
        final String[] labels = new String[]{
                getString(R.string.ix_theme_light),
                getString(R.string.ix_theme_dark),
                getString(R.string.ix_theme_system)
        };
        final String[] subtitles = new String[]{
                getString(R.string.ix_theme_light_sub),
                getString(R.string.ix_theme_dark_sub),
                getString(R.string.ix_theme_system_sub)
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
                labels,
                subtitles,
                checkedIndex,
                index -> {
                    String chosen = modes[index];
                    tvAppearanceValue.setText(labels[index]);
                    ThemeManager.setThemeMode(requireContext(), chosen);
                    ActionMessage.showSuccess(this, getString(R.string.toast_appearance_set, labels[index]));
                }
        );
    }

    private void showAboutDialog() {
        ModernDialog.showInfoDialog(
                requireContext(),
                R.drawable.ic_msg_info,
                getString(R.string.dialog_about_title),
                getString(R.string.profile_menu_about_title),
                getString(R.string.dialog_about_msg),
                new String[]{
                        getString(R.string.app_name),
                        getString(R.string.ix_app_version, appVersion())
                },
                getString(R.string.common_ok),
                null,
                null,
                false
        );
    }

    private void handleClearCache() {
        if (cacheBytes <= 0) {
            ActionMessage.showInfo(this, getString(R.string.ix_cache_empty));
            return;
        }
        String size = android.text.format.Formatter.formatShortFileSize(requireContext(), cacheBytes);
        ModernDialog.showInfoDialog(
                requireContext(),
                R.drawable.ic_profile_map,
                getString(R.string.dialog_offline_storage_title),
                getString(R.string.profile_cache_title),
                getString(R.string.ix_cache_clear_msg, size),
                null,
                getString(R.string.profile_cache_clear),
                () -> {
                    android.content.Context app = requireContext().getApplicationContext();
                    CACHE_EXECUTOR.execute(() -> {
                        MapTileCache.clear(app);
                        if (tvCacheSize != null) {
                            tvCacheSize.post(() -> {
                                if (!isAdded()) return;
                                refreshCacheSize();
                                ActionMessage.showSuccess(this, getString(R.string.toast_cache_cleared));
                            });
                        }
                    });
                },
                getString(R.string.common_cancel),
                true
        );
    }

    private void handleSignOut() {
        if (!SessionManager.getInstance(requireContext()).isLoggedIn()) {
            Intent intent = new Intent(requireContext(), SignInActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            return;
        }
        ModernDialog.showInfoDialog(
                requireContext(),
                R.drawable.ic_profile_logout,
                getString(R.string.dialog_sign_out_title),
                getString(R.string.settings_sign_out),
                getString(R.string.dialog_sign_out_msg),
                null,
                getString(R.string.settings_sign_out),
                () -> new AuthRepository(requireContext()).logout(() -> {
                    if (!isAdded()) {
                        return;
                    }
                    Intent intent = new Intent(requireContext(), SignInActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    ActionMessage.putPendingInfo(
                            intent,
                            getString(R.string.auth_msg_signed_out_title),
                            getString(R.string.auth_msg_signed_out_traveller)
                    );
                    startActivity(intent);
                }),
                getString(R.string.common_cancel),
                true
        );
    }
}
