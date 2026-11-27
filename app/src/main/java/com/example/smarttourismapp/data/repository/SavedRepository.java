package com.example.smarttourismapp.data.repository;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.model.Destination;
import com.example.smarttourismapp.model.SavedCollection;
import com.example.smarttourismapp.model.SavedPlace;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class SavedRepository {

    public static final String CATEGORY_ALL = "All";
    public static final String CATEGORY_TEMPLES = "Temples";
    public static final String CATEGORY_BEACHES = "Beaches";
    public static final String CATEGORY_ACTIVITIES = "Activities";

    private static volatile SavedRepository instance;

    private final List<SavedCollection> collections = new ArrayList<>();
    private final List<SavedPlace> savedPlaces = new ArrayList<>();

    private SavedRepository() {
        seedCollections();
        seedSavedPlaces();
    }

    public static SavedRepository getInstance() {
        if (instance == null) {
            synchronized (SavedRepository.class) {
                if (instance == null) {
                    instance = new SavedRepository();
                }
            }
        }
        return instance;
    }

    public List<SavedCollection> getCollections() {
        return Collections.unmodifiableList(collections);
    }

    public void addCollection(String title, String subtitle) {
        int index = collections.size() + 1;
        int imageRes = (index % 2 == 0) ? R.drawable.img_angkor_wat : R.drawable.img_kampot;
        collections.add(0, new SavedCollection(
                "collection_" + index,
                title,
                subtitle,
                0,
                imageRes
        ));
    }

    public List<SavedPlace> getSavedPlaces() {
        syncFromDestinationRepository();
        List<SavedPlace> active = new ArrayList<>();
        for (SavedPlace place : savedPlaces) {
            if (place.isSaved()) {
                active.add(place);
            }
        }
        return active;
    }

    public void toggleSaved(SavedPlace place) {
        boolean nextState = !place.isSaved();
        place.setSaved(nextState);
        for (Destination dest : DestinationRepository.getInstance().getDestinations()) {
            if (dest.getId().equals(place.getDestinationId())) {
                dest.setBookmarked(nextState);
                break;
            }
        }
    }

    public void setSavedByDestinationId(String destinationId, boolean saved) {
        for (SavedPlace place : savedPlaces) {
            if (place.getDestinationId().equals(destinationId)) {
                place.setSaved(saved);
            }
        }
    }

    public void syncFromDestinationRepository() {
        for (Destination dest : DestinationRepository.getInstance().getDestinations()) {
            SavedPlace existing = findByDestinationId(dest.getId());
            if (existing != null) {
                // Only override if destination was explicitly bookmarked from another screen
                if (dest.isBookmarked() && !existing.isSaved()) {
                    existing.setSaved(true);
                }
            } else if (dest.isBookmarked()) {
                String filterCategory = mapDestinationCategory(dest.getCategory());
                String badge = dest.getCategory().toUpperCase(java.util.Locale.US);
                String tag = (dest.getHighlightTag() != null && !dest.getHighlightTag().isEmpty())
                        ? dest.getHighlightTag()
                        : dest.getCategory();
                savedPlaces.add(0, new SavedPlace(
                        "saved_" + dest.getId(),
                        dest.getId(),
                        dest.getTitle(),
                        dest.getProvince(),
                        badge,
                        filterCategory,
                        tag,
                        dest.getRating(),
                        dest.getReviewCount(),
                        dest.getPricePerDay(),
                        "/ day",
                        dest.getImageResId(),
                        true
                ));
            }
        }
    }

    private SavedPlace findByDestinationId(String destinationId) {
        for (SavedPlace place : savedPlaces) {
            if (place.getDestinationId().equals(destinationId)) {
                return place;
            }
        }
        return null;
    }

    private String mapDestinationCategory(String category) {
        if ("Beaches".equalsIgnoreCase(category)) {
            return CATEGORY_BEACHES;
        }
        if ("Historical".equalsIgnoreCase(category) || "Culture".equalsIgnoreCase(category)) {
            return CATEGORY_TEMPLES;
        }
        return CATEGORY_ACTIVITIES;
    }

    private void seedCollections() {
        collections.clear();
        collections.add(new SavedCollection(
                "island_escapes",
                "Island Escapes",
                "Koh Rong & Sanloem",
                4,
                R.drawable.img_koh_rong
        ));
        collections.add(new SavedCollection(
                "temple_heritage",
                "Temple Heritage",
                "Angkor & Siem Reap",
                5,
                R.drawable.img_angkor_wat
        ));
    }

    private void seedSavedPlaces() {
        savedPlaces.clear();
        // Top 2 cards match the Save Explore screen design
        savedPlaces.add(new SavedPlace(
                "saved_koh_rong_sanloem",
                "koh_rong",
                "Koh Rong Sanloem Island",
                "Preah Sihanouk Province",
                "BEACHFRONT",
                CATEGORY_BEACHES,
                "Beach",
                4.8,
                "2.5k",
                45,
                "/ night",
                R.drawable.img_koh_rong,
                true
        ));
        savedPlaces.add(new SavedPlace(
                "saved_royal_palace",
                "royal_palace",
                "Royal Palace & Silver Pagoda",
                "Phnom Penh, Riverfront",
                "PALACE",
                CATEGORY_TEMPLES,
                "Cultural",
                4.7,
                "1.9k",
                40,
                "/ entry",
                R.drawable.img_phnom_penh,
                true
        ));
        savedPlaces.add(new SavedPlace(
                "saved_angkor_wat",
                "angkor_wat",
                "Angkor Wat Heritage",
                "Siem Reap Province",
                "TEMPLE",
                CATEGORY_TEMPLES,
                "UNESCO",
                4.9,
                "8.1k",
                37,
                "/ entry",
                R.drawable.img_angkor_wat,
                true
        ));
        savedPlaces.add(new SavedPlace(
                "saved_bayon",
                "bayon_temple",
                "Bayon Temple Faces",
                "Angkor Thom, Siem Reap",
                "TEMPLE",
                CATEGORY_TEMPLES,
                "Heritage",
                4.8,
                "4.2k",
                37,
                "/ entry",
                R.drawable.img_angkor_wat,
                true
        ));
        savedPlaces.add(new SavedPlace(
                "saved_ta_prohm",
                "ta_prohm",
                "Ta Prohm Jungle Temple",
                "Angkor Park, Siem Reap",
                "TEMPLE",
                CATEGORY_TEMPLES,
                "Historical",
                4.8,
                "3.7k",
                37,
                "/ entry",
                R.drawable.img_angkor_wat,
                true
        ));
        savedPlaces.add(new SavedPlace(
                "saved_banteay_srei",
                "banteay_srei",
                "Banteay Srei Citadel",
                "Siem Reap Province",
                "TEMPLE",
                CATEGORY_TEMPLES,
                "Cultural",
                4.7,
                "2.1k",
                25,
                "/ tour",
                R.drawable.img_angkor_wat,
                true
        ));
        savedPlaces.add(new SavedPlace(
                "saved_koh_rong_long",
                "koh_rong_long",
                "Koh Rong Long Beach",
                "Preah Sihanouk Province",
                "BEACHFRONT",
                CATEGORY_BEACHES,
                "Beach",
                4.8,
                "2.5k",
                45,
                "/ night",
                R.drawable.img_koh_rong,
                true
        ));
        savedPlaces.add(new SavedPlace(
                "saved_otres_beach",
                "otres_beach",
                "Otres Beach Retreat",
                "Sihanoukville Coast",
                "COASTAL",
                CATEGORY_BEACHES,
                "Beach",
                4.6,
                "1.4k",
                38,
                "/ night",
                R.drawable.img_koh_rong,
                true
        ));
        savedPlaces.add(new SavedPlace(
                "saved_kep_beach",
                "kep_beach",
                "Kep Seaside & Crab Market",
                "Kep Province",
                "BEACHFRONT",
                CATEGORY_BEACHES,
                "Seaside",
                4.5,
                "1.1k",
                30,
                "/ day",
                R.drawable.img_koh_rong,
                true
        ));
        savedPlaces.add(new SavedPlace(
                "saved_kampot_kayak",
                "bokor_park",
                "Kampot River Kayaking",
                "Kampot Province",
                "KAYAKING",
                CATEGORY_ACTIVITIES,
                "Adventure",
                4.7,
                "1.2k",
                28,
                "/ tour",
                R.drawable.img_kampot,
                true
        ));
        savedPlaces.add(new SavedPlace(
                "saved_kulen_trek",
                "phnom_kulen",
                "Phnom Kulen Waterfall Trek",
                "Siem Reap Province",
                "TREKKING",
                CATEGORY_ACTIVITIES,
                "Nature",
                4.8,
                "1.8k",
                39,
                "/ tour",
                R.drawable.img_cardamom,
                true
        ));
        savedPlaces.add(new SavedPlace(
                "saved_cardamom_safari",
                "cardamom_eco",
                "Cardamom Eco Safari",
                "Koh Kong Province",
                "ECO TOUR",
                CATEGORY_ACTIVITIES,
                "Wildlife",
                4.7,
                "940",
                55,
                "/ day",
                R.drawable.img_cardamom,
                true
        ));
    }
}
