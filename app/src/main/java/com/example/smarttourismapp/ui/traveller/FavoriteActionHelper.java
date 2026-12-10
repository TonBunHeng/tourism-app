package com.example.smarttourismapp.ui.traveller;

import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.repository.DestinationRepository;
import com.example.smarttourismapp.model.Destination;

/**
 * Displays a floating bottom status pill whenever a traveller loves or unloves a destination.
 */
final class FavoriteActionHelper {

    private static final long AUTO_DISMISS_DELAY_MS = 2800L;

    private final Fragment fragment;
    private final View floatingBanner;
    private final ImageView ivIcon;
    private final TextView tvStatus;
    private final Handler dismissHandler = new Handler(Looper.getMainLooper());

    private Runnable dismissRunnable;

    FavoriteActionHelper(@NonNull Fragment fragment, @NonNull View rootView) {
        this.fragment = fragment;
        this.floatingBanner = rootView.findViewById(R.id.floatingUnsaveBanner);
        this.ivIcon = rootView.findViewById(R.id.ivUnsaveIcon);
        this.tvStatus = rootView.findViewById(R.id.tvUnsaveStatus);
    }

    void handleDestinationLoveToggle(
            @NonNull Destination destination,
            boolean savedOnly,
            @NonNull Runnable applyFilters
    ) {
        if (!fragment.isAdded()) {
            return;
        }
        final boolean isLoved = destination.isBookmarked();
        DestinationRepository.getInstance().toggleFavoriteRemote(fragment.requireContext(), destination);
        showLoveBanner(destination.getTitle(), isLoved);

        if (savedOnly && !isLoved) {
            applyFilters.run();
        }
    }

    void showLoveBanner(@NonNull String placeTitle, boolean isLoved) {
        cancelAutoDismiss();

        if (ivIcon != null) {
            ivIcon.setImageResource(
                    isLoved ? R.drawable.ic_saved_heart_filled : R.drawable.ic_saved_heart_outline
            );
        }
        if (tvStatus != null) {
            tvStatus.setText(tvStatus.getContext().getString(
                    isLoved ? R.string.ix_map_saved : R.string.ix_map_unsaved, placeTitle));
        }
        showFloatingBanner();

        dismissRunnable = () -> {
            dismissRunnable = null;
            hideFloatingBanner();
        };
        dismissHandler.postDelayed(dismissRunnable, AUTO_DISMISS_DELAY_MS);
    }

    void dismiss() {
        cancelAutoDismiss();
        hideFloatingBanner();
    }

    void destroy() {
        cancelAutoDismiss();
        if (floatingBanner != null) {
            floatingBanner.animate().cancel();
            floatingBanner.setVisibility(View.GONE);
        }
    }

    private void cancelAutoDismiss() {
        if (dismissRunnable != null) {
            dismissHandler.removeCallbacks(dismissRunnable);
            dismissRunnable = null;
        }
    }

    private void showFloatingBanner() {
        if (floatingBanner == null) {
            return;
        }
        floatingBanner.animate().cancel();
        if (floatingBanner.getVisibility() != View.VISIBLE) {
            float offset = 40f * floatingBanner.getResources().getDisplayMetrics().density;
            floatingBanner.setAlpha(0f);
            floatingBanner.setTranslationY(offset);
            floatingBanner.setVisibility(View.VISIBLE);
            floatingBanner.animate()
                    .translationY(0f)
                    .alpha(1f)
                    .setDuration(240L)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        } else {
            floatingBanner.setAlpha(1f);
            floatingBanner.setTranslationY(0f);
        }
    }

    private void hideFloatingBanner() {
        if (floatingBanner == null || floatingBanner.getVisibility() != View.VISIBLE) {
            return;
        }
        floatingBanner.animate().cancel();
        float offset = 40f * floatingBanner.getResources().getDisplayMetrics().density;
        floatingBanner.animate()
                .translationY(offset)
                .alpha(0f)
                .setDuration(200L)
                .setInterpolator(new AccelerateInterpolator())
                .withEndAction(() -> {
                    floatingBanner.setVisibility(View.GONE);
                    floatingBanner.setAlpha(1f);
                    floatingBanner.setTranslationY(0f);
                })
                .start();
    }
}
