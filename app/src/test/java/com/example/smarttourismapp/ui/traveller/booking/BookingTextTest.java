package com.example.smarttourismapp.ui.traveller.booking;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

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
}
