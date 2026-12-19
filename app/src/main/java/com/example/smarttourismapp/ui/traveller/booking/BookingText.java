package com.example.smarttourismapp.ui.traveller.booking;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.utils.Json;

import java.util.Locale;

/**
 * Translated labels for the booking, payment and refund codes the API sends, shared by the
 * bookings list, payment history and booking detail. Unknown codes are humanized.
 */
final class BookingText {

    private BookingText() {
    }

    /** Booking status ({@code confirmed}, {@code awaiting_payment}, …). */
    @NonNull
    static String status(@NonNull Context c, @Nullable String raw) {
        switch (key(raw)) {
            case "pending": return c.getString(R.string.bk_status_pending);
            case "awaiting_payment": return c.getString(R.string.ix_bk_status_awaiting_payment);
            case "pending_confirmation": return c.getString(R.string.ix_bk_status_pending_confirmation);
            case "confirmed": return c.getString(R.string.bk_status_confirmed);
            case "in_progress": return c.getString(R.string.ix_bk_status_in_progress);
            case "completed": return c.getString(R.string.bk_status_completed);
            case "cancelled":
            case "canceled": return c.getString(R.string.bk_status_cancelled);
            case "rejected": return c.getString(R.string.ix_bk_status_rejected);
            case "expired": return c.getString(R.string.ix_pay_status_expired);
            case "refund_pending": return c.getString(R.string.ix_bk_status_refund_pending);
            case "refunded": return c.getString(R.string.ix_pay_status_refunded);
            default: return Json.humanize(raw);
        }
    }

    /** Payment status, of a booking or of one payment ({@code paid}, {@code unpaid}, …). */
    @NonNull
    static String paymentStatus(@NonNull Context c, @Nullable String raw) {
        switch (key(raw)) {
            case "paid": return c.getString(R.string.ix_pay_status_paid);
            case "unpaid": return c.getString(R.string.ix_pay_status_unpaid);
            case "pending": return c.getString(R.string.ix_pay_status_pending);
            case "processing": return c.getString(R.string.ix_pay_status_processing);
            case "partially_paid": return c.getString(R.string.ix_pay_status_partially_paid);
            case "cancelled":
            case "canceled": return c.getString(R.string.ix_pay_status_cancelled);
            case "failed": return c.getString(R.string.ix_pay_status_failed);
            case "expired": return c.getString(R.string.ix_pay_status_expired);
            case "refund_pending": return c.getString(R.string.ix_bk_status_refund_pending);
            case "refunded": return c.getString(R.string.ix_pay_status_refunded);
            case "partially_refunded": return c.getString(R.string.ix_pay_status_partial_refund);
            default: return Json.humanize(raw);
        }
    }

    /** Refund status ({@code pending}, {@code approved}, {@code rejected}, {@code processed}). */
    @NonNull
    static String refundStatus(@NonNull Context c, @Nullable String raw) {
        switch (key(raw)) {
            case "pending": return c.getString(R.string.ix_pay_status_pending);
            case "approved": return c.getString(R.string.ix_refund_status_approved);
            case "rejected": return c.getString(R.string.ix_bk_status_rejected);
            case "processed": return c.getString(R.string.ix_pay_status_refunded);
            default: return Json.humanize(raw);
        }
    }

    /** Payment method ({@code abapay_khqr} → "ABA KHQR"). */
    @NonNull
    static String method(@NonNull Context c, @Nullable String raw) {
        String m = key(raw);
        if (m.isEmpty()) {
            return "";
        }
        if (m.contains("khqr")) {
            return c.getString(R.string.pay_method_khqr);
        }
        if (m.contains("card")) {
            return c.getString(R.string.pay_method_card);
        }
        StringBuilder out = new StringBuilder();
        for (String word : m.split("[_\\s-]+")) {
            if (word.isEmpty()) {
                continue;
            }
            if (out.length() > 0) {
                out.append(' ');
            }
            boolean acronym = word.equals("aba") || word.equals("qr") || word.equals("id");
            out.append(acronym ? word.toUpperCase(Locale.US)
                    : Character.toUpperCase(word.charAt(0)) + word.substring(1));
        }
        return out.toString();
    }

    /** Booking type ({@code hotel}, {@code tour}, …). */
    @NonNull
    static String type(@NonNull Context c, @Nullable String raw) {
        switch (key(raw)) {
            case "hotel": return c.getString(R.string.ix_bk_type_hotel);
            case "restaurant": return c.getString(R.string.ix_bk_type_restaurant);
            case "tour": return c.getString(R.string.ix_bk_type_tour);
            case "guide": return c.getString(R.string.ix_bk_type_guide);
            case "transport": return c.getString(R.string.ix_bk_type_transport);
            case "attraction": return c.getString(R.string.ix_bk_type_attraction);
            case "destination": return c.getString(R.string.ix_bk_type_destination);
            default: return Json.humanize(raw);
        }
    }

    /**
     * Whether a booking in this status can no longer be entered with its voucher (cancelled,
     * rejected, expired or refunded), even if it was paid.
     */
    static boolean voucherVoid(@Nullable String status) {
        switch (key(status)) {
            case "cancelled":
            case "canceled":
            case "rejected":
            case "expired":
            case "refund_pending":
            case "refunded":
                return true;
            default:
                return false;
        }
    }

    /**
     * Whether this booking has an entry voucher to show: it has a QR token, is not void, and is
     * confirmed, under way or paid. The backend's {@code tickets=1} filter uses the same rule.
     */
    static boolean voucherReady(@Nullable com.google.gson.JsonObject booking) {
        if (booking == null) {
            return false;
        }
        String status = key(Json.str(booking, "status"));
        return !Json.str(booking, "qr_code_token").isEmpty() && !voucherVoid(status)
                && ("confirmed".equals(status) || "in_progress".equals(status)
                || "paid".equals(key(Json.str(booking, "payment_status"))));
    }

    /**
     * Whether the traveller can cancel this booking themselves. The API refuses once money is
     * held for it: a paid booking is cancelled by requesting a refund instead.
     */
    static boolean canCancel(@Nullable com.google.gson.JsonObject booking) {
        if (booking == null) {
            return false;
        }
        switch (key(Json.str(booking, "status"))) {
            case "cancelled":
            case "canceled":
            case "completed":
            case "rejected":
            case "expired":
            case "refund_pending":
            case "refunded":
                return false;
            default:
                return Json.num(booking, "paid_amount") <= 0
                        || "refunded".equals(key(Json.str(booking, "payment_status")));
        }
    }

    @NonNull
    private static String key(@Nullable String raw) {
        return raw == null ? "" : raw.trim().toLowerCase(Locale.US);
    }
}
