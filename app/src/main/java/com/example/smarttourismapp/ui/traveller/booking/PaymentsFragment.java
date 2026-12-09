package com.example.smarttourismapp.ui.traveller.booking;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.ui.traveller.base.BaseListFragment;
import com.example.smarttourismapp.ui.traveller.base.CardItem;
import com.example.smarttourismapp.ui.traveller.base.TravellerNav;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;

/** Payment history (web: PaymentHistory). Tapping a payment opens its booking. */
public class PaymentsFragment extends BaseListFragment {

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(R.string.pay_history_title);
    }

    @Nullable
    @Override
    protected String screenSubtitle() {
        return getString(R.string.pay_history_subtitle);
    }

    @NonNull
    @Override
    protected Call<JsonObject> request(int page, @Nullable String filterKey) {
        Map<String, String> q = new HashMap<>();
        q.put("page", String.valueOf(page));
        return ApiClient.getTravelApi().getPayments(q);
    }

    @NonNull
    @Override
    protected List<CardItem> parse(@NonNull JsonObject body) {
        List<CardItem> out = new ArrayList<>();
        for (JsonObject p : Json.list(JsonCall.data(body), "payments", "data")) {
            JsonObject booking = Json.obj(p, "booking");
            JsonObject business = Json.obj(booking, "business");
            String status = Json.str(p, "status");
            String when = Json.date(Json.str(p, "paid_at", "created_at"));
            out.add(CardItem.of(Json.id(p, "booking_id"), p)
                    .title(Json.str(business, "name").isEmpty() ? Json.str(p, "payment_reference") : Json.str(business, "name"))
                    .subtitle(Json.str(p, "payment_reference"))
                    .meta(Json.humanize(Json.str(p, "payment_method")) + (when.isEmpty() ? "" : " • " + when))
                    .value(Json.money(Json.num(p, "amount"), Json.str(p, "currency")))
                    .badge(Json.humanize(status), UiKit.toneFor(status))
                    .noImage()
                    .build());
        }
        return out;
    }

    @NonNull
    @Override
    protected String emptyMessage() {
        return getString(R.string.pay_history_empty);
    }

    @Override
    protected void onItemClick(@NonNull CardItem item) {
        long paymentId = Json.id(item.source);
        if (paymentId > 0) {
            TravellerNav.push(this, PaymentDetailFragment.newInstance(paymentId));
        } else if (item.id > 0) {
            TravellerNav.push(this, BookingDetailFragment.newInstance(item.id));
        }
    }
}
