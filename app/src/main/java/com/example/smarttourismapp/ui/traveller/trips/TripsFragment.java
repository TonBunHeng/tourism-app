package com.example.smarttourismapp.ui.traveller.trips;

import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.ui.traveller.base.BaseListFragment;
import com.example.smarttourismapp.ui.traveller.base.CardItem;
import com.example.smarttourismapp.ui.traveller.base.TravellerNav;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;

/** Trip planner list (web: /trips). */
public class TripsFragment extends BaseListFragment {

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(R.string.tp_list_title);
    }

    @Nullable
    @Override
    protected String screenSubtitle() {
        return getString(R.string.tp_list_subtitle);
    }

    @Override
    protected void configureHeaderAction(@NonNull TextView action) {
        action.setText(getString(R.string.ix_new_trip));
        android.graphics.drawable.Drawable plus = androidx.core.content.ContextCompat.getDrawable(requireContext(), R.drawable.ic_add);
        if (plus != null) {
            int size = Math.round(16 * getResources().getDisplayMetrics().density);
            plus = plus.mutate();
            plus.setBounds(0, 0, size, size);
            plus.setTint(action.getCurrentTextColor());
            action.setCompoundDrawablesRelative(plus, null, null, null);
            action.setCompoundDrawablePadding(Math.round(4 * getResources().getDisplayMetrics().density));
        }
        action.setVisibility(View.VISIBLE);
        action.setOnClickListener(v -> TravellerNav.pushSignedIn(this, TripFormFragment.create()));
    }

    /** Trips as the bottom-bar tab (no back arrow). */
    @NonNull
    public static TripsFragment asTab() {
        TripsFragment f = new TripsFragment();
        android.os.Bundle args = new android.os.Bundle();
        args.putBoolean(ARG_AS_TAB, true);
        f.setArguments(args);
        return f;
    }

    @Override
    public void onResume() {
        super.onResume();
        // Signing in (or out) elsewhere must be reflected when the tab is shown again.
        boolean signedIn = getContext() != null
                && com.example.smarttourismapp.data.local.preferences.SessionManager.getInstance(requireContext()).isLoggedIn();
        if (lastSignedIn != null && lastSignedIn != signedIn) {
            reload();
        }
        lastSignedIn = signedIn;
    }

    @Nullable
    private Boolean lastSignedIn;

    @Nullable
    @Override
    protected List<String[]> filters() {
        return Arrays.asList(
                new String[]{"", getString(R.string.parity_filter_all)},
                new String[]{"planning", getString(R.string.tp_status_planning)},
                new String[]{"confirmed", getString(R.string.tp_status_confirmed)},
                new String[]{"completed", getString(R.string.tp_status_completed)});
    }

    @NonNull
    @Override
    protected Call<JsonObject> request(int page, @Nullable String filterKey) {
        Map<String, String> q = new HashMap<>();
        q.put("page", String.valueOf(page));
        if (filterKey != null && !filterKey.isEmpty()) {
            q.put("status", filterKey);
        }
        return ApiClient.getTravelApi().getTrips(q);
    }

    @NonNull
    @Override
    protected List<CardItem> parse(@NonNull JsonObject body) {
        List<CardItem> out = new ArrayList<>();
        for (JsonObject t : Json.list(body, "data", "trips")) {
            String status = Json.str(t, "status");
            out.add(CardItem.of(Json.id(t), t)
                    .title(Json.str(t, "title"))
                    .subtitle(TripUi.dateRange(requireContext(), t))
                    .meta(TripUi.summary(requireContext(), t))
                    .value(Json.num(t, "budget") > 0 ? Json.money(Json.num(t, "budget"), Json.str(t, "currency")) : "")
                    .badge(TripUi.statusLabel(requireContext(), status), UiKit.toneFor(status))
                    .image(Json.str(t, "cover_image"))
                    .build());
        }
        return out;
    }

    @NonNull
    @Override
    protected String emptyMessage() {
        String filter = currentFilterKey();
        return getString(filter == null || filter.isEmpty()
                ? R.string.tp_list_empty : R.string.ix_trips_empty_filtered);
    }

    @Override
    protected int emptyIcon() {
        return R.drawable.ic_profile_map;
    }

    @Nullable
    @Override
    protected String emptyActionLabel() {
        return getString(R.string.ix_new_trip);
    }

    @Override
    protected void onEmptyAction() {
        TravellerNav.pushSignedIn(this, TripFormFragment.create());
    }

    @Override
    protected void onItemClick(@NonNull CardItem item) {
        TravellerNav.push(this, TripDetailFragment.newInstance(item.id));
    }
}
