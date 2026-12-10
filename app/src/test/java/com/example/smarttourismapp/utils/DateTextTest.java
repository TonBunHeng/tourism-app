package com.example.smarttourismapp.utils;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class DateTextTest {

    /** 2026-12-10 03:45:00 UTC. */
    private static final long EXPECTED = 1796874300000L;

    @Test
    public void timestampWithoutOffsetIsReadAsUtc() {
        assertEquals(EXPECTED, DateText.epochMillis("2026-12-10 03:45:00"));
    }

    @Test
    public void isoForms_allAgree() {
        assertEquals(EXPECTED, DateText.epochMillis("2026-12-10T03:45:00Z"));
        assertEquals(EXPECTED, DateText.epochMillis("2026-12-10T03:45:00.000000Z"));
        assertEquals(EXPECTED, DateText.epochMillis("2026-12-10T10:45:00+07:00"));
    }

    @Test
    public void missingOrDateOnlyGivesMinusOne() {
        assertEquals(-1, DateText.epochMillis(null));
        assertEquals(-1, DateText.epochMillis(""));
        assertEquals(-1, DateText.epochMillis("2026-12-10"));
        assertEquals(-1, DateText.epochMillis("not a date at all"));
    }
}
