package com.example.smarttourismapp.ui.traveller.map;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Plain-Java model and rules of the Smart Map, kept the same as the website's
 * {@code smartMapService.js}: categories, the city presets, how catalog places, partner
 * businesses and OpenStreetMap points of interest become one list, and how that list is filtered.
 */
public final class SmartMapData {

    private SmartMapData() {
    }

    // ------------------------------------------------------------------ categories

    public static final String CAT_ALL = "all";
    public static final String CAT_CAFE = "cafe";
    public static final String CAT_RESTAURANT = "restaurant";
    public static final String CAT_HOTEL = "hotel";
    public static final String CAT_TEMPLE = "temple";
    public static final String CAT_ATTRACTION = "attraction";
    public static final String CAT_PARK = "park";
    /** AI pick "Attractions < 5 km": attractions, temples and parks together. */
    public static final String CAT_ATTRACTION_OR_TEMPLE = "attraction_or_temple";

    /** Filter chips, in the website's order. */
    public static final String[] FILTER_CATEGORIES = {
            CAT_ALL, CAT_CAFE, CAT_RESTAURANT, CAT_HOTEL, CAT_TEMPLE, CAT_ATTRACTION, CAT_PARK};

    /** Distance filter in km; 0 means every distance. */
    public static final int[] RADIUS_OPTIONS_KM = {0, 2, 5, 15};

    public static final String SOURCE_CATALOG = "angkor";
    public static final String SOURCE_OSM = "osm";

    public static final String TYPE_PLACE = "place";
    public static final String TYPE_BUSINESS = "business";
    public static final String TYPE_OSM = "osm";

    // Keywords match from the start of a word ("bar" must not match "barefoot", "inn" not "dinner").
    private static final Pattern CAFE = Pattern.compile("\\b(?:cafe|café|coffee|bakery|espresso|tea house|roastery)");
    private static final Pattern RESTAURANT = Pattern.compile("\\b(?:restaurant|dining|food|cuisine|bistro|eatery|noodle|kitchen|grill|bar\\b)");
    private static final Pattern HOTEL = Pattern.compile("\\b(?:hotel|resort|hostel|guesthouse|guest house|villa|lodge|inn\\b|accommodation|stay)");
    private static final Pattern TEMPLE = Pattern.compile("\\b(?:temple|wat\\b|pagoda|angkor|shrine|monastery|sanctuary|heritage)");
    private static final Pattern PARK = Pattern.compile("\\b(?:park|garden|forest|waterfall|beach|island|nature|reserve|mountain|lake|eco)");

    /**
     * The website's {@code classifyCategory} keywords, matched as whole words. Only the listing's own
     * category and name can make it a cafe, restaurant or hotel: descriptions mention food, dining
     * or coffee too often ("street food stalls", "farm-to-table dining") to decide those. The
     * description can still place a listing as a temple or a park.
     */
    @NonNull
    public static String classifyCategory(@Nullable String rawCategory, @Nullable String name, @Nullable String description) {
        String own = (nz(rawCategory) + " " + nz(name)).toLowerCase(Locale.US);
        if (CAFE.matcher(own).find()) return CAT_CAFE;
        if (RESTAURANT.matcher(own).find()) return CAT_RESTAURANT;
        if (HOTEL.matcher(own).find()) return CAT_HOTEL;
        if (TEMPLE.matcher(own).find()) return CAT_TEMPLE;
        if (PARK.matcher(own).find()) return CAT_PARK;
        String all = own + " " + nz(description).toLowerCase(Locale.US);
        if (TEMPLE.matcher(all).find()) return CAT_TEMPLE;
        if (PARK.matcher(all).find()) return CAT_PARK;
        return CAT_ATTRACTION;
    }

