package com.example.smarttourismapp.ui.notifications;

import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.RealtimeSyncBus;
import com.example.smarttourismapp.data.repository.NotificationRepository;

/**
 * Unread badge on the header bell ({@code @layout/view_notification_bell}).
 *
 * <p>The count lives on {@link RealtimeSyncBus}, so every screen showing the bell stays in
 * sync with the home header, the notifications screen and real-time pushes.
 */
public final class NotificationBadge {

    private NotificationBadge() {
    }

    /** Keeps the badge inside {@code root} in step with the unread count for the view's lifetime. */
    public static void bind(@NonNull Fragment fragment, @NonNull View root) {
        TextView badge = root.findViewById(R.id.tvNotificationBadge);
        if (badge == null) {
            return;
        }
        RealtimeSyncBus.getInstance()
                .getUnreadNotificationsCount()
                .observe(fragment.getViewLifecycleOwner(), count -> render(badge, count != null ? count : 0));
    }

    /** Asks the backend for the latest count; the bound badges update when it arrives. */
    public static void refresh(boolean forceRefresh) {
        NotificationRepository.getInstance().fetchUnreadCount(forceRefresh, null);
    }

    static void render(@NonNull TextView badge, int unreadCount) {
        if (unreadCount <= 0) {
            badge.setVisibility(View.GONE);
            return;
        }
        badge.setText(unreadCount > 99
                ? badge.getContext().getString(R.string.traveller_notification_badge_overflow)
                : String.valueOf(unreadCount));
        badge.setVisibility(View.VISIBLE);
    }
}
