package com.example.smarttourismapp.ui.business;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.repository.BusinessRepository;
import com.example.smarttourismapp.model.BusinessNotification;
import com.example.smarttourismapp.ui.adapters.BusinessNotificationAdapter;

import java.util.ArrayList;
import java.util.List;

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
            BusinessRepository.getInstance().markNotificationRead(notification.getId());
            refreshList();

            String primaryText = notification.getType() == BusinessNotification.TYPE_REVIEW
                    ? "Open Reviews"
                    : (notification.getType() == BusinessNotification.TYPE_ORDER ? "Open Dashboard" : "Done");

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
                    notification.getCategoryLabel().toUpperCase(),
                    notification.getTitle(),
                    notification.getMessage(),
                    new String[]{
                            "Branch: " + notification.getBranch(),
                            "Received: " + notification.getTimeAgo()
                    },
                    primaryText,
                    onPrimary,
                    onPrimary != null ? "Dismiss" : null,
                    false
            );
        });

        rvNotifications.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvNotifications.setAdapter(adapter);

        btnBack.setOnClickListener(v -> requireActivity().getSupportFragmentManager().popBackStack());

        btnMarkAllRead.setOnClickListener(v -> {
            BusinessRepository.getInstance().markAllNotificationsRead();
            refreshList();
            Toast.makeText(requireContext(), "All business notifications marked as read", Toast.LENGTH_SHORT).show();
        });

        chipAll.setOnClickListener(v -> selectFilter(FILTER_ALL));
        chipOrders.setOnClickListener(v -> selectFilter(BusinessNotification.TYPE_ORDER));
        chipReviews.setOnClickListener(v -> selectFilter(BusinessNotification.TYPE_REVIEW));
        chipSystem.setOnClickListener(v -> selectFilter(BusinessNotification.TYPE_SYSTEM));

        refreshList();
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
        int unread = repo.getUnreadNotificationCount();
        tvUnreadBadge.setText(unread > 0 ? unread + " New" : "0 New");
        tvUnreadBadge.setVisibility(unread > 0 ? View.VISIBLE : View.GONE);

        List<BusinessNotification> filtered = new ArrayList<>();
        for (BusinessNotification item : repo.getNotifications()) {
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
