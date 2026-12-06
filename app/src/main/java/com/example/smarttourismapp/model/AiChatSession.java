package com.example.smarttourismapp.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * One entry of the AI chat history list (mirrors the web sidebar session object:
 * {@code session_id, title, created_at, updated_at, messages_count}).
 */
public class AiChatSession {

    @SerializedName("session_id")
    private String sessionId;

    @SerializedName("title")
    private String title;

    /** Epoch millis. */
    @SerializedName("created_at")
    private long createdAt;

    /** Epoch millis, used to order the list newest first. */
    @SerializedName("updated_at")
    private long updatedAt;

    @SerializedName("messages_count")
    private int messagesCount;

    /**
     * Session id the AI backend answered with; differs from {@link #sessionId} only when the
     * backend dropped the client id and issued its own.
     */
    @SerializedName("ai_session_id")
    private String aiSessionId;

    public AiChatSession() {
    }

    public AiChatSession(@NonNull String sessionId, @Nullable String title, long createdAt) {
        this.sessionId = sessionId;
        this.title = title;
        this.createdAt = createdAt;
        this.updatedAt = createdAt;
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(long updatedAt) {
        this.updatedAt = updatedAt;
    }

    public int getMessagesCount() {
        return messagesCount;
    }

    public void setMessagesCount(int messagesCount) {
        this.messagesCount = messagesCount;
    }

    @Nullable
    public String getAiSessionId() {
        return aiSessionId;
    }

    public void setAiSessionId(@Nullable String aiSessionId) {
        this.aiSessionId = aiSessionId;
    }
}
