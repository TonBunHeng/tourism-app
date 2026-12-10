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
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.repository.BusinessRepository;
import com.example.smarttourismapp.model.BusinessReview;
import com.example.smarttourismapp.ui.adapters.BusinessReviewAdapter;
import com.example.smarttourismapp.utils.KeyboardUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class BusinessReviewSearchFragment extends Fragment {

    private static final int FILTER_ALL = 0;
    private static final int FILTER_COMPLAINTS = 1;
    private static final int FILTER_RECOMMENDED = 2;
    private static final int FILTER_PUB_STREET = 3;
    private static final int FILTER_OLD_MARKET = 4;
    private static final int FILTER_WAT_BO = 5;

    private BusinessReviewAdapter adapter;
    private EditText etSearch;
    private ImageButton btnClearSearch;
    private TextView tvResultCount;
    private RecyclerView rvResults;
    private View layoutEmpty;

    private TextView chipAll;
    private TextView chipComplaints;
    private TextView chipRecommended;
    private TextView chipPubStreet;
    private TextView chipOldMarket;
    private TextView chipWatBo;

    private int activeFilter = FILTER_ALL;
    private String searchQuery = "";

    public BusinessReviewSearchFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_business_review_search, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        View btnBack = view.findViewById(R.id.btnSearchBack);
        etSearch = view.findViewById(R.id.etReviewSearch);
        btnClearSearch = view.findViewById(R.id.btnClearReviewSearch);
        tvResultCount = view.findViewById(R.id.tvSearchResultCount);
        rvResults = view.findViewById(R.id.rvSearchReviews);
        layoutEmpty = view.findViewById(R.id.layoutSearchEmpty);
        View btnReset = view.findViewById(R.id.btnResetReviewSearch);

        chipAll = view.findViewById(R.id.chipSearchAll);
        chipComplaints = view.findViewById(R.id.chipSearchComplaints);
        chipRecommended = view.findViewById(R.id.chipSearchRecommended);
        chipPubStreet = view.findViewById(R.id.chipSearchPubStreet);
        chipOldMarket = view.findViewById(R.id.chipSearchOldMarket);
        chipWatBo = view.findViewById(R.id.chipSearchWatBo);

        adapter = new BusinessReviewAdapter(review ->
                BusinessModernDialog.showReviewDetailSheet(requireContext(), review, this::applyFilters)
        );
        rvResults.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvResults.setAdapter(adapter);

        btnBack.setOnClickListener(v -> {
            KeyboardUtils.hideKeyboard(etSearch);
            requireActivity().getSupportFragmentManager().popBackStack();
        });

        btnClearSearch.setOnClickListener(v -> etSearch.setText(""));
        btnReset.setOnClickListener(v -> {
            activeFilter = FILTER_ALL;
            updateChipStyles();
            etSearch.setText("");
            applyFilters();
        });

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s != null ? s.toString().trim().toLowerCase(Locale.ROOT) : "";
                btnClearSearch.setVisibility(searchQuery.isEmpty() ? View.GONE : View.VISIBLE);
                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                KeyboardUtils.hideKeyboard(etSearch);
                etSearch.clearFocus();
                return true;
            }
            return false;
        });

        chipAll.setOnClickListener(v -> selectFilter(FILTER_ALL));
        chipComplaints.setOnClickListener(v -> selectFilter(FILTER_COMPLAINTS));
        chipRecommended.setOnClickListener(v -> selectFilter(FILTER_RECOMMENDED));
        chipPubStreet.setOnClickListener(v -> selectFilter(FILTER_PUB_STREET));
        chipOldMarket.setOnClickListener(v -> selectFilter(FILTER_OLD_MARKET));
        chipWatBo.setOnClickListener(v -> selectFilter(FILTER_WAT_BO));

        applyFilters();
        etSearch.requestFocus();
    }

    private void selectFilter(int filter) {
        activeFilter = filter;
        updateChipStyles();
        applyFilters();
    }

    private void updateChipStyles() {
        styleChip(chipAll, activeFilter == FILTER_ALL);
        styleChip(chipComplaints, activeFilter == FILTER_COMPLAINTS);
        styleChip(chipRecommended, activeFilter == FILTER_RECOMMENDED);
        styleChip(chipPubStreet, activeFilter == FILTER_PUB_STREET);
        styleChip(chipOldMarket, activeFilter == FILTER_OLD_MARKET);
        styleChip(chipWatBo, activeFilter == FILTER_WAT_BO);
    }

    private void styleChip(TextView chip, boolean selected) {
        chip.setBackgroundResource(
                selected ? R.drawable.bg_biz_chip_dark_selected : R.drawable.bg_biz_chip_unselected
        );
        chip.setTextColor(selected
                ? 0xFFFFFFFF
                : ContextCompat.getColor(requireContext(), R.color.app_text_secondary));
    }

    private void applyFilters() {
        List<BusinessReview> source = BusinessRepository.getInstance().getReviews();
        List<BusinessReview> filtered = new ArrayList<>();

        for (BusinessReview r : source) {
            if (activeFilter == FILTER_COMPLAINTS && !r.isComplaint()) {
                continue;
            }
            if (activeFilter == FILTER_RECOMMENDED && r.isComplaint()) {
                continue;
            }
            if (activeFilter == FILTER_PUB_STREET && !"Pub Street Branch".equals(r.getBranchName())) {
                continue;
            }
            if (activeFilter == FILTER_OLD_MARKET && !"Old Market Branch".equals(r.getBranchName())) {
                continue;
            }
            if (activeFilter == FILTER_WAT_BO && !"Wat Bo Branch".equals(r.getBranchName())) {
                continue;
            }
            if (!searchQuery.isEmpty()) {
                boolean matchAuthor = r.getAuthorName().toLowerCase(Locale.ROOT).contains(searchQuery);
                boolean matchQuote = r.getQuote().toLowerCase(Locale.ROOT).contains(searchQuery);
                boolean matchBranch = r.getBranchName().toLowerCase(Locale.ROOT).contains(searchQuery);
                boolean matchCategory = r.getIssueCategory().toLowerCase(Locale.ROOT).contains(searchQuery);
                if (!matchAuthor && !matchQuote && !matchBranch && !matchCategory) {
                    continue;
                }
            }
            filtered.add(r);
        }

        adapter.submitList(filtered);

        int count = filtered.size();
        if (searchQuery.isEmpty() && activeFilter == FILTER_ALL) {
            tvResultCount.setText(getResources().getQuantityString(
                    R.plurals.biz_review_search_showing_all, count, count));
        } else {
            tvResultCount.setText(getResources().getQuantityString(
                    R.plurals.biz_review_search_matching, count, count));
        }

        boolean isEmpty = filtered.isEmpty();
        rvResults.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        layoutEmpty.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
    }
}
