package com.example.smarttourismapp.ui.traveller.base;

import android.content.Context;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Renders a JSON payload of unknown shape as readable rows. The AI/utility endpoints
 * ({@code travel/weather}, {@code travel/transport}, {@code travel/ai/recommendations}, ...)
 * return whatever the AI service produced, or Laravel's fallback when it is offline, and the two
 * differ. Rather than guess one schema, the screens show every field the server sent:
 * scalars as label/value rows, long text as paragraphs, lists of objects as entries.
 */
public final class JsonViews {

    private static final int MAX_DEPTH = 4;
    private static final int LONG_TEXT = 48;
    private static final int MAX_LIST_ITEMS = 30;

    /** Bookkeeping fields that mean nothing to a traveller. */
    private static final Set<String> HIDDEN = new HashSet<>(Arrays.asList(
            "id", "success", "status_code", "created_at", "updated_at", "deleted_at", "cache_key",
            "raw", "debug", "trace", "meta", "pagination", "links", "image_url", "imageUrl", "thumbnail",
            "latitude", "longitude", "lat", "lng", "slug", "google_maps_api_key", "mapbox_api_key",
            "weather_api_key"));

    /** Keys whose value is the main text of an entry and reads best as its heading. */
    private static final String[] HEADING_KEYS = {"name", "title", "mode", "activity", "place", "day", "label", "query"};

    private JsonViews() {
    }

    /** Adds rows for {@code element} to {@code parent}. Empty values are skipped. */
    public static void render(@NonNull LinearLayout parent, @Nullable JsonElement element) {
        render(parent, element, 0);
    }

    private static void render(@NonNull LinearLayout parent, @Nullable JsonElement element, int depth) {
        if (element == null || element.isJsonNull() || depth > MAX_DEPTH) {
            return;
        }
        Context c = parent.getContext();
        if (element.isJsonPrimitive()) {
            String text = scalar(element.getAsJsonPrimitive());
            if (!text.isEmpty()) {
                parent.addView(UiKit.body(c, text));
            }
            return;
        }
        if (element.isJsonArray()) {
            renderArray(parent, element.getAsJsonArray(), depth);
            return;
        }
        JsonObject obj = element.getAsJsonObject();
        for (Map.Entry<String, JsonElement> e : obj.entrySet()) {
            String key = e.getKey();
            JsonElement value = e.getValue();
            if (HIDDEN.contains(key) || isEmpty(value)) {
                continue;
            }
            String label = label(key);
            if (value.isJsonPrimitive()) {
                String text = scalar(value.getAsJsonPrimitive());
                if (text.length() > LONG_TEXT || text.contains("\n")) {
                    parent.addView(UiKit.text(c, label, 12.5f, R.color.traveller_text_hint, true));
                    parent.addView(UiKit.body(c, text));
                } else {
                    parent.addView(UiKit.infoRow(c, label, text));
                }
            } else if (value.isJsonArray() && allPrimitive(value.getAsJsonArray())) {
                List<String> items = primitives(value.getAsJsonArray());
                String joined = String.join(", ", items);
                if (joined.length() > LONG_TEXT) {
                    parent.addView(UiKit.text(c, label, 12.5f, R.color.traveller_text_hint, true));
                    for (String item : items) {
                        parent.addView(UiKit.body(c, "• " + item));
                    }
                } else {
                    parent.addView(UiKit.infoRow(c, label, joined));
                }
            } else {
                LinearLayout section = section(c);
                section.addView(UiKit.text(c, label, 14f, R.color.traveller_text_dark, true));
                render(section, value, depth + 1);
                parent.addView(section);
            }
        }
    }

    private static void renderArray(@NonNull LinearLayout parent, @NonNull JsonArray array, int depth) {
        Context c = parent.getContext();
        if (allPrimitive(array)) {
            for (String item : primitives(array)) {
                parent.addView(UiKit.body(c, "• " + item));
            }
            return;
        }
        int shown = 0;
        for (JsonElement item : array) {
            if (isEmpty(item) || shown >= MAX_LIST_ITEMS) {
                continue;
            }
            if (shown > 0) {
                parent.addView(UiKit.divider(c));
            }
            shown++;
            if (!item.isJsonObject()) {
                render(parent, item, depth + 1);
                continue;
            }
            JsonObject o = item.getAsJsonObject().deepCopy();
            String heading = heading(c, o);
            if (!heading.isEmpty()) {
                parent.addView(UiKit.text(c, heading, 14f, R.color.traveller_text_dark, true));
            }
            render(parent, o, depth + 1);
        }
    }

    /** Takes the entry's heading out of {@code o} so it is not repeated as a row. */
    @NonNull
    private static String heading(@NonNull Context c, @NonNull JsonObject o) {
        for (String key : HEADING_KEYS) {
            JsonElement v = o.get(key);
            if (v != null && v.isJsonPrimitive()) {
                String text = scalar(v.getAsJsonPrimitive());
                if (!text.isEmpty()) {
                    o.remove(key);
                    return "day".equals(key) && isNumber(text) ? c.getString(R.string.ix_day_n, text) : text;
                }
            }
        }
        return "";
    }

    @NonNull
    private static LinearLayout section(@NonNull Context c) {
        LinearLayout section = new LinearLayout(c);
        section.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = UiKit.dp(c, 12);
        section.setLayoutParams(lp);
        return section;
    }

    /** "temperature_c" → "Temperature c", "estimatedPrice" → "Estimated price". */
    @VisibleForTesting
    @NonNull
    static String label(@NonNull String key) {
        String spaced = key.replaceAll("([a-z])([A-Z])", "$1 $2");
        return Json.humanize(spaced);
    }

    @VisibleForTesting
    @NonNull
    static String scalar(@NonNull JsonPrimitive p) {
        if (p.isBoolean()) {
            return p.getAsBoolean() ? "✓" : "✗";
        }
        if (p.isNumber()) {
            double d = p.getAsDouble();
            if (d == Math.rint(d) && Math.abs(d) < 1e15) {
                return String.format(Locale.US, "%,d", (long) d);
            }
            return String.format(Locale.US, "%,.4f", d).replaceAll("0+$", "").replaceAll("\\.$", "");
        }
        String s = p.getAsString();
        return s == null || "null".equalsIgnoreCase(s.trim()) ? "" : s.trim();
    }

    private static boolean isNumber(@NonNull String s) {
        return s.matches("\\d+");
    }

    @VisibleForTesting
    static boolean isEmpty(@Nullable JsonElement e) {
        if (e == null || e.isJsonNull()) {
            return true;
        }
        if (e.isJsonPrimitive()) {
            return scalar(e.getAsJsonPrimitive()).isEmpty();
        }
        if (e.isJsonArray()) {
            return e.getAsJsonArray().size() == 0;
        }
        return e.getAsJsonObject().size() == 0;
    }

    private static boolean allPrimitive(@NonNull JsonArray array) {
        for (JsonElement e : array) {
            if (!e.isJsonPrimitive() && !e.isJsonNull()) {
                return false;
            }
        }
        return true;
    }

    @NonNull
    private static List<String> primitives(@NonNull JsonArray array) {
        List<String> out = new ArrayList<>();
        for (JsonElement e : array) {
            if (e.isJsonPrimitive()) {
                String s = scalar(e.getAsJsonPrimitive());
                if (!s.isEmpty()) {
                    out.add(s);
                }
            }
        }
        return out;
    }
}
