package com.example.smarttourismapp.ui.traveller.ai;

import android.content.Context;
import android.os.Bundle;
import android.text.InputType;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.AiApiService;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.ui.traveller.base.BaseDetailFragment;
import com.example.smarttourismapp.ui.traveller.base.JsonViews;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.KeyboardUtils;
import com.example.smarttourismapp.utils.LocaleHelper;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;

/**
 * AI travel tools beside the chat: personalised recommendations ({@code travel/ai/recommendations}),
 * itinerary generation ({@code travel/ai/itineraries}), USD/KHR conversion
 * ({@code travel/ai/currency/convert}), knowledge search ({@code travel/ai/search}) and topic
 * summaries ({@code travel/ai/summary}). Inputs are checked against the backend's validation
 * rules before sending, and only one request runs at a time (the AI routes are rate limited).
 */
public class AiToolsFragment extends BaseDetailFragment {

    public static final String TOOL_RECOMMEND = "recommend";
    public static final String TOOL_ITINERARY = "itinerary";
    public static final String TOOL_CURRENCY = "currency";
    public static final String TOOL_SEARCH = "search";
    public static final String TOOL_SUMMARY = "summary";

    private static final String ARG_TOOL = "tool";
    private static final String[] BUDGETS = {"budget", "moderate", "luxury"};
    private static final String[] LENGTHS = {"short", "medium", "long"};

    private String tool = TOOL_RECOMMEND;
    private final List<TextView> toolChips = new ArrayList<>();

    // Form state survives switching tools within the screen.
    private EditText place;
    private EditText style;
    private EditText interests;
    private EditText days;
    private EditText amount;
    private EditText query;
    private String budget = "moderate";
    private String fromCurrency = "USD";
    private String length = "medium";

    private LinearLayout formCard;
    private LinearLayout resultCard;
    @Nullable
    private Call<JsonObject> inFlight;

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

        HorizontalScrollView scroll = new HorizontalScrollView(c);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = new LinearLayout(c);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chips.setPadding(0, 0, 0, UiKit.dp(c, 12));
        scroll.addView(chips);
        addToolChip(c, chips, TOOL_RECOMMEND, R.string.ix_ai_tool_recommend);
        addToolChip(c, chips, TOOL_ITINERARY, R.string.ix_ai_tool_itinerary);
        addToolChip(c, chips, TOOL_CURRENCY, R.string.ix_ai_tool_currency);
        addToolChip(c, chips, TOOL_SEARCH, R.string.ix_ai_tool_search);
        addToolChip(c, chips, TOOL_SUMMARY, R.string.ix_ai_tool_summary);
        content.addView(scroll);

