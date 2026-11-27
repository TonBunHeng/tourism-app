package com.example.smarttourismapp.model;

import androidx.annotation.DrawableRes;

import java.util.List;

public class Destination {
    private final String id;
    private final String title;
    private final String province;
    private final String category;
    private final double rating;
    private final String reviewCount;
    private final String transportListLabel;
    private final String transportGridLabel;
    @DrawableRes
    private final int overlayIconResId;
    private final List<String> tags;
    private final String highlightTag;
    private final int pricePerDay;
    @DrawableRes
    private final int imageResId;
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
        this.id = id;
        this.title = title;
        this.province = province;
        this.category = category;
        this.rating = rating;
        this.reviewCount = reviewCount;
        this.transportListLabel = transportListLabel;
        this.transportGridLabel = transportGridLabel;
        this.overlayIconResId = overlayIconResId;
        this.tags = tags;
        this.highlightTag = highlightTag;
        this.pricePerDay = pricePerDay;
        this.imageResId = imageResId;
        this.bookmarked = bookmarked;
    }

    public String getId() {
        return id;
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

    public int getImageResId() {
        return imageResId;
    }

    public boolean isBookmarked() {
        return bookmarked;
    }

    public void setBookmarked(boolean bookmarked) {
        this.bookmarked = bookmarked;
    }
}
