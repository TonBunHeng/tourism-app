package com.example.smarttourismapp.data.repository;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.model.CategoryChip;
import com.example.smarttourismapp.model.Destination;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Shared in-memory repository for Cambodia destinations so bookmark state and
 * destination catalog remain consistent across Home and Explore screens.
 */
public final class DestinationRepository {

    private static volatile DestinationRepository instance;
    private final List<Destination> destinations = new ArrayList<>();

    private DestinationRepository() {
        seedDestinations();
    }

    public static DestinationRepository getInstance() {
        if (instance == null) {
            synchronized (DestinationRepository.class) {
                if (instance == null) {
                    instance = new DestinationRepository();
                }
            }
        }
        return instance;
    }

    public List<Destination> getDestinations() {
        return Collections.unmodifiableList(destinations);
    }

    public List<CategoryChip> getCategoryChips() {
        return Arrays.asList(
                new CategoryChip("All", "All (5)", 0, false),
                new CategoryChip("Historical", "Historical", R.color.traveller_dot_historical, true),
                new CategoryChip("Nature", "Nature", R.color.traveller_dot_nature, true),
                new CategoryChip("Culture", "Culture", R.color.traveller_dot_culture, true),
                new CategoryChip("Beaches", "Beaches", R.color.traveller_dot_beaches, true)
        );
    }

    private void seedDestinations() {
        destinations.clear();
        destinations.add(new Destination(
                "koh_rong",
                "Koh Rong Island",
                "Preah Sihanouk Province",
                "Beaches",
                4.8,
                "2.5k",
                "45m Catamaran",
                "45m Fast Catamaran",
                R.drawable.ic_boat,
                Arrays.asList("White Sand", "Crystal Water"),
                "Bioluminescent",
                45,
                R.drawable.img_koh_rong,
                false
        ));
        destinations.add(new Destination(
                "angkor_wat",
                "Angkor Wat Heritage",
                "Siem Reap Province",
                "Historical",
                4.9,
                "8.1k",
                "Guided Sunrise",
                "Guided Sunrise Tour",
                R.drawable.ic_badge_sunrise,
                Arrays.asList("UNESCO", "Sunrise Tour"),
                "Historical",
                37,
                R.drawable.img_angkor_wat,
                false
        ));
        destinations.add(new Destination(
                "bokor_park",
                "Bokor National Park",
                "Kampot Province",
                "Nature",
                4.7,
                "1.2k",
                "Cloud Forest",
                "Cloud Forest Trail",
                R.drawable.ic_badge_forest,
                Collections.singletonList("Mist Mountains"),
                "Hiking",
                39,
                R.drawable.img_kampot,
                false
        ));
        destinations.add(new Destination(
                "royal_palace",
                "Royal Palace Heritage",
                "Phnom Penh",
                "Culture",
                4.6,
                "3.2k",
                "10m Cyclo",
                "10m City Cyclo",
                R.drawable.ic_badge_culture,
                Arrays.asList("Silver Pagoda", "Riverfront"),
                "Culture",
                22,
                R.drawable.img_phnom_penh,
                false
        ));
    }
}
