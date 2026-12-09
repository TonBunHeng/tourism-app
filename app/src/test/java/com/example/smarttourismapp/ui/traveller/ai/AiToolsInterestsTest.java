package com.example.smarttourismapp.ui.traveller.ai;

import static org.junit.Assert.assertEquals;

import com.google.gson.JsonArray;

import org.junit.Test;

public class AiToolsInterestsTest {

    @Test
    public void splitInterests_trimsAndDropsBlanks() {
        JsonArray out = AiToolsFragment.splitInterests("temples, food ,  beaches;; ,");
        assertEquals(3, out.size());
        assertEquals("temples", out.get(0).getAsString());
        assertEquals("food", out.get(1).getAsString());
        assertEquals("beaches", out.get(2).getAsString());
        assertEquals(0, AiToolsFragment.splitInterests("  ").size());
    }
}