    /** OpenStreetMap tags to a category, as the website's {@code mapOsmTagsToCategory}. */
    @NonNull
    public static String osmCategory(@Nullable JsonObject tags) {
        String amenity = Json.str(tags, "amenity");
        String tourism = Json.str(tags, "tourism");
        String leisure = Json.str(tags, "leisure");
        if ("cafe".equals(amenity)) return CAT_CAFE;
        if ("restaurant".equals(amenity)) return CAT_RESTAURANT;
        if ("hotel".equals(tourism) || "guest_house".equals(tourism) || "hostel".equals(tourism) || "resort".equals(tourism)) {
            return CAT_HOTEL;
        }
        if ("place_of_worship".equals(amenity) || "temple".equals(Json.str(tags, "historic"))) return CAT_TEMPLE;
        if ("park".equals(leisure) || "garden".equals(leisure) || "nature_reserve".equals(leisure)
                || "beach".equals(Json.str(tags, "natural"))) {
            return CAT_PARK;
        }
        return CAT_ATTRACTION;
    }

    // ------------------------------------------------------------------ presets

    /** A starting city. */
    public static final class Preset {
        public final String key;
        public final String name;
        public final double lat;
        public final double lng;

        Preset(String key, String name, double lat, double lng) {
            this.key = key;
            this.name = name;
            this.lat = lat;
            this.lng = lng;
        }
    }

    public static final List<Preset> PRESETS = Collections.unmodifiableList(java.util.Arrays.asList(
            new Preset("phnom_penh", "Phnom Penh (Center)", 11.5564, 104.9282),
            new Preset("siem_reap", "Siem Reap (Pub Street / Angkor)", 13.3548, 103.8548),
            new Preset("kampot", "Kampot Riverside", 10.6104, 104.1815),
            new Preset("sihanoukville", "Sihanoukville Coast", 10.6253, 103.5234),
            new Preset("battambang", "Battambang Old Town", 13.0957, 103.2022)));

    /** The preset at (about) this point, or null. */
    @Nullable
    public static Preset presetAt(double lat, double lng) {
        for (Preset p : PRESETS) {
            if (Math.abs(p.lat - lat) < 0.001 && Math.abs(p.lng - lng) < 0.001) {
                return p;
            }
        }
        return null;
    }

    private static final String[][] PROVINCE_COORDS = {
            {"phnom penh", "11.5564", "104.9282"}, {"siem reap", "13.3633", "103.8564"},
            {"battambang", "13.0957", "103.2022"}, {"kampot", "10.6104", "104.1815"},
            {"kep", "10.4833", "104.3167"}, {"preah sihanouk", "10.6253", "103.5234"},
            {"sihanoukville", "10.6253", "103.5234"}, {"koh kong", "11.6153", "102.9838"},
            {"kampong cham", "11.9934", "105.4635"}, {"kampong thom", "12.7111", "104.8887"},
            {"kampong chhnang", "12.25", "104.6667"}, {"kampong speu", "11.4533", "104.5209"},
            {"kandal", "11.2237", "105.1259"}, {"takeo", "10.9908", "104.785"},
            {"prey veng", "11.4868", "105.3253"}, {"svay rieng", "11.0879", "105.7993"},
            {"tboung khmum", "11.9089", "105.6581"}, {"kratie", "12.4881", "106.0188"},
            {"stung treng", "13.5259", "105.9683"}, {"ratanakiri", "13.7394", "106.9873"},
            {"mondulkiri", "12.4558", "107.1881"}, {"preah vihear", "13.8073", "104.9805"},
            {"banteay meanchey", "13.5859", "102.9737"}, {"oddar meanchey", "14.1818", "103.5176"},
            {"pailin", "12.8489", "102.6093"}, {"pursat", "12.5388", "103.9192"},
    };

    // ------------------------------------------------------------------ places

