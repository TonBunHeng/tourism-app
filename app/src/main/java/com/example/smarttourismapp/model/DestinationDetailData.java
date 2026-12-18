package com.example.smarttourismapp.model;

import androidx.annotation.DrawableRes;

/**
 * Types for the destination detail screen. All place content (description, tags, photos,
 * highlights) comes from the backend; nothing is hardcoded here.
 */
public final class DestinationDetailData {

    private DestinationDetailData() {
    }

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
}
