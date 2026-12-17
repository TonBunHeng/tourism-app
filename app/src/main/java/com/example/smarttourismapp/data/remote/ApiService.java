package com.example.smarttourismapp.data.remote;

import com.example.smarttourismapp.data.remote.requests.ContactRequest;
import com.example.smarttourismapp.data.remote.requests.LoginRequest;
import com.example.smarttourismapp.data.remote.requests.RegisterRequest;
import com.example.smarttourismapp.data.remote.requests.UpdatePasswordRequest;
import com.example.smarttourismapp.data.remote.requests.UpdateProfileRequest;
import com.example.smarttourismapp.data.remote.response.ApiResponse;
import com.example.smarttourismapp.data.remote.response.AuthData;
import com.example.smarttourismapp.data.remote.response.CategoryDto;
import com.example.smarttourismapp.data.remote.response.FavoriteDto;
import com.example.smarttourismapp.data.remote.response.FavoriteToggleData;
import com.example.smarttourismapp.data.remote.response.NotificationDto;
import com.example.smarttourismapp.data.remote.response.PlaceDto;
import com.example.smarttourismapp.data.remote.response.ProvinceDto;
import com.example.smarttourismapp.data.remote.response.SupportTicketDto;
import com.example.smarttourismapp.data.remote.response.SyncPulseResponse;
import com.example.smarttourismapp.model.User;

import java.util.List;

import okhttp3.MultipartBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Part;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface ApiService {

    // ==================== Health & Sync ====================
    @GET("health")
    Call<ApiResponse<Object>> checkHealth();

    @GET("travel/sync/pulse")
    Call<SyncPulseResponse> getTravelSyncPulse();

    // ==================== Authentication ====================
    @POST("travel/auth/login")
    Call<ApiResponse<AuthData>> login(@Body LoginRequest request);

    @POST("travel/auth/register")
    Call<ApiResponse<AuthData>> register(@Body RegisterRequest request);

    /** Body {@code id_token}: Google ID token from the native Google Sign-In SDK. */
    @POST("travel/auth/google")
    Call<ApiResponse<AuthData>> googleLogin(@Body com.google.gson.JsonObject body);

    @GET("travel/auth/me")
    Call<ApiResponse<User>> getCurrentUser();

    @PUT("travel/auth/profile")
    Call<ApiResponse<User>> updateProfile(@Body UpdateProfileRequest request);

    @PUT("travel/auth/password")
    Call<ApiResponse<Object>> updatePassword(@Body UpdatePasswordRequest request);

    @Multipart
    @POST("travel/auth/avatar")
    Call<ApiResponse<User>> uploadProfileAvatar(
            @Part MultipartBody.Part avatar
    );

    @DELETE("travel/auth/avatar")
    Call<ApiResponse<User>> deleteProfileAvatar();

    @POST("travel/auth/logout")
    Call<ApiResponse<Object>> logout();

    /** Revokes a token that was never saved, e.g. a business owner signing in to the traveller app. */
    @POST("travel/auth/logout")
    Call<ApiResponse<Object>> logoutToken(@Header("Authorization") String bearerToken);

    // ==================== Places, Categories & Provinces ====================
    @GET("travel/places")
    Call<ApiResponse<List<PlaceDto>>> getPlaces(
            @Query("page") Integer page,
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

    // ==================== Support / Contact ====================
    @POST("travel/contact")
    Call<ApiResponse<SupportTicketDto>> submitContactMessage(@Body ContactRequest request);
}
