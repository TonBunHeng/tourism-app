package com.example.smarttourismapp.data.remote.response;

import com.google.gson.annotations.SerializedName;

public class ProvinceDto {
    @SerializedName("id")
    private long id;

    @SerializedName("name")
    private String name;

    @SerializedName("type")
    private String type;

    @SerializedName("description")
    private String description;

    @SerializedName("rating")
    private double rating;

    @SerializedName("places_count")
    private int placesCount;

    @SerializedName("events_count")
    private int eventsCount;

    public long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getType() {
        return type;
    }

    public String getDescription() {
        return description;
    }

    public double getRating() {
        return rating;
    }

    public int getPlacesCount() {
        return placesCount;
    }

    public int getEventsCount() {
        return eventsCount;
    }
}
