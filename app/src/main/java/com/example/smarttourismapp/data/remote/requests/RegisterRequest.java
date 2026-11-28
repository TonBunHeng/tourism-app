package com.example.smarttourismapp.data.remote.requests;

import com.google.gson.annotations.SerializedName;

public class RegisterRequest {
    @SerializedName("name")
    private final String name;

    @SerializedName("email")
    private final String email;

    @SerializedName("password")
    private final String password;

    @SerializedName("password_confirmation")
    private final String passwordConfirmation;

    @SerializedName("phone")
    private final String phone;

    @SerializedName("location")
    private final String location;

    @SerializedName("role")
    private final String role;

    public RegisterRequest(
            String name,
            String email,
            String password,
            String passwordConfirmation,
            String phone,
            String location,
            String role
    ) {
        this.name = name;
        this.email = email;
        this.password = password;
        this.passwordConfirmation = passwordConfirmation;
        this.phone = phone;
        this.location = location;
        this.role = role;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPassword() {
        return password;
    }

    public String getPasswordConfirmation() {
        return passwordConfirmation;
    }

    public String getPhone() {
        return phone;
    }

    public String getLocation() {
        return location;
    }

    public String getRole() {
        return role;
    }
}
