package com.example.smarttourismapp.data.remote.response;

import com.google.gson.annotations.SerializedName;

public class CategoryDto {
    @SerializedName("id")
    private long id;

    @SerializedName("name")
    private String name;

    @SerializedName("icon")
    private String icon;

    @SerializedName("description")
    private String description;

    @SerializedName("status")
    private String status;

    @SerializedName("places_count")
    private int placesCount;

    public long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getIcon() {
        return icon;
    }

    public String getDescription() {
        return description;
    }

    public String getStatus() {
        return status;
    }

    public int getPlacesCount() {
        return placesCount;
    }
}
