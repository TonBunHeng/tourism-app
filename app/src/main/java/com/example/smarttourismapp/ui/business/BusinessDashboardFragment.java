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
    private final String[] dayInsights = new String[]{
            "Monday revenue: $1,120 across 132 orders.",
            "Tuesday revenue: $1,680 across 178 orders.",
            "Wednesday revenue: $1,310 across 145 orders.",
            "Thursday revenue: $2,190 across 215 orders.",
            "Friday revenue: $1,840 across 190 orders.",
            "Strongest sales on Saturdays. Review weekend marketing.",
            "Sunday revenue: $1,520 across 168 orders."
    };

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
                        new String[]{
                                "• Office Supplies (Staples · Oct 14): -$450",
                                "• Marketing Services (Ad Agency · Oct 13): -$1,200",
                                "• Tour Package Payouts (Oct 12): +$3,850"
                        },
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
                        "EXPENSE • OCT 14",
                        "Office Supplies",
                        "Packaging materials, tamper seals, and printer labels for Warehouse A.",
                        new String[]{
                                "Vendor: Staples",
                                "Amount: -$450.00",
                                "Category: Warehouse Operations"
                        },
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
                        "EXPENSE • OCT 13",
                        "Marketing Services",
                        "Promoted weekend dining & Angkor tour bundle campaign.",
                        new String[]{
                                "Vendor: Ad Agency",
                                "Amount: -$1,200.00",
                                "Category: Weekend Siem Reap Campaign"
                        },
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
        String customersLabel = "Total Bookings";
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
                    customersLabel = "Unique Customers";
                }
            }
            if (remoteReport.getRatingsBreakdown() != null) {
                avgRating = remoteReport.getRatingsBreakdown().getAverageRating();
                totalReviews = remoteReport.getRatingsBreakdown().getTotalReviews();
            }
        }

        if (remoteStats != null || remoteReport != null) {
            tvRevenueValue.setText(formatRevenueShort(totalRevenue));
            tvRevenueLabel.setText("Total Revenue");
            tvCustomersValue.setText(String.valueOf(customersOrBookings));
            tvCustomersLabel.setText(customersLabel);
            tvChartGrowth.setText(String.format(
                    Locale.US,
                    "%d pending • %d confirmed",
                    pendingBookings,
                    confirmedBookings
            ));
            tvChartInsight.setText(String.format(
                    Locale.US,
                    "Live API Summary: %d guests served • Avg rating %.1f★ (%d reviews).",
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
        tvChartInsight.setText(dayInsights[selectedIndex]);
    }

    private void showPeriodFilterSheet() {
        String[] periods = new String[]{"Live API Overview", "Bookings Summary", "Customer Insights"};
        String[] periodSubs = new String[]{
                "Real-time totals from /business/bookings/statistics",
                "Pending, confirmed & completed booking counts",
                "Unique & repeat guests from /business/reports"
        };
        BusinessModernDialog.showSingleChoiceSheet(
                requireContext(),
                "Performance View",
                "Select which live business metrics to highlight.",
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
                            tvRevenueValue.setText("$3.8k");
                            tvRevenueLabel.setText("Weekly Revenue");
                            tvCustomersValue.setText("318");
                            tvCustomersLabel.setText("Customers this week");
                            tvChartGrowth.setText("↑ 8% this week");
                        } else {
                            tvRevenueValue.setText("$46.2k");
                            tvRevenueLabel.setText("Total Revenue");
                            tvCustomersValue.setText("4,890");
                            tvCustomersLabel.setText("Customers across branches");
                            tvChartGrowth.setText("↑ 19% this quarter");
                        }
                        return;
                    }
                    if (which == 0) {
                        bindLiveStats();
                    } else if (which == 1 && remoteStats != null) {
                        tvRevenueValue.setText(String.valueOf(remoteStats.getTotalBookings()));
                        tvRevenueLabel.setText("Total Bookings");
                        tvCustomersValue.setText(String.valueOf(remoteStats.getCompletedBookings()));
                        tvCustomersLabel.setText("Completed Bookings");
                        tvChartGrowth.setText(String.format(
                                Locale.US,
                                "%d upcoming • %d cancelled",
                                remoteStats.getUpcomingBookings(),
                                remoteStats.getCancelledBookings()
                        ));
                    } else if (remoteReport != null && remoteReport.getCustomerInsights() != null) {
                        double completedRev = remoteReport.getSummary() != null
                                ? remoteReport.getSummary().getCompletedRevenue() : 0;
                        tvRevenueValue.setText(formatRevenueShort(completedRev));
                        tvRevenueLabel.setText("Completed Revenue");
                        tvCustomersValue.setText(String.valueOf(
                                remoteReport.getCustomerInsights().getRepeatCustomers()
                        ));
                        tvCustomersLabel.setText("Repeat Customers");
                    }
                }
        );
    }
}
