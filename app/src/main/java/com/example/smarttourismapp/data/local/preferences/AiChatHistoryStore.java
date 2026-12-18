package com.example.smarttourismapp.data.local.preferences;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.smarttourismapp.data.remote.response.AiPlaceSuggestion;
import com.example.smarttourismapp.data.remote.response.AiSource;
import com.example.smarttourismapp.model.AiChatSession;
import com.example.smarttourismapp.model.ChatMessage;
import com.example.smarttourismapp.model.User;
import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * On-device AI chat history, laid out like the web app's localStorage so both clients behave the
 * same way:
 * <ul>
 *     <li>{@code aichat_sessions_<scope>} - session list (max 50, newest first)</li>
 *     <li>{@code aichat_messages_<scope>_<sessionId>} - messages of one session</li>
 *     <li>{@code aichat_last_active_<scope>} - session reopened when the chat screen starts</li>
 * </ul>
 * {@code <scope>} isolates accounts on a shared phone: {@code <role>_<userId>} when signed in,
 * otherwise {@code guest}.
 */
public final class AiChatHistoryStore {

    private static final String PREF_NAME = "smart_tourism_ai_chat_history";
    private static final int MAX_SESSIONS = 50;
    private static final int MAX_TITLE_LENGTH = 48;
    private static final String ID_ALPHABET = "abcdefghijklmnopqrstuvwxyz0123456789";

    private static volatile AiChatHistoryStore instance;

    private final Context appContext;
    private final SharedPreferences prefs;
    private final Gson gson = new Gson();
    private final SecureRandom random = new SecureRandom();
    private final Type sessionListType = new TypeToken<List<AiChatSession>>() {}.getType();
    private final Type messageListType = new TypeToken<List<StoredMessage>>() {}.getType();

