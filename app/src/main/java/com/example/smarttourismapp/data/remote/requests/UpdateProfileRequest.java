package com.example.smarttourismapp.data.remote.requests;

import com.google.gson.annotations.SerializedName;

public class UpdateProfileRequest {
    @SerializedName("name")
    private final String name;

    @SerializedName("email")
    private final String email;

    @SerializedName("phone")
    private final String phone;

    @SerializedName("location")
    private final String location;

    @SerializedName("bio")
    private final String bio;

    public UpdateProfileRequest(String name, String email, String phone, String location, String bio) {
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.location = location;
        this.bio = bio;
    }
}
