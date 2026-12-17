package com.example.smarttourismapp.ui.business.owner;

import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.ui.traveller.base.BaseListFragment;
import com.example.smarttourismapp.ui.traveller.base.CardItem;
import com.example.smarttourismapp.ui.traveller.base.Pickers;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import retrofit2.Call;

/**
 * Bookings across the owner's businesses ({@code GET /business/bookings}), or one business when
 * opened from its detail screen. Status chips, text search and paging.
 */
public class OwnerBookingsFragment extends BaseListFragment {

    /** Optional starting search text, e.g. from the owner Home search bar. */
    public static final String ARG_SEARCH = "search";

    private String search = "";
    private boolean searchSeeded;
    private TextView headerAction;

    /** Bookings across all businesses, pre-filtered by {@code query}. */
    @NonNull
    public static OwnerBookingsFragment withSearch(@Nullable String query) {
        OwnerBookingsFragment f = new OwnerBookingsFragment();
        android.os.Bundle args = new android.os.Bundle();
        args.putString(ARG_SEARCH, query == null ? "" : query.trim());
        f.setArguments(args);
        return f;
    }

    private void seedSearch() {
        if (searchSeeded) {
            return;
        }
        searchSeeded = true;
        android.os.Bundle args = getArguments();
        if (args != null) {
            search = args.getString(ARG_SEARCH, "");
        }
    }

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(R.string.owner_bookings);
    }

    @Nullable
    @Override
    protected String screenSubtitle() {
        String name = OwnerUi.businessName(this);
        return name.isEmpty() ? getString(R.string.owner_all_businesses) : name;
    }

    @Nullable
    @Override
    protected List<String[]> filters() {
        return Arrays.asList(
                new String[]{"", getString(R.string.parity_filter_all)},
                new String[]{"pending", getString(R.string.owner_status_pending)},
                new String[]{"confirmed", getString(R.string.owner_status_confirmed)},
                new String[]{"in_progress", getString(R.string.owner_status_in_progress)},
                new String[]{"completed", getString(R.string.owner_status_completed)},
                new String[]{"refund_pending", getString(R.string.owner_status_refund_pending)},
                new String[]{"cancelled", getString(R.string.owner_status_cancelled)},
                new String[]{"rejected", getString(R.string.owner_status_rejected)});
    }

    @NonNull
    @Override
    protected Call<JsonObject> request(int page, @Nullable String filterKey) {
        seedSearch();
        long businessId = OwnerUi.businessId(this);
        Map<String, String> q = OwnerUi.query(
                "page", String.valueOf(page),
                "per_page", "15",
                "status", filterKey,
                "search", search,
                "sort", "latest",
                "business_id", businessId > 0 ? String.valueOf(businessId) : null);
        return OwnerUi.api().bookings(q);
    }

    @NonNull
    @Override
    protected List<CardItem> parse(@NonNull JsonObject body) {
        List<CardItem> items = new ArrayList<>();
        for (JsonObject b : Json.list(JsonCall.data(body), "bookings")) {
            items.add(OwnerCards.booking(requireContext(), b));
        }
        return items;
    }

    @Override
    protected void configureHeaderAction(@NonNull TextView action) {
        seedSearch();
        headerAction = action;
        updateSearchLabel();
        action.setVisibility(View.VISIBLE);
        action.setOnClickListener(v -> Pickers.promptText(requireContext(), getString(R.string.owner_search_bookings),
                getString(R.string.owner_search_bookings_hint), getString(R.string.owner_search), search, false, false,
                getString(R.string.owner_search), text -> {
                    search = text;
                    updateSearchLabel();
                    reload();
                }));
    }

    private void updateSearchLabel() {
        if (headerAction != null) {
            headerAction.setText(search.isEmpty() ? getString(R.string.owner_search) : getString(R.string.owner_search_active, search));
        }
    }

    @NonNull
    @Override
    protected String emptyMessage() {
        seedSearch();
        return getString(search.isEmpty() ? R.string.owner_no_bookings : R.string.owner_no_bookings_search);
    }

    @Override
    protected int emptyIcon() {
        return R.drawable.ic_ticket;
    }

    @Override
    protected void onItemClick(@NonNull CardItem item) {
        OwnerUi.open(this, OwnerUi.withId(new OwnerBookingDetailFragment(), item.id), "OWNER_BOOKING");
    }
}
