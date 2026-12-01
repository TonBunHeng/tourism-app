package com.example.smarttourismapp.data.remote;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.smarttourismapp.data.repository.DestinationRepository;

/**
 * Reactive monitor for device internet connectivity using {@link ConnectivityManager.NetworkCallback}.
 * Broadcasts state changes via {@link LiveData} and notifies repositories / realtime sync on reconnect.
 */
public final class NetworkStatusMonitor {

    public enum ConnectionType {
        NONE,
        WIFI,
        CELLULAR,
        ETHERNET,
        OTHER
    }

    public static final class NetworkState {
        private final boolean connected;
        private final ConnectionType connectionType;
        private final boolean justReconnected;
        private final long changedAtMs;

        public NetworkState(
                boolean connected,
                @NonNull ConnectionType connectionType,
                boolean justReconnected,
                long changedAtMs
        ) {
            this.connected = connected;
            this.connectionType = connectionType;
            this.justReconnected = justReconnected;
            this.changedAtMs = changedAtMs;
        }

        public boolean isConnected() {
            return connected;
        }

        @NonNull
        public ConnectionType getConnectionType() {
            return connectionType;
        }

        public boolean isJustReconnected() {
            return justReconnected;
        }

        public long getChangedAtMs() {
            return changedAtMs;
        }
    }

    private static volatile NetworkStatusMonitor instance;

    private final Context appContext;
    private final ConnectivityManager connectivityManager;
    private final MutableLiveData<NetworkState> networkStateLiveData = new MutableLiveData<>();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private boolean registered = false;
    private boolean lastKnownConnected = true;

    private final ConnectivityManager.NetworkCallback networkCallback =
            new ConnectivityManager.NetworkCallback() {
                @Override
                public void onAvailable(@NonNull Network network) {
                    mainHandler.post(() -> evaluateAndDispatch(true));
                }

                @Override
                public void onLost(@NonNull Network network) {
                    mainHandler.postDelayed(() -> evaluateAndDispatch(false), 180L);
                }

                @Override
                public void onCapabilitiesChanged(
                        @NonNull Network network,
                        @NonNull NetworkCapabilities networkCapabilities
                ) {
                    mainHandler.post(() -> evaluateAndDispatch(false));
                }

                @Override
                public void onUnavailable() {
                    mainHandler.post(() -> evaluateAndDispatch(false));
                }
            };

    private NetworkStatusMonitor(@NonNull Context context) {
        this.appContext = context.getApplicationContext();
        this.connectivityManager = (ConnectivityManager) appContext.getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkState initial = readCurrentNetworkState(false);
        this.lastKnownConnected = initial.isConnected();
        this.networkStateLiveData.setValue(initial);
    }

    public static void init(@NonNull Context context) {
        getInstance(context).register();
    }

    public static NetworkStatusMonitor getInstance(@NonNull Context context) {
        if (instance == null) {
            synchronized (NetworkStatusMonitor.class) {
                if (instance == null) {
                    instance = new NetworkStatusMonitor(context);
                }
            }
        }
        return instance;
    }

    public synchronized void register() {
        if (registered || connectivityManager == null) {
            return;
        }
        try {
            connectivityManager.registerDefaultNetworkCallback(networkCallback);
            registered = true;
            evaluateAndDispatch(false);
        } catch (Exception ignored) {
        }
    }

    public LiveData<NetworkState> getNetworkStateLiveData() {
        return networkStateLiveData;
    }

    @NonNull
    public NetworkState getCurrentState() {
        NetworkState value = networkStateLiveData.getValue();
        return value != null ? value : readCurrentNetworkState(false);
    }

    public boolean isConnected() {
        return getCurrentState().isConnected();
    }

    public void refreshState() {
        evaluateAndDispatch(false);
    }

    private synchronized void evaluateAndDispatch(boolean hintAvailable) {
        NetworkState next = readCurrentNetworkState(hintAvailable);
        NetworkState prev = networkStateLiveData.getValue();
        boolean wasConnected = prev != null ? prev.isConnected() : lastKnownConnected;
        boolean justReconnected = !wasConnected && next.isConnected();

        lastKnownConnected = next.isConnected();

        if (prev == null
                || prev.isConnected() != next.isConnected()
                || prev.getConnectionType() != next.getConnectionType()) {
            NetworkState dispatched = new NetworkState(
                    next.isConnected(),
                    next.getConnectionType(),
                    justReconnected,
                    System.currentTimeMillis()
            );
            networkStateLiveData.postValue(dispatched);

            if (justReconnected) {
                RealtimeProfileManager.getInstance(appContext).connect();
                DestinationRepository.getInstance().checkForNewFeed(true);
            } else if (!dispatched.isConnected()) {
                DestinationRepository.getInstance().onNetworkLost();
            }
        }
    }

    @NonNull
    private NetworkState readCurrentNetworkState(boolean hintAvailable) {
        if (connectivityManager == null) {
            return new NetworkState(true, ConnectionType.OTHER, false, System.currentTimeMillis());
        }
        Network activeNetwork = connectivityManager.getActiveNetwork();
        if (activeNetwork == null) {
            return new NetworkState(false, ConnectionType.NONE, false, System.currentTimeMillis());
        }
        NetworkCapabilities capabilities = connectivityManager.getNetworkCapabilities(activeNetwork);
        if (capabilities == null) {
            boolean fallback = hintAvailable && ApiClient.isNetworkAvailable(appContext);
            return new NetworkState(
                    fallback,
                    fallback ? ConnectionType.OTHER : ConnectionType.NONE,
                    false,
                    System.currentTimeMillis()
            );
        }

        boolean hasTransportOrInternet =
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                        || capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
                        || capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
                        || capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);

        if (!hasTransportOrInternet) {
            return new NetworkState(false, ConnectionType.NONE, false, System.currentTimeMillis());
        }

        ConnectionType type = resolveConnectionType(capabilities);
        return new NetworkState(true, type, false, System.currentTimeMillis());
    }

    @NonNull
    private ConnectionType resolveConnectionType(@Nullable NetworkCapabilities capabilities) {
        if (capabilities == null) {
            return ConnectionType.NONE;
        }
        if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            return ConnectionType.WIFI;
        }
        if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
            return ConnectionType.CELLULAR;
        }
        if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
            return ConnectionType.ETHERNET;
        }
        return ConnectionType.OTHER;
    }
}
