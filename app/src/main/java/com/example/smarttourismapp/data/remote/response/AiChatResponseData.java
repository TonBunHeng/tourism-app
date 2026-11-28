package com.example.smarttourismapp.data.remote.response;

import com.google.gson.annotations.SerializedName;

public class AiChatResponseData {
    @SerializedName("response")
    private String response;

    @SerializedName("reply")
    private String reply;

    @SerializedName("answer")
    private String answer;

    @SerializedName("session_id")
    private String sessionId;

    public String getBestReplyText() {
        if (reply != null && !reply.trim().isEmpty()) {
            return reply.trim();
        }
        if (response != null && !response.trim().isEmpty()) {
            return response.trim();
        }
        if (answer != null && !answer.trim().isEmpty()) {
            return answer.trim();
        }
        return "";
    }

    public String getSessionId() {
        return sessionId;
    }
}
