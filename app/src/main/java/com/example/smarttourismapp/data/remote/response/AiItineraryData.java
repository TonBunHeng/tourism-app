package com.example.smarttourismapp.data.remote.response;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/**
 * Structured itinerary returned in {@code data.itinerary} by the AI backend.
 *
 * Shape (verified against the deployed API):
 * { title, destination, duration_days, formatted_total_budget,
 *   days: [ { day, theme, location, activities: [ { time, title, description, cost } ] } ] }
 */
public class AiItineraryData {

    private static final int MAX_DAYS_IN_CARD = 14;

    @SerializedName("language")
    private String language;

    @SerializedName("title")
    private String title;

    @SerializedName("destination")
    private String destination;

    @SerializedName("primary_destination")
    private String primaryDestination;

    @SerializedName("duration_days")
    private Double durationDays;

    @SerializedName("formatted_total_budget")
    private String formattedTotalBudget;

    @SerializedName("recommendation_note")
    private String recommendationNote;

    @SerializedName("days")
    private List<Day> days;

    public String getTitle() {
        return title;
    }

    public String getDestination() {
        return destination;
    }

    public Double getDurationDays() {
        return durationDays;
    }

    public String getFormattedTotalBudget() {
        return formattedTotalBudget;
    }

    public List<Day> getDays() {
        return days;
    }

    /**
     * Small pill text on the itinerary card: the destination, or a generic label.
     */
    public String getBadge() {
        if (isNotBlank(destination)) {
            return destination.trim();
        }
        if (isNotBlank(primaryDestination)) {
            return primaryDestination.trim();
        }
        return "Itinerary";
    }

    public String getDisplayTitle() {
        return isNotBlank(title) ? title.trim() : getBadge();
    }

    public String getDurationLabel() {
        if (durationDays != null && durationDays > 0) {
            int value = (int) Math.round(durationDays);
            return value + ("km".equals(language) ? " ថ្ងៃ" : (value == 1 ? " day" : " days"));
        }
        int size = days != null ? days.size() : 0;
        return size > 0 ? size + (size == 1 ? " day" : " days") : "Itinerary";
    }

    /**
     * Flattens the structured days into the body text shown inside the itinerary card.
     * Returns an empty string when the payload has no usable content.
     */
    public String buildBody() {
        StringBuilder builder = new StringBuilder();
        if (days != null && !days.isEmpty()) {
            int dayCount = Math.min(days.size(), MAX_DAYS_IN_CARD);
            for (int i = 0; i < dayCount; i++) {
                Day day = days.get(i);
                if (day == null) {
                    continue;
                }
                if (builder.length() > 0) {
                    builder.append("\n\n");
                }
                builder.append("km".equals(language) ? "ថ្ងៃទី " : "Day ")
                        .append(day.day > 0 ? day.day : (i + 1));
                if (isNotBlank(day.theme)) {
                    builder.append(" — ").append(day.theme.trim());
                }
                if (day.activities != null) {
                    for (Activity activity : day.activities) {
                        if (activity == null || !isNotBlank(activity.title)) {
                            continue;
                        }
                        builder.append("\n• ");
                        if (isNotBlank(activity.time)) {
                            builder.append(activity.time.trim()).append(" · ");
                        }
                        builder.append(activity.title.trim());
                        if (isNotBlank(activity.cost)) {
                            builder.append(" (").append(activity.cost.trim()).append(")");
                        }
                    }
                }
            }
        }
        if (isNotBlank(formattedTotalBudget)) {
            if (builder.length() > 0) {
                builder.append("\n\n");
            }
            builder.append("km".equals(language) ? "ថវិកាប៉ាន់ស្មាន៖ " : "Estimated budget: ").append(formattedTotalBudget.trim());
        }
        if (builder.length() == 0 && isNotBlank(recommendationNote)) {
            builder.append(recommendationNote.trim());
        }
        return builder.toString();
    }

    public static class Day {
        @SerializedName("day")
        private int day;

        @SerializedName("theme")
        private String theme;

        @SerializedName("location")
        private String location;

        @SerializedName("activities")
        private List<Activity> activities;
    }

    public static class Activity {
        @SerializedName("time")
        private String time;

        @SerializedName("title")
        private String title;

        @SerializedName("description")
        private String description;

        @SerializedName("cost")
        private String cost;
    }

    private static boolean isNotBlank(@Nullable String value) {
        return value != null && !value.trim().isEmpty();
    }
}
