package com.example.smarttourismapp.data.remote;

import com.example.smarttourismapp.data.remote.requests.AiChatRequest;
import com.example.smarttourismapp.data.remote.requests.LoginRequest;
import com.example.smarttourismapp.data.remote.requests.RegisterRequest;
import com.example.smarttourismapp.data.remote.requests.UpdateProfileRequest;
import com.example.smarttourismapp.data.remote.response.AiChatResponseData;
import com.example.smarttourismapp.data.remote.response.AiSuggestionsResponse;
import com.example.smarttourismapp.data.remote.response.ApiResponse;
import com.example.smarttourismapp.data.remote.response.AuthData;
import com.example.smarttourismapp.data.remote.response.BusinessBookingStatsDto;
import com.example.smarttourismapp.data.remote.response.BusinessProfileData;
import com.example.smarttourismapp.data.remote.response.BusinessReportDto;
import com.example.smarttourismapp.data.remote.response.CategoryDto;
import com.example.smarttourismapp.data.remote.response.FavoriteDto;
import com.example.smarttourismapp.data.remote.response.FavoriteToggleData;
import com.example.smarttourismapp.data.remote.response.NotificationDto;
import com.example.smarttourismapp.data.remote.response.PlaceDto;
import com.example.smarttourismapp.data.remote.response.ProvinceDto;
import com.example.smarttourismapp.model.User;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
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
}
