package com.example.smarttourismapp.ui.traveller.base;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import org.junit.Test;

public class JsonViewsTest {

    @Test
    public void label_humanizesSnakeAndCamelCase() {
        assertEquals("Temperature c", JsonViews.label("temperature_c"));
        assertEquals("Estimated price", JsonViews.label("estimatedPrice"));
    }

    @Test
    public void scalar_formatsBooleansNumbersAndNulls() {
        assertEquals("✓", JsonViews.scalar(new JsonPrimitive(true)));
        assertEquals("✗", JsonViews.scalar(new JsonPrimitive(false)));
        assertEquals("1,234", JsonViews.scalar(new JsonPrimitive(1234)));
        assertEquals("12.5", JsonViews.scalar(new JsonPrimitive(12.5)));
        assertEquals("4,100.25", JsonViews.scalar(new JsonPrimitive(4100.25)));
        assertEquals("", JsonViews.scalar(new JsonPrimitive("null")));
        assertEquals("Siem Reap", JsonViews.scalar(new JsonPrimitive(" Siem Reap ")));
    }

    @Test
    public void isEmpty_detectsBlankValuesAndContainers() {
        assertTrue(JsonViews.isEmpty(null));
        assertTrue(JsonViews.isEmpty(JsonNull.INSTANCE));
        assertTrue(JsonViews.isEmpty(new JsonPrimitive("  ")));
        assertTrue(JsonViews.isEmpty(new JsonArray()));
        assertTrue(JsonViews.isEmpty(new JsonObject()));
        assertFalse(JsonViews.isEmpty(new JsonPrimitive(0)));
        assertFalse(JsonViews.isEmpty(new JsonPrimitive("x")));
    }
}
