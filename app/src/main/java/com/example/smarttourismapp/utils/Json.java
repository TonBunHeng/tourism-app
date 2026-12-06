package com.example.smarttourismapp.utils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Tolerant readers for the travel API's JSON. The backend returns the same concept under
 * different keys depending on the endpoint (e.g. {@code total_price} / {@code total_amount},
 * a list as {@code data} or {@code data.bookings}), so every getter accepts several candidate
 * keys and returns the first usable value.
 */
public final class Json {

    private Json() {
    }

    @Nullable
    public static JsonObject obj(@Nullable JsonElement element) {
        return element != null && element.isJsonObject() ? element.getAsJsonObject() : null;
    }

    /** First child object found under any of the keys. */
    @Nullable
    public static JsonObject obj(@Nullable JsonObject source, @NonNull String... keys) {
        if (source == null) {
            return null;
        }
        for (String key : keys) {
            JsonElement el = source.get(key);
            if (el != null && el.isJsonObject()) {
                return el.getAsJsonObject();
            }
        }
        return null;
    }

    /**
     * First non-empty string under any of the keys. Numbers are stringified; nested objects
     * yield their {@code name} or {@code title}, which is how the API embeds provinces,
     * categories and places.
     */
    @NonNull
    public static String str(@Nullable JsonObject source, @NonNull String... keys) {
        if (source == null) {
            return "";
        }
        for (String key : keys) {
            String value = asText(source.get(key));
            if (!value.isEmpty()) {
                return value;
            }
        }
        return "";
    }

    @NonNull
    private static String asText(@Nullable JsonElement el) {
        if (el == null || el.isJsonNull()) {
            return "";
        }
        if (el.isJsonPrimitive()) {
            String s = el.getAsString();
            return s == null || "null".equalsIgnoreCase(s.trim()) ? "" : s.trim();
        }
        if (el.isJsonObject()) {
            JsonObject o = el.getAsJsonObject();
            for (String nested : new String[]{"name", "title", "label"}) {
                JsonElement n = o.get(nested);
                if (n != null && n.isJsonPrimitive()) {
                    return n.getAsString().trim();
                }
            }
        }
        return "";
    }

    public static double num(@Nullable JsonObject source, @NonNull String... keys) {
        if (source == null) {
            return 0;
        }
        for (String key : keys) {
            JsonElement el = source.get(key);
            if (el != null && el.isJsonPrimitive()) {
                JsonPrimitive p = el.getAsJsonPrimitive();
                try {
                    if (p.isNumber()) {
                        return p.getAsDouble();
                    }
                    String s = p.getAsString().replaceAll("[^0-9.\\-]", "");
                    if (!s.isEmpty()) {
                        return Double.parseDouble(s);
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return 0;
    }

    public static long id(@Nullable JsonObject source, @NonNull String... keys) {
        return (long) num(source, keys.length == 0 ? new String[]{"id"} : keys);
    }

    public static int integer(@Nullable JsonObject source, @NonNull String... keys) {
        return (int) num(source, keys);
    }

    public static boolean bool(@Nullable JsonObject source, @NonNull String... keys) {
        if (source == null) {
            return false;
        }
        for (String key : keys) {
            JsonElement el = source.get(key);
            if (el != null && el.isJsonPrimitive()) {
                JsonPrimitive p = el.getAsJsonPrimitive();
                if (p.isBoolean()) {
                    return p.getAsBoolean();
                }
                if (p.isNumber()) {
                    return p.getAsInt() != 0;
                }
                String s = p.getAsString();
                if ("true".equalsIgnoreCase(s) || "1".equals(s)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Whether any of the keys holds a non-null value. */
    public static boolean has(@Nullable JsonObject source, @NonNull String... keys) {
        if (source == null) {
            return false;
        }
        for (String key : keys) {
            JsonElement el = source.get(key);
            if (el != null && !el.isJsonNull()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Extracts a list of objects from a payload that is either an array itself or an object
     * holding the array under one of the keys (searched one level deep, so {@code data.items}
     * and {@code data.data} both work).
     */
    @NonNull
    public static List<JsonObject> list(@Nullable JsonElement payload, @NonNull String... keys) {
        List<JsonObject> out = new ArrayList<>();
        JsonArray array = findArray(payload, keys, 0);
        if (array != null) {
            for (JsonElement el : array) {
                if (el != null && el.isJsonObject()) {
                    out.add(el.getAsJsonObject());
                }
            }
        }
        return out;
    }

    @Nullable
    private static JsonArray findArray(@Nullable JsonElement payload, @NonNull String[] keys, int depth) {
        if (payload == null || payload.isJsonNull()) {
            return null;
        }
        if (payload.isJsonArray()) {
            return payload.getAsJsonArray();
        }
        if (!payload.isJsonObject() || depth > 1) {
            return null;
        }
        JsonObject o = payload.getAsJsonObject();
        for (String key : keys) {
            JsonElement el = o.get(key);
            if (el != null && el.isJsonArray()) {
                return el.getAsJsonArray();
            }
        }
        for (String key : keys) {
            JsonElement el = o.get(key);
            if (el != null && el.isJsonObject()) {
                JsonArray nested = findArray(el, keys, depth + 1);
                if (nested != null) {
                    return nested;
                }
            }
        }
        return null;
    }

    /** Strings from an array of strings, or of objects carrying a name/title. */
    @NonNull
    public static List<String> strings(@Nullable JsonObject source, @NonNull String... keys) {
        List<String> out = new ArrayList<>();
        if (source == null) {
            return out;
        }
        for (String key : keys) {
            JsonElement el = source.get(key);
            if (el != null && el.isJsonArray()) {
                for (JsonElement item : el.getAsJsonArray()) {
                    String text = asText(item);
                    if (text.isEmpty() && item != null && item.isJsonObject()) {
                        text = str(item.getAsJsonObject(), "activity", "description", "content", "text");
                    }
                    if (!text.isEmpty()) {
                        out.add(text);
                    }
                }
                if (!out.isEmpty()) {
                    return out;
                }
            } else if (el != null && el.isJsonPrimitive()) {
                for (String part : el.getAsString().split(",")) {
                    if (!part.trim().isEmpty()) {
                        out.add(part.trim());
                    }
                }
                if (!out.isEmpty()) {
                    return out;
                }
            }
        }
        return out;
    }

    /** "$12.50" style amount; whole numbers drop the decimals. */
    @NonNull
    public static String money(double amount, @Nullable String currency) {
        String cur = currency == null || currency.isEmpty() ? "USD" : currency.toUpperCase(Locale.US);
        String value = amount == Math.rint(amount)
                ? String.format(Locale.US, "%,.0f", amount)
                : String.format(Locale.US, "%,.2f", amount);
        if ("USD".equals(cur)) {
            return "$" + value;
        }
        if ("KHR".equals(cur)) {
            return value + " ៛";
        }
        return value + " " + cur;
    }

    /** "2026-12-06T10:00:00Z" → "2026-12-06"; leaves other text untouched. */
    @NonNull
    public static String date(@Nullable String raw) {
        if (raw == null) {
            return "";
        }
        String s = raw.trim();
        return s.length() >= 10 && s.charAt(4) == '-' && s.charAt(7) == '-' ? s.substring(0, 10) : s;
    }

    /** "pending_confirmation" → "Pending confirmation". */
    @NonNull
    public static String humanize(@Nullable String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return "";
        }
        String s = raw.trim().replace('_', ' ').replace('-', ' ').toLowerCase(Locale.US);
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
