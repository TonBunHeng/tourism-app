package com.example.smarttourismapp.ui.traveller.trips;

import android.content.Context;
import android.os.Bundle;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.ui.common.dialog.ModernDialog;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.traveller.base.BaseDetailFragment;
import com.example.smarttourismapp.ui.traveller.base.Pickers;
import com.example.smarttourismapp.ui.traveller.base.TravellerNav;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.Json;
import com.example.smarttourismapp.utils.KeyboardUtils;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.Locale;

import retrofit2.Call;

/** Create or edit a trip (title, destination, dates, travellers, budget, status, notes). */
public class TripFormFragment extends BaseDetailFragment {

    private static final String ARG_TRIP = "trip_json";
    private static final String[] STATUSES = {"planning", "confirmed", "completed", "cancelled"};

    @Nullable
    private JsonObject existing;
    private String startDate = "";
    private String endDate = "";
    private int statusIndex;
    private EditText etTitle;
    private EditText etDestination;
    private EditText etTravelers;
    private EditText etBudget;
    private EditText etNotes;
    private boolean saving;

    @NonNull
    public static TripFormFragment create() {
        return new TripFormFragment();
    }

    @NonNull
    public static TripFormFragment edit(@NonNull JsonObject trip) {
        Bundle args = new Bundle();
        JsonObject copy = trip.deepCopy();
        copy.remove("itineraries");
        args.putString(ARG_TRIP, copy.toString());
        TripFormFragment f = new TripFormFragment();
        f.setArguments(args);
        return f;
    }

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(isEditing() ? R.string.tp_edit_title : R.string.tp_new_title);
    }

    private boolean isEditing() {
        return getArguments() != null && getArguments().getString(ARG_TRIP) != null;
    }

    @Override
    protected boolean refreshable() {
        return false;
    }

    @Override
    protected void load() {
        if (isEditing() && existing == null) {
            existing = JsonParser.parseString(getArguments().getString(ARG_TRIP)).getAsJsonObject();
            startDate = Json.date(Json.str(existing, "start_date"));
            endDate = Json.date(Json.str(existing, "end_date"));
            String status = Json.str(existing, "status");
            for (int i = 0; i < STATUSES.length; i++) {
                if (STATUSES[i].equals(status)) {
                    statusIndex = i;
                }
            }
        }
        Context c = requireContext();
        content.removeAllViews();
        LinearLayout card = UiKit.card(c);

        card.addView(UiKit.label(c, getString(R.string.tp_field_title)));
        etTitle = UiKit.input(c, getString(R.string.tp_field_title_hint), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        card.addView(etTitle);
        card.addView(UiKit.label(c, getString(R.string.tp_field_destination)));
        etDestination = UiKit.input(c, getString(R.string.tp_field_destination_hint), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        card.addView(etDestination);

        card.addView(UiKit.label(c, getString(R.string.tp_field_start)));
        TextView start = UiKit.selector(c, startDate.isEmpty() ? getString(R.string.tp_pick_date) : startDate);
        card.addView(start);
        card.addView(UiKit.label(c, getString(R.string.tp_field_end)));
        TextView end = UiKit.selector(c, endDate.isEmpty() ? getString(R.string.tp_pick_date) : endDate);
        card.addView(end);
        start.setOnClickListener(v -> Pickers.pickDate(this, getString(R.string.tp_field_start), startDate, false, iso -> {
            startDate = iso;
            start.setText(iso);
            if (!endDate.isEmpty() && endDate.compareTo(iso) < 0) {
                endDate = iso;
                end.setText(iso);
            }
        }));
        end.setOnClickListener(v -> Pickers.pickDate(this, getString(R.string.tp_field_end),
                endDate.isEmpty() ? startDate : endDate, false, iso -> {
                    if (!startDate.isEmpty() && iso.compareTo(startDate) < 0) {
                        ActionMessage.showWarning(this, getString(R.string.tp_error_end_before_start));
                        return;
                    }
                    endDate = iso;
                    end.setText(iso);
                }));

        card.addView(UiKit.label(c, getString(R.string.tp_field_travelers)));
        etTravelers = UiKit.input(c, "1", InputType.TYPE_CLASS_NUMBER);
        card.addView(etTravelers);
        card.addView(UiKit.label(c, getString(R.string.tp_field_budget)));
        etBudget = UiKit.input(c, getString(R.string.tp_field_budget_hint), InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        card.addView(etBudget);

        card.addView(UiKit.label(c, getString(R.string.tp_field_status)));
        TextView status = UiKit.selector(c, statusLabel(statusIndex));
        status.setOnClickListener(v -> {
            String[] labels = new String[STATUSES.length];
            for (int i = 0; i < STATUSES.length; i++) {
                labels[i] = statusLabel(i);
            }
            ModernDialog.showSingleChoiceSheet(c, getString(R.string.tp_field_status), "", labels, null, statusIndex, index -> {
                statusIndex = index;
                status.setText(labels[index]);
            });
        });
        card.addView(status);

        card.addView(UiKit.label(c, getString(R.string.tp_field_notes)));
        etNotes = UiKit.input(c, getString(R.string.tp_field_notes_hint),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        card.addView(etNotes);
        content.addView(card);

        if (existing != null) {
            etTitle.setText(Json.str(existing, "title"));
            etDestination.setText(Json.str(existing, "destination"));
            etTravelers.setText(String.valueOf(Math.max(1, Json.integer(existing, "travelers"))));
            double budget = Json.num(existing, "budget");
            if (budget > 0) {
                etBudget.setText(budget == Math.rint(budget) ? String.valueOf((long) budget) : String.valueOf(budget));
            }
            etNotes.setText(Json.str(existing, "notes"));
        }
        setPrimary(getString(isEditing() ? R.string.tp_save : R.string.tp_create), v -> save());
    }

    private String statusLabel(int index) {
        switch (STATUSES[index]) {
            case "confirmed": return getString(R.string.tp_status_confirmed);
            case "completed": return getString(R.string.tp_status_completed);
            case "cancelled": return getString(R.string.tp_status_cancelled);
            default: return getString(R.string.tp_status_planning);
        }
    }

    private void save() {
        if (saving) {
            return;
        }
        String title = etTitle.getText().toString().trim();
        if (title.isEmpty()) {
            etTitle.setError(getString(R.string.parity_error_required));
            etTitle.requestFocus();
            return;
        }
        int travelers = 1;
        try {
            travelers = Math.max(1, Math.min(50, Integer.parseInt(etTravelers.getText().toString().trim())));
        } catch (NumberFormatException ignored) {
        }
        KeyboardUtils.hideKeyboard(etTitle);

        JsonObject body = new JsonObject();
        body.addProperty("title", title);
        String destination = etDestination.getText().toString().trim();
        body.addProperty("destination", destination);
        if (!startDate.isEmpty()) {
            body.addProperty("start_date", startDate);
        }
        if (!endDate.isEmpty()) {
            body.addProperty("end_date", endDate);
        }
        body.addProperty("travelers", travelers);
        String budget = etBudget.getText().toString().trim();
        if (!budget.isEmpty()) {
            try {
                body.addProperty("budget", Double.parseDouble(budget));
            } catch (NumberFormatException e) {
                etBudget.setError(getString(R.string.tp_error_budget));
                return;
            }
        }
        body.addProperty("currency", "USD");
        body.addProperty("status", STATUSES[statusIndex].toLowerCase(Locale.US));
        String notes = etNotes.getText().toString().trim();
        body.addProperty("notes", notes);

        Call<JsonObject> call = existing != null
                ? ApiClient.getTravelApi().updateTrip(Json.id(existing), body)
                : ApiClient.getTravelApi().createTrip(body);
        saving = true;
        setBusy(true);
        JsonCall.enqueue(this, call, new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject response) {
                saving = false;
                setBusy(false);
                ActionMessage.showSuccess(TripFormFragment.this, getString(existing != null ? R.string.tp_saved : R.string.tp_created));
                if (existing != null) {
                    goBack();
                    return;
                }
                long id = Json.id(JsonCall.dataObject(response));
                if (id > 0) {
                    TravellerNav.replaceCurrent(TripFormFragment.this, TripDetailFragment.newInstance(id));
                } else {
                    goBack();
                }
            }

            @Override
            public void onError(@NonNull String message) {
                saving = false;
                setBusy(false);
                ActionMessage.showError(TripFormFragment.this, message);
            }
        });
    }
}
