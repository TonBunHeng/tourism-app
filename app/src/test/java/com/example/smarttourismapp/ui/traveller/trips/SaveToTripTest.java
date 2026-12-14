package com.example.smarttourismapp.ui.traveller.trips;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class SaveToTripTest {

    @Test
    public void costTakesTheFirstNumber() {
        assertEquals(8, SaveToTrip.parseCost("$8 - $16"), 0.001);
        assertEquals(10, SaveToTrip.parseCost("$10"), 0.001);
        assertEquals(2.5, SaveToTrip.parseCost("2.5 USD"), 0.001);
        assertEquals(0, SaveToTrip.parseCost("Free admission"), 0.001);
    }

    @Test
    public void durationsBecomeMinutes() {
        assertEquals(270, SaveToTrip.parseMinutes("4.5 hours"));
        assertEquals(120, SaveToTrip.parseMinutes("2-3 hours"));
        assertEquals(90, SaveToTrip.parseMinutes("1h 30m"));
        assertEquals(90, SaveToTrip.parseMinutes("1h30m"));
        assertEquals(45, SaveToTrip.parseMinutes("45 min"));
        assertEquals(150, SaveToTrip.parseMinutes("2 hours 30 minutes"));
        assertEquals(0, SaveToTrip.parseMinutes("Half day"));
    }

    @Test
    public void aiTimesBecome24Hour() {
        assertEquals("14:30 - 17:00", SaveToTrip.timeSlot24h("02:30 PM - 05:00 PM"));
        assertEquals("08:30 - 13:00", SaveToTrip.timeSlot24h("08:30 AM - 01:00 PM"));
        assertEquals("00:15", SaveToTrip.timeSlot24h("12:15 am"));
        assertEquals("12:00", SaveToTrip.timeSlot24h("12:00 PM"));
        assertEquals("09:00", SaveToTrip.timeSlot24h("9:00"));
        assertEquals("Morning", SaveToTrip.timeSlot24h(" Morning "));
    }

    @Test
    public void longTextIsCutToTheLimit() {
        String cut = SaveToTrip.cut("abcdefghij", 5);
        assertEquals(5, cut.length());
        assertEquals("abcd…", cut);
        assertEquals("abc", SaveToTrip.cut("  abc ", 5));
    }
}
