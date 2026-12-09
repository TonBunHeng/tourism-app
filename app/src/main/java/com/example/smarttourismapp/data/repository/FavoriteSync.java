package com.example.smarttourismapp.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.smarttourismapp.data.remote.ApiClient;
import com.google.gson.JsonObject;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Saves the wishlist state the traveller chose, with {@code POST travel/favorites} or
 * {@code DELETE travel/favorites/{placeId}}. Unlike {@code favorites/toggle}, the request says
 * which state is wanted, so a double tap or a stale screen cannot flip it the wrong way.
 */
public final class FavoriteSync {

    public interface Result {
        /** @param favorite the state the server now holds, or null when it could not be reached */
        void onResult(@Nullable Boolean favorite);
    }

    private FavoriteSync() {
    }

    public static void setFavorite(long placeId, boolean favorite, @NonNull Result result) {
        if (placeId <= 0) {
            result.onResult(null);
            return;
        }
        Call<JsonObject> call;
        if (favorite) {
            JsonObject body = new JsonObject();
            body.addProperty("place_id", placeId);
            call = ApiClient.getTravelApi().addFavorite(body);
        } else {
            call = ApiClient.getTravelApi().removeFavorite(placeId);
        }
        call.enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(@NonNull Call<JsonObject> c, @NonNull Response<JsonObject> response) {
                result.onResult(serverState(favorite, response.code()));
            }

            @Override
            public void onFailure(@NonNull Call<JsonObject> c, @NonNull Throwable t) {
                result.onResult(null);
            }
        });
    }

    /**
     * 2xx: the wanted state holds. 404 on remove: it was already gone. Anything else (401, 422,
     * 429, 5xx) leaves the state unknown.
     */
    @Nullable
    static Boolean serverState(boolean wanted, int httpCode) {
        if (httpCode >= 200 && httpCode < 300) {
            return wanted;
        }
        if (!wanted && httpCode == 404) {
            return false;
        }
        return null;
    }
}