    /** One spot on the map: a catalog place, a partner business or an OpenStreetMap point. */
    public static final class MapPlace {
        public final String id;
        public final long rawId;
        public final String source;
        public final String entityType;
        public final String name;
        public final String categoryKey;
        public final String categoryLabel;
        public final String address;
        public final double rating;
        public final String imageUrl;
        public final String description;
        public final double lat;
        public final double lng;
        public final boolean exactCoords;
        /** The API object, for opening details; null for OpenStreetMap points. */
        @Nullable
        public final JsonObject json;

        public MapPlace(String id, long rawId, String source, String entityType, String name, String categoryKey,
                        String categoryLabel, String address, double rating, String imageUrl, String description,
                        double lat, double lng, boolean exactCoords, @Nullable JsonObject json) {
            this.id = id;
            this.rawId = rawId;
            this.source = source;
            this.entityType = entityType;
            this.name = name;
            this.categoryKey = categoryKey;
            this.categoryLabel = categoryLabel;
            this.address = address;
            this.rating = rating;
            this.imageUrl = imageUrl;
            this.description = description;
            this.lat = lat;
            this.lng = lng;
            this.exactCoords = exactCoords;
            this.json = json;
        }

        public boolean hasDetails() {
            return TYPE_PLACE.equals(entityType) || TYPE_BUSINESS.equals(entityType);
        }
    }

    /** A place with its distance from the current starting point. */
    public static final class Ranked {
        public final MapPlace place;
        public final double distanceKm;

        public Ranked(MapPlace place, double distanceKm) {
            this.place = place;
            this.distanceKm = distanceKm;
        }
    }

    public static boolean validCoordinate(double lat, double lng) {
        return !(lat == 0 && lng == 0) && lat >= -90 && lat <= 90 && lng >= -180 && lng <= 180
                && !Double.isNaN(lat) && !Double.isNaN(lng);
    }

    /** Exact coordinates, else the province's center as the website does; null when neither is known. */
    @Nullable
    static double[] resolveCoords(@NonNull JsonObject item) {
        double lat = Json.num(item, "latitude", "lat");
        double lng = Json.num(item, "longitude", "lng", "lon");
        if (lat != 0 && lng != 0 && validCoordinate(lat, lng)) {
            return new double[]{lat, lng, 1};
        }
        String prov = Json.str(item, "province_name", "province", "address").toLowerCase(Locale.US);
        for (String[] p : PROVINCE_COORDS) {
            if (!prov.isEmpty() && prov.contains(p[0])) {
                return new double[]{Double.parseDouble(p[1]), Double.parseDouble(p[2]), 0};
            }
        }
        return null;
    }

    /** A {@code travel/places} item, or null when it cannot be placed on the map. */
    @Nullable
    public static MapPlace fromCatalogPlace(@NonNull JsonObject p) {
        double[] c = resolveCoords(p);
        long id = Json.id(p);
        if (c == null || id <= 0) {
            return null;
        }
        String rawCat = Json.str(p, "category_name", "category");
        String name = orDefault(Json.str(p, "name"), "Cambodian Destination");
        String description = Json.str(p, "description");
        String key = classifyCategory(rawCat, name, description);
        String province = Json.str(p, "province_name", "province");
        double rating = Json.num(p, "rating");
        return new MapPlace("place-" + id, id, SOURCE_CATALOG, TYPE_PLACE, name, key, rawCat,
                orDefault(Json.str(p, "address"), orDefault(province, "Cambodia")),
                rating > 0 ? rating : 4.6, Json.str(p, "image_url", "image"), description,
                c[0], c[1], c[2] == 1, p);
    }

