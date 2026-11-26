package com.example.smarttourismapp.model;

import androidx.annotation.ColorRes;

public class CategoryChip {
    private final String key;
    private final String label;
    @ColorRes
    private final int dotColorRes;
    private final boolean showDot;

    public CategoryChip(String key, String label, @ColorRes int dotColorRes, boolean showDot) {
        this.key = key;
        this.label = label;
        this.dotColorRes = dotColorRes;
        this.showDot = showDot;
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
