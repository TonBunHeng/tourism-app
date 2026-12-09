package com.example.smarttourismapp.ui.notifications;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.smarttourismapp.data.remote.response.NotificationDto;
import com.google.gson.Gson;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class TravelNotifierTest {

    private static NotificationDto dto(long id, boolean read) {
        return new Gson().fromJson("{\"id\":" + id + ",\"read\":" + read + "}", NotificationDto.class);
    }

    @Test
    public void shouldFetch_onlyWhenCountRisesAfterBaseline() {
        assertFalse(TravelNotifier.shouldFetch(false, 0, 5));
        assertTrue(TravelNotifier.shouldFetch(true, 2, 3));
        assertFalse(TravelNotifier.shouldFetch(true, 3, 3));
        assertFalse(TravelNotifier.shouldFetch(true, 3, 1));
    }

    @Test
    public void newUnread_skipsReadAndSeenAndSortsNewestFirst() {
        List<NotificationDto> items = new ArrayList<>();
        items.add(dto(10, false));
        items.add(dto(12, true));
        items.add(dto(14, false));
        items.add(dto(13, false));
        items.add(dto(9, false));
        List<NotificationDto> out = TravelNotifier.newUnread(items, 10, 3);
        assertEquals(2, out.size());
        assertEquals(14, out.get(0).getId());
        assertEquals(13, out.get(1).getId());
    }

    @Test
    public void newUnread_capsBatchAndShowsOnlyNewestWithoutHistory() {
        List<NotificationDto> items = new ArrayList<>();
        for (long id = 1; id <= 6; id++) {
            items.add(dto(id, false));
        }
        List<NotificationDto> first = TravelNotifier.newUnread(items, 0, 3);
        assertEquals(1, first.size());
        assertEquals(6, first.get(0).getId());
        assertEquals(3, TravelNotifier.newUnread(items, 1, 3).size());
    }
}
