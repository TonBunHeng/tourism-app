package com.example.smarttourismapp.ui.traveller.tools;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.text.InputType;
import android.text.TextUtils;
import android.text.format.DateUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.traveller.base.BaseDetailFragment;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.Json;
import com.example.smarttourismapp.utils.KeyboardUtils;
import com.google.android.material.button.MaterialButton;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import retrofit2.Call;

/**
 * Travel utilities on one page: emergency & support contacts ({@code travel/settings}), weather
 * ({@code travel/weather}), exchange rate ({@code travel/currency}), transport options
 * ({@code travel/transport}) and festivals from the AI events index ({@code travel/ai/events}).
 * {@code travel/ai/status} only raises a quiet notice when the live travel service is offline.
 * Every card loads on its own, so one failing source never blanks the page, and failures show a
 * plain message with a retry instead of the server's error text.
 */
public class TravelToolsFragment extends BaseDetailFragment {

    private static final Pattern DAY_N = Pattern.compile("(?i)day\\s*(\\d+)");

    private LinearLayout notices;
    private EditText weatherProvince;
    private EditText transportFrom;
    private EditText transportTo;
    private EditText transportTravelers;
    private EditText eventsProvince;

    /** Draws a successful payload into its card. */
    private interface Renderer {
        void render(@NonNull LinearLayout holder, @NonNull JsonElement data);
    }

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

        notices = new LinearLayout(c);
        notices.setOrientation(LinearLayout.VERTICAL);
        content.addView(notices);

        // Emergency numbers first: the one thing a traveller may need in a hurry.
        content.addView(UiKit.groupLabel(c, getString(R.string.ix_tools_emergency), false));
        LinearLayout emergency = UiKit.groupCard(c);
        content.addView(emergency);

        buildWeather(c);
        buildCurrency(c);
        buildTransport(c);
        buildEvents(c);

        // Support links last, filled from the same settings call as the emergency card.
        TextView supportLabel = UiKit.groupLabel(c, getString(R.string.ix_tools_support), true);
        LinearLayout support = UiKit.groupCard(c);
        TextView organisation = UiKit.caption(c, null);
        ((LinearLayout.LayoutParams) organisation.getLayoutParams()).topMargin = UiKit.dp(c, 8);
        organisation.setPadding(UiKit.dp(c, 4), 0, UiKit.dp(c, 4), 0);
        supportLabel.setVisibility(View.GONE);
        support.setVisibility(View.GONE);
        organisation.setVisibility(View.GONE);
        content.addView(supportLabel);
        content.addView(support);
        content.addView(organisation);

