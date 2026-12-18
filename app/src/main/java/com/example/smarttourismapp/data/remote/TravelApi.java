package com.example.smarttourismapp.data.remote;

import com.google.gson.JsonObject;

import java.util.Map;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;
import retrofit2.http.QueryMap;

/**
 * Traveller endpoints that the web app already uses (bookings, payments, trips, tours,
 * guides, events, businesses, galleries, reviews, achievements, support, deletion requests).
 * Responses are read as raw JSON with {@link com.example.smarttourismapp.utils.Json} because
 * their shapes differ per endpoint.
 */
public interface TravelApi {

    // Bookings
    @GET("travel/bookings")
    Call<JsonObject> getBookings(@QueryMap Map<String, String> query);

    @GET("travel/bookings/{id}")
    Call<JsonObject> getBooking(@Path("id") long id);

    @POST("travel/bookings")
    Call<JsonObject> createBooking(@Body JsonObject body);

    @POST("travel/businesses/{id}/bookings")
    Call<JsonObject> createBusinessBooking(@Path("id") long businessId, @Body JsonObject body);

    @POST("travel/bookings/{id}/cancel")
    Call<JsonObject> cancelBooking(@Path("id") long id, @Body JsonObject body);

    @POST("travel/bookings/{id}/refund-request")
    Call<JsonObject> requestRefund(@Path("id") long id, @Body JsonObject body);

    @GET("travel/bookings/{id}/voucher")
    Call<JsonObject> getVoucher(@Path("id") long id);

    // Payments
    @GET("travel/payments")
    Call<JsonObject> getPayments(@QueryMap Map<String, String> query);

    @POST("travel/bookings/{id}/payments")
    Call<JsonObject> initiatePayment(@Path("id") long bookingId, @Body JsonObject body);

    @GET("travel/payments/config")
    Call<JsonObject> getPaymentConfig();

    @GET("travel/payments/{id}")
    Call<JsonObject> getPayment(@Path("id") long paymentId);

    @GET("travel/payments/{id}/status")
    Call<JsonObject> getPaymentStatus(@Path("id") long paymentId);

    @POST("travel/payments/{id}/verify")
    Call<JsonObject> verifyPayment(@Path("id") long paymentId, @Body JsonObject body);

    @POST("travel/payments/{id}/retry")
    Call<JsonObject> retryPayment(@Path("id") long paymentId, @Body JsonObject body);

    // Trips
    @GET("travel/trips")
    Call<JsonObject> getTrips(@QueryMap Map<String, String> query);

    @GET("travel/trips/{id}")
    Call<JsonObject> getTrip(@Path("id") long id);

    @POST("travel/trips")
    Call<JsonObject> createTrip(@Body JsonObject body);

    @PUT("travel/trips/{id}")
    Call<JsonObject> updateTrip(@Path("id") long id, @Body JsonObject body);

    @DELETE("travel/trips/{id}")
    Call<JsonObject> deleteTrip(@Path("id") long id);

    @POST("travel/trips/{id}/duplicate")
    Call<JsonObject> duplicateTrip(@Path("id") long id);

    @POST("travel/trips/{id}/itineraries")
    Call<JsonObject> addItinerary(@Path("id") long tripId, @Body JsonObject body);

    @DELETE("travel/trips/{id}/itineraries/{itineraryId}")
    Call<JsonObject> deleteItinerary(@Path("id") long tripId, @Path("itineraryId") long itineraryId);

    @POST("travel/trips/{id}/reorder")
    Call<JsonObject> reorderItineraries(@Path("id") long tripId, @Body JsonObject body);

    // Discover
    @GET("travel/tours")
    Call<JsonObject> getTours(@QueryMap Map<String, String> query);

    @GET("travel/tours/{id}")
    Call<JsonObject> getTour(@Path("id") long id);

    @GET("travel/guides")
    Call<JsonObject> getGuides(@QueryMap Map<String, String> query);

