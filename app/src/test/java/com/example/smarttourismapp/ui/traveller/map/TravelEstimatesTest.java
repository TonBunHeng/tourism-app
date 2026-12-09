package com.example.smarttourismapp.ui.traveller.map;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class TravelEstimatesTest {

    @Test
    public void straightLine_phnomPenhToSiemReapIsAbout230Km() {
        double km = TravelEstimates.straightLineKm(11.5564, 104.9282, 13.3671, 103.8448);
        assertEquals(233, km, 5);
        assertEquals(0, TravelEstimates.straightLineKm(11.5, 104.9, 11.5, 104.9), 1e-9);
    }

    @Test
    public void minutes_usesRoadFactorAndModeSpeedWithFloorOfOne() {
        // 10 km straight → 13 km road; car 35 km/h → 22.3 min
        assertEquals(22, TravelEstimates.minutes(10, TravelEstimates.Mode.CAR));
        // walking 4.5 km/h → 173.3 min
        assertEquals(173, TravelEstimates.minutes(10, TravelEstimates.Mode.WALK));
        assertEquals(1, TravelEstimates.minutes(0, TravelEstimates.Mode.CAR));
    }

    @Test
    public void formatDistance_switchesUnits() {
        assertEquals("850 m", TravelEstimates.formatDistance(0.847));
        assertEquals("4.2 km", TravelEstimates.formatDistance(4.21));
        assertEquals("312 km", TravelEstimates.formatDistance(311.6));
    }

    @Test
    public void formatDuration_handlesMinutesHoursAndDays() {
        assertEquals("12 min", TravelEstimates.formatDuration(12, "min", "h"));
        assertEquals("1 h 05 min", TravelEstimates.formatDuration(65, "min", "h"));
        assertEquals("2 h", TravelEstimates.formatDuration(120, "min", "h"));
        assertEquals("26 h", TravelEstimates.formatDuration(26 * 60 + 10, "min", "h"));
    }

    @Test
    public void mapsTravelMode_matchesGoogleParameters() {
        assertEquals("walking", TravelEstimates.mapsTravelMode(TravelEstimates.Mode.WALK));
        assertEquals("bicycling", TravelEstimates.mapsTravelMode(TravelEstimates.Mode.BICYCLE));
        assertEquals("two-wheeler", TravelEstimates.mapsTravelMode(TravelEstimates.Mode.MOTORCYCLE));
        assertEquals("driving", TravelEstimates.mapsTravelMode(TravelEstimates.Mode.CAR));
    }
}
