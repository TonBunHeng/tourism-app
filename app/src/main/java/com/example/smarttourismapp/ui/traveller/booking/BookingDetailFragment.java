package com.example.smarttourismapp.ui.traveller.booking;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.traveller.base.BaseDetailFragment;
import com.example.smarttourismapp.ui.traveller.base.Pickers;
import com.example.smarttourismapp.ui.traveller.base.TravellerNav;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.DateText;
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
        String reference = Json.str(b, "booking_reference");
        setHeaderSubtitle(reference);

        String cover = Json.str(business, "cover_image_url");
        boolean hasCover = !cover.isEmpty();
        if (hasCover) {
            content.addView(UiKit.heroImage(c, cover, 180));
        }
        content.addView(summaryCard(c, b, business, status, paymentStatus, reference, hasCover));

        LinearLayout details = detailsCard(c, b);
        if (details.getChildCount() > 0) {
            content.addView(UiKit.groupLabel(c, getString(R.string.bk_section_details), true));
            content.addView(details);
        }

        double total = Json.num(b, "total_price", "total_amount");
        double paidAmount = Json.num(b, "paid_amount");
        content.addView(UiKit.groupLabel(c, getString(R.string.bk_section_payment), true));
        content.addView(paymentCard(c, b, currency, total, paidAmount));

        String token = Json.str(b, "qr_code_token");
        boolean voucherReady = !token.isEmpty() && !BookingText.voucherVoid(status)
                && ("confirmed".equals(status) || "in_progress".equals(status) || "paid".equals(paymentStatus));
        if (voucherReady) {
            content.addView(UiKit.groupLabel(c, getString(R.string.bk_voucher_title), true));
            content.addView(voucherCard(c, token));
        }

        boolean isFinal = FINAL_STATUSES.contains(status);
        boolean canPay = !isFinal && !"refund_pending".equals(status) && !"paid".equals(paymentStatus) && total > 0;
        boolean canCancel = !isFinal && !"refund_pending".equals(status);
        boolean canRefund = paidAmount > 0 && !"refund_pending".equals(status) && !"refunded".equals(status);

        setPrimary(canPay ? getString(R.string.bk_pay_now) : null,
                canPay ? v -> TravellerNav.push(this, CheckoutFragment.newInstance(bookingId)) : null);
        if (canCancel || canRefund) {
            content.addView(UiKit.groupLabel(c, getString(R.string.ix_bk_manage), true));
            LinearLayout manage = UiKit.groupCard(c);
            if (canRefund) {
                double refundable = Json.num(b, "refundable_amount");
                String hint = refundable > 0
                        ? getString(R.string.ix_bk_refundable, Json.money(refundable, currency))
                        : getString(R.string.ix_bk_refund_sub);
                LinearLayout row = UiKit.iconRow(c, R.drawable.ic_biz_wallet, getString(R.string.bk_request_refund), hint, false);
                row.addView(UiKit.chevron(c));
                UiKit.makeTappable(row, v -> askRefund(refundable, currency));
                manage.addView(row);
            }
            if (canCancel) {
                if (canRefund) {
                    manage.addView(UiKit.groupDivider(c));
                }
                LinearLayout row = UiKit.iconRow(c, R.drawable.ic_msg_close, getString(R.string.bk_cancel_booking),
                        getString(R.string.ix_bk_cancel_sub), true);
                ((TextView) ((LinearLayout) row.getChildAt(1)).getChildAt(0))
                        .setTextColor(ContextCompat.getColor(c, R.color.app_danger));
                row.addView(UiKit.chevron(c));
                UiKit.makeTappable(row, v -> askCancel());
                manage.addView(row);
            }
            content.addView(manage);
        }
    }

    // ------------------------------------------------------------------ summary

    /**
     * What was booked, from whom, its status, then when (date, time, guests) and the reference
     * with a copy button. Lifts over the bottom of the cover photo when there is one.
     */
    private View summaryCard(Context c, JsonObject b, JsonObject business, String status,
                             String paymentStatus, String reference, boolean overCover) {
        LinearLayout card = UiKit.card(c);
        LinearLayout.LayoutParams clp = (LinearLayout.LayoutParams) card.getLayoutParams();
        clp.bottomMargin = 0;
        if (overCover) {
            clp.topMargin = -UiKit.dp(c, 44);
            clp.setMarginStart(UiKit.dp(c, 10));
            clp.setMarginEnd(UiKit.dp(c, 10));
            card.setElevation(UiKit.dp(c, 3));
        }
        int pad = UiKit.dp(c, 18);
        card.setPadding(pad, pad, pad, pad);

        String type = Json.str(b, "booking_type");
        if (!type.isEmpty()) {
            TextView kicker = UiKit.text(c, BookingText.type(c, type), 11.5f, R.color.traveller_navy, true);
            kicker.setAllCaps(true);
            kicker.setLetterSpacing(0.06f);
            card.addView(kicker);
        }
        String service = Json.str(b, "service_name");
        String businessName = Json.str(business, "name");
        boolean hasService = !service.isEmpty();
        TextView title = UiKit.text(c, hasService ? service : businessName, 19f, R.color.traveller_text_dark, true);
        title.setPadding(0, UiKit.dp(c, type.isEmpty() ? 0 : 4), 0, 0);
        card.addView(title);
        if (hasService && !businessName.isEmpty()) {
            card.addView(iconText(c, R.drawable.ic_biz_store, businessName));
        }

        LinearLayout pills = UiKit.pillRow(c);
        UiKit.addPill(pills, BookingText.status(c, status), UiKit.toneFor(status));
        if (!paymentStatus.isEmpty()) {
            UiKit.addPill(pills, getString(R.string.bk_payment_prefix, BookingText.paymentStatus(c, paymentStatus)),
                    UiKit.toneFor(paymentStatus));
        }
        ((LinearLayout.LayoutParams) pills.getLayoutParams()).topMargin = UiKit.dp(c, 12);
        card.addView(pills);

        card.addView(whenRow(c, b));

        if (!reference.isEmpty()) {
            card.addView(BookingViews.copyRow(this, getString(R.string.bk_reference), reference,
                    R.string.ix_bk_copy_reference, R.string.ix_bk_reference_copied));
        }
        return card;
    }

    /** Small icon beside hint-coloured text (the business under the title). */
    private View iconText(Context c, int icon, CharSequence text) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, UiKit.dp(c, 6), 0, 0);
        ImageView iv = new ImageView(c);
        iv.setImageResource(icon);
        iv.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(c, R.color.traveller_text_hint)));
        row.addView(iv, new LinearLayout.LayoutParams(UiKit.dp(c, 15), UiKit.dp(c, 15)));
        TextView tv = UiKit.text(c, text, 13.5f, R.color.traveller_text_hint, false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMarginStart(UiKit.dp(c, 6));
        row.addView(tv, lp);
        return row;
    }

    /** Date (or check-in / check-out), time and guests as equal tiles on a soft panel. */
    private View whenRow(Context c, JsonObject b) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setBaselineAligned(false);
        row.setBackground(UiKit.rounded(c, R.color.app_surface_subtle, 14));
        int pad = UiKit.dp(c, 12);
        row.setPadding(pad, pad, pad, pad);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = UiKit.dp(c, 16);
        row.setLayoutParams(lp);

        String time = Json.str(b, "booking_time");
        if (Json.has(b, "check_in_date")) {
            addTile(row, R.drawable.ic_calendar, getString(R.string.bk_check_in),
                    DateText.dayAndTime(c, Json.str(b, "check_in_date"), null));
            addTile(row, R.drawable.ic_calendar, getString(R.string.bk_check_out),
                    DateText.dayAndTime(c, Json.str(b, "check_out_date"), null));
        } else {
            addTile(row, R.drawable.ic_calendar, getString(R.string.bk_date),
                    DateText.dayAndTime(c, Json.str(b, "booking_date"), null));
        }
        if (!time.isEmpty()) {
            addTile(row, R.drawable.ic_biz_clock, getString(R.string.bk_time), DateText.dayAndTime(c, null, time));
        }
        int guests = Math.max(1, Json.integer(b, "number_of_guests", "guests_count"));
        addTile(row, R.drawable.ic_biz_group, getString(R.string.bk_guests),
                String.format(Locale.getDefault(), "%d", guests));
        return row;
    }

    private void addTile(LinearLayout row, int icon, String label, String value) {
        Context c = row.getContext();
        if (value == null || value.isEmpty()) {
            return;
        }
        LinearLayout tile = new LinearLayout(c);
        tile.setOrientation(LinearLayout.VERTICAL);
        LinearLayout head = new LinearLayout(c);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        ImageView iv = new ImageView(c);
        iv.setImageResource(icon);
        iv.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(c, R.color.traveller_navy)));
        head.addView(iv, new LinearLayout.LayoutParams(UiKit.dp(c, 14), UiKit.dp(c, 14)));
        TextView l = UiKit.text(c, label, 11.5f, R.color.traveller_text_hint, false);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        llp.setMarginStart(UiKit.dp(c, 5));
        head.addView(l, llp);
        tile.addView(head);
        TextView v = UiKit.text(c, value, 14f, R.color.traveller_text_dark, true);
        v.setPadding(0, UiKit.dp(c, 4), 0, 0);
        tile.addView(v);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        if (row.getChildCount() > 0) {
            tlp.setMarginStart(UiKit.dp(c, 8));
        }
        row.addView(tile, tlp);
    }

    // ------------------------------------------------------------------ details

    /** Pickup, drop-off, contact, notes and any cancellation reason; empty rows are left out. */
    private LinearLayout detailsCard(Context c, JsonObject b) {
        LinearLayout card = UiKit.groupCard(c);
        addDetail(card, R.drawable.ic_location_pin, getString(R.string.bk_pickup), Json.str(b, "pickup_location"), false);
        addDetail(card, R.drawable.ic_my_location, getString(R.string.bk_dropoff), Json.str(b, "dropoff_location"), false);
        String contact = Json.str(b, "customer_name");
        String phone = Json.str(b, "customer_phone");
        String who = contact.isEmpty() ? phone : phone.isEmpty() ? contact : contact + "\n" + phone;
        addDetail(card, R.drawable.ic_nav_profile, getString(R.string.bk_contact), who, false);
        addDetail(card, R.drawable.ic_chat_edit, getString(R.string.bk_notes), Json.str(b, "special_requests"), false);
        addDetail(card, R.drawable.ic_msg_warning, getString(R.string.bk_reason),
                Json.str(b, "cancellation_reason", "rejection_reason"), true);
        return card;
    }

    /** Icon row with the label small above the value. */
    private void addDetail(LinearLayout card, int icon, String label, String value, boolean danger) {
        if (value == null || value.trim().isEmpty()) {
            return;
        }
        Context c = card.getContext();
        if (card.getChildCount() > 0) {
            card.addView(UiKit.groupDivider(c));
        }
        LinearLayout row = UiKit.iconRow(c, icon, label, null, danger);
        LinearLayout texts = (LinearLayout) row.getChildAt(1);
        TextView labelView = (TextView) texts.getChildAt(0);
        labelView.setTextSize(12f);
        labelView.setTypeface(android.graphics.Typeface.DEFAULT);
        labelView.setTextColor(ContextCompat.getColor(c, R.color.traveller_text_hint));
        TextView v = UiKit.text(c, value.trim(), 14.5f, danger ? R.color.app_danger : R.color.traveller_text_dark, true);
        v.setPadding(0, UiKit.dp(c, 2), 0, 0);
        v.setLineSpacing(0, 1.1f);
        texts.addView(v);
        card.addView(row);
    }

    // ------------------------------------------------------------------ payment

    /** Totals, then each payment and refund as a row with its method, date and status. */
    private View paymentCard(Context c, JsonObject b, String currency, double total, double paidAmount) {
        LinearLayout card = UiKit.groupCard(c);
        LinearLayout totals = new LinearLayout(c);
        totals.setOrientation(LinearLayout.VERTICAL);
        int pad = UiKit.dp(c, 16);
        totals.setPadding(pad, UiKit.dp(c, 14), pad, UiKit.dp(c, 14));
        totals.addView(amountRow(c, getString(R.string.bk_total), Json.money(total, currency), R.color.traveller_text_dark, true));
        double remaining = Json.num(b, "remaining_balance");
        if (paidAmount > 0) {
            totals.addView(amountRow(c, getString(R.string.bk_paid), Json.money(paidAmount, currency), R.color.traveller_tag_green_text, false));
        }
        if (remaining > 0) {
            totals.addView(amountRow(c, getString(R.string.bk_remaining), Json.money(remaining, currency), R.color.msg_warning_accent, false));
        }
        card.addView(totals);

        List<JsonObject> payments = Json.list(b, "payments");
        List<JsonObject> refunds = Json.list(b, "refunds");
        if (payments.isEmpty() && refunds.isEmpty()) {
            return card;
        }
        View rule = new View(c);
        rule.setBackgroundColor(ContextCompat.getColor(c, R.color.app_divider));
        card.addView(rule, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, UiKit.dp(c, 1)));
        TextView sub = UiKit.text(c, getString(R.string.ix_bk_transactions), 11.5f, R.color.notif_section_label, true);
        sub.setAllCaps(true);
        sub.setLetterSpacing(0.06f);
        sub.setPadding(pad, UiKit.dp(c, 12), pad, 0);
        card.addView(sub);

        boolean first = true;
        for (JsonObject p : payments) {
            if (!first) {
                card.addView(UiKit.groupDivider(c));
            }
            first = false;
            String pStatus = Json.str(p, "status");
            String method = BookingText.method(c, Json.str(p, "payment_method"));
            String when = DateText.instant(c, Json.str(p, "paid_at", "created_at"));
            View row = transactionRow(c, R.drawable.ic_biz_receipt,
                    method.isEmpty() ? getString(R.string.pay_method) : method,
                    when, Json.str(p, "payment_reference"),
                    Json.money(Json.num(p, "amount"), Json.str(p, "currency").isEmpty() ? currency : Json.str(p, "currency")),
                    BookingText.paymentStatus(c, pStatus), UiKit.toneFor(pStatus));
            long paymentId = Json.id(p);
            if (paymentId > 0) {
                UiKit.makeTappable(row, v -> TravellerNav.push(this, PaymentDetailFragment.newInstance(paymentId)));
            }
            card.addView(row);
        }
        for (JsonObject r : refunds) {
            if (!first) {
                card.addView(UiKit.groupDivider(c));
            }
            first = false;
            String rStatus = Json.str(r, "status");
            card.addView(transactionRow(c, R.drawable.ic_biz_wallet,
                    getString(R.string.ix_bk_refund),
                    DateText.instant(c, Json.str(r, "processed_at", "created_at")),
                    Json.str(r, "refund_reference"),
                    Json.money(Json.num(r, "net_refund_amount", "amount"), currency),
                    BookingText.refundStatus(c, rStatus), UiKit.toneFor(rStatus)));
        }
        return card;
    }

    private View amountRow(Context c, String label, String value, int valueColor, boolean strong) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, UiKit.dp(c, strong ? 0 : 8), 0, 0);
        TextView l = UiKit.text(c, label, strong ? 14.5f : 13.5f,
                strong ? R.color.traveller_text_dark : R.color.traveller_text_hint, strong);
        row.addView(l, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(UiKit.text(c, value, strong ? 20f : 14.5f, valueColor, true));
        return row;
    }

    /** Icon, method over date and reference, amount over a status pill. */
    private View transactionRow(Context c, int icon, String title, String when, String reference,
                                String amount, String statusText, UiKit.Tone tone) {
        LinearLayout row = UiKit.iconRow(c, icon, title, when, false);
        LinearLayout texts = (LinearLayout) row.getChildAt(1);
        if (!reference.isEmpty()) {
            TextView ref = UiKit.text(c, reference, 11.5f, R.color.traveller_text_hint, false);
            ref.setTypeface(android.graphics.Typeface.MONOSPACE);
            ref.setSingleLine(true);
            ref.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            ref.setPadding(0, UiKit.dp(c, 2), 0, 0);
            texts.addView(ref);
        }
        LinearLayout end = new LinearLayout(c);
        end.setOrientation(LinearLayout.VERTICAL);
        end.setGravity(Gravity.END);
        end.addView(UiKit.text(c, amount, 15f, R.color.traveller_text_dark, true));
        TextView pill = UiKit.pill(c, statusText, tone);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        plp.topMargin = UiKit.dp(c, 6);
        end.addView(pill, plp);
        row.addView(end);
        return row;
    }

    // ------------------------------------------------------------------ voucher

    private LinearLayout voucherCard(Context c, String token) {
        LinearLayout card = UiKit.groupCard(c);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        int pad = UiKit.dp(c, 18);
        card.setPadding(pad, pad, pad, pad);
        int size = UiKit.dp(c, 180);
        Bitmap bmp = UiKit.qrBitmap(token, size);
        if (bmp != null) {
            ImageView qr = new ImageView(c);
            qr.setImageBitmap(bmp);
            GradientDrawable frame = new GradientDrawable();
            frame.setColor(0xFFFFFFFF);
            frame.setCornerRadius(UiKit.dp(c, 14));
            frame.setStroke(UiKit.dp(c, 1), ContextCompat.getColor(c, R.color.app_divider));
            qr.setBackground(frame);
            int p = UiKit.dp(c, 12);
            qr.setPadding(p, p, p, p);
            qr.setContentDescription(getString(R.string.bk_voucher_cd));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size + 2 * p, size + 2 * p);
            lp.gravity = Gravity.CENTER_HORIZONTAL;
            card.addView(qr, lp);
        }
        TextView hint = UiKit.text(c, getString(R.string.bk_voucher_hint), 13f, R.color.traveller_text_hint, false);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, UiKit.dp(c, 12), 0, 0);
        card.addView(hint);
        MaterialButton full = UiKit.button(c, getString(R.string.ix_voucher_open), false);
        ((LinearLayout.LayoutParams) full.getLayoutParams()).topMargin = UiKit.dp(c, 14);
        full.setOnClickListener(v -> TravellerNav.push(this, VoucherFragment.newInstance(bookingId)));
        card.addView(full);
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
