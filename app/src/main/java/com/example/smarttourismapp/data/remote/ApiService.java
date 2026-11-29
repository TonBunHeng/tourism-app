package com.example.smarttourismapp.data.remote;

import com.example.smarttourismapp.data.remote.requests.AiChatRequest;
import com.example.smarttourismapp.data.remote.requests.LoginRequest;
import com.example.smarttourismapp.data.remote.requests.RegisterRequest;
import com.example.smarttourismapp.data.remote.requests.SupportTicketRequest;
import com.example.smarttourismapp.data.remote.requests.UpdatePayoutCurrencyRequest;
import com.example.smarttourismapp.data.remote.requests.UpdateProfileRequest;
import com.example.smarttourismapp.data.remote.response.AiChatResponseData;
import com.example.smarttourismapp.data.remote.response.AiSuggestionsResponse;
import com.example.smarttourismapp.data.remote.response.ApiResponse;
import com.example.smarttourismapp.data.remote.response.AuthData;
import com.example.smarttourismapp.data.remote.response.BusinessBookingStatsDto;
import com.example.smarttourismapp.data.remote.response.BusinessBranchDto;
import com.example.smarttourismapp.data.remote.response.BusinessPayoutsDto;
import com.example.smarttourismapp.data.remote.response.BusinessProfileData;
import com.example.smarttourismapp.data.remote.response.BusinessReportDto;
import com.example.smarttourismapp.data.remote.response.BusinessTeamDto;
import com.example.smarttourismapp.data.remote.response.CategoryDto;
import com.example.smarttourismapp.data.remote.response.FavoriteDto;
import com.example.smarttourismapp.data.remote.response.FavoriteToggleData;
import com.example.smarttourismapp.data.remote.response.NotificationDto;
import com.example.smarttourismapp.data.remote.response.PlaceDto;
import com.example.smarttourismapp.data.remote.response.ProvinceDto;
import com.example.smarttourismapp.data.remote.response.SupportTicketDto;
import com.example.smarttourismapp.model.User;

import java.util.List;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Part;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface ApiService {

    // ==================== Health ====================
    @GET("health")
    Call<ApiResponse<Object>> checkHealth();

    // ==================== Authentication ====================
    @POST("travel/auth/login")
    Call<ApiResponse<AuthData>> login(@Body LoginRequest request);

    @POST("travel/auth/register")
    Call<ApiResponse<AuthData>> register(@Body RegisterRequest request);

    @GET("travel/auth/me")
    Call<ApiResponse<User>> getCurrentUser();

    @PUT("travel/auth/profile")
    Call<ApiResponse<User>> updateProfile(@Body UpdateProfileRequest request);

    @Multipart
    @POST("travel/auth/profile")
    Call<ApiResponse<User>> updateProfileMultipart(
            @Part("_method") RequestBody method,
            @Part("name") RequestBody name,
            @Part("email") RequestBody email,
            @Part("phone") RequestBody phone,
            @Part("location") RequestBody location,
            @Part("bio") RequestBody bio,
            @Part MultipartBody.Part avatar
    );

    @Multipart
    @POST("travel/auth/profile/avatar")
    Call<ApiResponse<User>> uploadProfileAvatar(
            @Part MultipartBody.Part avatar
    );

    @POST("travel/auth/logout")
    Call<ApiResponse<Object>> logout();

    // ==================== Places, Categories & Provinces ====================
    @GET("travel/places")
    Call<ApiResponse<List<PlaceDto>>> getPlaces(
            @Query("per_page") Integer perPage,
            @Query("search") String search,
            @Query("category_id") Long categoryId
    );

    @GET("travel/places/{id}")
    Call<ApiResponse<PlaceDto>> getPlaceDetail(@Path("id") long placeId);

    @Multipart
    @POST("travel/places/{id}/image")
    Call<ApiResponse<PlaceDto>> uploadPlaceImage(
            @Path("id") long placeId,
            @Part MultipartBody.Part image,
            @Part("title") RequestBody title
    );

    @GET("travel/categories")
    Call<ApiResponse<List<CategoryDto>>> getCategories();

    @GET("travel/provinces")
    Call<ApiResponse<List<ProvinceDto>>> getProvinces();

    // ==================== Favorites / Saved ====================
    @GET("travel/favorites")
    Call<ApiResponse<List<FavoriteDto>>> getFavorites();

    @POST("travel/favorites/toggle/{placeId}")
    Call<ApiResponse<FavoriteToggleData>> toggleFavorite(@Path("placeId") long placeId);

    // ==================== Notifications ====================
    @GET("travel/notifications")
    Call<ApiResponse<List<NotificationDto>>> getNotifications();

    @PUT("travel/notifications/{id}/read")
    Call<ApiResponse<Object>> markNotificationRead(@Path("id") long notificationId);

    @POST("travel/notifications/mark-all-read")
    Call<ApiResponse<Object>> markAllNotificationsRead();

    // ==================== AI Travel Assistant ====================
    @POST("travel/ai/chat")
    Call<ApiResponse<AiChatResponseData>> sendAiChat(@Body AiChatRequest request);

    @GET("travel/ai/suggestions")
    Call<AiSuggestionsResponse> getAiSuggestions();

    // ==================== Business Owner ====================
    @GET("business/profile")
    Call<ApiResponse<BusinessProfileData>> getBusinessProfile();

    @GET("business/bookings/statistics")
    Call<ApiResponse<BusinessBookingStatsDto>> getBusinessBookingStats();

    @GET("business/reports")
    Call<ApiResponse<BusinessReportDto>> getBusinessReports();

    @GET("business/branches")
    Call<ApiResponse<List<BusinessBranchDto>>> getBusinessBranches();

    @Multipart
    @POST("business/branches/{id}/image")
    Call<ApiResponse<BusinessBranchDto>> uploadBranchImage(
            @Path("id") long branchId,
            @Part MultipartBody.Part image
    );

    @GET("business/payouts")
    Call<ApiResponse<BusinessPayoutsDto>> getBusinessPayouts();

    @PUT("business/payouts/currency")
    Call<ApiResponse<BusinessPayoutsDto>> updatePayoutCurrency(
            @Body UpdatePayoutCurrencyRequest request
    );

    @GET("business/team")
    Call<ApiResponse<BusinessTeamDto>> getBusinessTeam();

    @GET("business/support/tickets")
    Call<ApiResponse<List<SupportTicketDto>>> getSupportTickets();

    @POST("business/support/tickets")
    Call<ApiResponse<SupportTicketDto>> submitSupportTicket(
            @Body SupportTicketRequest request
    );
}
