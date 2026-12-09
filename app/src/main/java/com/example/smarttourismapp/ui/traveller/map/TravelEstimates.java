package com.example.smarttourismapp.ui.traveller.map;

import androidx.annotation.NonNull;

import java.util.Locale;

/**
 * Distance and rough travel time between two coordinates, without a routing service: the
 * straight-line (great-circle) distance is stretched by a road factor and divided by a typical
 * speed for each way of travelling. Shown to travellers as estimates.
 */
public final class TravelEstimates {

    public enum Mode {
        WALK(4.5),
        BICYCLE(14),
        MOTORCYCLE(30),
        CAR(35);

        /** Typical door-to-door speed in km/h on Cambodian roads, stops included. */
        public final double kmh;

        Mode(double kmh) {
            this.kmh = kmh;
        }
    }

    /** Roads are longer than the straight line between two points. */
    static final double ROAD_FACTOR = 1.3;
    private static final double EARTH_RADIUS_KM = 6371.0;

    private TravelEstimates() {
    }

    public static double straightLineKm(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return 2 * EARTH_RADIUS_KM * Math.asin(Math.min(1, Math.sqrt(a)));
    }

    public static double roadKm(double straightKm) {
        return straightKm * ROAD_FACTOR;
    }

    /** Whole minutes, at least 1. */
    public static int minutes(double straightKm, @NonNull Mode mode) {
        return Math.max(1, (int) Math.round(roadKm(straightKm) / mode.kmh * 60));
    }

    /** "850 m" below 1 km, "4.2 km" below 100 km, "312 km" beyond. */
    @NonNull
    public static String formatDistance(double km) {
        if (km < 1) {
            return Math.round(km * 1000 / 10.0) * 10 + " m";
        }
        if (km < 100) {
            return String.format(Locale.US, "%.1f km", km);
        }
        return String.format(Locale.US, "%d km", Math.round(km));
    }

    /** "12 min", "1 h 05 min", "26 h". Unit labels come from the caller's resources. */
    @NonNull
    public static String formatDuration(int minutes, @NonNull String minLabel, @NonNull String hourLabel) {
        if (minutes < 60) {
            return minutes + " " + minLabel;
        }
        int h = minutes / 60;
        int m = minutes % 60;
        if (h >= 24 || m == 0) {
            return h + " " + hourLabel;
        }
        return String.format(Locale.US, "%d %s %02d %s", h, hourLabel, m, minLabel);
    }

    /** Google Maps travel-mode parameter for directions links. */
    @NonNull
    public static String mapsTravelMode(@NonNull Mode mode) {
        switch (mode) {
            case WALK: return "walking";
            case BICYCLE: return "bicycling";
            case MOTORCYCLE: return "two-wheeler";
            default: return "driving";
        }
    }
}
