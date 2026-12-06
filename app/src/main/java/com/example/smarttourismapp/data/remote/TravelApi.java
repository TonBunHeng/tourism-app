package com.example.smarttourismapp.data.remote;

import com.google.gson.JsonObject;

import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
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

    @GET("travel/businesses/{id}/reviews")
    Call<JsonObject> getBusinessReviews(@Path("id") long id);

    @POST("travel/businesses/{id}/reviews")
    Call<JsonObject> createBusinessReview(@Path("id") long id, @Body JsonObject body);

    // Galleries
    @GET("travel/galleries")
    Call<JsonObject> getGalleries(@QueryMap Map<String, String> query);

    @GET("travel/galleries/{id}")
    Call<JsonObject> getGallery(@Path("id") long id);

    @POST("travel/galleries/{id}/like")
    Call<JsonObject> toggleGalleryLike(@Path("id") long id);

    @POST("travel/galleries/{id}/view")
    Call<JsonObject> recordGalleryView(@Path("id") long id);

    @GET("travel/galleries/{id}/comments")
    Call<JsonObject> getGalleryComments(@Path("id") long id);

    @POST("travel/galleries/{id}/comments")
    Call<JsonObject> addGalleryComment(@Path("id") long id, @Body JsonObject body);

    @DELETE("travel/galleries/comments/{commentId}")
    Call<JsonObject> deleteGalleryComment(@Path("commentId") long commentId);

    // Place reviews
    @GET("travel/reviews")
    Call<JsonObject> getReviews(@QueryMap Map<String, String> query);

    @POST("travel/reviews")
    Call<JsonObject> createReview(@Body JsonObject body);

    @PUT("travel/reviews/{id}")
    Call<JsonObject> updateReview(@Path("id") long id, @Body JsonObject body);

    @DELETE("travel/reviews/{id}")
    Call<JsonObject> deleteReview(@Path("id") long id);

    // Favorites, notifications
    @PATCH("travel/favorites/{id}/toggle-visited")
    Call<JsonObject> toggleFavoriteVisited(@Path("id") long favoriteId);

    @DELETE("travel/notifications/{id}")
    Call<JsonObject> deleteNotification(@Path("id") long id);

    // Account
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
