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
import com.example.smarttourismapp.data.remote.RealtimeSyncBus;
import com.example.smarttourismapp.data.repository.BusinessRepository;
import com.example.smarttourismapp.model.BusinessReview;
import com.example.smarttourismapp.ui.adapters.BusinessReviewAdapter;

import java.util.ArrayList;
import java.util.List;

public class BusinessReviewFragment extends Fragment {

    private static final int TAB_ALL = 0;
    private static final int TAB_RECOMMENDATIONS = 1;
    private static final int TAB_COMPLAINTS = 2;

    private BusinessReviewAdapter adapter;

    private TextView tabAllReviews;
    private TextView tabRecommendations;
    private View tabComplaints;
    private TextView tvTabComplaintsLabel;
    private TextView tvFilterByBranch;
    private TextView tvPendingReplyVal;

    private int activeTab = TAB_ALL;
    private String selectedBranch = "All Branches";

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
        tvPendingReplyVal = view.findViewById(R.id.tvPendingReplyVal);
        RecyclerView rvReviews = view.findViewById(R.id.rvReviews);

        adapter = new BusinessReviewAdapter(review ->
                BusinessModernDialog.showReviewDetailSheet(requireContext(), review, this::applyFilters)
        );
        rvReviews.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvReviews.setAdapter(adapter);

        tabAllReviews.setOnClickListener(v -> selectTab(TAB_ALL));
        tabRecommendations.setOnClickListener(v -> selectTab(TAB_RECOMMENDATIONS));
        tabComplaints.setOnClickListener(v -> selectTab(TAB_COMPLAINTS));

        tvFilterByBranch.setOnClickListener(v -> showBranchFilterSheet());
        btnReviewSearch.setOnClickListener(v -> {
            if (getActivity() instanceof BusinessMainActivity) {
                ((BusinessMainActivity) getActivity()).openReviewSearchScreen();
            }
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
                        fetchReportMetrics();
                    }
                });

        applyFilters();
        fetchReportMetrics();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (adapter != null) {
            applyFilters();
        }
    }

    private void fetchReportMetrics() {
        if (getContext() == null
                || !com.example.smarttourismapp.data.local.preferences.SessionManager.getInstance(requireContext()).isLoggedIn()) {
            return;
        }
        com.example.smarttourismapp.data.remote.ApiClient.getApiService().getBusinessReports()
                .enqueue(new retrofit2.Callback<>() {
                    @Override
                    public void onResponse(
                            @NonNull retrofit2.Call<com.example.smarttourismapp.data.remote.response.ApiResponse<com.example.smarttourismapp.data.remote.response.BusinessReportDto>> call,
                            @NonNull retrofit2.Response<com.example.smarttourismapp.data.remote.response.ApiResponse<com.example.smarttourismapp.data.remote.response.BusinessReportDto>> response
                    ) {
                        if (!isAdded() || !response.isSuccessful() || response.body() == null
                                || !response.body().isSuccess() || response.body().getData() == null) {
                            return;
                        }
                        com.example.smarttourismapp.data.remote.response.BusinessReportDto.RatingsBreakdown ratings =
                                response.body().getData().getRatingsBreakdown();
                        if (ratings != null && ratings.getTotalReviews() > 0 && tvPendingReplyVal != null) {
                            int pending = Math.max(0, ratings.getTotalReviews() - ratings.getRepliedReviews());
                            tvPendingReplyVal.setText(String.valueOf(pending));
                        }
                    }

                    @Override
                    public void onFailure(
                            @NonNull retrofit2.Call<com.example.smarttourismapp.data.remote.response.ApiResponse<com.example.smarttourismapp.data.remote.response.BusinessReportDto>> call,
                            @NonNull Throwable t
                    ) {
                    }
                });
    }

    private void selectTab(int tab) {
        activeTab = tab;
        int unselectedColor = ContextCompat.getColor(requireContext(), R.color.app_text_secondary);

        tabAllReviews.setBackgroundResource(
                tab == TAB_ALL ? R.drawable.bg_biz_chip_dark_selected : R.drawable.bg_biz_chip_unselected
        );
        tabAllReviews.setTextColor(tab == TAB_ALL ? 0xFFFFFFFF : unselectedColor);

        tabRecommendations.setBackgroundResource(
                tab == TAB_RECOMMENDATIONS ? R.drawable.bg_biz_chip_dark_selected : R.drawable.bg_biz_chip_unselected
        );
        tabRecommendations.setTextColor(tab == TAB_RECOMMENDATIONS ? 0xFFFFFFFF : unselectedColor);

        tabComplaints.setBackgroundResource(
                tab == TAB_COMPLAINTS ? R.drawable.bg_biz_chip_dark_selected : R.drawable.bg_biz_chip_unselected
        );
        tvTabComplaintsLabel.setTextColor(tab == TAB_COMPLAINTS ? 0xFFFFFFFF : unselectedColor);

        applyFilters();
    }

    private void showBranchFilterSheet() {
        String[] branches = new String[]{
                "All Branches",
                "Pub Street Branch",
                "Old Market Branch",
                "Wat Bo Branch"
        };
        String[] branchSubs = new String[]{
                "Show feedback across all Siem Reap locations",
                "Dining, tuk-tuk delivery & evening orders",
                "Morning sets, coffee & market bookings",
                "Sunrise Angkor tours & hotel transfers"
        };
        int checked = 0;
        for (int i = 0; i < branches.length; i++) {
            if (branches[i].equals(selectedBranch)) {
                checked = i;
                break;
            }
        }
        BusinessModernDialog.showSingleChoiceSheet(
                requireContext(),
                "Filter by Branch",
                "Choose a Siem Reap branch to narrow customer feedback.",
                branches,
                branchSubs,
                checked,
                which -> {
                    selectedBranch = branches[which];
                    tvFilterByBranch.setText(
                            "All Branches".equals(selectedBranch)
                                    ? getString(R.string.biz_action_filter_branch)
                                    : selectedBranch
                    );
                    applyFilters();
                }
        );
    }

    private void applyFilters() {
        BusinessRepository repo = BusinessRepository.getInstance();
        if (tvPendingReplyVal != null) {
            tvPendingReplyVal.setText(String.valueOf(repo.getPendingReplyCount()));
        }

        List<BusinessReview> filtered = new ArrayList<>();
        for (BusinessReview r : repo.getReviews()) {
            if (activeTab == TAB_RECOMMENDATIONS && r.isComplaint()) {
                continue;
            }
            if (activeTab == TAB_COMPLAINTS && !r.isComplaint()) {
                continue;
            }
            if (!"All Branches".equals(selectedBranch) && !selectedBranch.equals(r.getBranchName())) {
                continue;
            }
            filtered.add(r);
        }
        adapter.submitList(filtered);
    }
}
