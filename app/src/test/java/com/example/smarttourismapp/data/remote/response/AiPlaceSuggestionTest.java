package com.example.smarttourismapp.data.remote.response;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;

import org.junit.Test;

/** Parses JSON the same way Retrofit does, so field names are checked against the API too. */
public class AiPlaceSuggestionTest {

    private static final Gson GSON = new Gson();

    private static AiPlaceSuggestion parse(String json) {
        return GSON.fromJson(json, AiPlaceSuggestion.class);
    }

    @Test
    public void parsesAllApiFields() {
        AiPlaceSuggestion place = parse("{"
                + "\"id\":\"angkor-wat\",\"name\":\"Angkor Wat\",\"province\":\"Siem Reap\","
                + "\"category\":\"Temple\",\"rating\":4.8,\"latitude\":13.41,\"longitude\":103.86,"
                + "\"google_maps_url\":\"https://maps.example/angkor\",\"best_time\":\"Sunrise\","
                + "\"estimated_cost_usd\":37.0}");

        assertEquals("angkor-wat", place.getId());
        assertEquals("Angkor Wat", place.getName());
        assertEquals(Double.valueOf(4.8), place.getRating());
        assertEquals(Double.valueOf(13.41), place.getLatitude());
        assertEquals("https://maps.example/angkor", place.getGoogleMapsUrl());
        assertEquals("Sunrise", place.getBestTime());
        assertEquals(Double.valueOf(37.0), place.getEstimatedCostUsd());
    }

    @Test
    public void displayName_prefersKhmerWhenRequested() {
        AiPlaceSuggestion place = parse("{\"name\":\"Angkor Wat\",\"name_km\":\"អង្គរវត្ត\"}");
        assertEquals("អង្គរវត្ត", place.getDisplayName(true));
        assertEquals("Angkor Wat", place.getDisplayName(false));
        assertEquals("Angkor Wat", place.getDisplayName());
    }

    @Test
    public void displayName_fallsBackSoCardIsNeverBlank() {
        assertEquals("Angkor Wat", parse("{\"name\":\"Angkor Wat\",\"name_km\":\"  \"}").getDisplayName(true));
        assertEquals("អង្គរវត្ត", parse("{\"name\":\"\",\"name_km\":\"អង្គរវត្ត\"}").getDisplayName(false));
        assertEquals("place-42", parse("{\"id\":\" place-42 \"}").getDisplayName());
        assertNull(parse("{}").getDisplayName());
    }

    @Test
    public void displayName_isTrimmed() {
        assertEquals("Bayon", parse("{\"name\":\"  Bayon \"}").getDisplayName());
    }

    @Test
    public void metaLine_joinsCategoryAndProvince() {
        AiPlaceSuggestion place = parse("{\"category\":\"Temple\",\"province\":\"Siem Reap\","
                + "\"province_km\":\"សៀមរាប\"}");
        assertEquals("Temple • Siem Reap", place.getMetaLine());
        assertEquals("Temple • សៀមរាប", place.getMetaLine(true));
    }

    @Test
    public void metaLine_handlesMissingParts() {
        assertEquals("Temple", parse("{\"category\":\"Temple\"}").getMetaLine());
        assertEquals("Kampot", parse("{\"province\":\"Kampot\"}").getMetaLine());
        assertEquals("Kampot", parse("{\"province\":\"Kampot\",\"province_km\":\"\"}").getMetaLine(true));
        assertNull(parse("{\"category\":\" \"}").getMetaLine());
    }

    @Test
    public void description_prefersKhmerThenEnglishThenKhmerFallback() {
        AiPlaceSuggestion both = parse("{\"description\":\"Big temple\",\"description_km\":\"ប្រាសាទធំ\"}");
        assertEquals("ប្រាសាទធំ", both.getDescription(true));
        assertEquals("Big temple", both.getDescription(false));
        assertEquals("ប្រាសាទធំ", parse("{\"description_km\":\"ប្រាសាទធំ\"}").getDescription(false));
        assertNull(parse("{}").getDescription(true));
    }

    @Test
    public void priceLine_usesPriceThenEstimatedCostThenBestTime() {
        assertEquals("Free", parse("{\"price\":\" Free \",\"estimated_cost_usd\":10}").getPriceLine());
        assertEquals("$37.50", parse("{\"estimated_cost_usd\":37.5,\"best_time\":\"Sunrise\"}").getPriceLine());
        assertEquals("Sunrise", parse("{\"estimated_cost_usd\":0,\"best_time\":\"Sunrise\"}").getPriceLine());
        assertNull(parse("{}").getPriceLine());
    }

    @Test
    public void hasRating_onlyForPositiveValues() {
        assertTrue(parse("{\"rating\":4.2}").hasRating());
        assertFalse(parse("{\"rating\":0}").hasRating());
        assertFalse(parse("{}").hasRating());
    }
}
