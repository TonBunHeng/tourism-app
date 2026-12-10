package com.example.smarttourismapp.ui.traveller.account;

import static org.junit.Assert.assertEquals;

import com.example.smarttourismapp.R;

import org.junit.Test;

public class AchievementsIconTest {

    @Test
    public void mapsBackendLucideNames() {
        assertEquals(R.drawable.ic_badge_culture, AchievementsFragment.iconFor("Landmark"));
        assertEquals(R.drawable.ic_tree, AchievementsFragment.iconFor("Trees"));
        assertEquals(R.drawable.ic_ai_sparkle, AchievementsFragment.iconFor("Sparkles"));
        assertEquals(R.drawable.ic_compass, AchievementsFragment.iconFor("Compass"));
        assertEquals(R.drawable.ic_location_pin, AchievementsFragment.iconFor("MapPin"));
        assertEquals(R.drawable.ic_location_pin, AchievementsFragment.iconFor("map-pin"));
    }

    @Test
    public void unknownOrMissingFallsBackToTrophy() {
        assertEquals(R.drawable.ic_trophy, AchievementsFragment.iconFor("Award"));
        assertEquals(R.drawable.ic_trophy, AchievementsFragment.iconFor(null));
        assertEquals(R.drawable.ic_trophy, AchievementsFragment.iconFor(""));
    }
}
