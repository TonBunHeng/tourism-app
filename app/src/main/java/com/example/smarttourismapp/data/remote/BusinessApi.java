package com.example.smarttourismapp.data.remote;

import com.google.gson.JsonObject;

import java.util.Map;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Part;
import retrofit2.http.Path;
import retrofit2.http.Query;
import retrofit2.http.QueryMap;

/**
 * Business Owner REST API ({@code /api/business/*}), verified route by route against
 * tourism-backend-api (see BusinessOwnerApiVerificationTest). Every call needs the owner's
 * Bearer token, which {@link ApiClient} adds. Responses are read as raw JSON with
 * {@link com.example.smarttourismapp.utils.Json}, like {@link TravelApi}.
 */
public interface BusinessApi {

    // Lookups for the business form (public travel endpoints)
    @GET("travel/categories")
    Call<JsonObject> categories();

    @GET("travel/provinces")
    Call<JsonObject> provinces();

    // Profile
    @GET("business/profile")
    Call<JsonObject> profile();

    // Businesses
    @GET("business/businesses")
    Call<JsonObject> businesses(@QueryMap Map<String, String> query);

    @POST("business/businesses")
    Call<JsonObject> createBusiness(@Body JsonObject body);

    @GET("business/businesses/{id}")
    Call<JsonObject> business(@Path("id") long id);

    @PUT("business/businesses/{id}")
    Call<JsonObject> updateBusiness(@Path("id") long id, @Body JsonObject body);

    @DELETE("business/businesses/{id}")
    Call<JsonObject> deleteBusiness(@Path("id") long id);

    // Images
    @GET("business/businesses/{id}/images")
    Call<JsonObject> images(@Path("id") long businessId);

    @Multipart
    @POST("business/businesses/{id}/images")
    Call<JsonObject> uploadImage(@Path("id") long businessId,
                                 @Part MultipartBody.Part image,
                                 @Part("is_cover") RequestBody isCover,
                                 @Part("caption") RequestBody caption);

    @DELETE("business/businesses/{id}/images/{imageId}")
    Call<JsonObject> deleteImage(@Path("id") long businessId, @Path("imageId") long imageId);

    // Services
    @GET("business/businesses/{id}/services")
    Call<JsonObject> services(@Path("id") long businessId);

    @POST("business/businesses/{id}/services")
    Call<JsonObject> createService(@Path("id") long businessId, @Body JsonObject body);

    @PUT("business/businesses/{id}/services/{serviceId}")
    Call<JsonObject> updateService(@Path("id") long businessId, @Path("serviceId") long serviceId, @Body JsonObject body);

    @DELETE("business/businesses/{id}/services/{serviceId}")
    Call<JsonObject> deleteService(@Path("id") long businessId, @Path("serviceId") long serviceId);

    // Opening hours
    @GET("business/businesses/{id}/hours")
    Call<JsonObject> hours(@Path("id") long businessId);

    @PUT("business/businesses/{id}/hours")
    Call<JsonObject> updateHours(@Path("id") long businessId, @Body JsonObject body);

    // Promotions
    @GET("business/businesses/{id}/promotions")
    Call<JsonObject> promotions(@Path("id") long businessId);

    @POST("business/businesses/{id}/promotions")
    Call<JsonObject> createPromotion(@Path("id") long businessId, @Body JsonObject body);

    @PUT("business/businesses/{id}/promotions/{promoId}")
    Call<JsonObject> updatePromotion(@Path("id") long businessId, @Path("promoId") long promoId, @Body JsonObject body);

    @DELETE("business/businesses/{id}/promotions/{promoId}")
    Call<JsonObject> deletePromotion(@Path("id") long businessId, @Path("promoId") long promoId);

    // Reviews
    @GET("business/businesses/{id}/reviews")
    Call<JsonObject> reviews(@Path("id") long businessId, @Query("page") int page, @Query("per_page") int perPage);

    @POST("business/businesses/{id}/reviews/{reviewId}/reply")
    Call<JsonObject> replyReview(@Path("id") long businessId, @Path("reviewId") long reviewId, @Body JsonObject body);

    // Statistics & events
    @GET("business/businesses/{id}/statistics")
    Call<JsonObject> statistics(@Path("id") long businessId);

    @GET("business/businesses/{id}/events")
    Call<JsonObject> events(@Path("id") long businessId);

    @POST("business/businesses/{id}/events")
    Call<JsonObject> createEvent(@Path("id") long businessId, @Body JsonObject body);

    // Bookings
    @GET("business/bookings")
    Call<JsonObject> bookings(@QueryMap Map<String, String> query);

    @GET("business/bookings/statistics")
    Call<JsonObject> bookingStatistics(@QueryMap Map<String, String> query);

    @GET("business/bookings/{id}")
    Call<JsonObject> booking(@Path("id") long id);

    @POST("business/bookings/{id}/confirm")
    Call<JsonObject> confirmBooking(@Path("id") long id, @Body JsonObject body);

    @POST("business/bookings/{id}/reject")
    Call<JsonObject> rejectBooking(@Path("id") long id, @Body JsonObject body);

    @POST("business/bookings/{id}/complete")
    Call<JsonObject> completeBooking(@Path("id") long id, @Body JsonObject body);

    /** Generic transition: confirmed, rejected, cancelled, completed or in_progress. */
    @PATCH("business/bookings/{id}/status")
    Call<JsonObject> updateBookingStatus(@Path("id") long id, @Body JsonObject body);

    @POST("business/bookings/{id}/assign")
    Call<JsonObject> assignStaff(@Path("id") long id, @Body JsonObject body);

    @PUT("business/bookings/{id}/operational-status")
    Call<JsonObject> updateOperationalStatus(@Path("id") long id, @Body JsonObject body);

    @POST("business/bookings/verify-qr")
    Call<JsonObject> verifyQr(@Body JsonObject body);

    @POST("business/bookings/{id}/refund-review")
    Call<JsonObject> reviewRefund(@Path("id") long id, @Body JsonObject body);

    // Staff
    @GET("business/staff")
    Call<JsonObject> staff(@QueryMap Map<String, String> query);

    @POST("business/staff")
    Call<JsonObject> addStaff(@Body JsonObject body);

    @PUT("business/staff/{id}")
    Call<JsonObject> updateStaff(@Path("id") long id, @Body JsonObject body);

    @DELETE("business/staff/{id}")
    Call<JsonObject> removeStaff(@Path("id") long id);

    // Finances & payouts
    @GET("business/finances")
    Call<JsonObject> finances(@QueryMap Map<String, String> query);

    @GET("business/payouts")
    Call<JsonObject> payouts(@QueryMap Map<String, String> query);

    @POST("business/payouts")
    Call<JsonObject> requestPayout(@Body JsonObject body);

    // Reports
    @GET("business/reports")
    Call<JsonObject> reports(@QueryMap Map<String, String> query);

    /** CSV (default) or JSON export. Not streamed: exports are small and Retrofit buffers them off the main thread. */
    @GET("business/reports/export")
    Call<ResponseBody> exportReport(@QueryMap Map<String, String> query);
}
