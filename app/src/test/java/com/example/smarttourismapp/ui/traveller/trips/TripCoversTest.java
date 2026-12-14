package com.example.smarttourismapp.ui.traveller.trips;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class TripCoversTest {

    @Test
    public void provinceNamedInDestination() {
        assertEquals(1, TripCovers.score("Siem Reap", "Siem Reap", "Bayon Temple"));
        assertEquals(1, TripCovers.score("siem reap, Cambodia", "Siem Reap", "Bayon Temple"));
        assertEquals(1, TripCovers.score("Sihanouk", "Preah Sihanouk", "Koh Rong"));
    }

    @Test
    public void shortNamesAndSpellings() {
        assertEquals(1, TripCovers.score("PP", "Phnom Penh", "Royal Palace"));
        assertEquals(1, TripCovers.score("Sihanoukville", "Preah Sihanouk", "Otres Beach"));
        assertEquals(1, TripCovers.score("Kompong Thom", "Kampong Thom", "Sambor Prei Kuk"));
    }

    @Test
    public void placeNamedInDestinationBeatsProvince() {
        assertEquals(2, TripCovers.score("Angkor Wat", "Siem Reap", "Angkor Wat"));
        assertEquals(1, TripCovers.score("Kep", "Kep", "Kep")); // too short to count as a place name
    }

    @Test
    public void unrelatedOrEmptyDoesNotMatch() {
        assertEquals(0, TripCovers.score("Kampot", "Siem Reap", "Angkor Wat"));
        assertEquals(0, TripCovers.score("", "Siem Reap", "Angkor Wat"));
        assertEquals(0, TripCovers.score("Kampong", "Kampong Cham", "Wat Nokor"));
        assertEquals(0, TripCovers.score("Ta", "Takeo", "Phnom Da"));
    }
}
