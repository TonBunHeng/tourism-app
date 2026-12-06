package com.example.smarttourismapp.ui.common.network;

import android.content.Context;
import android.content.res.ColorStateList;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.repository.DestinationRepository;
import com.google.android.material.card.MaterialCardView;

/**
 * Renders {@link DestinationRepository.FeedState} into the Facebook-style floating
 * capsule pill at the top of Traveller Home &amp; Explore feeds.
 */
public final class FeedStatusUiHelper {

    private static final long UPDATED_PILL_AUTO_HIDE_MS = 2000L;
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    private FeedStatusUiHelper() {
    }

    public static void render(
            @NonNull Context context,
            @Nullable DestinationRepository.FeedState state,
            @Nullable View pillNewFeed
    ) {
        if (state == null || pillNewFeed == null) {
            return;
        }
        renderFloatingPill(context, state, pillNewFeed);
    }

    private static void renderFloatingPill(
            @NonNull Context context,
            @NonNull DestinationRepository.FeedState state,
            @NonNull View pillNewFeed
    ) {
        Object existingHideTask = pillNewFeed.getTag(R.id.tvNewFeedPill);
        if (existingHideTask instanceof Runnable) {
            MAIN_HANDLER.removeCallbacks((Runnable) existingHideTask);
            pillNewFeed.setTag(R.id.tvNewFeedPill, null);
        }

        Object prevStatusObj = pillNewFeed.getTag(R.id.pillNewFeed);
        DestinationRepository.FeedStatus prevStatus =
                prevStatusObj instanceof DestinationRepository.FeedStatus
                        ? (DestinationRepository.FeedStatus) prevStatusObj
                        : null;
        pillNewFeed.setTag(R.id.pillNewFeed, state.getStatus());

        MaterialCardView cardPill = pillNewFeed instanceof MaterialCardView
                ? (MaterialCardView) pillNewFeed
                : null;
        ImageView ivIcon = pillNewFeed.findViewById(R.id.ivNewFeedIcon);
        ProgressBar progress = pillNewFeed.findViewById(R.id.progressNewFeedPill);
        TextView tvPill = pillNewFeed.findViewById(R.id.tvNewFeedPill);

        float slideOffsetPx = -42f * context.getResources().getDisplayMetrics().density;

        switch (state.getStatus()) {
            case NEW_FEED_AVAILABLE:
                styleFloatingPill(
                        context,
                        cardPill,
                        ContextCompat.getColor(context, R.color.floating_pill_feed_bg),
                        ContextCompat.getColor(context, R.color.floating_pill_feed_stroke),
                        ContextCompat.getColor(context, R.color.msg_info_accent),
                        ivIcon,
                        progress,
                        tvPill,
                        R.drawable.ic_arrow_up,
                        false,
                        context.getString(R.string.feed_status_new_pill)
                );
                showFloatingPill(pillNewFeed, slideOffsetPx);
                break;

            case UPDATING:
                if (pillNewFeed.getVisibility() == View.VISIBLE
                        || prevStatus == DestinationRepository.FeedStatus.NEW_FEED_AVAILABLE
                        || prevStatus == DestinationRepository.FeedStatus.ERROR) {
                    styleFloatingPill(
                            context,
                            cardPill,
                            ContextCompat.getColor(context, R.color.floating_pill_dark_bg),
                            ContextCompat.getColor(context, R.color.floating_pill_dark_stroke),
                            ContextCompat.getColor(context, R.color.msg_info_accent),
                            ivIcon,
                            progress,
                            tvPill,
                            0,
                            true,
                            context.getString(R.string.feed_status_updating)
                    );
                    showFloatingPill(pillNewFeed, slideOffsetPx);
                }
                break;

            case UPDATED:
                boolean justRefreshed = prevStatus == DestinationRepository.FeedStatus.UPDATING
                        || prevStatus == DestinationRepository.FeedStatus.NEW_FEED_AVAILABLE;
                if (justRefreshed || state.getNewCountHint() > 0) {
                    String msg = state.getNewCountHint() > 0
                            ? context.getString(R.string.feed_status_updated_new_count, state.getNewCountHint())
                            : context.getString(R.string.feed_status_updated_now);
                    styleFloatingPill(
                            context,
                            cardPill,
                            ContextCompat.getColor(context, R.color.floating_pill_online_bg),
                            ContextCompat.getColor(context, R.color.floating_pill_online_stroke),
                            ContextCompat.getColor(context, R.color.msg_success_accent),
                            ivIcon,
                            progress,
                            tvPill,
                            R.drawable.ic_check_small,
                            false,
                            msg
                    );
                    showFloatingPill(pillNewFeed, slideOffsetPx);
                    Runnable hideTask = () -> hideFloatingPill(pillNewFeed, slideOffsetPx);
                    pillNewFeed.setTag(R.id.tvNewFeedPill, hideTask);
                    MAIN_HANDLER.postDelayed(hideTask, UPDATED_PILL_AUTO_HIDE_MS);
                } else {
                    hideFloatingPill(pillNewFeed, slideOffsetPx);
                }
                break;

            case ERROR:
                styleFloatingPill(
                        context,
                        cardPill,
                        ContextCompat.getColor(context, R.color.floating_pill_error_bg),
                        ContextCompat.getColor(context, R.color.floating_pill_error_stroke),
                        ContextCompat.getColor(context, R.color.msg_error_accent),
                        ivIcon,
                        progress,
                        tvPill,
                        R.drawable.ic_refresh,
                        false,
                        context.getString(R.string.feed_status_error)
                );
                showFloatingPill(pillNewFeed, slideOffsetPx);
                break;

            case OFFLINE_CACHED:
            case CACHED:
            default:
                hideFloatingPill(pillNewFeed, slideOffsetPx);
                break;
        }
    }

