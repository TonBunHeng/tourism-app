package com.example.smarttourismapp.data.remote.requests;

import com.google.gson.annotations.SerializedName;

public class UpdatePayoutCurrencyRequest {

    @SerializedName("currency")
    private final String currency;

    public UpdatePayoutCurrencyRequest(String currency) {
        this.currency = currency;
    }
}
