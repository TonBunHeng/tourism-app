package com.example.smarttourismapp.model;

import androidx.annotation.DrawableRes;

import com.example.smarttourismapp.R;

import java.util.Collections;

public class SavedPlace {
    private final String id;
    private final String destinationId;
    private final String title;
    private final String location;
    private final String badgeLabel;
    private final String filterCategory;
    private final String tagLabel;
    private final double rating;
    private final String reviewCount;
    private final int price;
    private final String priceUnit;
    @DrawableRes
    private final int imageResId;
    private final String imageUrl;
    private boolean saved;
    /** Server favorite id (0 for local-only saves); needed to toggle "visited". */
    private long favoriteId;
    private boolean visited;

    public SavedPlace(
            String id,
            String destinationId,
            String title,
            String location,
            String badgeLabel,
            String filterCategory,
            String tagLabel,
            double rating,
            String reviewCount,
            int price,
            String priceUnit,
            @DrawableRes int imageResId,
            boolean saved
    ) {
        this(id, destinationId, title, location, badgeLabel, filterCategory, tagLabel,
                rating, reviewCount, price, priceUnit, imageResId, null, saved);
    }

    public SavedPlace(
            String id,
            String destinationId,
            String title,
            String location,
            String badgeLabel,
            String filterCategory,
            String tagLabel,
            double rating,
            String reviewCount,
            int price,
            String priceUnit,
            @DrawableRes int imageResId,
            String imageUrl,
            boolean saved
    ) {
        this.id = id;
        this.destinationId = destinationId;
        this.title = title;
        this.location = location;
        this.badgeLabel = badgeLabel;
        this.filterCategory = filterCategory;
        this.tagLabel = tagLabel;
        this.rating = rating;
        this.reviewCount = reviewCount;
        this.price = price;
        this.priceUnit = priceUnit;
        this.imageResId = imageResId;
        this.imageUrl = imageUrl;
        this.saved = saved;
    }

    public String getId() {
        return id;
    }

    public String getDestinationId() {
        return destinationId;
    }

    public String getTitle() {
        return title;
    }

    public String getLocation() {
        return location;
    }

    public String getBadgeLabel() {
        return badgeLabel;
    }

    public String getFilterCategory() {
        return filterCategory;
    }

    public String getTagLabel() {
        return tagLabel;
    }

    public double getRating() {
        return rating;
    }

    public String getReviewCount() {
        return reviewCount;
    }

    public int getPrice() {
        return price;
    }

    public String getPriceUnit() {
        return priceUnit;
    }

    public int getImageResId() {
        return imageResId;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public boolean isSaved() {
        return saved;
    }

    public void setSaved(boolean saved) {
        this.saved = saved;
    }

    public Destination toDestination() {
        String mappedCategory;
        if ("Beaches".equalsIgnoreCase(filterCategory)) {
            mappedCategory = "Beaches";
        } else if ("Temples".equalsIgnoreCase(filterCategory)) {
            mappedCategory = "Culture";
        } else {
            mappedCategory = "Nature";
        }
        long remoteId = 0L;
        try {
            remoteId = Long.parseLong(destinationId);
        } catch (NumberFormatException ignored) {
        }
        return new Destination(
                destinationId,
                remoteId,
                title,
                location,
                mappedCategory,
                rating,
                reviewCount,
                tagLabel,
                tagLabel,
                R.drawable.ic_location_pin,
                Collections.singletonList(tagLabel),
                tagLabel,
                price,
                imageResId,
                imageUrl,
                null,
                null,
                null,
                null,
                saved
        );
    }

    public long getFavoriteId() {
        return favoriteId;
    }

    public void setFavoriteId(long favoriteId) {
        this.favoriteId = favoriteId;
    }

    public boolean isVisited() {
        return visited;
    }

    public void setVisited(boolean visited) {
        this.visited = visited;
    }
}
