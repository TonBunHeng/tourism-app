package com.example.smarttourismapp.ui.traveller.trips;

import android.content.Context;

import androidx.annotation.NonNull;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonObject;

/** Formatting shared by the trip screens. */
final class TripUi {

    private TripUi() {
    }

    @NonNull
    static String dateRange(@NonNull JsonObject t) {
        String start = Json.date(Json.str(t, "start_date"));
        String end = Json.date(Json.str(t, "end_date"));
        String destination = Json.str(t, "destination");
        String dates = start.isEmpty() ? "" : end.isEmpty() || end.equals(start) ? start : start + " → " + end;
        if (destination.isEmpty()) {
            return dates;
        }
        return dates.isEmpty() ? destination : destination + " • " + dates;
    }

    @NonNull
    static String summary(@NonNull Context c, @NonNull JsonObject t) {
        int days = Math.max(1, Json.integer(t, "duration_days"));
        int stops = Json.integer(t, "itineraries_count");
        int travelers = Math.max(1, Json.integer(t, "travelers"));
        return c.getResources().getQuantityString(R.plurals.tp_days, days, days) + " • "
                + c.getResources().getQuantityString(R.plurals.tp_stops, stops, stops) + " • "
                + c.getResources().getQuantityString(R.plurals.tp_travelers, travelers, travelers);
    }
}
