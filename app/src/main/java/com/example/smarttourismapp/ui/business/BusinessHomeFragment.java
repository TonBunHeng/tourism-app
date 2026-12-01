package com.example.smarttourismapp.ui.business;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.local.preferences.SessionManager;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.NetworkStatusMonitor;
import com.example.smarttourismapp.data.remote.RealtimeSyncBus;
import com.example.smarttourismapp.data.remote.response.ApiResponse;
import com.example.smarttourismapp.data.remote.response.BusinessBookingStatsDto;
import com.example.smarttourismapp.data.remote.response.BusinessProfileData;
import com.example.smarttourismapp.data.repository.BusinessRepository;
import com.example.smarttourismapp.ui.common.loading.SkeletonHelper;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.utils.KeyboardUtils;
import com.example.smarttourismapp.utils.UserUiHelper;

import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class BusinessHomeFragment extends Fragment {

    private boolean isPrioritySaved = false;
    private View viewNotifDot;
    private TextView tvGreeting;
    private TextView tvHomeSubtitle;
    private ImageView ivHomeOwnerAvatar;
    private TextView tvHeroSubtitle;
    private TextView tvPriorityTitle;
    private TextView tvPriorityMeta;
    private SwipeRefreshLayout swipeRefreshHome;

    private BusinessProfileData remoteProfile;
    private BusinessBookingStatsDto remoteStats;
    private int remoteUnreadCount = 0;

    public BusinessHomeFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_business_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvGreeting = view.findViewById(R.id.tvGreeting);
        tvHomeSubtitle = view.findViewById(R.id.tvHomeSubtitle);
        ivHomeOwnerAvatar = view.findViewById(R.id.ivHomeOwnerAvatar);
        View cardHomeOwnerAvatar = view.findViewById(R.id.cardHomeOwnerAvatar);
        tvHeroSubtitle = view.findViewById(R.id.tvHeroSubtitle);
        tvPriorityTitle = view.findViewById(R.id.tvPriorityTitle);
        tvPriorityMeta = view.findViewById(R.id.tvPriorityMeta);
        View btnNotification = view.findViewById(R.id.btnNotification);
        viewNotifDot = view.findViewById(R.id.viewNotifDot);
        EditText etHomeSearch = view.findViewById(R.id.etHomeSearch);
        ImageButton btnClearHomeSearch = view.findViewById(R.id.btnClearHomeSearch);
        swipeRefreshHome = view.findViewById(R.id.swipeRefreshHome);
        View cardHeroOperations = view.findViewById(R.id.cardHeroOperations);
        View tvViewAllPriorities = view.findViewById(R.id.tvViewAllPriorities);
        View cardDailyPriority = view.findViewById(R.id.cardDailyPriority);
        ImageButton btnPriorityFavorite = view.findViewById(R.id.btnPriorityFavorite);
        View tvSeeFeed = view.findViewById(R.id.tvSeeFeed);
        View cardRecentActivity = view.findViewById(R.id.cardRecentActivity);

        SkeletonHelper.styleSwipeRefresh(swipeRefreshHome);
        if (swipeRefreshHome != null) {
            swipeRefreshHome.setOnRefreshListener(() -> {
                swipeRefreshHome.setRefreshing(false);
                fetchBusinessOverview();
            });
        }

        bindGreetingAndNotif();
        fetchBusinessOverview();

        if (cardHomeOwnerAvatar != null) {
            cardHomeOwnerAvatar.setOnClickListener(v -> {
                if (getActivity() instanceof BusinessMainActivity) {
                    ((BusinessMainActivity) getActivity()).openProfileTab();
                }
            });
        }

        btnNotification.setOnClickListener(v -> {
            if (getActivity() instanceof BusinessMainActivity) {
                ((BusinessMainActivity) getActivity()).openNotificationsScreen();
            }
        });

        if (tvSeeFeed != null) {
            tvSeeFeed.setOnClickListener(v -> {
                if (getActivity() instanceof BusinessMainActivity) {
                    ((BusinessMainActivity) getActivity()).openNotificationsScreen();
                }
            });
        }

        if (cardRecentActivity != null) {
            cardRecentActivity.setOnClickListener(v ->
                    BusinessModernDialog.showInfoDialog(
                            requireContext(),
                            R.drawable.ic_biz_receipt,
                            getString(R.string.biz_section_recent_activity),
                            getString(R.string.biz_activity_title),
                            getString(R.string.biz_activity_subtitle),
                            buildLiveSummaryLines(),
                            getString(R.string.common_open_dashboard),
                            () -> {
                                if (getActivity() instanceof BusinessMainActivity) {
                                    ((BusinessMainActivity) getActivity()).openDashboardTab();
                                }
                            },
                            getString(R.string.common_close),
                            false
                    )
            );
        }

        if (btnClearHomeSearch != null) {
            btnClearHomeSearch.setOnClickListener(v -> etHomeSearch.setText(""));
        }

        etHomeSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (btnClearHomeSearch != null) {
                    btnClearHomeSearch.setVisibility(s != null && s.length() > 0 ? View.VISIBLE : View.GONE);
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        etHomeSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                String query = etHomeSearch.getText().toString().trim();
                KeyboardUtils.hideKeyboard(etHomeSearch);
                if (!query.isEmpty()) {
                    BusinessModernDialog.showInfoDialog(
                            requireContext(),
                            R.drawable.ic_search,
                            getString(R.string.biz_dialog_search_eyebrow),
                            "Search: \"" + query + "\"",
                            "Live operations summary for your business:",
                            buildLiveSummaryLines(),
                            getString(R.string.common_open_dashboard),
                            () -> {
                                if (getActivity() instanceof BusinessMainActivity) {
                                    ((BusinessMainActivity) getActivity()).openDashboardTab();
                                }
                            },
                            getString(R.string.common_close),
                            false
                    );
                }
                return true;
            }
            return false;
        });

        cardHeroOperations.setOnClickListener(v -> {
            if (getActivity() instanceof BusinessMainActivity) {
                ((BusinessMainActivity) getActivity()).openDashboardTab();
            }
        });

        tvViewAllPriorities.setOnClickListener(v -> {
            if (getActivity() instanceof BusinessMainActivity) {
                ((BusinessMainActivity) getActivity()).openDashboardTab();
            }
        });

        cardDailyPriority.setOnClickListener(v ->
                BusinessModernDialog.showInfoDialog(
                        requireContext(),
                        R.drawable.ic_biz_layers,
                        "OPERATIONS • TODAY",
                        tvPriorityTitle.getText() != null ? tvPriorityTitle.getText().toString() : "Daily Priority",
                        tvHeroSubtitle.getText() != null ? tvHeroSubtitle.getText().toString() : "",
                        buildLiveSummaryLines(),
                        getString(R.string.common_open_dashboard),
                        () -> {
                            if (getActivity() instanceof BusinessMainActivity) {
                                ((BusinessMainActivity) getActivity()).openDashboardTab();
                            }
                        },
                        getString(R.string.common_close),
                        false
                )
        );

        btnPriorityFavorite.setOnClickListener(v -> {
            isPrioritySaved = !isPrioritySaved;
            btnPriorityFavorite.setImageResource(
                    isPrioritySaved
                            ? R.drawable.ic_saved_heart_filled
                            : R.drawable.ic_saved_heart_outline
            );
            ActionMessage.showInfo(
                    this,
                    isPrioritySaved ? "Pinned to daily priorities" : "Removed from pinned priorities"
            );
        });

        SessionManager.getInstance(requireContext())
                .getUserLiveData()
                .observe(getViewLifecycleOwner(), user -> bindGreetingAndNotif());

        RealtimeSyncBus.getInstance()
                .getUnreadNotificationsCount()
                .observe(getViewLifecycleOwner(), count -> {
                    remoteUnreadCount = count != null ? count : 0;
                    updateNotificationDot();
                });

        final long[] seenBizVersion = {
                RealtimeSyncBus.getInstance().getBusinessVersion().getValue() != null
                        ? RealtimeSyncBus.getInstance().getBusinessVersion().getValue() : 0L
        };
        RealtimeSyncBus.getInstance()
                .getBusinessVersion()
                .observe(getViewLifecycleOwner(), version -> {
                    if (version != null && version > seenBizVersion[0]) {
                        seenBizVersion[0] = version;
                        fetchBusinessOverview();
                    }
                });

        NetworkStatusMonitor.getInstance(requireContext())
                .getNetworkStateLiveData()
                .observe(getViewLifecycleOwner(), netState -> {
                    if (netState != null && netState.isJustReconnected()) {
                        fetchBusinessOverview();
                    }
                });
    }

    @Override
    public void onResume() {
        super.onResume();
        bindGreetingAndNotif();
    }

    private void bindGreetingAndNotif() {
        if (getContext() == null) {
            return;
        }
        if (tvGreeting != null) {
            String firstName = UserUiHelper.getFirstName(requireContext());
            tvGreeting.setText(getString(R.string.biz_home_greeting).replace("Alex", firstName));
        }
        if (tvHomeSubtitle != null) {
            String subtitle = buildHeaderSubtitle();
            tvHomeSubtitle.setText(subtitle);
        }
        if (ivHomeOwnerAvatar != null) {
            UserUiHelper.bindBusinessAvatar(requireContext(), ivHomeOwnerAvatar);
        }
        updateNotificationDot();
    }

    private String buildHeaderSubtitle() {
        BusinessRepository repo = BusinessRepository.getInstance();
        String businessName = repo.getBusinessName(requireContext());
        if (remoteProfile != null) {
            List<BusinessProfileData.BusinessItemDto> businesses = remoteProfile.getBusinesses();
            if (businesses != null && !businesses.isEmpty()
                    && businesses.get(0).getName() != null
                    && !businesses.get(0).getName().trim().isEmpty()) {
                businessName = businesses.get(0).getName().trim();
            }
        }
        return businessName;
    }

    private void updateNotificationDot() {
        if (viewNotifDot != null) {
            int localUnread = BusinessRepository.getInstance().getUnreadNotificationCount();
            int totalUnread = Math.max(localUnread, remoteUnreadCount);
            viewNotifDot.setVisibility(totalUnread > 0 ? View.VISIBLE : View.GONE);
        }
    }

    private void fetchBusinessOverview() {
        if (getContext() == null || !SessionManager.getInstance(requireContext()).isLoggedIn()) {
            return;
        }
        ApiClient.getApiService().getBusinessProfile().enqueue(new Callback<>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<BusinessProfileData>> call,
                    @NonNull Response<ApiResponse<BusinessProfileData>> response
            ) {
                if (!isAdded()) {
                    return;
                }
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    remoteProfile = response.body().getData();
                    if (remoteProfile != null && remoteProfile.getUser() != null) {
                        SessionManager.getInstance(requireContext()).saveUser(remoteProfile.getUser());
                    }
                    bindGreetingAndNotif();
                    updateLiveCards();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<BusinessProfileData>> call, @NonNull Throwable t) {
            }
        });

        ApiClient.getApiService().getBusinessBookingStats().enqueue(new Callback<>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<BusinessBookingStatsDto>> call,
                    @NonNull Response<ApiResponse<BusinessBookingStatsDto>> response
            ) {
                if (!isAdded()) {
                    return;
                }
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    remoteStats = response.body().getData();
                    updateLiveCards();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<BusinessBookingStatsDto>> call, @NonNull Throwable t) {
            }
        });
    }

    private void updateLiveCards() {
        if (remoteStats != null) {
            tvHeroSubtitle.setText(String.format(
                    Locale.US,
                    "%d pending • %d confirmed • %d total bookings",
                    remoteStats.getPendingBookings(),
                    remoteStats.getConfirmedBookings(),
                    remoteStats.getTotalBookings()
            ));
            tvPriorityTitle.setText(remoteStats.getPendingBookings() > 0
                    ? String.format(Locale.US, "Review %d pending bookings today", remoteStats.getPendingBookings())
                    : "All bookings confirmed & up to date");
            tvPriorityMeta.setText(String.format(
                    Locale.US,
                    "Upcoming: %d • Completed: %d",
                    remoteStats.getUpcomingBookings(),
                    remoteStats.getCompletedBookings()
            ));
        } else if (remoteProfile != null) {
            tvHeroSubtitle.setText(String.format(
                    Locale.US,
                    "%d registered business listing(s) active",
                    remoteProfile.getBusinessesCount()
            ));
        }
    }

    private String[] buildLiveSummaryLines() {
        if (remoteStats != null) {
            return new String[]{
                    String.format(Locale.US, "• Total Bookings: %d (%d pending)",
                            remoteStats.getTotalBookings(), remoteStats.getPendingBookings()),
                    String.format(Locale.US, "• Confirmed / Upcoming: %d / %d",
                            remoteStats.getConfirmedBookings(), remoteStats.getUpcomingBookings()),
                    String.format(Locale.US, "• Total Revenue: $%.2f %s",
                            remoteStats.getTotalRevenue(),
                            remoteStats.getCurrency() != null ? remoteStats.getCurrency() : "USD")
            };
        }
        return new String[]{
                "• Businesses Registered: " + (remoteProfile != null ? remoteProfile.getBusinessesCount() : 0),
                "• Status: Connected to Smart Tourism API",
                "• Open Dashboard to view booking statistics"
        };
    }
}
