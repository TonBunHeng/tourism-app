package com.example.smarttourismapp.ui.traveller.map;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.List;

/**
 * The Smart Map's "Recent places": the last six places viewed or navigated to, kept on the
 * device. Clearing keeps a backup that can be restored for a minute, as on the website.
 */
public final class RecentPlacesStore {

    public static final int MAX = 6;
    public static final long RESTORE_WINDOW_MS = 60_000L;
    public static final String VIEWED = "viewed";
    public static final String NAVIGATED = "navigated";

    private static final String PREFS = "smart_map";
    private static final String KEY_RECENT = "recent_places";
    private static final String KEY_BACKUP = "recent_places_backup";
    private static final String KEY_BACKUP_EXPIRES = "recent_places_backup_expires";

    /** A remembered place and how it was used. */
    public static final class Entry {
        public final SmartMapData.MapPlace place;
        public final String actionType;

        Entry(SmartMapData.MapPlace place, String actionType) {
            this.place = place;
            this.actionType = actionType;
        }
    }

    private final SharedPreferences prefs;

    public RecentPlacesStore(@NonNull Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    @NonNull
    public List<Entry> load() {
        return decode(prefs.getString(KEY_RECENT, null));
    }

    /** Puts the place first, dropping an older copy of it, and keeps at most {@link #MAX}. */
    @NonNull
    public List<Entry> record(@NonNull SmartMapData.MapPlace place, @NonNull String actionType) {
        List<Entry> next = new ArrayList<>();
        next.add(new Entry(place, actionType));
        for (Entry e : load()) {
            if (!e.place.id.equals(place.id) && next.size() < MAX) {
                next.add(e);
            }
        }
        prefs.edit().putString(KEY_RECENT, encode(next)).apply();
        return next;
    }

    /** Empties the list and keeps it restorable for {@link #RESTORE_WINDOW_MS}. */
    public void clear(long nowMs) {
        String current = prefs.getString(KEY_RECENT, null);
        prefs.edit()
                .putString(KEY_BACKUP, current)
                .putLong(KEY_BACKUP_EXPIRES, nowMs + RESTORE_WINDOW_MS)
                .putString(KEY_RECENT, "[]")
                .apply();
    }

    /** Milliseconds left to restore, 0 when there is nothing to restore. */
    public long restoreMillisLeft(long nowMs) {
        long expires = prefs.getLong(KEY_BACKUP_EXPIRES, 0);
        if (expires <= nowMs || decode(prefs.getString(KEY_BACKUP, null)).isEmpty()) {
            if (expires != 0) {
                prefs.edit().remove(KEY_BACKUP).remove(KEY_BACKUP_EXPIRES).apply();
            }
            return 0;
        }
        return expires - nowMs;
    }

    /** Brings the cleared places back after any viewed since. */
    @NonNull
    public List<Entry> restore(long nowMs) {
        List<Entry> current = load();
        if (restoreMillisLeft(nowMs) > 0) {
            for (Entry e : decode(prefs.getString(KEY_BACKUP, null))) {
                boolean present = false;
                for (Entry c : current) {
                    present |= c.place.id.equals(e.place.id);
                }
                if (!present && current.size() < MAX) {
                    current.add(e);
                }
            }
            prefs.edit().putString(KEY_RECENT, encode(current)).apply();
        }
        prefs.edit().remove(KEY_BACKUP).remove(KEY_BACKUP_EXPIRES).apply();
        return current;
    }

    // ------------------------------------------------------------------ json

    @NonNull
    static String encode(@NonNull List<Entry> entries) {
        JsonArray arr = new JsonArray();
        for (Entry e : entries) {
            SmartMapData.MapPlace p = e.place;
            JsonObject o = new JsonObject();
            o.addProperty("id", p.id);
            o.addProperty("rawId", p.rawId);
            o.addProperty("source", p.source);
            o.addProperty("entityType", p.entityType);
            o.addProperty("name", p.name);
            o.addProperty("categoryKey", p.categoryKey);
            o.addProperty("categoryLabel", p.categoryLabel);
            o.addProperty("address", p.address);
            o.addProperty("rating", p.rating);
            o.addProperty("imageUrl", p.imageUrl);
            o.addProperty("description", p.description);
            o.addProperty("lat", p.lat);
            o.addProperty("lng", p.lng);
            o.addProperty("actionType", e.actionType);
            if (p.json != null) {
                o.add("json", p.json);
            }
            arr.add(o);
        }
        return arr.toString();
    }

    @NonNull
    static List<Entry> decode(@Nullable String raw) {
        List<Entry> out = new ArrayList<>();
        if (raw == null || raw.isEmpty()) {
            return out;
        }
        try {
            JsonElement root = JsonParser.parseString(raw);
            if (!root.isJsonArray()) {
                return out;
            }
            for (JsonElement el : root.getAsJsonArray()) {
                if (!el.isJsonObject()) {
                    continue;
                }
                JsonObject o = el.getAsJsonObject();
                double lat = Json.num(o, "lat");
                double lng = Json.num(o, "lng");
                String id = Json.str(o, "id");
                if (id.isEmpty() || !SmartMapData.validCoordinate(lat, lng)) {
                    continue;
                }
                JsonObject json = o.has("json") && o.get("json").isJsonObject() ? o.getAsJsonObject("json") : null;
                SmartMapData.MapPlace p = new SmartMapData.MapPlace(id, Json.id(o, "rawId"), Json.str(o, "source"),
                        Json.str(o, "entityType"), Json.str(o, "name"), Json.str(o, "categoryKey"),
                        Json.str(o, "categoryLabel"), Json.str(o, "address"), Json.num(o, "rating"),
                        Json.str(o, "imageUrl"), Json.str(o, "description"), lat, lng, true, json);
                String action = Json.str(o, "actionType");
                out.add(new Entry(p, NAVIGATED.equals(action) ? NAVIGATED : VIEWED));
                if (out.size() >= MAX) {
                    break;
                }
            }
        } catch (RuntimeException ignored) {
            // A damaged list starts empty again.
        }
        return out;
    }
}
