package com.example.smarttourismapp.ui.traveller.booking;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.google.gson.JsonObject;

import org.junit.Test;

public class BookingTextTest {

    @Test
    public void voucherIsVoidOnceTheBookingCannotBeAttended() {
        for (String s : new String[]{"cancelled", "Canceled", "rejected", "expired", "refund_pending", "refunded"}) {
            assertTrue(s, BookingText.voucherVoid(s));
        }
    }

    @Test
    public void voucherStaysValidForLiveBookings() {
        for (String s : new String[]{"confirmed", "in_progress", "completed", "pending_confirmation", "", null}) {
            assertFalse(String.valueOf(s), BookingText.voucherVoid(s));
        }
    }

    @Test
    public void onlyAnUnpaidLiveBookingCanBeCancelled() {
        for (String s : new String[]{"pending", "awaiting_payment", "pending_confirmation", "confirmed"}) {
            assertTrue(s, BookingText.canCancel(booking(s, "unpaid", 0)));
        }
        for (String s : new String[]{"cancelled", "completed", "rejected", "expired", "refund_pending", "refunded"}) {
            assertFalse(s, BookingText.canCancel(booking(s, "unpaid", 0)));
        }
        assertFalse(BookingText.canCancel(null));
    }

    @Test
    public void aBookingHoldingMoneyIsRefundedNotCancelled() {
        assertFalse(BookingText.canCancel(booking("confirmed", "paid", 45)));
        assertFalse(BookingText.canCancel(booking("pending", "partially_paid", 10)));
        assertTrue(BookingText.canCancel(booking("confirmed", "refunded", 45)));
    }

    private static JsonObject booking(String status, String paymentStatus, double paid) {
        JsonObject b = new JsonObject();
        b.addProperty("status", status);
        b.addProperty("payment_status", paymentStatus);
        b.addProperty("paid_amount", paid);
        return b;
    }
}
