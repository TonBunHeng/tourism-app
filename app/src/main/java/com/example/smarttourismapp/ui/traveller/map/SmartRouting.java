package com.example.smarttourismapp.ui.traveller.map;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * Road routes between two points from the public OSRM servers, with up to three alternatives,
 * the fastest and shortest marked, and the same fallbacks as the website's
 * {@code fetchSmartRoutes}: car roads with the mode's speed when foot or bicycle routing is
 * down, then a straight line stretched by 1.25 when no server answers.
 */
public final class SmartRouting {

    private SmartRouting() {
    }

    public enum Mode {
        WALKING("walking", 4.8, "https://routing.openstreetmap.de/routed-foot/route/v1/driving", false),
        BICYCLE("bicycle", 15, "https://routing.openstreetmap.de/routed-bike/route/v1/driving", false),
        MOTORCYCLE("motorcycle", 38, "https://router.project-osrm.org/route/v1/driving", true),
        CAR("car", 34, "https://router.project-osrm.org/route/v1/driving", false);

        public final String key;
        public final double speedKmh;
        final String endpoint;
        /** OSRM has no motorbike profile: car roads with an estimated motorbike time. */
        public final boolean etaEstimated;

        Mode(String key, double speedKmh, String endpoint, boolean etaEstimated) {
            this.key = key;
            this.speedKmh = speedKmh;
            this.endpoint = endpoint;
            this.etaEstimated = etaEstimated;
        }

        /** A custom speed applies to motorbike and car only, as on the website. */
        public boolean allowsCustomSpeed() {
            return this == MOTORCYCLE || this == CAR;
        }

        @NonNull
        public String googleMapsMode() {
            switch (this) {
                case WALKING: return "walking";
                case BICYCLE: return "bicycling";
                case MOTORCYCLE: return "two-wheeler";
                default: return "driving";
            }
        }
    }

    public static final String KIND_FASTEST = "fastest";
    public static final String KIND_SHORTEST = "shortest";
    public static final String KIND_ALTERNATIVE = "alternative";

    /** Which provider produced the routes; the screen turns it into text. */
    public enum Provider { FOOT, BIKE, ROAD, ROAD_ESTIMATED, OFFLINE }

    /** Why the result is an estimate, if it is. */
    public enum Notice { NONE, MOTORCYCLE_ESTIMATE, MODE_SERVER_BUSY, OFFLINE, CUSTOM_SPEED }

    public static final class Route {
        public final String id;
        public final String kind;
        public final boolean fastest;
        public final boolean shortest;
        /** 1-based number among the alternatives; 0 for the fastest or shortest. */
        public final int alternativeNumber;
        public final double distanceKm;
        public final long durationSeconds;
        /** [lat, lng] pairs. */
        public final List<double[]> points;
        public final String summary;
        public final Provider provider;
        public final boolean estimated;

        Route(String id, String kind, boolean fastest, boolean shortest, int alternativeNumber, double distanceKm,
              long durationSeconds, List<double[]> points, String summary, Provider provider, boolean estimated) {
            this.id = id;
            this.kind = kind;
            this.fastest = fastest;
            this.shortest = shortest;
            this.alternativeNumber = alternativeNumber;
            this.distanceKm = distanceKm;
            this.durationSeconds = durationSeconds;
            this.points = points;
            this.summary = summary;
            this.provider = provider;
            this.estimated = estimated;
        }

        @NonNull
        Route withDuration(long seconds) {
            return new Route(id, kind, fastest, shortest, alternativeNumber, distanceKm, seconds, points, summary,
                    provider, true);
        }
    }

    public static final class Result {
        public final Mode mode;
        public final List<Route> routes;
        public final boolean estimated;
        public final boolean offline;
        public final Notice notice;
        /** The custom speed behind {@link Notice#CUSTOM_SPEED}. */
        public final int customSpeedKmh;

        Result(Mode mode, List<Route> routes, boolean estimated, boolean offline, Notice notice, int customSpeedKmh) {
            this.mode = mode;
            this.routes = Collections.unmodifiableList(routes);
            this.estimated = estimated;
            this.offline = offline;
            this.notice = notice;
            this.customSpeedKmh = customSpeedKmh;
        }

        /** The fastest route, else the first. */
        @Nullable
        public Route preferred() {
            for (Route r : routes) {
                if (r.fastest) {
                    return r;
                }
            }
            return routes.isEmpty() ? null : routes.get(0);
        }

