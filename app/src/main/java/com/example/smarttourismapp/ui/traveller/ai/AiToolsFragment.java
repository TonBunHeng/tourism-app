package com.example.smarttourismapp.ui.traveller.ai;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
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
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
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
import com.example.smarttourismapp.ui.traveller.base.TravellerNav;
import com.example.smarttourismapp.ui.traveller.trips.SaveToTrip;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.ui.traveller.tools.ToolErrors;
import com.example.smarttourismapp.utils.Json;
import com.example.smarttourismapp.utils.KeyboardUtils;
import com.example.smarttourismapp.utils.LocaleHelper;
import com.example.smarttourismapp.utils.PdfBuilder;
import com.google.android.material.button.MaterialButton;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.OutputStream;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import retrofit2.Call;

/**
 * One AI travel tool per screen: personalised recommendations ({@code travel/ai/recommendations}),
 * itinerary generation ({@code travel/ai/itineraries}), USD/KHR conversion
 * ({@code travel/ai/currency/convert}), knowledge search ({@code travel/ai/search}) and topic
 * summaries ({@code travel/ai/summary}). Inputs are checked against the backend's validation
 * rules before sending, and only one request runs at a time (the AI routes are rate limited).
 * Opened without a tool, the screen is a menu that opens each tool on its own screen.
 *
 * <p>The itinerary sends a budget tier (budget, moderate or luxury) and the app's language; the
 * backend maps the tier to a travel style. Failures carry an {@code error.code} and are shown with
 * {@link ToolErrors}: the backend has no canned fallback answers, so an error is never a fake plan.
 */
public class AiToolsFragment extends BaseDetailFragment {

    public static final String TOOL_RECOMMEND = "recommend";
    public static final String TOOL_ITINERARY = "itinerary";
    public static final String TOOL_CURRENCY = "currency";
    public static final String TOOL_SEARCH = "search";
    public static final String TOOL_SUMMARY = "summary";

    private static final String ARG_TOOL = "tool";
    private static final String STATE_SAVABLE = "savable";
    private static final String STATE_SAVABLE_TOOL = "savable_tool";
    private static final Pattern BOLD = Pattern.compile("\\*\\*(.+?)\\*\\*");
    /**
     * A "Label:" line with nothing after it, or only N/A. Khmer text uses its own colon (៖),
     * so both are matched.
     */
    private static final Pattern EMPTY_FIELD = Pattern.compile("(?i).*[:៖]\\s*(n/?a|-)?\\s*");

    private String tool = TOOL_RECOMMEND;
    /** No tool was given: show the list of tools instead of a form. */
    private boolean menu;

    private EditText place;
    private EditText style;
    private EditText interests;
    private EditText days;
    private EditText amount;
    private EditText query;
    private String fromCurrency = "USD";
    private String budgetTier = "moderate";

    private LinearLayout formCard;
    private LinearLayout results;
    @Nullable
    private Call<JsonObject> inFlight;

    // The last itinerary or recommendations shown, kept so they can be saved as a PDF.
    @Nullable
    private JsonElement savable;
    @Nullable
    private String savableTool;
    private boolean saving;
    /** Trip length asked for in the last request; recommended places are spread over it. */
    private int requestDays = 1;
    private int savableDays = 1;

