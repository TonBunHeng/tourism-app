package com.example.smarttourismapp.data.repository;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.smarttourismapp.data.local.preferences.AiChatHistoryStore;
import com.example.smarttourismapp.data.local.preferences.SessionManager;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.model.AiChatSession;
import com.example.smarttourismapp.model.ChatMessage;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonObject;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Keeps the on-device AI chat history ({@link AiChatHistoryStore}) in step with the account's
 * conversations on the server, the same way the web sidebar does:
 * <ul>
 *     <li>list: local sessions + server-only sessions ({@code GET travel/ai/conversations})</li>
 *     <li>open: local messages first, server copy when the phone has none</li>
 *     <li>rename / delete: applied locally right away, then mirrored to the server</li>
 * </ul>
 * Guests only use local storage. Server failures never block the chat; the local copy wins.
 */
public final class AiChatHistoryRepository {

    private static final String TAG = "AiChatHistoryRepo";

    private final Context appContext;
    private final AiChatHistoryStore store;

    public interface SessionsCallback {
        void onSessions(@NonNull List<AiChatSession> sessions);
    }

    public interface MessagesCallback {
        void onMessages(@NonNull List<ChatMessage> messages);
    }

    public AiChatHistoryRepository(@NonNull Context context) {
        appContext = context.getApplicationContext();
        ApiClient.init(appContext);
        store = AiChatHistoryStore.getInstance(appContext);
    }

    @NonNull
    public AiChatHistoryStore getStore() {
        return store;
    }

    private boolean isSignedIn() {
        SessionManager session = SessionManager.getInstance(appContext);
        String token = session.getToken();
        return session.isLoggedIn() && token != null && !token.isEmpty();
    }

    /** Returns the local list immediately, then again after merging the server list (if any). */
    public void loadSessions(@NonNull SessionsCallback callback) {
        callback.onSessions(store.getSessions());
        if (!isSignedIn()) {
            return;
        }
        final String scope = store.currentScope();
        ApiClient.getTravelApi().getAiConversations().enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(@NonNull Call<JsonObject> call, @NonNull Response<JsonObject> response) {
                if (!response.isSuccessful() || response.body() == null
                        || !scope.equals(store.currentScope())) {
                    return;
                }
                List<AiChatSession> remote = new ArrayList<>();
                for (JsonObject c : Json.list(response.body(), "data")) {
                    String id = Json.str(c, "session_id");
                    if (id.isEmpty()) {
                        continue;
                    }
                    long created = parseMillis(Json.str(c, "created_at"));
                    AiChatSession s = new AiChatSession(id, Json.str(c, "title"), created);
                    long updated = parseMillis(Json.str(c, "last_message_at", "updated_at", "created_at"));
                    s.setUpdatedAt(updated > 0 ? updated : created);
                    s.setMessagesCount(Math.max(1, Json.integer(c, "messages_count")));
                    remote.add(s);
                }
                store.mergeServerSessions(remote);
                callback.onSessions(store.getSessions());
            }

            @Override
            public void onFailure(@NonNull Call<JsonObject> call, @NonNull Throwable t) {
                Log.d(TAG, "conversation list unavailable: " + t.getMessage());
            }
        });
    }

    /** Local messages if the phone has them, otherwise the server copy (cached locally). */
    public void loadMessages(@NonNull String sessionId, @NonNull MessagesCallback callback) {
        List<ChatMessage> local = store.getMessages(sessionId);
        if (!local.isEmpty() || !isSignedIn()) {
            callback.onMessages(local);
            return;
        }
        ApiClient.getTravelApi().getAiConversationMessages(serverId(sessionId)).enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(@NonNull Call<JsonObject> call, @NonNull Response<JsonObject> response) {
                List<ChatMessage> mapped = new ArrayList<>();
                if (response.isSuccessful() && response.body() != null) {
                    for (JsonObject m : Json.list(response.body(), "data")) {
                        mapServerMessage(m, mapped);
                    }
                }
                if (!mapped.isEmpty()) {
                    store.saveMessages(sessionId, mapped, null, null);
                }
                callback.onMessages(mapped);
            }

            @Override
            public void onFailure(@NonNull Call<JsonObject> call, @NonNull Throwable t) {
                callback.onMessages(new ArrayList<>());
            }
        });
    }

    /** Id the server knows a conversation by: its AI session id when that differs from the local key. */
    @NonNull
    private String serverId(@NonNull String sessionId) {
        AiChatSession session = store.getSession(sessionId);
        String aiId = session != null ? session.getAiSessionId() : null;
        return aiId != null && !aiId.isEmpty() ? aiId : sessionId;
    }

    public void renameSession(@NonNull String sessionId, @NonNull String newTitle) {
        String remoteId = serverId(sessionId);
        store.renameSession(sessionId, newTitle);
        if (!isSignedIn()) {
            return;
        }
        JsonObject body = new JsonObject();
        body.addProperty("title", newTitle.trim());
        ApiClient.getTravelApi().renameAiConversation(remoteId, body).enqueue(ignoreResult());
    }

    public void deleteSession(@NonNull String sessionId) {
        String remoteId = serverId(sessionId);
        store.deleteSession(sessionId);
        if (!isSignedIn()) {
            return;
        }
        ApiClient.getTravelApi().deleteAiConversation(remoteId).enqueue(ignoreResult());
    }

    // ---------------------------------------------------------------- mapping

    private static void mapServerMessage(@NonNull JsonObject m, @NonNull List<ChatMessage> out) {
        String content = Json.str(m, "content", "message");
        if (content.isEmpty()) {
            return;
        }
        String time = formatTime(parseMillis(Json.str(m, "created_at")));
        String role = Json.str(m, "role", "sender");
        if ("user".equalsIgnoreCase(role)) {
            out.add(ChatMessage.userText(content, time));
            return;
        }
        out.add(ChatMessage.aiText(content, time));
        List<String> chips = Json.strings(Json.obj(m, "metadata"), "suggestions");
        if (!chips.isEmpty()) {
            out.add(ChatMessage.suggestedQueries(chips));
        }
    }

    private static long parseMillis(@Nullable String raw) {
        if (raw == null || raw.length() < 19) {
            return 0L;
        }
        String head = raw.substring(0, 19).replace(' ', 'T');
        SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
        // Laravel serializes in UTC ("...Z"); a bare "Y-m-d H:i:s" is treated the same way.
        iso.setTimeZone(TimeZone.getTimeZone("UTC"));
        try {
            Date date = iso.parse(head);
            return date != null ? date.getTime() : 0L;
        } catch (ParseException ignored) {
            return 0L;
        }
    }

    @NonNull
    private static String formatTime(long millis) {
        return millis > 0
                ? new SimpleDateFormat("h:mm a", Locale.US).format(new Date(millis))
                : "";
    }

    @NonNull
    private static Callback<JsonObject> ignoreResult() {
        return new Callback<JsonObject>() {
            @Override
            public void onResponse(@NonNull Call<JsonObject> call, @NonNull Response<JsonObject> response) {
                // Local copy already updated; a 404 just means the server never had this chat.
            }

            @Override
            public void onFailure(@NonNull Call<JsonObject> call, @NonNull Throwable t) {
                Log.d(TAG, "history sync skipped: " + t.getMessage());
            }
        };
    }
}
