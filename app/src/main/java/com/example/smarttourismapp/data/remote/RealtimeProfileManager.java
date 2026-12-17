package com.example.smarttourismapp.data.remote;

import android.content.Context;
import android.util.Log;

import com.example.smarttourismapp.data.local.preferences.SessionManager;
import com.example.smarttourismapp.data.repository.NotificationRepository;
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

/**
 * Manages real-time updates for signed-in travellers: the private user WebSocket channel
 * (profile updates, notifications, favorites, business listing changes).
 * Business owners use the web Business Hub; the mobile app is for travellers only.
 *
 * Public catalog feeds (Home Feed & Explore places, categories, provinces) are intentionally
 * served via REST API + Pagination + Caching to minimize mobile data usage for travellers.
 */
public final class RealtimeProfileManager {

    private static final String TAG = "RealtimeProfileManager";
    private static final String EVENT_PROFILE_UPDATED = "profile.updated";
    private static final String EVENT_USER_DATA_CHANGED = "user.data.changed";

    private static volatile RealtimeProfileManager instance;

    private final Context appContext;
    private final Gson gson = new Gson();
    private Pusher pusher;
    private long subscribedUserId = -1L;
    private String connectedToken;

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

        if (pusher != null
                && subscribedUserId == targetUserId
                && Objects.equals(token, connectedToken)) {
            ConnectionState state = pusher.getConnection().getState();
            if (state == ConnectionState.CONNECTED || state == ConnectionState.CONNECTING) {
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

        refreshUnreadNotificationsCount();
    }

    public synchronized void onSessionInvalidated() {
        Log.i(TAG, "Session invalidated (401); resetting private realtime state");
        disconnect();
        NotificationRepository.init(appContext);
        NotificationRepository.getInstance().clear();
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
        // Keep a single implementation: the repository owns the request, cache and bus mirror.
        NotificationRepository.init(appContext);
        NotificationRepository.getInstance().fetchUnreadCount(true, null);
    }

    public synchronized void disconnect() {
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
