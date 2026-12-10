package com.example.smarttourismapp.ui.business;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.local.preferences.SessionManager;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.RealtimeSyncBus;
import com.example.smarttourismapp.data.remote.response.ApiResponse;
import com.example.smarttourismapp.data.remote.response.NotificationDto;
import com.example.smarttourismapp.data.repository.BusinessRepository;
import com.example.smarttourismapp.model.BusinessNotification;
import com.example.smarttourismapp.ui.adapters.BusinessNotificationAdapter;
import com.example.smarttourismapp.ui.common.message.ActionMessage;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class BusinessNotificationFragment extends Fragment {

    private static final int FILTER_ALL = -1;

    private BusinessNotificationAdapter adapter;
    private RecyclerView rvNotifications;
    private View layoutEmpty;
    private TextView tvUnreadBadge;

    private TextView chipAll;
    private TextView chipOrders;
    private TextView chipReviews;
    private TextView chipSystem;

    private int activeFilter = FILTER_ALL;
    private final List<BusinessNotification> apiNotifications = new ArrayList<>();

    public BusinessNotificationFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_business_notification, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        View btnBack = view.findViewById(R.id.btnBack);
        View btnMarkAllRead = view.findViewById(R.id.btnMarkAllRead);
        tvUnreadBadge = view.findViewById(R.id.tvNotifUnreadBadge);
        rvNotifications = view.findViewById(R.id.rvBusinessNotifications);
        layoutEmpty = view.findViewById(R.id.layoutNotifEmpty);

        chipAll = view.findViewById(R.id.chipNotifAll);
        chipOrders = view.findViewById(R.id.chipNotifOrders);
        chipReviews = view.findViewById(R.id.chipNotifReviews);
        chipSystem = view.findViewById(R.id.chipNotifSystem);

        adapter = new BusinessNotificationAdapter(notification -> {
            if (notification.getId().startsWith("api_")) {
                notification.setUnread(false);
                try {
                    long apiId = Long.parseLong(notification.getId().substring(4));
                    ApiClient.getApiService().markNotificationRead(apiId).enqueue(new Callback<>() {
                        @Override
                        public void onResponse(@NonNull Call<ApiResponse<Object>> call, @NonNull Response<ApiResponse<Object>> response) {
                        }

                        @Override
                        public void onFailure(@NonNull Call<ApiResponse<Object>> call, @NonNull Throwable t) {
                        }
                    });
                } catch (NumberFormatException ignored) {
                }
            } else {
                BusinessRepository.getInstance().markNotificationRead(notification.getId());
            }
            refreshList();

            String primaryText = notification.getType() == BusinessNotification.TYPE_REVIEW
                    ? getString(R.string.common_open_reviews)
                    : (notification.getType() == BusinessNotification.TYPE_ORDER ? getString(R.string.common_open_dashboard) : getString(R.string.common_done));

            Runnable onPrimary = null;
            if (notification.getType() == BusinessNotification.TYPE_REVIEW) {
                onPrimary = () -> {
                    if (getActivity() instanceof BusinessMainActivity) {
                        ((BusinessMainActivity) getActivity()).openReviewTab();
                    }
                };
            } else if (notification.getType() == BusinessNotification.TYPE_ORDER) {
                onPrimary = () -> {
                    if (getActivity() instanceof BusinessMainActivity) {
                        ((BusinessMainActivity) getActivity()).openDashboardTab();
                    }
                };
            }

            BusinessModernDialog.showInfoDialog(
                    requireContext(),
                    notification.getType() == BusinessNotification.TYPE_REVIEW
                            ? R.drawable.ic_star
                            : R.drawable.ic_bell,
                    notification.getCategoryLabel().toUpperCase(Locale.US),
                    notification.getTitle(),
                    notification.getMessage(),
                    new String[]{
                            getString(R.string.biz_detail_branch, notification.getBranch()),
                            getString(R.string.biz_detail_received, notification.getTimeAgo())
                    },
                    primaryText,
                    onPrimary,
                    onPrimary != null ? getString(R.string.common_dismiss) : null,
                    false
            );
        });

        rvNotifications.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvNotifications.setAdapter(adapter);

        btnBack.setOnClickListener(v -> requireActivity().getSupportFragmentManager().popBackStack());

        btnMarkAllRead.setOnClickListener(v -> {
            for (BusinessNotification item : apiNotifications) {
                item.setUnread(false);
            }
            BusinessRepository.getInstance().markAllNotificationsRead();
            refreshList();
            if (SessionManager.getInstance(requireContext()).isLoggedIn()) {
                ApiClient.getApiService().markAllNotificationsRead().enqueue(new Callback<>() {
                    @Override
                    public void onResponse(@NonNull Call<ApiResponse<Object>> call, @NonNull Response<ApiResponse<Object>> response) {
                    }

                    @Override
                    public void onFailure(@NonNull Call<ApiResponse<Object>> call, @NonNull Throwable t) {
                    }
                });
            }
            ActionMessage.showSuccess(this, getString(R.string.toast_notif_marked_all_read));
        });

        chipAll.setOnClickListener(v -> selectFilter(FILTER_ALL));
        chipOrders.setOnClickListener(v -> selectFilter(BusinessNotification.TYPE_ORDER));
        chipReviews.setOnClickListener(v -> selectFilter(BusinessNotification.TYPE_REVIEW));
        chipSystem.setOnClickListener(v -> selectFilter(BusinessNotification.TYPE_SYSTEM));

        final long[] seenNotifVersion = {
                RealtimeSyncBus.getInstance().getNotificationsVersion().getValue() != null
                        ? RealtimeSyncBus.getInstance().getNotificationsVersion().getValue() : 0L
        };
        RealtimeSyncBus.getInstance()
                .getNotificationsVersion()
                .observe(getViewLifecycleOwner(), version -> {
                    if (version != null && version > seenNotifVersion[0]) {
                        seenNotifVersion[0] = version;
                        fetchApiNotifications();
                    }
                });

        refreshList();
        fetchApiNotifications();
    }

    private void fetchApiNotifications() {
        if (getContext() == null || !SessionManager.getInstance(requireContext()).isLoggedIn()) {
            return;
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
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    List<NotificationDto> data = response.body().getData();
                    apiNotifications.clear();
                    if (data != null) {
                        for (NotificationDto dto : data) {
                            String cat = dto.getCategory() != null && !dto.getCategory().isEmpty()
                                    ? dto.getCategory() : "Account";
                            String lower = (cat + " " + (dto.getType() != null ? dto.getType() : "")).toLowerCase(Locale.US);
                            int type = lower.contains("booking") || lower.contains("order")
                                    ? BusinessNotification.TYPE_ORDER
                                    : (lower.contains("review") ? BusinessNotification.TYPE_REVIEW : BusinessNotification.TYPE_SYSTEM);
                            String date = dto.getCreatedAt() != null && dto.getCreatedAt().length() >= 10
                                    ? dto.getCreatedAt().substring(0, 10) : getString(R.string.biz_recent);
                            apiNotifications.add(new BusinessNotification(
                                    "api_" + dto.getId(),
                                    type,
                                    cat.substring(0, 1).toUpperCase(Locale.US) + cat.substring(1),
                                    dto.getTitle() != null ? dto.getTitle() : getString(R.string.notif_title_fallback),
                                    dto.getDescription() != null ? dto.getDescription() : "",
                                    date,
                                    "Account",
                                    "TODAY",
                                    !dto.isRead()
                            ));
                        }
                    }
                    refreshList();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<List<NotificationDto>>> call, @NonNull Throwable t) {
            }
        });
    }

    private void selectFilter(int filter) {
        activeFilter = filter;
        styleChip(chipAll, filter == FILTER_ALL);
        styleChip(chipOrders, filter == BusinessNotification.TYPE_ORDER);
        styleChip(chipReviews, filter == BusinessNotification.TYPE_REVIEW);
        styleChip(chipSystem, filter == BusinessNotification.TYPE_SYSTEM);
        refreshList();
    }

    private void styleChip(TextView chip, boolean selected) {
        chip.setBackgroundResource(
                selected ? R.drawable.bg_biz_chip_dark_selected : R.drawable.bg_biz_chip_unselected
        );
        chip.setTextColor(selected
                ? 0xFFFFFFFF
                : ContextCompat.getColor(requireContext(), R.color.app_text_secondary));
    }

    private void refreshList() {
        BusinessRepository repo = BusinessRepository.getInstance();
        List<BusinessNotification> combined = new ArrayList<>(apiNotifications);
        combined.addAll(repo.getNotifications());

        int unread = 0;
        for (BusinessNotification item : combined) {
            if (item.isUnread()) {
                unread++;
            }
        }
        tvUnreadBadge.setText(getResources().getQuantityString(R.plurals.biz_new_count, unread, unread));
        tvUnreadBadge.setVisibility(unread > 0 ? View.VISIBLE : View.GONE);

        int apiUnread = 0;
        for (BusinessNotification item : apiNotifications) {
            if (item.isUnread()) {
                apiUnread++;
            }
        }
        RealtimeSyncBus.getInstance().setUnreadNotificationsCount(apiUnread);

        List<BusinessNotification> filtered = new ArrayList<>();
        for (BusinessNotification item : combined) {
            if (activeFilter == FILTER_ALL || item.getType() == activeFilter) {
                filtered.add(item);
            }
        }
        adapter.submitList(filtered);

        boolean empty = filtered.isEmpty();
        rvNotifications.setVisibility(empty ? View.GONE : View.VISIBLE);
        layoutEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
    }
}
