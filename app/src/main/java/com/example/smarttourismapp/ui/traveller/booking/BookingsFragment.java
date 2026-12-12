package com.example.smarttourismapp.ui.traveller.booking;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.ui.traveller.base.BaseListFragment;
import com.example.smarttourismapp.ui.traveller.base.CardItem;
import com.example.smarttourismapp.ui.traveller.base.TravellerNav;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.DateText;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;

/** The traveller's bookings with status filters (web: /bookings). */
public class BookingsFragment extends BaseListFragment {

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(R.string.bk_list_title);
    }

    @Nullable
    @Override
    protected String screenSubtitle() {
        return getString(R.string.bk_list_subtitle);
    }

    @Nullable
    @Override
    protected List<String[]> filters() {
        return Arrays.asList(
                new String[]{"all", getString(R.string.parity_filter_all)},
                new String[]{"pending", getString(R.string.bk_status_pending)},
                new String[]{"confirmed", getString(R.string.bk_status_confirmed)},
                new String[]{"completed", getString(R.string.bk_status_completed)},
                new String[]{"cancelled", getString(R.string.bk_status_cancelled)}
        );
    }

    @NonNull
    @Override
    protected Call<JsonObject> request(int page, @Nullable String filterKey) {
        Map<String, String> q = new HashMap<>();
        q.put("page", String.valueOf(page));
        q.put("per_page", "15");
        if (filterKey != null && !"all".equals(filterKey)) {
            q.put("status", filterKey);
        }
        return ApiClient.getTravelApi().getBookings(q);
    }

    @NonNull
    @Override
    protected List<CardItem> parse(@NonNull JsonObject body) {
        List<CardItem> out = new ArrayList<>();
        for (JsonObject b : Json.list(JsonCall.data(body), "bookings", "data")) {
            out.add(card(requireContext(), b));
        }
        return out;
    }

    /** One booking as a list card; shared with {@link TicketsFragment}. */
    @NonNull
    static CardItem card(@NonNull Context c, @NonNull JsonObject b) {
        JsonObject business = Json.obj(b, "business");
        String status = Json.str(b, "status");
        String service = Json.str(b, "service_name");
        String businessName = Json.str(business, "name");
        // What was booked leads; who provides it sits underneath. The reference is on the detail.
        boolean hasService = !service.isEmpty();
        return CardItem.of(Json.id(b), b)
                .title(hasService ? service : businessName)
                .subtitle(hasService ? businessName : "")
                .meta(DateText.dayAndTime(c, Json.str(b, "check_in_date", "booking_date"), Json.str(b, "booking_time")))
                .metaIcon(R.drawable.ic_calendar)
                .value(Json.money(Json.num(b, "total_price", "total_amount"), Json.str(b, "currency")))
                .badge(BookingText.status(c, status), UiKit.toneFor(status))
                .image(Json.str(business, "cover_image_url"))
                .build();
    }

    @NonNull
    @Override
    protected String emptyMessage() {
        return getString(R.string.bk_list_empty);
    }

    @Override
    protected void onItemClick(@NonNull CardItem item) {
        TravellerNav.push(this, BookingDetailFragment.newInstance(item.id));
    }
}
