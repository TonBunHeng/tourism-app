package com.example.smarttourismapp.model;

import java.util.Collections;
import java.util.List;

public class ChatMessage {

    public static final int TYPE_DATE_DIVIDER = 0;
    public static final int TYPE_AI_TEXT = 1;
    public static final int TYPE_SUGGESTED_QUERIES = 2;
    public static final int TYPE_USER_TEXT = 3;
    public static final int TYPE_AI_ITINERARY = 4;

    private final int type;
    private final String message;
    private final String timestamp;
    private final String badge;
    private final String title;
    private final String duration;
    private final List<String> suggestedQueries;

    private ChatMessage(
            int type,
            String message,
            String timestamp,
            String badge,
            String title,
            String duration,
            List<String> suggestedQueries
    ) {
        this.type = type;
        this.message = message;
        this.timestamp = timestamp;
        this.badge = badge;
        this.title = title;
        this.duration = duration;
        this.suggestedQueries = suggestedQueries == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(suggestedQueries);
    }

    public static ChatMessage dateDivider(String dateLabel) {
        return new ChatMessage(TYPE_DATE_DIVIDER, dateLabel, "", "", "", "", null);
    }

    public static ChatMessage aiText(String message, String timestamp) {
        return new ChatMessage(TYPE_AI_TEXT, message, timestamp, "", "", "", null);
    }

    public static ChatMessage suggestedQueries(List<String> queries) {
        return new ChatMessage(TYPE_SUGGESTED_QUERIES, "", "", "", "", "", queries);
    }

    public static ChatMessage userText(String message, String timestamp) {
        return new ChatMessage(TYPE_USER_TEXT, message, timestamp, "", "", "", null);
    }

    public static ChatMessage aiItinerary(
            String badge,
            String title,
            String duration,
            String body,
            String timestamp
    ) {
        return new ChatMessage(TYPE_AI_ITINERARY, body, timestamp, badge, title, duration, null);
    }

    public int getType() {
        return type;
    }

    public String getMessage() {
        return message;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public String getBadge() {
        return badge;
    }

    public String getTitle() {
        return title;
    }

    public String getDuration() {
        return duration;
    }

    public List<String> getSuggestedQueries() {
        return suggestedQueries;
    }
}
