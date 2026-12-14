package com.example.smarttourismapp.ui.traveller.trips;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.ui.common.dialog.ModernDialog;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.traveller.base.Pickers;
import com.example.smarttourismapp.ui.traveller.base.TravellerNav;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Saves a whole plan (an AI itinerary or a list of recommended places) into the Trip Planner:
 * either as a new trip, created with all its stops in one request ({@code POST travel/trips}),
 * or appended to one of the traveller's trips, one stop at a time
 * ({@code POST travel/trips/{id}/itineraries}).
 */
public final class SaveToTrip {

    private SaveToTrip() {
    }

    /**
     * @param newTrip the trip to create if the traveller picks "New trip": title, destination,
     *                travellers, budget, notes, and its stops under {@code itineraries}, each
     *                shaped as the backend's itinerary item.
     */
    public static void start(@NonNull Fragment host, @NonNull JsonObject newTrip) {
        if (!TravellerNav.isSignedIn(host)) {
            return;
        }
        List<JsonObject> stops = Json.list(newTrip.get("itineraries"));
        String title = Json.str(newTrip, "title");
        Map<String, String> q = new HashMap<>();
        q.put("per_page", "50");
        JsonCall.enqueue(host, ApiClient.getTravelApi().getTrips(q), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                if (!host.isAdded()) {
                    return;
                }
                List<JsonObject> trips = Json.list(body, "data", "trips");
                showChoices(host, newTrip, title, stops, trips);
            }

            @Override
            public void onError(@NonNull String message) {
                // Without the list the traveller can still save the plan as a new trip.
                if (host.isAdded()) {
                    showChoices(host, newTrip, title, stops, new ArrayList<>());
                }
            }
        });
    }

    private static void showChoices(Fragment host, JsonObject newTrip, String title, List<JsonObject> stops,
                                     List<JsonObject> trips) {
        String[] labels = new String[trips.size() + 1];
        String[] subtitles = new String[trips.size() + 1];
        labels[0] = host.getString(R.string.tp_new_title);
        subtitles[0] = host.getString(R.string.ix_ai_trip_new_sub, title, stops.size());
        for (int i = 0; i < trips.size(); i++) {
            labels[i + 1] = Json.str(trips.get(i), "title");
            subtitles[i + 1] = TripUi.dateRange(host.requireContext(), trips.get(i));
        }
        ModernDialog.showSingleChoiceSheet(host.requireContext(), host.getString(R.string.tp_add_to_trip), title,
                labels, subtitles, -1, index -> {
                    if (index == 0) {
                        pickStartThenCreate(host, newTrip, stops);
                    } else {
                        append(host, trips.get(index - 1), stops, 0);
                    }
                });
    }

    /** The trip list counts days from the dates, so a new trip gets them: start picked, end from its days. */
    private static void pickStartThenCreate(Fragment host, JsonObject newTrip, List<JsonObject> stops) {
        int dayCount = 1;
        for (JsonObject s : stops) {
            dayCount = Math.max(dayCount, Json.integer(s, "day_number"));
        }
        int last = dayCount - 1;
        Pickers.pickDate(host, host.getString(R.string.ix_ai_trip_start), null, true, iso -> {
            JsonObject trip = newTrip.deepCopy();
            trip.addProperty("start_date", iso);
            trip.addProperty("end_date", Pickers.plusDays(iso, last));
            create(host, trip);
        });
    }

    private static void create(Fragment host, JsonObject newTrip) {
        if (Json.str(newTrip, "cover_image").isEmpty()) {
            String cover = TripCovers.forDestination(Json.str(newTrip, "destination"));
            if (!cover.isEmpty()) {
                newTrip.addProperty("cover_image", cover);
            }
        }
        JsonCall.enqueue(host, ApiClient.getTravelApi().createTrip(newTrip), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                JsonObject trip = JsonCall.dataObject(body);
                saved(host, Json.id(trip), Json.str(trip, "title").isEmpty() ? Json.str(newTrip, "title")
                        : Json.str(trip, "title"));
            }

            @Override
            public void onError(@NonNull String message) {
                ActionMessage.showError(host, message);
            }
        });
    }

    /** Adds {@code stops[from..]} in order; the server puts each at the end of its day. */
    private static void append(Fragment host, JsonObject trip, List<JsonObject> stops, int from) {
        long tripId = Json.id(trip);
        if (from >= stops.size()) {
            saved(host, tripId, Json.str(trip, "title"));
            return;
        }
        JsonObject stop = stops.get(from).deepCopy();
        stop.remove("sort_order");
        JsonCall.enqueue(host, ApiClient.getTravelApi().addItinerary(tripId, stop), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                append(host, trip, stops, from + 1);
            }

            @Override
            public void onError(@NonNull String message) {
                String detail = from == 0 ? message
                        : host.getString(R.string.ix_ai_trip_partial, from, stops.size());
                ActionMessage.showError(host, detail);
            }
        });
    }

    private static void saved(Fragment host, long tripId, String title) {
        String message = host.getString(R.string.tp_added_to, title);
        if (tripId <= 0) {
            ActionMessage.showSuccess(host, message);
            return;
        }
        ActionMessage.showSuccessWithAction(host, null, message, host.getString(R.string.ix_ai_pdf_open),
                () -> TravellerNav.push(host, TripDetailFragment.newInstance(tripId)));
    }

    // ------------------------------------------------------------------ building stops

    /** One itinerary item as the backend validates it; text is cut to the column limits. */
    @NonNull
    public static JsonObject stop(int day, @NonNull String activity, @NonNull String timeSlot, double cost,
                                  int minutes, @NonNull String notes) {
        JsonObject s = new JsonObject();
        s.addProperty("day_number", Math.max(1, day));
        s.addProperty("activity", cut(activity.isEmpty() ? "—" : activity, 255));
        if (!timeSlot.isEmpty()) {
            s.addProperty("time_slot", cut(timeSlot24h(timeSlot), 50));
        }
        if (cost > 0) {
            s.addProperty("estimated_cost", Math.round(cost * 100d) / 100d);
        }
        if (minutes > 0) {
            s.addProperty("duration_minutes", minutes);
        }
        if (!notes.isEmpty()) {
            s.addProperty("notes", cut(notes, 1000));
        }
        return s;
    }

    @NonNull
    public static JsonArray array(@NonNull List<JsonObject> stops) {
        JsonArray out = new JsonArray();
        for (JsonElement s : stops) {
            out.add(s);
        }
        return out;
    }

    /**
     * "02:30 PM - 05:00 PM" → "14:30 - 17:00". Stops added in the planner store 24-hour times and
     * the trip screen reads the first "HH:mm", so AI times are stored the same way. Text with no
     * time in it is kept as it is.
     */
    @NonNull
    public static String timeSlot24h(@NonNull String raw) {
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("(\\d{1,2})[:.](\\d{2})\\s*([AaPp])?\\.?[Mm]?\\.?").matcher(raw);
        List<String> times = new ArrayList<>();
        while (m.find()) {
            int hour = Integer.parseInt(m.group(1));
            String ampm = m.group(3);
            if (ampm != null && hour <= 12) {
                boolean pm = ampm.equalsIgnoreCase("p");
                hour = hour % 12 + (pm ? 12 : 0);
            }
            if (hour > 23) {
                return raw.trim();
            }
            times.add(String.format(java.util.Locale.US, "%02d:%s", hour, m.group(2)));
        }
        return times.isEmpty() ? raw.trim() : String.join(" - ", times);
    }

    /** "$8 - $16" → 8, "Free admission" → 0: the lower end of a price the AI wrote as text. */
    public static double parseCost(@NonNull String text) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+(?:[.,]\\d+)?)").matcher(text);
        if (!m.find()) {
            return 0;
        }
        try {
            return Double.parseDouble(m.group(1).replace(',', '.'));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** "4.5 hours" → 270, "1h 30m" → 90, "45 min" → 45, "2-3 hours" → 120; unknown → 0. */
    public static int parseMinutes(@NonNull String text) {
        String t = text.toLowerCase(java.util.Locale.US);
        java.util.regex.Matcher h = java.util.regex.Pattern
                .compile("(\\d+(?:\\.\\d+)?)\\s*(?:-\\s*\\d+(?:\\.\\d+)?\\s*)?(?:h(?![a-z])|hr|hour)").matcher(t);
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("(\\d+)\\s*(?:-\\s*\\d+\\s*)?(?:m(?![a-z])|min)").matcher(t);
        double minutes = 0;
        if (h.find()) {
            minutes += Double.parseDouble(h.group(1)) * 60;
        }
        if (m.find()) {
            minutes += Integer.parseInt(m.group(1));
        }
        return (int) Math.round(minutes);
    }

    @NonNull
    public static String cut(@NonNull String text, int max) {
        String t = text.trim();
        return t.length() <= max ? t : t.substring(0, max - 1).trim() + "…";
    }
}
