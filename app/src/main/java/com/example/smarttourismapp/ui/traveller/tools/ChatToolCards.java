package com.example.smarttourismapp.ui.traveller.tools;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.model.ChatMessage;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Chat cards for the travel tools an assistant reply used ({@code data.tools[]}, shared with the
 * web chat): live weather, the exchange rate, transport options and events, each labelled live,
 * last reading or typical; and an "unavailable" card for a tool that failed, so the traveller
 * sees what is missing instead of an invented value. Itinerary and place results already have
 * their own cards and are skipped here.
 *
 * <p>Plain Java over {@link Labels}, so it is unit tested without Android.
 */
public final class ChatToolCards {

    /** Localised strings, from a Context in the app and a stub in tests. */
    public interface Labels {
        @NonNull
        String get(@StringRes int id, Object... args);

        boolean khmer();
    }

    private static final int MAX_LINES = 5;

    private ChatToolCards() {
    }

    @NonNull
    public static List<ChatMessage> build(@Nullable JsonArray tools, @NonNull Labels l, @NonNull String timestamp) {
        List<ChatMessage> cards = new ArrayList<>();
        if (tools == null) {
            return cards;
        }
        for (JsonElement el : tools) {
            JsonObject t = Json.obj(el);
            if (t == null) {
                continue;
            }
            String tool = Json.str(t, "tool");
            String status = Json.str(t, "status");
            ChatMessage card = null;
            if ("unavailable".equals(status) || "error".equals(status)) {
                card = unavailable(tool, Json.obj(t, "error"), l, timestamp);
            } else if ("ok".equals(status)) {
                JsonObject data = Json.obj(t, "data");
                boolean live = Json.bool(t, "is_live");
                switch (tool) {
                    case "weather": card = weather(data, l, timestamp); break;
                    case "currency": card = currency(data, l, timestamp); break;
                    case "transport": card = transport(data, Json.str(t, "source"), l, timestamp); break;
                    case "events": card = events(data, live, l, timestamp); break;
                    default: break; // itinerary / places / search / summary have their own rendering
                }
            }
            if (card != null) {
                cards.add(card);
            }
        }
        return cards;
    }

    @Nullable
    private static ChatMessage unavailable(String tool, @Nullable JsonObject error, Labels l, String timestamp) {
        int name = toolName(tool);
        if (name == 0) {
            return null;
        }
        String code = Json.str(error, "code");
        String message = l.get(ToolErrors.message(code.isEmpty() ? null : code, R.string.ix_tools_unavailable));
        return ChatMessage.aiTool(l.get(name), l.get(R.string.ix_chat_tool_unavailable), "", message, timestamp);
    }

    @StringRes
    static int toolName(String tool) {
        switch (tool == null ? "" : tool) {
            case "weather": return R.string.ix_tools_weather;
            case "currency": return R.string.ix_tools_currency;
            case "transport": return R.string.ix_tools_transport;
            case "events": return R.string.ix_tools_events;
            case "itinerary": return R.string.ix_ai_tool_itinerary;
            case "recommendations": return R.string.ix_ai_tool_recommend;
            case "search": return R.string.ix_ai_tool_search;
            case "summary": return R.string.ix_ai_tool_summary;
            default: return 0;
        }
    }

