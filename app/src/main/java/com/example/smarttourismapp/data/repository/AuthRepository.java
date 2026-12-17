package com.example.smarttourismapp.data.repository;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.local.preferences.SessionManager;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.ApiService;
import com.example.smarttourismapp.data.remote.RealtimeProfileManager;
import com.example.smarttourismapp.data.remote.requests.LoginRequest;
import com.example.smarttourismapp.data.remote.requests.RegisterRequest;
import com.example.smarttourismapp.data.remote.requests.UpdatePasswordRequest;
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
                        completeTravellerSignIn(data, callback);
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

    /**
     * Exchanges a Google ID token for an API session ({@code POST travel/auth/google}). The
     * server verifies the token with Google and takes the identity from it, never from the app.
     */
    public void googleLogin(@NonNull String idToken, @NonNull AuthCallback<User> callback) {
        com.google.gson.JsonObject body = new com.google.gson.JsonObject();
        body.addProperty("id_token", idToken);
        apiService.googleLogin(body).enqueue(new Callback<ApiResponse<AuthData>>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<AuthData>> call,
                    @NonNull Response<ApiResponse<AuthData>> response
            ) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    AuthData data = response.body().getData();
                    if (data != null && data.getUser() != null && data.getToken() != null) {
                        completeTravellerSignIn(data, callback);
                        return;
                    }
                }
                callback.onError(ApiClient.parseErrorMessage(response, "Google sign-in failed. Please try again."));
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
                        completeTravellerSignIn(data, callback);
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

    public void deleteProfileAvatar(@NonNull AuthCallback<User> callback) {
        apiService.deleteProfileAvatar().enqueue(new Callback<ApiResponse<User>>() {
            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<User>> call,
                    @NonNull Response<ApiResponse<User>> response
            ) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    User user = response.body().getData();
                    if (user == null) {
                        user = sessionManager.getUser();
                        if (user != null) {
                            user.setAvatar(null);
                        }
                    }
                    if (user != null) {
                        sessionManager.saveUser(user);
                    }
                    callback.onSuccess(user);
                    return;
                }
                callback.onError(ApiClient.parseErrorMessage(response, "Failed to remove profile photo."));
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<User>> call, @NonNull Throwable t) {
                callback.onError("Network error: " + (t.getMessage() != null ? t.getMessage() : "Unable to connect to server."));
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
        updateProfile(name, email, phone, location, bio, new AuthCallback<User>() {
            @Override
            public void onSuccess(User updatedUser) {
                if (avatarFile != null && avatarFile.exists()) {
                    uploadProfileAvatar(avatarFile, callback);
                } else {
                    callback.onSuccess(updatedUser);
                }
            }

            @Override
            public void onError(String message) {
                callback.onError(message);
            }
        });
    }

    public void updatePassword(
            String currentPassword,
            String newPassword,
            String confirmPassword,
            @NonNull AuthCallback<String> callback
    ) {
        apiService.updatePassword(new UpdatePasswordRequest(currentPassword, newPassword, confirmPassword))
                .enqueue(new Callback<ApiResponse<Object>>() {
                    @Override
                    public void onResponse(
                            @NonNull Call<ApiResponse<Object>> call,
                            @NonNull Response<ApiResponse<Object>> response
                    ) {
                        if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                            String msg = response.body().getMessage();
                            callback.onSuccess(msg != null && !msg.isEmpty()
                                    ? msg
                                    : "Password updated successfully");
                            return;
                        }
                        callback.onError(ApiClient.parseErrorMessage(response, "Failed to update password."));
                    }

                    @Override
                    public void onFailure(@NonNull Call<ApiResponse<Object>> call, @NonNull Throwable t) {
                        callback.onError("Network error: " + (t.getMessage() != null ? t.getMessage() : "Unable to connect to server."));
                    }
                });
    }

    /**
     * The mobile app is for travellers only. A business owner account is signed out again
     * at once (its new token revoked, nothing saved) and told to use the web Business Hub.
     */
    private void completeTravellerSignIn(@NonNull AuthData data, @NonNull AuthCallback<User> callback) {
        if (data.getUser().isBusinessOwner()) {
            apiService.logoutToken("Bearer " + data.getToken()).enqueue(new Callback<ApiResponse<Object>>() {
                @Override
                public void onResponse(@NonNull Call<ApiResponse<Object>> call, @NonNull Response<ApiResponse<Object>> response) {
                }

                @Override
                public void onFailure(@NonNull Call<ApiResponse<Object>> call, @NonNull Throwable t) {
                }
            });
            callback.onError(appContext.getString(R.string.auth_business_account_web));
            return;
        }
        sessionManager.saveAuthSession(data.getToken(), data.getUser());
        callback.onSuccess(data.getUser());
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
                SavedRepository.getInstance().clearSessionFavorites();
                onComplete.run();
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<Object>> call, @NonNull Throwable t) {
                RealtimeProfileManager.getInstance(appContext).disconnect();
                sessionManager.clearSession();
                SavedRepository.getInstance().clearSessionFavorites();
                onComplete.run();
            }
        });
    }
}
