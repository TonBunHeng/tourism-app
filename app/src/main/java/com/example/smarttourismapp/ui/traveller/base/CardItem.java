package com.example.smarttourismapp.ui.traveller.base;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.JsonObject;

/** One row of a traveller list screen, keeping the source JSON for click handling. */
public final class CardItem {

    public final long id;
    @NonNull
    public final String title;
    @NonNull
    public final String subtitle;
    @NonNull
    public final String meta;
    @NonNull
    public final String value;
    @NonNull
    public final String badge;
    @NonNull
    public final UiKit.Tone badgeTone;
    @Nullable
    public final String imageUrl;
    /** Hide the image column (e.g. payments, achievements without artwork). */
    public final boolean showImage;
    /** Small icon before the meta line (0 = none). */
    public final int metaIcon;
    @NonNull
    public final JsonObject source;

    private CardItem(Builder b) {
        this.id = b.id;
        this.title = b.title;
        this.subtitle = b.subtitle;
        this.meta = b.meta;
        this.value = b.value;
        this.badge = b.badge;
        this.badgeTone = b.badgeTone;
        this.imageUrl = b.imageUrl;
        this.showImage = b.showImage;
        this.metaIcon = b.metaIcon;
        this.source = b.source;
    }

    public static Builder of(long id, @NonNull JsonObject source) {
        return new Builder(id, source);
    }

    public static final class Builder {
        private final long id;
        private final JsonObject source;
        private String title = "";
        private String subtitle = "";
        private String meta = "";
        private String value = "";
        private String badge = "";
        private UiKit.Tone badgeTone = UiKit.Tone.NEUTRAL;
        private String imageUrl;
        private boolean showImage = true;
        private int metaIcon;

        private Builder(long id, JsonObject source) {
            this.id = id;
            this.source = source;
        }

        public Builder title(@Nullable String v) {
            title = v == null ? "" : v;
            return this;
        }

        public Builder subtitle(@Nullable String v) {
            subtitle = v == null ? "" : v;
            return this;
        }

        public Builder meta(@Nullable String v) {
            meta = v == null ? "" : v;
            return this;
        }

        public Builder value(@Nullable String v) {
            value = v == null ? "" : v;
            return this;
        }

        public Builder badge(@Nullable String v, @NonNull UiKit.Tone tone) {
            badge = v == null ? "" : v;
            badgeTone = tone;
            return this;
        }

        public Builder image(@Nullable String url) {
            imageUrl = url;
            return this;
        }

        public Builder metaIcon(int drawableRes) {
            metaIcon = drawableRes;
            return this;
        }

        public Builder noImage() {
            showImage = false;
            return this;
        }

        public CardItem build() {
            return new CardItem(this);
        }
    }
}