    private AiChatHistoryStore(@NonNull Context context) {
        appContext = context.getApplicationContext();
        prefs = appContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public static AiChatHistoryStore getInstance(@NonNull Context context) {
        if (instance == null) {
            synchronized (AiChatHistoryStore.class) {
                if (instance == null) {
                    instance = new AiChatHistoryStore(context);
                }
            }
        }
        return instance;
    }

    /**
     * {@code session_} + 32 random characters. Laravel ({@code POST travel/ai/chat}) treats the
     * old 8-character form as guessable and swaps it for a new id, which split one chat into
     * several server conversations; an unguessable id is kept as-is, so the history key and the
     * server's session id stay the same.
     */
    @NonNull
    public String newSessionId() {
        StringBuilder sb = new StringBuilder("session_");
        for (int i = 0; i < 32; i++) {
            sb.append(ID_ALPHABET.charAt(random.nextInt(ID_ALPHABET.length())));
        }
        return sb.toString();
    }

    @NonNull
    public String currentScope() {
        SessionManager session = SessionManager.getInstance(appContext);
        User user = session.getUser();
        if (user != null && user.getId() > 0) {
            String role = user.getRole() == null || user.getRole().trim().isEmpty()
                    ? "user"
                    : user.getRole().trim().toLowerCase(Locale.US);
            return role + "_" + user.getId();
        }
        return "guest";
    }

    // ---------------------------------------------------------------- sessions

    @NonNull
    public List<AiChatSession> getSessions() {
        List<AiChatSession> sessions = readSessions(currentScope());
        Collections.sort(sessions, (a, b) -> Long.compare(b.getUpdatedAt(), a.getUpdatedAt()));
        return sessions;
    }

    @Nullable
    public AiChatSession getSession(@Nullable String sessionId) {
        if (sessionId == null) {
            return null;
        }
        for (AiChatSession s : readSessions(currentScope())) {
            if (sessionId.equals(s.getSessionId())) {
                return s;
            }
        }
        return null;
    }

    public void renameSession(@NonNull String sessionId, @NonNull String newTitle) {
        String scope = currentScope();
        List<AiChatSession> sessions = readSessions(scope);
        for (AiChatSession s : sessions) {
            if (sessionId.equals(s.getSessionId())) {
                s.setTitle(clampTitle(newTitle));
            }
        }
        writeSessions(scope, sessions);
    }

    public void deleteSession(@NonNull String sessionId) {
        String scope = currentScope();
        List<AiChatSession> sessions = readSessions(scope);
        List<AiChatSession> kept = new ArrayList<>();
        for (AiChatSession s : sessions) {
            if (!sessionId.equals(s.getSessionId())) {
                kept.add(s);
            }
        }
        SharedPreferences.Editor editor = prefs.edit()
                .putString(sessionsKey(scope), gson.toJson(kept))
                .remove(messagesKey(scope, sessionId));
        if (sessionId.equals(prefs.getString(lastActiveKey(scope), null))) {
            editor.remove(lastActiveKey(scope));
        }
        editor.apply();
    }

    /**
     * Adds conversations that only exist on the server (e.g. started on the website) and takes
     * over titles renamed there. Local-only sessions are kept, as on the web.
     */
    public void mergeServerSessions(@NonNull List<AiChatSession> serverSessions) {
        if (serverSessions.isEmpty()) {
            return;
        }
        String scope = currentScope();
        List<AiChatSession> sessions = readSessions(scope);
        for (AiChatSession remote : serverSessions) {
            if (remote.getSessionId() == null) {
                continue;
            }
            AiChatSession local = null;
            for (AiChatSession s : sessions) {
                // Older chats are stored under their local key with the server's id in aiSessionId.
                if (remote.getSessionId().equals(s.getSessionId())
                        || remote.getSessionId().equals(s.getAiSessionId())) {
                    local = s;
                    break;
                }
            }
            if (local == null) {
                sessions.add(remote);
            } else if (remote.getTitle() != null && !remote.getTitle().trim().isEmpty()) {
                local.setTitle(remote.getTitle());
            }
        }
        writeSessions(scope, sessions);
    }

    // ---------------------------------------------------------------- messages

    @NonNull
    public List<ChatMessage> getMessages(@Nullable String sessionId) {
        if (sessionId == null) {
            return new ArrayList<>();
        }
        List<StoredMessage> stored = null;
        try {
            stored = gson.fromJson(prefs.getString(messagesKey(currentScope(), sessionId), null),
                    messageListType);
        } catch (RuntimeException ignored) {
            // Corrupt entry: treat as empty instead of crashing the chat screen.
        }
        List<ChatMessage> result = new ArrayList<>();
        if (stored != null) {
            for (StoredMessage m : stored) {
                ChatMessage message = m != null ? m.toChatMessage() : null;
                if (message != null) {
                    result.add(message);
                }
            }
        }
        return result;
    }

    /**
     * Persists the conversation and refreshes its list entry. The first user message becomes the
     * title of a new session, like the web sidebar.
     *
     * @param skipMessage bubble text that must not be stored (the in-flight placeholder)
     */
    public void saveMessages(
            @NonNull String sessionId,
            @NonNull List<ChatMessage> messages,
            @Nullable String aiSessionId,
            @Nullable String skipMessage
    ) {
        List<StoredMessage> stored = new ArrayList<>();
        String firstUserText = null;
        for (ChatMessage m : messages) {
            if (m.getType() == ChatMessage.TYPE_AI_TEXT && skipMessage != null
                    && skipMessage.equals(m.getMessage())) {
                continue;
            }
            if (firstUserText == null && m.getType() == ChatMessage.TYPE_USER_TEXT) {
                firstUserText = m.getMessage();
            }
            stored.add(StoredMessage.from(m));
        }
        if (stored.isEmpty()) {
            return;
        }

        String scope = currentScope();
        long now = System.currentTimeMillis();
        List<AiChatSession> sessions = readSessions(scope);
        AiChatSession entry = null;
        for (AiChatSession s : sessions) {
            if (sessionId.equals(s.getSessionId())) {
                entry = s;
                break;
            }
        }
        if (entry == null) {
            entry = new AiChatSession(sessionId, clampTitle(firstUserText), now);
            sessions.add(0, entry);
        } else if (entry.getTitle() == null || entry.getTitle().trim().isEmpty()) {
            entry.setTitle(clampTitle(firstUserText));
        }
        entry.setUpdatedAt(now);
        entry.setMessagesCount(stored.size());
        if (aiSessionId != null) {
            entry.setAiSessionId(aiSessionId);
        }

        prefs.edit()
                .putString(messagesKey(scope, sessionId), gson.toJson(stored))
                .putString(sessionsKey(scope), gson.toJson(trim(sessions)))
                .putString(lastActiveKey(scope), sessionId)
                .apply();
    }

    @Nullable
    public String getLastActiveSessionId() {
        return prefs.getString(lastActiveKey(currentScope()), null);
    }

    public void setLastActiveSessionId(@Nullable String sessionId) {
        String key = lastActiveKey(currentScope());
        if (sessionId == null) {
            prefs.edit().remove(key).apply();
        } else {
            prefs.edit().putString(key, sessionId).apply();
        }
    }

    // ---------------------------------------------------------------- internals

    @NonNull
    private List<AiChatSession> readSessions(@NonNull String scope) {
        try {
            List<AiChatSession> list = gson.fromJson(prefs.getString(sessionsKey(scope), null),
                    sessionListType);
            if (list != null) {
                List<AiChatSession> clean = new ArrayList<>();
                for (AiChatSession s : list) {
                    if (s != null && s.getSessionId() != null) {
                        clean.add(s);
                    }
                }
                return clean;
            }
        } catch (RuntimeException ignored) {
            // fall through
        }
        return new ArrayList<>();
    }

    private void writeSessions(@NonNull String scope, @NonNull List<AiChatSession> sessions) {
        prefs.edit().putString(sessionsKey(scope), gson.toJson(trim(sessions))).apply();
    }

    /** Keeps the 50 most recent sessions and drops the stored messages of the rest. */
    @NonNull
    private List<AiChatSession> trim(@NonNull List<AiChatSession> sessions) {
        if (sessions.size() <= MAX_SESSIONS) {
            return sessions;
        }
        List<AiChatSession> sorted = new ArrayList<>(sessions);
        Collections.sort(sorted, (a, b) -> Long.compare(b.getUpdatedAt(), a.getUpdatedAt()));
        String scope = currentScope();
        SharedPreferences.Editor editor = prefs.edit();
        for (AiChatSession dropped : sorted.subList(MAX_SESSIONS, sorted.size())) {
            editor.remove(messagesKey(scope, dropped.getSessionId()));
        }
        editor.apply();
        return new ArrayList<>(sorted.subList(0, MAX_SESSIONS));
    }

    @Nullable
    private static String clampTitle(@Nullable String title) {
        if (title == null) {
            return null;
        }
        String clean = title.trim().replaceAll("\\s+", " ");
        return clean.length() > MAX_TITLE_LENGTH ? clean.substring(0, MAX_TITLE_LENGTH) : clean;
    }

    private static String sessionsKey(String scope) {
        return "aichat_sessions_" + scope;
    }

    private static String messagesKey(String scope, String sessionId) {
        return "aichat_messages_" + scope + "_" + sessionId;
    }

    private static String lastActiveKey(String scope) {
        return "aichat_last_active_" + scope;
    }

    /** JSON shape of one stored bubble; kept separate so {@link ChatMessage} stays immutable. */
    private static final class StoredMessage {
        @SerializedName("type")
        int type;
        @SerializedName("message")
        String message;
        @SerializedName("timestamp")
        String timestamp;
        @SerializedName("badge")
        String badge;
        @SerializedName("title")
        String title;
        @SerializedName("duration")
        String duration;
        @SerializedName("suggestions")
        List<String> suggestedQueries;
        @SerializedName("places")
        List<AiPlaceSuggestion> placeSuggestions;
        @SerializedName("sources")
        List<AiSource> sources;

        static StoredMessage from(@NonNull ChatMessage m) {
            StoredMessage s = new StoredMessage();
            s.type = m.getType();
            s.message = m.getMessage();
            s.timestamp = m.getTimestamp();
            s.badge = m.getBadge();
            s.title = m.getTitle();
            s.duration = m.getDuration();
            s.suggestedQueries = m.getSuggestedQueries().isEmpty()
                    ? null : new ArrayList<>(m.getSuggestedQueries());
            s.placeSuggestions = m.getPlaceSuggestions().isEmpty()
                    ? null : new ArrayList<>(m.getPlaceSuggestions());
            s.sources = m.getSources().isEmpty() ? null : new ArrayList<>(m.getSources());
            return s;
        }

        @Nullable
        ChatMessage toChatMessage() {
            String text = message != null ? message : "";
            String time = timestamp != null ? timestamp : "";
            switch (type) {
                case ChatMessage.TYPE_USER_TEXT:
                    return ChatMessage.userText(text, time);
                case ChatMessage.TYPE_AI_TEXT:
                    return ChatMessage.aiText(text, time, sources);
                case ChatMessage.TYPE_AI_ITINERARY:
                    return ChatMessage.aiItinerary(badge, title, duration, text, time);
                case ChatMessage.TYPE_AI_TOOL:
                    return ChatMessage.aiTool(badge, title, duration, text, time);
                case ChatMessage.TYPE_AI_PLACES:
                    return placeSuggestions == null || placeSuggestions.isEmpty()
                            ? null : ChatMessage.aiPlaces(new ArrayList<>(placeSuggestions));
                case ChatMessage.TYPE_SUGGESTED_QUERIES:
                    return suggestedQueries == null || suggestedQueries.isEmpty()
                            ? null : ChatMessage.suggestedQueries(new ArrayList<>(suggestedQueries));
                case ChatMessage.TYPE_DATE_DIVIDER:
                    return ChatMessage.dateDivider(text);
                default:
                    return null;
            }
        }
    }
}
