package com.example.smarttourismapp.data.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.VisibleForTesting;
import androidx.annotation.Nullable;

import com.example.smarttourismapp.data.remote.AiApiService;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.requests.AiChatRequest;
import com.example.smarttourismapp.data.remote.response.AiChatResponseData;
import com.example.smarttourismapp.data.remote.response.AiItineraryData;
import com.example.smarttourismapp.data.remote.response.AiPlaceSuggestion;
import com.example.smarttourismapp.data.remote.response.AiSource;
import com.example.smarttourismapp.data.remote.response.AiSuggestionsResponse;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.example.smarttourismapp.utils.LocaleHelper;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Network gateway for the AngkorVerse AI assistant, reached through the Laravel travel API
 * ({@code POST travel/ai/chat}, {@code travel/ai/suggestions}) via {@link ApiClient#getAiApiService()}.
 * Laravel records the conversation for signed-in travellers, so chats started here show up in
 * {@code GET travel/ai/conversations} (and on the website).
 *
 * Responsibilities:
 * - expose the structured parts of a chat reply (answer text, itinerary, place cards, follow-up
 *   chips) instead of only the raw text;
 * - retry transient failures automatically with exponential backoff (1s, 2s) because Gemini
 *   answers regularly take 15-25s and Vercel cold starts / gateway hiccups are otherwise
 *   surfaced to the user as "cannot connect";
 * - recover from a rejected session by retrying once without the previously issued session id;
 * - deliver every callback on the main thread and support cancellation tied to the view.
 */
public final class AiChatRepository {

    private static final String TAG = "AiChatRepository";

    private static final int MAX_ATTEMPTS = 3;
    private static final long BASE_RETRY_DELAY_MS = 1_000L;
    private static final long MAX_RETRY_DELAY_MS = 10_000L;

    private static final Gson GSON = new Gson();

    private static volatile AiChatRepository instance;
    @Nullable
    private static volatile Context appContext;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private AiChatRepository() {
    }

    public static void init(@NonNull Context context) {
        appContext = context.getApplicationContext();
        ApiClient.init(appContext);
        getInstance();
    }

    /**
     * Language the backend should answer in, resolved from the app locale on every request so a
     * language switch applies to the next message without any extra wiring.
     */
    @NonNull
    private static String currentLanguage() {
        return LocaleHelper.getCurrentLanguageTag(appContext);
    }

    public static AiChatRepository getInstance() {
        if (instance == null) {
            synchronized (AiChatRepository.class) {
                if (instance == null) {
                    instance = new AiChatRepository();
                }
            }
        }
        return instance;
    }

    /** Cancellation handle for an in-flight AI request. */
    public interface Request {
        void cancel();

        boolean isCancelled();
    }

    public interface OnAiReplyListener {
        void onAiReply(@NonNull AiReply reply);
    }

    public interface OnSuggestionsListener {
        /** @param suggestions never null; empty means "keep whatever is on screen". */
        void onSuggestions(@NonNull List<String> suggestions);
    }

    /** Result of a chat call, including the structured payload used by the card renderers. */
    public static final class AiReply {
        private final boolean success;
        private final boolean networkError;
        private final String answer;
        private final String sessionId;
        private final List<AiPlaceSuggestion> places;
        private final AiItineraryData itinerary;
        private final List<String> suggestions;
        private final List<AiSource> sources;
        private final JsonArray tools;

        private AiReply(
                boolean success,
                boolean networkError,
                @Nullable String answer,
                @Nullable String sessionId,
                @Nullable List<AiPlaceSuggestion> places,
                @Nullable AiItineraryData itinerary,
                @Nullable List<String> suggestions,
                @Nullable List<AiSource> sources,
                @Nullable JsonArray tools
        ) {
            this.success = success;
            this.networkError = networkError;
            this.answer = answer != null ? answer : "";
            this.sessionId = sessionId;
            this.places = places != null ? places : Collections.emptyList();
            this.itinerary = itinerary;
            this.suggestions = suggestions != null ? suggestions : Collections.emptyList();
            this.sources = sources != null ? sources : Collections.emptyList();
            this.tools = tools != null ? tools : new JsonArray();
        }

        static AiReply success(@NonNull AiChatResponseData data) {
            return new AiReply(
                    true,
                    false,
                    data.getBestReplyText(),
                    data.getSessionId(),
                    data.getPlaceSuggestions(),
                    data.getItinerary(),
                    data.getSuggestions(),
                    data.getSources(),
                    data.getTools()
            );
        }

        static AiReply failure(boolean networkError) {
            return new AiReply(false, networkError, "", null, null, null, null, null, null);
        }

        public boolean isSuccess() {
            return success;
        }

        /** True when the request never reached the backend (timeout, DNS, connection reset). */
        public boolean isNetworkError() {
            return networkError;
        }

        public String getAnswer() {
            return answer;
        }

        @Nullable
        public String getSessionId() {
            return sessionId;
        }

        public List<AiPlaceSuggestion> getPlaces() {
            return places;
        }

        @Nullable
        public AiItineraryData getItinerary() {
            return itinerary;
        }

        public List<String> getSuggestions() {
            return suggestions;
        }

        public List<AiSource> getSources() {
            return sources;
        }

        /** The reply's travel tool results (weather, exchange rate, transport, events, ...). */
        @NonNull
        public JsonArray getTools() {
            return tools;
        }
    }

    /**
     * Sends a chat message, retrying transient failures with exponential backoff.
     */
    public Request sendMessage(
            @NonNull String message,
            @Nullable String sessionId,
            @NonNull OnAiReplyListener listener
    ) {
        return sendMessage(message, sessionId, null, listener);
    }

    /**
     * Sends a chat message together with the previous turns of the conversation (role/content),
     * matching the web client's {@code history} payload.
     */
    public Request sendMessage(
            @NonNull String message,
            @Nullable String sessionId,
            @Nullable List<AiChatRequest.HistoryItem> history,
            @NonNull OnAiReplyListener listener
    ) {
        RequestHandle handle = new RequestHandle();
        attemptChat(handle, message, sessionId, history, true, 1, listener);
        return handle;
    }

    /**
     * Loads follow-up question chips for the empty state or for a finished answer.
     *
     * @param refresh            asks the backend to produce a different set than before
     * @param currentSuggestions chips already on screen; sent so the backend can exclude them
     */
    public Request fetchSuggestions(
            @Nullable String message,
            @Nullable String answer,
            @Nullable String sessionId,
            boolean refresh,
            @Nullable List<String> currentSuggestions,
            @NonNull OnSuggestionsListener listener
    ) {
        RequestHandle handle = new RequestHandle();
        attemptSuggestions(handle, message, answer, sessionId, refresh, currentSuggestions, 1, listener);
        return handle;
    }

    private void attemptChat(
            @NonNull RequestHandle handle,
            @NonNull String message,
            @Nullable String sessionId,
            @Nullable List<AiChatRequest.HistoryItem> history,
            boolean sessionResetAllowed,
            int attempt,
            @NonNull OnAiReplyListener listener
    ) {
        if (handle.isCancelled()) {
            return;
        }
        AiApiService service = ApiClient.getAiApiService();
        Call<JsonObject> call = service.sendAiChat(chatBody(message, sessionId, currentLanguage()));
        handle.track(call);
        final int currentAttempt = attempt;
        Log.d(TAG, "chat attempt " + currentAttempt + "/" + MAX_ATTEMPTS
                + (sessionId != null ? " (session)" : " (no session)"));

        call.enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(
                    @NonNull Call<JsonObject> call,
                    @NonNull Response<JsonObject> response
            ) {
                if (handle.isCancelled()) {
                    return;
                }
                AiChatResponseData data = response.isSuccessful() ? parseChatResponse(response.body()) : null;
                if (data != null) {
                    deliverReply(handle, listener, AiReply.success(data));
                    return;
                }

                int code = response.code();
                if (sessionResetAllowed && sessionId != null && isSessionRejected(code)) {
                    // The server forgot/refused the conversation: continue as a fresh session.
                    Log.w(TAG, "session rejected with HTTP " + code + ", retrying without session");
                    attemptChat(handle, message, null, history, false, currentAttempt, listener);
                    return;
                }
                if (isRetryableStatus(code) && currentAttempt < MAX_ATTEMPTS) {
                    scheduleRetry(handle, currentAttempt, retryAfterMs(response), () ->
                            attemptChat(handle, message, sessionId, history, sessionResetAllowed,
                                    currentAttempt + 1, listener)
                    );
                    return;
                }
                Log.w(TAG, "chat failed with HTTP " + code + " after " + currentAttempt + " attempt(s)");
                deliverReply(handle, listener, AiReply.failure(false));
            }

            @Override
            public void onFailure(
                    @NonNull Call<JsonObject> call,
                    @NonNull Throwable t
            ) {
                if (handle.isCancelled()) {
                    return;
                }
                boolean transientFailure = t instanceof IOException;
                if (transientFailure && currentAttempt < MAX_ATTEMPTS) {
                    Log.w(TAG, "chat attempt " + currentAttempt + " failed: " + t.getMessage());
                    scheduleRetry(handle, currentAttempt, -1L, () ->
                            attemptChat(handle, message, sessionId, history, sessionResetAllowed,
                                    currentAttempt + 1, listener)
                    );
                    return;
                }
                Log.w(TAG, "chat gave up after " + currentAttempt + " attempt(s)", t);
                deliverReply(handle, listener, AiReply.failure(true));
            }
        });
    }

    private void attemptSuggestions(
            @NonNull RequestHandle handle,
            @Nullable String message,
            @Nullable String answer,
            @Nullable String sessionId,
            boolean refresh,
            @Nullable List<String> currentSuggestions,
            int attempt,
            @NonNull OnSuggestionsListener listener
    ) {
        if (handle.isCancelled()) {
            return;
        }
        Call<AiSuggestionsResponse> call = ApiClient.getAiApiService()
                .getAiSuggestions(suggestionsBody(message, answer, currentLanguage(), refresh, currentSuggestions));
        handle.track(call);
        final int currentAttempt = attempt;
        Log.d(TAG, "suggestions attempt " + currentAttempt + (refresh ? " (refresh)" : "")
                + " language=" + currentLanguage());

        call.enqueue(new Callback<AiSuggestionsResponse>() {
            @Override
            public void onResponse(
                    @NonNull Call<AiSuggestionsResponse> call,
                    @NonNull Response<AiSuggestionsResponse> response
            ) {
                if (handle.isCancelled()) {
                    return;
                }
                if (response.isSuccessful() && response.body() != null) {
                    List<String> suggestions = response.body().getSuggestions();
                    deliverSuggestions(handle, listener, suggestions != null
                            ? suggestions
                            : Collections.emptyList());
                    return;
                }
                if (isRetryableStatus(response.code()) && currentAttempt < 2) {
                    scheduleRetry(handle, currentAttempt, retryAfterMs(response), () ->
                            attemptSuggestions(handle, message, answer, sessionId, refresh,
                                    currentSuggestions, currentAttempt + 1, listener)
                    );
                    return;
                }
                Log.w(TAG, "suggestions failed with HTTP " + response.code());
                deliverSuggestions(handle, listener, Collections.emptyList());
            }

            @Override
            public void onFailure(@NonNull Call<AiSuggestionsResponse> call, @NonNull Throwable t) {
                if (handle.isCancelled()) {
                    return;
                }
                if (t instanceof IOException && currentAttempt < 2) {
                    scheduleRetry(handle, currentAttempt, -1L, () ->
                            attemptSuggestions(handle, message, answer, sessionId, refresh,
                                    currentSuggestions, currentAttempt + 1, listener)
                    );
                    return;
                }
                Log.w(TAG, "suggestions gave up: " + t.getMessage());
                deliverSuggestions(handle, listener, Collections.emptyList());
            }
        });
    }

    /** Fields {@code POST travel/ai/chat} validates; Laravel keeps context by session_id. */
    @VisibleForTesting
    static JsonObject chatBody(@NonNull String message, @Nullable String sessionId, @Nullable String language) {
        JsonObject body = new JsonObject();
        body.addProperty("message", message);
        if (sessionId != null && !sessionId.isEmpty()) {
            body.addProperty("session_id", sessionId);
        }
        if (language != null && !language.isEmpty()) {
            body.addProperty("language", language);
        }
        return body;
    }

    @VisibleForTesting
    static JsonObject suggestionsBody(
            @Nullable String message,
            @Nullable String answer,
            @Nullable String language,
            boolean refresh,
            @Nullable List<String> currentSuggestions
    ) {
        JsonObject body = new JsonObject();
        body.addProperty("message", message != null ? message : "");
        body.addProperty("answer", answer != null ? answer : "");
        body.addProperty("language", language != null ? language : "en");
        body.addProperty("refresh", refresh);
        JsonArray current = new JsonArray();
        if (currentSuggestions != null) {
            for (String s : currentSuggestions) {
                current.add(s);
            }
        }
        body.add("current_suggestions", current);
        return body;
    }

    /**
     * Reads Laravel's chat envelope:
     * {@code {success, data: {response, session_id, data: {suggestions, related_places, itinerary, ...}}}}.
     * The AI payload sits in {@code data.data}; the reply text and the session id Laravel actually
     * used (it replaces guessable or foreign ids) sit one level up and win.
     *
     * @return null when the body is missing, unsuccessful or has no reply text
     */
    @VisibleForTesting
    @Nullable
    static AiChatResponseData parseChatResponse(@Nullable JsonObject body) {
        if (body == null) {
            return null;
        }
        JsonElement success = body.get("success");
        if (success != null && success.isJsonPrimitive() && !success.getAsBoolean()) {
            return null;
        }
        JsonElement dataEl = body.get("data");
        if (dataEl == null || !dataEl.isJsonObject()) {
            return null;
        }
        JsonObject outer = dataEl.getAsJsonObject();
        JsonElement innerEl = outer.get("data");
        JsonObject merged = innerEl != null && innerEl.isJsonObject()
                ? innerEl.getAsJsonObject().deepCopy()
                : new JsonObject();
        for (String key : new String[]{"response", "reply", "answer"}) {
            JsonElement v = outer.get(key);
            if (v != null && v.isJsonPrimitive() && !merged.has(key)) {
                merged.add(key, v);
            }
        }
        JsonElement sid = outer.get("session_id");
        if (sid != null && sid.isJsonPrimitive()) {
            merged.add("session_id", sid);
        }
        try {
            AiChatResponseData data = GSON.fromJson(merged, AiChatResponseData.class);
            String text = data != null ? data.getBestReplyText() : null;
            return text != null && !text.trim().isEmpty() ? data : null;
        } catch (RuntimeException e) {
            Log.w(TAG, "unreadable chat payload", e);
            return null;
        }
    }

    private void scheduleRetry(
            @NonNull RequestHandle handle,
            int attempt,
            long retryAfterMs,
            @NonNull Runnable retryAction
    ) {
        long delayMs = retryAfterMs > 0 ? retryAfterMs : backoffDelayMs(attempt);
        Log.d(TAG, "retrying in " + delayMs + "ms (after attempt " + attempt + ")");
        Runnable task = () -> {
            if (!handle.isCancelled()) {
                retryAction.run();
            }
        };
        handle.schedule(task);
        mainHandler.postDelayed(task, delayMs);
    }

    @VisibleForTesting
    static long backoffDelayMs(int attempt) {
        long delay = BASE_RETRY_DELAY_MS * (1L << Math.max(0, attempt - 1));
        return Math.min(delay, MAX_RETRY_DELAY_MS);
    }

    private long retryAfterMs(@NonNull Response<?> response) {
        return parseRetryAfterMs(response.headers().get("Retry-After"));
    }

    /** Converts a Retry-After header (in seconds) to a capped delay, or -1 when absent/invalid. */
    @VisibleForTesting
    static long parseRetryAfterMs(@Nullable String header) {
        if (header == null) {
            return -1L;
        }
        try {
            long seconds = Long.parseLong(header.trim());
            return Math.min(seconds * 1000L, MAX_RETRY_DELAY_MS);
        } catch (NumberFormatException ignored) {
            return -1L;
        }
    }

    @VisibleForTesting
    static boolean isRetryableStatus(int code) {
        return code == 408 || code == 429 || code >= 500;
    }

    /**
     * 4xx responses that mean "this session_id is no longer usable".
     */
    @VisibleForTesting
    static boolean isSessionRejected(int code) {
        return code == 400 || code == 404 || code == 409 || code == 410;
    }

    private void deliverReply(
            @NonNull RequestHandle handle,
            @NonNull OnAiReplyListener listener,
            @NonNull AiReply reply
    ) {
        if (handle.isCancelled()) {
            return;
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            if (!handle.isCancelled()) {
                listener.onAiReply(reply);
            }
        } else {
            mainHandler.post(() -> {
                if (!handle.isCancelled()) {
                    listener.onAiReply(reply);
                }
            });
        }
    }

    private void deliverSuggestions(
            @NonNull RequestHandle handle,
            @NonNull OnSuggestionsListener listener,
            @NonNull List<String> suggestions
    ) {
        if (handle.isCancelled()) {
            return;
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            listener.onSuggestions(suggestions);
        } else {
            mainHandler.post(() -> {
                if (!handle.isCancelled()) {
                    listener.onSuggestions(suggestions);
                }
            });
        }
    }

    /**
     * Tracks the live Retrofit call and any pending retry so a destroyed view can stop the work.
     */
    private final class RequestHandle implements Request {
        private volatile boolean cancelled;
        @Nullable
        private Call<?> call;
        @Nullable
        private Runnable retryTask;

        void track(@NonNull Call<?> newCall) {
            call = newCall;
            if (cancelled) {
                newCall.cancel();
            }
        }

        void schedule(@NonNull Runnable task) {
            retryTask = task;
            if (cancelled) {
                mainHandler.removeCallbacks(task);
            }
        }

        @Override
        public void cancel() {
            cancelled = true;
            if (retryTask != null) {
                mainHandler.removeCallbacks(retryTask);
                retryTask = null;
            }
            if (call != null && !call.isCanceled()) {
                call.cancel();
            }
        }

        @Override
        public boolean isCancelled() {
            return cancelled;
        }
    }
}
