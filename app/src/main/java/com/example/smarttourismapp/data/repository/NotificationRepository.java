package com.example.smarttourismapp.data.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.smarttourismapp.data.local.preferences.SessionManager;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.RealtimeSyncBus;


import com.google.gson.JsonObject;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Shared repository for the traveller's unread notification count.
 *
 * Reads GET /travel/notifications/unread-count, then mirrors the value on
 * {@link RealtimeSyncBus} so every bell badge in the app stays in sync. Results are
 * cached briefly to avoid querying the list on every screen visit.
 */
public final class NotificationRepository {

    /** Delivered to listeners when the count is unknown (signed out, offline or API error). */
    public static final int UNKNOWN_UNREAD_COUNT = -1;

    private static final long CACHE_TTL_MS = 20_000L;

    public interface OnUnreadCountListener {
        /**
         * @param unreadCount unread notifications, or {@link #UNKNOWN_UNREAD_COUNT} when the
         *                    count could not be resolved (hide the badge in that case).
         */
        void onUnreadCount(int unreadCount);
    }

    private static volatile NotificationRepository instance;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Nullable
    private Context appContext;
    private int cachedUnreadCount = 0;
    private boolean hasCachedCount = false;
    private long cachedAtMs = 0L;
    private int requestSeq = 0;

    private NotificationRepository() {
    }

    public static void init(@NonNull Context context) {
        getInstance().attachContext(context);
    }

    public static NotificationRepository getInstance() {
        if (instance == null) {
            synchronized (NotificationRepository.class) {
                if (instance == null) {
                    instance = new NotificationRepository();
                }
            }
        }
        return instance;
    }

    public synchronized void attachContext(@NonNull Context context) {
        appContext = context.getApplicationContext();
        ApiClient.init(appContext);
    }

    public synchronized int getCachedUnreadCount() {
        return cachedUnreadCount;
    }

    public synchronized boolean hasCachedCount() {
        return hasCachedCount;
    }

    /**
     * Loads the unread notification count from the API.
     *
     * @param forceRefresh skip the short-lived cache (pull-to-refresh, resume)
     * @param listener     optional callback, always invoked on the main thread
     */
    public void fetchUnreadCount(boolean forceRefresh, @Nullable OnUnreadCountListener listener) {
        final Context context = getAppContext();
        if (context == null) {
            deliver(listener, UNKNOWN_UNREAD_COUNT);
            return;
        }

        if (!SessionManager.getInstance(context).isLoggedIn()) {
            // Guests have no notifications: publish 0 so any visible badge disappears.
            publishCount(0);
            deliver(listener, 0);
            return;
        }

        Integer cached = getFreshCachedCount(forceRefresh);
        if (cached != null) {
            deliver(listener, cached);
            return;
        }

        final int requestId = nextRequestId();
        // Dedicated counter endpoint: no notification list is downloaded just to show the badge.
        ApiClient.getTravelApi()
                .getUnreadNotificationCount()
                .enqueue(new Callback<JsonObject>() {
                    @Override
                    public void onResponse(@NonNull Call<JsonObject> call, @NonNull Response<JsonObject> response) {
                        if (!isLatestRequest(requestId)) {
                            return;
                        }
                        int unread = response.isSuccessful() ? readUnreadCount(response.body()) : UNKNOWN_UNREAD_COUNT;
                        if (unread >= 0) {
                            publishCount(unread);
                        }
                        deliver(listener, unread);
                    }

                    @Override
                    public void onFailure(@NonNull Call<JsonObject> call, @NonNull Throwable t) {
                        if (!isLatestRequest(requestId)) {
                            return;
                        }
                        deliver(listener, UNKNOWN_UNREAD_COUNT);
                    }
                });
    }

    /**
     * Clears the cached count, e.g. after the session is invalidated.
     */
    public void clear() {
        synchronized (this) {
            cachedUnreadCount = 0;
            hasCachedCount = false;
            cachedAtMs = 0L;
            requestSeq++;
        }
        RealtimeSyncBus.getInstance().setUnreadNotificationsCount(0);
        com.example.smarttourismapp.ui.notifications.TravelNotifier.reset();
    }

    /** {@code unread_count} at the top level or under {@code data}; -1 when absent. */
    @androidx.annotation.VisibleForTesting
    static int readUnreadCount(@Nullable JsonObject body) {
        if (body == null) {
            return UNKNOWN_UNREAD_COUNT;
        }
        com.google.gson.JsonElement top = body.get("unread_count");
        if (top != null && top.isJsonPrimitive()) {
            return Math.max(0, top.getAsInt());
        }
        com.google.gson.JsonElement data = body.get("data");
        if (data != null && data.isJsonObject()) {
            com.google.gson.JsonElement nested = data.getAsJsonObject().get("unread_count");
            if (nested != null && nested.isJsonPrimitive()) {
                return Math.max(0, nested.getAsInt());
            }
        }
        return UNKNOWN_UNREAD_COUNT;
    }

    private synchronized void publishCount(int unreadCount) {
        int safeCount = Math.max(0, unreadCount);
        cachedUnreadCount = safeCount;
        hasCachedCount = true;
        cachedAtMs = System.currentTimeMillis();
        RealtimeSyncBus.getInstance().setUnreadNotificationsCount(safeCount);
    }

    @Nullable
    private synchronized Integer getFreshCachedCount(boolean forceRefresh) {
        if (forceRefresh || !hasCachedCount) {
            return null;
        }
        if (System.currentTimeMillis() - cachedAtMs > CACHE_TTL_MS) {
            return null;
        }
        return cachedUnreadCount;
    }

    private synchronized int nextRequestId() {
        return ++requestSeq;
    }

    private synchronized boolean isLatestRequest(int requestId) {
        return requestId == requestSeq;
    }

    @Nullable
    private synchronized Context getAppContext() {
        return appContext;
    }

    private void deliver(@Nullable OnUnreadCountListener listener, int unreadCount) {
        if (listener == null) {
            return;
        }
        final OnUnreadCountListener target = listener;
        if (Looper.myLooper() == Looper.getMainLooper()) {
            target.onUnreadCount(unreadCount);
        } else {
            mainHandler.post(() -> target.onUnreadCount(unreadCount));
        }
    }
}