    private static void styleFloatingPill(
            @NonNull Context context,
            @Nullable MaterialCardView cardPill,
            int bgColor,
            int strokeColor,
            int accentColor,
            @Nullable ImageView ivIcon,
            @Nullable ProgressBar progress,
            @Nullable TextView tvPill,
            int iconRes,
            boolean showProgress,
            @NonNull String text
    ) {
        if (cardPill != null) {
            cardPill.setCardBackgroundColor(bgColor);
            cardPill.setStrokeColor(strokeColor);
        }
        if (progress != null) {
            progress.setVisibility(showProgress ? View.VISIBLE : View.GONE);
            progress.setIndeterminateTintList(ColorStateList.valueOf(accentColor));
        }
        if (ivIcon != null) {
            if (!showProgress && iconRes != 0) {
                ivIcon.setVisibility(View.VISIBLE);
                ivIcon.setImageResource(iconRes);
                ivIcon.setImageTintList(ColorStateList.valueOf(accentColor));
            } else {
                ivIcon.setVisibility(View.GONE);
            }
        }
        if (tvPill != null) {
            tvPill.setText(text);
            tvPill.setTextColor(ContextCompat.getColor(context, R.color.traveller_text_dark));
        }
    }

    private static void showFloatingPill(@NonNull View pillNewFeed, float slideOffsetPx) {
        pillNewFeed.animate().cancel();
        if (pillNewFeed.getVisibility() != View.VISIBLE) {
            pillNewFeed.setAlpha(0f);
            pillNewFeed.setTranslationY(slideOffsetPx);
            pillNewFeed.setVisibility(View.VISIBLE);
            pillNewFeed.animate()
                    .translationY(0f)
                    .alpha(1f)
                    .setDuration(280L)
                    .setInterpolator(new OvershootInterpolator(1.05f))
                    .start();
        } else {
            pillNewFeed.setAlpha(1f);
            pillNewFeed.setTranslationY(0f);
        }
    }

    private static void hideFloatingPill(@NonNull View pillNewFeed, float slideOffsetPx) {
        if (pillNewFeed.getVisibility() != View.VISIBLE) {
            return;
        }
        pillNewFeed.animate().cancel();
        pillNewFeed.animate()
                .translationY(slideOffsetPx)
                .alpha(0f)
                .setDuration(200L)
                .setInterpolator(new AccelerateInterpolator())
                .withEndAction(() -> {
                    pillNewFeed.setVisibility(View.GONE);
                    pillNewFeed.setAlpha(1f);
                    pillNewFeed.setTranslationY(0f);
                })
                .start();
    }
}
