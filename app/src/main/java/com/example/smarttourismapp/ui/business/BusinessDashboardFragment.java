package com.example.smarttourismapp.ui.business;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.local.preferences.SessionManager;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.RealtimeSyncBus;
import com.example.smarttourismapp.data.remote.response.ApiResponse;
import com.example.smarttourismapp.data.remote.response.BusinessBookingStatsDto;
import com.example.smarttourismapp.data.remote.response.BusinessReportDto;
import com.example.smarttourismapp.ui.common.loading.SkeletonHelper;

import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class BusinessDashboardFragment extends Fragment {

    private TextView tvRevenueValue;
    private TextView tvRevenueLabel;
    private TextView tvCustomersValue;
    private TextView tvCustomersLabel;
    private TextView tvChartGrowth;
    private TextView tvChartInsight;

    private View[] bars;
    private int selectedPeriodIndex = 0;
    private BusinessBookingStatsDto remoteStats;
    private BusinessReportDto remoteReport;

    public BusinessDashboardFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_business_dashboard, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        SwipeRefreshLayout swipeRefreshDashboard = view.findViewById(R.id.swipeRefreshDashboard);
        SkeletonHelper.styleSwipeRefresh(swipeRefreshDashboard);
        if (swipeRefreshDashboard != null) {
            swipeRefreshDashboard.setOnRefreshListener(() -> {
                swipeRefreshDashboard.setRefreshing(false);
                fetchDashboardStats();
            });
        }

        tvRevenueValue = view.findViewById(R.id.tvRevenueValue);
        tvRevenueLabel = view.findViewById(R.id.tvRevenueLabel);
        tvCustomersValue = view.findViewById(R.id.tvCustomersValue);
        tvCustomersLabel = view.findViewById(R.id.tvCustomersLabel);
        tvChartGrowth = view.findViewById(R.id.tvChartGrowth);
        tvChartInsight = view.findViewById(R.id.tvChartInsight);

        View btnDashboardFilter = view.findViewById(R.id.btnDashboardFilter);
        View tvViewAllTransactions = view.findViewById(R.id.tvViewAllTransactions);
        View cardTx1 = view.findViewById(R.id.cardTx1);
        View cardTx2 = view.findViewById(R.id.cardTx2);

        bars = new View[]{
                view.findViewById(R.id.barMon),
                view.findViewById(R.id.barTue),
                view.findViewById(R.id.barWed),
                view.findViewById(R.id.barThu),
                view.findViewById(R.id.barFri),
                view.findViewById(R.id.barSat),
                view.findViewById(R.id.barSun)
        };

        View[] barCols = new View[]{
                view.findViewById(R.id.barColMon),
                view.findViewById(R.id.barColTue),
                view.findViewById(R.id.barColWed),
                view.findViewById(R.id.barColThu),
                view.findViewById(R.id.barColFri),
                view.findViewById(R.id.barColSat),
                view.findViewById(R.id.barColSun)
        };

        for (int i = 0; i < barCols.length; i++) {
            final int index = i;
            barCols[i].setOnClickListener(v -> selectChartDay(index));
        }

        btnDashboardFilter.setOnClickListener(v -> showPeriodFilterSheet());

        tvViewAllTransactions.setOnClickListener(v ->
                BusinessModernDialog.showInfoDialog(
                        requireContext(),
                        R.drawable.ic_biz_receipt,
                        getString(R.string.biz_dialog_ledger_title),
                        getString(R.string.biz_dialog_ledger_subtitle),
                        getString(R.string.biz_dialog_ledger_msg),
                        getResources().getStringArray(R.array.biz_dashboard_ledger_items),
                        getString(R.string.common_done),
                        null,
                        null,
                        false
                )
        );

        cardTx1.setOnClickListener(v ->
                BusinessModernDialog.showInfoDialog(
                        requireContext(),
                        R.drawable.ic_biz_receipt,
                        getString(R.string.biz_tx1_eyebrow),
                        getString(R.string.biz_tx1_title),
                        getString(R.string.biz_tx1_desc),
                        getResources().getStringArray(R.array.biz_tx1_details),
                        getString(R.string.common_ok),
                        null,
                        null,
                        false
                )
        );

        cardTx2.setOnClickListener(v ->
                BusinessModernDialog.showInfoDialog(
                        requireContext(),
                        R.drawable.ic_biz_receipt,
                        getString(R.string.biz_tx2_eyebrow),
                        getString(R.string.biz_tx2_title),
                        getString(R.string.biz_tx2_desc),
                        getResources().getStringArray(R.array.biz_tx2_details),
                        getString(R.string.common_ok),
                        null,
                        null,
                        false
                )
        );

        final long[] seenBizVersion = {
                RealtimeSyncBus.getInstance().getBusinessVersion().getValue() != null
                        ? RealtimeSyncBus.getInstance().getBusinessVersion().getValue() : 0L
        };
        RealtimeSyncBus.getInstance()
                .getBusinessVersion()
                .observe(getViewLifecycleOwner(), version -> {
                    if (version != null && version > seenBizVersion[0]) {
                        seenBizVersion[0] = version;
                        fetchDashboardStats();
                    }
                });

        fetchDashboardStats();
    }

    private void fetchDashboardStats() {
        if (getContext() == null || !SessionManager.getInstance(requireContext()).isLoggedIn()) {
            return;
        }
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
                    bindLiveStats();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<BusinessBookingStatsDto>> call, @NonNull Throwable t) {
            }
        });

        ApiClient.getApiService().getBusinessReports().enqueue(new Callback<>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<BusinessReportDto>> call,
                    @NonNull Response<ApiResponse<BusinessReportDto>> response
            ) {
                if (!isAdded()) {
                    return;
                }
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    remoteReport = response.body().getData();
                    bindLiveStats();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<BusinessReportDto>> call, @NonNull Throwable t) {
            }
        });
    }

    private void bindLiveStats() {
        double totalRevenue = 0;
        int customersOrBookings = 0;
        String customersLabel = getString(R.string.biz_kpi_total_bookings);
        int pendingBookings = 0;
        int confirmedBookings = 0;
        int totalGuests = 0;
        double avgRating = 0;
        int totalReviews = 0;

        if (remoteStats != null) {
            totalRevenue = remoteStats.getTotalRevenue();
            customersOrBookings = remoteStats.getTotalBookings();
            pendingBookings = remoteStats.getPendingBookings();
            confirmedBookings = remoteStats.getConfirmedBookings();
        }

        if (remoteReport != null) {
            if (remoteReport.getSummary() != null) {
                if (remoteReport.getSummary().getTotalRevenue() > 0) {
                    totalRevenue = remoteReport.getSummary().getTotalRevenue();
                }
                totalGuests = remoteReport.getSummary().getTotalGuests();
                pendingBookings = remoteReport.getSummary().getPendingBookings();
            }
            if (remoteReport.getCustomerInsights() != null) {
                int uniqueCustomers = remoteReport.getCustomerInsights().getTotalUniqueCustomers();
                if (uniqueCustomers > 0 || remoteStats == null) {
                    customersOrBookings = uniqueCustomers;
                    customersLabel = getString(R.string.biz_kpi_unique_customers);
                }
            }
            if (remoteReport.getRatingsBreakdown() != null) {
                avgRating = remoteReport.getRatingsBreakdown().getAverageRating();
                totalReviews = remoteReport.getRatingsBreakdown().getTotalReviews();
            }
        }

        if (remoteStats != null || remoteReport != null) {
            tvRevenueValue.setText(formatRevenueShort(totalRevenue));
            tvRevenueLabel.setText(R.string.biz_kpi_total_revenue);
            tvCustomersValue.setText(String.valueOf(customersOrBookings));
            tvCustomersLabel.setText(customersLabel);
            tvChartGrowth.setText(getString(
                    R.string.biz_kpi_pending_confirmed,
                    pendingBookings,
                    confirmedBookings
            ));
            tvChartInsight.setText(getString(
                    R.string.biz_kpi_live_summary,
                    totalGuests,
                    avgRating,
                    totalReviews
            ));
        }
    }

    private String formatRevenueShort(double revenue) {
        if (revenue >= 1000.0) {
            return String.format(Locale.US, "$%.1fk", revenue / 1000.0);
        }
        return String.format(Locale.US, "$%.0f", revenue);
    }

    private void selectChartDay(int selectedIndex) {
        for (int i = 0; i < bars.length; i++) {
            bars[i].setBackgroundResource(
                    i == selectedIndex ? R.drawable.bg_biz_bar_highlight : R.drawable.bg_biz_bar_normal
            );
        }
        tvChartInsight.setText(getResources().getStringArray(R.array.biz_dashboard_day_insights)[selectedIndex]);
    }

    private void showPeriodFilterSheet() {
        String[] periods = getResources().getStringArray(R.array.biz_dashboard_periods);
        String[] periodSubs = getResources().getStringArray(R.array.biz_dashboard_period_subs);
        BusinessModernDialog.showSingleChoiceSheet(
                requireContext(),
                getString(R.string.biz_dashboard_period_title),
                getString(R.string.biz_dashboard_period_subtitle),
                periods,
                periodSubs,
                selectedPeriodIndex,
                which -> {
                    selectedPeriodIndex = which;
                    if (remoteStats == null && remoteReport == null) {
                        if (which == 0) {
                            tvRevenueValue.setText(R.string.biz_kpi_revenue_value);
                            tvRevenueLabel.setText(R.string.biz_kpi_revenue_label);
                            tvCustomersValue.setText(R.string.biz_kpi_customers_value);
                            tvCustomersLabel.setText(R.string.biz_kpi_customers_label);
                            tvChartGrowth.setText(R.string.biz_chart_growth);
                        } else if (which == 1) {
                            tvRevenueValue.setText(R.string.biz_kpi_weekly_revenue_value);
                            tvRevenueLabel.setText(R.string.biz_kpi_weekly_revenue);
                            tvCustomersValue.setText(R.string.biz_kpi_weekly_customers_value);
                            tvCustomersLabel.setText(R.string.biz_kpi_customers_week);
                            tvChartGrowth.setText(R.string.biz_kpi_growth_week);
                        } else {
                            tvRevenueValue.setText(R.string.biz_kpi_total_revenue_value);
                            tvRevenueLabel.setText(R.string.biz_kpi_total_revenue);
                            tvCustomersValue.setText(R.string.biz_kpi_total_customers_value);
                            tvCustomersLabel.setText(R.string.biz_kpi_customers_all_branches);
                            tvChartGrowth.setText(R.string.biz_kpi_growth_quarter);
                        }
                        return;
                    }
                    if (which == 0) {
                        bindLiveStats();
                    } else if (which == 1 && remoteStats != null) {
                        tvRevenueValue.setText(String.valueOf(remoteStats.getTotalBookings()));
                        tvRevenueLabel.setText(R.string.biz_kpi_total_bookings);
                        tvCustomersValue.setText(String.valueOf(remoteStats.getCompletedBookings()));
                        tvCustomersLabel.setText(R.string.biz_kpi_completed_bookings);
                        tvChartGrowth.setText(getString(
                                R.string.biz_kpi_upcoming_cancelled,
                                remoteStats.getUpcomingBookings(),
                                remoteStats.getCancelledBookings()
                        ));
                    } else if (remoteReport != null && remoteReport.getCustomerInsights() != null) {
                        double completedRev = remoteReport.getSummary() != null
                                ? remoteReport.getSummary().getCompletedRevenue() : 0;
                        tvRevenueValue.setText(formatRevenueShort(completedRev));
                        tvRevenueLabel.setText(R.string.biz_kpi_completed_revenue);
                        tvCustomersValue.setText(String.valueOf(
                                remoteReport.getCustomerInsights().getRepeatCustomers()
                        ));
                        tvCustomersLabel.setText(R.string.biz_kpi_repeat_customers);
                    }
                }
        );
    }
}
