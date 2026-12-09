package com.example.smarttourismapp.ui.notifications;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.local.preferences.SessionManager;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.response.ApiResponse;
import com.example.smarttourismapp.data.remote.response.NotificationDto;
import com.example.smarttourismapp.ui.traveller.TravellerMainActivity;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Shows new traveller notifications as Android system notifications.
 *
 * <p>The backend only offers Web Push (VAPID browser subscriptions, {@code notifications/subscribe}),
 * which an Android app cannot receive, and has no FCM support. So no push subscription is
 * registered; instead, when the live connection reports a higher unread count, the newest unread
 * items are fetched and posted here. This works while the app is running; delivery with the app
 * closed needs native push support on the server.
 *
 * <p>Respects the server preference {@code push_enabled} (mirrored locally by the settings screen)
 * and Android's notification permission. Each notification id is shown at most once.
 */
public final class TravelNotifier {

    public static final String CHANNEL_ID = "traveller_updates";
    private static final String PREFS = "travel_notifier";
    private static final String KEY_ENABLED = "push_enabled";
    private static final String KEY_LAST_ID = "last_notified_id";
    private static final int MAX_PER_BATCH = 3;

    @Nullable
    private static Context appContext;
    /** First count seen in this process is the baseline, not news. */
    private static boolean baselineSet;
    private static int lastCount;

    private TravelNotifier() {
    }

    public static void init(@NonNull Context context) {
        appContext = context.getApplicationContext();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = appContext.getSystemService(NotificationManager.class);
            if (nm != null && nm.getNotificationChannel(CHANNEL_ID) == null) {
                NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                        appContext.getString(R.string.ix_notif_channel_name), NotificationManager.IMPORTANCE_DEFAULT);
                channel.setDescription(appContext.getString(R.string.ix_notif_channel_desc));
                nm.createNotificationChannel(channel);
            }
        }
    }

    private static SharedPreferences prefs(@NonNull Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static boolean isEnabled(@NonNull Context c) {
        return prefs(c).getBoolean(KEY_ENABLED, true);
    }

    /** Mirrors the server's {@code push_enabled} preference. */
    public static void setEnabled(@NonNull Context c, boolean enabled) {
        prefs(c).edit().putBoolean(KEY_ENABLED, enabled).apply();
    }

    public static boolean hasSystemPermission(@NonNull Context c) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        return NotificationManagerCompat.from(c).areNotificationsEnabled();
    }

    /** Forgets what was shown (sign-out), so the next account starts clean. */
    public static synchronized void reset() {
        baselineSet = false;
        lastCount = 0;
        if (appContext != null) {
            prefs(appContext).edit().remove(KEY_LAST_ID).apply();
        }
    }

    /** Called with every unread count the app learns (API, live events, sync pulse). */
    public static synchronized void onUnreadCount(int count) {
        boolean increased = shouldFetch(baselineSet, lastCount, count);
        baselineSet = true;
        lastCount = count;
        Context c = appContext;
        if (!increased || c == null || !isEnabled(c) || !hasSystemPermission(c)
                || !SessionManager.getInstance(c).isLoggedIn()) {
            return;
        }
        fetchAndShow(c);
    }

    @VisibleForTesting
    static boolean shouldFetch(boolean baselineSet, int previous, int current) {
        return baselineSet && current > previous;
    }

    private static void fetchAndShow(@NonNull Context c) {
        ApiClient.getApiService().getNotifications().enqueue(new Callback<ApiResponse<List<NotificationDto>>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<List<NotificationDto>>> call,
                                   @NonNull Response<ApiResponse<List<NotificationDto>>> response) {
                if (!response.isSuccessful() || response.body() == null || response.body().getData() == null) {
                    return;
                }
                long lastId = prefs(c).getLong(KEY_LAST_ID, 0L);
                List<NotificationDto> fresh = newUnread(response.body().getData(), lastId, MAX_PER_BATCH);
                long maxId = lastId;
                for (NotificationDto n : fresh) {
                    show(c, n);
                    maxId = Math.max(maxId, n.getId());
                }
                for (NotificationDto n : response.body().getData()) {
                    maxId = Math.max(maxId, n.getId());
                }
                prefs(c).edit().putLong(KEY_LAST_ID, maxId).apply();
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<List<NotificationDto>>> call, @NonNull Throwable t) {
                // Nothing to show; the in-app list still updates.
            }
        });
    }

    /**
     * Unread items newer than {@code lastId}, newest first, at most {@code limit}. With no
     * history ({@code lastId == 0}) only the newest is returned so old items are not replayed.
     */
    @VisibleForTesting
    static List<NotificationDto> newUnread(@NonNull List<NotificationDto> items, long lastId, int limit) {
        List<NotificationDto> out = new ArrayList<>();
        int cap = lastId == 0 ? 1 : limit;
        for (NotificationDto n : items) {
            if (!n.isRead() && n.getId() > lastId) {
                out.add(n);
            }
        }
        out.sort((a, b) -> Long.compare(b.getId(), a.getId()));
        return out.size() > cap ? new ArrayList<>(out.subList(0, cap)) : out;
    }

    @SuppressWarnings("MissingPermission") // checked in onUnreadCount via hasSystemPermission
    private static void show(@NonNull Context c, @NonNull NotificationDto n) {
        if (!hasSystemPermission(c)) {
            return;
        }
        Intent open = new Intent(c, TravellerMainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(c, (int) n.getId(), open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        String title = n.getTitle() != null && !n.getTitle().isEmpty()
                ? n.getTitle() : c.getString(R.string.ix_notif_channel_name);
        NotificationCompat.Builder b = new NotificationCompat.Builder(c, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_bell)
                .setContentTitle(title)
                .setContentText(n.getDescription())
                .setStyle(new NotificationCompat.BigTextStyle().bigText(n.getDescription()))
                .setAutoCancel(true)
                .setContentIntent(pi)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT);
        NotificationManagerCompat.from(c).notify((int) n.getId(), b.build());
    }
}