        loadSettings(emergency, supportLabel, support, organisation);
        loadServiceStatus();
    }

    // ------------------------------------------------------------------ sections

    private void buildWeather(Context c) {
        content.addView(UiKit.groupLabel(c, getString(R.string.ix_tools_weather), true));
        LinearLayout card = paddedCard(c);
        weatherProvince = UiKit.input(c, getString(R.string.ix_ai_province_hint),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        weatherProvince.setText(getString(R.string.ix_default_city));
        LinearLayout result = holder(c, 16);
        Runnable check = () -> {
            String province = text(weatherProvince);
            if (province.isEmpty()) {
                weatherProvince.setError(getString(R.string.parity_error_required));
                return;
            }
            fetch(result, ApiClient.getTravelApi().getWeather(province, 3), this::renderWeather,
                    R.string.ix_tools_unavailable);
        };
        card.addView(searchRow(c, weatherProvince, check));
        card.addView(result);
        content.addView(card);
        check.run();
    }

    private void buildCurrency(Context c) {
        content.addView(UiKit.groupLabel(c, getString(R.string.ix_tools_currency), true));
        LinearLayout card = paddedCard(c);
        LinearLayout result = holder(c, 0);
        card.addView(result);
        content.addView(card);
        fetch(result, ApiClient.getTravelApi().getCurrencyRate(), this::renderCurrency, R.string.ix_tools_unavailable);
    }

    private void buildTransport(Context c) {
        content.addView(UiKit.groupLabel(c, getString(R.string.ix_tools_transport), true));
        LinearLayout card = paddedCard(c);
        int type = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS;
        transportFrom = UiKit.input(c, getString(R.string.ix_tools_from), type);
        transportTo = UiKit.input(c, getString(R.string.ix_tools_to), type);
        transportTravelers = UiKit.input(c, getString(R.string.ix_tools_travelers), InputType.TYPE_CLASS_NUMBER);
        transportFrom.setText(getString(R.string.ix_default_origin));
        transportTo.setText(getString(R.string.ix_default_city));
        transportTravelers.setText("2");

        LinearLayout places = new LinearLayout(c);
        places.setOrientation(LinearLayout.HORIZONTAL);
        places.addView(field(c, R.string.ix_tools_from, transportFrom, false), weighted(1f, 0));
        places.addView(field(c, R.string.ix_tools_to, transportTo, false), weighted(1f, UiKit.dp(c, 10)));
        card.addView(places);

        LinearLayout result = holder(c, 6);
        MaterialButton find = UiKit.button(c, getString(R.string.ix_tools_find_transport), true);
        find.setOnClickListener(v -> {
            KeyboardUtils.hideKeyboard(v);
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
            fetch(result, ApiClient.getTravelApi().getTransport(from, to, travelers), this::renderTransport,
                    R.string.ix_tools_unavailable);
        });

        LinearLayout bottom = new LinearLayout(c);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        bottom.setGravity(Gravity.BOTTOM);
        bottom.addView(field(c, R.string.ix_tools_travelers, transportTravelers, true), weighted(0.8f, 0));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, UiKit.dp(c, 48), 1.4f);
        blp.setMarginStart(UiKit.dp(c, 10));
        bottom.addView(find, blp);
        card.addView(bottom);
        card.addView(result);
        content.addView(card);
    }

    private void buildEvents(Context c) {
        content.addView(UiKit.groupLabel(c, getString(R.string.ix_tools_events), true));
        LinearLayout card = paddedCard(c);
        TextView hint = UiKit.caption(c, getString(R.string.ix_tools_events_hint));
        ((LinearLayout.LayoutParams) hint.getLayoutParams()).bottomMargin = UiKit.dp(c, 10);
        card.addView(hint);
        eventsProvince = UiKit.input(c, getString(R.string.ix_ai_province_hint),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        LinearLayout result = holder(c, 14);
        Runnable check = () -> fetch(result, ApiClient.getTravelApi().getAiEvents(eventsQuery()),
                this::renderEvents, R.string.ix_tools_events_unavailable);
        card.addView(searchRow(c, eventsProvince, check));
        card.addView(result);
        content.addView(card);
        check.run();
    }

    private Map<String, String> eventsQuery() {
        Map<String, String> q = new HashMap<>();
        String province = text(eventsProvince);
        if (!province.isEmpty()) {
            q.put("province", province);
        }
        return q;
    }

    // ------------------------------------------------------------------ renderers

    private void renderWeather(@NonNull LinearLayout holder, @NonNull JsonElement data) {
        Context c = holder.getContext();
        JsonObject w = Json.obj(data);

        LinearLayout hero = new LinearLayout(c);
        hero.setOrientation(LinearLayout.HORIZONTAL);
        hero.setGravity(Gravity.CENTER_VERTICAL);
        hero.addView(UiKit.iconCircle(c, R.drawable.ic_profile_sun, 48, false));
        if (Json.has(w, "temperature_c")) {
            TextView temp = UiKit.text(c, Math.round(Json.num(w, "temperature_c")) + "°", 36f,
                    R.color.traveller_text_dark, true);
            temp.setIncludeFontPadding(false);
            LinearLayout.LayoutParams tlp = wrap();
            tlp.setMarginStart(UiKit.dp(c, 14));
            hero.addView(temp, tlp);
        }
        LinearLayout texts = new LinearLayout(c);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(UiKit.text(c, Json.str(w, "condition"), 16f, R.color.traveller_text_dark, true));
        StringBuilder meta = new StringBuilder(Json.str(w, "province"));
        if (Json.has(w, "humidity_pct")) {
            if (meta.length() > 0) {
                meta.append(" · ");
            }
            meta.append(getString(R.string.ix_tools_humidity, (int) Math.round(Json.num(w, "humidity_pct"))));
        }
        if (meta.length() > 0) {
            TextView m = UiKit.text(c, meta, 12.5f, R.color.traveller_text_hint, false);
            m.setPadding(0, UiKit.dp(c, 2), 0, 0);
            texts.addView(m);
        }
        LinearLayout.LayoutParams xlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        xlp.setMarginStart(UiKit.dp(c, 14));
        hero.addView(texts, xlp);
        holder.addView(hero);

        String advisory = Json.str(w, "advisory");
        if (!advisory.isEmpty()) {
            View box = notice(c, R.drawable.ic_msg_info, advisory, false);
            ((LinearLayout.LayoutParams) box.getLayoutParams()).topMargin = UiKit.dp(c, 14);
            holder.addView(box);
        }

        List<JsonObject> days = Json.list(w.get("forecast"));
        if (!days.isEmpty()) {
            TextView label = UiKit.text(c, getString(R.string.ix_tools_forecast), 12.5f, R.color.traveller_text_dark, true);
            label.setPadding(0, UiKit.dp(c, 16), 0, UiKit.dp(c, 8));
            holder.addView(label);
            LinearLayout row = new LinearLayout(c);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int i = 0; i < days.size(); i++) {
                row.addView(forecastTile(c, days.get(i)), weighted(1f, i == 0 ? 0 : UiKit.dp(c, 8)));
            }
            holder.addView(row);
        }
    }

    private View forecastTile(Context c, JsonObject day) {
        LinearLayout tile = new LinearLayout(c);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER_HORIZONTAL);
        tile.setBackground(UiKit.rounded(c, R.color.app_surface_subtle, 14));
        int pad = UiKit.dp(c, 10);
        tile.setPadding(pad, UiKit.dp(c, 12), pad, UiKit.dp(c, 12));
        TextView name = UiKit.text(c, dayLabel(Json.str(day, "day")), 12f, R.color.traveller_text_hint, true);
        name.setGravity(Gravity.CENTER_HORIZONTAL);
        tile.addView(name);
        TextView temp = UiKit.text(c, Json.str(day, "temp").replace("°C", "°"), 14f, R.color.traveller_text_dark, true);
        temp.setPadding(0, UiKit.dp(c, 6), 0, UiKit.dp(c, 4));
        temp.setGravity(Gravity.CENTER_HORIZONTAL);
        tile.addView(temp);
        TextView cond = UiKit.text(c, Json.str(day, "condition"), 11.5f, R.color.traveller_text_muted, false);
        cond.setGravity(Gravity.CENTER_HORIZONTAL);
        cond.setMaxLines(2);
        cond.setEllipsize(TextUtils.TruncateAt.END);
        tile.addView(cond);
        return tile;
    }

    private void renderCurrency(@NonNull LinearLayout holder, @NonNull JsonElement data) {
        Context c = holder.getContext();
        JsonObject r = Json.obj(data);
        double rate = Json.num(r, "rate");
        if (rate <= 0) {
            holder.addView(UiKit.body(c, getString(R.string.ix_tools_unavailable)));
            return;
        }
        String base = Json.str(r, "base_currency");
        String target = Json.str(r, "target_currency");
        if (base.isEmpty()) {
            base = "USD";
        }
        if (target.isEmpty()) {
            target = "KHR";
        }

        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(UiKit.iconCircle(c, R.drawable.ic_biz_wallet, 48, false));
        LinearLayout texts = new LinearLayout(c);
        texts.setOrientation(LinearLayout.VERTICAL);
        if ("USD".equalsIgnoreCase(base) && "KHR".equalsIgnoreCase(target)) {
            texts.addView(UiKit.text(c, getString(R.string.ix_tools_rate_title), 12.5f, R.color.traveller_text_hint, true));
        }
        TextView main = UiKit.text(c, Json.money(1, base) + " = " + Json.money(rate, target), 22f,
                R.color.traveller_text_dark, true);
        main.setPadding(0, UiKit.dp(c, 2), 0, 0);
        texts.addView(main);
        double inverse = Json.num(r, "inverse_rate");
        if (inverse <= 0) {
            inverse = 1d / rate;
        }
        double sample = 10_000;
        double converted = Math.round(sample * inverse * 100d) / 100d;
        TextView sub = UiKit.text(c, getString(R.string.ix_tools_rate_inverse, Json.money(sample, target),
                Json.money(converted, base)), 13f, R.color.traveller_text_muted, false);
        sub.setPadding(0, UiKit.dp(c, 2), 0, 0);
        texts.addView(sub);
        LinearLayout.LayoutParams xlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        xlp.setMarginStart(UiKit.dp(c, 14));
        row.addView(texts, xlp);
        holder.addView(row);

        StringBuilder footer = new StringBuilder(Json.str(r, "source"));
        String updated = formatTimestamp(c, Json.str(r, "last_updated"));
        if (!updated.isEmpty()) {
            if (footer.length() > 0) {
                footer.append(" · ");
            }
            footer.append(getString(R.string.ix_tools_rate_updated, updated));
        }
        if (footer.length() > 0) {
            View line = new View(c);
            line.setBackgroundColor(ContextCompat.getColor(c, R.color.app_divider));
            LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, UiKit.dp(c, 1));
            llp.topMargin = UiKit.dp(c, 14);
            holder.addView(line, llp);
            TextView f = UiKit.caption(c, footer);
            ((LinearLayout.LayoutParams) f.getLayoutParams()).topMargin = UiKit.dp(c, 10);
            holder.addView(f);
        }
    }

    private void renderTransport(@NonNull LinearLayout holder, @NonNull JsonElement data) {
        Context c = holder.getContext();
        JsonObject t = Json.obj(data);
        List<JsonObject> options = Json.list(t.get("options"));
        if (options.isEmpty()) {
            holder.addView(UiKit.body(c, getString(R.string.ix_ai_no_result)));
            return;
        }
        String origin = Json.str(t, "origin");
        String destination = Json.str(t, "destination");
        if (!origin.isEmpty() && !destination.isEmpty()) {
            StringBuilder head = new StringBuilder(getString(R.string.ix_tools_route_title, origin, destination));
            int travelers = Json.integer(t, "travelers");
            if (travelers > 0) {
                head.append(" · ").append(getString(R.string.ix_tools_route_people, travelers));
            }
            TextView h = UiKit.text(c, head, 13f, R.color.traveller_text_dark, true);
            h.setPadding(0, UiKit.dp(c, 12), 0, UiKit.dp(c, 2));
            holder.addView(h);
        }
        for (JsonObject option : options) {
            String mode = Json.str(option, "mode");
            LinearLayout tile = new LinearLayout(c);
            tile.setOrientation(LinearLayout.HORIZONTAL);
            tile.setBackground(UiKit.rounded(c, R.color.app_surface_subtle, 14));
            int pad = UiKit.dp(c, 12);
            tile.setPadding(pad, pad, pad, pad);
            tile.addView(UiKit.iconCircle(c, modeIcon(mode), 36, false));
            LinearLayout texts = new LinearLayout(c);
            texts.setOrientation(LinearLayout.VERTICAL);
            texts.addView(UiKit.text(c, mode, 14f, R.color.traveller_text_dark, true));
            String suitable = Json.str(option, "suitable_for");
            if (!suitable.isEmpty()) {
                TextView s = UiKit.text(c, suitable, 12f, R.color.traveller_text_hint, false);
                s.setPadding(0, UiKit.dp(c, 2), 0, 0);
                texts.addView(s);
            }
            String price = Json.str(option, "estimated_price");
            if (!price.isEmpty()) {
                TextView p = UiKit.text(c, price, 13.5f, R.color.traveller_navy, true);
                p.setPadding(0, UiKit.dp(c, 6), 0, 0);
                texts.addView(p);
            }
            LinearLayout.LayoutParams xlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            xlp.setMarginStart(UiKit.dp(c, 12));
            tile.addView(texts, xlp);
            LinearLayout.LayoutParams lp = matchWrap();
            lp.topMargin = UiKit.dp(c, 8);
            holder.addView(tile, lp);
        }
    }

    private void renderEvents(@NonNull LinearLayout holder, @NonNull JsonElement data) {
        Context c = holder.getContext();
        List<JsonObject> events = Json.list(data, "events", "data", "items");
        if (events.isEmpty()) {
            holder.addView(UiKit.body(c, getString(R.string.ix_tools_events_empty)));
            return;
        }
        boolean khmer = "km".equals(getResources().getConfiguration().locale.getLanguage());
        for (int i = 0; i < events.size(); i++) {
            JsonObject e = events.get(i);
            if (i > 0) {
                View line = new View(c);
                line.setBackgroundColor(ContextCompat.getColor(c, R.color.app_divider));
                LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, UiKit.dp(c, 1));
                llp.setMarginStart(UiKit.dp(c, 50));
                llp.topMargin = UiKit.dp(c, 12);
                llp.bottomMargin = UiKit.dp(c, 12);
                holder.addView(line, llp);
            }
            LinearLayout row = new LinearLayout(c);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.addView(UiKit.iconCircle(c, R.drawable.ic_calendar, 36, false));
            LinearLayout texts = new LinearLayout(c);
            texts.setOrientation(LinearLayout.VERTICAL);
            String name = khmer ? Json.str(e, "name_km", "name", "title") : Json.str(e, "name", "title", "name_km");
            texts.addView(UiKit.text(c, name, 14f, R.color.traveller_text_dark, true));
            StringBuilder meta = new StringBuilder(Json.str(e, "typical_period", "date", "month"));
            String where = Json.str(e, "location", "province");
            if (!where.isEmpty()) {
                if (meta.length() > 0) {
                    meta.append(" · ");
                }
                meta.append(where);
            }
            if (meta.length() > 0) {
                TextView m = UiKit.text(c, meta, 12f, R.color.traveller_navy, true);
                m.setPadding(0, UiKit.dp(c, 3), 0, 0);
                texts.addView(m);
            }
            String description = Json.str(e, "description", "summary");
            if (!description.isEmpty()) {
                TextView d = UiKit.text(c, description, 12.5f, R.color.traveller_text_muted, false);
                d.setPadding(0, UiKit.dp(c, 4), 0, 0);
                d.setLineSpacing(UiKit.dp(c, 2), 1f);
                d.setMaxLines(3);
                d.setEllipsize(TextUtils.TruncateAt.END);
                texts.addView(d);
            }
            LinearLayout.LayoutParams xlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            xlp.setMarginStart(UiKit.dp(c, 14));
            row.addView(texts, xlp);
            holder.addView(row);
        }
    }

    // ------------------------------------------------------------------ settings & status

    /** Emergency numbers (tap to call), support contacts, legal links and the maintenance notice. */
    private void loadSettings(LinearLayout emergency, TextView supportLabel, LinearLayout support, TextView organisation) {
        Context c = requireContext();
        emergency.removeAllViews();
        emergency.addView(rowMessage(c, getString(R.string.rv_loading), null));
        JsonCall.enqueue(this, ApiClient.getTravelApi().getPublicSettings(), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                emergency.removeAllViews();
                JsonObject s = JsonCall.dataObject(body);
                if (Json.bool(s, "maintenance_mode")) {
                    String message = Json.str(s, "maintenance_message");
                    notices.addView(notice(c, R.drawable.ic_msg_warning,
                            message.isEmpty() ? getString(R.string.ix_tools_maintenance) : message, true));
                }

                JsonObject contacts = Json.obj(s, "emergency_contacts");
                addCallRow(emergency, R.string.ix_tools_tourist_police, Json.str(contacts, "tourist_police"));
                addCallRow(emergency, R.string.ix_tools_police, Json.str(contacts, "police"));
                addCallRow(emergency, R.string.ix_tools_ambulance, Json.str(contacts, "ambulance"));
                addCallRow(emergency, R.string.ix_tools_fire, Json.str(contacts, "fire"));
                if (emergency.getChildCount() == 0) {
                    emergency.addView(rowMessage(c, getString(R.string.ix_tools_unavailable), null));
                }

                support.removeAllViews();
                String phone = Json.str(s, "support_phone");
                String email = Json.str(s, "support_email");
                JsonObject legal = Json.obj(s, "legal");
                addSupportRow(support, R.drawable.ic_profile_phone, getString(R.string.ix_tools_support_call), phone,
                        phone.isEmpty() ? null : "tel:" + dialable(phone), false);
                addSupportRow(support, R.drawable.ic_profile_mail, getString(R.string.ix_tools_support_email), email,
                        email.isEmpty() ? null : "mailto:" + email, false);
                String terms = Json.str(legal, "terms_url");
                addSupportRow(support, R.drawable.ic_profile_shield, getString(R.string.ix_tools_terms), null,
                        terms.isEmpty() ? null : terms, true);
                String privacy = Json.str(legal, "privacy_url");
                addSupportRow(support, R.drawable.ic_biz_lock, getString(R.string.ix_tools_privacy), null,
                        privacy.isEmpty() ? null : privacy, true);
                boolean hasSupport = support.getChildCount() > 0;
                supportLabel.setVisibility(hasSupport ? View.VISIBLE : View.GONE);
                support.setVisibility(hasSupport ? View.VISIBLE : View.GONE);
                String org = Json.str(s, "organization_name");
                organisation.setText(org);
                organisation.setVisibility(hasSupport && !org.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(@NonNull String message) {
                emergency.removeAllViews();
                emergency.addView(rowMessage(c, getString(R.string.ix_tools_unavailable),
                        () -> loadSettings(emergency, supportLabel, support, organisation)));
            }
        });
    }

    /** Raises one quiet notice when the live travel service reports it is not online. */
    private void loadServiceStatus() {
        JsonCall.enqueue(this, ApiClient.getTravelApi().getAiStatus(), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                String status = Json.str(JsonCall.dataObject(body), "status");
                if (!status.isEmpty() && !"online".equalsIgnoreCase(status)) {
                    showOfflineNotice();
                }
            }

            @Override
            public void onError(@NonNull String message) {
                showOfflineNotice();
            }
        });
    }

    private void showOfflineNotice() {
        if (notices != null && isAdded()) {
            notices.addView(notice(requireContext(), R.drawable.ic_wifi_off, getString(R.string.ix_tools_ai_offline), false));
        }
    }

    private void addCallRow(LinearLayout card, @StringRes int label, @Nullable String number) {
        if (number == null || number.isEmpty()) {
            return;
        }
        Context c = card.getContext();
        if (card.getChildCount() > 0) {
            card.addView(UiKit.groupDivider(c));
        }
        LinearLayout row = UiKit.iconRow(c, R.drawable.ic_profile_phone, getString(label),
                getString(R.string.ix_tools_tap_to_call), true);
        TextView value = UiKit.text(c, number, 15f, R.color.traveller_navy, true);
        row.addView(value);
        row.setContentDescription(getString(label) + " " + number);
        UiKit.makeTappable(row, v -> openUri("tel:" + dialable(number)));
        card.addView(row);
    }

    private void addSupportRow(LinearLayout card, @DrawableRes int icon, String title, @Nullable String value,
                               @Nullable String uri, boolean chevron) {
        if (uri == null) {
            return;
        }
        Context c = card.getContext();
        if (card.getChildCount() > 0) {
            card.addView(UiKit.groupDivider(c));
        }
        LinearLayout row = UiKit.iconRow(c, icon, title, value, false);
        if (chevron) {
            row.addView(UiKit.chevron(c));
        }
        row.setContentDescription(value == null ? title : title + " " + value);
        UiKit.makeTappable(row, v -> openUri(uri));
        card.addView(row);
    }

    private void openUri(String uri) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(uri)));
        } catch (ActivityNotFoundException e) {
            ActionMessage.showInfo(this, getString(R.string.parity_no_app));
        }
    }

    // ------------------------------------------------------------------ loading

    /** Loads one endpoint into {@code holder}: loading line, then the renderer or a friendly error. */
    private void fetch(LinearLayout holder, Call<JsonObject> call, Renderer renderer, @StringRes int errorText) {
        Context c = requireContext();
        holder.removeAllViews();
        holder.addView(UiKit.caption(c, getString(R.string.rv_loading)));
        JsonCall.enqueue(this, call, new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                holder.removeAllViews();
                JsonElement data = JsonCall.data(body);
                if (data == null || data.isJsonNull()) {
                    holder.addView(UiKit.body(c, getString(R.string.ix_ai_no_result)));
                    return;
                }
                renderer.render(holder, data);
                if (holder.getChildCount() == 0) {
                    holder.addView(UiKit.body(c, getString(R.string.ix_ai_no_result)));
                }
            }

            @Override
            public void onError(@NonNull String message) {
                // The server's text can be a raw connection error; show a plain message instead.
                holder.removeAllViews();
                holder.addView(UiKit.body(c, getString(errorText)));
                TextView retry = retryLink(c);
                retry.setOnClickListener(v -> fetch(holder, call.clone(), renderer, errorText));
                holder.addView(retry);
            }
        });
    }

    // ------------------------------------------------------------------ small views

    private LinearLayout paddedCard(Context c) {
        LinearLayout card = UiKit.groupCard(c);
        int pad = UiKit.dp(c, 16);
        card.setPadding(pad, pad, pad, pad);
        return card;
    }

    private LinearLayout holder(Context c, int topMarginDp) {
        LinearLayout holder = new LinearLayout(c);
        holder.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp = matchWrap();
        lp.topMargin = UiKit.dp(c, topMarginDp);
        holder.setLayoutParams(lp);
        return holder;
    }

    /** Input with a compact action button beside it; the keyboard's search key runs it too. */
    private LinearLayout searchRow(Context c, EditText input, Runnable action) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        input.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        input.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                KeyboardUtils.hideKeyboard(v);
                action.run();
                return true;
            }
            return false;
        });
        row.addView(input, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        MaterialButton button = UiKit.button(c, getString(R.string.ix_tools_check), true);
        button.setPadding(UiKit.dp(c, 20), 0, UiKit.dp(c, 20), 0);
        button.setOnClickListener(v -> {
            KeyboardUtils.hideKeyboard(v);
            action.run();
        });
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, UiKit.dp(c, 48));
        blp.setMarginStart(UiKit.dp(c, 10));
        row.addView(button, blp);
        return row;
    }

    /** Small label above an input, for side-by-side fields. */
    private LinearLayout field(Context c, @StringRes int label, EditText input, boolean flushTop) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        TextView l = UiKit.label(c, getString(label));
        LinearLayout.LayoutParams llp = (LinearLayout.LayoutParams) l.getLayoutParams();
        llp.topMargin = UiKit.dp(c, flushTop ? 14 : 0);
        box.addView(l);
        box.addView(input);
        return box;
    }

    /** Soft rounded notice: an icon and a sentence. */
    private View notice(Context c, @DrawableRes int icon, CharSequence text, boolean warning) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setBackground(UiKit.rounded(c, warning ? R.color.app_danger_bg : R.color.app_soft_blue_bg, 14));
        int pad = UiKit.dp(c, 12);
        box.setPadding(pad, pad, UiKit.dp(c, 14), pad);
        ImageView iv = new ImageView(c);
        iv.setImageResource(icon);
        iv.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(c,
                warning ? R.color.app_danger : R.color.traveller_navy)));
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(UiKit.dp(c, 18), UiKit.dp(c, 18));
        ilp.topMargin = UiKit.dp(c, 1);
        box.addView(iv, ilp);
        TextView tv = UiKit.text(c, text, 13f, R.color.traveller_text_dark, false);
        tv.setLineSpacing(UiKit.dp(c, 2), 1f);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.setMarginStart(UiKit.dp(c, 10));
        box.addView(tv, tlp);
        LinearLayout.LayoutParams lp = matchWrap();
        lp.bottomMargin = UiKit.dp(c, 8);
        box.setLayoutParams(lp);
        return box;
    }

    /** One padded line inside a row card (loading or error), with an optional retry. */
    private View rowMessage(Context c, CharSequence text, @Nullable Runnable retry) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = UiKit.dp(c, 16);
        box.setPadding(pad, UiKit.dp(c, 14), pad, UiKit.dp(c, 14));
        TextView tv = UiKit.text(c, text, 13.5f, R.color.traveller_text_muted, false);
        box.addView(tv);
        if (retry != null) {
            TextView link = retryLink(c);
            link.setOnClickListener(v -> retry.run());
            box.addView(link);
        }
        return box;
    }

    private TextView retryLink(Context c) {
        TextView link = UiKit.text(c, getString(R.string.ix_tools_try_again), 13.5f, R.color.app_dialog_accent, true);
        link.setPadding(0, UiKit.dp(c, 10), UiKit.dp(c, 12), UiKit.dp(c, 4));
        link.setMinHeight(UiKit.dp(c, 40));
        link.setGravity(Gravity.CENTER_VERTICAL);
        return link;
    }

    private static LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private static LinearLayout.LayoutParams wrap() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private static LinearLayout.LayoutParams weighted(float weight, int marginStart) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight);
        lp.setMarginStart(marginStart);
        return lp;
    }

    // ------------------------------------------------------------------ formatting

    @DrawableRes
    private static int modeIcon(String mode) {
        String m = mode == null ? "" : mode.toLowerCase(Locale.US);
        if (m.contains("boat") || m.contains("ferry") || m.contains("cruise")) {
            return R.drawable.ic_ferry;
        }
        return R.drawable.ic_profile_map;
    }

    /** The server sends "Today", "Tomorrow", "Day 3"; show them in the app's language. */
    private String dayLabel(String raw) {
        if ("today".equalsIgnoreCase(raw)) {
            return getString(R.string.ix_today);
        }
        if ("tomorrow".equalsIgnoreCase(raw)) {
            return getString(R.string.ix_tomorrow);
        }
        Matcher m = DAY_N.matcher(raw == null ? "" : raw.trim());
        if (m.matches()) {
            return getString(R.string.ix_tools_day_n, parseInt(m.group(1), 0));
        }
        return raw == null ? "" : raw;
    }

    /** ISO-8601 time → localized short date and time; falls back to the date part. */
    private static String formatTimestamp(Context c, String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        String[] patterns = {"yyyy-MM-dd'T'HH:mm:ssXXX", "yyyy-MM-dd'T'HH:mm:ss.SSSXXX", "yyyy-MM-dd HH:mm:ss"};
        for (String pattern : patterns) {
            try {
                Date d = new SimpleDateFormat(pattern, Locale.US).parse(raw);
                if (d != null) {
                    return DateUtils.formatDateTime(c, d.getTime(),
                            DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_SHOW_TIME | DateUtils.FORMAT_ABBREV_MONTH);
                }
            } catch (ParseException | IllegalArgumentException ignored) {
                // try the next pattern
            }
        }
        return Json.date(raw);
    }

    private static String dialable(String number) {
        return number.replaceAll("[^0-9+]", "");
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
