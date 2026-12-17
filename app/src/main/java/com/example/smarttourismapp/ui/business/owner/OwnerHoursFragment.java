package com.example.smarttourismapp.ui.business.owner;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.traveller.base.BaseDetailFragment;
import com.example.smarttourismapp.ui.traveller.base.Pickers;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.Json;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

/** Weekly opening hours: {@code GET|PUT /business/businesses/{id}/hours}. */
public class OwnerHoursFragment extends BaseDetailFragment {

    private static final String[] DAYS = {"monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday"};

    private final MaterialSwitch[] open = new MaterialSwitch[7];
    private final TextView[] from = new TextView[7];
    private final TextView[] to = new TextView[7];

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(R.string.owner_hours);
    }

    @Override
    protected boolean refreshable() {
        return false;
    }

    @Override
    protected void load() {
        setHeaderSubtitle(OwnerUi.businessName(this));
        build();
        setPrimary(getString(R.string.owner_save), v -> save());
        showLoading(true);
        JsonCall.enqueue(this, OwnerUi.api().hours(OwnerUi.businessId(this)), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                showLoading(false);
                for (JsonObject h : Json.list(JsonCall.data(body), "hours", "data")) {
                    int i = indexOf(Json.str(h, "day_of_week"));
                    if (i < 0) {
                        continue;
                    }
                    boolean closed = Json.bool(h, "is_closed");
                    open[i].setChecked(!closed);
                    setTime(from[i], Json.str(h, "open_time"));
                    setTime(to[i], Json.str(h, "close_time"));
                }
            }

            @Override
            public void onError(@NonNull String message) {
                showLoading(false);
                showMessage(message);
            }
        });
    }

    private void build() {
        Context c = requireContext();
        content.removeAllViews();
        content.addView(UiKit.caption(c, getString(R.string.owner_hours_hint)));
        String[] labels = getResources().getStringArray(R.array.owner_days);
        for (int i = 0; i < 7; i++) {
            LinearLayout card = UiKit.card(c);
            LinearLayout header = new LinearLayout(c);
            header.setOrientation(LinearLayout.HORIZONTAL);
            header.setGravity(android.view.Gravity.CENTER_VERTICAL);
            TextView day = UiKit.title(c, labels[i]);
            header.addView(day, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            MaterialSwitch sw = new MaterialSwitch(c);
            sw.setText(R.string.owner_open);
            header.addView(sw);
            card.addView(header);

            LinearLayout times = new LinearLayout(c);
            times.setOrientation(LinearLayout.HORIZONTAL);
            TextView f = UiKit.selector(c, "09:00");
            TextView t = UiKit.selector(c, "17:00");
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMarginEnd(UiKit.dp(c, 8));
            times.addView(f, lp);
            times.addView(t, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            card.addView(times);

            final int idx = i;
            f.setOnClickListener(v -> Pickers.pickTime(this, getString(R.string.owner_opens_at), f.getText().toString(), hm -> f.setText(hm)));
            t.setOnClickListener(v -> Pickers.pickTime(this, getString(R.string.owner_closes_at), t.getText().toString(), hm -> t.setText(hm)));
            sw.setOnCheckedChangeListener((b, checked) -> times.setVisibility(checked ? View.VISIBLE : View.GONE));
            sw.setChecked(idx < 6);
            times.setVisibility(sw.isChecked() ? View.VISIBLE : View.GONE);

            open[i] = sw;
            from[i] = f;
            to[i] = t;
            content.addView(card);
        }
    }

    private static int indexOf(@NonNull String day) {
        for (int i = 0; i < DAYS.length; i++) {
            if (DAYS[i].equalsIgnoreCase(day)) {
                return i;
            }
        }
        return -1;
    }

    private static void setTime(@NonNull TextView tv, @NonNull String raw) {
        if (raw.length() >= 5) {
            tv.setText(raw.substring(0, 5));
        }
    }

    private void save() {
        JsonArray hours = new JsonArray();
        for (int i = 0; i < 7; i++) {
            JsonObject h = new JsonObject();
            h.addProperty("day_of_week", DAYS[i]);
            boolean isOpen = open[i].isChecked();
            h.addProperty("is_closed", !isOpen);
            if (isOpen) {
                String f = from[i].getText().toString();
                String t = to[i].getText().toString();
                if (f.compareTo(t) >= 0) {
                    ActionMessage.showError(this, getString(R.string.owner_hours_invalid,
                            getResources().getStringArray(R.array.owner_days)[i]));
                    return;
                }
                h.addProperty("open_time", f);
                h.addProperty("close_time", t);
            }
            hours.add(h);
        }
        JsonObject body = new JsonObject();
        body.add("hours", hours);
        setBusy(true);
        JsonCall.enqueue(this, OwnerUi.api().updateHours(OwnerUi.businessId(this), body), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject res) {
                setBusy(false);
                ActionMessage.showSuccess(OwnerHoursFragment.this, JsonCall.message(res, getString(R.string.owner_saved)));
            }

            @Override
            public void onError(@NonNull String message) {
                setBusy(false);
                ActionMessage.showError(OwnerHoursFragment.this, message);
            }
        });
    }
}
