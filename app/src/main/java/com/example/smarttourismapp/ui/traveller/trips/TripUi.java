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
    static String dateRange(@NonNull Context c, @NonNull JsonObject t) {
        String start = Json.date(Json.str(t, "start_date"));
        String end = Json.date(Json.str(t, "end_date"));
        String destination = Json.str(t, "destination");
        String dates = formatDates(c, start, end);
        if (destination.isEmpty()) {
            return dates;
        }
        return dates.isEmpty() ? destination : destination + " • " + dates;
    }

    /**
     * "2026-12-26".."2026-12-28" → "Dec 26 – 28, 2026" in the app's language; dates the API
     * sends in another shape are shown as they are.
     */
    @NonNull
    static String formatDates(@NonNull Context c, @NonNull String start, @NonNull String end) {
        if (start.isEmpty()) {
            return "";
        }
        Long startMs = dayMillis(start);
        Long endMs = end.isEmpty() ? startMs : dayMillis(end);
        if (startMs == null || endMs == null || endMs < startMs) {
            return end.isEmpty() || end.equals(start) ? start : start + " – " + end;
        }
        int flags = android.text.format.DateUtils.FORMAT_SHOW_DATE
                | android.text.format.DateUtils.FORMAT_SHOW_YEAR
                | android.text.format.DateUtils.FORMAT_ABBREV_MONTH
                | android.text.format.DateUtils.FORMAT_UTC;
        return android.text.format.DateUtils.formatDateRange(c, startMs, endMs, flags);
    }

    /** Noon UTC of a "yyyy-MM-dd" day, so a one-day range never spills into the next date. */
    @androidx.annotation.Nullable
    private static Long dayMillis(@NonNull String day) {
        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US);
        f.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
        f.setLenient(false);
        try {
            java.util.Date d = f.parse(day);
            return d == null ? null : d.getTime() + 12L * 60 * 60 * 1000;
        } catch (java.text.ParseException e) {
            return null;
        }
    }

    /** Trip status in the app's language; unknown values fall back to the API text. */
    @NonNull
    static String statusLabel(@NonNull Context c, @androidx.annotation.Nullable String status) {
        String s = status == null ? "" : status.trim().toLowerCase(java.util.Locale.US);
        switch (s) {
            case "planning": return c.getString(R.string.tp_status_planning);
            case "confirmed": return c.getString(R.string.tp_status_confirmed);
            case "completed": return c.getString(R.string.tp_status_completed);
            case "cancelled":
            case "canceled": return c.getString(R.string.tp_status_cancelled);
            default: return Json.humanize(status);
        }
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
