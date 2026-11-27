package com.example.smarttourismapp.ui.traveller;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.ui.auth.SignInActivity;
import com.example.smarttourismapp.utils.ProfilePreferences;
import com.google.android.material.materialswitch.MaterialSwitch;

public class TravellerSettingsFragment extends Fragment {

    private ProfilePreferences profilePrefs;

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
        View rowChangePassword = view.findViewById(R.id.rowChangePassword);
        View cardSignOut = view.findViewById(R.id.cardSignOut);

        switchPushNotif.setChecked(profilePrefs.isPushNotifEnabled());
        switchLocation.setChecked(profilePrefs.isLocationServicesEnabled());
        switchAutoMaps.setChecked(profilePrefs.isAutoOfflineMapsEnabled());
        switchAppLock.setChecked(profilePrefs.isAppLockEnabled());

        btnBack.setOnClickListener(v -> {
            if (isAdded()) {
                requireActivity().getSupportFragmentManager().popBackStack();
            }
        });

        switchPushNotif.setOnCheckedChangeListener((buttonView, isChecked) -> {
            profilePrefs.setPushNotifEnabled(isChecked);
            showToast(isChecked ? "Push notifications enabled" : "Push notifications paused");
        });

        switchLocation.setOnCheckedChangeListener((buttonView, isChecked) -> {
            profilePrefs.setLocationServicesEnabled(isChecked);
            showToast(isChecked ? "Location services enabled" : "Location services disabled");
        });

        switchAutoMaps.setOnCheckedChangeListener((buttonView, isChecked) -> {
            profilePrefs.setAutoOfflineMapsEnabled(isChecked);
            showToast(isChecked ? "Auto-download offline maps on" : "Auto-download offline maps off");
        });

        switchAppLock.setOnCheckedChangeListener((buttonView, isChecked) -> {
            profilePrefs.setAppLockEnabled(isChecked);
            showToast(isChecked ? "App lock enabled" : "App lock disabled");
        });

        rowChangePassword.setOnClickListener(v ->
                new AlertDialog.Builder(requireContext())
                        .setTitle(R.string.settings_change_password_title)
                        .setMessage("A password reset link will be sent to " + profilePrefs.getEmail() + ".")
                        .setNegativeButton(R.string.saved_cancel_action, null)
                        .setPositiveButton("Send Link", (dialog, which) ->
                                showToast("Reset link sent to " + profilePrefs.getEmail()))
                        .show()
        );

        cardSignOut.setOnClickListener(v ->
                new AlertDialog.Builder(requireContext())
                        .setTitle(R.string.settings_sign_out)
                        .setMessage("Are you sure you want to sign out of your account?")
                        .setNegativeButton(R.string.saved_cancel_action, null)
                        .setPositiveButton(R.string.settings_sign_out, (dialog, which) -> {
                            Intent intent = new Intent(requireContext(), SignInActivity.class);
                            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                            startActivity(intent);
                        })
                        .show()
        );
    }

    private void showToast(String message) {
        if (getContext() != null) {
            Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
        }
    }
}
