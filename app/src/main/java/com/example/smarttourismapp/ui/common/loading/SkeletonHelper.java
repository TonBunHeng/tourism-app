package com.example.smarttourismapp.ui.common.loading;

import android.view.View;

import androidx.annotation.Nullable;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.smarttourismapp.R;

/**
 * Coordinates smooth transitions between shimmer skeleton placeholders and real content views.
 */
public final class SkeletonHelper {

    private static final long FADE_DURATION_MS = 200L;

    private SkeletonHelper() {
    }

    public static void styleSwipeRefresh(@Nullable SwipeRefreshLayout swipeRefresh) {
        if (swipeRefresh == null) {
            return;
        }
        swipeRefresh.setColorSchemeResources(R.color.primary, R.color.traveller_badge_blue_text);
        swipeRefresh.setProgressBackgroundColorSchemeResource(R.color.traveller_card_bg);
    }

    public static void showSkeleton(@Nullable View skeletonView, @Nullable View contentView) {
        if (skeletonView != null) {
            skeletonView.animate().cancel();
            skeletonView.setAlpha(1f);
            skeletonView.setVisibility(View.VISIBLE);
            if (skeletonView instanceof ShimmerLayout) {
                ((ShimmerLayout) skeletonView).startShimmer();
            }
        }
        if (contentView != null) {
            contentView.animate().cancel();
            contentView.setVisibility(View.GONE);
        }
    }

    public static void hideSkeleton(
            @Nullable View skeletonView,
            @Nullable View contentView,
            boolean animate
    ) {
        if (skeletonView != null) {
            skeletonView.animate().cancel();
            if (skeletonView instanceof ShimmerLayout) {
                ((ShimmerLayout) skeletonView).stopShimmer();
            }
            if (animate && skeletonView.getVisibility() == View.VISIBLE) {
                skeletonView.animate()
                        .alpha(0f)
                        .setDuration(FADE_DURATION_MS)
                        .withEndAction(() -> {
                            skeletonView.setVisibility(View.GONE);
                            skeletonView.setAlpha(1f);
                        })
                        .start();
            } else {
                skeletonView.setVisibility(View.GONE);
                skeletonView.setAlpha(1f);
            }
        }

        if (contentView != null) {
            contentView.animate().cancel();
            if (animate && contentView.getVisibility() != View.VISIBLE) {
                contentView.setAlpha(0f);
                contentView.setVisibility(View.VISIBLE);
                contentView.animate()
                        .alpha(1f)
                        .setDuration(FADE_DURATION_MS)
                        .start();
            } else {
                contentView.setAlpha(1f);
                contentView.setVisibility(View.VISIBLE);
            }
        }
    }
}
