package com.example.smarttourismapp.model;

import androidx.annotation.ColorRes;

public class CategoryChip {
    private final long categoryId;
    private final String key;
    private final String label;
    @ColorRes
    private final int dotColorRes;
    private final boolean showDot;

    public CategoryChip(String key, String label, @ColorRes int dotColorRes, boolean showDot) {
        this(0L, key, label, dotColorRes, showDot);
    }

    public CategoryChip(long categoryId, String key, String label, @ColorRes int dotColorRes, boolean showDot) {
        this.categoryId = categoryId;
        this.key = key;
        this.label = label;
        this.dotColorRes = dotColorRes;
        this.showDot = showDot;
    }

    public long getCategoryId() {
        return categoryId;
    }

    public String getKey() {
        return key;
    }

    public String getLabel() {
        return label;
    }

    public int getDotColorRes() {
        return dotColorRes;
    }

    public boolean isShowDot() {
        return showDot;
    }
}
