package com.example.smarttourismapp.data.remote.response;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/**
 * A grounding source attached to an AI reply ({@code data.sources}), shown as an
 * "AI Tourism Source" card like the web chat.
 */
public class AiSource {

    @SerializedName("name")
    private String name;

    @SerializedName("name_km")
    private String nameKm;

    @SerializedName("title")
    private String title;

    @SerializedName("category")
    private String category;

    @SerializedName("type")
    private String type;

    @SerializedName("province")
    private String province;

    @SerializedName("location")
    private String location;

    @SerializedName("google_maps_url")
    private String googleMapsUrl;

    @SerializedName("website_links")
    private List<Link> websiteLinks;

    @SerializedName("picture_links")
    private List<Picture> pictureLinks;

    /** Name to show: Khmer when asked for and available, else the English name or title. */
    @Nullable
    public String getDisplayName(boolean khmer) {
        if (khmer && notBlank(nameKm)) {
            return nameKm.trim();
        }
        if (notBlank(name)) {
            return name.trim();
        }
        return notBlank(title) ? title.trim() : null;
    }

    @Nullable
    public String getCategory() {
        if (notBlank(category)) {
            return category.trim();
        }
        return notBlank(type) ? type.trim() : null;
    }

    @Nullable
    public String getPlace() {
        if (notBlank(location)) {
            return location.trim();
        }
        return notBlank(province) ? province.trim() : null;
    }

    @Nullable
    public String getGoogleMapsUrl() {
        return webUrl(googleMapsUrl);
    }

    @Nullable
    public String getWebsiteUrl() {
        if (websiteLinks == null) {
            return null;
        }
        for (Link link : websiteLinks) {
            String url = link != null ? webUrl(link.url) : null;
            if (url != null) {
                return url;
            }
        }
        return null;
    }

    @Nullable
    public String getPictureUrl() {
        if (pictureLinks == null) {
            return null;
        }
        for (Picture picture : pictureLinks) {
            String url = picture != null ? webUrl(picture.imageUrl) : null;
            if (url != null) {
                return url;
            }
        }
        return null;
    }

    @Nullable
    private static String webUrl(@Nullable String url) {
        if (url == null) {
            return null;
        }
        String clean = url.trim();
        return clean.startsWith("https://") || clean.startsWith("http://") ? clean : null;
    }

    private static boolean notBlank(@Nullable String value) {
        return value != null && !value.trim().isEmpty();
    }

    public static class Link {
        @SerializedName("url")
        String url;

        @SerializedName("title")
        String title;
    }

    public static class Picture {
        @SerializedName("image_url")
        String imageUrl;

        @SerializedName("caption")
        String caption;
    }
}