        @Nullable
        public Route byId(@Nullable String id) {
            for (Route r : routes) {
                if (r.id.equals(id)) {
                    return r;
                }
            }
            return preferred();
        }
    }

    private static final String TAG = "SmartRouting";
    private static final Map<String, Result> CACHE = new ConcurrentHashMap<>();
    private static final String FALLBACK_ROAD = "https://router.project-osrm.org/route/v1/driving";

    @NonNull
    static String cacheKey(@NonNull Mode mode, double oLat, double oLng, double dLat, double dLng) {
        return String.format(Locale.US, "%s:%.4f,%.4f->%.4f,%.4f", mode.key, oLat, oLng, dLat, dLng);
    }

    @NonNull
    static String osrmUrl(@NonNull String endpoint, double oLat, double oLng, double dLat, double dLng) {
        return String.format(Locale.US, "%s/%.6f,%.6f;%.6f,%.6f?overview=full&geometries=geojson&alternatives=3",
                endpoint, oLng, oLat, dLng, dLat);
    }

    /** Routes from origin to destination; never throws, the last fallback is offline. */
    @WorkerThread
    @NonNull
    public static Result fetch(@NonNull OkHttpClient http, @NonNull Mode mode,
                               double oLat, double oLng, double dLat, double dLng) {
        String key = cacheKey(mode, oLat, oLng, dLat, dLng);
        Result cached = CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        Result result;
        try {
            JsonArray raw = queryOsrm(http, mode.endpoint, oLat, oLng, dLat, dLng);
            Provider provider = mode == Mode.WALKING ? Provider.FOOT : mode == Mode.BICYCLE ? Provider.BIKE : Provider.ROAD;
            result = new Result(mode, classify(raw, mode, provider, mode.etaEstimated, 0),
                    mode.etaEstimated, false, mode.etaEstimated ? Notice.MOTORCYCLE_ESTIMATE : Notice.NONE, 0);
        } catch (IOException | RuntimeException primary) {
            Log.w(TAG, mode.key + " route failed: " + primary);
            result = null;
            if (mode == Mode.WALKING || mode == Mode.BICYCLE) {
                try {
                    JsonArray raw = queryOsrm(http, FALLBACK_ROAD, oLat, oLng, dLat, dLng);
                    result = new Result(mode, classify(raw, mode, Provider.ROAD_ESTIMATED, true, mode.speedKmh),
                            true, false, Notice.MODE_SERVER_BUSY, 0);
                } catch (IOException | RuntimeException fallback) {
                    Log.w(TAG, "road fallback route failed: " + fallback);
                }
            }
            if (result == null) {
                result = offline(mode, oLat, oLng, dLat, dLng);
            }
        }
        // Offline answers are not cached, so the next try can reach the server again.
        if (!result.offline) {
            CACHE.put(key, result);
        }
        return result;
    }

    @WorkerThread
    @NonNull
    private static JsonArray queryOsrm(@NonNull OkHttpClient http, @NonNull String endpoint,
                                       double oLat, double oLng, double dLat, double dLng) throws IOException {
        Request request = new Request.Builder().url(osrmUrl(endpoint, oLat, oLng, dLat, dLng)).get().build();
        try (Response response = http.newCall(request).execute()) {
            ResponseBody body = response.body();
            if (!response.isSuccessful() || body == null) {
                throw new IOException("Routing HTTP " + response.code());
            }
            return parseRoutes(body.string());
        }
    }

    /** The {@code routes} array of an OSRM answer; throws when there is none. */
    @NonNull
    static JsonArray parseRoutes(@NonNull String body) throws IOException {
        JsonElement root = JsonParser.parseString(body);
        if (!root.isJsonObject()) {
            throw new IOException("Routing: bad answer");
        }
        JsonObject o = root.getAsJsonObject();
        String code = o.has("code") && o.get("code").isJsonPrimitive() ? o.get("code").getAsString() : "";
        if (!"Ok".equals(code) || !o.has("routes") || !o.get("routes").isJsonArray()
                || o.getAsJsonArray("routes").size() == 0) {
            throw new IOException("Routing: no routes");
        }
        return o.getAsJsonArray("routes");
    }

