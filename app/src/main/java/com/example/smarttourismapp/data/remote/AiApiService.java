package com.example.smarttourismapp.data.remote;

import com.example.smarttourismapp.data.remote.response.AiSuggestionsResponse;
import com.google.gson.JsonObject;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

/**
 * Compute-heavy AI endpoints of the Laravel travel API ({@code /api/travel/ai/*}). Laravel
 * proxies them to the AngkorVerse AI service and stores chat history for signed-in travellers.
 * When the AI service is offline they fail with HTTP 503 and {@code error.code = "ai_unavailable"}:
 * there is no canned fallback answer.
 *
 * <p>Served by {@link ApiClient#getAiApiService()}: same base URL and auth as {@link TravelApi},
 * with longer timeouts because answers regularly take 15-25 s.
 */
public interface AiApiService {

    /**
     * Body: message, session_id, language, history[] ({role, content}). The reply's
     * {@code data.tools[]} lists every travel tool the assistant used: {tool, status
     * (ok|empty|unavailable|error), data, source, is_live}.
     */
    @POST("travel/ai/chat")
    Call<JsonObject> sendAiChat(@Body JsonObject body);

    /** Body: message, answer, language, refresh, current_suggestions. */
    @POST("travel/ai/suggestions")
    Call<AiSuggestionsResponse> getAiSuggestions(@Body JsonObject body);

    /** Body: province, category, budget (budget|moderate|luxury), travel_style, interests[], duration_days. */
    @POST("travel/ai/recommendations")
    Call<JsonObject> getRecommendations(@Body JsonObject body);

    /** Body: destination, days, budget (budget|moderate|luxury), budget_usd, travelers, interests[], language. */
    @POST("travel/ai/itineraries")
    Call<JsonObject> generateItinerary(@Body JsonObject body);

    /** Body: amount, from_currency, to_currency (USD or KHR). */
    @POST("travel/ai/currency/convert")
    Call<JsonObject> convertCurrency(@Body JsonObject body);

    /** Body: query, limit, province, category. */
    @POST("travel/ai/search")
    Call<JsonObject> search(@Body JsonObject body);

    /** Body: topic, language. Answers summary_text plus structured title, description, facts[] and source. */
    @POST("travel/ai/summary")
    Call<JsonObject> summarize(@Body JsonObject body);
}
