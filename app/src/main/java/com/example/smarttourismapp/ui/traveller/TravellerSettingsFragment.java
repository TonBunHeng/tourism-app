package com.example.smarttourismapp.ui.traveller;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.notifications.NotificationSettingsFragment;
import com.example.smarttourismapp.ui.notifications.TravelNotifier;
import com.example.smarttourismapp.ui.traveller.account.PasswordChange;
import com.example.smarttourismapp.ui.traveller.base.TravellerNav;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.AppLock;
import com.example.smarttourismapp.utils.ProfilePreferences;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.Map;

/**
 * Settings that change how the app behaves on this phone. Every row reflects real state:
 * notification and location rows show the system permission and lead to where it can be changed,
 * and app lock asks for the phone's own screen lock (see {@link AppLock}). The rows are rebuilt on
 * resume, so changes made in system settings show up when the user comes back.
 */
public class TravellerSettingsFragment extends Fragment {

    private static final String[] LOCATION_PERMISSIONS = {
            Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION};

    private LinearLayout content;
    private ProfilePreferences prefs;
    /** The value app lock will take once the user confirms their screen lock. */
    private boolean pendingLockValue;

    private final ActivityResultLauncher<String[]> locationRequest = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), this::onLocationResult);

    private final ActivityResultLauncher<Intent> lockConfirm = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (!isAdded()) {
                    return;
                }
                if (result.getResultCode() == android.app.Activity.RESULT_OK) {
                    AppLock.markUnlocked();
                    prefs.setAppLockEnabled(pendingLockValue);
                    ActionMessage.showInfo(this, getString(pendingLockValue
                            ? R.string.toast_app_lock_enabled : R.string.toast_app_lock_disabled));
                } else {
                    AppLock.setPrompting(false);
                }
                render();
            });

    public TravellerSettingsFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_traveller_settings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        prefs = new ProfilePreferences(requireContext());
        content = view.findViewById(R.id.settingsContent);
        view.findViewById(R.id.btnBack).setOnClickListener(v -> {
            if (isAdded()) {
                requireActivity().getSupportFragmentManager().popBackStack();
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        if (content == null || !isAdded()) {
            return;
        }
        Context c = requireContext();
        content.removeAllViews();

        content.addView(UiKit.groupLabel(c, getString(R.string.ix_settings_permissions), false));
        LinearLayout permissions = UiKit.groupCard(c);
        boolean notificationsOn = TravelNotifier.isEnabled(c) && TravelNotifier.hasSystemPermission(c);
        permissions.addView(statusRow(c, R.drawable.ic_bell, R.string.ix_settings_notifications,
                R.string.ix_settings_notifications_sub, notificationsOn,
                v -> TravellerNav.pushSignedIn(this, new NotificationSettingsFragment())));
        permissions.addView(UiKit.groupDivider(c));
        permissions.addView(statusRow(c, R.drawable.ic_location_pin, R.string.ix_settings_location,
                R.string.ix_settings_location_sub, hasLocation(c), v -> onLocationRow()));
        content.addView(permissions);

        content.addView(UiKit.groupLabel(c, getString(R.string.ix_settings_security), true));
        LinearLayout security = UiKit.groupCard(c);
        security.addView(appLockRow(c));
        security.addView(UiKit.groupDivider(c));
        LinearLayout password = UiKit.iconRow(c, R.drawable.ic_biz_lock, getString(R.string.ix_settings_change_password),
                getString(R.string.ix_settings_change_password_sub), false);
        password.addView(UiKit.chevron(c));
        UiKit.makeTappable(password, v -> PasswordChange.start(this));
        security.addView(password);
        content.addView(security);
    }

    /** Icon, title and hint, then an On/Off pill and a chevron: the row opens where it's changed. */
    private View statusRow(Context c, int icon, int title, int hint, boolean on, View.OnClickListener open) {
        LinearLayout row = UiKit.iconRow(c, icon, getString(title), getString(hint), false);
        TextView pill = UiKit.pill(c, getString(on ? R.string.ix_state_on : R.string.ix_state_off),
                on ? UiKit.Tone.SUCCESS : UiKit.Tone.NEUTRAL);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        plp.setMarginEnd(UiKit.dp(c, 8));
        row.addView(pill, plp);
        row.addView(UiKit.chevron(c));
        row.setContentDescription(getString(title) + ", " + pill.getText());
        UiKit.makeTappable(row, open);
        return row;
    }

    private View appLockRow(Context c) {
        boolean available = AppLock.isAvailable(c);
        boolean enabled = available && prefs.isAppLockEnabled();
        String hint = getString(available ? R.string.ix_settings_app_lock_sub : R.string.ix_settings_no_screen_lock);
        LinearLayout row = UiKit.iconRow(c, R.drawable.ic_profile_shield, getString(R.string.ix_settings_app_lock),
                hint, false);
        MaterialSwitch sw = new MaterialSwitch(c);
        sw.setChecked(enabled);
        // The switch only mirrors state; changes go through the screen-lock check first.
        sw.setClickable(false);
        sw.setFocusable(false);
        sw.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(sw);
        row.setContentDescription(getString(R.string.ix_settings_app_lock) + ", "
                + getString(enabled ? R.string.ix_state_on : R.string.ix_state_off));
        UiKit.makeTappable(row, v -> requestLockChange(!enabled));
        return row;
    }

    /** Turning app lock on or off both need the phone's screen lock, so no one else can change it. */
    private void requestLockChange(boolean value) {
        Context c = requireContext();
        Intent confirm = AppLock.isAvailable(c) ? AppLock.unlockIntent(c) : null;
        if (confirm == null) {
            ActionMessage.showInfo(this, getString(R.string.ix_settings_app_lock_unavailable));
            return;
        }
        pendingLockValue = value;
        AppLock.setPrompting(true);
        lockConfirm.launch(confirm);
    }

    private void onLocationRow() {
        if (hasLocation(requireContext())) {
            openAppSettings(); // turning it off happens in system settings
        } else {
            locationRequest.launch(LOCATION_PERMISSIONS);
        }
    }

    private void onLocationResult(Map<String, Boolean> result) {
        if (!isAdded()) {
            return;
        }
        if (!hasLocation(requireContext())
                && !shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION)
                && !shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION)) {
            // Android no longer shows the prompt once it was refused for good: send them to settings.
            openAppSettings();
        }
        render();
    }

    private static boolean hasLocation(Context c) {
        return ContextCompat.checkSelfPermission(c, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(c, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private void openAppSettings() {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", requireContext().getPackageName(), null));
        try {
            startActivity(intent);
        } catch (android.content.ActivityNotFoundException e) {
            ActionMessage.showInfo(this, getString(R.string.parity_no_app));
        }
    }
}
