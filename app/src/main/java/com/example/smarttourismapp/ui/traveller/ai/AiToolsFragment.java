package com.example.smarttourismapp.ui.traveller.ai;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.annotation.VisibleForTesting;
import androidx.core.content.ContextCompat;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.AiApiService;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.traveller.base.BaseDetailFragment;
import com.example.smarttourismapp.ui.traveller.base.JsonViews;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.Json;
import com.example.smarttourismapp.utils.KeyboardUtils;
import com.example.smarttourismapp.utils.LocaleHelper;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import retrofit2.Call;

/**
 * AI travel tools beside the chat: personalised recommendations ({@code travel/ai/recommendations}),
 * itinerary generation ({@code travel/ai/itineraries}), USD/KHR conversion
 * ({@code travel/ai/currency/convert}), knowledge search ({@code travel/ai/search}) and topic
 * summaries ({@code travel/ai/summary}). Inputs are checked against the backend's validation
 * rules before sending, and only one request runs at a time (the AI routes are rate limited).
 *
 * <p>No budget or summary length is sent: the backend accepts them but the AI service either
 * ignores them or (for itineraries) rejects the word budget and the backend then answers with a
 * fixed sample plan instead of a generated one.
 */
public class AiToolsFragment extends BaseDetailFragment {

    public static final String TOOL_RECOMMEND = "recommend";
    public static final String TOOL_ITINERARY = "itinerary";
    public static final String TOOL_CURRENCY = "currency";
    public static final String TOOL_SEARCH = "search";
    public static final String TOOL_SUMMARY = "summary";

    private static final String ARG_TOOL = "tool";
    private static final Pattern BOLD = Pattern.compile("\\*\\*(.+?)\\*\\*");

    private String tool = TOOL_RECOMMEND;
    private final List<TextView> toolChips = new ArrayList<>();

    // Form state survives switching tools within the screen.
    private EditText place;
    private EditText style;
    private EditText interests;
    private EditText days;
    private EditText amount;
    private EditText query;
    private String fromCurrency = "USD";

    private LinearLayout formCard;
    private LinearLayout results;
    @Nullable
    private Call<JsonObject> inFlight;

    /** Draws one tool's successful payload into {@link #results}. */
    private interface Renderer {
        void render(@NonNull Context c, @NonNull JsonElement data);
    }

