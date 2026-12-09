package com.example.smarttourismapp.ui.notifications;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.provider.Settings;
import android.widget.LinearLayout;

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

        LinearLayout prefs = UiKit.card(c);
        prefs.addView(UiKit.sectionTitle(c, getString(R.string.ix_pref_section)));
        for (int i = 0; i < KEYS.length; i++) {
            if (i > 0) {
                prefs.addView(UiKit.divider(c));
            }
            addSwitch(c, prefs, KEYS[i], LABELS[i], HINTS[i], Json.bool(settings, KEYS[i]));
        }
        content.addView(prefs);

        LinearLayout device = UiKit.card(c);
        device.addView(UiKit.sectionTitle(c, getString(R.string.ix_pref_device)));
        boolean allowed = TravelNotifier.hasSystemPermission(c);
        LinearLayout pills = UiKit.pillRow(c);
        UiKit.addPill(pills, getString(allowed ? R.string.ix_pref_device_on : R.string.ix_pref_device_off),
                allowed ? UiKit.Tone.SUCCESS : UiKit.Tone.WARNING);
        device.addView(pills);
        device.addView(UiKit.body(c, getString(R.string.ix_pref_device_hint)));
        if (!allowed) {
            MaterialButton enable = UiKit.button(c, getString(R.string.ix_pref_device_enable), true);
            enable.setOnClickListener(v -> requestSystemPermission());
            device.addView(enable);
        }
        content.addView(device);
    }

    private void addSwitch(Context c, LinearLayout parent, String key, int label, int hint, boolean checked) {
        MaterialSwitch sw = new MaterialSwitch(c);
        sw.setText(getString(label));
        sw.setTextSize(14f);
        sw.setChecked(checked);
        sw.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        parent.addView(sw);
        parent.addView(UiKit.caption(c, getString(hint)));
        sw.setOnCheckedChangeListener((button, isChecked) -> {
            if (!button.isPressed()) {
                return; // programmatic revert
            }
            save(sw, key, isChecked);
        });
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
