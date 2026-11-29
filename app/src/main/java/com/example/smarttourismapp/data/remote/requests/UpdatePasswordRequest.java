package com.example.smarttourismapp.data.remote.requests;

import com.google.gson.annotations.SerializedName;

public class UpdatePasswordRequest {

    @SerializedName("current_password")
    private final String currentPassword;

    @SerializedName("password")
    private final String password;

    @SerializedName("password_confirmation")
    private final String passwordConfirmation;

    public UpdatePasswordRequest(String currentPassword, String password, String passwordConfirmation) {
        this.currentPassword = currentPassword;
        this.password = password;
        this.passwordConfirmation = passwordConfirmation;
    }

    public String getCurrentPassword() {
        return currentPassword;
    }

    public String getPassword() {
        return password;
    }

    public String getPasswordConfirmation() {
        return passwordConfirmation;
    }
}
