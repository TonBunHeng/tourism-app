package com.example.smarttourismapp.ui.traveller.map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class SmartMapHelpersTest {

    @Test
    public void validCoordinate_rejectsNullIslandAndOutOfRange() {
        assertTrue(SmartMapData.validCoordinate(13.41, 103.87));
        assertFalse(SmartMapData.validCoordinate(0, 0));
        assertFalse(SmartMapData.validCoordinate(91, 10));
        assertFalse(SmartMapData.validCoordinate(10, 181));
    }

    @Test
    public void inServiceArea_coversCambodiaButNotFarAwayDefaults() {
        assertTrue(SmartMapFragment.inServiceArea(11.5564, 104.9282));  // Phnom Penh
        assertTrue(SmartMapFragment.inServiceArea(13.3671, 103.8448));  // Siem Reap
        assertTrue(SmartMapFragment.inServiceArea(13.7366, 106.9849));  // Ratanakiri
        assertFalse(SmartMapFragment.inServiceArea(37.4220, -122.0841)); // emulator default, California
        assertFalse(SmartMapFragment.inServiceArea(13.7563, 100.5018)); // Bangkok
    }

    @Test
    public void classifyCategory_followsTheWebsiteKeywords() {
        assertEquals(SmartMapData.CAT_CAFE, SmartMapData.classifyCategory("Coffee Shop", "Brown", ""));
        assertEquals(SmartMapData.CAT_RESTAURANT, SmartMapData.classifyCategory("", "Khmer Kitchen", ""));
        assertEquals(SmartMapData.CAT_HOTEL, SmartMapData.classifyCategory("Guesthouse", "Sok San", ""));
        assertEquals(SmartMapData.CAT_TEMPLE, SmartMapData.classifyCategory("", "Angkor Wat", ""));
        assertEquals(SmartMapData.CAT_PARK, SmartMapData.classifyCategory("", "Kbal Spean Waterfall", ""));
        assertEquals(SmartMapData.CAT_ATTRACTION, SmartMapData.classifyCategory("Museum", "National Museum", null));
    }

    @Test
    public void classifyCategory_matchesWholeWordsOnly() {
        // "barefoot" is not a bar, "dinner" is not an inn.
        assertEquals(SmartMapData.CAT_HOTEL, SmartMapData.classifyCategory("Resort & Hotel", "Song Saa Private Island",
                "Cambodia's premier barefoot luxury private island sanctuary"));
        assertEquals(SmartMapData.CAT_PARK, SmartMapData.classifyCategory("", "Barefoot Beach", ""));
        assertEquals(SmartMapData.CAT_ATTRACTION, SmartMapData.classifyCategory("", "Dinner Show", ""));
        assertEquals(SmartMapData.CAT_RESTAURANT, SmartMapData.classifyCategory("", "Miss Wong Bar", ""));
        assertEquals(SmartMapData.CAT_HOTEL, SmartMapData.classifyCategory("", "Golden Inn", ""));
        // The name still decides between listing types, as on the website.
        assertEquals(SmartMapData.CAT_CAFE, SmartMapData.classifyCategory("Dining", "Brown Coffee Roastery BKK1", ""));
    }

    @Test
    public void classifyCategory_descriptionCannotMakeFoodOrStays() {
        assertEquals(SmartMapData.CAT_ATTRACTION, SmartMapData.classifyCategory("Local Markets & Shopping",
                "Central Market (Phsar Thmey)", "Art Deco market with silk textiles and Cambodian street food stalls."));
        assertEquals(SmartMapData.CAT_HOTEL, SmartMapData.classifyCategory("Resort & Hotel",
                "Kampot Pepper Plantation & Eco Lodge", "Pepper farm tours and traditional farm-to-table dining."));
        // Temples and parks may still come from the description.
        assertEquals(SmartMapData.CAT_TEMPLE, SmartMapData.classifyCategory("Historical Site", "Bayon",
                "Late 12th-century temple at the centre of Angkor Thom."));
    }

    @Test
    public void catalogPlace_usesProvinceCenterWithoutCoordinates() {
        JsonObject p = JsonParser.parseString(
                "{\"id\":7,\"name\":\"Bayon\",\"province\":\"Siem Reap\",\"rating\":4.8}").getAsJsonObject();
        SmartMapData.MapPlace m = SmartMapData.fromCatalogPlace(p);
        assertNotNull(m);
        assertEquals("place-7", m.id);
        assertEquals(SmartMapData.CAT_ATTRACTION, m.categoryKey);
        assertFalse(m.exactCoords);
        assertEquals(13.3633, m.lat, 1e-6);

        JsonObject nowhere = JsonParser.parseString("{\"id\":8,\"name\":\"X\"}").getAsJsonObject();
        assertNull(SmartMapData.fromCatalogPlace(nowhere));
    }

    @Test
    public void parseOverpass_readsNodesAndWayCenters() {
        String body = "{\"elements\":["
                + "{\"type\":\"node\",\"id\":1,\"lat\":13.35,\"lon\":103.85,\"tags\":{\"name\":\"Brown Coffee\",\"amenity\":\"cafe\"}},"
                + "{\"type\":\"way\",\"id\":2,\"center\":{\"lat\":13.36,\"lon\":103.86},\"tags\":{\"name\":\"Royal Garden\",\"leisure\":\"park\"}},"
                + "{\"type\":\"node\",\"id\":3,\"lat\":13.37,\"lon\":103.87,\"tags\":{\"amenity\":\"cafe\"}}"
                + "]}";
        List<SmartMapData.MapPlace> out = SmartMapData.parseOverpass(body);
        assertEquals(2, out.size());
        assertEquals(SmartMapData.CAT_CAFE, out.get(0).categoryKey);
        assertEquals("osm-way-2", out.get(1).id);
        assertEquals(SmartMapData.CAT_PARK, out.get(1).categoryKey);
        assertTrue(SmartMapData.parseOverpass("not json").isEmpty());
    }

    @Test
    public void merge_dropsOsmCopiesOfCatalogPlaces() {
        SmartMapData.MapPlace catalog = place("place-1", "Pub Street Cafe", SmartMapData.CAT_CAFE, 13.3548, 103.8548);
        SmartMapData.MapPlace copy = place("osm-node-9", "pub street cafe", SmartMapData.CAT_CAFE, 13.3550, 103.8549);
        SmartMapData.MapPlace other = place("osm-node-10", "Other Cafe", SmartMapData.CAT_CAFE, 13.3550, 103.8549);
        List<SmartMapData.MapPlace> merged = SmartMapData.merge(Arrays.asList(catalog), Arrays.asList(copy, other));
        assertEquals(2, merged.size());
        assertEquals("osm-node-10", merged.get(1).id);
    }

    @Test
    public void filter_appliesCategoryRadiusAndSearch() {
        List<SmartMapData.MapPlace> places = new ArrayList<>();
        places.add(place("a", "Angkor Wat", SmartMapData.CAT_TEMPLE, 13.4125, 103.8670));
        places.add(place("b", "Brown Coffee", SmartMapData.CAT_CAFE, 13.3550, 103.8550));
        places.add(place("c", "Royal Garden", SmartMapData.CAT_PARK, 13.3600, 103.8560));
        List<SmartMapData.Ranked> ranked = SmartMapData.rank(places, 13.3548, 103.8548);
        assertEquals("b", ranked.get(0).place.id); // nearest first

        assertEquals(1, SmartMapData.filter(ranked, SmartMapData.CAT_CAFE, 0, "").size());
        assertEquals(2, SmartMapData.filter(ranked, SmartMapData.CAT_ATTRACTION_OR_TEMPLE, 0, null).size());
        assertEquals(2, SmartMapData.filter(ranked, SmartMapData.CAT_ALL, 2, "").size()); // Angkor Wat is ~7 km
        assertEquals("a", SmartMapData.filter(ranked, SmartMapData.CAT_ALL, 0, "angkor").get(0).place.id);
    }

    @Test
    public void formatDistance_matchesWebsite() {
        assertEquals("350 m", SmartMapData.formatDistance(0.35));
        assertEquals("10 m", SmartMapData.formatDistance(0.001));
        assertEquals("4.25 km", SmartMapData.formatDistance(4.25));
        assertEquals("12.4 km", SmartMapData.formatDistance(12.43));
    }

    @Test
    public void routes_markFastestShortestAndAlternatives() throws IOException {
        String body = "{\"code\":\"Ok\",\"routes\":["
                + "{\"distance\":5000,\"duration\":600,\"geometry\":{\"coordinates\":[[103.85,13.35],[103.86,13.36]]},\"legs\":[{\"summary\":\"NR6\"}]},"
                + "{\"distance\":4000,\"duration\":900,\"geometry\":{\"coordinates\":[[103.85,13.35],[103.86,13.36]]},\"legs\":[{\"summary\":\"\"}]},"
                + "{\"distance\":6000,\"duration\":1000,\"geometry\":{\"coordinates\":[]}}]}";
        JsonArray raw = SmartRouting.parseRoutes(body);
        List<SmartRouting.Route> routes = SmartRouting.classify(raw, SmartRouting.Mode.CAR,
                SmartRouting.Provider.ROAD, false, 0);
        assertEquals(3, routes.size());
        assertTrue(routes.get(0).fastest);
        assertEquals("NR6", routes.get(0).summary);
        assertEquals(13.35, routes.get(0).points.get(0)[0], 1e-9); // lat first
        assertTrue(routes.get(1).shortest);
        assertEquals(1, routes.get(2).alternativeNumber);
    }

    @Test
    public void motorbikeIsFasterAndCustomSpeedRecomputes() throws IOException {
        JsonArray raw = SmartRouting.parseRoutes(
                "{\"code\":\"Ok\",\"routes\":[{\"distance\":30000,\"duration\":3600}]}");
        SmartRouting.Route moto = SmartRouting.classify(raw, SmartRouting.Mode.MOTORCYCLE,
                SmartRouting.Provider.ROAD, true, 0).get(0);
        assertEquals(Math.round(3600 * 0.82), moto.durationSeconds);

        SmartRouting.Result offline = SmartRouting.offline(SmartRouting.Mode.CAR, 11.5564, 104.9282, 13.3548, 103.8548);
        assertTrue(offline.offline);
        assertEquals(SmartRouting.Notice.OFFLINE, offline.notice);
        SmartRouting.Result at60 = SmartRouting.applySpeed(offline, 60);
        assertNotNull(at60);
        assertEquals(Math.round(at60.routes.get(0).distanceKm / 60 * 3600), at60.routes.get(0).durationSeconds);
        assertEquals(SmartRouting.Notice.CUSTOM_SPEED, at60.notice);
        assertEquals(offline, SmartRouting.applySpeed(offline, 0));
    }

    @Test(expected = IOException.class)
    public void parseRoutes_rejectsNoRoute() throws IOException {
        SmartRouting.parseRoutes("{\"code\":\"NoRoute\",\"routes\":[]}");
    }

    @Test
    public void recentPlaces_roundTripThroughJson() {
        List<RecentPlacesStore.Entry> in = new ArrayList<>();
        in.add(new RecentPlacesStore.Entry(place("biz-3", "Heritage Lounge", SmartMapData.CAT_RESTAURANT, 13.35, 103.85),
                RecentPlacesStore.NAVIGATED));
        List<RecentPlacesStore.Entry> out = RecentPlacesStore.decode(RecentPlacesStore.encode(in));
        assertEquals(1, out.size());
        assertEquals("biz-3", out.get(0).place.id);
        assertEquals(RecentPlacesStore.NAVIGATED, out.get(0).actionType);
        assertTrue(RecentPlacesStore.decode("{broken").isEmpty());
    }

    private static SmartMapData.MapPlace place(String id, String name, String cat, double lat, double lng) {
        return new SmartMapData.MapPlace(id, 1, id.startsWith("osm") ? SmartMapData.SOURCE_OSM : SmartMapData.SOURCE_CATALOG,
                id.startsWith("biz") ? SmartMapData.TYPE_BUSINESS : SmartMapData.TYPE_PLACE, name, cat, "", "Siem Reap",
                0, "", "", lat, lng, true, null);
    }
}
