package com.example.smarttourismapp.data.remote.response;

import com.google.gson.JsonArray;
import com.google.gson.annotations.SerializedName;

import java.util.Collections;
import java.util.List;

public class AiChatResponseData {
    @SerializedName("response")
    private String response;

    @SerializedName("reply")
    private String reply;

    @SerializedName("answer")
    private String answer;

    @SerializedName("session_id")
    private String sessionId;

    /** Follow-up questions rendered as action chips under the reply. */
    @SerializedName("suggestions")
    private List<String> suggestions;

    /** Destination cards attached to the reply. */
    @SerializedName("recommendations")
    private List<AiPlaceSuggestion> recommendations;

    @SerializedName("related_places")
    private List<AiPlaceSuggestion> relatedPlaces;

    /** Grounding sources ("AI Tourism Source" cards on the web chat). */
    @SerializedName("sources")
    private List<AiSource> sources;

    /** Structured day-by-day plan, present for itinerary requests. */
    @SerializedName("itinerary")
    private AiItineraryData itinerary;

    /**
     * Every travel tool the assistant used for this reply: {tool, status (ok|empty|unavailable|
     * error), data, source, is_live, error?}. Rendered as cards by ChatToolCards.
     */
    @SerializedName("tools")
    private JsonArray tools;

    public JsonArray getTools() {
        return tools != null ? tools : new JsonArray();
    }

    public String getBestReplyText() {
        if (reply != null && !reply.trim().isEmpty()) {
            return reply.trim();
        }
        if (response != null && !response.trim().isEmpty()) {
            return response.trim();
        }
        if (answer != null && !answer.trim().isEmpty()) {
            return answer.trim();
        }
        return "";
    }

    public String getSessionId() {
        return sessionId;
    }

    public List<String> getSuggestions() {
        return suggestions != null ? suggestions : Collections.emptyList();
    }

    /**
     * Cards to render: recommendations first, related places as a fallback.
     */
    public List<AiPlaceSuggestion> getPlaceSuggestions() {
        if (recommendations != null && !recommendations.isEmpty()) {
            return recommendations;
        }
        return relatedPlaces != null ? relatedPlaces : Collections.emptyList();
    }

    public List<AiSource> getSources() {
        return sources != null ? sources : Collections.emptyList();
    }

    public AiItineraryData getItinerary() {
        return itinerary;
    }
}
