package com.example.smarttourismapp.data.remote;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;

import com.example.smarttourismapp.data.local.preferences.SessionManager;
import com.example.smarttourismapp.data.remote.response.ApiResponse;
import com.example.smarttourismapp.data.remote.response.NotificationDto;
import com.example.smarttourismapp.data.remote.response.SyncPulseResponse;
import com.example.smarttourismapp.data.repository.SavedRepository;
import com.example.smarttourismapp.model.User;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.pusher.client.Pusher;
import com.pusher.client.PusherOptions;
import com.pusher.client.channel.PrivateChannelEventListener;
import com.pusher.client.channel.PusherEvent;
import com.pusher.client.connection.ConnectionEventListener;
import com.pusher.client.connection.ConnectionState;
import com.pusher.client.connection.ConnectionStateChange;
import com.pusher.client.util.HttpAuthorizer;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Manages real-time updates ONLY for essential authenticated user/business features:
 * - Private user WebSocket channel (profile updates, notifications, favorites, business alerts)
 * - Business owner sync pulse fallback for live bookings, payouts, and reviews
 *
 * Public catalog feeds (Home Feed & Explore places, categories, provinces) are intentionally
 * served via REST API + Pagination + Caching to minimize mobile data usage for travellers.
 */
public final class RealtimeProfileManager {

    private static final String TAG = "RealtimeProfileManager";
    private static final String EVENT_PROFILE_UPDATED = "profile.updated";
    private static final String EVENT_USER_DATA_CHANGED = "user.data.changed";
    private static final long BUSINESS_PULSE_INTERVAL_SECONDS = 8L;

    private static volatile RealtimeProfileManager instance;

    private final Context appContext;
    private final Gson gson = new Gson();
    private final AtomicBoolean pulseInFlight = new AtomicBoolean(false);
    private Pusher pusher;
    private long subscribedUserId = -1L;
    private String connectedToken;
    private ScheduledExecutorService pulseExecutor;
    private Call<SyncPulseResponse> activePulseCall;

    private String lastNotificationsStamp;
    private String lastUserSelfStamp;
    private String lastBusinessesStamp;
    private String lastOwnerBookingsStamp;
    private String lastPayoutsStamp;
    private String lastReviewsStamp;
    private Integer lastUnreadNotifications;
    private Long lastLatestBookingId;
    private Long lastLatestReviewId;
    private Long lastLatestBusinessId;

    private RealtimeProfileManager(Context context) {
        this.appContext = context.getApplicationContext();
    }

    public static RealtimeProfileManager getInstance(Context context) {
        if (instance == null) {
            synchronized (RealtimeProfileManager.class) {
                if (instance == null) {
                    instance = new RealtimeProfileManager(context);
                }
            }
        }
        return instance;
    }

    public synchronized void connect() {
        SessionManager sessionManager = SessionManager.getInstance(appContext);
        String token = sessionManager.getToken();
        User user = sessionManager.getUser();
        boolean loggedIn = sessionManager.isLoggedIn() && user != null && user.getId() > 0 && token != null;

        if (!loggedIn) {
            // Guests browsing Home / Explore use REST API + Pagination + Cache only (no WebSocket/polling)
            disconnect();
            return;
        }

        long targetUserId = user.getId();
        boolean isOwner = sessionManager.isBusinessOwner();

        if (pusher != null
                && subscribedUserId == targetUserId
                && Objects.equals(token, connectedToken)) {
            ConnectionState state = pusher.getConnection().getState();
            if (state == ConnectionState.CONNECTED || state == ConnectionState.CONNECTING) {
                if (isOwner) {
                    startBusinessPulsePolling();
                } else {
                    stopPulsePolling();
                }
                return;
            }
        }

        disconnect();

        PusherOptions options = new PusherOptions()
                .setHost(ApiClient.getRealtimeHost())
                .setWsPort(ApiClient.REVERB_PORT)
                .setWssPort(ApiClient.REVERB_PORT)
                .setUseTLS(false);

        HttpAuthorizer authorizer = new HttpAuthorizer(ApiClient.getBaseUrl() + "broadcasting/auth");
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + token);
        headers.put("Accept", "application/json");
        authorizer.setHeaders(headers);
        options.setAuthorizer(authorizer);

        pusher = new Pusher(ApiClient.REVERB_APP_KEY, options);
        subscribedUserId = targetUserId;
        connectedToken = token;

        pusher.connect(new ConnectionEventListener() {
            @Override
            public void onConnectionStateChange(ConnectionStateChange change) {
                Log.d(TAG, "WebSocket state: " + change.getPreviousState() + " -> " + change.getCurrentState());
            }

            @Override
            public void onError(String message, String code, Exception e) {
                Log.w(TAG, "WebSocket error [" + code + "]: " + message, e);
            }
        }, ConnectionState.ALL);

