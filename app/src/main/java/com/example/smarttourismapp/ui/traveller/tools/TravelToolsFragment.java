package com.example.smarttourismapp.ui.traveller.tools;

import android.content.Context;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.data.remote.response.SyncPulseResponse;
import com.example.smarttourismapp.ui.traveller.base.BaseDetailFragment;
import com.example.smarttourismapp.ui.traveller.base.JsonViews;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.Json;
import com.example.smarttourismapp.utils.KeyboardUtils;
import com.google.android.material.button.MaterialButton;
import com.google.gson.JsonObject;

import java.text.DateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Travel utilities on one page: emergency & support contacts ({@code travel/settings}), weather
 * ({@code travel/weather}), exchange rate ({@code travel/currency}), transport options
 * ({@code travel/transport}), festivals from the AI events index ({@code travel/ai/events}) and
 * service status ({@code travel/ai/status}, {@code travel/sync/pulse}). Every card loads on its
 * own, so one failing source never blanks the page.
 */
public class TravelToolsFragment extends BaseDetailFragment {

    private EditText weatherProvince;
    private EditText transportFrom;
    private EditText transportTo;
    private EditText transportTravelers;
    private EditText eventsProvince;

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(R.string.ix_tools_title);
    }

    @Override
    protected void load() {
        Context c = requireContext();
        setHeaderSubtitle(getString(R.string.ix_tools_subtitle));
        content.removeAllViews();
        showLoading(false);

        LinearLayout settings = section(c, R.string.ix_tools_emergency);
        loadSettings(settings);

        weatherProvince = UiKit.input(c, getString(R.string.ix_ai_province_hint), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        weatherProvince.setText(getString(R.string.ix_default_city));
        LinearLayout weather = section(c, R.string.ix_tools_weather);
        LinearLayout weatherResult = resultHolder(c);
        weather.addView(weatherProvince);
        weather.addView(runButton(c, R.string.ix_tools_check, () -> {
            String province = text(weatherProvince);
            if (province.isEmpty()) {
                weatherProvince.setError(getString(R.string.parity_error_required));
                return;
            }
            fetch(weatherResult, ApiClient.getTravelApi().getWeather(province, 3));
        }));
        weather.addView(weatherResult);
        fetch(weatherResult, ApiClient.getTravelApi().getWeather(text(weatherProvince), 3));

        LinearLayout currency = section(c, R.string.ix_tools_currency);
        LinearLayout currencyResult = resultHolder(c);
        currency.addView(currencyResult);
        fetch(currencyResult, ApiClient.getTravelApi().getCurrencyRate());

        transportFrom = UiKit.input(c, getString(R.string.ix_tools_from), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        transportTo = UiKit.input(c, getString(R.string.ix_tools_to), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        transportTravelers = UiKit.input(c, getString(R.string.ix_tools_travelers), InputType.TYPE_CLASS_NUMBER);
        transportFrom.setText(getString(R.string.ix_default_origin));
        transportTo.setText(getString(R.string.ix_default_city));
        transportTravelers.setText("2");
        LinearLayout transport = section(c, R.string.ix_tools_transport);
        LinearLayout transportResult = resultHolder(c);
        transport.addView(UiKit.label(c, getString(R.string.ix_tools_from)));
        transport.addView(transportFrom);
        transport.addView(UiKit.label(c, getString(R.string.ix_tools_to)));
        transport.addView(transportTo);
        transport.addView(UiKit.label(c, getString(R.string.ix_tools_travelers)));
        transport.addView(transportTravelers);
        transport.addView(runButton(c, R.string.ix_tools_find_transport, () -> {
            String from = text(transportFrom);
            String to = text(transportTo);
            int travelers = parseInt(text(transportTravelers), 0);
            if (from.isEmpty()) {
                transportFrom.setError(getString(R.string.parity_error_required));
                return;
            }
            if (to.isEmpty()) {
                transportTo.setError(getString(R.string.parity_error_required));
                return;
            }
            if (travelers < 1 || travelers > 50) {
                transportTravelers.setError(getString(R.string.ix_ai_range_error, 1, 50));
                return;
            }
            fetch(transportResult, ApiClient.getTravelApi().getTransport(from, to, travelers));
        }));
        transport.addView(transportResult);

        eventsProvince = UiKit.input(c, getString(R.string.ix_ai_province_hint), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        LinearLayout events = section(c, R.string.ix_tools_events);
        LinearLayout eventsResult = resultHolder(c);
        events.addView(UiKit.caption(c, getString(R.string.ix_tools_events_hint)));
        events.addView(eventsProvince);
        events.addView(runButton(c, R.string.ix_tools_check, () -> fetch(eventsResult,
                ApiClient.getTravelApi().getAiEvents(eventsQuery()))));
        events.addView(eventsResult);
        fetch(eventsResult, ApiClient.getTravelApi().getAiEvents(eventsQuery()));

        LinearLayout status = section(c, R.string.ix_tools_status);
        LinearLayout statusResult = resultHolder(c);
        status.addView(statusResult);
        LinearLayout pulseResult = resultHolder(c);
        status.addView(pulseResult);
        fetch(statusResult, ApiClient.getTravelApi().getAiStatus());
        loadPulse(pulseResult);
    }

    private Map<String, String> eventsQuery() {
        Map<String, String> q = new HashMap<>();
        String province = text(eventsProvince);
        if (!province.isEmpty()) {
            q.put("province", province);
        }
        return q;
    }

    private LinearLayout section(Context c, int title) {
        LinearLayout card = UiKit.card(c);
        card.addView(UiKit.sectionTitle(c, getString(title)));
        content.addView(card);
        return card;
    }

    private LinearLayout resultHolder(Context c) {
        LinearLayout holder = new LinearLayout(c);
        holder.setOrientation(LinearLayout.VERTICAL);
        return holder;
    }

    private MaterialButton runButton(Context c, int label, Runnable action) {
        MaterialButton b = UiKit.button(c, getString(label), false);
        b.setOnClickListener(v -> {
            KeyboardUtils.hideKeyboard(v);
            action.run();
        });
        return b;
    }

    /** Loads one utility endpoint into {@code holder}, showing loading, empty and error states. */
    private void fetch(LinearLayout holder, Call<JsonObject> call) {
        Context c = requireContext();
        holder.removeAllViews();
        holder.addView(UiKit.caption(c, getString(R.string.rv_loading)));
        JsonCall.enqueue(this, call, new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                holder.removeAllViews();
                JsonViews.render(holder, JsonCall.data(body));
                if (holder.getChildCount() == 0) {
                    holder.addView(UiKit.body(c, getString(R.string.ix_ai_no_result)));
                }
            }

            @Override
            public void onError(@NonNull String message) {
                holder.removeAllViews();
                TextView err = UiKit.body(c, message);
                err.setTextColor(androidx.core.content.ContextCompat.getColor(c, R.color.app_danger));
                holder.addView(err);
            }
        });
    }

    /** Emergency numbers (tap to call), support contacts, legal links and maintenance notice. */
    private void loadSettings(LinearLayout card) {
        Context c = requireContext();
        TextView loading = UiKit.caption(c, getString(R.string.rv_loading));
        card.addView(loading);
        JsonCall.enqueue(this, ApiClient.getTravelApi().getPublicSettings(), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                card.removeView(loading);
                JsonObject s = JsonCall.dataObject(body);
                if (Json.bool(s, "maintenance_mode")) {
                    LinearLayout pills = UiKit.pillRow(c);
                    UiKit.addPill(pills, getString(R.string.ix_tools_maintenance), UiKit.Tone.WARNING);
                    card.addView(pills);
                    card.addView(UiKit.body(c, Json.str(s, "maintenance_message")));
                }
                JsonObject emergency = Json.obj(s, "emergency_contacts");
                callRow(card, R.string.ix_tools_police, Json.str(emergency, "police"));
                callRow(card, R.string.ix_tools_tourist_police, Json.str(emergency, "tourist_police"));
                callRow(card, R.string.ix_tools_ambulance, Json.str(emergency, "ambulance"));
                callRow(card, R.string.ix_tools_fire, Json.str(emergency, "fire"));
                card.addView(UiKit.divider(c));
                card.addView(UiKit.text(c, Json.str(s, "organization_name", "app_name"), 13.5f, R.color.traveller_text_dark, true));
                callRow(card, R.string.common_label_phone, Json.str(s, "support_phone"));
                linkRow(card, R.string.common_label_email, Json.str(s, "support_email"), "mailto:" + Json.str(s, "support_email"));
                JsonObject legal = Json.obj(s, "legal");
                linkRow(card, R.string.ix_tools_terms, Json.str(legal, "terms_url"), Json.str(legal, "terms_url"));
                linkRow(card, R.string.ix_tools_privacy, Json.str(legal, "privacy_url"), Json.str(legal, "privacy_url"));
                UiKit.addInfo(card, getString(R.string.ix_tools_version), Json.str(s, "app_version"));
            }

            @Override
            public void onError(@NonNull String message) {
                card.removeView(loading);
                card.addView(UiKit.body(c, message));
            }
        });
    }

    private void callRow(LinearLayout card, int label, @Nullable String number) {
        if (number == null || number.isEmpty()) {
            return;
        }
        linkRow(card, label, number, "tel:" + number.replaceAll("[^0-9+]", ""));
    }

    private void linkRow(LinearLayout card, int label, @Nullable String value, String uri) {
        if (value == null || value.isEmpty()) {
            return;
        }
        LinearLayout row = UiKit.infoRow(requireContext(), getString(label), value);
        row.setContentDescription(getString(label) + " " + value);
        row.setOnClickListener(v -> openUri(uri));
        card.addView(row);
    }

    private void openUri(String uri) {
        try {
            startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(uri)));
        } catch (android.content.ActivityNotFoundException e) {
            com.example.smarttourismapp.ui.common.message.ActionMessage.showInfo(this, getString(R.string.parity_no_app));
        }
    }

    /** Last time the server's directory data changed, from {@code travel/sync/pulse}. */
    private void loadPulse(LinearLayout holder) {
        ApiClient.getApiService().getTravelSyncPulse().enqueue(new Callback<SyncPulseResponse>() {
            @Override
            public void onResponse(@NonNull Call<SyncPulseResponse> call, @NonNull Response<SyncPulseResponse> response) {
                if (!isAdded() || response.body() == null) {
                    return;
                }
                long ts = response.body().getTimestamp();
                if (ts > 0) {
                    long millis = ts < 100_000_000_000L ? ts * 1000L : ts;
                    holder.addView(UiKit.infoRow(requireContext(), getString(R.string.ix_tools_server_time),
                            DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(new Date(millis))));
                }
            }

            @Override
            public void onFailure(@NonNull Call<SyncPulseResponse> call, @NonNull Throwable t) {
                if (isAdded()) {
                    holder.addView(UiKit.caption(requireContext(), getString(R.string.parity_error_network)));
                }
            }
        });
    }

    private static String text(EditText e) {
        return e.getText().toString().trim();
    }

    private static int parseInt(String s, int fallback) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
