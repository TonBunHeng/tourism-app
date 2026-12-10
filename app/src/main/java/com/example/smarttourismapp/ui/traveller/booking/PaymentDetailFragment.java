package com.example.smarttourismapp.ui.traveller.booking;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.traveller.base.JsonDetailFragment;
import com.example.smarttourismapp.ui.traveller.base.TravellerNav;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.DateText;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonObject;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;

/**
 * One ABA PayWay payment ({@code GET travel/payments/{id}}) as a receipt: amount, status, method,
 * dates and the booking it settles. An unpaid payment can be re-checked with the bank
 * ({@code GET payments/{id}/status}) or continued in checkout. No card data is shown or kept, and
 * the gateway's raw response in the payload is never displayed.
 */
public class PaymentDetailFragment extends JsonDetailFragment {

    private static final String PAID = "paid";
    /** Payments that can no longer be completed; checkout would start a new one. */
    private static final List<String> FINAL =
            Arrays.asList("cancelled", "canceled", "failed", "expired", "refunded", "partially_refunded");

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
        String status = Json.str(payment, "status").toLowerCase(Locale.US);
        boolean paid = Json.bool(data, "is_paid") || PAID.equals(status);
        String currency = Json.str(payment, "currency");
        String reference = Json.str(payment, "payment_reference");
        // The reference is on the receipt, with a copy button.
        setHeaderSubtitle(null);

        content.addView(receiptCard(c, payment, status, paid, currency, reference));

        long bookingId = Json.id(booking);
        if (bookingId > 0) {
            content.addView(UiKit.groupLabel(c, getString(R.string.ix_payment_booking), true));
            content.addView(bookingCard(c, booking, bookingId));
        }

        TextView note = UiKit.text(c, getString(R.string.ix_pay_secure_note), 12f, R.color.traveller_text_hint, false);
        note.setGravity(Gravity.CENTER);
        note.setPadding(UiKit.dp(c, 12), UiKit.dp(c, 20), UiKit.dp(c, 12), 0);
        content.addView(note);

