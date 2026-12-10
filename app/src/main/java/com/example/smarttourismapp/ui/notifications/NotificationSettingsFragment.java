package com.example.smarttourismapp.ui.notifications;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.traveller.base.BaseDetailFragment;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.Json;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.gson.JsonObject;

/**
 * Notification preferences ({@code GET/PUT travel/notifications/settings}) plus the device side:
 * Android's notification permission for the alerts {@link TravelNotifier} posts.
 */
public class NotificationSettingsFragment extends BaseDetailFragment {

    /** Server keys, in display order, with their labels and descriptions. */
    private static final String[] KEYS = {"push_enabled", "events_enabled", "messages_enabled", "system_enabled", "promotions_enabled"};
    private static final int[] LABELS = {R.string.ix_pref_push, R.string.ix_pref_events, R.string.ix_pref_messages, R.string.ix_pref_system, R.string.ix_pref_promotions};
    private static final int[] HINTS = {R.string.ix_pref_push_hint, R.string.ix_pref_events_hint, R.string.ix_pref_messages_hint, R.string.ix_pref_system_hint, R.string.ix_pref_promotions_hint};
    private static final int[] ICONS = {R.drawable.ic_bell, R.drawable.ic_calendar, R.drawable.ic_chat_message_square, R.drawable.ic_biz_receipt, R.drawable.ic_percent_tag};

    private final ActivityResultLauncher<String> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (!isAdded()) {
                    return;
                }
                if (!granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                        && !shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
                    openSystemSettings(); // denied permanently: only system settings can change it
                    return;
                }
                load();
            });

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(R.string.ix_notif_settings_title);
    }

    @Override
    protected void load() {
        showLoading(true);
        JsonCall.enqueue(this, ApiClient.getTravelApi().getNotificationSettings(), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                showLoading(false);
                render(JsonCall.dataObject(body));
            }

            @Override
            public void onError(@NonNull String message) {
                showLoading(false);
                showMessage(message);
            }
        });
    }

    private void render(JsonObject settings) {
        Context c = requireContext();
        content.removeAllViews();
        TravelNotifier.setEnabled(c, Json.bool(settings, "push_enabled"));

        // Same look as Settings and Privacy & Security: a small label above each white card,
        // rows with an icon, a title over its description, and the control on the right.
        content.addView(UiKit.groupLabel(c, getString(R.string.ix_pref_section), false));
        LinearLayout prefs = UiKit.groupCard(c);
        for (int i = 0; i < KEYS.length; i++) {
            if (i > 0) {
                prefs.addView(UiKit.groupDivider(c));
            }
            prefs.addView(switchRow(c, KEYS[i], ICONS[i], LABELS[i], HINTS[i], Json.bool(settings, KEYS[i])));
        }
        content.addView(prefs);

        boolean allowed = TravelNotifier.hasSystemPermission(c);
        content.addView(UiKit.groupLabel(c, getString(R.string.ix_pref_device), true));
        LinearLayout device = UiKit.groupCard(c);
        LinearLayout deviceRow = UiKit.iconRow(c, R.drawable.ic_profile_phone, getString(R.string.ix_pref_device),
                getString(R.string.ix_pref_device_hint), false);
        TextView status = UiKit.pill(c, getString(allowed ? R.string.ix_pref_device_on : R.string.ix_pref_device_off),
                allowed ? UiKit.Tone.SUCCESS : UiKit.Tone.WARNING);
        deviceRow.addView(status);
        device.addView(deviceRow);
        if (!allowed) {
            MaterialButton enable = UiKit.button(c, getString(R.string.ix_pref_device_enable), true);
            enable.setOnClickListener(v -> requestSystemPermission());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, UiKit.dp(c, 48));
            int m = UiKit.dp(c, 16);
            lp.setMargins(m, 0, m, m);
            device.addView(enable, lp);
        }
        content.addView(device);
    }

    private View switchRow(Context c, String key, int icon, int label, int hint, boolean checked) {
        LinearLayout row = UiKit.iconRow(c, icon, getString(label), getString(hint), false);
        MaterialSwitch sw = new MaterialSwitch(c);
        sw.setChecked(checked);
        sw.setContentDescription(getString(label));
        row.addView(sw);
        // The whole row toggles, not just the small switch.
        UiKit.makeTappable(row, v -> {
            if (sw.isEnabled()) {
                sw.setChecked(!sw.isChecked());
                save(sw, key, sw.isChecked());
            }
        });
        sw.setOnCheckedChangeListener((button, isChecked) -> {
            if (!button.isPressed()) {
                return; // row tap or programmatic revert
            }
            save(sw, key, isChecked);
        });
        return row;
    }

    /** Sends only the changed key; reverts the switch if the server refuses. */
    private void save(MaterialSwitch sw, String key, boolean value) {
        sw.setEnabled(false);
        JsonObject body = new JsonObject();
        body.addProperty(key, value);
        JsonCall.enqueue(this, ApiClient.getTravelApi().updateNotificationSettings(body), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject response) {
                sw.setEnabled(true);
                JsonObject saved = JsonCall.dataObject(response);
                TravelNotifier.setEnabled(requireContext(), Json.bool(saved, "push_enabled"));
                if ("push_enabled".equals(key) && value && !TravelNotifier.hasSystemPermission(requireContext())) {
                    requestSystemPermission();
                }
            }

            @Override
            public void onError(@NonNull String message) {
                sw.setEnabled(true);
                sw.setChecked(!value);
                ActionMessage.showError(NotificationSettingsFragment.this, message);
            }
        });
    }

    private void requestSystemPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && androidx.core.content.ContextCompat.checkSelfPermission(requireContext(),
                Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            return;
        }
        // Granted but switched off for the app, or Android 12 and older: system settings.
        openSystemSettings();
    }

    private void openSystemSettings() {
        String pkg = requireContext().getPackageName();
        Intent intent = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O
                ? new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, pkg)
                : new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:" + pkg));
        try {
            startActivity(intent);
        } catch (android.content.ActivityNotFoundException e) {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    android.net.Uri.parse("package:" + pkg)));
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (content != null && content.getChildCount() > 0) {
            load(); // permission may have changed in system settings
        }
    }
}
