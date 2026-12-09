package com.example.smarttourismapp.ui.traveller.booking;

import android.content.Context;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.traveller.base.BaseDetailFragment;
import com.example.smarttourismapp.ui.traveller.base.Pickers;
import com.example.smarttourismapp.ui.traveller.base.TravellerNav;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.Json;
import com.google.android.material.button.MaterialButton;
import com.google.gson.JsonObject;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * One booking: details, entry voucher QR, payments and refunds, with Pay now, Cancel and
 * Request refund actions (web: Bookings page + BookingVoucherModal + RefundRequestModal).
 */
public class BookingDetailFragment extends BaseDetailFragment {

    private static final String ARG_ID = "booking_id";
    private static final List<String> FINAL_STATUSES =
            Arrays.asList("cancelled", "completed", "refunded", "rejected", "expired");

    private long bookingId;
    private boolean working;

    @NonNull
    public static BookingDetailFragment newInstance(long bookingId) {
        Bundle args = new Bundle();
        args.putLong(ARG_ID, bookingId);
        BookingDetailFragment f = new BookingDetailFragment();
        f.setArguments(args);
        return f;
    }

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(R.string.bk_detail_title);
    }

    @Override
    protected void load() {
        bookingId = getArguments() != null ? getArguments().getLong(ARG_ID) : 0;
        showLoading(true);
        JsonCall.enqueue(this, ApiClient.getTravelApi().getBooking(bookingId), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                showLoading(false);
                render(JsonCall.dataObject(body));
            }

            @Override
            public void onError(@NonNull String message) {
                showLoading(false);
                showMessage(message);
            }
        });
    }

    private void render(@Nullable JsonObject b) {
        content.removeAllViews();
        if (b == null) {
            showMessage(getString(R.string.parity_error_generic));
            return;
        }
        Context c = requireContext();
        String status = Json.str(b, "status").toLowerCase(Locale.US);
        String paymentStatus = Json.str(b, "payment_status").toLowerCase(Locale.US);
        String currency = Json.str(b, "currency");
        JsonObject business = Json.obj(b, "business");
        setHeaderSubtitle(Json.str(b, "booking_reference"));

        String cover = Json.str(business, "cover_image_url");
        if (!cover.isEmpty()) {
            content.addView(UiKit.heroImage(c, cover, 160));
        }

        LinearLayout main = UiKit.card(c);
        main.addView(UiKit.title(c, Json.str(business, "name").isEmpty() ? Json.str(b, "service_name") : Json.str(business, "name")));
        LinearLayout pills = UiKit.pillRow(c);
        UiKit.addPill(pills, Json.humanize(status), UiKit.toneFor(status));
        UiKit.addPill(pills, getString(R.string.bk_payment_prefix, Json.humanize(paymentStatus)), UiKit.toneFor(paymentStatus));
        main.addView(pills);
        UiKit.addInfo(main, getString(R.string.bk_reference), Json.str(b, "booking_reference"));
        UiKit.addInfo(main, getString(R.string.bk_type), Json.humanize(Json.str(b, "booking_type")));
        UiKit.addInfo(main, getString(R.string.bk_service), Json.str(b, "service_name"));
        if (Json.has(b, "check_in_date")) {
            UiKit.addInfo(main, getString(R.string.bk_check_in), Json.date(Json.str(b, "check_in_date")));
            UiKit.addInfo(main, getString(R.string.bk_check_out), Json.date(Json.str(b, "check_out_date")));
        } else {
            UiKit.addInfo(main, getString(R.string.bk_date), Json.date(Json.str(b, "booking_date")));
        }
        String time = Json.str(b, "booking_time");
        UiKit.addInfo(main, getString(R.string.bk_time), time.length() >= 5 ? time.substring(0, 5) : time);
        UiKit.addInfo(main, getString(R.string.bk_guests), String.valueOf(Math.max(1, Json.integer(b, "number_of_guests", "guests_count"))));
        UiKit.addInfo(main, getString(R.string.bk_pickup), Json.str(b, "pickup_location"));
        UiKit.addInfo(main, getString(R.string.bk_dropoff), Json.str(b, "dropoff_location"));
        UiKit.addInfo(main, getString(R.string.bk_contact), Json.str(b, "customer_name"));
        UiKit.addInfo(main, getString(R.string.common_label_phone), Json.str(b, "customer_phone"));
        String notes = Json.str(b, "special_requests");
        if (!notes.isEmpty()) {
            main.addView(UiKit.divider(c));
            main.addView(UiKit.caption(c, getString(R.string.bk_notes)));
            main.addView(UiKit.body(c, notes));
        }
        String reason = Json.str(b, "cancellation_reason", "rejection_reason");
        if (!reason.isEmpty()) {
            main.addView(UiKit.divider(c));
            main.addView(UiKit.caption(c, getString(R.string.bk_reason)));
            main.addView(UiKit.body(c, reason));
        }
        content.addView(main);

        LinearLayout money = UiKit.card(c);
        money.addView(UiKit.sectionTitle(c, getString(R.string.bk_section_payment)));
        double total = Json.num(b, "total_price", "total_amount");
        double paidAmount = Json.num(b, "paid_amount");
        double remaining = Json.num(b, "remaining_balance");
        UiKit.addInfo(money, getString(R.string.bk_total), Json.money(total, currency));
        if (paidAmount > 0) {
            UiKit.addInfo(money, getString(R.string.bk_paid), Json.money(paidAmount, currency));
        }
        if (remaining > 0) {
            UiKit.addInfo(money, getString(R.string.bk_remaining), Json.money(remaining, currency));
        }
        for (JsonObject p : Json.list(b, "payments")) {
            money.addView(UiKit.divider(c));
            money.addView(UiKit.infoRow(c, Json.str(p, "payment_reference"),
                    Json.money(Json.num(p, "amount"), Json.str(p, "currency"))));
            money.addView(UiKit.caption(c, Json.humanize(Json.str(p, "payment_method")) + " • "
                    + Json.humanize(Json.str(p, "status"))
                    + (Json.str(p, "paid_at").isEmpty() ? "" : " • " + Json.date(Json.str(p, "paid_at")))));
        }
        for (JsonObject r : Json.list(b, "refunds")) {
            money.addView(UiKit.divider(c));
            money.addView(UiKit.infoRow(c, getString(R.string.bk_refund_row, Json.str(r, "refund_reference")),
                    Json.money(Json.num(r, "net_refund_amount", "amount"), currency)));
            money.addView(UiKit.caption(c, Json.humanize(Json.str(r, "status"))));
        }
        content.addView(money);

        String token = Json.str(b, "qr_code_token");
        boolean voucherReady = !token.isEmpty()
                && ("confirmed".equals(status) || "in_progress".equals(status) || "paid".equals(paymentStatus));
        if (voucherReady) {
            LinearLayout voucher = voucherCard(c, token);
            MaterialButton full = UiKit.button(c, getString(R.string.ix_voucher_open), false);
            full.setOnClickListener(v -> TravellerNav.push(this, VoucherFragment.newInstance(bookingId)));
            voucher.addView(full);
            content.addView(voucher);
        }

        boolean isFinal = FINAL_STATUSES.contains(status);
        boolean canPay = !isFinal && !"refund_pending".equals(status) && !"paid".equals(paymentStatus) && total > 0;
        boolean canCancel = !isFinal && !"refund_pending".equals(status);
        boolean canRefund = paidAmount > 0 && !"refund_pending".equals(status) && !"refunded".equals(status);

        setPrimary(canPay ? getString(R.string.bk_pay_now) : null,
                canPay ? v -> TravellerNav.push(this, CheckoutFragment.newInstance(bookingId)) : null);
        if (canCancel) {
            MaterialButton cancel = UiKit.dangerButton(c, getString(R.string.bk_cancel_booking));
            cancel.setOnClickListener(v -> askCancel());
            content.addView(cancel);
        }
        if (canRefund) {
            MaterialButton refund = UiKit.button(c, getString(R.string.bk_request_refund), false);
            refund.setOnClickListener(v -> askRefund(Json.num(b, "refundable_amount"), currency));
            content.addView(refund);
        }
    }

    private LinearLayout voucherCard(Context c, String token) {
        LinearLayout card = UiKit.card(c);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView title = UiKit.sectionTitle(c, getString(R.string.bk_voucher_title));
        title.setGravity(Gravity.CENTER);
        card.addView(title);
        int size = UiKit.dp(c, 200);
        Bitmap bmp = UiKit.qrBitmap(token, size);
        if (bmp != null) {
            ImageView qr = new ImageView(c);
            qr.setImageBitmap(bmp);
            qr.setBackgroundColor(0xFFFFFFFF);
            int pad = UiKit.dp(c, 8);
            qr.setPadding(pad, pad, pad, pad);
            qr.setContentDescription(getString(R.string.bk_voucher_cd));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            lp.gravity = Gravity.CENTER_HORIZONTAL;
            qr.setLayoutParams(lp);
            card.addView(qr);
        }
        TextView hint = UiKit.body(c, getString(R.string.bk_voucher_hint));
        hint.setGravity(Gravity.CENTER);
        card.addView(hint);
        return card;
    }

    private void askCancel() {
        Pickers.promptText(requireContext(), getString(R.string.bk_cancel_title), getString(R.string.bk_cancel_message),
                getString(R.string.bk_cancel_hint), null, true, false, getString(R.string.bk_cancel_confirm), reason -> {
                    JsonObject body = new JsonObject();
                    body.addProperty("cancellation_reason", reason.isEmpty() ? "Cancelled by traveler" : reason);
                    runAction(ApiClient.getTravelApi().cancelBooking(bookingId, body), getString(R.string.bk_cancelled_message));
                });
    }

    private void askRefund(double refundable, String currency) {
        String message = refundable > 0
                ? getString(R.string.bk_refund_message_amount, Json.money(refundable, currency))
                : getString(R.string.bk_refund_message);
        Pickers.promptText(requireContext(), getString(R.string.bk_refund_title), message,
                getString(R.string.bk_refund_hint), null, true, true, getString(R.string.bk_refund_confirm), reason -> {
                    JsonObject body = new JsonObject();
                    body.addProperty("reason", reason);
                    runAction(ApiClient.getTravelApi().requestRefund(bookingId, body), getString(R.string.bk_refund_sent));
                });
    }

    private void runAction(retrofit2.Call<JsonObject> call, String successMessage) {
        if (working) {
            return;
        }
        working = true;
        showLoading(true);
        JsonCall.enqueue(this, call, new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                working = false;
                showLoading(false);
                ActionMessage.showSuccess(BookingDetailFragment.this, JsonCall.message(body, successMessage));
                load();
            }

            @Override
            public void onError(@NonNull String message) {
                working = false;
                showLoading(false);
                ActionMessage.showError(BookingDetailFragment.this, message);
            }
        });
    }
}
