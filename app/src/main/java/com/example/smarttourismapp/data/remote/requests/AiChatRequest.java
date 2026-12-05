package com.example.smarttourismapp.data.remote.requests;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

public class AiChatRequest {
    @SerializedName("message")
    private final String message;

    @SerializedName("session_id")
    private final String sessionId;

    /** Active app language ("en"/"km") so answers, itineraries and places come back localized. */
    @SerializedName("language")
    private final String language;

    public AiChatRequest(String message, String sessionId, @Nullable String language) {
        this.message = message;
        this.sessionId = sessionId;
        this.language = language;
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
}
