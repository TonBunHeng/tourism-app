package com.example.smarttourismapp.ui.traveller.booking;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.ui.traveller.base.BaseListFragment;
import com.example.smarttourismapp.ui.traveller.base.CardItem;
import com.example.smarttourismapp.ui.traveller.base.TravellerNav;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;

/**
 * Every booking that has an entry voucher (the home header's ticket button). A tap opens the
 * voucher with its QR straight away; the full booking stays one tap away under My bookings.
 */
public class TicketsFragment extends BaseListFragment {

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(R.string.cd_my_tickets);
    }

    @Nullable
    @Override
    protected String screenSubtitle() {
        return getString(R.string.bk_tickets_subtitle);
    }

    @NonNull
    @Override
    protected Call<JsonObject> request(int page, @Nullable String filterKey) {
        Map<String, String> q = new HashMap<>();
        q.put("page", String.valueOf(page));
        q.put("per_page", "20");
        q.put("tickets", "1");
        return ApiClient.getTravelApi().getBookings(q);
    }

    @NonNull
    @Override
    protected List<CardItem> parse(@NonNull JsonObject body) {
        List<CardItem> out = new ArrayList<>();
        for (JsonObject b : Json.list(JsonCall.data(body), "bookings", "data")) {
            // The server already filters; this keeps a voucher-less booking out if it ever doesn't.
            if (BookingText.voucherReady(b)) {
                out.add(BookingsFragment.card(requireContext(), b));
            }
        }
        return out;
    }

    @Override
    protected int emptyIcon() {
        return R.drawable.ic_ticket;
    }

    @NonNull
    @Override
    protected String emptyMessage() {
        return getString(R.string.bk_tickets_empty);
    }

    @Nullable
    @Override
    protected String emptyActionLabel() {
        return getString(R.string.bk_tickets_all_bookings);
    }

    @Override
    protected void onEmptyAction() {
        TravellerNav.push(this, new BookingsFragment());
    }

    @Override
    protected void onItemClick(@NonNull CardItem item) {
        TravellerNav.push(this, VoucherFragment.newInstance(item.id));
    }
}
