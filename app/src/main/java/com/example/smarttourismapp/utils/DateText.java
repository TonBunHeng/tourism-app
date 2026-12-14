package com.example.smarttourismapp.utils;

import android.content.Context;
import android.text.format.DateFormat;
import android.text.format.DateUtils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * Server dates as people read them: "Wed, Dec 9 · 10:00 AM" in the phone's language, clock
 * format (12/24 h) and time zone. The year only appears for dates outside the current year.
 * Anything that can't be parsed is returned as the server sent it, never dropped.
 */
public final class DateText {

    private DateText() {
    }

    /**
     * A calendar day ({@code 2026-12-09}) with an optional wall-clock time ({@code 10:00:00}),
     * e.g. a booking's date and slot. No time-zone shift: the slot is local to the venue.
     */
    @NonNull
    public static String dayAndTime(@NonNull Context c, @Nullable String rawDate, @Nullable String rawTime) {
        String date = Json.date(rawDate);
        String day = date;
        try {
            Date d = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(date);
            if (d != null) {
                day = DateUtils.formatDateTime(c, d.getTime(), dayFlags(d));
            }
        } catch (ParseException ignored) {
            // keep the raw date
        }
        String time = rawTime == null ? "" : rawTime.trim();
        java.util.regex.Matcher twelve = java.util.regex.Pattern
                .compile("^(\\d{1,2}:\\d{2})\\s*([AaPp])\\.?[Mm]").matcher(time);
        if (twelve.find()) {
            // "02:30 PM": read as 12-hour, or the PM is lost.
            try {
                Date t = new SimpleDateFormat("h:mm a", Locale.US)
                        .parse(twelve.group(1) + " " + twelve.group(2).toUpperCase(Locale.US) + "M");
                if (t != null) {
                    time = DateFormat.getTimeFormat(c).format(t);
                }
            } catch (ParseException ignored) {
                // keep the raw time
            }
        } else if (time.length() >= 5) {
            try {
                Date t = new SimpleDateFormat("HH:mm", Locale.US).parse(time.substring(0, 5));
                if (t != null) {
                    time = DateFormat.getTimeFormat(c).format(t);
                }
            } catch (ParseException ignored) {
                // keep the raw time
            }
        }
        if (day.isEmpty()) {
            return time;
        }
        return time.isEmpty() ? day : day + " · " + time;
    }

    /**
     * An instant from the API ({@code 2026-12-09T09:56:23.000000Z}), shown in the phone's time
     * zone; one without an offset is taken as UTC (the backend's zone). A bare date falls back
     * to {@link #dayAndTime}.
     */
    @NonNull
    public static String instant(@NonNull Context c, @Nullable String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return "";
        }
        String s = raw.trim();
        if (s.length() <= 10) {
            return dayAndTime(c, s, null);
        }
        Date d = parseInstant(s);
        if (d == null) {
            return Json.date(s);
        }
        return DateUtils.formatDateTime(c, d.getTime(), dayFlags(d))
                + " · " + DateFormat.getTimeFormat(c).format(d);
    }

    /** Like {@link #instant} but the day only, e.g. when a badge was unlocked. */
    @NonNull
    public static String day(@NonNull Context c, @Nullable String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return "";
        }
        String s = raw.trim();
        Date d = s.length() <= 10 ? null : parseInstant(s);
        return d == null ? dayAndTime(c, Json.date(s), null) : DateUtils.formatDateTime(c, d.getTime(), dayFlags(d));
    }

    /** Time of day of an API instant in the phone's zone ("3:45 PM"), or "" when unreadable. */
    @NonNull
    public static String time(@NonNull Context c, @Nullable String raw) {
        long at = epochMillis(raw);
        return at < 0 ? "" : DateFormat.getTimeFormat(c).format(new Date(at));
    }

    /** An API instant as epoch milliseconds, or -1 when missing or unreadable. */
    public static long epochMillis(@Nullable String raw) {
        if (raw == null || raw.trim().length() <= 10) {
            return -1;
        }
        Date d = parseInstant(raw.trim());
        return d == null ? -1 : d.getTime();
    }

    @Nullable
    private static Date parseInstant(@NonNull String s) {
        // Drop fractional seconds so one pattern covers "…:23Z", "…:23.000000Z" and "…:23+07:00".
        String normalized = s.replaceFirst("(\\d{2}:\\d{2}:\\d{2})\\.\\d+", "$1").replace(' ', 'T');
        String[] patterns = {"yyyy-MM-dd'T'HH:mm:ssXXX", "yyyy-MM-dd'T'HH:mm:ss"};
        for (String pattern : patterns) {
            try {
                SimpleDateFormat f = new SimpleDateFormat(pattern, Locale.US);
                // The backend runs in UTC, so a timestamp without an offset is UTC.
                f.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
                Date d = f.parse(normalized);
                if (d != null) {
                    return d;
                }
            } catch (ParseException | IllegalArgumentException ignored) {
                // try the next pattern
            }
        }
        return null;
    }

    private static int dayFlags(Date d) {
        int flags = DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_SHOW_WEEKDAY | DateUtils.FORMAT_ABBREV_ALL;
        Calendar cal = Calendar.getInstance();
        int thisYear = cal.get(Calendar.YEAR);
        cal.setTime(d);
        if (cal.get(Calendar.YEAR) != thisYear) {
            flags |= DateUtils.FORMAT_SHOW_YEAR;
        }
        return flags;
    }
}
