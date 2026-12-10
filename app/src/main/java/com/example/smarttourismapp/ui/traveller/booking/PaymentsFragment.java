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
import com.example.smarttourismapp.utils.DateText;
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
            String service = Json.str(booking, "service_name");
            String businessName = Json.str(business, "name");
            // What the money was for leads, then who was paid and how. The payment endpoint sends
            // the raw booking (no service_name today), so this usually falls back to the business.
            // The payment reference stays on the detail screen.
            String title = !service.isEmpty() ? service
                    : !businessName.isEmpty() ? businessName : Json.str(p, "payment_reference");
            String by = join(service.isEmpty() ? "" : businessName, BookingText.method(requireContext(), Json.str(p, "payment_method")));
            out.add(CardItem.of(Json.id(p, "booking_id"), p)
                    .title(title)
                    .subtitle(by)
                    .meta(DateText.instant(requireContext(), Json.str(p, "paid_at", "created_at")))
                    .metaIcon(R.drawable.ic_biz_receipt)
                    .value(Json.money(Json.num(p, "amount"), Json.str(p, "currency")))
                    .badge(BookingText.paymentStatus(requireContext(), status), UiKit.toneFor(status))
                    .noImage()
                    .build());
        }
        return out;
    }

    private static String join(String... parts) {
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p != null && !p.isEmpty()) {
                if (sb.length() > 0) {
                    sb.append(" · ");
                }
                sb.append(p);
            }
        }
        return sb.toString();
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
