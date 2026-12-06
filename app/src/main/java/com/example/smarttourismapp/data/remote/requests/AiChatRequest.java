package com.example.smarttourismapp.data.remote.requests;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class AiChatRequest {
    @SerializedName("message")
    private final String message;

    @SerializedName("session_id")
    private final String sessionId;

    /** Active app language ("en"/"km") so answers, itineraries and places come back localized. */
    @SerializedName("language")
    private final String language;

    /**
     * Last turns of the conversation (role + content), sent like the web client does so the
     * answer keeps its context even when the serverless backend has forgotten the session.
     */
    @SerializedName("history")
    private final List<HistoryItem> history;

    public AiChatRequest(String message, String sessionId, @Nullable String language) {
        this(message, sessionId, language, null);
    }

    public AiChatRequest(
            String message,
            String sessionId,
            @Nullable String language,
            @Nullable List<HistoryItem> history
    ) {
        this.message = message;
        this.sessionId = sessionId;
        this.language = language;
        this.history = history == null || history.isEmpty() ? null : history;
    }

    public String getMessage() {
        return message;
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getLanguage() {
        return language;
    }

    @Nullable
    public List<HistoryItem> getHistory() {
        return history;
    }

    public static final class HistoryItem {
        @SerializedName("role")
        private final String role;

        @SerializedName("content")
        private final String content;

        public HistoryItem(String role, String content) {
            this.role = role;
            this.content = content;
        }

        public String getRole() {
            return role;
        }

        public String getContent() {
            return content;
        }
    }
}
