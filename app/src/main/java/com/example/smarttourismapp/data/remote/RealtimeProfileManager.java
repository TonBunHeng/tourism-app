package com.example.smarttourismapp.data.remote;

import android.content.Context;
import android.util.Log;

import com.example.smarttourismapp.data.local.preferences.SessionManager;
import com.example.smarttourismapp.data.repository.DestinationRepository;
import com.example.smarttourismapp.data.repository.SavedRepository;
import com.example.smarttourismapp.model.User;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.pusher.client.Pusher;
import com.pusher.client.PusherOptions;
import com.pusher.client.channel.ChannelEventListener;
import com.pusher.client.channel.PrivateChannelEventListener;
import com.pusher.client.channel.PusherEvent;
import com.pusher.client.connection.ConnectionEventListener;
import com.pusher.client.connection.ConnectionState;
import com.pusher.client.connection.ConnectionStateChange;
import com.pusher.client.util.HttpAuthorizer;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public final class RealtimeProfileManager {

    private static final String TAG = "RealtimeProfileManager";
    private static final String CHANNEL_PUBLIC_SYNC = "app-sync";
    private static final String EVENT_PROFILE_UPDATED = "profile.updated";
    private static final String EVENT_DATA_CHANGED = "data.changed";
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
        long targetUserId = loggedIn ? user.getId() : -1L;
        String targetToken = loggedIn ? token : null;

        if (pusher != null
                && subscribedUserId == targetUserId
                && Objects.equals(targetToken, connectedToken)) {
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

        if (loggedIn) {
            HttpAuthorizer authorizer = new HttpAuthorizer(ApiClient.getBaseUrl() + "broadcasting/auth");
            Map<String, String> headers = new HashMap<>();
            headers.put("Authorization", "Bearer " + token);
            headers.put("Accept", "application/json");
            authorizer.setHeaders(headers);
            options.setAuthorizer(authorizer);
        }

        pusher = new Pusher(ApiClient.REVERB_APP_KEY, options);
        subscribedUserId = targetUserId;
        connectedToken = targetToken;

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

        // Public shared catalog channel (places, categories, provinces, global notifications)
        pusher.subscribe(CHANNEL_PUBLIC_SYNC, new ChannelEventListener() {
            @Override
            public void onSubscriptionSucceeded(String channelName) {
                Log.d(TAG, "Subscribed to " + channelName);
            }

            @Override
            public void onEvent(PusherEvent event) {
                if (event != null && event.getData() != null) {
                    handleDataChangedEvent(event.getData());
                }
            }
        }, EVENT_DATA_CHANGED);

        // Private user channel (profile updates, favorites, notifications, business stats)
        if (loggedIn) {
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
                        handleDataChangedEvent(event.getData());
                    }
                }
            }, EVENT_PROFILE_UPDATED, EVENT_USER_DATA_CHANGED);
        }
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

    private void handleDataChangedEvent(String rawData) {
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
            Log.d(TAG, "Real-time sync event received for scope: " + scope);

            switch (scope) {
                case "places":
                    DestinationRepository.getInstance().fetchPlaces(true, null);
                    RealtimeSyncBus.getInstance().notifyPlacesChanged();
                    break;
                case "categories":
                    DestinationRepository.getInstance().fetchCategories(true, null);
                    break;
                case "provinces":
                    DestinationRepository.getInstance().fetchProvinces(true, null);
                    break;
                case "favorites":
                    SavedRepository.getInstance().fetchFavorites(appContext, null);
                    break;
                case "notifications":
                    RealtimeSyncBus.getInstance().notifyNotificationsChanged();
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

    public synchronized void disconnect() {
        if (pusher != null) {
            try {
                pusher.unsubscribe(CHANNEL_PUBLIC_SYNC);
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
