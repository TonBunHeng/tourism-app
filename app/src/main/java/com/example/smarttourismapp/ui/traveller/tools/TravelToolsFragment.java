package com.example.smarttourismapp.ui.traveller.tools;

import android.content.Context;
import android.content.res.ColorStateList;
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
import com.example.smarttourismapp.ui.traveller.ai.AiToolsFragment;
import com.example.smarttourismapp.ui.traveller.base.BaseDetailFragment;
import com.example.smarttourismapp.ui.traveller.base.TravellerNav;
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
 * Travel utilities on one page: links into the AI tools ({@link AiToolsFragment}), weather
 * ({@code travel/weather}), exchange rate ({@code travel/currency}), transport options
 * ({@code travel/transport}) and festivals from the AI events index ({@code travel/ai/events}).
 * {@code travel/settings} only raises a notice when maintenance mode is on.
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

        buildAiTools(c, false);
        buildWeather(c);
        buildCurrency(c);
        buildTransport(c);
        buildEvents(c);

        loadMaintenanceNotice();
    }

    // ------------------------------------------------------------------ sections

    /** The AI tools, each opening on its own screen. */
    private void buildAiTools(Context c, boolean spaced) {
        content.addView(UiKit.groupLabel(c, getString(R.string.ix_ai_tools_title), spaced));
        LinearLayout card = UiKit.groupCard(c);
        addAiRow(card, AiToolsFragment.TOOL_RECOMMEND, R.drawable.ic_ai_sparkle,
                R.string.ix_ai_tool_recommend, R.string.ix_ai_desc_recommend, true);
        addAiRow(card, AiToolsFragment.TOOL_ITINERARY, R.drawable.ic_calendar,
                R.string.ix_ai_tool_itinerary, R.string.ix_ai_desc_itinerary, false);
        addAiRow(card, AiToolsFragment.TOOL_SEARCH, R.drawable.ic_search,
                R.string.ix_ai_tool_search, R.string.ix_ai_desc_search, false);
        addAiRow(card, AiToolsFragment.TOOL_SUMMARY, R.drawable.ic_document,
                R.string.ix_ai_tool_summary, R.string.ix_ai_desc_summary, false);
        content.addView(card);
    }

    private void addAiRow(LinearLayout card, String tool, @DrawableRes int icon, @StringRes int title,
                          @StringRes int hint, boolean first) {
        Context c = card.getContext();
        if (!first) {
            card.addView(UiKit.groupDivider(c));
        }
        LinearLayout row = UiKit.iconRow(c, icon, getString(title), getString(hint), false);
        row.addView(UiKit.chevron(c));
        UiKit.makeTappable(row, v -> TravellerNav.push(this, AiToolsFragment.newInstance(tool)));
        card.addView(row);
    }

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
        // The AI converter works out any USD/KHR amount, so it lives with the rate.
        TextView convert = retryLink(c);
        convert.setText(R.string.ix_tools_convert_amount);
        convert.setOnClickListener(v -> TravellerNav.push(this,
                AiToolsFragment.newInstance(AiToolsFragment.TOOL_CURRENCY)));
        card.addView(convert);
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

    /**
     * Two payload shapes reach this card. The live AI service nests the reading under
     * {@code current} (temperature_c, humidity_percent, condition/condition_km, rain_probability,
     * wind_speed_kmh) with forecast days as {@code date, max_temp_c, min_temp_c}, plus
     * {@code travel_suitability} and {@code travel_advice_en/_km}. Laravel's offline fallback is
     * flat (temperature_c, humidity_pct, advisory) with forecast days as {@code day, temp}.
     */
    private void renderWeather(@NonNull LinearLayout holder, @NonNull JsonElement data) {
        Context c = holder.getContext();
        JsonObject w = Json.obj(data);
        if (w == null) {
            return;
        }
        JsonObject now = Json.obj(w, "current");
        if (now == null) {
            now = w;
        }
        boolean khmer = isKhmer();

        LinearLayout hero = new LinearLayout(c);
        hero.setOrientation(LinearLayout.HORIZONTAL);
        hero.setGravity(Gravity.CENTER_VERTICAL);
        hero.addView(UiKit.iconCircle(c, R.drawable.ic_profile_sun, 48, false));
        if (Json.has(now, "temperature_c")) {
            TextView temp = UiKit.text(c, Math.round(Json.num(now, "temperature_c")) + "°", 36f,
                    R.color.traveller_text_dark, true);
            temp.setIncludeFontPadding(false);
            LinearLayout.LayoutParams tlp = wrap();
            tlp.setMarginStart(UiKit.dp(c, 14));
            hero.addView(temp, tlp);
        }
        LinearLayout texts = new LinearLayout(c);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(UiKit.text(c, localized(now, "condition", khmer), 16f, R.color.traveller_text_dark, true));
        String province = localized(w, "province", khmer);
        String humidity = Json.has(now, "humidity_percent", "humidity_pct")
                ? getString(R.string.ix_tools_humidity, (int) Math.round(Json.num(now, "humidity_percent", "humidity_pct")))
                : "";
        String meta = joinNonEmpty(" · ", province, humidity);
        if (!meta.isEmpty()) {
            TextView m = UiKit.text(c, meta, 12.5f, R.color.traveller_text_hint, false);
            m.setPadding(0, UiKit.dp(c, 2), 0, 0);
            texts.addView(m);
        }
        LinearLayout.LayoutParams xlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        xlp.setMarginStart(UiKit.dp(c, 14));
        hero.addView(texts, xlp);
        holder.addView(hero);

        LinearLayout pills = UiKit.pillRow(c);
        if (Json.has(now, "rain_probability")) {
            UiKit.addPill(pills, getString(R.string.ix_tools_rain, (int) Math.round(Json.num(now, "rain_probability"))),
                    UiKit.Tone.INFO);
        }
        if (Json.has(now, "wind_speed_kmh")) {
            UiKit.addPill(pills, getString(R.string.ix_tools_wind, Math.round(Json.num(now, "wind_speed_kmh"))),
                    UiKit.Tone.NEUTRAL);
        }
        String suitability = Json.str(w, "travel_suitability");
        if (!suitability.isEmpty()) {
            String lower = suitability.toLowerCase(Locale.US);
            boolean caution = lower.contains("caution") || lower.contains("avoid") || lower.contains("warning");
            UiKit.addPill(pills, suitability, caution ? UiKit.Tone.WARNING : UiKit.Tone.SUCCESS);
        }
        if (pills.getChildCount() > 0) {
            ((LinearLayout.LayoutParams) pills.getLayoutParams()).topMargin = UiKit.dp(c, 12);
            holder.addView(pills);
        }

        String advisory = khmer ? Json.str(w, "travel_advice_km", "travel_advice_en", "advisory")
                : Json.str(w, "travel_advice_en", "advisory", "travel_advice_km");
        if (!advisory.isEmpty()) {
            View box = notice(c, R.drawable.ic_msg_info, advisory, false);
            ((LinearLayout.LayoutParams) box.getLayoutParams()).topMargin = UiKit.dp(c, 12);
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
                row.addView(forecastTile(c, days.get(i), i, khmer), weighted(1f, i == 0 ? 0 : UiKit.dp(c, 8)));
            }
            holder.addView(row);
        }

        String source = Json.str(w, "source");
        if (!source.isEmpty()) {
            TextView f = UiKit.caption(c, source);
            ((LinearLayout.LayoutParams) f.getLayoutParams()).topMargin = UiKit.dp(c, 12);
            holder.addView(f);
        }
    }

    private View forecastTile(Context c, JsonObject day, int index, boolean khmer) {
        LinearLayout tile = new LinearLayout(c);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER_HORIZONTAL);
        tile.setBackground(UiKit.rounded(c, R.color.app_surface_subtle, 14));
        int pad = UiKit.dp(c, 10);
        tile.setPadding(pad, UiKit.dp(c, 12), pad, UiKit.dp(c, 12));
        String when = Json.has(day, "day") ? dayLabel(Json.str(day, "day")) : dateLabel(Json.str(day, "date"), index);
        TextView name = UiKit.text(c, when, 12f, R.color.traveller_text_hint, true);
        name.setGravity(Gravity.CENTER_HORIZONTAL);
        tile.addView(name);
        String range = Json.str(day, "temp").replace("°C", "°");
        if (range.isEmpty() && Json.has(day, "max_temp_c")) {
            range = Math.round(Json.num(day, "max_temp_c")) + "°";
            if (Json.has(day, "min_temp_c")) {
                range += " / " + Math.round(Json.num(day, "min_temp_c")) + "°";
            }
        }
        TextView temp = UiKit.text(c, range, 14f, R.color.traveller_text_dark, true);
        temp.setPadding(0, UiKit.dp(c, 6), 0, UiKit.dp(c, 4));
        temp.setGravity(Gravity.CENTER_HORIZONTAL);
        tile.addView(temp);
        TextView cond = UiKit.text(c, localized(day, "condition", khmer), 11.5f, R.color.traveller_text_muted, false);
        cond.setGravity(Gravity.CENTER_HORIZONTAL);
        cond.setMaxLines(2);
        cond.setEllipsize(TextUtils.TruncateAt.END);
        tile.addView(cond);
        if (Json.has(day, "rain_probability")) {
            TextView rain = UiKit.text(c, getString(R.string.ix_tools_rain, (int) Math.round(Json.num(day, "rain_probability"))),
                    11f, R.color.traveller_navy, false);
            rain.setGravity(Gravity.CENTER_HORIZONTAL);
            rain.setPadding(0, UiKit.dp(c, 4), 0, 0);
            tile.addView(rain);
        }
        return tile;
    }

    /** The {@code key_km} value in Khmer when present, else {@code key}. */
    private static String localized(@Nullable JsonObject o, String key, boolean khmer) {
        return khmer ? Json.str(o, key + "_km", key) : Json.str(o, key, key + "_km");
    }

    /** "2026-12-15" → Today / Tomorrow / short weekday; the tile's position if the date is unreadable. */
    private String dateLabel(String raw, int index) {
        try {
            Date d = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(raw);
            if (d != null) {
                if (DateUtils.isToday(d.getTime())) {
                    return getString(R.string.ix_today);
                }
                if (DateUtils.isToday(d.getTime() - DateUtils.DAY_IN_MILLIS)) {
                    return getString(R.string.ix_tomorrow);
                }
                return new SimpleDateFormat("EEE d", Locale.getDefault()).format(d);
            }
        } catch (ParseException | IllegalArgumentException ignored) {
            // fall through
        }
        return index == 0 ? getString(R.string.ix_today) : getString(R.string.ix_tools_day_n, index + 1);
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
        boolean khmer = isKhmer();
        // The AI service sends type / best_for / pricing_model; the backend's offline fallback
        // sends mode / suitable_for / estimated_price. Read either.
        for (JsonObject option : options) {
            String mode = khmer ? Json.str(option, "type_km", "type", "mode")
                    : Json.str(option, "type", "mode", "type_km");
            LinearLayout tile = new LinearLayout(c);
            tile.setOrientation(LinearLayout.HORIZONTAL);
            tile.setBackground(UiKit.rounded(c, R.color.app_surface_subtle, 14));
            int pad = UiKit.dp(c, 12);
            tile.setPadding(pad, pad, pad, pad);
            tile.addView(UiKit.iconCircle(c, modeIcon(Json.str(option, "type", "mode")), 36, false));
            LinearLayout texts = new LinearLayout(c);
            texts.setOrientation(LinearLayout.VERTICAL);
            texts.addView(UiKit.text(c, mode, 14f, R.color.traveller_text_dark, true));
            String suitable = Json.str(option, "best_for", "suitable_for");
            if (!suitable.isEmpty()) {
                TextView s = UiKit.text(c, suitable, 12f, R.color.traveller_text_hint, false);
                s.setPadding(0, UiKit.dp(c, 2), 0, 0);
                texts.addView(s);
            }
            String price = Json.str(option, "pricing_model", "estimated_price", "price");
            if (!price.isEmpty()) {
                TextView p = UiKit.text(c, price, 13.5f, R.color.traveller_navy, true);
                p.setPadding(0, UiKit.dp(c, 6), 0, 0);
                texts.addView(p);
            }
            String details = joinNonEmpty(" · ", Json.str(option, "speed", "duration"), Json.str(option, "capacity"));
            if (!details.isEmpty()) {
                TextView d = UiKit.text(c, details, 12.5f, R.color.traveller_text_muted, false);
                d.setPadding(0, UiKit.dp(c, 4), 0, 0);
                texts.addView(d);
            }
            List<String> booking = Json.strings(option, "booking_methods");
            if (!booking.isEmpty()) {
                TextView b = UiKit.text(c, getString(R.string.ix_tools_book_via, TextUtils.join(", ", booking)),
                        12.5f, R.color.traveller_text_muted, false);
                b.setPadding(0, UiKit.dp(c, 2), 0, 0);
                texts.addView(b);
            }
            LinearLayout.LayoutParams xlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            xlp.setMarginStart(UiKit.dp(c, 12));
            tile.addView(texts, xlp);
            LinearLayout.LayoutParams lp = matchWrap();
            lp.topMargin = UiKit.dp(c, 8);
            holder.addView(tile, lp);
        }
        String advice = khmer ? Json.str(t, "advice_km", "advice_en", "advice")
                : Json.str(t, "advice_en", "advice", "advice_km");
        if (!advice.isEmpty()) {
            View box = notice(c, R.drawable.ic_msg_info, advice, false);
            ((LinearLayout.LayoutParams) box.getLayoutParams()).topMargin = UiKit.dp(c, 12);
            holder.addView(box);
        }
        String source = Json.str(t, "verified_source", "source");
        if (!source.isEmpty()) {
            TextView f = UiKit.caption(c, source);
            ((LinearLayout.LayoutParams) f.getLayoutParams()).topMargin = UiKit.dp(c, advice.isEmpty() ? 10 : 2);
            holder.addView(f);
        }
    }

    private boolean isKhmer() {
        return "km".equals(getResources().getConfiguration().locale.getLanguage());
    }

    private static String joinNonEmpty(String separator, String... parts) {
        StringBuilder out = new StringBuilder();
        for (String part : parts) {
            if (part != null && !part.isEmpty()) {
                if (out.length() > 0) {
                    out.append(separator);
                }
                out.append(part);
            }
        }
        return out.toString();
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

    /** Shows the admin's maintenance message, if maintenance mode is on. */
    private void loadMaintenanceNotice() {
        JsonCall.enqueue(this, ApiClient.getTravelApi().getPublicSettings(), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                JsonObject s = JsonCall.dataObject(body);
                if (notices != null && isAdded() && Json.bool(s, "maintenance_mode")) {
                    String message = Json.str(s, "maintenance_message");
                    notices.addView(notice(requireContext(), R.drawable.ic_msg_warning,
                            message.isEmpty() ? getString(R.string.ix_tools_maintenance) : message, true));
                }
            }

            @Override
            public void onError(@NonNull String message) {
                // The notice is optional; the rest of the page does not depend on it.
            }
        });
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
        if (m.contains("flight") || m.contains("air") || m.contains("plane")) {
            return R.drawable.ic_mode_plane;
        }
        if (m.contains("bus") || m.contains("van") || m.contains("coach")) {
            return R.drawable.ic_mode_bus;
        }
        if (m.contains("tuk") || m.contains("moto") || m.contains("remorque")) {
            return R.drawable.ic_mode_motorbike;
        }
        if (m.contains("taxi") || m.contains("car") || m.contains("suv") || m.contains("driver")) {
            return R.drawable.ic_mode_car;
        }
        if (m.contains("bike") || m.contains("bicycle")) {
            return R.drawable.ic_mode_bicycle;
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
