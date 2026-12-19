package com.example.smarttourismapp.ui.traveller.booking;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.google.gson.JsonNull;
import com.google.gson.JsonObject;

import org.junit.Test;

public class CardFormTest {

    private static final String RETURN = "http://localhost:5175/payment/result?booking_id=7&tran_id=AV1";

    @Test
    public void sendsSignedValuesUnchanged() {
        JsonObject p = new JsonObject();
        p.addProperty("hash", "a+b/c==");
        p.addProperty("firstname", "Sok ");
        p.addProperty("email", "");
        p.add("phone", JsonNull.INSTANCE);
        assertEquals("hash=a%2Bb%2Fc%3D%3D&firstname=Sok+&email=&phone=", CardForm.encode(p));
    }

    @Test
    public void recognisesTheReturnPageWithAnyQuery() {
        assertTrue(CardForm.samePage(RETURN, RETURN));
        assertTrue(CardForm.samePage("http://localhost:5175/payment/result/?status=0", RETURN));
    }

    @Test
    public void otherPagesAreNotTheReturnPage() {
        assertFalse(CardForm.samePage("https://checkout-sandbox.payway.com.kh/pay?u=" + RETURN, RETURN));
        assertFalse(CardForm.samePage("http://localhost:5175/payment/result-x", RETURN));
        assertFalse(CardForm.samePage(null, RETURN));
        assertFalse(CardForm.samePage("", ""));
        assertFalse(CardForm.samePage(RETURN, null));
    }
}
