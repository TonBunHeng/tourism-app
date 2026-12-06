package com.example.smarttourismapp.ui.common.network;

import android.content.res.ColorStateList;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.NetworkStatusMonitor;
import com.example.smarttourismapp.data.repository.DestinationRepository;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.google.android.material.card.MaterialCardView;

/**
 * Binds {@link NetworkStatusMonitor} to {@code R.layout.layout_network_status_banner}
 * as a Facebook-style floating bottom capsule pill across all tabs.
 * Both offline and back-online floating pills auto-clear after a short delay.
 */
public final class NetworkStatusBannerHelper {

    private static final long OFFLINE_AUTO_HIDE_MS = 5200L;
    private static final long RECONNECTED_AUTO_HIDE_MS = 2400L;

    private NetworkStatusBannerHelper() {
    }

    public static void attach(
            @NonNull AppCompatActivity activity,
            @Nullable View bannerRoot,
            @Nullable Runnable onReconnectRefresh
    ) {
        if (bannerRoot == null) {
            return;
        }

        MaterialCardView cardPill = bannerRoot.findViewById(R.id.cardNetworkStatus);
        ImageView ivIcon = bannerRoot.findViewById(R.id.ivNetworkStatusIcon);
        TextView tvStatus = bannerRoot.findViewById(R.id.tvNetworkStatus);
        TextView tvRetry = bannerRoot.findViewById(R.id.tvNetworkRetry);

        final float slideOffsetPx = 44f * activity.getResources().getDisplayMetrics().density;
        final Handler handler = new Handler(Looper.getMainLooper());
        final boolean[] wasOfflineBannerShown = {false};

        final Runnable hideRunnable = () -> {
            if (activity.isFinishing() || activity.isDestroyed() || bannerRoot.getVisibility() != View.VISIBLE) {
                return;
            }
            bannerRoot.animate().cancel();
            bannerRoot.animate()
                    .translationY(slideOffsetPx)
                    .alpha(0f)
                    .setDuration(200L)
                    .setInterpolator(new AccelerateInterpolator())
                    .withEndAction(() -> {
                        bannerRoot.setVisibility(View.GONE);
                        bannerRoot.setAlpha(1f);
                        bannerRoot.setTranslationY(0f);
                    })
                    .start();
        };

        activity.getLifecycle().addObserver(new DefaultLifecycleObserver() {
            @Override
            public void onDestroy(@NonNull LifecycleOwner owner) {
                handler.removeCallbacksAndMessages(null);
            }
        });

        bannerRoot.setOnClickListener(v -> {
            handler.removeCallbacks(hideRunnable);
            hideRunnable.run();
        });

        if (tvRetry != null) {
            tvRetry.setOnClickListener(v -> {
                NetworkStatusMonitor monitor = NetworkStatusMonitor.getInstance(activity);
                monitor.refreshState();
                if (!monitor.isConnected()) {
                    ActionMessage.showWarning(
                            activity,
                            activity.getString(R.string.network_status_still_offline)
                    );
                    handler.removeCallbacks(hideRunnable);
                    handler.postDelayed(hideRunnable, OFFLINE_AUTO_HIDE_MS);
                } else {
                    DestinationRepository.getInstance().checkForNewFeed(true);
                    if (onReconnectRefresh != null) {
                        onReconnectRefresh.run();
                    }
                }
            });
        }

        NetworkStatusMonitor.getInstance(activity)
                .getNetworkStateLiveData()
                .observe(activity, state -> {
                    if (state == null) {
                        return;
                    }
                    handler.removeCallbacks(hideRunnable);

                    if (!state.isConnected()) {
                        wasOfflineBannerShown[0] = true;
                        int bg = ContextCompat.getColor(activity, R.color.floating_pill_dark_bg);
                        int stroke = ContextCompat.getColor(activity, R.color.floating_pill_dark_stroke);
                        int iconTint = ContextCompat.getColor(activity, R.color.msg_warning_accent);
                        int retryTint = ContextCompat.getColor(activity, R.color.app_dialog_accent);
                        int textColor = ContextCompat.getColor(activity, R.color.traveller_text_dark);

                        if (cardPill != null) {
                            cardPill.setCardBackgroundColor(bg);
                            cardPill.setStrokeColor(stroke);
                        }
                        if (ivIcon != null) {
                            ivIcon.setImageResource(R.drawable.ic_wifi_off);
                            ivIcon.setImageTintList(ColorStateList.valueOf(iconTint));
                        }
                        if (tvStatus != null) {
                            tvStatus.setText(R.string.network_status_offline);
                            tvStatus.setTextColor(textColor);
                        }
                        if (tvRetry != null) {
                            tvRetry.setVisibility(View.VISIBLE);
                            tvRetry.setTextColor(retryTint);
                        }
                        showPill(bannerRoot, slideOffsetPx);
                        handler.postDelayed(hideRunnable, OFFLINE_AUTO_HIDE_MS);
                    } else if (state.isJustReconnected() || wasOfflineBannerShown[0]) {
                        wasOfflineBannerShown[0] = false;
                        int bg = ContextCompat.getColor(activity, R.color.floating_pill_online_bg);
                        int stroke = ContextCompat.getColor(activity, R.color.floating_pill_online_stroke);
                        int iconTint = ContextCompat.getColor(activity, R.color.msg_success_accent);
                        int textColor = ContextCompat.getColor(activity, R.color.traveller_text_dark);

                        if (cardPill != null) {
                            cardPill.setCardBackgroundColor(bg);
                            cardPill.setStrokeColor(stroke);
                        }
                        if (ivIcon != null) {
                            ivIcon.setImageResource(R.drawable.ic_wifi_on);
                            ivIcon.setImageTintList(ColorStateList.valueOf(iconTint));
                        }
                        if (tvStatus != null) {
                            int textRes;
                            if (state.getConnectionType() == NetworkStatusMonitor.ConnectionType.WIFI) {
                                textRes = R.string.network_status_online_wifi;
                            } else if (state.getConnectionType() == NetworkStatusMonitor.ConnectionType.CELLULAR) {
                                textRes = R.string.network_status_online_cellular;
                            } else {
                                textRes = R.string.network_status_online;
                            }
                            tvStatus.setText(textRes);
                            tvStatus.setTextColor(textColor);
                        }
                        if (tvRetry != null) {
                            tvRetry.setVisibility(View.GONE);
                        }
                        showPill(bannerRoot, slideOffsetPx);
                        handler.postDelayed(hideRunnable, RECONNECTED_AUTO_HIDE_MS);

                        if (onReconnectRefresh != null) {
                            onReconnectRefresh.run();
                        }
                    } else {
                        bannerRoot.animate().cancel();
                        bannerRoot.setVisibility(View.GONE);
                    }
                });
    }

    private static void showPill(@NonNull View bannerRoot, float slideOffsetPx) {
        bannerRoot.animate().cancel();
        if (bannerRoot.getVisibility() != View.VISIBLE) {
            bannerRoot.setAlpha(0f);
            bannerRoot.setTranslationY(slideOffsetPx);
            bannerRoot.setVisibility(View.VISIBLE);
            bannerRoot.animate()
                    .translationY(0f)
                    .alpha(1f)
                    .setDuration(240L)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        } else {
            bannerRoot.setAlpha(1f);
            bannerRoot.setTranslationY(0f);
        }
    }
}
