package com.example.smarttourismapp.ui.business;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.model.BusinessReview;
import com.example.smarttourismapp.ui.adapters.BusinessReviewAdapter;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class BusinessReviewFragment extends Fragment {

    private static final int TAB_ALL = 0;
    private static final int TAB_RECOMMENDATIONS = 1;
    private static final int TAB_COMPLAINTS = 2;

    private final List<BusinessReview> allReviews = new ArrayList<>();
    private BusinessReviewAdapter adapter;

    private TextView tabAllReviews;
    private TextView tabRecommendations;
    private View tabComplaints;
    private TextView tvTabComplaintsLabel;
    private TextView tvFilterByBranch;

    private int activeTab = TAB_ALL;
    private String selectedBranch = "All Branches";
    private String searchKeyword = "";

    public BusinessReviewFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_business_review, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        View btnReviewSearch = view.findViewById(R.id.btnReviewSearch);
        tabAllReviews = view.findViewById(R.id.tabAllReviews);
        tabRecommendations = view.findViewById(R.id.tabRecommendations);
        tabComplaints = view.findViewById(R.id.tabComplaints);
        tvTabComplaintsLabel = view.findViewById(R.id.tvTabComplaintsLabel);
        tvFilterByBranch = view.findViewById(R.id.tvFilterByBranch);
        RecyclerView rvReviews = view.findViewById(R.id.rvReviews);

        seedReviews();

        adapter = new BusinessReviewAdapter();
        rvReviews.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvReviews.setAdapter(adapter);

        tabAllReviews.setOnClickListener(v -> selectTab(TAB_ALL));
        tabRecommendations.setOnClickListener(v -> selectTab(TAB_RECOMMENDATIONS));
        tabComplaints.setOnClickListener(v -> selectTab(TAB_COMPLAINTS));

        tvFilterByBranch.setOnClickListener(v -> showBranchFilterDialog());
        btnReviewSearch.setOnClickListener(v -> showSearchDialog());

        applyFilters();
    }

    private void seedReviews() {
        allReviews.clear();
        allReviews.add(new BusinessReview(
                "1",
                "SK",
                "Sophea Kim",
                "25m ago",
                "2.0",
                "Pub Street Branch",
                true,
                "ISSUE: FOOD DELIVERY & PACKAGING",
                "The tuk-tuk delivery took over 45 minutes to arrive near Wat Bo. The soup packaging was slightly leaking. Please fix the tamper seals."
        ));
        allReviews.add(new BusinessReview(
                "2",
                "DS",
                "Dara Sok",
                "1h ago",
                "5.0",
                "Old Market Branch",
                false,
                "HIGHLIGHT: SERVICE & HOSPITALITY",
                "Amazing Khmer breakfast set and super friendly staff. Our tour group loved the iced coffee and quick table service."
        ));
        allReviews.add(new BusinessReview(
                "3",
                "VM",
                "Vanna Meas",
                "3h ago",
                "4.9",
                "Wat Bo Branch",
                false,
                "HIGHLIGHT: TOUR COORDINATION",
                "Smooth sunrise Angkor tuk-tuk pickup arranged right on time. Clean vehicle and very helpful local guide."
        ));
    }

    private void selectTab(int tab) {
        activeTab = tab;

        tabAllReviews.setBackgroundResource(
                tab == TAB_ALL ? R.drawable.bg_biz_chip_dark_selected : R.drawable.bg_biz_chip_unselected
        );
        tabAllReviews.setTextColor(tab == TAB_ALL ? 0xFFFFFFFF : 0xFF334155);

        tabRecommendations.setBackgroundResource(
                tab == TAB_RECOMMENDATIONS ? R.drawable.bg_biz_chip_dark_selected : R.drawable.bg_biz_chip_unselected
        );
        tabRecommendations.setTextColor(tab == TAB_RECOMMENDATIONS ? 0xFFFFFFFF : 0xFF334155);

        tabComplaints.setBackgroundResource(
                tab == TAB_COMPLAINTS ? R.drawable.bg_biz_chip_dark_selected : R.drawable.bg_biz_chip_unselected
        );
        tvTabComplaintsLabel.setTextColor(tab == TAB_COMPLAINTS ? 0xFFFFFFFF : 0xFF334155);

        applyFilters();
    }

    private void showBranchFilterDialog() {
        String[] branches = new String[]{
                "All Branches",
                "Pub Street Branch",
                "Old Market Branch",
                "Wat Bo Branch"
        };
        int checked = 0;
        for (int i = 0; i < branches.length; i++) {
            if (branches[i].equals(selectedBranch)) {
                checked = i;
                break;
            }
        }
        new AlertDialog.Builder(requireContext())
                .setTitle("Filter by Branch")
                .setSingleChoiceItems(branches, checked, (dialog, which) -> {
                    selectedBranch = branches[which];
                    tvFilterByBranch.setText(
                            "All Branches".equals(selectedBranch)
                                    ? getString(R.string.biz_action_filter_branch)
                                    : selectedBranch
                    );
                    applyFilters();
                    dialog.dismiss();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showSearchDialog() {
        EditText input = new EditText(requireContext());
        input.setHint("Search reviews, branch, or customer…");
        input.setText(searchKeyword);
        int pad = Math.round(18 * getResources().getDisplayMetrics().density);
        input.setPadding(pad, pad, pad, pad);

        new AlertDialog.Builder(requireContext())
                .setTitle("Search Customer Feedback")
                .setView(input)
                .setPositiveButton("Search", (d, w) -> {
                    searchKeyword = input.getText().toString().trim().toLowerCase(Locale.ROOT);
                    applyFilters();
                })
                .setNeutralButton("Clear", (d, w) -> {
                    searchKeyword = "";
                    applyFilters();
                })
                .show();
    }

    private void applyFilters() {
        List<BusinessReview> filtered = new ArrayList<>();
        for (BusinessReview r : allReviews) {
            if (activeTab == TAB_RECOMMENDATIONS && r.isComplaint()) {
                continue;
            }
            if (activeTab == TAB_COMPLAINTS && !r.isComplaint()) {
                continue;
            }
            if (!"All Branches".equals(selectedBranch) && !selectedBranch.equals(r.getBranchName())) {
                continue;
            }
            if (!searchKeyword.isEmpty()) {
                boolean matchAuthor = r.getAuthorName().toLowerCase(Locale.ROOT).contains(searchKeyword);
                boolean matchQuote = r.getQuote().toLowerCase(Locale.ROOT).contains(searchKeyword);
                boolean matchBranch = r.getBranchName().toLowerCase(Locale.ROOT).contains(searchKeyword);
                if (!matchAuthor && !matchQuote && !matchBranch) {
                    continue;
                }
            }
            filtered.add(r);
        }
        adapter.submitList(filtered);
    }
}
