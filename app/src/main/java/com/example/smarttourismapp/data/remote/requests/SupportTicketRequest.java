package com.example.smarttourismapp.data.remote.requests;

import com.google.gson.annotations.SerializedName;

public class SupportTicketRequest {

    @SerializedName("subject")
    private final String subject;

    @SerializedName("message")
    private final String message;

    @SerializedName("category")
    private final String category;

    public SupportTicketRequest(String subject, String message, String category) {
        this.subject = subject;
        this.message = message;
        this.category = category;
    }
}