    @Nullable
    private static ChatMessage weather(@Nullable JsonObject w, Labels l, String timestamp) {
        JsonObject now = Json.obj(w, "current");
        if (now == null || !Json.has(now, "temperature_c")) {
            return null;
        }
        boolean km = l.khmer();
        String place = local(w, "province", km);
        String title = join(" · ", place, Math.round(Json.num(now, "temperature_c")) + "°C " + local(now, "condition", km));
        boolean live = !Json.bool(w, "stale") && !(w.has("is_real_time") && !Json.bool(w, "is_real_time"));
        String pill = l.get(live ? R.string.ix_chat_live : R.string.ix_chat_last_reading);

        List<String> lines = new ArrayList<>();
        List<String> facts = new ArrayList<>();
        if (Json.has(now, "humidity_percent")) {
            facts.add(l.get(R.string.ix_tools_humidity, (int) Math.round(Json.num(now, "humidity_percent"))));
        }
        if (Json.has(now, "rain_probability")) {
            facts.add(l.get(R.string.ix_tools_rain, (int) Math.round(Json.num(now, "rain_probability"))));
        }
        if (Json.has(now, "wind_speed_kmh")) {
            facts.add(l.get(R.string.ix_tools_wind, Math.round(Json.num(now, "wind_speed_kmh"))));
        }
        if (!facts.isEmpty()) {
            lines.add(String.join(" · ", facts));
        }
        String advice = km ? Json.str(w, "travel_advice_km", "travel_advice_en") : Json.str(w, "travel_advice_en", "travel_advice_km");
        if (!advice.isEmpty()) {
            lines.add(advice);
        }
        for (JsonObject day : first(Json.list(w.get("forecast")), 3)) {
            lines.add("• " + join(" · ", shortDate(Json.str(day, "date")),
                    Math.round(Json.num(day, "max_temp_c")) + "° / " + Math.round(Json.num(day, "min_temp_c")) + "°",
                    local(day, "condition", km)));
        }
        addSource(lines, Json.str(w, "source"), l);
        return ChatMessage.aiTool(l.get(R.string.ix_tools_weather), title, pill, String.join("\n", lines), timestamp);
    }

    @Nullable
    private static ChatMessage currency(@Nullable JsonObject r, Labels l, String timestamp) {
        double rate = Json.num(r, "rate", "exchange_rate");
        if (rate <= 0) {
            return null;
        }
        String title = Json.has(r, "converted_amount", "result")
                ? Json.money(Json.num(r, "amount"), Json.str(r, "from_currency", "from"))
                + " = " + Json.money(Math.round(Json.num(r, "converted_amount", "result") * 100d) / 100d,
                Json.str(r, "to_currency", "to"))
                : "1 USD = " + Json.money(Math.round(rate), "KHR");
        boolean live = !Json.bool(r, "stale") && !(r.has("is_real_time") && !Json.bool(r, "is_real_time"));
        List<String> lines = new ArrayList<>();
        // A real conversion also shows the rate; "$1 = ..." already is the rate.
        if (Json.has(r, "converted_amount", "result") && Json.num(r, "amount") != 1d) {
            lines.add("1 USD = " + Json.money(Math.round(rate), "KHR"));
        }
        addSource(lines, Json.str(r, "source"), l);
        return ChatMessage.aiTool(l.get(R.string.ix_tools_currency), title,
                l.get(live ? R.string.ix_chat_live : R.string.ix_chat_last_reading), String.join("\n", lines), timestamp);
    }

    @Nullable
    private static ChatMessage transport(@Nullable JsonObject t, String source, Labels l, String timestamp) {
        List<JsonObject> options = Json.list(t == null ? null : t.get("options"));
        if (options.isEmpty()) {
            return null;
        }
        boolean km = l.khmer();
        String origin = Json.str(t, "origin");
        String destination = Json.str(t, "destination");
        String title = origin.equalsIgnoreCase(destination) || destination.isEmpty()
                ? origin : l.get(R.string.ix_tools_route_title, origin, destination);
        List<String> lines = new ArrayList<>();
        for (JsonObject o : first(options, MAX_LINES)) {
            String mode = km ? Json.str(o, "type_km", "type") : Json.str(o, "type", "type_km");
            lines.add("• " + join(" — ", mode, join(" · ", Json.str(o, "pricing_model"), Json.str(o, "speed"))));
        }
        String advice = km ? Json.str(t, "advice_km", "advice_en") : Json.str(t, "advice_en", "advice_km");
        if (!advice.isEmpty()) {
            lines.add(advice);
        }
        addSource(lines, Json.str(t, "source", "verified_source").isEmpty() ? source : Json.str(t, "source", "verified_source"), l);
        return ChatMessage.aiTool(l.get(R.string.ix_tools_transport), title, l.get(R.string.ix_chat_typical_fares),
                String.join("\n", lines), timestamp);
    }

