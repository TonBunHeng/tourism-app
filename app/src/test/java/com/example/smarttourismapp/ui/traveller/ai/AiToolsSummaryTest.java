package com.example.smarttourismapp.ui.traveller.ai;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class AiToolsSummaryTest {

    @Test
    public void emptyEnglishFieldsAreDropped() {
        assertTrue(AiToolsFragment.isEmptyField("• **Best time:** N/A"));
        assertTrue(AiToolsFragment.isEmptyField("Popular activities:"));
        assertTrue(AiToolsFragment.isEmptyField("Duration: n/a"));
    }

    @Test
    public void emptyKhmerFieldsAreDropped() {
        assertTrue(AiToolsFragment.isEmptyField("• **ពេលវេលាល្អបំផុត៖** N/A"));
        assertTrue(AiToolsFragment.isEmptyField("• សកម្មភាពពេញនិយម៖"));
    }

    @Test
    public void filledFieldsAreKept() {
        assertFalse(AiToolsFragment.isEmptyField("• **ទីតាំង៖** កែប / កំពត"));
        assertFalse(AiToolsFragment.isEmptyField("Location: Kep / Kampot"));
        assertFalse(AiToolsFragment.isEmptyField("Kampot pepper is world famous."));
    }
}
