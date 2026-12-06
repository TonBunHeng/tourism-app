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
import com.example.smarttourismapp.data.remote.requests.AiSuggestionRequest;
import com.example.smarttourismapp.data.remote.response.AiChatResponseData;
import com.example.smarttourismapp.data.remote.response.AiItineraryData;
import com.example.smarttourismapp.data.remote.response.AiPlaceSuggestion;
import com.example.smarttourismapp.data.remote.response.AiSuggestionsResponse;
import com.example.smarttourismapp.data.remote.response.ApiResponse;
import com.example.smarttourismapp.utils.LocaleHelper;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Network gateway for the AngkorVerse AI backend (a separate Vercel deployment reached through
 * {@link ApiClient#getAiApiService()}).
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

        private AiReply(
                boolean success,
                boolean networkError,
                @Nullable String answer,
                @Nullable String sessionId,
                @Nullable List<AiPlaceSuggestion> places,
                @Nullable AiItineraryData itinerary,
                @Nullable List<String> suggestions
        ) {
            this.success = success;
            this.networkError = networkError;
            this.answer = answer != null ? answer : "";
            this.sessionId = sessionId;
            this.places = places != null ? places : Collections.emptyList();
            this.itinerary = itinerary;
            this.suggestions = suggestions != null ? suggestions : Collections.emptyList();
        }

        static AiReply success(@NonNull AiChatResponseData data) {
            return new AiReply(
                    true,
                    false,
                    data.getBestReplyText(),
                    data.getSessionId(),
                    data.getPlaceSuggestions(),
                    data.getItinerary(),
                    data.getSuggestions()
            );
        }

        static AiReply failure(boolean networkError) {
            return new AiReply(false, networkError, "", null, null, null, null);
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
        Call<ApiResponse<AiChatResponseData>> call =
                service.sendAiChat(new AiChatRequest(message, sessionId, currentLanguage(), history));
        handle.track(call);
        final int currentAttempt = attempt;
        Log.d(TAG, "chat attempt " + currentAttempt + "/" + MAX_ATTEMPTS
                + (sessionId != null ? " (session)" : " (no session)"));

        call.enqueue(new Callback<ApiResponse<AiChatResponseData>>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<AiChatResponseData>> call,
                    @NonNull Response<ApiResponse<AiChatResponseData>> response
            ) {
                if (handle.isCancelled()) {
                    return;
                }
                if (response.isSuccessful()
                        && response.body() != null
                        && response.body().isSuccess()
                        && response.body().getData() != null) {
                    deliverReply(handle, listener, AiReply.success(response.body().getData()));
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
                    @NonNull Call<ApiResponse<AiChatResponseData>> call,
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
                .getAiSuggestions(new AiSuggestionRequest(
                        message, answer, sessionId, currentLanguage(), refresh, currentSuggestions));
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