    @GET("travel/guides/{id}")
    Call<JsonObject> getGuide(@Path("id") long id);

    @GET("travel/events")
    Call<JsonObject> getEvents(@QueryMap Map<String, String> query);

    @GET("travel/events/{id}")
    Call<JsonObject> getEvent(@Path("id") long id);

    @GET("travel/businesses")
    Call<JsonObject> getBusinesses(@QueryMap Map<String, String> query);

    @GET("travel/businesses/{id}")
    Call<JsonObject> getBusiness(@Path("id") long id);

    @GET("travel/businesses/{id}/inventory")
    Call<JsonObject> getBusinessInventory(@Path("id") long id);

    @GET("travel/businesses/{id}/services")
    Call<JsonObject> getBusinessServices(@Path("id") long id);

    @GET("travel/businesses/{id}/hours")
    Call<JsonObject> getBusinessHours(@Path("id") long id);

    @GET("travel/businesses/{id}/promotions")
    Call<JsonObject> getBusinessPromotions(@Path("id") long id);

    @GET("travel/businesses/{id}/gallery")
    Call<JsonObject> getBusinessGallery(@Path("id") long id);

    @GET("travel/businesses/{id}/events")
    Call<JsonObject> getBusinessEvents(@Path("id") long id);

    @GET("travel/businesses/{id}/reviews")
    Call<JsonObject> getBusinessReviews(@Path("id") long id);

    @POST("travel/businesses/{id}/reviews")
    Call<JsonObject> createBusinessReview(@Path("id") long id, @Body JsonObject body);

    // Galleries
    @GET("travel/galleries")
    Call<JsonObject> getGalleries(@QueryMap Map<String, String> query);

    @GET("travel/galleries/{id}")
    Call<JsonObject> getGallery(@Path("id") long id);

    /**
     * Server-sent snapshot: the server writes one {@code gallery_update} event (live counts and
     * comments) and closes, so the body is read whole rather than streamed.
     */
    @GET("travel/galleries/{id}/stream")
    Call<ResponseBody> streamGallery(@Path("id") long id);

    @POST("travel/galleries/{id}/like")
    Call<JsonObject> toggleGalleryLike(@Path("id") long id);

    @POST("travel/galleries/{id}/view")
    Call<JsonObject> recordGalleryView(@Path("id") long id);

    @GET("travel/galleries/{id}/comments")
    Call<JsonObject> getGalleryComments(@Path("id") long id);

    @POST("travel/galleries/{id}/comments")
    Call<JsonObject> addGalleryComment(@Path("id") long id, @Body JsonObject body);

    /** Reply to a comment: body {@code comment} + {@code parent_id}. */
    @POST("travel/galleries/{id}/replies")
    Call<JsonObject> replyGalleryComment(@Path("id") long id, @Body JsonObject body);

    /** Body {@code reaction}: "like" or "dislike"; sending the current reaction again removes it. */
    @POST("travel/galleries/comments/{commentId}/react")
    Call<JsonObject> reactGalleryComment(@Path("commentId") long commentId, @Body JsonObject body);

    @DELETE("travel/galleries/comments/{commentId}")
    Call<JsonObject> deleteGalleryComment(@Path("commentId") long commentId);

    // Place reviews
    @GET("travel/reviews")
    Call<JsonObject> getReviews(@QueryMap Map<String, String> query);

    @GET("travel/reviews/{id}")
    Call<JsonObject> getReview(@Path("id") long id);

    @POST("travel/reviews")
    Call<JsonObject> createReview(@Body JsonObject body);

    @PUT("travel/reviews/{id}")
    Call<JsonObject> updateReview(@Path("id") long id, @Body JsonObject body);

    @DELETE("travel/reviews/{id}")
    Call<JsonObject> deleteReview(@Path("id") long id);

    // Places directory
    @GET("travel/provinces/{id}")
    Call<JsonObject> getProvince(@Path("id") long id);

