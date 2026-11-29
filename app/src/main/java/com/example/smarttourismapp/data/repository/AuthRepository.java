package com.example.smarttourismapp.data.repository;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.smarttourismapp.data.local.preferences.SessionManager;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.ApiService;
import com.example.smarttourismapp.data.remote.RealtimeProfileManager;
import com.example.smarttourismapp.data.remote.requests.LoginRequest;
import com.example.smarttourismapp.data.remote.requests.RegisterRequest;
import com.example.smarttourismapp.data.remote.requests.UpdateProfileRequest;
import com.example.smarttourismapp.data.remote.response.ApiResponse;
import com.example.smarttourismapp.data.remote.response.AuthData;
import com.example.smarttourismapp.model.User;
import com.example.smarttourismapp.utils.MultipartImageHelper;

import java.io.File;

import okhttp3.MultipartBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AuthRepository {

    public interface AuthCallback<T> {
        void onSuccess(T data);
        void onError(String message);
    }

    private final Context appContext;
    private final ApiService apiService;
    private final SessionManager sessionManager;

    public AuthRepository(Context context) {
        this.appContext = context.getApplicationContext();
        ApiClient.init(this.appContext);
        this.apiService = ApiClient.getApiService();
        this.sessionManager = SessionManager.getInstance(this.appContext);
    }

    public void login(String email, String password, @NonNull AuthCallback<User> callback) {
        apiService.login(new LoginRequest(email, password)).enqueue(new Callback<ApiResponse<AuthData>>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<AuthData>> call,
                    @NonNull Response<ApiResponse<AuthData>> response
            ) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    AuthData data = response.body().getData();
                    if (data != null && data.getUser() != null && data.getToken() != null) {
                        sessionManager.saveAuthSession(data.getToken(), data.getUser());
                        callback.onSuccess(data.getUser());
                        return;
                    }
                }
                callback.onError(ApiClient.parseErrorMessage(response, "Invalid email or password."));
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<AuthData>> call, @NonNull Throwable t) {
                callback.onError("Network error: " + (t.getMessage() != null ? t.getMessage() : "Unable to connect to server."));
            }
        });
    }

    public void register(
            String name,
            String email,
            String password,
            String confirmPassword,
            String phone,
            String location,
            String role,
            @NonNull AuthCallback<User> callback
    ) {
        RegisterRequest request = new RegisterRequest(
                name,
                email,
                password,
                confirmPassword,
                phone,
                location,
                role
        );
        apiService.register(request).enqueue(new Callback<ApiResponse<AuthData>>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<AuthData>> call,
                    @NonNull Response<ApiResponse<AuthData>> response
            ) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    AuthData data = response.body().getData();
                    if (data != null && data.getUser() != null && data.getToken() != null) {
                        sessionManager.saveAuthSession(data.getToken(), data.getUser());
                        callback.onSuccess(data.getUser());
                        return;
                    }
                }
                callback.onError(ApiClient.parseErrorMessage(response, "Registration failed. Please check your details."));
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<AuthData>> call, @NonNull Throwable t) {
                callback.onError("Network error: " + (t.getMessage() != null ? t.getMessage() : "Unable to connect to server."));
            }
        });
    }

    public void fetchMe(@NonNull AuthCallback<User> callback) {
        apiService.getCurrentUser().enqueue(new Callback<ApiResponse<User>>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<User>> call,
                    @NonNull Response<ApiResponse<User>> response
            ) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    User user = response.body().getData();
                    if (user != null) {
                        sessionManager.saveUser(user);
                        callback.onSuccess(user);
                        return;
                    }
                }
                callback.onError(ApiClient.parseErrorMessage(response, "Unable to refresh user session."));
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<User>> call, @NonNull Throwable t) {
                callback.onError("Network error: " + (t.getMessage() != null ? t.getMessage() : "Unable to connect to server."));
            }
        });
    }

    public void updateProfile(
            String name,
            String email,
            String phone,
            String location,
            String bio,
            @NonNull AuthCallback<User> callback
    ) {
        apiService.updateProfile(new UpdateProfileRequest(name, email, phone, location, bio))
                .enqueue(new Callback<ApiResponse<User>>() {
                    @Override
                    public void onResponse(
                            @NonNull Call<ApiResponse<User>> call,
                            @NonNull Response<ApiResponse<User>> response
                    ) {
                        if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                            User user = response.body().getData();
                            if (user != null) {
                                sessionManager.saveUser(user);
                                callback.onSuccess(user);
                                return;
                            }
                        }
                        callback.onError(ApiClient.parseErrorMessage(response, "Failed to update profile."));
                    }

                    @Override
                    public void onFailure(@NonNull Call<ApiResponse<User>> call, @NonNull Throwable t) {
                        callback.onError("Network error: " + (t.getMessage() != null ? t.getMessage() : "Unable to connect to server."));
                    }
                });
    }

    public void uploadProfileAvatar(
            @NonNull File imageFile,
            @NonNull AuthCallback<User> callback
    ) {
        MultipartBody.Part avatarPart = MultipartImageHelper.createImagePart("avatar", imageFile);
        apiService.uploadProfileAvatar(avatarPart).enqueue(new Callback<ApiResponse<User>>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<User>> call,
                    @NonNull Response<ApiResponse<User>> response
            ) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    User user = response.body().getData();
                    if (user != null) {
                        sessionManager.saveUser(user);
                        callback.onSuccess(user);
                        return;
                    }
                }
                callback.onError(ApiClient.parseErrorMessage(response, "Failed to upload profile photo."));
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<User>> call, @NonNull Throwable t) {
                callback.onError("Network error: " + (t.getMessage() != null ? t.getMessage() : "Unable to upload photo."));
            }
        });
    }

    public void updateProfileWithAvatar(
            String name,
            String email,
            String phone,
            String location,
            String bio,
            @Nullable File avatarFile,
            @NonNull AuthCallback<User> callback
    ) {
        if (avatarFile == null || !avatarFile.exists()) {
            updateProfile(name, email, phone, location, bio, callback);
            return;
        }

        MultipartBody.Part avatarPart = MultipartImageHelper.createImagePart("avatar", avatarFile);
        apiService.updateProfileMultipart(
                MultipartImageHelper.createTextPart("PUT"),
                MultipartImageHelper.createTextPart(name),
                MultipartImageHelper.createTextPart(email),
                MultipartImageHelper.createTextPart(phone),
                MultipartImageHelper.createTextPart(location),
                MultipartImageHelper.createTextPart(bio),
                avatarPart
        ).enqueue(new Callback<ApiResponse<User>>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<User>> call,
                    @NonNull Response<ApiResponse<User>> response
            ) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    User user = response.body().getData();
                    if (user != null) {
                        sessionManager.saveUser(user);
                        callback.onSuccess(user);
                        return;
                    }
                }
                // Fallback: try JSON profile update + dedicated avatar endpoint if backend splits them
                if (response.code() == 404 || response.code() == 405) {
                    updateProfile(name, email, phone, location, bio, new AuthCallback<User>() {
                        @Override
                        public void onSuccess(User updatedUser) {
                            uploadProfileAvatar(avatarFile, new AuthCallback<User>() {
                                @Override
                                public void onSuccess(User avatarUser) {
                                    callback.onSuccess(avatarUser);
                                }

                                @Override
                                public void onError(String message) {
                                    callback.onError(message);
                                }
                            });
                        }

                        @Override
                        public void onError(String message) {
                            callback.onError(message);
                        }
                    });
                    return;
                }
                callback.onError(ApiClient.parseErrorMessage(response, "Failed to update profile."));
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<User>> call, @NonNull Throwable t) {
                callback.onError("Network error: " + (t.getMessage() != null ? t.getMessage() : "Unable to connect to server."));
            }
        });
    }

    public void logout(@NonNull Runnable onComplete) {
        apiService.logout().enqueue(new Callback<ApiResponse<Object>>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<Object>> call,
                    @NonNull Response<ApiResponse<Object>> response
            ) {
                RealtimeProfileManager.getInstance(appContext).disconnect();
                sessionManager.clearSession();
                onComplete.run();
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<Object>> call, @NonNull Throwable t) {
                RealtimeProfileManager.getInstance(appContext).disconnect();
                sessionManager.clearSession();
                onComplete.run();
            }
        });
    }
}
