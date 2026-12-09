package com.example.smarttourismapp.ui.traveller.map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SmartMapHelpersTest {

    @Test
    public void validCoordinate_rejectsNullIslandAndOutOfRange() {
        assertTrue(SmartMapFragment.validCoordinate(13.41, 103.87));
        assertFalse(SmartMapFragment.validCoordinate(0, 0));
        assertFalse(SmartMapFragment.validCoordinate(91, 10));
        assertFalse(SmartMapFragment.validCoordinate(10, 181));
    }

    @Test
    public void businessKind_mapsCategoriesToFilters() {
        assertEquals(SmartMapFragment.FILTER_HOTELS, SmartMapFragment.businessKind("Boutique Hotel"));
        assertEquals(SmartMapFragment.FILTER_HOTELS, SmartMapFragment.businessKind("Guesthouse"));
        assertEquals(SmartMapFragment.FILTER_RESTAURANTS, SmartMapFragment.businessKind("Café & Bakery"));
        assertEquals(SmartMapFragment.FILTER_TRANSPORT, SmartMapFragment.businessKind("Tuk-tuk service"));
        assertEquals(SmartMapFragment.FILTER_OTHER, SmartMapFragment.businessKind("Spa"));
        assertEquals(SmartMapFragment.FILTER_OTHER, SmartMapFragment.businessKind(null));
    }

    @Test
    public void inServiceArea_coversCambodiaButNotFarAwayDefaults() {
        assertTrue(SmartMapFragment.inServiceArea(11.5564, 104.9282));  // Phnom Penh
        assertTrue(SmartMapFragment.inServiceArea(13.3671, 103.8448));  // Siem Reap
        assertTrue(SmartMapFragment.inServiceArea(10.6104, 103.5297));  // Sihanoukville
        assertTrue(SmartMapFragment.inServiceArea(13.7366, 106.9849));  // Ratanakiri
        assertFalse(SmartMapFragment.inServiceArea(37.4220, -122.0841)); // emulator default, California
        assertFalse(SmartMapFragment.inServiceArea(13.7563, 100.5018)); // Bangkok
    }

    @Test
    public void shouldRefreshPanel_onFirstFixAreaChangeOrRealMove() {
        org.osmdroid.util.GeoPoint pp = new org.osmdroid.util.GeoPoint(11.5564, 104.9282);
        assertTrue(SmartMapFragment.shouldRefreshPanel(null, false, pp, true));
        assertTrue(SmartMapFragment.shouldRefreshPanel(pp, false, pp, true));
        assertFalse(SmartMapFragment.shouldRefreshPanel(pp, true,
                new org.osmdroid.util.GeoPoint(11.5568, 104.9282), true)); // ~45 m
        assertTrue(SmartMapFragment.shouldRefreshPanel(pp, true,
                new org.osmdroid.util.GeoPoint(11.5600, 104.9282), true)); // ~400 m
    }
}
