package com.example.smarttourismapp.ui.traveller;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.local.preferences.SessionManager;
import com.example.smarttourismapp.data.repository.AuthRepository;
import com.example.smarttourismapp.ui.auth.SignInActivity;
import com.example.smarttourismapp.ui.common.dialog.ModernDialog;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.utils.ProfilePreferences;
import com.example.smarttourismapp.utils.ThemeManager;
import com.google.android.material.materialswitch.MaterialSwitch;

public class TravellerSettingsFragment extends Fragment {

    private ProfilePreferences profilePrefs;
    private TextView tvAppearanceValue;

    public TravellerSettingsFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_traveller_settings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        profilePrefs = new ProfilePreferences(requireContext());

        ImageButton btnBack = view.findViewById(R.id.btnBack);
        MaterialSwitch switchPushNotif = view.findViewById(R.id.switchPushNotif);
        MaterialSwitch switchLocation = view.findViewById(R.id.switchLocation);
        MaterialSwitch switchAutoMaps = view.findViewById(R.id.switchAutoMaps);
        MaterialSwitch switchAppLock = view.findViewById(R.id.switchAppLock);
        View rowAppearance = view.findViewById(R.id.rowAppearance);
        tvAppearanceValue = view.findViewById(R.id.tvAppearanceValue);
        View rowChangePassword = view.findViewById(R.id.rowChangePassword);
        View cardSignOut = view.findViewById(R.id.cardSignOut);

        switchPushNotif.setChecked(profilePrefs.isPushNotifEnabled());
        switchLocation.setChecked(profilePrefs.isLocationServicesEnabled());
        switchAutoMaps.setChecked(profilePrefs.isAutoOfflineMapsEnabled());
        switchAppLock.setChecked(profilePrefs.isAppLockEnabled());
        if (tvAppearanceValue != null) {
            tvAppearanceValue.setText(profilePrefs.getAppearance());
        }

        btnBack.setOnClickListener(v -> {
            if (isAdded()) {
                requireActivity().getSupportFragmentManager().popBackStack();
            }
        });

        switchPushNotif.setOnCheckedChangeListener((buttonView, isChecked) -> {
            profilePrefs.setPushNotifEnabled(isChecked);
            ActionMessage.showInfo(this, getString(isChecked ? R.string.toast_push_notif_enabled : R.string.toast_push_notif_paused));
        });

        switchLocation.setOnCheckedChangeListener((buttonView, isChecked) -> {
            profilePrefs.setLocationServicesEnabled(isChecked);
            ActionMessage.showInfo(this, getString(isChecked ? R.string.toast_location_enabled : R.string.toast_location_disabled));
        });

        switchAutoMaps.setOnCheckedChangeListener((buttonView, isChecked) -> {
            profilePrefs.setAutoOfflineMapsEnabled(isChecked);
            ActionMessage.showInfo(this, getString(isChecked ? R.string.toast_auto_maps_on : R.string.toast_auto_maps_off));
        });

        switchAppLock.setOnCheckedChangeListener((buttonView, isChecked) -> {
            profilePrefs.setAppLockEnabled(isChecked);
            ActionMessage.showInfo(this, getString(isChecked ? R.string.toast_app_lock_enabled : R.string.toast_app_lock_disabled));
        });

        if (rowAppearance != null) {
            rowAppearance.setOnClickListener(v -> showAppearancePicker());
        }

        rowChangePassword.setOnClickListener(v -> handleChangePassword());

        cardSignOut.setOnClickListener(v -> {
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
        });
    }

    private void handleChangePassword() {
        if (!SessionManager.getInstance(requireContext()).isLoggedIn()) {
            ModernDialog.showInfoDialog(
                    requireContext(),
                    R.drawable.ic_profile_settings,
                    getString(R.string.dialog_account_security_title),
                    getString(R.string.settings_change_password_title),
                    "Please sign in to your account to change your password.",
                    null,
                    "Sign In",
                    () -> {
                        Intent intent = new Intent(requireContext(), SignInActivity.class);
                        startActivity(intent);
                    },
                    getString(R.string.common_cancel),
                    false
            );
            return;
        }
        ModernDialog.showChangePasswordSheet(requireContext(), (currentPassword, newPassword, confirmPassword) ->
                new AuthRepository(requireContext()).updatePassword(
                        currentPassword,
                        newPassword,
                        confirmPassword,
                        new AuthRepository.AuthCallback<>() {
                            @Override
                            public void onSuccess(String message) {
                                if (!isAdded()) return;
                                ActionMessage.showSuccess(TravellerSettingsFragment.this, message);
                            }

                            @Override
                            public void onError(String message) {
                                if (!isAdded()) return;
                                ActionMessage.showError(
                                        TravellerSettingsFragment.this,
                                        getString(R.string.settings_change_password_title),
                                        message
                                );
                            }
                        }
                )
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
                    if (tvAppearanceValue != null) {
                        tvAppearanceValue.setText(chosen);
                    }
                    ThemeManager.setThemeMode(requireContext(), chosen);
                    ActionMessage.showSuccess(this, getString(R.string.toast_appearance_set, chosen));
                }
        );
    }
}
