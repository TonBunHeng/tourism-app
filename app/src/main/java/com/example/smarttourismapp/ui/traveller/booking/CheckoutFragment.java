package com.example.smarttourismapp.ui.traveller.booking;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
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
import com.example.smarttourismapp.ui.traveller.base.TravellerNav;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonObject;

/**
 * Pays a booking with ABA PayWay, mirroring the web's CheckoutPayment page: KHQR (QR drawn
 * on device, ABA app deeplink, automatic status polling every 4 s, manual verify, retry when
 * expired) or card.
 */
public class CheckoutFragment extends BaseDetailFragment {

    private static final String ARG_BOOKING_ID = "booking_id";
    private static final String METHOD_KHQR = "abapay_khqr";
    private static final String METHOD_CARD = "cards";
    private static final long POLL_INTERVAL_MS = 4000;

    private long bookingId;
    @Nullable
    private JsonObject booking;
    @Nullable
    private JsonObject payment;
    @Nullable
    private JsonObject gateway;
    private String method = METHOD_KHQR;
    private boolean paid;
    private boolean expired;
    private boolean initiating;
    private boolean verifying;
    @Nullable
    private String errorMessage;
    /** Public PayWay settings from {@code payments/config}; null until loaded or when unavailable. */
    @Nullable
    private JsonObject payConfig;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable poller = this::pollStatus;
    private boolean polling;

