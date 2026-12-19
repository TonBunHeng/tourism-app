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
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.traveller.base.BaseDetailFragment;
import com.example.smarttourismapp.ui.traveller.base.TravellerNav;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.ui.traveller.discover.DiscoverListFragment;
import com.example.smarttourismapp.utils.DateText;
import com.example.smarttourismapp.utils.Json;
import com.google.android.material.button.MaterialButton;
import com.google.gson.JsonObject;

import java.util.Locale;
import java.util.function.Consumer;

/**
 * Pays a booking with ABA PayWay, mirroring the web's CheckoutPayment page: KHQR (QR drawn
 * on device, ABA app deeplink, automatic status polling every 4 s, manual verify, retry when
 * expired) or card, entered on ABA's own page ({@link CardPageDialog}).
 */
public class CheckoutFragment extends BaseDetailFragment {

    private static final String ARG_BOOKING_ID = "booking_id";
    private static final String METHOD_KHQR = "abapay_khqr";
    private static final String METHOD_CARD = "cards";
    private static final String STATE_CARD_PAYMENT = "card_payment_id";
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
    /** Sandbox demo: the card payment is confirmed here, without ABA's card page. */
    private boolean simulation;
    /** ABA's card page was opened for {@link #payment}. ABA takes a transaction id only once. */
    private boolean cardOpened;
    private boolean cardPageShowing;
    /** Card payment that was under way when the system closed the app; 0 when there is none. */
    private long restoredCardPayment;
    @Nullable
    private String errorMessage;
    /** Public PayWay settings from {@code payments/config}; null until loaded or when unavailable. */
    @Nullable
    private JsonObject payConfig;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable poller = this::pollStatus;
    private boolean polling;
    private final Runnable ticker = this::tick;
    @Nullable
    private TextView countdown;
    private long countdownEnds;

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
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            restoredCardPayment = savedInstanceState.getLong(STATE_CARD_PAYMENT);
        }
        getChildFragmentManager().setFragmentResultListener(CardPageDialog.RESULT, this,
                (key, result) -> onCardPageClosed(result.getBoolean(CardPageDialog.RESULT_LOAD_FAILED)));
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putLong(STATE_CARD_PAYMENT, unfinishedCardPayment());
    }

    private long unfinishedCardPayment() {
        return cardOpened && !paid ? Json.id(payment) : restoredCardPayment;
    }

    /**
     * Loads the booking. A card payment left half-way is checked with the bank first (which also
     * settles it), so a booking that was just paid is not charged again.
     */
    @Override
    protected void load() {
        bookingId = getArguments() != null ? getArguments().getLong(ARG_BOOKING_ID) : 0;
        showLoading(true);
        long cardPayment = unfinishedCardPayment();
        if (cardPayment <= 0) {
            loadBooking();
            return;
        }
        JsonCall.enqueue(this, ApiClient.getTravelApi().getPaymentStatus(cardPayment), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                restoredCardPayment = 0;
                loadBooking();
            }

            @Override
            public void onError(@NonNull String message) {
                showLoading(false);
                showMessage(message);
                setPrimary(getString(R.string.pay_try_again), v -> {
                    setPrimary(null, null);
                    load();
                });
            }
        });
    }

    private void loadBooking() {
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
        cardOpened = false;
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
        simulation = Json.bool(data, "simulation");
        cardOpened = false;
        if ("paid".equalsIgnoreCase(Json.str(payment, "status"))) {
            paid = true;
        }
        render();
        startPollingIfNeeded();
    }

    private void retry() {
        retry(null);
    }

    /** Replaces the payment with a new one, then runs {@code then} if it is ready to be paid. */
    private void retry(@Nullable Runnable then) {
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
                if (then != null && !paid) {
                    then.run();
                }
            }

            @Override
            public void onError(@NonNull String message) {
                initiating = false;
                errorMessage = message;
                render();
            }
        });
    }

    // region Card

    private void payByCard() {
        if (simulation) {
            verify(true);
        } else if (cardOpened) {
            // The earlier attempt may have gone through after all: ask the bank before a new one.
            checkCard(status -> retry(this::openCardPage));
        } else {
            openCardPage();
        }
    }

    private void openCardPage() {
        String url = Json.str(gateway, "checkout_url");
        JsonObject params = Json.obj(gateway, "params");
        if (url.isEmpty() || params == null) {
            ActionMessage.showError(this, getString(R.string.pay_card_unavailable));
            return;
        }
        if (cardPageShowing || getChildFragmentManager().isStateSaved()) {
            return;
        }
        stopPolling();
        cardOpened = true;
        cardPageShowing = true;
        CardPageDialog.newInstance(url, params).show(getChildFragmentManager(), CardPageDialog.TAG);
    }

    private void onCardPageClosed(boolean loadFailed) {
        cardPageShowing = false;
        if (!cardOpened || paid) {
            return; // restored after the app was closed: load() looks the payment up
        }
        checkCard(status -> {
            boolean open = isOpen(status);
            ActionMessage.showWarning(this, getString(!open ? R.string.pay_card_declined
                    : loadFailed ? R.string.parity_error_network : R.string.pay_card_unfinished));
            if (open) {
                startPollingIfNeeded();
            }
        });
    }

    /** Whether the bank may still confirm a payment in this status. */
    private static boolean isOpen(@NonNull String status) {
        return "pending".equalsIgnoreCase(status) || "processing".equalsIgnoreCase(status);
    }

    /** Asks the bank about the card payment; {@code notPaid} gets its status when it isn't paid. */
    private void checkCard(@NonNull Consumer<String> notPaid) {
        if (verifying) {
            return;
        }
        verifying = true;
        stopPolling();
        setBusy(true);
        JsonCall.enqueue(this, ApiClient.getTravelApi().getPaymentStatus(Json.id(payment)), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                verifying = false;
                setBusy(false);
                JsonObject data = JsonCall.dataObject(body);
                if (Json.bool(data, "is_paid")) {
                    onPaid();
                } else {
                    notPaid.accept(Json.str(data, "status"));
                }
            }

            @Override
            public void onError(@NonNull String message) {
                verifying = false;
                setBusy(false);
                ActionMessage.showError(CheckoutFragment.this, message);
                startPollingIfNeeded();
            }
        });
    }

    // endregion

    // region Status

    private void startPollingIfNeeded() {
        boolean waiting = METHOD_KHQR.equals(method) || (cardOpened && !cardPageShowing);
        if (!polling && !paid && !expired && waiting && Json.id(payment) > 0 && isResumed()) {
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
                if (!polling || paymentId != Json.id(payment)) {
                    return; // late answer about a payment that was replaced meanwhile
                }
                if (METHOD_CARD.equals(method) && !isOpen(status)) {
                    // Declined, cancelled or expired: Pay starts a new card payment.
                    stopPolling();
                    ActionMessage.showWarning(CheckoutFragment.this, getString(R.string.pay_card_declined));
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

    /** "I've paid" for KHQR, or a simulated card payment — both confirm through the verify endpoint. */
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
        stopCountdown();
        content.removeAllViews();
        Context c = requireContext();
        setPrimary(null, null);
        setSecondary(null, null);

        content.addView(summaryCard(c));

        if (paid) {
            renderPaid(c);
            return;
        }

        content.addView(UiKit.groupLabel(c, getString(R.string.pay_method), true));
        content.addView(methodsCard(c));
        View note = configNote(c);
        if (note != null) {
            content.addView(note);
        }

        if (initiating) {
            content.addView(stateCard(c, 0, null, getString(R.string.pay_preparing), true));
            return;
        }
        if (errorMessage != null) {
            content.addView(stateCard(c, R.drawable.ic_msg_close, getString(R.string.pay_error_title), errorMessage, false));
            setPrimary(getString(R.string.pay_try_again), v -> initiate());
            return;
        }
        if (expired) {
            content.addView(stateCard(c, R.drawable.ic_biz_clock, getString(R.string.pay_expired_title),
                    getString(R.string.pay_expired_message), false));
            setPrimary(getString(R.string.pay_new_qr), v -> retry());
            return;
        }
        if (METHOD_KHQR.equals(method)) {
            renderKhqr(c);
        } else {
            renderCard(c);
        }
    }

    /** Navy card: amount due, then what it pays for and when. */
    private View summaryCard(Context c) {
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(UiKit.rounded(c, R.color.traveller_navy, 20));
        int pad = UiKit.dp(c, 20);
        card.setPadding(pad, pad, pad, pad);
        card.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView kicker = UiKit.text(c, getString(paid ? R.string.ix_pay_amount_paid : R.string.pay_amount_due),
                11.5f, android.R.color.white, true);
        kicker.setAllCaps(true);
        kicker.setLetterSpacing(0.08f);
        kicker.setAlpha(0.75f);
        card.addView(kicker);
        TextView amount = UiKit.text(c, Json.money(amount(), currency()), 32f, android.R.color.white, true);
        amount.setPadding(0, UiKit.dp(c, 4), 0, 0);
        card.addView(amount);

        View rule = new View(c);
        rule.setBackgroundColor(0x26FFFFFF);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, UiKit.dp(c, 1));
        rlp.topMargin = UiKit.dp(c, 16);
        rlp.bottomMargin = UiKit.dp(c, 14);
        card.addView(rule, rlp);

        JsonObject business = Json.obj(booking, "business");
        String service = Json.str(booking, "service_name");
        String businessName = Json.str(business, "name");
        TextView what = UiKit.text(c, service.isEmpty() ? businessName : service, 15.5f, android.R.color.white, true);
        card.addView(what);
        String when = DateText.dayAndTime(c, Json.str(booking, "check_in_date", "booking_date"), Json.str(booking, "booking_time"));
        String sub = DiscoverListFragment.join(service.isEmpty() ? "" : businessName, when);
        if (!sub.isEmpty()) {
            TextView s = UiKit.text(c, sub, 13f, android.R.color.white, false);
            s.setAlpha(0.8f);
            s.setPadding(0, UiKit.dp(c, 3), 0, 0);
            card.addView(s);
        }
        return card;
    }

    /** One selectable row per method the merchant accepts; the chosen one is outlined and ticked. */
    private View methodsCard(Context c) {
        LinearLayout list = new LinearLayout(c);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        if (supports(METHOD_KHQR)) {
            list.addView(methodRow(c, METHOD_KHQR, R.drawable.ic_qr_code,
                    getString(R.string.pay_method_khqr), getString(R.string.pay_khqr_hint)));
        }
        if (supports(METHOD_CARD)) {
            View row = methodRow(c, METHOD_CARD, R.drawable.ic_credit_card,
                    getString(R.string.pay_method_card), getString(R.string.ix_pay_card_sub));
            if (list.getChildCount() > 0) {
                ((LinearLayout.LayoutParams) row.getLayoutParams()).topMargin = UiKit.dp(c, 10);
            }
            list.addView(row);
        }
        return list;
    }

    private View methodRow(Context c, String key, int icon, String title, String hint) {
        boolean selected = key.equals(method);
        LinearLayout row = UiKit.iconRow(c, icon, title, hint, false);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(UiKit.dp(c, 16));
        bg.setColor(ContextCompat.getColor(c, R.color.traveller_card_bg));
        bg.setStroke(UiKit.dp(c, selected ? 2 : 1),
                ContextCompat.getColor(c, selected ? R.color.traveller_navy : R.color.traveller_card_stroke));
        row.setBackground(bg);
        ImageView mark = new ImageView(c);
        if (selected) {
            mark.setImageResource(R.drawable.ic_biz_check_circle);
            mark.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(c, R.color.traveller_navy)));
        } else {
            GradientDrawable ring = new GradientDrawable();
            ring.setShape(GradientDrawable.OVAL);
            ring.setStroke(UiKit.dp(c, 2), ContextCompat.getColor(c, R.color.traveller_card_stroke));
            mark.setBackground(ring);
        }
        row.addView(mark, new LinearLayout.LayoutParams(UiKit.dp(c, 22), UiKit.dp(c, 22)));
        row.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        row.setForeground(ripple(c));
        row.setOnClickListener(v -> switchMethod(key));
        row.setContentDescription(title + ", " + hint);
        ViewCompat.setStateDescription(row, getString(selected ? R.string.ix_selected : R.string.ix_not_selected));
        row.setEnabled(!initiating);
        return row;
    }

    /** Merchant name and QR lifetime under the methods, with a test-mode pill in sandbox. */
    @Nullable
    private View configNote(Context c) {
        String merchant = Json.str(payConfig, "merchant_name");
        int qrMinutes = Json.integer(payConfig, "qr_lifetime_minutes");
        boolean sandbox = "sandbox".equalsIgnoreCase(Json.str(payConfig, "environment"));
        String text = DiscoverListFragment.join(merchant.isEmpty() ? "" : getString(R.string.ix_pay_merchant, merchant),
                qrMinutes > 0 && METHOD_KHQR.equals(method) ? getString(R.string.ix_pay_qr_lifetime, qrMinutes) : "");
        if (text.isEmpty() && !sandbox) {
            return null;
        }
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = UiKit.dp(c, 10);
        lp.setMarginStart(UiKit.dp(c, 4));
        box.setLayoutParams(lp);
        if (!text.isEmpty()) {
            box.addView(UiKit.text(c, text, 12f, R.color.traveller_text_hint, false));
        }
        if (sandbox) {
            TextView pill = UiKit.pill(c, getString(R.string.ix_pay_sandbox), UiKit.Tone.WARNING);
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            plp.topMargin = UiKit.dp(c, text.isEmpty() ? 0 : 8);
            box.addView(pill, plp);
        }
        return box;
    }

    /** Preparing (spinner), error (red cross) or expired (amber clock), centred in a card. */
    private View stateCard(Context c, int icon, @Nullable String title, String message, boolean spinner) {
        LinearLayout card = UiKit.groupCard(c);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        int pad = UiKit.dp(c, 22);
        card.setPadding(pad, UiKit.dp(c, 26), pad, UiKit.dp(c, 26));
        ((LinearLayout.LayoutParams) card.getLayoutParams()).topMargin = UiKit.dp(c, 16);
        if (spinner) {
            ProgressBar bar = new ProgressBar(c);
            bar.setIndeterminateTintList(ColorStateList.valueOf(ContextCompat.getColor(c, R.color.traveller_navy)));
            card.addView(bar, new LinearLayout.LayoutParams(UiKit.dp(c, 36), UiKit.dp(c, 36)));
        } else {
            boolean danger = icon == R.drawable.ic_msg_close;
            card.addView(tintedCircle(c, icon, danger ? R.color.app_danger_bg : R.color.msg_warning_bg,
                    danger ? R.color.app_danger : R.color.msg_warning_accent, 56));
        }
        if (title != null) {
            TextView t = UiKit.text(c, title, 16f, R.color.traveller_text_dark, true);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, UiKit.dp(c, 14), 0, 0);
            card.addView(t);
        }
        TextView m = UiKit.text(c, message, 13.5f, R.color.traveller_text_hint, false);
        m.setGravity(Gravity.CENTER);
        m.setPadding(0, UiKit.dp(c, title == null ? 14 : 6), 0, 0);
        card.addView(m);
        return card;
    }

    private View tintedCircle(Context c, int icon, int bgRes, int fgRes, int sizeDp) {
        FrameLayout circle = new FrameLayout(c);
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(ContextCompat.getColor(c, bgRes));
        circle.setBackground(d);
        ImageView iv = new ImageView(c);
        iv.setImageResource(icon);
        iv.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(c, fgRes)));
        int s = UiKit.dp(c, Math.round(sizeDp / 2f));
        circle.addView(iv, new FrameLayout.LayoutParams(s, s, Gravity.CENTER));
        circle.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        circle.setLayoutParams(new LinearLayout.LayoutParams(UiKit.dp(c, sizeDp), UiKit.dp(c, sizeDp)));
        return circle;
    }

    /**
     * KHQR: merchant, the QR in a frame, a live countdown to expiry, a "waiting" line with a
     * spinner (polling runs underneath) and the ABA Mobile shortcut.
     */
    private void renderKhqr(Context c) {
        content.addView(UiKit.groupLabel(c, getString(R.string.pay_khqr_title), true));
        LinearLayout card = UiKit.groupCard(c);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        int pad = UiKit.dp(c, 20);
        card.setPadding(pad, pad, pad, pad);

        String merchant = Json.str(gateway, "merchant_name");
        if (!merchant.isEmpty()) {
            TextView m = UiKit.text(c, merchant, 15f, R.color.traveller_text_dark, true);
            m.setGravity(Gravity.CENTER);
            card.addView(m);
            TextView amt = UiKit.text(c, Json.money(amount(), currency()), 13.5f, R.color.traveller_text_hint, false);
            amt.setGravity(Gravity.CENTER);
            amt.setPadding(0, UiKit.dp(c, 2), 0, UiKit.dp(c, 14));
            card.addView(amt);
        }

        int size = UiKit.dp(c, 220);
        int framePad = UiKit.dp(c, 14);
        ImageView qr = new ImageView(c);
        qr.setContentDescription(getString(R.string.pay_cd_qr));
        GradientDrawable frame = new GradientDrawable();
        frame.setColor(0xFFFFFFFF);
        frame.setCornerRadius(UiKit.dp(c, 16));
        frame.setStroke(UiKit.dp(c, 1), ContextCompat.getColor(c, R.color.app_divider));
        qr.setBackground(frame);
        qr.setPadding(framePad, framePad, framePad, framePad);
        Bitmap bitmap = khqrBitmap(size);
        if (bitmap != null) {
            qr.setImageBitmap(bitmap);
        }
        card.addView(qr, new LinearLayout.LayoutParams(size + 2 * framePad, size + 2 * framePad));

        long expiresAt = DateText.epochMillis(Json.str(gateway, "expires_at"));
        if (expiresAt > 0) {
            countdown = UiKit.pill(c, "", UiKit.Tone.NEUTRAL);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            clp.topMargin = UiKit.dp(c, 14);
            card.addView(countdown, clp);
            countdownEnds = expiresAt;
            startCountdown();
        }

        LinearLayout waiting = new LinearLayout(c);
        waiting.setOrientation(LinearLayout.HORIZONTAL);
        waiting.setGravity(Gravity.CENTER);
        waiting.setPadding(0, UiKit.dp(c, 14), 0, 0);
        ProgressBar bar = new ProgressBar(c, null, android.R.attr.progressBarStyleSmall);
        bar.setIndeterminateTintList(ColorStateList.valueOf(ContextCompat.getColor(c, R.color.traveller_navy)));
        waiting.addView(bar, new LinearLayout.LayoutParams(UiKit.dp(c, 18), UiKit.dp(c, 18)));
        TextView wait = UiKit.text(c, getString(R.string.pay_waiting), 12.5f, R.color.traveller_text_hint, false);
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        wlp.setMarginStart(UiKit.dp(c, 8));
        waiting.addView(wait, wlp);
        card.addView(waiting, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        String deeplink = Json.str(gateway, "abapay_deeplink");
        if (!deeplink.isEmpty()) {
            MaterialButton open = UiKit.button(c, getString(R.string.pay_open_aba), false);
            ((LinearLayout.LayoutParams) open.getLayoutParams()).topMargin = UiKit.dp(c, 16);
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

    /** Card: what happens next, and the transaction id, then "Pay $X" in the bottom bar. */
    private void renderCard(Context c) {
        content.addView(UiKit.groupLabel(c, getString(R.string.pay_card_title), true));
        LinearLayout card = UiKit.groupCard(c);
        LinearLayout row = UiKit.iconRow(c, R.drawable.ic_profile_shield, getString(R.string.ix_pay_card_secure),
                getString(R.string.pay_card_message), false);
        card.addView(row);
        String tran = Json.str(gateway, "tran_id");
        if (!tran.isEmpty()) {
            card.addView(UiKit.groupDivider(c));
            LinearLayout box = new LinearLayout(c);
            box.setOrientation(LinearLayout.VERTICAL);
            int pad = UiKit.dp(c, 16);
            box.setPadding(pad, 0, pad, UiKit.dp(c, 14));
            box.addView(BookingViews.copyRow(this, getString(R.string.pay_transaction), tran,
                    R.string.ix_pay_copy_reference, R.string.ix_pay_reference_copied));
            card.addView(box);
        }
        content.addView(card);
        setPrimary(getString(R.string.pay_card_button, Json.money(amount(), currency())), v -> payByCard());
    }

    private void renderPaid(Context c) {
        LinearLayout card = UiKit.groupCard(c);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        int pad = UiKit.dp(c, 22);
        card.setPadding(pad, UiKit.dp(c, 28), pad, UiKit.dp(c, 26));
        ((LinearLayout.LayoutParams) card.getLayoutParams()).topMargin = UiKit.dp(c, 16);
        card.addView(tintedCircle(c, R.drawable.ic_biz_check_circle, R.color.traveller_tag_green_bg,
                R.color.traveller_tag_green_text, 64));
        TextView title = UiKit.text(c, getString(R.string.pay_success_title), 18f, R.color.traveller_text_dark, true);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, UiKit.dp(c, 14), 0, 0);
        card.addView(title);
        TextView msg = UiKit.text(c, getString(R.string.pay_success_message), 13.5f, R.color.traveller_text_hint, false);
        msg.setGravity(Gravity.CENTER);
        msg.setPadding(0, UiKit.dp(c, 6), 0, 0);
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

    @Nullable
    private static android.graphics.drawable.Drawable ripple(Context c) {
        android.util.TypedValue tv = new android.util.TypedValue();
        c.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, tv, true);
        return ContextCompat.getDrawable(c, tv.resourceId);
    }

    // endregion

    // region Countdown

    /** Updates the "Expires in 14:52" pill every second; amber under two minutes. */
    private void startCountdown() {
        handler.removeCallbacks(ticker);
        if (countdown != null && countdownEnds > 0) {
            ticker.run();
        }
    }

    private void stopCountdown() {
        handler.removeCallbacks(ticker);
        countdown = null;
    }

    private void tick() {
        if (countdown == null || !isAdded()) {
            return;
        }
        long left = countdownEnds - System.currentTimeMillis();
        if (left <= 0) {
            countdown.setText(getString(R.string.pay_expired_title));
            UiKit.stylePill(countdown, UiKit.Tone.DANGER);
            return;
        }
        long secs = left / 1000;
        String mmss = String.format(Locale.getDefault(), "%d:%02d", secs / 60, secs % 60);
        String until = DateText.time(requireContext(), Json.str(gateway, "expires_at"));
        countdown.setText(getString(R.string.ix_pay_expires_in, mmss));
        countdown.setContentDescription(getString(R.string.pay_valid_until, until));
        UiKit.stylePill(countdown, secs < 120 ? UiKit.Tone.WARNING : UiKit.Tone.NEUTRAL);
        handler.postDelayed(ticker, 1000);
    }

    // endregion

    @Override
    public void onResume() {
        super.onResume();
        startPollingIfNeeded();
        startCountdown();
    }

    @Override
    public void onPause() {
        stopPolling();
        handler.removeCallbacks(ticker);
        super.onPause();
    }
}
