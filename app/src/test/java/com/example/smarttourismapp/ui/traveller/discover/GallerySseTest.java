package com.example.smarttourismapp.ui.traveller.discover;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import com.google.gson.JsonObject;

import org.junit.Test;

public class GallerySseTest {

    @Test
    public void parsesFirstGalleryUpdate() {
        JsonObject o = GallerySse.parseUpdate(
                "event: gallery_update\r\ndata: {\"likes_count\":5,\"views_count\":40}\r\n\r\n");
        assertNotNull(o);
        assertEquals(5, o.get("likes_count").getAsInt());
    }

    @Test
    public void ignoresErrorEventsDataFromOtherEventsAndBadJson() {
        assertNull(GallerySse.parseUpdate("event: error\ndata: {\"message\":\"x\"}\n\n"));
        assertNull(GallerySse.parseUpdate("event: gallery_update\n\ndata: {\"likes_count\":1}\n"));
        assertNull(GallerySse.parseUpdate("event: gallery_update\ndata: not json\n"));
        assertNull(GallerySse.parseUpdate(""));
    }
}
