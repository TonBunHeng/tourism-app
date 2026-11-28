package com.example.smarttourismapp.data.remote.requests;

import com.google.gson.annotations.SerializedName;

public class AiChatRequest {
    @SerializedName("message")
    private final String message;

    @SerializedName("session_id")
    private final String sessionId;

    public AiChatRequest(String message, String sessionId) {
        this.message = message;
        this.sessionId = sessionId;
    }

    public String getMessage() {
        return message;
    }

    public String getSessionId() {
        return sessionId;
    }
}
