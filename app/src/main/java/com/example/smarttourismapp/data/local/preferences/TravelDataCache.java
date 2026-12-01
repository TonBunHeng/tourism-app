package com.example.smarttourismapp.data.local.preferences;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.smarttourismapp.data.remote.response.CategoryDto;
import com.example.smarttourismapp.data.remote.response.PlaceDto;
import com.example.smarttourismapp.data.remote.response.ProvinceDto;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.Collections;
import java.util.List;

/**
 * Persistent JSON cache for Home Feed / Explore REST responses (places, categories, provinces, place details).
 * Reduces mobile data usage for travellers on roaming or tourist SIMs and enables instant startup.
 */
public final class TravelDataCache {

    private static final String PREF_NAME = "smart_tourism_travel_cache";

    private static final String KEY_PLACES_JSON = "cached_places_json";
    private static final String KEY_PLACES_PAGE = "cached_places_page";
    private static final String KEY_PLACES_LAST_PAGE = "cached_places_last_page";
    private static final String KEY_PLACES_TOTAL = "cached_places_total";
    private static final String KEY_PLACES_PER_PAGE = "cached_places_per_page";
    private static final String KEY_PLACES_TIMESTAMP = "cached_places_timestamp";
    private static final String KEY_PLACES_STAMP = "cached_places_stamp";

    private static final String KEY_CATEGORIES_JSON = "cached_categories_json";
    private static final String KEY_CATEGORIES_TIMESTAMP = "cached_categories_timestamp";

    private static final String KEY_PROVINCES_JSON = "cached_provinces_json";
    private static final String KEY_PROVINCES_TIMESTAMP = "cached_provinces_timestamp";

    private static final String KEY_DETAIL_PREFIX = "cached_place_detail_";
    private static final String KEY_DETAIL_TS_PREFIX = "cached_place_detail_ts_";

    public static final long PLACES_TTL_MS = 10 * 60 * 1000L;      // 10 minutes
    public static final long METADATA_TTL_MS = 30 * 60 * 1000L;    // 30 minutes
    public static final long DETAIL_TTL_MS = 15 * 60 * 1000L;      // 15 minutes

    private static volatile TravelDataCache instance;

    private final SharedPreferences prefs;
    private final Gson gson = new Gson();
    private final Type placeListType = new TypeToken<List<PlaceDto>>() {}.getType();
    private final Type categoryListType = new TypeToken<List<CategoryDto>>() {}.getType();
    private final Type provinceListType = new TypeToken<List<ProvinceDto>>() {}.getType();

    public static final class CachedPlacesSnapshot {
        public final List<PlaceDto> places;
        public final int currentPage;
        public final int lastPage;
        public final int total;
        public final int perPage;
        public final long cachedAtMs;

        CachedPlacesSnapshot(
                List<PlaceDto> places,
                int currentPage,
                int lastPage,
                int total,
                int perPage,
                long cachedAtMs
        ) {
            this.places = places;
            this.currentPage = currentPage;
            this.lastPage = lastPage;
            this.total = total;
            this.perPage = perPage;
            this.cachedAtMs = cachedAtMs;
        }
    }

