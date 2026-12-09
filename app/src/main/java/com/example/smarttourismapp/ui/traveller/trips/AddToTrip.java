package com.example.smarttourismapp.ui.traveller.trips;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.ui.common.dialog.ModernDialog;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.traveller.base.TravellerNav;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonObject;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** "Add to trip" from a place page: pick one of the traveller's trips, then describe the stop. */
public final class AddToTrip {

    private AddToTrip() {
    }

    public static void start(@NonNull Fragment host, long placeId, @NonNull String placeName) {
        if (!TravellerNav.isSignedIn(host)) {
            return;
        }
        Map<String, String> q = new HashMap<>();
        q.put("per_page", "50");
        JsonCall.enqueue(host, ApiClient.getTravelApi().getTrips(q), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                List<JsonObject> trips = Json.list(body, "data", "trips");
                if (trips.isEmpty()) {
                    ActionMessage.showInfoWithAction(host, null, host.getString(R.string.tp_no_trips),
                            host.getString(R.string.tp_new), () -> TravellerNav.push(host, TripFormFragment.create()));
                    return;
                }
                String[] labels = new String[trips.size()];
                String[] subtitles = new String[trips.size()];
                for (int i = 0; i < trips.size(); i++) {
                    labels[i] = Json.str(trips.get(i), "title");
                    subtitles[i] = TripUi.dateRange(host.requireContext(), trips.get(i));
                }
                ModernDialog.showSingleChoiceSheet(host.requireContext(), host.getString(R.string.tp_add_to_trip),
                        placeName, labels, subtitles, -1, index -> {
                            JsonObject trip = trips.get(index);
                            StopDialog.show(host, 1, placeId, placeName, stop -> add(host, trip, stop));
                        });
            }

            @Override
            public void onError(@NonNull String message) {
                ActionMessage.showError(host, message);
            }
        });
    }

    private static void add(Fragment host, JsonObject trip, JsonObject stop) {
        JsonCall.enqueue(host, ApiClient.getTravelApi().addItinerary(Json.id(trip), stop), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                ActionMessage.showSuccess(host, host.getString(R.string.tp_added_to, Json.str(trip, "title")));
            }

            @Override
            public void onError(@NonNull String message) {
                ActionMessage.showError(host, message);
            }
        });
    }
}