        // Private user channel for essential real-time events only
        String channelName = "private-user." + targetUserId;
        pusher.subscribePrivate(channelName, new PrivateChannelEventListener() {
            @Override
            public void onAuthenticationFailure(String message, Exception e) {
                Log.w(TAG, "Private channel auth failed: " + message, e);
            }

            @Override
            public void onSubscriptionSucceeded(String channel) {
                Log.d(TAG, "Subscribed to " + channel);
            }

            @Override
            public void onEvent(PusherEvent event) {
                if (event == null || event.getData() == null) {
                    return;
                }
                String eventName = event.getEventName();
                if (EVENT_PROFILE_UPDATED.equals(eventName)) {
                    handleProfileUpdatedEvent(event.getData());
                } else if (EVENT_USER_DATA_CHANGED.equals(eventName)) {
                    handleUserDataChangedEvent(event.getData());
                }
            }
        }, EVENT_PROFILE_UPDATED, EVENT_USER_DATA_CHANGED);

        if (isOwner) {
            startBusinessPulsePolling();
        } else {
            stopPulsePolling();
        }
        refreshUnreadNotificationsCount();
    }

    public synchronized void onSessionInvalidated() {
        Log.i(TAG, "Session invalidated (401); resetting private realtime state");
        resetPrivateStamps();
        disconnect();
    }

    private void resetPrivateStamps() {
        lastNotificationsStamp = null;
        lastUserSelfStamp = null;
        lastBusinessesStamp = null;
        lastOwnerBookingsStamp = null;
        lastPayoutsStamp = null;
        lastReviewsStamp = null;
        lastUnreadNotifications = null;
        lastLatestBookingId = null;
        lastLatestReviewId = null;
        lastLatestBusinessId = null;
    }

    private synchronized void startBusinessPulsePolling() {
        if (pulseExecutor != null && !pulseExecutor.isShutdown()) {
            return;
        }
        pulseExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "business-sync-pulse-poller");
            t.setDaemon(true);
            return t;
        });
        pulseExecutor.scheduleWithFixedDelay(
                this::pollBusinessSyncPulse,
                2L,
                BUSINESS_PULSE_INTERVAL_SECONDS,
                TimeUnit.SECONDS
        );
    }

    private synchronized void stopPulsePolling() {
        if (activePulseCall != null) {
            activePulseCall.cancel();
            activePulseCall = null;
        }
        pulseInFlight.set(false);
        if (pulseExecutor != null) {
            pulseExecutor.shutdownNow();
            pulseExecutor = null;
        }
    }

    private void pollBusinessSyncPulse() {
        SessionManager session = SessionManager.getInstance(appContext);
        if (!session.isLoggedIn() || !session.isBusinessOwner()) {
            stopPulsePolling();
            return;
        }
        if (!pulseInFlight.compareAndSet(false, true)) {
            return;
        }
        ApiClient.init(appContext);
        Call<SyncPulseResponse> call = ApiClient.getApiService().getBusinessSyncPulse();
        activePulseCall = call;

        call.enqueue(new Callback<SyncPulseResponse>() {
            @Override
            public void onResponse(
                    @NonNull Call<SyncPulseResponse> call,
                    @NonNull Response<SyncPulseResponse> response
            ) {
                pulseInFlight.set(false);
                if (response.isSuccessful() && response.body() != null) {
                    handleBusinessPulseResponse(response.body());
                }
            }

            @Override
            public void onFailure(@NonNull Call<SyncPulseResponse> call, @NonNull Throwable t) {
                pulseInFlight.set(false);
            }
        });
    }

    private synchronized void handleBusinessPulseResponse(SyncPulseResponse pulse) {
        if (pulse == null || !pulse.isSuccess()) {
            return;
        }
        SessionManager session = SessionManager.getInstance(appContext);
        if (!session.isLoggedIn() || !session.isBusinessOwner()) {
            return;
        }

        SyncPulseResponse.Stamps stamps = pulse.getStamps();
        if (stamps != null) {
            String notificationsStamp = stamps.getNotifications();
            boolean notifChanged = notificationsStamp != null
                    && lastNotificationsStamp != null
                    && !Objects.equals(lastNotificationsStamp, notificationsStamp);
            if (notificationsStamp != null) {
                lastNotificationsStamp = notificationsStamp;
            }
            boolean unreadChanged = lastUnreadNotifications != null
                    && lastUnreadNotifications != pulse.getUnreadNotifications();
            lastUnreadNotifications = pulse.getUnreadNotifications();
            RealtimeSyncBus.getInstance().setUnreadNotificationsCount(pulse.getUnreadNotifications());
            if (notifChanged || unreadChanged) {
                RealtimeSyncBus.getInstance().notifyNotificationsChanged();
            }

            String userSelfStamp = stamps.getUserSelf();
            if (userSelfStamp != null) {
                boolean changed = lastUserSelfStamp != null && !Objects.equals(lastUserSelfStamp, userSelfStamp);
                lastUserSelfStamp = userSelfStamp;
                if (changed) {
                    refreshCurrentUserSilently();
                }
            }
        }

        boolean businessChanged = false;
        if (stamps != null) {
            if (hasChanged(lastBusinessesStamp, stamps.getBusinesses())) {
                businessChanged = true;
            }
            if (stamps.getBusinesses() != null) {
                lastBusinessesStamp = stamps.getBusinesses();
            }
            if (hasChanged(lastOwnerBookingsStamp, stamps.getOwnerBookings())) {
                businessChanged = true;
            }
            if (stamps.getOwnerBookings() != null) {
                lastOwnerBookingsStamp = stamps.getOwnerBookings();
            }
            if (hasChanged(lastPayoutsStamp, stamps.getPayouts())) {
                businessChanged = true;
            }
            if (stamps.getPayouts() != null) {
                lastPayoutsStamp = stamps.getPayouts();
            }
            if (hasChanged(lastReviewsStamp, stamps.getReviews())) {
                businessChanged = true;
            }
            if (stamps.getReviews() != null) {
                lastReviewsStamp = stamps.getReviews();
            }
        }
        if (hasChanged(lastLatestBookingId, pulse.getLatestBookingId())) {
            businessChanged = true;
        }
        if (pulse.getLatestBookingId() != null) {
            lastLatestBookingId = pulse.getLatestBookingId();
        }
        if (hasChanged(lastLatestReviewId, pulse.getLatestReviewId())) {
            businessChanged = true;
        }
        if (pulse.getLatestReviewId() != null) {
            lastLatestReviewId = pulse.getLatestReviewId();
        }
        if (hasChanged(lastLatestBusinessId, pulse.getLatestBusinessId())) {
            businessChanged = true;
        }
        if (pulse.getLatestBusinessId() != null) {
            lastLatestBusinessId = pulse.getLatestBusinessId();
        }
        if (businessChanged) {
            RealtimeSyncBus.getInstance().notifyBusinessChanged();
        }
    }

    private <T> boolean hasChanged(T previous, T current) {
        return previous != null && current != null && !Objects.equals(previous, current);
    }

    private void refreshCurrentUserSilently() {
        ApiClient.getApiService().getCurrentUser().enqueue(new Callback<ApiResponse<User>>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<User>> call,
                    @NonNull Response<ApiResponse<User>> response
            ) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    User user = response.body().getData();
                    if (user != null) {
                        SessionManager.getInstance(appContext).saveUser(user);
                    }
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<User>> call, @NonNull Throwable t) {
            }
        });
    }

    private void handleProfileUpdatedEvent(String rawData) {
        try {
            JsonElement root = JsonParser.parseString(rawData);
            if (!root.isJsonObject()) {
                return;
            }
            JsonObject obj = root.getAsJsonObject();
            JsonElement userElement = obj.has("user") ? obj.get("user") : obj;
            User updatedUser = gson.fromJson(userElement, User.class);
            if (updatedUser != null && updatedUser.getId() > 0) {
                SessionManager.getInstance(appContext).saveUser(updatedUser);
            }
        } catch (Exception e) {
            Log.w(TAG, "Failed to parse profile.updated payload", e);
        }
    }

    private void handleUserDataChangedEvent(String rawData) {
        try {
            JsonElement root = JsonParser.parseString(rawData);
            if (!root.isJsonObject()) {
                return;
            }
            JsonObject obj = root.getAsJsonObject();
            if (!obj.has("scope") || obj.get("scope").isJsonNull()) {
                return;
            }
            String scope = obj.get("scope").getAsString();
            Log.d(TAG, "Real-time user sync event received for scope: " + scope);

            switch (scope) {
                case "favorites":
                    SavedRepository.getInstance().fetchFavorites(appContext, null);
                    break;
                case "notifications":
                    RealtimeSyncBus.getInstance().notifyNotificationsChanged();
                    refreshUnreadNotificationsCount();
                    break;
                case "business":
                    RealtimeSyncBus.getInstance().notifyBusinessChanged();
                    break;
                default:
                    break;
            }
        } catch (Exception e) {
            Log.w(TAG, "Failed to parse data change payload", e);
        }
    }

    public void refreshUnreadNotificationsCount() {
        SessionManager session = SessionManager.getInstance(appContext);
        if (!session.isLoggedIn()) {
            RealtimeSyncBus.getInstance().setUnreadNotificationsCount(0);
            return;
        }
        ApiClient.init(appContext);
        ApiClient.getApiService().getNotifications().enqueue(new Callback<>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<java.util.List<NotificationDto>>> call,
                    @NonNull Response<ApiResponse<java.util.List<NotificationDto>>> response
            ) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    int unread = 0;
                    if (response.body().getMeta() != null) {
                        unread = response.body().getMeta().getUnreadCount();
                    } else if (response.body().getData() != null) {
                        for (NotificationDto dto : response.body().getData()) {
                            if (!dto.isRead()) {
                                unread++;
                            }
                        }
                    }
                    RealtimeSyncBus.getInstance().setUnreadNotificationsCount(unread);
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<java.util.List<NotificationDto>>> call, @NonNull Throwable t) {
            }
        });
    }

    public synchronized void disconnect() {
        stopPulsePolling();
        if (pusher != null) {
            try {
                if (subscribedUserId > 0) {
                    pusher.unsubscribe("private-user." + subscribedUserId);
                }
                pusher.disconnect();
            } catch (Exception e) {
                Log.w(TAG, "Error disconnecting WebSocket", e);
            }
            pusher = null;
        }
        subscribedUserId = -1L;
        connectedToken = null;
    }
}