    /** Lets the traveller pick where the PDF goes (Downloads, Drive, ...); needs no storage permission. */
    private final ActivityResultLauncher<String> createPdf = registerForActivityResult(
            new ActivityResultContracts.CreateDocument("application/pdf"), this::writePdf);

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

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String given = getArguments() == null ? null : getArguments().getString(ARG_TOOL);
        menu = given == null;
        if (given != null) {
            tool = given;
        }
        // The file picker may outlive this instance (rotation, low memory); keep what it is saving.
        if (savedInstanceState != null && savedInstanceState.getString(STATE_SAVABLE) != null) {
            try {
                savable = com.google.gson.JsonParser.parseString(savedInstanceState.getString(STATE_SAVABLE));
                savableTool = savedInstanceState.getString(STATE_SAVABLE_TOOL);
            } catch (RuntimeException ignored) {
                savable = null;
            }
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (savable != null) {
            outState.putString(STATE_SAVABLE, savable.toString());
            outState.putString(STATE_SAVABLE_TOOL, savableTool);
        }
    }

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(menu ? R.string.ix_ai_tools_title : toolName(tool));
    }

    @Override
    protected boolean refreshable() {
        return false;
    }

    @Override
    protected void load() {
        Context c = requireContext();
        content.removeAllViews();
        if (menu) {
            setPrimary(null, null);
            renderMenu(c);
            return;
        }
        place = UiKit.input(c, null, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        style = UiKit.input(c, getString(R.string.ix_ai_style_hint), InputType.TYPE_CLASS_TEXT);
        interests = UiKit.input(c, getString(R.string.ix_ai_interests_hint), InputType.TYPE_CLASS_TEXT);
        days = UiKit.input(c, null, InputType.TYPE_CLASS_NUMBER);
        amount = UiKit.input(c, "100", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        query = UiKit.input(c, null, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);

        formCard = paddedCard(c);
        ((LinearLayout.LayoutParams) formCard.getLayoutParams()).topMargin = UiKit.dp(c, 4);
        content.addView(formCard);
        results = new LinearLayout(c);
        results.setOrientation(LinearLayout.VERTICAL);
        content.addView(results);
        renderForm();
    }

    // ------------------------------------------------------------------ menu & form

    /** The tools as rows, each opening its own screen. */
    private void renderMenu(Context c) {
        LinearLayout card = UiKit.groupCard(c);
        ((LinearLayout.LayoutParams) card.getLayoutParams()).topMargin = UiKit.dp(c, 4);
        addMenuRow(card, TOOL_RECOMMEND, R.drawable.ic_ai_sparkle, R.string.ix_ai_desc_recommend);
        addMenuRow(card, TOOL_ITINERARY, R.drawable.ic_calendar, R.string.ix_ai_desc_itinerary);
        addMenuRow(card, TOOL_SEARCH, R.drawable.ic_search, R.string.ix_ai_desc_search);
        addMenuRow(card, TOOL_SUMMARY, R.drawable.ic_document, R.string.ix_ai_desc_summary);
        addMenuRow(card, TOOL_CURRENCY, R.drawable.ic_biz_wallet, R.string.ix_ai_currency_note);
        content.addView(card);
    }

    private void addMenuRow(LinearLayout card, String key, @DrawableRes int icon, @StringRes int hint) {
        Context c = card.getContext();
        if (card.getChildCount() > 0) {
            card.addView(UiKit.groupDivider(c));
        }
        LinearLayout row = UiKit.iconRow(c, icon, getString(toolName(key)), getString(hint), false);
        row.addView(UiKit.chevron(c));
        UiKit.makeTappable(row, v -> TravellerNav.push(this, newInstance(key)));
        card.addView(row);
    }

    @StringRes
    private static int toolName(String key) {
        switch (key) {
            case TOOL_ITINERARY: return R.string.ix_ai_tool_itinerary;
            case TOOL_CURRENCY: return R.string.ix_ai_tool_currency;
            case TOOL_SEARCH: return R.string.ix_ai_tool_search;
            case TOOL_SUMMARY: return R.string.ix_ai_tool_summary;
            default: return R.string.ix_ai_tool_recommend;
        }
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
                choiceSpaced(c, R.string.ix_ai_budget_tier, new String[]{"budget", "moderate", "luxury"},
                        new String[]{getString(R.string.ix_ai_tier_budget), getString(R.string.ix_ai_tier_moderate),
                                getString(R.string.ix_ai_tier_luxury)}, budgetTier, v -> budgetTier = v);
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

    /** The screen title already names the tool; no subtitle is shown under it. */
    private void formHeader(Context c, @DrawableRes int icon, @StringRes int title, @StringRes int description) {
        setHeaderSubtitle(null);
    }

    private void field(Context c, int label, EditText input, @Nullable String hint, boolean first) {
        TextView l = UiKit.label(c, getString(label));
        ((LinearLayout.LayoutParams) l.getLayoutParams()).topMargin = UiKit.dp(c, first ? 0 : 14);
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

    /** Like {@link #choice}, with display labels for the values and space above. */
    private void choiceSpaced(Context c, int label, String[] values, String[] labels, String selected, OnChoice listener) {
        TextView l = UiKit.label(c, getString(label));
        ((LinearLayout.LayoutParams) l.getLayoutParams()).topMargin = UiKit.dp(c, 14);
        formCard.addView(l);
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        List<TextView> chips = new ArrayList<>();
        for (int i = 0; i < values.length; i++) {
            String value = values[i];
            TextView chip = UiKit.chip(c, labels[i], value.equals(selected));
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
        requestDays = Math.max(1, Json.integer(body, "duration_days", "days"));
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
        savable = null;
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
                // Only the itinerary and recommendation layouts are worth keeping; the raw
                // fallback below has no shape to lay out on paper.
                boolean canSave = results.getChildCount() > 0
                        && (TOOL_ITINERARY.equals(toolAtStart) || TOOL_RECOMMEND.equals(toolAtStart));
                if (canSave) {
                    savable = data;
                    savableTool = toolAtStart;
                    savableDays = requestDays;
                    results.addView(saveActions(c), 0);
                }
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
                onError(message, null);
            }

            @Override
            public void onError(@NonNull String message, @Nullable String code) {
                finish();
                if (!toolAtStart.equals(tool)) {
                    return;
                }
                results.removeAllViews();
                // A known code has its own message; otherwise keep useful validation text.
                String text = code != null ? getString(ToolErrors.message(code, R.string.ix_ai_unavailable))
                        : friendlyError(message);
                results.addView(messageCard(c, text,
                        ToolErrors.retryable(code) ? () -> send(call.clone(), renderer) : null));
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
                body.addProperty("budget", budgetTier);
                putIfPresent(body, "travel_style", style);
                putInterests(body);
                body.addProperty("language", LocaleHelper.getCurrentLanguageTag(requireContext()));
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
            String meta = placeMeta(p);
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

            String description = placeDescription(p);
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
        summary.addView(UiKit.text(c, planTitle(plan), 17f, R.color.traveller_text_dark, true));
        TextView m = UiKit.text(c, planMeta(plan, dayList.size()), 12.5f, R.color.traveller_text_hint, false);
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
            String facts = activityFacts(a);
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

    /**
     * Structured summary (title, description, facts[{label, value}], source) when the service
     * sends it; the markdown text otherwise. "found": false shows the service's not-found line.
     */
    private void renderSummary(@NonNull Context c, @NonNull JsonElement data) {
        JsonObject s = Json.obj(data);
        String text = Json.str(s, "summary_text", "summary", "content");
        if (s != null && s.has("found") && !Json.bool(s, "found")) {
            results.addView(messageCard(c, text.isEmpty() ? getString(R.string.ix_ai_no_result) : text, null));
            return;
        }
        List<JsonObject> facts = Json.list(s == null ? null : s.get("facts"));
        if (!facts.isEmpty()) {
            LinearLayout card = paddedCard(c);
            card.addView(UiKit.text(c, Json.str(s, "title", "topic"), 17f, R.color.traveller_text_dark, true));
            String description = Json.str(s, "description");
            if (!description.isEmpty()) {
                TextView d = UiKit.text(c, description, 13.5f, R.color.traveller_text_muted, false);
                d.setLineSpacing(UiKit.dp(c, 3), 1f);
                d.setPadding(0, UiKit.dp(c, 8), 0, UiKit.dp(c, 4));
                card.addView(d);
            }
            for (JsonObject f : facts) {
                UiKit.addInfo(card, Json.str(f, "label"), Json.str(f, "value"));
            }
            String source = Json.str(s, "source");
            if (!source.isEmpty()) {
                TextView src = UiKit.caption(c, getString(R.string.ix_ai_source, source));
                ((LinearLayout.LayoutParams) src.getLayoutParams()).topMargin = UiKit.dp(c, 10);
                card.addView(src);
            }
            results.addView(UiKit.groupLabel(c, getString(R.string.ix_ai_result), true));
            results.addView(card);
            return;
        }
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

    /** True for a "Label:" / "Label៖" line whose value is missing or N/A. */
    @VisibleForTesting
    static boolean isEmptyField(@NonNull String line) {
        return EMPTY_FIELD.matcher(line.replace("**", "").trim()).matches();
    }

    /** **bold** → bold; drops "#" headings marks and empty "Label: N/A" lines the AI leaves in. */
    @VisibleForTesting
    static CharSequence markdownLite(@NonNull String raw) {
        SpannableStringBuilder out = new SpannableStringBuilder();
        for (String line : raw.split("\n")) {
            String l = line.replaceFirst("^#+\\s*", "").trim();
            String plain = l.replace("**", "").trim();
            if (isEmptyField(plain)) {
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

    // ------------------------------------------------------------------ save to trip / PDF

    /** "Save to trip" and "Save as PDF", side by side above the result. */
    private View saveActions(Context c) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = UiKit.dp(c, 10);
        row.setLayoutParams(rlp);

        MaterialButton trip = actionButton(c, R.string.ix_ai_save_trip, R.drawable.ic_profile_map, true);
        trip.setOnClickListener(v -> {
            if (savable == null) {
                return;
            }
            try {
                JsonObject newTrip = TOOL_ITINERARY.equals(savableTool)
                        ? tripFromItinerary(Json.obj(savable)) : tripFromRecommendations(savable);
                SaveToTrip.start(this, newTrip);
            } catch (RuntimeException e) {
                ActionMessage.showError(this, getString(R.string.ix_ai_no_result));
            }
        });
        MaterialButton pdf = actionButton(c, R.string.ix_ai_save_pdf, R.drawable.ic_document, false);
        pdf.setOnClickListener(v -> {
            if (!saving && savable != null) {
                try {
                    createPdf.launch(pdfFileName());
                } catch (ActivityNotFoundException e) {
                    ActionMessage.showInfo(this, getString(R.string.parity_no_app));
                }
            }
        });
        row.addView(trip, weighted(0));
        row.addView(pdf, weighted(UiKit.dp(c, 10)));
        return row;
    }

    private MaterialButton actionButton(Context c, @StringRes int label, @DrawableRes int icon, boolean primary) {
        MaterialButton b = UiKit.button(c, getString(label), primary);
        b.setIconResource(icon);
        b.setIconSize(UiKit.dp(c, 18));
        b.setIconTint(ColorStateList.valueOf(primary ? android.graphics.Color.WHITE
                : ContextCompat.getColor(c, R.color.app_dialog_accent)));
        b.setIconGravity(MaterialButton.ICON_GRAVITY_TEXT_START);
        b.setIconPadding(UiKit.dp(c, 6));
        b.setMaxLines(1);
        b.setEllipsize(TextUtils.TruncateAt.END);
        b.setPadding(UiKit.dp(c, 12), 0, UiKit.dp(c, 12), 0);
        return b;
    }

    /** The generated plan as a new trip: one stop per activity, on its own day. */
    private JsonObject tripFromItinerary(@NonNull JsonObject plan) {
        JsonObject trip = new JsonObject();
        trip.addProperty("title", SaveToTrip.cut(planTitle(plan), 150));
        String destination = Json.str(plan, "destination", "primary_destination");
        if (destination.isEmpty() && place != null) {
            destination = place.getText().toString().trim();
        }
        if (!destination.isEmpty()) {
            trip.addProperty("destination", SaveToTrip.cut(destination, 150));
        }
        int travellers = Json.integer(plan, "travelers");
        if (travellers >= 1 && travellers <= 50) {
            trip.addProperty("travelers", travellers);
        }
        JsonObject budget = Json.obj(plan, "budget", "estimated_budget");
        double total = Json.num(budget, "total_usd", "total");
        String currency = Json.str(budget, "currency");
        if (total > 0) {
            trip.addProperty("budget", Math.round(total * 100d) / 100d);
            trip.addProperty("currency", Json.has(budget, "total_usd") || currency.isEmpty() ? "USD" : currency);
        }
        trip.addProperty("status", "planning");
        StringBuilder notes = new StringBuilder(Json.str(plan, "recommendation_note"));
        for (String tip : Json.strings(plan, "practical_tips", "tips")) {
            notes.append(notes.length() > 0 ? "\n• " : "• ").append(tip);
        }
        if (notes.length() > 0) {
            trip.addProperty("notes", SaveToTrip.cut(notes.toString(), 2000));
        }

        List<JsonObject> stops = new ArrayList<>();
        List<JsonObject> dayList = Json.list(plan.get("days"));
        for (int d = 0; d < dayList.size(); d++) {
            JsonObject day = dayList.get(d);
            int number = Json.integer(day, "day");
            for (JsonObject a : Json.list(day, "activities", "items")) {
                String cost = Json.str(a, "cost", "estimated_cost");
                String notesText = join("\n", Json.str(a, "description"),
                        join(" · ", Json.str(a, "transport", "transportation"), cost.matches("[0-9.]+") ? "" : cost));
                stops.add(SaveToTrip.stop(number > 0 ? number : d + 1, Json.str(a, "title", "activity", "place"),
                        Json.str(a, "time"), SaveToTrip.parseCost(cost), SaveToTrip.parseMinutes(Json.str(a, "duration")),
                        notesText));
            }
        }
        trip.add("itineraries", SaveToTrip.array(stops));
        return trip;
    }

    /** The recommended places as a trip, spread in order over the days that were asked for. */
    private JsonObject tripFromRecommendations(@NonNull JsonElement data) {
        List<JsonObject> places = Json.list(data, "recommendations", "data", "items", "results");
        String where = place == null ? "" : place.getText().toString().trim();
        JsonObject trip = new JsonObject();
        trip.addProperty("title", SaveToTrip.cut(join(" - ", getString(R.string.ix_ai_pdf_recommend_title), where), 150));
        if (!where.isEmpty()) {
            trip.addProperty("destination", SaveToTrip.cut(where, 150));
        }
        trip.addProperty("status", "planning");
        int dayCount = Math.max(1, Math.min(savableDays, places.size()));
        List<JsonObject> stops = new ArrayList<>();
        for (int i = 0; i < places.size(); i++) {
            JsonObject p = places.get(i);
            int day = i * dayCount / places.size() + 1;
            String best = Json.str(p, "best_time");
            String notesText = join("\n", placeMeta(p), placeDescription(p),
                    best.isEmpty() ? "" : getString(R.string.ix_ai_best_time, best));
            stops.add(SaveToTrip.stop(day, local(p, "name"), "", Json.num(p, "estimated_cost_usd", "price"),
                    Json.integer(p, "estimated_visit_minutes"), notesText));
        }
        trip.add("itineraries", SaveToTrip.array(stops));
        return trip;
    }

    /** Lays the saved result out and writes it to {@code uri} off the main thread. */
    private void writePdf(@Nullable Uri uri) {
        if (uri == null) {
            return; // picker cancelled
        }
        PdfBuilder pdf = null;
        if (savable != null && savableTool != null) {
            try {
                pdf = TOOL_ITINERARY.equals(savableTool) ? itineraryPdf(savable) : recommendationsPdf(savable);
            } catch (RuntimeException ignored) {
                // Unexpected payload shape: reported below like any other failure.
            }
        }
        Context app = requireContext().getApplicationContext();
        if (pdf == null) {
            deleteQuietly(app, uri);
            ActionMessage.showError(this, getString(R.string.ix_ai_pdf_failed));
            return;
        }
        saving = true;
        PdfBuilder document = pdf;
        new Thread(() -> {
            boolean ok = false;
            try (OutputStream out = app.getContentResolver().openOutputStream(uri)) {
                if (out != null) {
                    document.writeTo(out);
                    ok = true;
                }
            } catch (Exception ignored) {
                // Reported below.
            }
            if (!ok) {
                deleteQuietly(app, uri);
            }
            boolean success = ok;
            new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                saving = false;
                if (!isAdded()) {
                    return;
                }
                if (success) {
                    ActionMessage.showSuccessWithAction(this, null, getString(R.string.ix_ai_pdf_saved),
                            getString(R.string.ix_ai_pdf_open), () -> openPdf(uri));
                } else {
                    ActionMessage.showError(this, getString(R.string.ix_ai_pdf_failed));
                }
            });
        }, "ai-tools-pdf").start();
    }

    /** Removes the empty file the picker created when writing failed. */
    private static void deleteQuietly(Context c, Uri uri) {
        try {
            android.provider.DocumentsContract.deleteDocument(c.getContentResolver(), uri);
        } catch (Exception ignored) {
            // Not every provider supports deletion; an empty file is left behind.
        }
    }

    private void openPdf(Uri uri) {
        Intent view = new Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/pdf")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(view);
        } catch (ActivityNotFoundException e) {
            ActionMessage.showInfo(this, getString(R.string.parity_no_app));
        }
    }

    /** "Itinerary - Siem Reap.pdf"; characters file systems reject are dropped. */
    private String pdfFileName() {
        String subject = "";
        if (TOOL_ITINERARY.equals(savableTool) && savable != null) {
            subject = planTitle(Json.obj(savable));
        } else if (place != null) {
            subject = place.getText().toString().trim();
        }
        String kind = getString(TOOL_ITINERARY.equals(savableTool) ? R.string.ix_ai_tool_itinerary : R.string.ix_ai_pdf_recommend_title);
        String name = join(" - ", kind, subject).replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]+", " ").replaceAll("\\s+", " ").trim();
        if (name.length() > 80) {
            name = name.substring(0, 80).trim();
        }
        return (name.isEmpty() ? "AI travel plan" : name) + ".pdf";
    }

    private PdfBuilder newPdf() {
        PdfBuilder pdf = new PdfBuilder(getString(R.string.app_name) + " · " + getString(R.string.ix_ai_tools_title));
        String date = DateFormat.getDateInstance(DateFormat.LONG, Locale.getDefault()).format(new Date());
        pdf.note(getString(R.string.ix_ai_pdf_generated, date));
        pdf.space(6f);
        return pdf;
    }

    private PdfBuilder itineraryPdf(@NonNull JsonElement data) {
        JsonObject plan = Json.obj(data);
        List<JsonObject> dayList = Json.list(plan.get("days"));
        PdfBuilder pdf = newPdf();
        pdf.title(planTitle(plan));
        pdf.subtitle(planMeta(plan, dayList.size()));
        String note = Json.str(plan, "recommendation_note");
        if (!note.isEmpty()) {
            pdf.space(6f).text(note);
        }

        for (JsonObject day : dayList) {
            String dayLabel = getString(R.string.ix_tools_day_n, Json.integer(day, "day"));
            pdf.heading(join(" — ", dayLabel, Json.str(day, "theme", "title")));
            List<JsonObject> stops = Json.list(day, "activities", "items");
            for (int i = 0; i < stops.size(); i++) {
                JsonObject a = stops.get(i);
                if (i > 0) {
                    pdf.divider();
                }
                pdf.label(Json.str(a, "time"));
                pdf.subheading(Json.str(a, "title", "activity", "place"));
                pdf.text(Json.str(a, "description"));
                pdf.muted(activityFacts(a));
            }
        }

        JsonObject budget = Json.obj(plan, "budget", "estimated_budget");
        if (budget != null && Json.has(budget, "total", "total_usd")) {
            pdf.heading(getString(R.string.ix_ai_budget_title));
            budgetPdfRow(pdf, R.string.ix_ai_budget_transport, budget, "transportation", false);
            budgetPdfRow(pdf, R.string.ix_ai_budget_stay, budget, "accommodation", false);
            budgetPdfRow(pdf, R.string.ix_ai_budget_food, budget, "food", false);
            budgetPdfRow(pdf, R.string.ix_ai_budget_activities, budget, "activities", false);
            budgetPdfRow(pdf, R.string.ix_ai_budget_other, budget, "other", false);
            pdf.divider();
            budgetPdfRow(pdf, R.string.ix_ai_budget_total, budget, Json.has(budget, "total_usd") ? "total_usd" : "total", true);
            if (Json.num(budget, "total_khr") > 0) {
                pdf.row("", "≈ " + Json.money(Json.num(budget, "total_khr"), "KHR"), false);
            }
        }

        List<String> tips = Json.strings(plan, "practical_tips", "tips");
        if (!tips.isEmpty()) {
            pdf.heading(getString(R.string.ix_ai_tips));
            for (String tip : tips) {
                pdf.bullet(tip);
            }
        }
        pdf.space(16f).note(getString(R.string.ix_ai_disclaimer));
        return pdf;
    }

    private void budgetPdfRow(PdfBuilder pdf, @StringRes int label, JsonObject budget, String key, boolean total) {
        if (Json.has(budget, key)) {
            pdf.row(getString(label), Json.money(Json.num(budget, key), Json.str(budget, "currency")), total);
        }
    }

    private PdfBuilder recommendationsPdf(@NonNull JsonElement data) {
        List<JsonObject> places = Json.list(data, "recommendations", "data", "items", "results");
        PdfBuilder pdf = newPdf();
        pdf.title(getString(R.string.ix_ai_pdf_recommend_title));
        String where = place == null ? "" : place.getText().toString().trim();
        pdf.subtitle(join(" · ", getString(R.string.ix_ai_places_count, places.size()), where));

        for (int i = 0; i < places.size(); i++) {
            JsonObject p = places.get(i);
            String name = (i + 1) + ". " + local(p, "name");
            if (Json.has(p, "match_score")) {
                name += "  (" + getString(R.string.ix_ai_match, (int) Math.round(Json.num(p, "match_score"))) + ")";
            }
            pdf.heading(name);
            pdf.muted(placeMeta(p));
            pdf.space(2f).text(placeDescription(p));
            int minutes = Json.integer(p, "estimated_visit_minutes");
            pdf.muted(join(" · ", priceLabel(p), minutes > 0 ? durationLabel(minutes) : ""));
            String best = Json.str(p, "best_time");
            if (!best.isEmpty()) {
                pdf.muted(getString(R.string.ix_ai_best_time, best));
            }
            String maps = Json.str(p, "google_maps_url");
            if (maps.startsWith("https://") || maps.startsWith("http://")) {
                pdf.note(maps);
            }
        }
        pdf.space(16f).note(getString(R.string.ix_ai_disclaimer));
        return pdf;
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

    private static String planTitle(@Nullable JsonObject plan) {
        String title = Json.str(plan, "title");
        return title.isEmpty() ? Json.str(plan, "destination", "primary_destination") : title;
    }

    /** "3-day plan · Siem Reap · 2 people"; the destination is left out when it is already the title. */
    private String planMeta(@NonNull JsonObject plan, int dayCount) {
        int length = Json.integer(plan, "duration_days", "duration");
        if (length <= 0) {
            length = dayCount;
        }
        int travellers = Json.integer(plan, "travelers");
        String destination = Json.str(plan, "title").isEmpty() ? "" : Json.str(plan, "destination", "primary_destination");
        return join(" · ", getString(R.string.ix_ai_plan_days, length), destination,
                travellers > 0 ? getString(R.string.ix_tools_route_people, travellers) : "");
    }

    /** "Tuk-tuk · $5.00 · 2 hours" for one stop of a day. */
    private String activityFacts(@NonNull JsonObject a) {
        String cost = Json.str(a, "cost", "estimated_cost");
        if (cost.matches("[0-9.]+")) {
            double value = Json.num(a, "cost", "estimated_cost");
            cost = value > 0 ? Json.money(value, "USD") : getString(R.string.ix_free);
        }
        return join(" · ", Json.str(a, "transport", "transportation"), cost, Json.str(a, "duration"));
    }

    private String placeMeta(@NonNull JsonObject p) {
        return join(" · ", capitalize(Json.str(p, "category")), local(p, "province"));
    }

    private String placeDescription(@NonNull JsonObject p) {
        String description = local(p, "description");
        return description.isEmpty() ? Json.str(p, "highlight", "summary") : description;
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
        super.onDestroyView();
    }
}
