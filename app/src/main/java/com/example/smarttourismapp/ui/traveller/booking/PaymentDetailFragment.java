package com.example.smarttourismapp.ui.traveller.booking;

import android.content.Context;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.traveller.base.JsonDetailFragment;
import com.example.smarttourismapp.ui.traveller.base.TravellerNav;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonObject;

import retrofit2.Call;

/**
 * One ABA PayWay payment ({@code GET travel/payments/{id}}): amount, method, status and the
 * booking it settles. An unpaid payment can be re-checked with the bank
 * ({@code GET payments/{id}/status}) or continued in checkout. No card data is shown or kept.
 */
public class PaymentDetailFragment extends JsonDetailFragment {

    private static final String PAID = "paid";

    @NonNull
    public static PaymentDetailFragment newInstance(long paymentId) {
        PaymentDetailFragment f = new PaymentDetailFragment();
        f.setArguments(idArgs(paymentId));
        return f;
    }

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(R.string.ix_payment_title);
    }

    @NonNull
    @Override
    protected Call<JsonObject> request() {
        return ApiClient.getTravelApi().getPayment(argId());
    }

    @Override
    protected void render(@NonNull JsonObject data) {
        Context c = requireContext();
        JsonObject payment = Json.obj(data, "payment");
        JsonObject booking = Json.obj(data, "booking");
        String status = Json.str(payment, "status");
        boolean paid = Json.bool(data, "is_paid") || PAID.equalsIgnoreCase(status);
        String currency = Json.str(payment, "currency");
        setHeaderSubtitle(Json.str(payment, "payment_reference"));

        LinearLayout card = UiKit.card(c);
        LinearLayout pills = UiKit.pillRow(c);
        UiKit.addPill(pills, Json.humanize(status), UiKit.toneFor(status));
        card.addView(pills);
        card.addView(UiKit.title(c, Json.money(Json.num(payment, "amount"), currency)));
        UiKit.addInfo(card, getString(R.string.ix_payment_reference), Json.str(payment, "payment_reference"));
        UiKit.addInfo(card, getString(R.string.ix_payment_method), methodLabel(Json.str(payment, "payment_method")));
        UiKit.addInfo(card, getString(R.string.ix_payment_created), Json.date(Json.str(payment, "created_at")));
        UiKit.addInfo(card, getString(R.string.ix_payment_paid_at), Json.date(Json.str(payment, "paid_at")));
        if (!paid) {
            UiKit.addInfo(card, getString(R.string.ix_payment_expires), Json.str(payment, "expired_at"));
        }
        content.addView(card);

        long bookingId = Json.id(booking);
        if (bookingId > 0) {
            LinearLayout b = UiKit.card(c);
            b.addView(UiKit.sectionTitle(c, getString(R.string.ix_payment_booking)));
            UiKit.addInfo(b, getString(R.string.ix_payment_reference), Json.str(booking, "booking_reference"));
            UiKit.addInfo(b, getString(R.string.ix_payment_booking_status), Json.humanize(Json.str(booking, "status")));
            UiKit.addInfo(b, getString(R.string.ix_payment_booking_payment), Json.humanize(Json.str(booking, "payment_status")));
            com.google.android.material.button.MaterialButton open = UiKit.button(c, getString(R.string.ix_payment_view_booking), false);
            open.setOnClickListener(v -> TravellerNav.push(this, BookingDetailFragment.newInstance(bookingId)));
            b.addView(open);
            content.addView(b);
        }

        if (paid) {
            setPrimary(null, null);
            setSecondary(null, null);
            return;
        }
        setPrimary(getString(R.string.ix_payment_check), v -> checkStatus());
        setSecondary(bookingId > 0 ? getString(R.string.ix_payment_continue) : null,
                bookingId > 0 ? v -> TravellerNav.push(this, CheckoutFragment.newInstance(bookingId)) : null);
    }

    private String methodLabel(String method) {
        if ("abapay_khqr".equalsIgnoreCase(method) || "khqr".equalsIgnoreCase(method)) {
            return getString(R.string.pay_method_khqr);
        }
        if ("cards".equalsIgnoreCase(method) || "card".equalsIgnoreCase(method)) {
            return getString(R.string.pay_method_card);
        }
        return Json.humanize(method);
    }

    /** Asks the bank for the latest state, then reloads the page. */
    private void checkStatus() {
        setBusy(true);
        JsonCall.enqueue(this, ApiClient.getTravelApi().getPaymentStatus(argId()), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                setBusy(false);
                ActionMessage.showInfo(PaymentDetailFragment.this, JsonCall.message(body, getString(R.string.ix_payment_checked)));
                load();
            }

            @Override
            public void onError(@NonNull String message) {
                setBusy(false);
                ActionMessage.showError(PaymentDetailFragment.this, message);
            }
        });
    }
}
