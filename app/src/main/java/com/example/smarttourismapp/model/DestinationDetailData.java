package com.example.smarttourismapp.model;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;

import com.example.smarttourismapp.R;

import java.util.Arrays;
import java.util.List;

public class DestinationDetailData {

    public static final class HighlightItem {
        @DrawableRes
        private final int iconResId;
        private final String label;

        public HighlightItem(@DrawableRes int iconResId, String label) {
            this.iconResId = iconResId;
            this.label = label;
        }

        public int getIconResId() {
            return iconResId;
        }

        public String getLabel() {
            return label;
        }
    }

    private final String shortLocation;
    private final String tagline;
    private final List<String> tags;
    private final String aboutDescription;
    private final List<Integer> galleryImages;
    private final List<HighlightItem> highlights;

    public DestinationDetailData(
            String shortLocation,
            String tagline,
            List<String> tags,
            String aboutDescription,
            List<Integer> galleryImages,
            List<HighlightItem> highlights
    ) {
        this.shortLocation = shortLocation;
        this.tagline = tagline;
        this.tags = tags;
        this.aboutDescription = aboutDescription;
        this.galleryImages = galleryImages;
        this.highlights = highlights;
    }

    public String getShortLocation() {
        return shortLocation;
    }

    public String getTagline() {
        return tagline;
    }

    public List<String> getTags() {
        return tags;
    }

    public String getAboutDescription() {
        return aboutDescription;
    }

    public List<Integer> getGalleryImages() {
        return galleryImages;
    }

    public List<HighlightItem> getHighlights() {
        return highlights;
    }

    @NonNull
    public static DestinationDetailData forDestination(
            String destinationId,
            String title,
            String province,
            String category,
            @DrawableRes int primaryImageResId
    ) {
        if ("koh_rong".equals(destinationId)) {
            return new DestinationDetailData(
                    "Sihanoukville",
                    "Crystal clear water and pristine beaches.",
                    Arrays.asList("Beach", "Island", "Nature"),
                    "Koh Rong Island is one of Cambodia's most beautiful islands, known for its crystal clear water, white sandy beaches and relaxed island life. It's the perfect place to escape the busy city and enjoy nature, sea, and adventure.",
                    Arrays.asList(primaryImageResId, R.drawable.img_kampot, R.drawable.img_cardamom),
                    Arrays.asList(
                            new HighlightItem(R.drawable.ic_hl_beach, "Beach"),
                            new HighlightItem(R.drawable.ic_hl_snorkel, "Snorkeling"),
                            new HighlightItem(R.drawable.ic_hl_waves, "Island Hopping"),
                            new HighlightItem(R.drawable.ic_hl_sun, "Sunset")
                    )
            );
        } else if ("angkor_wat".equals(destinationId)) {
            return new DestinationDetailData(
                    "Siem Reap",
                    "Ancient Khmer architecture and golden sunrise views.",
                    Arrays.asList("UNESCO", "Heritage", "Historical"),
                    "Angkor Wat is Cambodia's iconic 12th-century temple complex surrounded by tranquil moats and lush jungle. Explore intricate sandstone bas-reliefs, soaring lotus towers, and unforgettable sunrise reflections.",
                    Arrays.asList(primaryImageResId, R.drawable.img_phnom_penh, R.drawable.img_cardamom),
                    Arrays.asList(
                            new HighlightItem(R.drawable.ic_hl_temple, "Temples"),
                            new HighlightItem(R.drawable.ic_hl_sun, "Sunrise"),
                            new HighlightItem(R.drawable.ic_hl_camera, "Photo Spots"),
                            new HighlightItem(R.drawable.ic_hl_mountain, "Guided Walk")
                    )
            );
        } else if ("bokor_park".equals(destinationId) || "kampot_bokor".equals(destinationId)) {
            return new DestinationDetailData(
                    "Kampot",
                    "Misty mountain plateaus, waterfalls, and cloud forests.",
                    Arrays.asList("Mountains", "Waterfall", "Nature"),
                    "Bokor National Park blends cool highland breezes with scenic coastal vistas. Discover cloud-wrapped cliffs, lush tropical forest trails, cascading waterfalls, and historic hilltop viewpoints.",
                    Arrays.asList(primaryImageResId, R.drawable.img_cardamom, R.drawable.img_koh_rong),
                    Arrays.asList(
                            new HighlightItem(R.drawable.ic_hl_mountain, "Hiking"),
                            new HighlightItem(R.drawable.ic_hl_waves, "Waterfalls"),
                            new HighlightItem(R.drawable.ic_hl_camera, "Cliff Views"),
                            new HighlightItem(R.drawable.ic_hl_sun, "Cool Breeze")
                    )
            );
        } else if ("royal_palace".equals(destinationId)) {
            return new DestinationDetailData(
                    "Phnom Penh",
                    "Gilded Khmer spires along the vibrant riverfront.",
                    Arrays.asList("Culture", "Palace", "Riverfront"),
                    "The Royal Palace Heritage complex showcases classical Khmer architecture, manicured royal gardens, and the renowned Silver Pagoda right beside the Mekong and Tonle Sap riverfront promenade.",
                    Arrays.asList(primaryImageResId, R.drawable.img_angkor_wat, R.drawable.img_kampot),
                    Arrays.asList(
                            new HighlightItem(R.drawable.ic_hl_temple, "Palace"),
                            new HighlightItem(R.drawable.ic_hl_camera, "Architecture"),
                            new HighlightItem(R.drawable.ic_hl_waves, "Riverfront"),
                            new HighlightItem(R.drawable.ic_hl_sun, "Evening Walk")
                    )
            );
        }

        return new DestinationDetailData(
                province,
                "Discover authentic Cambodian scenery and local experiences.",
                Arrays.asList(category, "Cambodia", "Explore"),
                title + " offers an unforgettable blend of local culture, scenic landscapes, and curated daily travel experiences across " + province + ".",
                Arrays.asList(primaryImageResId, R.drawable.img_angkor_wat, R.drawable.img_koh_rong),
                Arrays.asList(
                        new HighlightItem(R.drawable.ic_hl_camera, "Sightseeing"),
                        new HighlightItem(R.drawable.ic_hl_temple, "Culture"),
                        new HighlightItem(R.drawable.ic_hl_mountain, "Nature"),
                        new HighlightItem(R.drawable.ic_hl_sun, "Sunset")
                )
        );
    }
}
