package com.example.smarttourismapp.data.remote.requests;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/**
 * Body for POST /api/chat/suggestions, the endpoint that returns context-aware follow-up
 * questions (the "action chips" under an AI reply).
 */
public class AiSuggestionRequest {

    @SerializedName("message")
    private final String message;

    @SerializedName("answer")
    private final String answer;

    @SerializedName("session_id")
    private final String sessionId;

    @SerializedName("language")
    private final String language;

    @SerializedName("refresh")
    private final boolean refresh;

    @SerializedName("current_suggestions")
    private final List<String> currentSuggestions;

    public AiSuggestionRequest(
            @Nullable String message,
            @Nullable String answer,
            @Nullable String sessionId,
            @Nullable String language,
            boolean refresh,
            @Nullable List<String> currentSuggestions
    ) {
        this.message = message;
        this.answer = answer;
        this.sessionId = sessionId;
        this.language = language;
        this.refresh = refresh;
        this.currentSuggestions = currentSuggestions;
    }
}
