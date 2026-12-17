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
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.data.remote.NetworkStatusMonitor;
import com.example.smarttourismapp.data.remote.RealtimeSyncBus;
import com.example.smarttourismapp.data.remote.response.ApiResponse;
import com.example.smarttourismapp.data.remote.response.BusinessBookingStatsDto;
import com.example.smarttourismapp.data.remote.response.BusinessProfileData;
import com.example.smarttourismapp.data.repository.BusinessRepository;
import com.example.smarttourismapp.ui.business.owner.OwnerBookingDetailFragment;
import com.example.smarttourismapp.ui.business.owner.OwnerBookingsFragment;
import com.example.smarttourismapp.ui.business.owner.OwnerUi;
import com.example.smarttourismapp.utils.DateText;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonObject;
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

    private TextView tvActivityInitials;
    private TextView tvActivityTitle;
    private TextView tvActivitySubtitle;
    /** Latest booking shown in the Recent activity card, or 0 when there is none. */
    private long latestBookingId = 0;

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

        tvActivityInitials = view.findViewById(R.id.tvActivityInitials);
        tvActivityTitle = view.findViewById(R.id.tvActivityTitle);
        tvActivitySubtitle = view.findViewById(R.id.tvActivitySubtitle);

        if (cardRecentActivity != null) {
            // Opens the latest booking itself, or the bookings list when there is none yet.
            cardRecentActivity.setOnClickListener(v -> {
                if (!(getActivity() instanceof BusinessMainActivity)) {
                    return;
                }
                BusinessMainActivity host = (BusinessMainActivity) getActivity();
                if (latestBookingId > 0) {
                    host.openSubScreen(OwnerUi.withId(new OwnerBookingDetailFragment(), latestBookingId), "OWNER_BOOKING");
                } else {
                    host.openSubScreen(new OwnerBookingsFragment(), "OWNER_BOOKINGS");
                }
            });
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
                if (!query.isEmpty() && getActivity() instanceof BusinessMainActivity) {
                    // Searches bookings by reference, customer name, email or phone (GET business/bookings?search=).
                    ((BusinessMainActivity) getActivity()).openSubScreen(
                            OwnerBookingsFragment.withSearch(query), "OWNER_BOOKINGS_SEARCH");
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
                        getString(R.string.biz_home_ops_today),
                        tvPriorityTitle.getText() != null
                                ? tvPriorityTitle.getText().toString()
                                : getString(R.string.biz_home_daily_priority),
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
                    getString(isPrioritySaved
                            ? R.string.biz_home_priority_pinned
                            : R.string.biz_home_priority_unpinned)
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

        fetchRecentActivity();
    }

    /** Fills the Recent activity card with the most recently updated booking. */
    private void fetchRecentActivity() {
        JsonCall.enqueue(this, OwnerUi.api().bookings(OwnerUi.query(
                "page", "1", "per_page", "1", "sort", "latest")), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                List<JsonObject> bookings = Json.list(JsonCall.data(body), "bookings");
                bindRecentActivity(bookings.isEmpty() ? null : bookings.get(0));
            }

            @Override
            public void onError(@NonNull String message) {
                // Keep whatever the card already shows; the next refresh retries.
            }
        });
    }

    private void bindRecentActivity(@Nullable JsonObject booking) {
        if (tvActivityTitle == null || tvActivitySubtitle == null || tvActivityInitials == null) {
            return;
        }
        if (booking == null) {
            latestBookingId = 0;
            tvActivityInitials.setText("–");
            tvActivityTitle.setText(R.string.biz_activity_empty_title);
            tvActivitySubtitle.setText(R.string.biz_activity_empty_sub);
            return;
        }
        latestBookingId = Json.id(booking, "id");
        String customer = Json.str(booking, "customer_name");
        if (customer.isEmpty()) {
            customer = Json.str(Json.obj(booking, "user"), "name");
        }
        if (customer.isEmpty()) {
            customer = getString(R.string.biz_activity_guest);
        }
        tvActivityInitials.setText(initials(customer));

        String when = "";
        long millis = DateText.epochMillis(Json.str(booking, "updated_at", "created_at"));
        if (millis > 0) {
            when = android.text.format.DateUtils.getRelativeTimeSpanString(
                    millis, System.currentTimeMillis(), android.text.format.DateUtils.MINUTE_IN_MILLIS).toString();
        }
        tvActivityTitle.setText(when.isEmpty() ? customer : getString(R.string.biz_activity_title_fmt, customer, when));

        String service = Json.str(booking, "service_name");
        if (service.isEmpty()) {
            service = Json.str(Json.obj(booking, "business"), "name");
        }
        tvActivitySubtitle.setText(getString(R.string.biz_activity_sub_fmt,
                Json.str(booking, "booking_reference"),
                OwnerUi.status(Json.str(booking, "status")),
                service));
    }

    @NonNull
    private static String initials(@NonNull String name) {
        StringBuilder out = new StringBuilder();
        for (String part : name.trim().split("\\s+")) {
            if (!part.isEmpty() && out.length() < 2) {
                out.appendCodePoint(Character.toUpperCase(part.codePointAt(0)));
            }
        }
        return out.length() == 0 ? "?" : out.toString();
    }

    private void updateLiveCards() {
        if (remoteStats != null) {
            tvHeroSubtitle.setText(getString(
                    R.string.biz_home_hero_stats,
                    remoteStats.getPendingBookings(),
                    remoteStats.getConfirmedBookings(),
                    remoteStats.getTotalBookings()
            ));
            tvPriorityTitle.setText(remoteStats.getPendingBookings() > 0
                    ? getResources().getQuantityString(R.plurals.biz_home_review_pending,
                            remoteStats.getPendingBookings(), remoteStats.getPendingBookings())
                    : getString(R.string.biz_home_all_confirmed));
            tvPriorityMeta.setText(getString(
                    R.string.biz_home_upcoming_completed,
                    remoteStats.getUpcomingBookings(),
                    remoteStats.getCompletedBookings()
            ));
        } else if (remoteProfile != null) {
            tvHeroSubtitle.setText(getResources().getQuantityString(
                    R.plurals.biz_home_listings_active,
                    remoteProfile.getBusinessesCount(),
                    remoteProfile.getBusinessesCount()
            ));
        }
    }

    private String[] buildLiveSummaryLines() {
        if (remoteStats != null) {
            return new String[]{
                    getString(R.string.biz_home_line_total_bookings,
                            remoteStats.getTotalBookings(), remoteStats.getPendingBookings()),
                    getString(R.string.biz_home_line_confirmed_upcoming,
                            remoteStats.getConfirmedBookings(), remoteStats.getUpcomingBookings()),
                    getString(R.string.biz_home_line_total_revenue,
                            remoteStats.getTotalRevenue(),
                            remoteStats.getCurrency() != null ? remoteStats.getCurrency() : "USD")
            };
        }
        return new String[]{
                getString(R.string.biz_home_line_businesses,
                        remoteProfile != null ? remoteProfile.getBusinessesCount() : 0),
                getString(R.string.biz_home_line_connected),
                getString(R.string.biz_home_line_open_dashboard)
        };
    }
}