    /** OSRM routes to labelled routes; {@code overrideSpeedKmh} > 0 recomputes times from distance. */
    @NonNull
    static List<Route> classify(@NonNull JsonArray raw, @NonNull Mode mode, @NonNull Provider provider,
                                boolean estimated, double overrideSpeedKmh) {
        int n = raw.size();
        double[] km = new double[n];
        long[] sec = new long[n];
        List<List<double[]>> pts = new ArrayList<>();
        String[] summary = new String[n];
        for (int i = 0; i < n; i++) {
            JsonObject r = raw.get(i).getAsJsonObject();
            km[i] = num(r, "distance") / 1000.0;
            double s = num(r, "duration");
            if (mode == Mode.MOTORCYCLE) {
                // Motorbikes beat cars by about 18% in Cambodian town traffic.
                s = Math.max(60, Math.round(s * 0.82));
            } else if (overrideSpeedKmh > 0) {
                s = Math.max(60, Math.round(km[i] / overrideSpeedKmh * 3600));
            }
            sec[i] = Math.round(s);
            List<double[]> line = new ArrayList<>();
            JsonObject geom = r.has("geometry") && r.get("geometry").isJsonObject() ? r.getAsJsonObject("geometry") : null;
            if (geom != null && geom.has("coordinates") && geom.get("coordinates").isJsonArray()) {
                for (JsonElement c : geom.getAsJsonArray("coordinates")) {
                    JsonArray pair = c.getAsJsonArray();
                    line.add(new double[]{pair.get(1).getAsDouble(), pair.get(0).getAsDouble()});
                }
            }
            pts.add(line);
            String sum = "";
            if (r.has("legs") && r.get("legs").isJsonArray() && r.getAsJsonArray("legs").size() > 0) {
                JsonObject leg = r.getAsJsonArray("legs").get(0).getAsJsonObject();
                if (leg.has("summary") && leg.get("summary").isJsonPrimitive()) {
                    sum = leg.get("summary").getAsString();
                }
            }
            summary[i] = sum;
        }
        return label(mode, km, sec, pts, summary, provider, estimated);
    }

    @NonNull
    private static List<Route> label(Mode mode, double[] km, long[] sec, List<List<double[]>> pts, String[] summary,
                                     Provider provider, boolean estimated) {
        int n = km.length;
        List<Route> out = new ArrayList<>();
        if (n == 0) {
            return out;
        }
        int fastest = 0;
        int shortest = 0;
        for (int i = 0; i < n; i++) {
            if (sec[i] < sec[fastest]) fastest = i;
            if (km[i] < km[shortest]) shortest = i;
        }
        int alt = 0;
        for (int i = 0; i < n; i++) {
            boolean f = i == fastest;
            boolean s = i == shortest;
            String kind = f ? KIND_FASTEST : s ? KIND_SHORTEST : KIND_ALTERNATIVE;
            int altNo = !f && !s ? ++alt : 0;
            out.add(new Route(mode.key + "-" + kind + "-" + i, kind, f, s, altNo, km[i], sec[i], pts.get(i),
                    summary[i], provider, estimated));
        }
        return out;
    }

    /** A straight line stretched by 1.25 at the mode's typical speed. */
    @NonNull
    static Result offline(@NonNull Mode mode, double oLat, double oLng, double dLat, double dLng) {
        double km = TravelEstimates.straightLineKm(oLat, oLng, dLat, dLng) * 1.25;
        long sec = Math.max(60, Math.round(km / mode.speedKmh * 3600));
        List<double[]> line = new ArrayList<>();
        line.add(new double[]{oLat, oLng});
        line.add(new double[]{dLat, dLng});
        List<Route> routes = new ArrayList<>();
        routes.add(new Route(mode.key + "-estimated-0", KIND_FASTEST, true, true, 0, km, sec, line, "",
                Provider.OFFLINE, true));
        return new Result(mode, routes, true, true, Notice.OFFLINE, 0);
    }

    /** Recomputes every time from distance at a custom speed; 0 keeps the result as it is. */
    @Nullable
    public static Result applySpeed(@Nullable Result result, int speedKmh) {
        if (result == null || speedKmh <= 0) {
            return result;
        }
        List<Route> routes = new ArrayList<>();
        for (Route r : result.routes) {
            routes.add(r.withDuration(Math.max(60, Math.round(r.distanceKm / speedKmh * 3600))));
        }
        return new Result(result.mode, routes, true, result.offline, Notice.CUSTOM_SPEED, speedKmh);
    }

    private static double num(JsonObject o, String key) {
        return o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsDouble() : 0;
    }
}
