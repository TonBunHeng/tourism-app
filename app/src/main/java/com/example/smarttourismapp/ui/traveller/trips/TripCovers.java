package com.example.smarttourismapp.ui.traveller.trips;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;

import com.example.smarttourismapp.data.repository.DestinationRepository;
import com.example.smarttourismapp.model.Destination;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonObject;

import java.util.List;
import java.util.Locale;

/**
 * Picks a photo for a trip that has no cover of its own, so trip cards don't all show the same
 * placeholder: the first stop's place, else the best-rated place in the trip's destination.
 */
public final class TripCovers {

    /** Short names people type for a destination, mapped to the province name places carry. */
    private static final String[][] ALIASES = {
            {"pp", "phnom penh"}, {"pnh", "phnom penh"}, {"phnompenh", "phnom penh"},
            {"sr", "siem reap"}, {"rep", "siem reap"}, {"siemreap", "siem reap"}, {"angkor", "siem reap"},
            {"sihanoukville", "preah sihanouk"}, {"shv", "preah sihanouk"}, {"kompong som", "preah sihanouk"},
            {"kompong", "kampong"}, {"mondolkiri", "mondulkiri"}, {"ratanakkiri", "ratanakiri"},
            {"battambong", "battambang"}, {"btb", "battambang"},
    };

    private TripCovers() {
    }

    /** The trip's own cover, else a matching place photo, else "" (the card placeholder). */
    @NonNull
    public static String coverFor(@NonNull JsonObject trip) {
        String own = Json.str(trip, "cover_image");
        if (!own.isEmpty()) {
            return own;
        }
        for (JsonObject stop : Json.list(trip, "itineraries")) {
            String thumb = Json.str(Json.obj(stop, "place"), "thumbnail");
            if (!thumb.isEmpty()) {
                return thumb;
            }
        }
        return forDestination(Json.str(trip, "destination"));
    }

    /** Photo of the best place in {@code destination} among the places loaded so far, or "". */
    @NonNull
    public static String forDestination(@Nullable String destination) {
        if (destination == null || destination.trim().isEmpty()) {
            return "";
        }
        List<Destination> places = DestinationRepository.getInstance().getDestinations();
        Destination best = null;
        int bestScore = 0;
        for (Destination p : places) {
            String image = p.getImageUrl();
            if (image == null || image.trim().isEmpty()) {
                continue;
            }
            int score = score(destination, p.getProvince(), p.getTitle());
            if (score > bestScore || (score == bestScore && score > 0 && p.getRating() > best.getRating())) {
                best = p;
                bestScore = score;
            }
        }
        return best == null ? "" : best.getImageUrl();
    }

    /**
     * How well a place fits a trip destination: 2 when the destination names the place itself,
     * 1 when it names the place's province, 0 otherwise.
     */
    @VisibleForTesting
    static int score(@Nullable String destination, @Nullable String province, @Nullable String title) {
        String dest = normalize(destination);
        if (dest.isEmpty()) {
            return 0;
        }
        String placeTitle = normalize(title);
        if (placeTitle.length() >= 4 && containsWords(dest, placeTitle)) {
            return 2;
        }
        String prov = normalize(province);
        if (prov.isEmpty()) {
            return 0;
        }
        // "Siem Reap, Cambodia" names Siem Reap; "Sihanouk" is enough for Preah Sihanouk, but a
        // bare "Kampong" names none of the Kampong provinces.
        if (containsWords(dest, prov) || (dest.length() >= 4 && prov.endsWith(" " + dest))) {
            return 1;
        }
        return 0;
    }

    @NonNull
    private static String normalize(@Nullable String text) {
        if (text == null) {
            return "";
        }
        String s = " " + text.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ").trim() + " ";
        for (String[] alias : ALIASES) {
            s = s.replace(" " + alias[0] + " ", " " + alias[1] + " ");
        }
        return s.trim();
    }

    /** Whether {@code words} appears in {@code text} as whole words. */
    private static boolean containsWords(@NonNull String text, @NonNull String words) {
        return (" " + text + " ").contains(" " + words + " ");
    }
}