    @NonNull
    public static AiToolsFragment newInstance(@Nullable String tool) {
        Bundle args = new Bundle();
        args.putString(ARG_TOOL, tool);
        AiToolsFragment f = new AiToolsFragment();
        f.setArguments(args);
        return f;
    }

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(R.string.ix_ai_tools_title);
    }

    @Override
    protected boolean refreshable() {
        return false;
    }

    @Override
    protected void load() {
        if (getArguments() != null && getArguments().getString(ARG_TOOL) != null) {
            tool = getArguments().getString(ARG_TOOL);
        }
        setHeaderSubtitle(getString(R.string.ix_ai_tools_subtitle));
        Context c = requireContext();
        content.removeAllViews();
        toolChips.clear();
        content.addView(toolPicker(c));

        place = UiKit.input(c, null, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        style = UiKit.input(c, getString(R.string.ix_ai_style_hint), InputType.TYPE_CLASS_TEXT);
        interests = UiKit.input(c, getString(R.string.ix_ai_interests_hint), InputType.TYPE_CLASS_TEXT);
        days = UiKit.input(c, null, InputType.TYPE_CLASS_NUMBER);
        amount = UiKit.input(c, "100", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        query = UiKit.input(c, null, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);

        formCard = paddedCard(c);
        content.addView(formCard);
        results = new LinearLayout(c);
        results.setOrientation(LinearLayout.VERTICAL);
        content.addView(results);
        renderForm();
    }

    // ------------------------------------------------------------------ tool picker & form

    /** Chips with icons that scroll edge to edge, so the last one is never cut by the padding. */
    private View toolPicker(Context c) {
        HorizontalScrollView scroll = new HorizontalScrollView(c);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        int edge = UiKit.dp(c, 20);
        scroll.setPadding(edge, 0, edge, 0);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.setMargins(-edge, UiKit.dp(c, 4), -edge, UiKit.dp(c, 14));
        scroll.setLayoutParams(slp);
        LinearLayout chips = new LinearLayout(c);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        scroll.addView(chips);
        addToolChip(c, chips, TOOL_RECOMMEND, R.string.ix_ai_tool_recommend, R.drawable.ic_ai_sparkle);
        addToolChip(c, chips, TOOL_ITINERARY, R.string.ix_ai_tool_itinerary, R.drawable.ic_calendar);
        addToolChip(c, chips, TOOL_CURRENCY, R.string.ix_ai_tool_currency, R.drawable.ic_biz_wallet);
        addToolChip(c, chips, TOOL_SEARCH, R.string.ix_ai_tool_search, R.drawable.ic_search);
        addToolChip(c, chips, TOOL_SUMMARY, R.string.ix_ai_tool_summary, R.drawable.ic_document);
        return scroll;
    }

    private void addToolChip(Context c, LinearLayout row, String key, int label, @DrawableRes int icon) {
        TextView chip = UiKit.chip(c, getString(label), key.equals(tool));
        Drawable d = ContextCompat.getDrawable(c, icon);
        if (d != null) {
            d = d.mutate();
            int size = UiKit.dp(c, 16);
            d.setBounds(0, 0, size, size);
            chip.setCompoundDrawablesRelative(d, null, null, null);
            chip.setCompoundDrawablePadding(UiKit.dp(c, 6));
            chip.setCompoundDrawableTintList(chip.getTextColors());
        }
        chip.setOnClickListener(v -> {
            if (key.equals(tool)) {
                return;
            }
            tool = key;
            for (TextView t : toolChips) {
                UiKit.setChipSelected(t, t == chip);
                t.setCompoundDrawableTintList(t.getTextColors());
            }
            results.removeAllViews();
            renderForm();
        });
        toolChips.add(chip);
        row.addView(chip);
    }

    /** Re-adds the shared inputs for the selected tool; typed values are kept. */
    private void renderForm() {
        Context c = requireContext();
        for (EditText e : new EditText[]{place, style, interests, days, amount, query}) {
            if (e.getParent() != null) {
                ((LinearLayout) e.getParent()).removeView(e);
            }
            e.setError(null);
        }
        formCard.removeAllViews();
        switch (tool) {
            case TOOL_ITINERARY:
                formHeader(c, R.drawable.ic_calendar, R.string.ix_ai_tool_itinerary, R.string.ix_ai_desc_itinerary);
                field(c, R.string.ix_ai_destination, place, getString(R.string.ix_ai_destination_hint), true);
                field(c, R.string.ix_ai_days, days, "3", false);
                field(c, R.string.ix_ai_style, style, null, false);
                field(c, R.string.ix_ai_interests, interests, null, false);
                setPrimary(getString(R.string.ix_ai_generate), v -> run());
                break;
            case TOOL_CURRENCY:
                formHeader(c, R.drawable.ic_biz_wallet, R.string.ix_ai_tool_currency, R.string.ix_ai_currency_note);
                field(c, R.string.ix_ai_amount, amount, null, true);
                choice(c, R.string.ix_ai_from, new String[]{"USD", "KHR"}, fromCurrency, v -> fromCurrency = v);
                setPrimary(getString(R.string.ix_ai_convert), v -> run());
                break;
            case TOOL_SEARCH:
                formHeader(c, R.drawable.ic_search, R.string.ix_ai_tool_search, R.string.ix_ai_desc_search);
                field(c, R.string.ix_ai_query, query, getString(R.string.ix_ai_query_hint), true);
                setPrimary(getString(R.string.ix_ai_search), v -> run());
                break;
            case TOOL_SUMMARY:
                formHeader(c, R.drawable.ic_document, R.string.ix_ai_tool_summary, R.string.ix_ai_desc_summary);
                field(c, R.string.ix_ai_topic, query, getString(R.string.ix_ai_topic_hint), true);
                setPrimary(getString(R.string.ix_ai_summarize), v -> run());
                break;
            default:
                formHeader(c, R.drawable.ic_ai_sparkle, R.string.ix_ai_tool_recommend, R.string.ix_ai_desc_recommend);
                field(c, R.string.ix_ai_province, place, getString(R.string.ix_ai_province_hint), true);
                field(c, R.string.ix_ai_interests, interests, null, false);
                field(c, R.string.ix_ai_style, style, null, false);
                field(c, R.string.ix_ai_trip_days, days, "3", false);
                setPrimary(getString(R.string.ix_ai_recommend), v -> run());
                break;
        }
    }

    /** Icon circle, tool name and one line on what it does. */
    private void formHeader(Context c, @DrawableRes int icon, @StringRes int title, @StringRes int description) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(UiKit.iconCircle(c, icon, 40, false));
        LinearLayout texts = new LinearLayout(c);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(UiKit.text(c, getString(title), 15.5f, R.color.traveller_text_dark, true));
        TextView d = UiKit.text(c, getString(description), 12.5f, R.color.traveller_text_hint, false);
        d.setPadding(0, UiKit.dp(c, 2), 0, 0);
        texts.addView(d);
        row.addView(texts, weighted(UiKit.dp(c, 14)));
        formCard.addView(row);
    }

    private void field(Context c, int label, EditText input, @Nullable String hint, boolean first) {
        TextView l = UiKit.label(c, getString(label));
        ((LinearLayout.LayoutParams) l.getLayoutParams()).topMargin = UiKit.dp(c, first ? 18 : 14);
        formCard.addView(l);
        if (hint != null) {
            input.setHint(hint);
        }
        formCard.addView(input);
    }

    private interface OnChoice {
        void onChoice(String value);
    }

    private void choice(Context c, int label, String[] values, String selected, OnChoice listener) {
        formCard.addView(UiKit.label(c, getString(label)));
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        List<TextView> chips = new ArrayList<>();
        for (String value : values) {
            TextView chip = UiKit.chip(c, value, value.equals(selected));
            chip.setOnClickListener(v -> {
                listener.onChoice(value);
                for (TextView t : chips) {
                    UiKit.setChipSelected(t, t == chip);
                }
            });
            chips.add(chip);
            row.addView(chip);
        }
        formCard.addView(row);
    }

    // ------------------------------------------------------------------ request

    private void run() {
        if (inFlight != null) {
            return;
        }
        JsonObject body = buildBody();
        if (body == null) {
            return;
        }
        KeyboardUtils.hideKeyboard(formCard);
        AiApiService ai = ApiClient.getAiApiService();
        Call<JsonObject> call;
        Renderer renderer;
        switch (tool) {
            case TOOL_ITINERARY: call = ai.generateItinerary(body); renderer = this::renderItinerary; break;
            case TOOL_CURRENCY: call = ai.convertCurrency(body); renderer = this::renderCurrency; break;
            case TOOL_SEARCH: call = ai.search(body); renderer = this::renderSearch; break;
            case TOOL_SUMMARY: call = ai.summarize(body); renderer = this::renderSummary; break;
            default: call = ai.getRecommendations(body); renderer = this::renderRecommendations; break;
        }
        send(call, renderer);
    }

    private void send(Call<JsonObject> call, Renderer renderer) {
        inFlight = call;
        setBusy(true);
        Context c = requireContext();
        results.removeAllViews();
        results.addView(loadingCard(c));
        String toolAtStart = tool;
        JsonCall.enqueue(this, call, new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject response) {
                finish();
                if (!toolAtStart.equals(tool)) {
                    return;
                }
                results.removeAllViews();
                JsonElement data = JsonCall.data(response);
                if (data == null || data.isJsonNull()) {
                    results.addView(messageCard(c, getString(R.string.ix_ai_no_result), null));
                    return;
                }
                renderer.render(c, data);
                if (results.getChildCount() == 0) {
                    LinearLayout card = paddedCard(c);
                    JsonViews.render(card, data);
                    if (card.getChildCount() == 0) {
                        card.addView(UiKit.body(c, getString(R.string.ix_ai_no_result)));
                    }
                    results.addView(card);
                }
                TextView note = UiKit.caption(c, getString(R.string.ix_ai_disclaimer));
                note.setPadding(UiKit.dp(c, 4), UiKit.dp(c, 4), UiKit.dp(c, 4), 0);
                results.addView(note);
            }

            @Override
            public void onError(@NonNull String message) {
                finish();
                if (!toolAtStart.equals(tool)) {
                    return;
                }
                results.removeAllViews();
                results.addView(messageCard(c, friendlyError(message), () -> send(call.clone(), renderer)));
            }
        });
    }

    private void finish() {
        inFlight = null;
        setBusy(false);
    }

    /** Validation messages are useful; raw connection errors from the AI service are not. */
    private String friendlyError(String message) {
        String m = message == null ? "" : message;
        String lower = m.toLowerCase(Locale.US);
        if (m.isEmpty() || m.length() > 160 || lower.contains("curl") || lower.contains("connect")
                || lower.contains("timeout") || lower.contains("timed out") || lower.contains("http")) {
            return getString(R.string.ix_ai_unavailable);
        }
        return m;
    }

    /** Builds the request body, or marks the offending field and returns null. */
    @Nullable
    private JsonObject buildBody() {
        JsonObject body = new JsonObject();
        switch (tool) {
            case TOOL_ITINERARY: {
                Integer d = intIn(days, 1, 14, 3);
                if (d == null) {
                    return null;
                }
                putIfPresent(body, "destination", place);
                body.addProperty("days", d);
                putIfPresent(body, "travel_style", style);
                putInterests(body);
                return body;
            }
            case TOOL_CURRENCY: {
                double value;
                try {
                    value = Double.parseDouble(amount.getText().toString().trim());
                } catch (NumberFormatException e) {
                    value = 0;
                }
                if (value < 0.01) {
                    amount.setError(getString(R.string.ix_ai_amount_error));
                    return null;
                }
                body.addProperty("amount", value);
                body.addProperty("from_currency", fromCurrency);
                body.addProperty("to_currency", "USD".equals(fromCurrency) ? "KHR" : "USD");
                return body;
            }
            case TOOL_SEARCH:
            case TOOL_SUMMARY: {
                String text = query.getText().toString().trim();
                if (text.isEmpty() || text.length() > 500) {
                    query.setError(getString(text.isEmpty() ? R.string.parity_error_required : R.string.ix_ai_too_long));
                    return null;
                }
                if (TOOL_SEARCH.equals(tool)) {
                    body.addProperty("query", text);
                    body.addProperty("limit", 10);
                } else {
                    body.addProperty("topic", text);
                    body.addProperty("language", LocaleHelper.getCurrentLanguageTag(requireContext()));
                }
                return body;
            }
            default: {
                // An empty field means the 3 days its hint shows. It also keeps the body from being
                // empty, which the backend forwards as a list the AI service rejects.
                Integer d = intIn(days, 1, 30, 3);
                if (d == null) {
                    return null;
                }
                putIfPresent(body, "province", place);
                putIfPresent(body, "travel_style", style);
                putInterests(body);
                body.addProperty("duration_days", d);
                return body;
            }
        }
    }

    // ------------------------------------------------------------------ renderers

    private void renderRecommendations(@NonNull Context c, @NonNull JsonElement data) {
        List<JsonObject> places = Json.list(data, "recommendations", "data", "items", "results");
        if (places.isEmpty()) {
            return;
        }
        results.addView(UiKit.groupLabel(c, getString(R.string.ix_ai_places_count, places.size()), true));
        for (JsonObject p : places) {
            LinearLayout card = paddedCard(c);
            LinearLayout top = new LinearLayout(c);
            top.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout texts = new LinearLayout(c);
            texts.setOrientation(LinearLayout.VERTICAL);
            texts.addView(UiKit.text(c, local(p, "name"), 15.5f, R.color.traveller_text_dark, true));
            String meta = join(" · ", capitalize(Json.str(p, "category")), local(p, "province"));
            if (!meta.isEmpty()) {
                TextView m = UiKit.text(c, meta, 12.5f, R.color.traveller_text_hint, false);
                m.setPadding(0, UiKit.dp(c, 2), 0, 0);
                texts.addView(m);
            }
            top.addView(texts, weighted(0));
            if (Json.has(p, "match_score")) {
                int score = (int) Math.round(Json.num(p, "match_score"));
                TextView pill = UiKit.pill(c, getString(R.string.ix_ai_match, score), UiKit.Tone.SUCCESS);
                LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                plp.setMarginStart(UiKit.dp(c, 10));
                top.addView(pill, plp);
            }
            card.addView(top);

            String description = local(p, "description");
            if (description.isEmpty()) {
                description = Json.str(p, "highlight", "summary");
            }
            if (!description.isEmpty()) {
                TextView d = UiKit.text(c, description, 13f, R.color.traveller_text_muted, false);
                d.setLineSpacing(UiKit.dp(c, 2), 1f);
                d.setMaxLines(3);
                d.setEllipsize(TextUtils.TruncateAt.END);
                d.setPadding(0, UiKit.dp(c, 10), 0, 0);
                card.addView(d);
            }

            LinearLayout facts = UiKit.pillRow(c);
            String price = priceLabel(p);
            if (!price.isEmpty()) {
                UiKit.addPill(facts, price, UiKit.Tone.INFO);
            }
            int minutes = Json.integer(p, "estimated_visit_minutes");
            if (minutes > 0) {
                UiKit.addPill(facts, durationLabel(minutes), UiKit.Tone.NEUTRAL);
            }
            if (facts.getChildCount() > 0) {
                ((LinearLayout.LayoutParams) facts.getLayoutParams()).topMargin = UiKit.dp(c, 10);
                card.addView(facts);
            }
            String best = Json.str(p, "best_time");
            if (!best.isEmpty()) {
                TextView b = UiKit.caption(c, getString(R.string.ix_ai_best_time, best));
                ((LinearLayout.LayoutParams) b.getLayoutParams()).topMargin = UiKit.dp(c, 8);
                card.addView(b);
            }
            String maps = Json.str(p, "google_maps_url");
            if (maps.startsWith("https://") || maps.startsWith("http://")) {
                TextView link = UiKit.text(c, getString(R.string.ix_ai_open_maps), 13.5f, R.color.app_dialog_accent, true);
                link.setPadding(0, UiKit.dp(c, 10), UiKit.dp(c, 12), 0);
                link.setMinHeight(UiKit.dp(c, 36));
                link.setGravity(Gravity.CENTER_VERTICAL);
                link.setOnClickListener(v -> open(maps));
                card.addView(link);
            }
            results.addView(card);
        }
    }

    private void renderItinerary(@NonNull Context c, @NonNull JsonElement data) {
        JsonObject plan = Json.obj(data);
        List<JsonObject> dayList = Json.list(plan.get("days"));
        if (dayList.isEmpty()) {
            return;
        }

        LinearLayout summary = paddedCard(c);
        String title = Json.str(plan, "title");
        String destination = Json.str(plan, "destination", "primary_destination");
        summary.addView(UiKit.text(c, title.isEmpty() ? destination : title, 17f, R.color.traveller_text_dark, true));
        int length = Json.integer(plan, "duration_days", "duration");
        if (length <= 0) {
            length = dayList.size();
        }
        int travellers = Json.integer(plan, "travelers");
        String meta = join(" · ", getString(R.string.ix_ai_plan_days, length), title.isEmpty() ? "" : destination,
                travellers > 0 ? getString(R.string.ix_tools_route_people, travellers) : "");
        TextView m = UiKit.text(c, meta, 12.5f, R.color.traveller_text_hint, false);
        m.setPadding(0, UiKit.dp(c, 3), 0, 0);
        summary.addView(m);
        String note = Json.str(plan, "recommendation_note");
        if (!note.isEmpty()) {
            TextView n = UiKit.text(c, note, 13f, R.color.traveller_text_muted, false);
            n.setPadding(0, UiKit.dp(c, 10), 0, 0);
            summary.addView(n);
        }
        results.addView(UiKit.groupLabel(c, getString(R.string.ix_ai_result), true));
        results.addView(summary);

        for (JsonObject day : dayList) {
            results.addView(dayCard(c, day));
        }

        JsonObject budget = Json.obj(plan, "budget", "estimated_budget");
        if (budget != null && Json.has(budget, "total", "total_usd")) {
            results.addView(UiKit.groupLabel(c, getString(R.string.ix_ai_budget_title), true));
            LinearLayout card = paddedCard(c);
            budgetRow(card, R.string.ix_ai_budget_transport, budget, "transportation", false);
            budgetRow(card, R.string.ix_ai_budget_stay, budget, "accommodation", false);
            budgetRow(card, R.string.ix_ai_budget_food, budget, "food", false);
            budgetRow(card, R.string.ix_ai_budget_activities, budget, "activities", false);
            budgetRow(card, R.string.ix_ai_budget_other, budget, "other", false);
            card.addView(UiKit.divider(c));
            budgetRow(card, R.string.ix_ai_budget_total, budget, Json.has(budget, "total_usd") ? "total_usd" : "total", true);
            if (Json.num(budget, "total_khr") > 0) {
                TextView khr = UiKit.caption(c, "≈ " + Json.money(Json.num(budget, "total_khr"), "KHR"));
                khr.setGravity(Gravity.END);
                card.addView(khr);
            }
            results.addView(card);
        }

        List<String> tips = Json.strings(plan, "practical_tips", "tips");
        if (!tips.isEmpty()) {
            results.addView(UiKit.groupLabel(c, getString(R.string.ix_ai_tips), true));
            LinearLayout card = paddedCard(c);
            for (int i = 0; i < tips.size(); i++) {
                TextView t = UiKit.text(c, "•  " + tips.get(i), 13f, R.color.traveller_text_muted, false);
                t.setLineSpacing(UiKit.dp(c, 2), 1f);
                t.setPadding(0, i == 0 ? 0 : UiKit.dp(c, 8), 0, 0);
                card.addView(t);
            }
            results.addView(card);
        }
    }

    /** "Day 1" pill and theme, then each stop: time, name, what to do, and how/cost/length. */
    private View dayCard(Context c, JsonObject day) {
        LinearLayout card = paddedCard(c);
        LinearLayout head = new LinearLayout(c);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(UiKit.pill(c, getString(R.string.ix_tools_day_n, Json.integer(day, "day")), UiKit.Tone.INFO));
        String theme = Json.str(day, "theme", "title");
        if (!theme.isEmpty()) {
            TextView t = UiKit.text(c, theme, 14.5f, R.color.traveller_text_dark, true);
            head.addView(t, weighted(UiKit.dp(c, 10)));
        }
        card.addView(head);

        List<JsonObject> stops = Json.list(day, "activities", "items");
        for (int i = 0; i < stops.size(); i++) {
            JsonObject a = stops.get(i);
            View line = new View(c);
            line.setBackgroundColor(ContextCompat.getColor(c, R.color.app_divider));
            LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, UiKit.dp(c, 1));
            llp.topMargin = UiKit.dp(c, 12);
            llp.bottomMargin = UiKit.dp(c, 12);
            card.addView(line, llp);

            String time = Json.str(a, "time");
            if (!time.isEmpty()) {
                card.addView(UiKit.text(c, time, 12f, R.color.traveller_navy, true));
            }
            TextView name = UiKit.text(c, Json.str(a, "title", "activity", "place"), 14f, R.color.traveller_text_dark, true);
            name.setPadding(0, UiKit.dp(c, 3), 0, 0);
            card.addView(name);
            String description = Json.str(a, "description");
            if (!description.isEmpty()) {
                TextView d = UiKit.text(c, description, 12.5f, R.color.traveller_text_muted, false);
                d.setLineSpacing(UiKit.dp(c, 2), 1f);
                d.setPadding(0, UiKit.dp(c, 3), 0, 0);
                card.addView(d);
            }
            String cost = Json.str(a, "cost", "estimated_cost");
            if (cost.matches("[0-9.]+")) {
                double value = Json.num(a, "cost", "estimated_cost");
                cost = value > 0 ? Json.money(value, "USD") : getString(R.string.ix_free);
            }
            String facts = join(" · ", Json.str(a, "transport", "transportation"), cost, Json.str(a, "duration"));
            if (!facts.isEmpty()) {
                TextView f = UiKit.text(c, facts, 12f, R.color.traveller_text_hint, false);
                f.setPadding(0, UiKit.dp(c, 4), 0, 0);
                card.addView(f);
            }
        }
        return card;
    }

    private void budgetRow(LinearLayout card, @StringRes int label, JsonObject budget, String key, boolean total) {
        if (!Json.has(budget, key)) {
            return;
        }
        Context c = card.getContext();
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, UiKit.dp(c, 5), 0, UiKit.dp(c, 5));
        float size = total ? 15f : 13.5f;
        TextView l = UiKit.text(c, getString(label), size, total ? R.color.traveller_text_dark : R.color.traveller_text_muted, total);
        row.addView(l, weighted(0));
        row.addView(UiKit.text(c, Json.money(Json.num(budget, key), Json.str(budget, "currency")), size,
                total ? R.color.traveller_navy : R.color.traveller_text_dark, true));
        card.addView(row);
    }

    private void renderCurrency(@NonNull Context c, @NonNull JsonElement data) {
        JsonObject r = Json.obj(data);
        if (!Json.has(r, "converted_amount")) {
            return;
        }
        String from = Json.str(r, "from_currency");
        String to = Json.str(r, "to_currency");
        LinearLayout card = paddedCard(c);
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(UiKit.iconCircle(c, R.drawable.ic_biz_wallet, 48, false));
        LinearLayout texts = new LinearLayout(c);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(UiKit.text(c, Json.money(Json.num(r, "amount"), from) + " =", 14f, R.color.traveller_text_muted, false));
        TextView big = UiKit.text(c, Json.money(Json.num(r, "converted_amount"), to), 24f, R.color.traveller_text_dark, true);
        big.setPadding(0, UiKit.dp(c, 2), 0, 0);
        texts.addView(big);
        row.addView(texts, weighted(UiKit.dp(c, 14)));
        card.addView(row);
        double rate = Json.num(r, "rate");
        if (rate > 0) {
            TextView rateLine = UiKit.caption(c, getString(R.string.ix_ai_rate, Json.money(rate, "KHR")));
            ((LinearLayout.LayoutParams) rateLine.getLayoutParams()).topMargin = UiKit.dp(c, 12);
            card.addView(rateLine);
        }
        results.addView(UiKit.groupLabel(c, getString(R.string.ix_ai_result), true));
        results.addView(card);
    }

    private void renderSearch(@NonNull Context c, @NonNull JsonElement data) {
        List<JsonObject> found = Json.list(data, "results", "data", "items");
        JsonObject o = Json.obj(data);
        if (found.isEmpty()) {
            if (o != null && Json.has(o, "count")) {
                results.addView(messageCard(c, getString(R.string.ix_ai_no_result), null));
            }
            return;
        }
        results.addView(UiKit.groupLabel(c, getString(R.string.ix_ai_results_count, found.size()), true));
        LinearLayout card = UiKit.groupCard(c);
        for (JsonObject item : found) {
            if (card.getChildCount() > 0) {
                card.addView(UiKit.groupDivider(c));
            }
            boolean event = "events".equalsIgnoreCase(Json.str(item, "category")) || Json.has(item, "typical_period");
            String meta = join(" · ", Json.str(item, "typical_period"), Json.str(item, "location", "province"));
            LinearLayout row = UiKit.iconRow(c, event ? R.drawable.ic_calendar : R.drawable.ic_location_pin,
                    local(item, "name"), meta, false);
            row.setGravity(Gravity.TOP);
            String description = local(item, "description");
            if (!description.isEmpty()) {
                LinearLayout texts = (LinearLayout) row.getChildAt(1);
                TextView d = UiKit.text(c, description, 12.5f, R.color.traveller_text_muted, false);
                d.setLineSpacing(UiKit.dp(c, 2), 1f);
                d.setMaxLines(3);
                d.setEllipsize(TextUtils.TruncateAt.END);
                d.setPadding(0, UiKit.dp(c, 5), 0, 0);
                texts.addView(d);
            }
            card.addView(row);
        }
        results.addView(card);
    }

    private void renderSummary(@NonNull Context c, @NonNull JsonElement data) {
        JsonObject s = Json.obj(data);
        String text = Json.str(s, "summary_text", "summary", "content");
        if (text.isEmpty()) {
            return;
        }
        LinearLayout card = paddedCard(c);
        TextView body = UiKit.text(c, markdownLite(text), 13.5f, R.color.traveller_text_dark, false);
        body.setLineSpacing(UiKit.dp(c, 4), 1f);
        card.addView(body);
        results.addView(UiKit.groupLabel(c, getString(R.string.ix_ai_result), true));
        results.addView(card);
    }

    /** **bold** → bold; drops "#" headings marks and empty "Label: N/A" lines the AI leaves in. */
    @VisibleForTesting
    static CharSequence markdownLite(@NonNull String raw) {
        SpannableStringBuilder out = new SpannableStringBuilder();
        for (String line : raw.split("\n")) {
            String l = line.replaceFirst("^#+\\s*", "").trim();
            String plain = l.replace("**", "").trim();
            if (plain.endsWith(":") || plain.endsWith(": N/A") || plain.endsWith(":N/A")) {
                continue;
            }
            if (out.length() > 0) {
                out.append('\n');
            }
            if (l.isEmpty()) {
                continue;
            }
            Matcher m = BOLD.matcher(l);
            int last = 0;
            while (m.find()) {
                out.append(l, last, m.start());
                int start = out.length();
                out.append(m.group(1));
                out.setSpan(new StyleSpan(Typeface.BOLD), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                last = m.end();
            }
            out.append(l.substring(last));
        }
        // Collapse runs of blank lines left by skipped items.
        String flat = out.toString();
        while (flat.contains("\n\n\n")) {
            int i = flat.indexOf("\n\n\n");
            out.delete(i, i + 1);
            flat = out.toString();
        }
        return out;
    }

    // ------------------------------------------------------------------ small views

    private LinearLayout paddedCard(Context c) {
        LinearLayout card = UiKit.groupCard(c);
        int pad = UiKit.dp(c, 16);
        card.setPadding(pad, pad, pad, pad);
        ((LinearLayout.LayoutParams) card.getLayoutParams()).bottomMargin = UiKit.dp(c, 10);
        return card;
    }

    private View loadingCard(Context c) {
        LinearLayout card = paddedCard(c);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        ((LinearLayout.LayoutParams) card.getLayoutParams()).topMargin = UiKit.dp(c, 6);
        ProgressBar spinner = new ProgressBar(c);
        spinner.setIndeterminateTintList(ColorStateList.valueOf(ContextCompat.getColor(c, R.color.traveller_navy)));
        card.addView(spinner, new LinearLayout.LayoutParams(UiKit.dp(c, 22), UiKit.dp(c, 22)));
        card.addView(UiKit.text(c, getString(R.string.ix_ai_thinking), 13f, R.color.traveller_text_muted, false),
                weighted(UiKit.dp(c, 12)));
        return card;
    }

    private View messageCard(Context c, String message, @Nullable Runnable retry) {
        LinearLayout card = paddedCard(c);
        ((LinearLayout.LayoutParams) card.getLayoutParams()).topMargin = UiKit.dp(c, 6);
        card.addView(UiKit.text(c, message, 13.5f, R.color.traveller_text_muted, false));
        if (retry != null) {
            TextView link = UiKit.text(c, getString(R.string.ix_tools_try_again), 13.5f, R.color.app_dialog_accent, true);
            link.setPadding(0, UiKit.dp(c, 10), UiKit.dp(c, 12), 0);
            link.setMinHeight(UiKit.dp(c, 36));
            link.setGravity(Gravity.CENTER_VERTICAL);
            link.setOnClickListener(v -> retry.run());
            card.addView(link);
        }
        return card;
    }

    private static LinearLayout.LayoutParams weighted(int marginStart) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMarginStart(marginStart);
        return lp;
    }

    // ------------------------------------------------------------------ helpers

    /** The Khmer field ({@code key_km}) when the app is in Khmer and it exists. */
    private String local(JsonObject o, String key) {
        boolean khmer = "km".equals(getResources().getConfiguration().locale.getLanguage());
        return khmer ? Json.str(o, key + "_km", key) : Json.str(o, key);
    }

    private String priceLabel(JsonObject p) {
        if (!Json.has(p, "price", "estimated_cost_usd")) {
            return "";
        }
        double price = Json.num(p, "estimated_cost_usd", "price");
        return price > 0 ? Json.money(price, Json.str(p, "currency")) : getString(R.string.ix_free);
    }

    private String durationLabel(int minutes) {
        if (minutes < 60) {
            return getString(R.string.ix_ai_minutes, minutes);
        }
        double hours = minutes / 60d;
        String h = hours == Math.rint(hours) ? String.valueOf((int) hours) : String.format(Locale.US, "%.1f", hours);
        return getString(R.string.ix_ai_hours, h);
    }

    private void open(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException e) {
            ActionMessage.showInfo(this, getString(R.string.parity_no_app));
        }
    }

    private static String capitalize(String s) {
        return s == null || s.isEmpty() ? "" : s.substring(0, 1).toUpperCase(Locale.getDefault()) + s.substring(1);
    }

    private static String join(String separator, String... parts) {
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p != null && !p.isEmpty()) {
                if (sb.length() > 0) {
                    sb.append(separator);
                }
                sb.append(p);
            }
        }
        return sb.toString();
    }

    /** Whole number in [min, max]; empty yields {@code fallback}. Sets the field error when invalid. */
    @Nullable
    private Integer intIn(EditText input, int min, int max, @Nullable Integer fallback) {
        String raw = input.getText().toString().trim();
        input.setError(null);
        if (raw.isEmpty()) {
            return fallback;
        }
        try {
            int v = Integer.parseInt(raw);
            if (v >= min && v <= max) {
                return v;
            }
        } catch (NumberFormatException ignored) {
        }
        input.setError(getString(R.string.ix_ai_range_error, min, max));
        return null;
    }

    private static void putIfPresent(JsonObject body, String key, EditText input) {
        String v = input.getText().toString().trim();
        if (!v.isEmpty()) {
            body.addProperty(key, v);
        }
    }

    private void putInterests(JsonObject body) {
        JsonArray list = splitInterests(interests.getText().toString());
        if (list.size() > 0) {
            body.add("interests", list);
        }
    }

    /** "temples, food ,  beaches" → ["temples","food","beaches"]. */
    @VisibleForTesting
    static JsonArray splitInterests(@NonNull String raw) {
        JsonArray out = new JsonArray();
        for (String part : raw.split("[,;]")) {
            String t = part.trim();
            if (!t.isEmpty()) {
                out.add(t);
            }
        }
        return out;
    }

    @Override
    public void onDestroyView() {
        if (inFlight != null) {
            inFlight.cancel();
            inFlight = null;
        }
        toolChips.clear();
        super.onDestroyView();
    }
}