    @Nullable
    private static ChatMessage events(@Nullable JsonObject d, boolean live, Labels l, String timestamp) {
        if (d == null) {
            return null;
        }
        boolean km = l.khmer();
        List<String> lines = new ArrayList<>();
        // Festivals the question named come first; they only have typical timing.
        for (JsonObject e : first(Json.list(d.get("festival_guide")), 2)) {
            lines.add("• " + join(" — ", local(e, "name", km), Json.str(e, "typical_period"))
                    + " (" + l.get(R.string.ix_tools_event_typical) + ")");
        }
        for (JsonObject e : first(Json.list(d.get("events")), MAX_LINES - lines.size())) {
            String name = km ? Json.str(e, "name_km", "title", "name") : Json.str(e, "title", "name", "name_km");
            String when = dateRange(Json.str(e, "start_date"), Json.str(e, "end_date"));
            boolean dated = !when.isEmpty();
            if (!dated) {
                when = Json.str(e, "typical_period");
            }
            String line = "• " + join(" — ", name, join(" · ", when, Json.str(e, "location", "province")));
            lines.add(dated ? line : line + " (" + l.get(R.string.ix_tools_event_typical) + ")");
        }
        if (lines.isEmpty()) {
            return null;
        }
        return ChatMessage.aiTool(l.get(R.string.ix_tools_events), l.get(R.string.ix_chat_events_title),
                l.get(live ? R.string.ix_chat_calendar : R.string.ix_tools_event_typical), String.join("\n", lines), timestamp);
    }

    // ------------------------------------------------------------------ helpers

    private static void addSource(List<String> lines, String source, Labels l) {
        if (source != null && !source.isEmpty()) {
            lines.add(l.get(R.string.ix_ai_source, source));
        }
    }

    private static String local(@Nullable JsonObject o, String key, boolean km) {
        return km ? Json.str(o, key + "_km", key) : Json.str(o, key, key + "_km");
    }

    private static <T> List<T> first(List<T> list, int n) {
        return list.size() <= n ? list : list.subList(0, Math.max(0, n));
    }

    private static String join(String sep, String... parts) {
        StringBuilder out = new StringBuilder();
        for (String p : parts) {
            if (p != null && !p.trim().isEmpty()) {
                if (out.length() > 0) {
                    out.append(sep);
                }
                out.append(p.trim());
            }
        }
        return out.toString();
    }

    /** "2026-12-18" → "18 Dec"; the raw text when unreadable. */
    static String shortDate(String raw) {
        try {
            Date d = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(raw);
            return d == null ? raw : new SimpleDateFormat("EEE d MMM", Locale.getDefault()).format(d);
        } catch (ParseException | RuntimeException e) {
            return raw == null ? "" : raw;
        }
    }

    /** "2027-04-13".."2027-04-16" → "13 Apr – 16 Apr 2027"; "" without a readable start date. */
    static String dateRange(String start, String end) {
        SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        try {
            Date a = start == null || start.isEmpty() ? null : iso.parse(start);
            if (a == null) {
                return "";
            }
            SimpleDateFormat full = new SimpleDateFormat("d MMM yyyy", Locale.getDefault());
            Date b = end == null || end.isEmpty() ? null : iso.parse(end);
            if (b == null || b.equals(a)) {
                return full.format(a);
            }
            return new SimpleDateFormat("d MMM", Locale.getDefault()).format(a) + " – " + full.format(b);
        } catch (ParseException | RuntimeException e) {
            return "";
        }
    }
}
