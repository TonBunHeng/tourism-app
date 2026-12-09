package com.example.smarttourismapp.ui.notifications;

import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.data.repository.NotificationRepository;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.traveller.base.Pickers;
import com.google.gson.JsonObject;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.local.preferences.SessionManager;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.RealtimeSyncBus;
import com.example.smarttourismapp.data.remote.response.ApiResponse;
import com.example.smarttourismapp.data.remote.response.NotificationDto;
import com.example.smarttourismapp.ui.adapters.TravellerNotificationAdapter;
import com.example.smarttourismapp.ui.common.dialog.ModernDialog;
import com.example.smarttourismapp.ui.common.loading.SkeletonHelper;
import com.example.smarttourismapp.ui.common.message.ActionMessage;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class NotificationsFragment extends Fragment {

    private static final int TAB_ALL = 0;
    private static final int TAB_TRIPS = 1;
    private static final int TAB_AI = 2;

    private final List<NotificationDto> allNotifications = new ArrayList<>();

    private TravellerNotificationAdapter adapter;
    private RecyclerView rvNotifications;
    private View skeletonNotifications;
    private SwipeRefreshLayout swipeRefresh;
    private View layoutEmptyNotifications;
    private TextView tvEmptyNotifTitle;
    private TextView tvEmptyNotifSub;
    private TextView btnResetEmptyFilter;
    private TextView tvTabAllCount;
    private TextView tvTabTripsCount;
    private TextView tvUnreadAlerts;
    private TextView tvTabAll;
    private TextView tvTabTrips;
    private TextView tvTabAi;
    private TextView tvTabUnread;
    private View viewTabUnreadDot;
    private View tabAll;
    private View tabTrips;
    private View tabAi;
    private View tabUnread;
    private LinearLayout btnMarkAllRead;

    private int activeTab = TAB_ALL;
    private boolean unreadOnly = false;
    private int backendUnreadCount = 0;

    public static NotificationsFragment newInstance() {
        return new NotificationsFragment();
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_notifications, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        rvNotifications = view.findViewById(R.id.rvNotifications);
        skeletonNotifications = view.findViewById(R.id.skeletonNotifications);
        swipeRefresh = view.findViewById(R.id.swipeRefresh);
        layoutEmptyNotifications = view.findViewById(R.id.layoutEmptyNotifications);
        SkeletonHelper.styleSwipeRefresh(swipeRefresh);
        if (swipeRefresh != null) {
            swipeRefresh.setOnChildScrollUpCallback((parent, child) ->
                    rvNotifications.getVisibility() == View.VISIBLE && rvNotifications.canScrollVertically(-1)
            );
            swipeRefresh.setOnRefreshListener(() -> {
                swipeRefresh.setRefreshing(false);
                fetchNotifications();
            });
        }
        tvEmptyNotifTitle = view.findViewById(R.id.tvEmptyNotifTitle);
        tvEmptyNotifSub = view.findViewById(R.id.tvEmptyNotifSub);
        btnResetEmptyFilter = view.findViewById(R.id.btnResetEmptyFilter);
        tvTabAllCount = view.findViewById(R.id.tvTabAllCount);
        tvTabTripsCount = view.findViewById(R.id.tvTabTripsCount);
        tvUnreadAlerts = view.findViewById(R.id.tvUnreadAlerts);
        tvTabAll = view.findViewById(R.id.tvTabAll);
        tvTabTrips = view.findViewById(R.id.tvTabTrips);
        tvTabAi = view.findViewById(R.id.tvTabAi);
        tvTabUnread = view.findViewById(R.id.tvTabUnread);
        viewTabUnreadDot = view.findViewById(R.id.viewTabUnreadDot);
        tabAll = view.findViewById(R.id.tabAll);
        tabTrips = view.findViewById(R.id.tabTrips);
        tabAi = view.findViewById(R.id.tabAi);
        tabUnread = view.findViewById(R.id.tabUnread);
        btnMarkAllRead = view.findViewById(R.id.btnMarkAllRead);

        adapter = new TravellerNotificationAdapter(new TravellerNotificationAdapter.OnNotificationClickListener() {
            @Override
            public void onNotificationClicked(NotificationDto notification, int position) {
                openNotification(notification);
            }

            @Override
            public void onNotificationDeleteRequested(NotificationDto notification, int position) {
                confirmDelete(notification);
            }
        });
        rvNotifications.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvNotifications.setAdapter(adapter);
        bindRest(view);
    }

    private void openNotification(NotificationDto notification) {
        if (!notification.isRead()) {
            markSingleRead(notification);
        }
        ModernDialog.showInfoDialog(
                requireContext(),
                R.drawable.ic_bell,
                (notification.getCategory() != null ? notification.getCategory() : "Notification").toUpperCase(Locale.US),
                notification.getTitle() != null ? notification.getTitle() : "Update",
                notification.getDescription() != null ? notification.getDescription() : "",
                null,
                getString(R.string.common_ok),
                null,
                null,
                false
        );
    }

    /** Asks before deleting a notification (web: Notifications → delete). */
    private void confirmDelete(NotificationDto notification) {
        Pickers.confirm(requireContext(), getString(R.string.notif_delete_title),
                notification.getTitle() != null ? notification.getTitle() : "",
                getString(R.string.dc_delete), true, () -> deleteNotification(notification));
    }

    private void deleteNotification(NotificationDto notification) {
        JsonCall.enqueue(this, ApiClient.getTravelApi().deleteNotification(notification.getId()), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                allNotifications.remove(notification);
                applyFilter();
                NotificationRepository.getInstance().fetchUnreadCount(true, null);
                ActionMessage.showSuccess(NotificationsFragment.this, getString(R.string.notif_deleted));
            }

            @Override
            public void onError(@NonNull String message) {
                ActionMessage.showError(NotificationsFragment.this, message);
            }
        });
    }

    private void bindRest(@NonNull View view) {

        view.findViewById(R.id.ivBack).setOnClickListener(v ->
                requireActivity().getOnBackPressedDispatcher().onBackPressed()
        );

        btnMarkAllRead.setOnClickListener(v -> markAllRead());
        view.findViewById(R.id.btnNotifMore).setOnClickListener(this::showMoreMenu);

        tabAll.setOnClickListener(v -> selectTab(TAB_ALL));
        tabTrips.setOnClickListener(v -> selectTab(TAB_TRIPS));
        tabAi.setOnClickListener(v -> selectTab(TAB_AI));
        tabUnread.setOnClickListener(v -> {
            unreadOnly = !unreadOnly;
            updateChipStyles();
            applyFilter();
        });
        btnResetEmptyFilter.setOnClickListener(v -> {
            unreadOnly = false;
            selectTab(TAB_ALL);
        });

        updateChipStyles();

        final long[] seenNotifVersion = {
                RealtimeSyncBus.getInstance().getNotificationsVersion().getValue() != null
                        ? RealtimeSyncBus.getInstance().getNotificationsVersion().getValue() : 0L
        };
        RealtimeSyncBus.getInstance()
                .getNotificationsVersion()
                .observe(getViewLifecycleOwner(), version -> {
                    if (version != null && version > seenNotifVersion[0]) {
                        seenNotifVersion[0] = version;
                        fetchNotifications(false);
                    }
                });

        fetchNotifications(true);
    }

    private void fetchNotifications() {
        fetchNotifications(true);
    }

    private void fetchNotifications(boolean showSkeleton) {
        if (getContext() == null) {
            return;
        }
        if (!SessionManager.getInstance(requireContext()).isLoggedIn()) {
            allNotifications.clear();
            backendUnreadCount = 0;
            tvEmptyNotifTitle.setText(R.string.notif_empty_signin_title);
            tvEmptyNotifSub.setText(R.string.notif_empty_signin_sub);
            applyFilter();
            return;
        }

        layoutEmptyNotifications.setVisibility(View.GONE);
        if (showSkeleton) {
            SkeletonHelper.showSkeleton(skeletonNotifications, rvNotifications);
        }

        ApiClient.getApiService().getNotifications().enqueue(new Callback<>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<List<NotificationDto>>> call,
                    @NonNull Response<ApiResponse<List<NotificationDto>>> response
            ) {
                if (!isAdded()) {
                    return;
                }
                allNotifications.clear();
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    List<NotificationDto> data = response.body().getData();
                    if (data != null) {
                        allNotifications.addAll(data);
                    }
                    if (response.body().getMeta() != null) {
                        backendUnreadCount = response.body().getMeta().getUnreadCount();
                    } else {
                        backendUnreadCount = countUnreadLocally();
                    }
                    tvEmptyNotifTitle.setText(R.string.notif_empty_caught_up_title);
                    tvEmptyNotifSub.setText(R.string.notif_empty_caught_up_sub);
                } else {
                    backendUnreadCount = 0;
                    if (response.code() == 401) {
                        tvEmptyNotifTitle.setText(R.string.notif_empty_signin_title);
                        tvEmptyNotifSub.setText(R.string.notif_empty_signin_sub);
                    } else {
                        tvEmptyNotifTitle.setText(R.string.notif_empty_error_title);
                        tvEmptyNotifSub.setText(R.string.notif_empty_error_sub);
                    }
                }
                SkeletonHelper.hideSkeleton(skeletonNotifications, null, true);
                applyFilter();
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<List<NotificationDto>>> call, @NonNull Throwable t) {
                if (!isAdded()) {
                    return;
                }
                tvEmptyNotifTitle.setText(R.string.notif_empty_error_title);
                tvEmptyNotifSub.setText(R.string.notif_empty_error_sub);
                SkeletonHelper.hideSkeleton(skeletonNotifications, null, true);
                applyFilter();
            }
        });
    }

    private void markSingleRead(NotificationDto notification) {
        notification.setRead(true);
        backendUnreadCount = Math.max(0, countUnreadLocally());
        applyFilter();

        ApiClient.getApiService().markNotificationRead(notification.getId()).enqueue(new Callback<>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<Object>> call,
                    @NonNull Response<ApiResponse<Object>> response
            ) {
                // Updated optimistically
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<Object>> call, @NonNull Throwable t) {
            }
        });
    }

    private void markAllRead() {
        if (allNotifications.isEmpty()) {
            ActionMessage.showInfo(this, getString(R.string.toast_notif_no_to_mark));
            return;
        }
        for (NotificationDto dto : allNotifications) {
            dto.setRead(true);
        }
        backendUnreadCount = 0;
        applyFilter();

        if (SessionManager.getInstance(requireContext()).isLoggedIn()) {
            ApiClient.getApiService().markAllNotificationsRead().enqueue(new Callback<>() {
                @Override
                public void onResponse(
                        @NonNull Call<ApiResponse<Object>> call,
                        @NonNull Response<ApiResponse<Object>> response
                ) {
                    if (isAdded()) {
                        ActionMessage.showSuccess(NotificationsFragment.this, getString(R.string.toast_notif_marked_all_read));
                    }
                }

                @Override
                public void onFailure(@NonNull Call<ApiResponse<Object>> call, @NonNull Throwable t) {
                }
            });
        }
    }

    private static final int MENU_CLEAR_ALL = 1;
    private static final int MENU_SETTINGS = 2;

    private void showMoreMenu(View anchor) {
        android.widget.PopupMenu menu = new android.widget.PopupMenu(requireContext(), anchor);
        menu.getMenu().add(0, MENU_SETTINGS, 0, R.string.ix_notif_settings_title);
        menu.getMenu().add(0, MENU_CLEAR_ALL, 1, R.string.ix_notif_clear_all);
        menu.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == MENU_SETTINGS) {
                com.example.smarttourismapp.ui.traveller.base.TravellerNav.pushSignedIn(this,
                        new com.example.smarttourismapp.ui.notifications.NotificationSettingsFragment());
            } else if (item.getItemId() == MENU_CLEAR_ALL) {
                confirmClearAll();
            }
            return true;
        });
        menu.show();
    }

    /** {@code DELETE travel/notifications} after confirmation; cannot be undone. */
    private void confirmClearAll() {
        if (allNotifications.isEmpty()) {
            ActionMessage.showInfo(this, getString(R.string.ix_notif_nothing_to_clear));
            return;
        }
        com.example.smarttourismapp.ui.traveller.base.Pickers.confirm(requireContext(),
                getString(R.string.ix_notif_clear_all), getString(R.string.ix_notif_clear_all_message),
                getString(R.string.ix_notif_clear_confirm), true, () ->
                        JsonCall.enqueue(this, ApiClient.getTravelApi().clearNotifications(), new JsonCall.Result() {
                            @Override
                            public void onSuccess(@NonNull com.google.gson.JsonObject body) {
                                allNotifications.clear();
                                backendUnreadCount = 0;
                                applyFilter();
                                RealtimeSyncBus.getInstance().setUnreadNotificationsCount(0);
                                ActionMessage.showSuccess(NotificationsFragment.this, getString(R.string.ix_notif_cleared));
                            }

                            @Override
                            public void onError(@NonNull String message) {
                                ActionMessage.showError(NotificationsFragment.this, message);
                            }
                        }));
    }

    private void selectTab(int tab) {
        activeTab = tab;
        updateChipStyles();
        applyFilter();
    }

    private void updateChipStyles() {
        if (getContext() == null) {
            return;
        }
        int activeText = 0xFFFFFFFF;
        int activeCountText = 0xFFCBD5E1;
        int inactiveText = ContextCompat.getColor(requireContext(), R.color.app_text_secondary);
        int inactiveCountText = ContextCompat.getColor(requireContext(), R.color.traveller_text_hint);
        int accentBlue = ContextCompat.getColor(requireContext(), R.color.notif_accent_blue);

        boolean isAll = activeTab == TAB_ALL;
        tabAll.setBackgroundResource(isAll ? R.drawable.bg_biz_chip_dark_selected : R.drawable.bg_biz_chip_unselected);
        tvTabAll.setTextColor(isAll ? activeText : inactiveText);
        tvTabAllCount.setTextColor(isAll ? activeCountText : inactiveCountText);

        boolean isTrips = activeTab == TAB_TRIPS;
        tabTrips.setBackgroundResource(isTrips ? R.drawable.bg_biz_chip_dark_selected : R.drawable.bg_biz_chip_unselected);
        tvTabTrips.setTextColor(isTrips ? activeText : inactiveText);
        tvTabTripsCount.setTextColor(isTrips ? activeCountText : inactiveCountText);

        boolean isAi = activeTab == TAB_AI;
        tabAi.setBackgroundResource(isAi ? R.drawable.bg_biz_chip_dark_selected : R.drawable.bg_biz_chip_unselected);
        tvTabAi.setTextColor(isAi ? activeText : inactiveText);

        tabUnread.setBackgroundResource(unreadOnly ? R.drawable.bg_biz_chip_dark_selected : R.drawable.bg_biz_chip_unselected);
        tvTabUnread.setTextColor(unreadOnly ? activeText : inactiveText);
        viewTabUnreadDot.setBackgroundTintList(ColorStateList.valueOf(unreadOnly ? activeText : accentBlue));
    }

    private int countUnreadLocally() {
        int unread = 0;
        for (NotificationDto dto : allNotifications) {
            if (!dto.isRead()) {
                unread++;
            }
        }
        return unread;
    }

    private void applyFilter() {
        int unread = Math.max(backendUnreadCount, countUnreadLocally());
        if (allNotifications.isEmpty()) {
            unread = 0;
        }
        RealtimeSyncBus.getInstance().setUnreadNotificationsCount(unread);

        if (unread == 0) {
            tvUnreadAlerts.setText(R.string.notif_all_caught_up_sub);
        } else if (unread == 1) {
            tvUnreadAlerts.setText(R.string.notif_unread_single);
        } else {
            tvUnreadAlerts.setText(getString(R.string.notif_unread_plural, unread));
        }

        btnMarkAllRead.setAlpha(unread > 0 ? 1.0f : 0.6f);

        tvTabAllCount.setText(String.valueOf(allNotifications.size()));
        tvTabAllCount.setVisibility(allNotifications.isEmpty() ? View.GONE : View.VISIBLE);

        int tripsCount = 0;
        List<NotificationDto> filtered = new ArrayList<>();
        for (NotificationDto dto : allNotifications) {
            String key = ((dto.getCategory() != null ? dto.getCategory() : "") + " "
                    + (dto.getType() != null ? dto.getType() : "")).toLowerCase(Locale.US);
            boolean isTrip = key.contains("booking") || key.contains("trip");
            boolean isAi = key.contains("ai") || key.contains("insight");
            if (isTrip) {
                tripsCount++;
            }
            if (unreadOnly && dto.isRead()) {
                continue;
            }
            if (activeTab == TAB_TRIPS && !isTrip) {
                continue;
            }
            if (activeTab == TAB_AI && !isAi) {
                continue;
            }
            filtered.add(dto);
        }
        tvTabTripsCount.setText(String.valueOf(tripsCount));
        tvTabTripsCount.setVisibility(tripsCount > 0 ? View.VISIBLE : View.GONE);

        adapter.submitList(filtered);
        boolean isEmpty = filtered.isEmpty();
        rvNotifications.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        layoutEmptyNotifications.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        boolean hasActiveFilter = (activeTab != TAB_ALL || unreadOnly) && !allNotifications.isEmpty();
        btnResetEmptyFilter.setVisibility(isEmpty && hasActiveFilter ? View.VISIBLE : View.GONE);
    }
}
