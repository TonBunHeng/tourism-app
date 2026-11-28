package com.example.smarttourismapp.data.remote.response;

import com.google.gson.annotations.SerializedName;

public class FavoriteDto {
    @SerializedName("id")
    private long id;

    @SerializedName("user_id")
    private long userId;

    @SerializedName("place_id")
    private long placeId;

    @SerializedName("visited")
    private boolean visited;

    @SerializedName("saved_date")
    private String savedDate;

    @SerializedName("place")
    private PlaceDto place;

    public long getId() {
        return id;
    }

    public long getUserId() {
        return userId;
    }

    public long getPlaceId() {
        return placeId;
    }

    public boolean isVisited() {
        return visited;
    }

    public String getSavedDate() {
        return savedDate;
    }

    public PlaceDto getPlace() {
        return place;
    }
}