    /** A {@code travel/businesses} item, or null when it cannot be placed on the map. */
    @Nullable
    public static MapPlace fromBusiness(@NonNull JsonObject b) {
        double[] c = resolveCoords(b);
        long id = Json.id(b);
        if (c == null || id <= 0) {
            return null;
        }
        String rawCat = Json.str(b, "category_name", "category");
        String name = orDefault(Json.str(b, "name"), "Local Partner");
        String description = Json.str(b, "description");
        String key = classifyCategory(rawCat, name, description);
        double rating = Json.num(b, "rating");
        return new MapPlace("biz-" + id, id, SOURCE_CATALOG, TYPE_BUSINESS, name, key, rawCat,
                orDefault(Json.str(b, "address"), orDefault(Json.str(b, "province_name", "province"), "Cambodia")),
                rating > 0 ? rating : 4.5, Json.str(b, "cover_image_url", "image_url", "logo_url"), description,
                c[0], c[1], c[2] == 1, b);
    }

    /** Overpass query for named cafes, restaurants, temples, stays, sights and parks around a point. */
    @NonNull
    public static String overpassQuery(double lat, double lng, int radiusMeters) {
        String around = String.format(Locale.US, "(around:%d,%.6f,%.6f)", radiusMeters, lat, lng);
        return "[out:json][timeout:8];("
                + "node[\"amenity\"~\"^(cafe|restaurant|place_of_worship)$\"][\"name\"]" + around + ";"
                + "way[\"amenity\"~\"^(cafe|restaurant|place_of_worship)$\"][\"name\"]" + around + ";"
                + "node[\"tourism\"~\"^(hotel|guest_house|resort|attraction|museum|viewpoint)$\"][\"name\"]" + around + ";"
                + "way[\"tourism\"~\"^(hotel|guest_house|resort|attraction|museum|viewpoint)$\"][\"name\"]" + around + ";"
                + "node[\"leisure\"~\"^(park|garden)$\"][\"name\"]" + around + ";"
                + "way[\"leisure\"~\"^(park|garden)$\"][\"name\"]" + around + ";"
                + ");out center 45;";
    }

    /** Cache key: about a kilometre, so small moves reuse the last answer. */
    @NonNull
    public static String overpassKey(double lat, double lng) {
        return String.format(Locale.US, "%.2f:%.2f", lat, lng);
    }

    /** Parses an Overpass answer; elements without a name or position are skipped. */
    @NonNull
    public static List<MapPlace> parseOverpass(@Nullable String body) {
        List<MapPlace> out = new ArrayList<>();
        if (body == null || body.isEmpty()) {
            return out;
        }
        JsonElement root;
        try {
            root = JsonParser.parseString(body);
        } catch (RuntimeException e) {
            return out;
        }
        if (!root.isJsonObject() || !root.getAsJsonObject().has("elements")
                || !root.getAsJsonObject().get("elements").isJsonArray()) {
            return out;
        }
        JsonArray elements = root.getAsJsonObject().getAsJsonArray("elements");
        for (JsonElement e : elements) {
            if (!e.isJsonObject()) {
                continue;
            }
            JsonObject el = e.getAsJsonObject();
            JsonObject tags = el.has("tags") && el.get("tags").isJsonObject() ? el.getAsJsonObject("tags") : null;
            String name = Json.str(tags, "name");
            JsonObject center = el.has("center") && el.get("center").isJsonObject() ? el.getAsJsonObject("center") : null;
            double lat = el.has("lat") ? Json.num(el, "lat") : Json.num(center, "lat");
            double lng = el.has("lon") ? Json.num(el, "lon") : Json.num(center, "lon");
            if (name.isEmpty() || !validCoordinate(lat, lng)) {
                continue;
            }
            String key = osmCategory(tags);
            List<String> address = new ArrayList<>();
            for (String part : new String[]{Json.str(tags, "addr:housenumber"), Json.str(tags, "addr:street"),
                    Json.str(tags, "addr:suburb", "addr:district"), orDefault(Json.str(tags, "addr:city"), "Cambodia")}) {
                if (!part.isEmpty()) {
                    address.add(part);
                }
            }
            String cuisine = Json.str(tags, "cuisine").replace(";", ", ");
            String description = Json.str(tags, "description");
            String type = Json.str(el, "type");
            out.add(new MapPlace("osm-" + type + "-" + Json.id(el), Json.id(el), SOURCE_OSM, TYPE_OSM, name, key, "",
                    join(", ", address), 0, "", description.isEmpty() ? cuisine : description,
                    lat, lng, true, null));
        }
        return out;
    }

