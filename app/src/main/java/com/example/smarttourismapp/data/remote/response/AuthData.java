package com.example.smarttourismapp.data.remote.response;

import com.example.smarttourismapp.model.User;
import com.google.gson.annotations.SerializedName;

public class AuthData {
    @SerializedName("user")
    private User user;

    @SerializedName("token")
    private String token;

    @SerializedName("token_type")
    private String tokenType;

    public User getUser() {
        return user;
    }

    public String getToken() {
        return token;
    }

    public String getTokenType() {
        return tokenType;
    }
}
