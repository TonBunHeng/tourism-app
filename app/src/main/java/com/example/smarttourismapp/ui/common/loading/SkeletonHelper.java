package com.example.smarttourismapp.ui.common.loading;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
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

    /**
     * Adds {@code count} placeholder cards (the row or the large card look) to {@code into},
     * replacing whatever it held. Put {@code into} inside a {@link ShimmerLayout} to animate it.
     */
    public static void fillCards(@NonNull LinearLayout into, boolean large, int count) {
        into.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(into.getContext());
        int layout = large ? R.layout.item_skeleton_card_large : R.layout.item_skeleton_card_row;
        for (int i = 0; i < count; i++) {
            into.addView(inflater.inflate(layout, into, false));
        }
    }

    /** A shimmering stack of placeholder cards, e.g. the footer shown while the next page loads. */
    @NonNull
    public static ShimmerLayout cardSkeleton(@NonNull Context context, boolean large, int count) {
        ShimmerLayout shimmer = new ShimmerLayout(context);
        shimmer.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        shimmer.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        shimmer.addView(column, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        fillCards(column, large, count);
        return shimmer;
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