    /** Catalog first; an OpenStreetMap point within 120 m with a matching name is the same spot. */
    @NonNull
    public static List<MapPlace> merge(@NonNull List<MapPlace> catalog, @NonNull List<MapPlace> osm) {
        List<MapPlace> merged = new ArrayList<>(catalog);
        for (MapPlace o : osm) {
            String on = o.name.toLowerCase(Locale.US).trim();
            boolean duplicate = false;
            for (MapPlace m : merged) {
                String mn = m.name.toLowerCase(Locale.US).trim();
                if (TravelEstimates.straightLineKm(m.lat, m.lng, o.lat, o.lng) < 0.12
                        && (mn.equals(on) || mn.contains(on) || on.contains(mn))) {
                    duplicate = true;
                    break;
                }
            }
            if (!duplicate) {
                merged.add(o);
            }
        }
        return merged;
    }

    /** Every place with its distance from the origin, nearest first. */
    @NonNull
    public static List<Ranked> rank(@NonNull List<MapPlace> places, double originLat, double originLng) {
        List<Ranked> out = new ArrayList<>(places.size());
        for (MapPlace p : places) {
            out.add(new Ranked(p, TravelEstimates.straightLineKm(originLat, originLng, p.lat, p.lng)));
        }
        out.sort((a, b) -> Double.compare(a.distanceKm, b.distanceKm));
        return out;
    }

    public static boolean matchesCategory(@NonNull MapPlace p, @NonNull String category) {
        if (CAT_ALL.equals(category)) {
            return true;
        }
        if (CAT_ATTRACTION_OR_TEMPLE.equals(category)) {
            return CAT_ATTRACTION.equals(p.categoryKey) || CAT_TEMPLE.equals(p.categoryKey) || CAT_PARK.equals(p.categoryKey);
        }
        return category.equals(p.categoryKey);
    }

    /** Category, radius (0 = any) and free-text search over name, category and address. */
    @NonNull
    public static List<Ranked> filter(@NonNull List<Ranked> ranked, @NonNull String category, int radiusKm, @Nullable String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.getDefault());
        List<Ranked> out = new ArrayList<>();
        for (Ranked r : ranked) {
            if (!matchesCategory(r.place, category)) {
                continue;
            }
            if (radiusKm > 0 && r.distanceKm > radiusKm) {
                continue;
            }
            if (!q.isEmpty()) {
                String haystack = (r.place.name + " " + r.place.categoryLabel + " " + r.place.categoryKey + " "
                        + r.place.address).toLowerCase(Locale.getDefault());
                if (!haystack.contains(q)) {
                    continue;
                }
            }
            out.add(r);
        }
        return out;
    }

    // ------------------------------------------------------------------ formatting

    /** "350 m" below 1 km, "4.25 km" below 10 km, "12.4 km" beyond, as on the website. */
    @NonNull
    public static String formatDistance(double km) {
        if (Double.isNaN(km)) {
            return "—";
        }
        if (km < 1) {
            return Math.max(10, Math.round(km * 1000)) + " m";
        }
        return String.format(Locale.US, km >= 10 ? "%.1f km" : "%.2f km", km);
    }

    // ------------------------------------------------------------------ util

    @NonNull
    static String nz(@Nullable String s) {
        return s == null ? "" : s;
    }

    @NonNull
    static String orDefault(@Nullable String s, @NonNull String fallback) {
        return s == null || s.trim().isEmpty() ? fallback : s;
    }

    @NonNull
    static String join(@NonNull String sep, @NonNull List<String> parts) {
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p == null || p.isEmpty()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(sep);
            }
            sb.append(p);
        }
        return sb.toString();
    }
}
