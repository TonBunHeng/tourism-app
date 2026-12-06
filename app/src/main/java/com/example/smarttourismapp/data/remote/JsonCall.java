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
    }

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
                        result.onError(owner.getString(R.string.parity_error_login_required));
                    } else {
                        result.onError(ApiClient.parseErrorMessage(response, fallback));
                    }
                    return;
                }
                JsonElement success = body.get("success");
                if (success != null && success.isJsonPrimitive() && !success.getAsBoolean()) {
                    JsonElement message = body.get("message");
                    result.onError(message != null && message.isJsonPrimitive() ? message.getAsString() : fallback);
                    return;
                }
                result.onSuccess(body);
            }

            @Override
            public void onFailure(@NonNull Call<JsonObject> c, @NonNull Throwable t) {
                if (owner.isAdded() && !c.isCanceled()) {
                    result.onError(owner.getString(R.string.parity_error_network));
                }
            }
        });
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
