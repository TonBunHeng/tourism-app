package com.example.smarttourismapp.ui.business.owner;

import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.ui.traveller.base.BaseListFragment;
import com.example.smarttourismapp.ui.traveller.base.CardItem;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import retrofit2.Call;

/** "My Businesses": {@code GET /business/businesses} with status filters and paging. */
public class OwnerBusinessesFragment extends BaseListFragment {

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(R.string.owner_my_businesses);
    }

    @Nullable
    @Override
    protected List<String[]> filters() {
        return Arrays.asList(
                new String[]{"", getString(R.string.parity_filter_all)},
                new String[]{"status:active", getString(R.string.owner_active)},
                new String[]{"status:inactive", getString(R.string.owner_inactive)},
                new String[]{"verification_status:pending", getString(R.string.owner_verification_pending)},
                new String[]{"verification_status:approved", getString(R.string.owner_verification_approved)},
                new String[]{"verification_status:rejected", getString(R.string.owner_verification_rejected)});
    }

    @NonNull
    @Override
    protected Call<JsonObject> request(int page, @Nullable String filterKey) {
        Map<String, String> q = OwnerUi.query("page", String.valueOf(page), "per_page", "15");
        if (filterKey != null && filterKey.contains(":")) {
            String[] kv = filterKey.split(":", 2);
            q.put(kv[0], kv[1]);
        }
        return OwnerUi.api().businesses(q);
    }

    @NonNull
    @Override
    protected List<CardItem> parse(@NonNull JsonObject body) {
        List<CardItem> items = new ArrayList<>();
        for (JsonObject b : Json.list(JsonCall.data(body), "businesses")) {
            items.add(OwnerCards.business(requireContext(), b));
        }
        return items;
    }

    @Override
    protected void onItemClick(@NonNull CardItem item) {
        OwnerUi.open(this, OwnerUi.withBusiness(new OwnerBusinessDetailFragment(), item.id, item.title), "OWNER_BUSINESS");
    }

    @Override
    protected void configureHeaderAction(@NonNull TextView action) {
        action.setText(R.string.owner_new);
        action.setVisibility(View.VISIBLE);
        action.setOnClickListener(v -> OwnerUi.open(this, new OwnerBusinessFormFragment(), "OWNER_BUSINESS_FORM"));
    }

    @NonNull
    @Override
    protected String emptyMessage() {
        return getString(R.string.owner_no_businesses);
    }

    @Nullable
    @Override
    protected String emptyActionLabel() {
        return getString(R.string.owner_create_business);
    }

    @Override
    protected void onEmptyAction() {
        OwnerUi.open(this, new OwnerBusinessFormFragment(), "OWNER_BUSINESS_FORM");
    }

    @Override
    protected int emptyIcon() {
        return R.drawable.ic_biz_store;
    }
}
