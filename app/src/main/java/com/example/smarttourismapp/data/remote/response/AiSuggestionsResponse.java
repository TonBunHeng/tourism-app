package com.example.smarttourismapp.data.remote.response;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class AiSuggestionsResponse {
    @SerializedName("success")
    private boolean success;

    @SerializedName("topic")
    private String topic;

    @SerializedName("suggestions")
    private List<String> suggestions;

    public boolean isSuccess() {
        return success;
    }

    public String getTopic() {
        return topic;
    }

    public List<String> getSuggestions() {
        return suggestions;
    }
}