        if (paid) {
            setPrimary(null, null);
            setSecondary(null, null);
            return;
        }
        setPrimary(getString(R.string.ix_payment_check), v -> checkStatus());
        boolean open = bookingId > 0 && !FINAL.contains(status);
        setSecondary(open ? getString(R.string.ix_payment_continue) : null,
                open ? v -> TravellerNav.push(this, CheckoutFragment.newInstance(bookingId)) : null);
    }

    /**
     * Status icon, amount and a headline in words, then a dashed rule and the receipt lines:
     * reference (copyable), method, when it was created, and when it was paid or expires.
     */
    private View receiptCard(Context c, JsonObject payment, String status, boolean paid,
                             String currency, String reference) {
        LinearLayout card = UiKit.groupCard(c);
        int pad = UiKit.dp(c, 20);
        card.setPadding(pad, UiKit.dp(c, 24), pad, UiKit.dp(c, 18));

        UiKit.Tone tone = paid ? UiKit.Tone.SUCCESS : UiKit.toneFor(status);
        LinearLayout top = new LinearLayout(c);
        top.setOrientation(LinearLayout.VERTICAL);
        top.setGravity(Gravity.CENTER_HORIZONTAL);
        top.addView(statusIcon(c, tone));
        TextView amount = UiKit.text(c, Json.money(Json.num(payment, "amount"), currency), 30f, R.color.traveller_text_dark, true);
        amount.setGravity(Gravity.CENTER);
        amount.setPadding(0, UiKit.dp(c, 12), 0, 0);
        top.addView(amount);
        TextView headline = UiKit.text(c, headline(status, paid), 14.5f, R.color.traveller_text_dark, true);
        headline.setGravity(Gravity.CENTER);
        headline.setPadding(0, UiKit.dp(c, 4), 0, 0);
        top.addView(headline);
        TextView pill = UiKit.pill(c, BookingText.paymentStatus(c, paid ? PAID : status), tone);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        plp.topMargin = UiKit.dp(c, 10);
        top.addView(pill, plp);
        card.addView(top, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        card.addView(dashedRule(c));

        if (!reference.isEmpty()) {
            View ref = BookingViews.copyRow(this, getString(R.string.ix_payment_reference), reference,
                    R.string.ix_pay_copy_reference, R.string.ix_pay_reference_copied);
            ((LinearLayout.LayoutParams) ref.getLayoutParams()).topMargin = 0;
            card.addView(ref);
        }
        addLine(card, getString(R.string.ix_payment_method), BookingText.method(c, Json.str(payment, "payment_method")));
        addLine(card, getString(R.string.ix_payment_created), DateText.instant(c, Json.str(payment, "created_at")));
        if (paid) {
            addLine(card, getString(R.string.ix_payment_paid_at), DateText.instant(c, Json.str(payment, "paid_at")));
        } else if (!FINAL.contains(status)) {
            addLine(card, getString(R.string.ix_payment_expires), DateText.instant(c, Json.str(payment, "expired_at")));
        }
        return card;
    }

    /** Tinted circle with a check (paid), clock (waiting) or cross (failed / cancelled). */
    private View statusIcon(Context c, UiKit.Tone tone) {
        int bg;
        int fg;
        int icon;
        switch (tone) {
            case SUCCESS:
                bg = R.color.traveller_tag_green_bg;
                fg = R.color.traveller_tag_green_text;
                icon = R.drawable.ic_biz_check_circle;
                break;
            case DANGER:
                bg = R.color.app_danger_bg;
                fg = R.color.app_danger;
                icon = R.drawable.ic_msg_close;
                break;
            case WARNING:
                bg = R.color.msg_warning_bg;
                fg = R.color.msg_warning_accent;
                icon = R.drawable.ic_biz_clock;
                break;
            default:
                bg = R.color.app_surface_subtle;
                fg = R.color.traveller_text_hint;
                icon = R.drawable.ic_biz_receipt;
                break;
        }
        FrameLayout circle = new FrameLayout(c);
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(ContextCompat.getColor(c, bg));
        circle.setBackground(d);
        ImageView iv = new ImageView(c);
        iv.setImageResource(icon);
        iv.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(c, fg)));
        int size = UiKit.dp(c, 30);
        circle.addView(iv, new FrameLayout.LayoutParams(size, size, Gravity.CENTER));
        circle.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        circle.setLayoutParams(new LinearLayout.LayoutParams(UiKit.dp(c, 60), UiKit.dp(c, 60)));
        return circle;
    }

    private String headline(String status, boolean paid) {
        if (paid) {
            return getString(R.string.ix_pay_headline_paid);
        }
        switch (status) {
            case "pending":
            case "processing":
                return getString(R.string.ix_pay_headline_pending);
            case "failed":
                return getString(R.string.ix_pay_headline_failed);
            case "cancelled":
            case "canceled":
                return getString(R.string.ix_pay_headline_cancelled);
            case "expired":
                return getString(R.string.ix_pay_headline_expired);
            case "refunded":
            case "partially_refunded":
                return getString(R.string.ix_pay_headline_refunded);
            default:
                return BookingText.paymentStatus(requireContext(), status);
        }
    }

    /** Dashed rule between the amount and the receipt lines. */
    private View dashedRule(Context c) {
        View dash = new View(c);
        GradientDrawable line = new GradientDrawable();
        line.setShape(GradientDrawable.LINE);
        line.setStroke(UiKit.dp(c, 1), ContextCompat.getColor(c, R.color.app_divider), UiKit.dp(c, 6), UiKit.dp(c, 5));
        dash.setBackground(line);
        dash.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, UiKit.dp(c, 3));
        lp.topMargin = UiKit.dp(c, 20);
        lp.bottomMargin = UiKit.dp(c, 14);
        dash.setLayoutParams(lp);
        return dash;
    }

    private void addLine(LinearLayout card, String label, String value) {
        if (value == null || value.isEmpty()) {
            return;
        }
        Context c = card.getContext();
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, UiKit.dp(c, 12), 0, 0);
        row.addView(UiKit.text(c, label, 12.5f, R.color.traveller_text_hint, false));
        TextView v = UiKit.text(c, value, 13.5f, R.color.traveller_text_dark, true);
        v.setGravity(Gravity.END);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        vlp.setMarginStart(UiKit.dp(c, 12));
        row.addView(v, vlp);
        card.addView(row);
    }

    /** The booking this payment is for, as one row that opens it. */
    private View bookingCard(Context c, JsonObject booking, long bookingId) {
        LinearLayout card = UiKit.groupCard(c);
        String ref = Json.str(booking, "booking_reference");
        LinearLayout row = UiKit.iconRow(c, R.drawable.ic_calendar,
                ref.isEmpty() ? getString(R.string.ix_payment_view_booking) : ref, null, false);
        LinearLayout texts = (LinearLayout) row.getChildAt(1);
        if (!ref.isEmpty()) {
            ((TextView) texts.getChildAt(0)).setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        }
        String bStatus = Json.str(booking, "status");
        String bPay = Json.str(booking, "payment_status");
        if (!bStatus.isEmpty() || !bPay.isEmpty()) {
            LinearLayout pills = UiKit.pillRow(c);
            if (!bStatus.isEmpty()) {
                UiKit.addPill(pills, BookingText.status(c, bStatus), UiKit.toneFor(bStatus));
            }
            if (!bPay.isEmpty()) {
                UiKit.addPill(pills, getString(R.string.bk_payment_prefix, BookingText.paymentStatus(c, bPay)),
                        UiKit.toneFor(bPay));
            }
            ((LinearLayout.LayoutParams) pills.getLayoutParams()).topMargin = UiKit.dp(c, 6);
            texts.addView(pills);
        }
        row.addView(UiKit.chevron(c));
        row.setContentDescription(getString(R.string.ix_payment_view_booking) + ", " + ref);
        UiKit.makeTappable(row, v -> TravellerNav.push(this, BookingDetailFragment.newInstance(bookingId)));
        card.addView(row);
        return card;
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
