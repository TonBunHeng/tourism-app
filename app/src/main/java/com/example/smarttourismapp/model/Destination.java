package com.example.smarttourismapp.model;

import androidx.annotation.DrawableRes;

import java.util.List;

public class Destination {
    private final String id;
    private final long remoteId;
    private final String title;
    private final String province;
    private final String category;
    private final long categoryId;
    private final String rawCategoryName;
    private final double rating;
    private final String reviewCount;
    private final String transportListLabel;
    private final String transportGridLabel;
    @DrawableRes
    private final int overlayIconResId;
    private final List<String> tags;
    private final String highlightTag;
    private final int pricePerDay;
    private final String priceLabel;
    @DrawableRes
    private final int imageResId;
    private final String imageUrl;
    private final String description;
    private final String address;
    private final String bestTime;
    private final String duration;
    private final String coordinates;
    private final double latitude;
    private final double longitude;
    private boolean bookmarked;

    public Destination(
            String id,
            String title,
            String province,
            String category,
            double rating,
            String reviewCount,
            String transportListLabel,
            String transportGridLabel,
            @DrawableRes int overlayIconResId,
            List<String> tags,
            String highlightTag,
            int pricePerDay,
            @DrawableRes int imageResId,
            boolean bookmarked
    ) {
        this(id, 0L, title, province, category, 0L, category, rating, reviewCount,
                transportListLabel, transportGridLabel, overlayIconResId,
                tags, highlightTag, pricePerDay, "$" + pricePerDay, imageResId,
                null, null, null, null, null, null, 0.0, 0.0, bookmarked);
    }

    public Destination(
            String id,
            long remoteId,
            String title,
            String province,
            String category,
            double rating,
            String reviewCount,
            String transportListLabel,
            String transportGridLabel,
            @DrawableRes int overlayIconResId,
            List<String> tags,
            String highlightTag,
            int pricePerDay,
            @DrawableRes int imageResId,
            String imageUrl,
            String description,
            String bestTime,
            String duration,
            String coordinates,
            boolean bookmarked
    ) {
        this(id, remoteId, title, province, category, 0L, category, rating, reviewCount,
                transportListLabel, transportGridLabel, overlayIconResId,
                tags, highlightTag, pricePerDay, "$" + pricePerDay, imageResId,
                imageUrl, description, null, bestTime, duration, coordinates, 0.0, 0.0, bookmarked);
    }

    public Destination(
            String id,
            long remoteId,
            String title,
            String province,
            String category,
            long categoryId,
            String rawCategoryName,
            double rating,
            String reviewCount,
            String transportListLabel,
            String transportGridLabel,
            @DrawableRes int overlayIconResId,
            List<String> tags,
            String highlightTag,
            int pricePerDay,
            String priceLabel,
            @DrawableRes int imageResId,
            String imageUrl,
            String description,
            String address,
            String bestTime,
            String duration,
            String coordinates,
            double latitude,
            double longitude,
            boolean bookmarked
    ) {
        this.id = id;
        this.remoteId = remoteId;
        this.title = title;
        this.province = province;
        this.category = category;
        this.categoryId = categoryId;
        this.rawCategoryName = rawCategoryName;
        this.rating = rating;
        this.reviewCount = reviewCount;
        this.transportListLabel = transportListLabel;
        this.transportGridLabel = transportGridLabel;
        this.overlayIconResId = overlayIconResId;
        this.tags = tags;
        this.highlightTag = highlightTag;
        this.pricePerDay = pricePerDay;
        this.priceLabel = priceLabel;
        this.imageResId = imageResId;
        this.imageUrl = imageUrl;
        this.description = description;
        this.address = address;
        this.bestTime = bestTime;
        this.duration = duration;
        this.coordinates = coordinates;
        this.latitude = latitude;
        this.longitude = longitude;
        this.bookmarked = bookmarked;
    }

    public String getId() {
        return id;
    }

    public long getRemoteId() {
        return remoteId;
    }

    public String getTitle() {
        return title;
    }

    public String getProvince() {
        return province;
    }

    public String getCategory() {
        return category;
    }

    public long getCategoryId() {
        return categoryId;
    }

    public String getRawCategoryName() {
        return rawCategoryName;
    }

    public double getRating() {
        return rating;
    }

    public String getReviewCount() {
        return reviewCount;
    }

    public String getTransportListLabel() {
        return transportListLabel;
    }

    public String getTransportGridLabel() {
        return transportGridLabel;
    }

    public int getOverlayIconResId() {
        return overlayIconResId;
    }

    public List<String> getTags() {
        return tags;
    }

    public String getHighlightTag() {
        return highlightTag;
    }

    public int getPricePerDay() {
        return pricePerDay;
    }

    public String getPriceLabel() {
        return priceLabel;
    }

    public int getImageResId() {
        return imageResId;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public String getDescription() {
        return description;
    }

    public String getAddress() {
        return address;
    }

    public String getBestTime() {
        return bestTime;
    }

    public String getDuration() {
        return duration;
    }

    public String getCoordinates() {
        return coordinates;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public boolean isBookmarked() {
        return bookmarked;
    }

    public void setBookmarked(boolean bookmarked) {
        this.bookmarked = bookmarked;
    }
}
