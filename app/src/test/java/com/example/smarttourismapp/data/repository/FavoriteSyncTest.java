package com.example.smarttourismapp.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class FavoriteSyncTest {

    @Test
    public void success_confirmsWantedState() {
        assertEquals(Boolean.TRUE, FavoriteSync.serverState(true, 201));
        assertEquals(Boolean.FALSE, FavoriteSync.serverState(false, 200));
    }

    @Test
    public void notFoundOnRemove_meansAlreadyRemoved() {
        assertEquals(Boolean.FALSE, FavoriteSync.serverState(false, 404));
    }

    @Test
    public void errors_leaveStateUnknown() {
        assertNull(FavoriteSync.serverState(true, 404));
        for (int code : new int[]{401, 403, 422, 429, 500}) {
            assertNull(FavoriteSync.serverState(true, code));
            assertNull(FavoriteSync.serverState(false, code));
        }
    }
}
