package com.example.smarttourismapp.data.remote;

import com.example.smarttourismapp.data.remote.response.AiSuggestionsResponse;
import com.google.gson.JsonObject;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

/**
 * Compute-heavy AI endpoints of the Laravel travel API ({@code /api/travel/ai/*}). Laravel
 * proxies them to the AngkorVerse AI service, stores chat history for signed-in travellers and
 * falls back to its built-in engine when the AI service is offline.
 *
 * <p>Served by {@link ApiClient#getAiApiService()}: same base URL and auth as {@link TravelApi},
 * with longer timeouts because answers regularly take 15-25 s.
 */
public interface AiApiService {

    /** Body: message, session_id, language (and optional category, province). */
    @POST("travel/ai/chat")
    Call<JsonObject> sendAiChat(@Body JsonObject body);

    /** Body: message, answer, language, refresh, current_suggestions. */
    @POST("travel/ai/suggestions")
    Call<AiSuggestionsResponse> getAiSuggestions(@Body JsonObject body);

    /** Body: province, category, budget (budget|moderate|luxury), travel_style, interests[], duration_days. */
    @POST("travel/ai/recommendations")
    Call<JsonObject> getRecommendations(@Body JsonObject body);

    /** Body: destination, province, days, budget, travel_style, interests[]. */
    @POST("travel/ai/itineraries")
    Call<JsonObject> generateItinerary(@Body JsonObject body);

    /** Body: amount, from_currency, to_currency (USD or KHR). */
    @POST("travel/ai/currency/convert")
    Call<JsonObject> convertCurrency(@Body JsonObject body);

    /** Body: query, limit. */
    @POST("travel/ai/search")
    Call<JsonObject> search(@Body JsonObject body);

    /** Body: topic, length (short|medium|long), language. */
    @POST("travel/ai/summary")
    Call<JsonObject> summarize(@Body JsonObject body);
}
