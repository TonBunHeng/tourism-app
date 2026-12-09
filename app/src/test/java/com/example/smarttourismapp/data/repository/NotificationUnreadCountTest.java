package com.example.smarttourismapp.data.repository;

import static org.junit.Assert.assertEquals;

import com.google.gson.JsonParser;

import org.junit.Test;

public class NotificationUnreadCountTest {

    private static int read(String s) {
        return NotificationRepository.readUnreadCount(JsonParser.parseString(s).getAsJsonObject());
    }

    @Test
    public void readsTopLevelOrNestedCount() {
        assertEquals(4, read("{\"success\":true,\"unread_count\":4}"));
        assertEquals(7, read("{\"data\":{\"unread_count\":7}}"));
    }

    @Test
    public void clampsNegativeAndReportsMissingAsUnknown() {
        assertEquals(0, read("{\"unread_count\":-2}"));
        assertEquals(NotificationRepository.UNKNOWN_UNREAD_COUNT, read("{\"data\":{}}"));
        assertEquals(NotificationRepository.UNKNOWN_UNREAD_COUNT, NotificationRepository.readUnreadCount(null));
    }
}