    @GET("travel/categories/{id}")
    Call<JsonObject> getCategory(@Path("id") long id);

    @GET("travel/places")
    Call<JsonObject> getPlacesJson(@QueryMap Map<String, String> query);

    @GET("travel/provinces")
    Call<JsonObject> getProvincesJson();

    @GET("travel/categories")
    Call<JsonObject> getCategoriesJson();

    // Favorites, notifications
    @POST("travel/favorites")
    Call<JsonObject> addFavorite(@Body JsonObject body);

    @DELETE("travel/favorites/{placeId}")
    Call<JsonObject> removeFavorite(@Path("placeId") long placeId);

    @PATCH("travel/favorites/{id}/toggle-visited")
    Call<JsonObject> toggleFavoriteVisited(@Path("id") long favoriteId);

    @DELETE("travel/notifications/{id}")
    Call<JsonObject> deleteNotification(@Path("id") long id);

    @DELETE("travel/notifications")
    Call<JsonObject> clearNotifications();

    @GET("travel/notifications/unread-count")
    Call<JsonObject> getUnreadNotificationCount();

    @GET("travel/notifications/settings")
    Call<JsonObject> getNotificationSettings();

    @PUT("travel/notifications/settings")
    Call<JsonObject> updateNotificationSettings(@Body JsonObject body);

    // Account
    @GET("travel/achievements")
    Call<JsonObject> getAchievements();

    @GET("travel/achievements/my")
    Call<JsonObject> getMyAchievements();

    @POST("travel/contact")
    Call<JsonObject> submitContact(@Body JsonObject body);

    @GET("travel/support")
    Call<JsonObject> getSupportContent();

    @GET("travel/deletion-requests")
    Call<JsonObject> getDeletionRequests();

    @POST("travel/deletion-requests")
    Call<JsonObject> createDeletionRequest(@Body JsonObject body);

    // Travel tools (public). Shapes and error codes: docs/ai-travel-services.md in the web repo.
    @GET("travel/settings")
    Call<JsonObject> getPublicSettings();

    @GET("travel/weather")
    Call<JsonObject> getWeather(@Query("province") String province, @Query("days") int days);

    /** Weather for coordinates inside Cambodia: the nearest province's live reading. */
    @GET("travel/weather")
    Call<JsonObject> getWeatherAt(@Query("lat") double lat, @Query("lon") double lon, @Query("days") int days);

    @GET("travel/currency")
    Call<JsonObject> getCurrencyRate();

    /**
     * Places picked for the traveller (from saved places, trips, interests and AI chats when
     * signed in; the most popular places otherwise), each with reasons, plus upcoming events.
     * Query: province, limit.
     */
    @GET("travel/ai/for-you")
    Call<JsonObject> getForYou(@QueryMap Map<String, String> query);

    @GET("travel/transport")
    Call<JsonObject> getTransport(@Query("origin") String origin, @Query("destination") String destination,
                                  @Query("travelers") int travelers);

    /** Upcoming events from the calendar. Query: province, month (1-12 or name), query, limit, page. */
    @GET("travel/ai/events")
    Call<JsonObject> getAiEvents(@QueryMap Map<String, String> query);

    @GET("travel/ai/status")
    Call<JsonObject> getAiStatus();

    // AI chat history (same endpoints as the web sidebar; signed-in users only)
    @GET("travel/ai/conversations")
    Call<JsonObject> getAiConversations();

    @GET("travel/ai/conversations/{sessionId}/messages")
    Call<JsonObject> getAiConversationMessages(@Path("sessionId") String sessionId);

    @PATCH("travel/ai/conversations/{sessionId}")
    Call<JsonObject> renameAiConversation(@Path("sessionId") String sessionId, @Body JsonObject body);

    @DELETE("travel/ai/conversations/{sessionId}")
    Call<JsonObject> deleteAiConversation(@Path("sessionId") String sessionId);
}
