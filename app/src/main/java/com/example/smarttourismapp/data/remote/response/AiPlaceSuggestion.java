package com.example.smarttourismapp.data.remote.response;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * Place/destination object returned inside an AI chat reply
 * (data.recommendations[] / data.related_places[]).
 *
 * The backend sends every place field it knows about, so all values are optional and the UI has
 * to cope with missing keys instead of assuming a complete record.
 */
public class AiPlaceSuggestion {

    @SerializedName("id")
    private String id;

    @SerializedName("name")
    private String name;

    /** Khmer variant of {@link #name}; the backend keeps name/province/description in English. */
    @SerializedName("name_km")
    private String nameKm;

    @SerializedName("province")
    private String province;

    @SerializedName("province_km")
    private String provinceKm;

    @SerializedName("category")
    private String category;

    @SerializedName("description")
    private String description;

    @SerializedName("description_km")
    private String descriptionKm;

    @SerializedName("price")
    private String price;

    @SerializedName("currency")
    private String currency;

    @SerializedName("best_time")
    private String bestTime;

    @SerializedName("estimated_cost_usd")
    private Double estimatedCostUsd;

    @SerializedName("rating")
    private Double rating;

    @SerializedName("latitude")
    private Double latitude;

    @SerializedName("longitude")
    private Double longitude;

    @SerializedName("google_maps_url")
    private String googleMapsUrl;

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getProvince() {
        return province;
    }

    public String getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public String getPrice() {
        return price;
    }

    public String getCurrency() {
        return currency;
    }

    public String getBestTime() {
        return bestTime;
    }

    public Double getEstimatedCostUsd() {
        return estimatedCostUsd;
    }

    public Double getRating() {
        return rating;
    }

    public Double getLatitude() {
        return latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public String getGoogleMapsUrl() {
        return googleMapsUrl;
    }

    public boolean hasRating() {
        return rating != null && rating > 0.0;
    }

    /**
     * Card title fallback chain so a card is never rendered blank.
     */
    @Nullable
    public String getDisplayName() {
        return getDisplayName(false);
    }

    /**
     * @param khmer use the Khmer variants when the app is running in Khmer
     */
    @Nullable
    public String getDisplayName(boolean khmer) {
        if (khmer && isNotBlank(nameKm)) {
            return nameKm.trim();
        }
        if (isNotBlank(name)) {
            return name.trim();
        }
        if (isNotBlank(nameKm)) {
            return nameKm.trim();
        }
        return isNotBlank(id) ? id.trim() : null;
    }

    /**
     * "Historical Temple • Siem Reap" style subtitle built from whatever fields exist.
     */
    @Nullable
    public String getMetaLine() {
        return getMetaLine(false);
    }

    @Nullable
    public String getMetaLine(boolean khmer) {
        String location = khmer && isNotBlank(provinceKm) ? provinceKm : province;
        StringBuilder builder = new StringBuilder();
        if (isNotBlank(category)) {
            builder.append(category.trim());
        }
        if (isNotBlank(location)) {
            if (builder.length() > 0) {
                builder.append(" • ");
            }
            builder.append(location.trim());
        }
        return builder.length() > 0 ? builder.toString() : null;
    }

    @Nullable
    public String getDescription(boolean khmer) {
        if (khmer && isNotBlank(descriptionKm)) {
            return descriptionKm.trim();
        }
        if (isNotBlank(description)) {
            return description.trim();
        }
        return isNotBlank(descriptionKm) ? descriptionKm.trim() : null;
    }

    /**
     * Price/best-time footer; returns null when the backend sent neither.
     */
    @Nullable
    public String getPriceLine() {
        if (isNotBlank(price)) {
            return price.trim();
        }
        if (estimatedCostUsd != null && estimatedCostUsd > 0.0) {
            return String.format(java.util.Locale.US, "$%.2f", estimatedCostUsd);
        }
        if (isNotBlank(bestTime)) {
            return bestTime.trim();
        }
        return null;
    }

    private static boolean isNotBlank(@Nullable String value) {
        return value != null && !value.trim().isEmpty();
    }
}
