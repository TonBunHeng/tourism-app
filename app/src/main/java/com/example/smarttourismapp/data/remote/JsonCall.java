package com.example.smarttourismapp.data.remote;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Runs a {@link TravelApi} call for a fragment. Results are dropped once the fragment is
 * detached, and a body with {@code "success": false} is reported as an error with the
 * server's message.
 */
public final class JsonCall {

    public interface Result {
        void onSuccess(@NonNull JsonObject body);

        void onError(@NonNull String message);

        /**
         * Like {@link #onError(String)}, with the API's {@code error.code} when it sent one, or
         * {@link #CODE_NETWORK} / {@link #CODE_UNAUTHENTICATED}. Override it to tell errors apart.
         */
        default void onError(@NonNull String message, @Nullable String code) {
            onError(message);
        }
    }

    /** The request never reached the server (offline, timeout, DNS). */
    public static final String CODE_NETWORK = "network_error";
    /** HTTP 401: the traveller must sign in. */
    public static final String CODE_UNAUTHENTICATED = "unauthenticated";

    private JsonCall() {
    }

    public static void enqueue(@NonNull Fragment owner, @NonNull Call<JsonObject> call, @NonNull Result result) {
        call.enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(@NonNull Call<JsonObject> c, @NonNull Response<JsonObject> response) {
                if (!owner.isAdded()) {
                    return;
                }
                String fallback = owner.getString(R.string.parity_error_generic);
                JsonObject body = response.body();
                if (!response.isSuccessful() || body == null) {
                    if (response.code() == 401) {
                        result.onError(owner.getString(R.string.parity_error_login_required), CODE_UNAUTHENTICATED);
                    } else {
                        String raw = readErrorBody(response);
                        String code = ApiClient.parseErrorCode(raw);
                        // Laravel's own validation errors carry no code; the web reads 422 the same way.
                        if (code == null && response.code() == 422) {
                            code = "invalid_request";
                        }
                        result.onError(ApiClient.parseErrorMessage(raw, fallback), code);
                    }
                    return;
                }
                JsonElement success = body.get("success");
                if (success != null && success.isJsonPrimitive() && !success.getAsBoolean()) {
                    JsonElement message = body.get("message");
                    result.onError(message != null && message.isJsonPrimitive() ? message.getAsString() : fallback,
                            ApiClient.parseErrorCode(body.toString()));
                    return;
                }
                result.onSuccess(body);
            }

            @Override
            public void onFailure(@NonNull Call<JsonObject> c, @NonNull Throwable t) {
                if (owner.isAdded() && !c.isCanceled()) {
                    result.onError(owner.getString(R.string.parity_error_network), CODE_NETWORK);
                }
            }
        });
    }

    @Nullable
    private static String readErrorBody(@NonNull Response<?> response) {
        try {
            return response.errorBody() == null ? null : response.errorBody().string();
        } catch (java.io.IOException | RuntimeException e) {
            return null;
        }
    }

    /** The {@code data} member of a response body, or the body itself when there is none. */
    @Nullable
    public static JsonElement data(@NonNull JsonObject body) {
        JsonElement data = body.get("data");
        return data != null && !data.isJsonNull() ? data : body;
    }

    @Nullable
    public static JsonObject dataObject(@NonNull JsonObject body) {
        JsonElement data = data(body);
        return data != null && data.isJsonObject() ? data.getAsJsonObject() : null;
    }

    @NonNull
    public static String message(@NonNull JsonObject body, @NonNull String fallback) {
        JsonElement m = body.get("message");
        return m != null && m.isJsonPrimitive() && !m.getAsString().isEmpty() ? m.getAsString() : fallback;
    }
}
