package com.example.smarttourismapp.model;

import androidx.annotation.DrawableRes;

public class SavedCollection {
    private final String id;
    private final String title;
    private final String subtitle;
    private final int spotCount;
    @DrawableRes
    private final int imageResId;

    public SavedCollection(
            String id,
            String title,
            String subtitle,
            int spotCount,
            @DrawableRes int imageResId
    ) {
        this.id = id;
        this.title = title;
        this.subtitle = subtitle;
        this.spotCount = spotCount;
        this.imageResId = imageResId;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getSubtitle() {
        return subtitle;
    }

    public int getSpotCount() {
        return spotCount;
    }

    public int getImageResId() {
        return imageResId;
    }
}