    private TravelDataCache(@NonNull Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public static TravelDataCache getInstance(@NonNull Context context) {
        if (instance == null) {
            synchronized (TravelDataCache.class) {
                if (instance == null) {
                    instance = new TravelDataCache(context);
                }
            }
        }
        return instance;
    }

    public synchronized void savePlaces(
            @NonNull List<PlaceDto> places,
            int currentPage,
            int lastPage,
            int total,
            int perPage
    ) {
        prefs.edit()
                .putString(KEY_PLACES_JSON, gson.toJson(places, placeListType))
                .putInt(KEY_PLACES_PAGE, currentPage)
                .putInt(KEY_PLACES_LAST_PAGE, lastPage)
                .putInt(KEY_PLACES_TOTAL, total)
                .putInt(KEY_PLACES_PER_PAGE, perPage)
                .putLong(KEY_PLACES_TIMESTAMP, System.currentTimeMillis())
                .apply();
    }

    @Nullable
    public synchronized CachedPlacesSnapshot loadPlaces() {
        String json = prefs.getString(KEY_PLACES_JSON, null);
        if (json == null || json.isEmpty()) {
            return null;
        }
        try {
            List<PlaceDto> list = gson.fromJson(json, placeListType);
            if (list == null) {
                return null;
            }
            return new CachedPlacesSnapshot(
                    list,
                    prefs.getInt(KEY_PLACES_PAGE, 1),
                    prefs.getInt(KEY_PLACES_LAST_PAGE, 1),
                    prefs.getInt(KEY_PLACES_TOTAL, list.size()),
                    prefs.getInt(KEY_PLACES_PER_PAGE, 12),
                    prefs.getLong(KEY_PLACES_TIMESTAMP, 0L)
            );
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    public synchronized boolean isPlacesFresh() {
        String json = prefs.getString(KEY_PLACES_JSON, null);
        if (json == null || json.isEmpty()) {
            return false;
        }
        long ts = prefs.getLong(KEY_PLACES_TIMESTAMP, 0L);
        return System.currentTimeMillis() - ts < PLACES_TTL_MS;
    }

    public synchronized long getPlacesCachedAtMs() {
        return prefs.getLong(KEY_PLACES_TIMESTAMP, 0L);
    }

    public synchronized void savePlacesStamp(@Nullable String stamp) {
        if (stamp == null || stamp.isEmpty()) {
            return;
        }
        prefs.edit().putString(KEY_PLACES_STAMP, stamp).apply();
    }

    @Nullable
    public synchronized String getPlacesStamp() {
        return prefs.getString(KEY_PLACES_STAMP, null);
    }

    public synchronized void saveCategories(@NonNull List<CategoryDto> categories) {
        prefs.edit()
                .putString(KEY_CATEGORIES_JSON, gson.toJson(categories, categoryListType))
                .putLong(KEY_CATEGORIES_TIMESTAMP, System.currentTimeMillis())
                .apply();
    }

    @NonNull
    public synchronized List<CategoryDto> loadCategories() {
        String json = prefs.getString(KEY_CATEGORIES_JSON, null);
        if (json == null || json.isEmpty()) {
            return Collections.emptyList();
        }
        try {
            List<CategoryDto> list = gson.fromJson(json, categoryListType);
            return list != null ? list : Collections.emptyList();
        } catch (RuntimeException ignored) {
            return Collections.emptyList();
        }
    }

    public synchronized boolean isCategoriesFresh() {
        String json = prefs.getString(KEY_CATEGORIES_JSON, null);
        if (json == null || json.isEmpty()) {
            return false;
        }
        long ts = prefs.getLong(KEY_CATEGORIES_TIMESTAMP, 0L);
        return System.currentTimeMillis() - ts < METADATA_TTL_MS;
    }

    public synchronized void saveProvinces(@NonNull List<ProvinceDto> provinces) {
        prefs.edit()
                .putString(KEY_PROVINCES_JSON, gson.toJson(provinces, provinceListType))
                .putLong(KEY_PROVINCES_TIMESTAMP, System.currentTimeMillis())
                .apply();
    }

    @NonNull
    public synchronized List<ProvinceDto> loadProvinces() {
        String json = prefs.getString(KEY_PROVINCES_JSON, null);
        if (json == null || json.isEmpty()) {
            return Collections.emptyList();
        }
        try {
            List<ProvinceDto> list = gson.fromJson(json, provinceListType);
            return list != null ? list : Collections.emptyList();
        } catch (RuntimeException ignored) {
            return Collections.emptyList();
        }
    }

    public synchronized boolean isProvincesFresh() {
        String json = prefs.getString(KEY_PROVINCES_JSON, null);
        if (json == null || json.isEmpty()) {
            return false;
        }
        long ts = prefs.getLong(KEY_PROVINCES_TIMESTAMP, 0L);
        return System.currentTimeMillis() - ts < METADATA_TTL_MS;
    }

    public synchronized void savePlaceDetail(@Nullable PlaceDto place) {
        if (place == null || place.getId() <= 0) {
            return;
        }
        prefs.edit()
                .putString(KEY_DETAIL_PREFIX + place.getId(), gson.toJson(place))
                .putLong(KEY_DETAIL_TS_PREFIX + place.getId(), System.currentTimeMillis())
                .apply();
    }

    @Nullable
    public synchronized PlaceDto loadPlaceDetail(long placeId, boolean allowStale) {
        if (placeId <= 0) {
            return null;
        }
        String json = prefs.getString(KEY_DETAIL_PREFIX + placeId, null);
        if (json == null || json.isEmpty()) {
            return null;
        }
        long ts = prefs.getLong(KEY_DETAIL_TS_PREFIX + placeId, 0L);
        if (!allowStale && System.currentTimeMillis() - ts >= DETAIL_TTL_MS) {
            return null;
        }
        try {
            return gson.fromJson(json, PlaceDto.class);
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    public synchronized void clearAll() {
        prefs.edit().clear().apply();
    }
}
