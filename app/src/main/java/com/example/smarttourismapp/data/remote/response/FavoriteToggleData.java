package com.example.smarttourismapp.data.remote.response;

import com.google.gson.annotations.SerializedName;

public class FavoriteToggleData {
    @SerializedName("place_id")
    private long placeId;

    @SerializedName("is_favorite")
    private boolean isFavorite;

    @SerializedName("favorite")
    private FavoriteDto favorite;

    public long getPlaceId() {
        return placeId;
    }

    public boolean isFavorite() {
        return isFavorite;
    }

    public FavoriteDto getFavorite() {
        return favorite;
    }
}
