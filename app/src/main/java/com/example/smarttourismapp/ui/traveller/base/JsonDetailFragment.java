package com.example.smarttourismapp.ui.traveller.base;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.google.gson.JsonObject;

import retrofit2.Call;

/** Detail screen for one record fetched by id; subclasses render the {@code data} object. */
public abstract class JsonDetailFragment extends BaseDetailFragment {

    protected static final String ARG_ID = "id";

    @NonNull
    protected static Bundle idArgs(long id) {
        Bundle b = new Bundle();
        b.putLong(ARG_ID, id);
        return b;
    }

    protected long argId() {
        return getArguments() != null ? getArguments().getLong(ARG_ID) : 0;
    }

    @NonNull
    protected abstract Call<JsonObject> request();

    protected abstract void render(@NonNull JsonObject data);

    @Override
    protected void load() {
        showLoading(true);
        JsonCall.enqueue(this, request(), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                showLoading(false);
                JsonObject data = JsonCall.dataObject(body);
                if (data == null) {
                    showMessage(getString(R.string.parity_error_generic));
                    return;
                }
                content.removeAllViews();
                render(data);
            }

            @Override
            public void onError(@NonNull String message) {
                showLoading(false);
                showMessage(message);
            }
        });
    }

    /** Opens a URL, phone number (tel:) or map query (geo:), with a fallback message. */
    protected void openExternal(@Nullable String uri) {
        if (uri == null || uri.isEmpty()) {
            return;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(uri)));
        } catch (ActivityNotFoundException e) {
            ActionMessage.showInfo(this, getString(R.string.parity_no_app));
        }
    }

    @NonNull
    protected static String mapUri(double lat, double lng, @NonNull String label) {
        if (lat != 0 || lng != 0) {
            return "geo:" + lat + "," + lng + "?q=" + lat + "," + lng + "(" + Uri.encode(label) + ")";
        }
        return "geo:0,0?q=" + Uri.encode(label + ", Cambodia");
    }
}
