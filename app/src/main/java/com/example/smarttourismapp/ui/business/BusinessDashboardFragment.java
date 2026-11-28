package com.example.smarttourismapp.ui.business;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;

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
                        "FINANCIAL LEDGER",
                        "Recent Transactions",
                        "Latest expenses and incoming settlements across your Siem Reap branches:",
                        new String[]{
                                "• Office Supplies (Staples · Oct 14): -$450",
                                "• Marketing Services (Ad Agency · Oct 13): -$1,200",
                                "• Tour Package Payouts (Oct 12): +$3,850"
                        },
                        "Done",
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
                        "OK",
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
                        "OK",
                        null,
                        null,
                        false
                )
        );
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
        String[] periods = new String[]{"This Month", "This Week", "All Branches (YTD)"};
        String[] periodSubs = new String[]{
                "October operational revenue & customer volume",
                "Last 7 days performance snapshot",
                "Year-to-date totals across 4 locations"
        };
        BusinessModernDialog.showSingleChoiceSheet(
                requireContext(),
                "Performance Period",
                "Select a reporting window for KPIs and revenue growth.",
                periods,
                periodSubs,
                selectedPeriodIndex,
                which -> {
                    selectedPeriodIndex = which;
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
                }
        );
    }
}