        place = UiKit.input(c, null, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        style = UiKit.input(c, getString(R.string.ix_ai_style_hint), InputType.TYPE_CLASS_TEXT);
        interests = UiKit.input(c, getString(R.string.ix_ai_interests_hint), InputType.TYPE_CLASS_TEXT);
        days = UiKit.input(c, null, InputType.TYPE_CLASS_NUMBER);
        amount = UiKit.input(c, "100", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        query = UiKit.input(c, null, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);

        formCard = UiKit.card(c);
        content.addView(formCard);
        resultCard = UiKit.card(c);
        resultCard.setVisibility(android.view.View.GONE);
        content.addView(resultCard);
        renderForm();
    }

    private void addToolChip(Context c, LinearLayout row, String key, int label) {
        TextView chip = UiKit.chip(c, getString(label), key.equals(tool));
        chip.setOnClickListener(v -> {
            if (key.equals(tool)) {
                return;
            }
            tool = key;
            for (TextView t : toolChips) {
                UiKit.setChipSelected(t, t == chip);
            }
            resultCard.setVisibility(android.view.View.GONE);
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
                formCard.addView(UiKit.sectionTitle(c, getString(R.string.ix_ai_tool_itinerary)));
                field(c, R.string.ix_ai_destination, place, getString(R.string.ix_ai_destination_hint));
                field(c, R.string.ix_ai_days, days, "3");
                choice(c, R.string.ix_ai_budget, BUDGETS, budget, v -> budget = v);
                field(c, R.string.ix_ai_style, style, null);
                field(c, R.string.ix_ai_interests, interests, null);
                setPrimary(getString(R.string.ix_ai_generate), v -> run());
                break;
            case TOOL_CURRENCY:
                formCard.addView(UiKit.sectionTitle(c, getString(R.string.ix_ai_tool_currency)));
                field(c, R.string.ix_ai_amount, amount, null);
                choice(c, R.string.ix_ai_from, new String[]{"USD", "KHR"}, fromCurrency, v -> fromCurrency = v);
                formCard.addView(UiKit.caption(c, getString(R.string.ix_ai_currency_note)));
                setPrimary(getString(R.string.ix_ai_convert), v -> run());
                break;
            case TOOL_SEARCH:
                formCard.addView(UiKit.sectionTitle(c, getString(R.string.ix_ai_tool_search)));
                field(c, R.string.ix_ai_query, query, getString(R.string.ix_ai_query_hint));
                setPrimary(getString(R.string.ix_ai_search), v -> run());
                break;
            case TOOL_SUMMARY:
                formCard.addView(UiKit.sectionTitle(c, getString(R.string.ix_ai_tool_summary)));
                field(c, R.string.ix_ai_topic, query, getString(R.string.ix_ai_topic_hint));
                choice(c, R.string.ix_ai_length, LENGTHS, length, v -> length = v);
                setPrimary(getString(R.string.ix_ai_summarize), v -> run());
                break;
            default:
                formCard.addView(UiKit.sectionTitle(c, getString(R.string.ix_ai_tool_recommend)));
                field(c, R.string.ix_ai_province, place, getString(R.string.ix_ai_province_hint));
                choice(c, R.string.ix_ai_budget, BUDGETS, budget, v -> budget = v);
                field(c, R.string.ix_ai_style, style, null);
                field(c, R.string.ix_ai_interests, interests, null);
                field(c, R.string.ix_ai_trip_days, days, "3");
                setPrimary(getString(R.string.ix_ai_recommend), v -> run());
                break;
        }
    }

    private void field(Context c, int label, EditText input, @Nullable String hint) {
        formCard.addView(UiKit.label(c, getString(label)));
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
            TextView chip = UiKit.chip(c, choiceLabel(value), value.equals(selected));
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

    private String choiceLabel(String value) {
        switch (value) {
            case "budget": return getString(R.string.ix_ai_budget_low);
            case "moderate": return getString(R.string.ix_ai_budget_mid);
            case "luxury": return getString(R.string.ix_ai_budget_high);
            case "short": return getString(R.string.ix_ai_length_short);
            case "medium": return getString(R.string.ix_ai_length_medium);
            case "long": return getString(R.string.ix_ai_length_long);
            default: return value;
        }
    }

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
        switch (tool) {
            case TOOL_ITINERARY: call = ai.generateItinerary(body); break;
            case TOOL_CURRENCY: call = ai.convertCurrency(body); break;
            case TOOL_SEARCH: call = ai.search(body); break;
            case TOOL_SUMMARY: call = ai.summarize(body); break;
            default: call = ai.getRecommendations(body); break;
        }
        inFlight = call;
        setBusy(true);
        Context c = requireContext();
        resultCard.removeAllViews();
        resultCard.setVisibility(android.view.View.VISIBLE);
        resultCard.addView(UiKit.body(c, getString(R.string.ix_ai_thinking)));
        String toolAtStart = tool;
        JsonCall.enqueue(this, call, new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject response) {
                finish();
                if (!toolAtStart.equals(tool)) {
                    return;
                }
                resultCard.removeAllViews();
                resultCard.addView(UiKit.sectionTitle(c, getString(R.string.ix_ai_result)));
                int before = resultCard.getChildCount();
                JsonViews.render(resultCard, JsonCall.data(response));
                if (resultCard.getChildCount() == before) {
                    resultCard.addView(UiKit.body(c, getString(R.string.ix_ai_no_result)));
                }
                resultCard.addView(UiKit.caption(c, getString(R.string.ix_ai_disclaimer)));
            }

            @Override
            public void onError(@NonNull String message) {
                finish();
                resultCard.removeAllViews();
                resultCard.addView(UiKit.sectionTitle(c, getString(R.string.pay_error_title)));
                resultCard.addView(UiKit.body(c, message));
            }
        });
    }

    private void finish() {
        inFlight = null;
        setBusy(false);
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
                body.addProperty("budget", budget);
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
                    body.addProperty("length", length);
                    body.addProperty("language", LocaleHelper.getCurrentLanguageTag(requireContext()));
                }
                return body;
            }
            default: {
                Integer d = intIn(days, 1, 30, null);
                if (d == null && days.getError() != null) {
                    return null;
                }
                putIfPresent(body, "province", place);
                body.addProperty("budget", budget);
                putIfPresent(body, "travel_style", style);
                putInterests(body);
                if (d != null) {
                    body.addProperty("duration_days", d);
                }
                return body;
            }
        }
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