    @NonNull
    public static CheckoutFragment newInstance(long bookingId) {
        Bundle args = new Bundle();
        args.putLong(ARG_BOOKING_ID, bookingId);
        CheckoutFragment f = new CheckoutFragment();
        f.setArguments(args);
        return f;
    }

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(R.string.pay_title);
    }

    @Override
    protected boolean refreshable() {
        return false;
    }

    @Override
    protected void load() {
        bookingId = getArguments() != null ? getArguments().getLong(ARG_BOOKING_ID) : 0;
        showLoading(true);
        JsonCall.enqueue(this, ApiClient.getTravelApi().getBooking(bookingId), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                showLoading(false);
                booking = JsonCall.dataObject(body);
                paid = "paid".equalsIgnoreCase(Json.str(booking, "payment_status"));
                setHeaderSubtitle(Json.str(booking, "booking_reference"));
                if (paid) {
                    render();
                } else {
                    loadConfigThenInitiate();
                }
            }

            @Override
            public void onError(@NonNull String message) {
                showLoading(false);
                showMessage(message);
            }
        });
    }

    /**
     * Reads which methods the merchant accepts before creating a payment, so a disabled method
     * is never offered. A config failure is not fatal: the backend still validates the method.
     */
    private void loadConfigThenInitiate() {
        JsonCall.enqueue(this, ApiClient.getTravelApi().getPaymentConfig(), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                payConfig = JsonCall.dataObject(body);
                if (!supports(method)) {
                    method = supports(METHOD_KHQR) ? METHOD_KHQR : METHOD_CARD;
                }
                initiate();
            }

            @Override
            public void onError(@NonNull String message) {
                payConfig = null;
                initiate();
            }
        });
    }

    private boolean supports(@NonNull String m) {
        java.util.List<String> methods = Json.strings(payConfig, "supported_methods");
        return methods.isEmpty() || methods.contains(m);
    }

    private double amount() {
        double remaining = Json.num(booking, "remaining_balance");
        return remaining > 0 ? remaining : Json.num(booking, "total_price", "total_amount");
    }

    private String currency() {
        String c = Json.str(booking, "currency");
        return c.isEmpty() ? "USD" : c;
    }

    private void initiate() {
        stopPolling();
        initiating = true;
        errorMessage = null;
        expired = false;
        payment = null;
        gateway = null;
        render();
        JsonObject body = new JsonObject();
        body.addProperty("payment_method", method);
        body.addProperty("amount", amount());
        body.addProperty("currency", currency());
        JsonCall.enqueue(this, ApiClient.getTravelApi().initiatePayment(bookingId, body), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject response) {
                initiating = false;
                applyPaymentResponse(JsonCall.dataObject(response));
            }

            @Override
            public void onError(@NonNull String message) {
                initiating = false;
                errorMessage = message;
                render();
            }
        });
    }

    private void applyPaymentResponse(@Nullable JsonObject data) {
        payment = Json.obj(data, "payment");
        gateway = Json.obj(data, "gateway");
        if ("paid".equalsIgnoreCase(Json.str(payment, "status"))) {
            paid = true;
        }
        render();
        startPollingIfNeeded();
    }

    private void retry() {
        long paymentId = Json.id(payment);
        if (paymentId <= 0) {
            initiate();
            return;
        }
        stopPolling();
        initiating = true;
        expired = false;
        errorMessage = null;
        render();
        JsonCall.enqueue(this, ApiClient.getTravelApi().retryPayment(paymentId, new JsonObject()), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject response) {
                initiating = false;
                applyPaymentResponse(JsonCall.dataObject(response));
            }

            @Override
            public void onError(@NonNull String message) {
                initiating = false;
                errorMessage = message;
                render();
            }
        });
    }

    // region Status

    private void startPollingIfNeeded() {
        if (!polling && !paid && !expired && METHOD_KHQR.equals(method) && Json.id(payment) > 0 && isResumed()) {
            polling = true;
            handler.postDelayed(poller, POLL_INTERVAL_MS);
        }
    }

    private void stopPolling() {
        polling = false;
        handler.removeCallbacks(poller);
    }

    private void pollStatus() {
        if (!polling || !isAdded()) {
            return;
        }
        long paymentId = Json.id(payment);
        JsonCall.enqueue(this, ApiClient.getTravelApi().getPaymentStatus(paymentId), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                JsonObject data = JsonCall.dataObject(body);
                String status = Json.str(data, "status");
                if (Json.bool(data, "is_paid") || "paid".equalsIgnoreCase(status)) {
                    onPaid();
                    return;
                }
                if ("expired".equalsIgnoreCase(status)) {
                    stopPolling();
                    expired = true;
                    render();
                    return;
                }
                if (polling) {
                    handler.postDelayed(poller, POLL_INTERVAL_MS);
                }
            }

            @Override
            public void onError(@NonNull String message) {
                if (polling) {
                    handler.postDelayed(poller, POLL_INTERVAL_MS);
                }
            }
        });
    }

    /** "I've paid" for KHQR, or the card checkout — both confirm through the verify endpoint. */
    private void verify(boolean card) {
        if (verifying) {
            return;
        }
        verifying = true;
        setBusy(true);
        long paymentId = Json.id(payment);
        JsonObject body = new JsonObject();
        body.addProperty("booking_id", bookingId);
        if (card) {
            body.addProperty("payment_method", METHOD_CARD);
        }
        String reference = Json.str(payment, "payment_reference");
        if (reference.isEmpty()) {
            reference = Json.str(gateway, "tran_id");
        }
        body.addProperty("provider_tx_id", reference.isEmpty()
                ? (card ? "ABA-3DS-" : "ABA-KHQR-") + bookingId : reference);
        JsonCall.enqueue(this, ApiClient.getTravelApi().verifyPayment(paymentId, body), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject response) {
                verifying = false;
                setBusy(false);
                JsonObject data = JsonCall.dataObject(response);
                String status = Json.str(data, "status");
                boolean confirmed = Json.bool(data, "is_paid") || "paid".equalsIgnoreCase(status)
                        || "completed".equalsIgnoreCase(status)
                        || "paid".equalsIgnoreCase(Json.str(data, "payment_status"));
                if (confirmed) {
                    onPaid();
                } else {
                    ActionMessage.showWarning(CheckoutFragment.this, getString(card
                            ? R.string.pay_card_pending : R.string.pay_not_detected));
                }
            }

            @Override
            public void onError(@NonNull String message) {
                verifying = false;
                setBusy(false);
                ActionMessage.showError(CheckoutFragment.this, message);
            }
        });
    }

    private void onPaid() {
        stopPolling();
        if (paid) {
            return;
        }
        paid = true;
        ActionMessage.showSuccess(this, getString(R.string.pay_success_title), getString(R.string.pay_success_message));
        render();
    }

    // endregion

    // region Rendering

    private void render() {
        if (!isAdded() || content == null) {
            return;
        }
        content.removeAllViews();
        Context c = requireContext();
        setPrimary(null, null);
        setSecondary(null, null);

        content.addView(summaryCard(c));

        if (paid) {
            renderPaid(c);
            return;
        }

        LinearLayout methods = UiKit.card(c);
        methods.addView(UiKit.sectionTitle(c, getString(R.string.pay_method)));
        LinearLayout chipRow = new LinearLayout(c);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        TextView khqr = UiKit.chip(c, getString(R.string.pay_method_khqr), METHOD_KHQR.equals(method));
        TextView card = UiKit.chip(c, getString(R.string.pay_method_card), METHOD_CARD.equals(method));
        khqr.setOnClickListener(v -> switchMethod(METHOD_KHQR));
        card.setOnClickListener(v -> switchMethod(METHOD_CARD));
        if (supports(METHOD_KHQR)) {
            chipRow.addView(khqr);
        }
        if (supports(METHOD_CARD)) {
            chipRow.addView(card);
        }
        methods.addView(chipRow);
        String merchant = Json.str(payConfig, "merchant_name");
        int qrMinutes = Json.integer(payConfig, "qr_lifetime_minutes");
        String note = com.example.smarttourismapp.ui.traveller.discover.DiscoverListFragment.join(merchant.isEmpty() ? "" : getString(R.string.ix_pay_merchant, merchant),
                qrMinutes > 0 && METHOD_KHQR.equals(method) ? getString(R.string.ix_pay_qr_lifetime, qrMinutes) : "",
                "sandbox".equalsIgnoreCase(Json.str(payConfig, "environment")) ? getString(R.string.ix_pay_sandbox) : "");
        if (!note.isEmpty()) {
            methods.addView(UiKit.caption(c, note));
        }
        content.addView(methods);

        if (initiating) {
            LinearLayout wait = UiKit.card(c);
            wait.addView(UiKit.body(c, getString(R.string.pay_preparing)));
            content.addView(wait);
            return;
        }
        if (errorMessage != null) {
            LinearLayout err = UiKit.card(c);
            err.addView(UiKit.sectionTitle(c, getString(R.string.pay_error_title)));
            err.addView(UiKit.body(c, errorMessage));
            content.addView(err);
            setPrimary(getString(R.string.pay_try_again), v -> initiate());
            return;
        }
        if (expired) {
            LinearLayout exp = UiKit.card(c);
            exp.addView(UiKit.sectionTitle(c, getString(R.string.pay_expired_title)));
            exp.addView(UiKit.body(c, getString(R.string.pay_expired_message)));
            content.addView(exp);
            setPrimary(getString(R.string.pay_new_qr), v -> retry());
            return;
        }
        if (METHOD_KHQR.equals(method)) {
            renderKhqr(c);
        } else {
            renderCard(c);
        }
    }

    private LinearLayout summaryCard(Context c) {
        LinearLayout card = UiKit.card(c);
        JsonObject business = Json.obj(booking, "business");
        card.addView(UiKit.caption(c, getString(R.string.pay_amount_due)));
        TextView amount = UiKit.text(c, Json.money(amount(), currency()), 26f, R.color.app_dialog_accent, true);
        card.addView(amount);
        UiKit.addInfo(card, getString(R.string.bk_reference), Json.str(booking, "booking_reference"));
        UiKit.addInfo(card, getString(R.string.bk_business), Json.str(business, "name"));
        UiKit.addInfo(card, getString(R.string.bk_service), Json.str(booking, "service_name"));
        UiKit.addInfo(card, getString(R.string.bk_date), Json.date(Json.str(booking, "booking_date")));
        return card;
    }

    private void renderKhqr(Context c) {
        LinearLayout card = UiKit.card(c);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView merchant = UiKit.sectionTitle(c, Json.str(gateway, "merchant_name").isEmpty()
                ? getString(R.string.pay_khqr_title) : Json.str(gateway, "merchant_name"));
        merchant.setGravity(Gravity.CENTER);
        card.addView(merchant);

        int size = UiKit.dp(c, 230);
        ImageView qr = new ImageView(c);
        qr.setContentDescription(getString(R.string.pay_cd_qr));
        qr.setBackgroundColor(0xFFFFFFFF);
        int pad = UiKit.dp(c, 10);
        qr.setPadding(pad, pad, pad, pad);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        lp.topMargin = UiKit.dp(c, 6);
        qr.setLayoutParams(lp);
        Bitmap bitmap = khqrBitmap(size);
        if (bitmap != null) {
            qr.setImageBitmap(bitmap);
        }
        card.addView(qr);

        TextView hint = UiKit.body(c, getString(R.string.pay_khqr_hint));
        hint.setGravity(Gravity.CENTER);
        card.addView(hint);
        String expires = Json.str(gateway, "expires_at");
        if (!expires.isEmpty()) {
            TextView exp = UiKit.caption(c, getString(R.string.pay_valid_until, timeOf(expires)));
            exp.setGravity(Gravity.CENTER);
            card.addView(exp);
        }
        TextView waiting = UiKit.caption(c, getString(R.string.pay_waiting));
        waiting.setGravity(Gravity.CENTER);
        card.addView(waiting);

        String deeplink = Json.str(gateway, "abapay_deeplink");
        if (!deeplink.isEmpty()) {
            com.google.android.material.button.MaterialButton open = UiKit.button(c, getString(R.string.pay_open_aba), false);
            open.setOnClickListener(v -> openDeeplink(deeplink));
            card.addView(open);
        }
        content.addView(card);
        setPrimary(getString(R.string.pay_i_have_paid), v -> verify(false));
        setSecondary(getString(R.string.pay_new_qr), v -> retry());
    }

    @Nullable
    private Bitmap khqrBitmap(int size) {
        Bitmap fromString = UiKit.qrBitmap(Json.str(gateway, "qr_string"), size);
        if (fromString != null) {
            return fromString;
        }
        String image = Json.str(gateway, "qr_image");
        if (!image.isEmpty()) {
            try {
                String b64 = image.contains(",") ? image.substring(image.indexOf(',') + 1) : image;
                byte[] bytes = Base64.decode(b64, Base64.DEFAULT);
                return BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
            } catch (IllegalArgumentException ignored) {
            }
        }
        return UiKit.qrBitmap(Json.str(payment, "payment_reference"), size);
    }

    private void renderCard(Context c) {
        LinearLayout card = UiKit.card(c);
        card.addView(UiKit.sectionTitle(c, getString(R.string.pay_card_title)));
        card.addView(UiKit.body(c, getString(R.string.pay_card_message)));
        UiKit.addInfo(card, getString(R.string.pay_transaction), Json.str(gateway, "tran_id"));
        content.addView(card);
        setPrimary(getString(R.string.pay_card_button, Json.money(amount(), currency())), v -> verify(true));
    }

    private void renderPaid(Context c) {
        LinearLayout card = UiKit.card(c);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        ImageView icon = new ImageView(c);
        icon.setImageResource(R.drawable.ic_msg_success);
        int s = UiKit.dp(c, 56);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(s, s);
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        icon.setLayoutParams(lp);
        icon.setContentDescription(null);
        card.addView(icon);
        TextView title = UiKit.title(c, getString(R.string.pay_success_title));
        title.setGravity(Gravity.CENTER);
        card.addView(title);
        TextView msg = UiKit.body(c, getString(R.string.pay_success_message));
        msg.setGravity(Gravity.CENTER);
        card.addView(msg);
        content.addView(card);
        setPrimary(getString(R.string.pay_view_booking), v ->
                TravellerNav.replaceCurrent(this, BookingDetailFragment.newInstance(bookingId)));
        setSecondary(getString(R.string.common_done), v -> goBack());
    }

    private void switchMethod(String newMethod) {
        if (newMethod.equals(method) || initiating) {
            return;
        }
        method = newMethod;
        initiate();
    }

    private void openDeeplink(String deeplink) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(deeplink)));
        } catch (ActivityNotFoundException e) {
            ActionMessage.showInfo(this, getString(R.string.pay_aba_missing));
        }
    }

    /** "2026-12-06 14:30:00" → "14:30". */
    private static String timeOf(String dateTime) {
        int space = dateTime.indexOf(' ') >= 0 ? dateTime.indexOf(' ') : dateTime.indexOf('T');
        if (space > 0 && dateTime.length() >= space + 6) {
            return dateTime.substring(space + 1, space + 6);
        }
        return dateTime;
    }

    // endregion

    @Override
    public void onResume() {
        super.onResume();
        startPollingIfNeeded();
    }

    @Override
    public void onPause() {
        stopPolling();
        super.onPause();
    }
}
