package com.example.smarttourismapp.ui.business.owner;

import android.content.Context;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.traveller.base.BaseListFragment;
import com.example.smarttourismapp.ui.traveller.base.CardItem;
import com.example.smarttourismapp.ui.traveller.base.Pickers;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;

/** Events of one business: {@code GET|POST /business/businesses/{id}/events}. */
public class OwnerEventsFragment extends BaseListFragment {

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(R.string.owner_events);
    }

    @Nullable
    @Override
    protected String screenSubtitle() {
        return OwnerUi.businessName(this);
    }

    @NonNull
    @Override
    protected Call<JsonObject> request(int page, @Nullable String filterKey) {
        return OwnerUi.api().events(OwnerUi.businessId(this));
    }

    @NonNull
    @Override
    protected List<CardItem> parse(@NonNull JsonObject body) {
        List<CardItem> items = new ArrayList<>();
        for (JsonObject e : Json.list(JsonCall.data(body), "events", "data")) {
            items.add(OwnerCards.event(requireContext(), e));
        }
        return items;
    }

    @Override
    protected void configureHeaderAction(@NonNull TextView action) {
        action.setText(R.string.owner_new);
        action.setVisibility(View.VISIBLE);
        action.setOnClickListener(v -> showForm());
    }

    @NonNull
    @Override
    protected String emptyMessage() {
        return getString(R.string.owner_no_events);
    }

    @Nullable
    @Override
    protected String emptyActionLabel() {
        return getString(R.string.owner_add_event);
    }

    @Override
    protected void onEmptyAction() {
        showForm();
    }

    @Override
    protected int emptyIcon() {
        return R.drawable.ic_calendar;
    }

    @Override
    protected void onItemClick(@NonNull CardItem item) {
        StringBuilder sb = new StringBuilder();
        sb.append(Json.str(item.source, "description"));
        if (!Json.str(item.source, "location").isEmpty()) {
            sb.append("\n\n").append(Json.str(item.source, "location"));
        }
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                .setTitle(item.title)
                .setMessage(sb.toString().trim().isEmpty() ? (item.meta == null ? "" : item.meta) : sb.toString().trim())
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private void showForm() {
        Context c = requireContext();
        LinearLayout form = OwnerUi.form(c);
        EditText title = OwnerUi.field(form, getString(R.string.owner_field_title) + " *", null, null, OwnerUi.TEXT);
        EditText category = OwnerUi.field(form, getString(R.string.owner_field_category), getString(R.string.owner_hint_event_category), null, OwnerUi.TEXT);
        EditText desc = OwnerUi.field(form, getString(R.string.owner_field_description), null, null, OwnerUi.MULTILINE);
        EditText location = OwnerUi.field(form, getString(R.string.owner_field_location), null, null, OwnerUi.TEXT);
        EditText price = OwnerUi.field(form, getString(R.string.owner_field_price), getString(R.string.owner_hint_event_price), null, OwnerUi.TEXT);
        String[] dates = {"", ""};
        TextView start = OwnerUi.selectorField(form, getString(R.string.owner_field_start_date) + " *", getString(R.string.owner_choose));
        TextView end = OwnerUi.selectorField(form, getString(R.string.owner_field_end_date), getString(R.string.owner_choose));
        start.setOnClickListener(v -> Pickers.pickDate(this, getString(R.string.owner_field_start_date), dates[0], false, d -> {
            dates[0] = d;
            start.setText(d);
        }));
        end.setOnClickListener(v -> Pickers.pickDate(this, getString(R.string.owner_field_end_date), dates[1], false, d -> {
            dates[1] = d;
            end.setText(d);
        }));

        OwnerUi.formDialog(c, getString(R.string.owner_add_event), form, getString(R.string.owner_create), done -> {
            if (!OwnerUi.required(title)) {
                return false;
            }
            if (dates[0].isEmpty()) {
                ActionMessage.showError(this, getString(R.string.owner_error_start_date_required));
                return false;
            }
            if (!dates[1].isEmpty() && dates[1].compareTo(dates[0]) < 0) {
                ActionMessage.showError(this, getString(R.string.owner_error_end_before_start));
                return false;
            }
            JsonObject body = new JsonObject();
            body.addProperty("title", OwnerUi.text(title));
            OwnerUi.putIfNotEmpty(body, "category", category);
            OwnerUi.putIfNotEmpty(body, "description", desc);
            OwnerUi.putIfNotEmpty(body, "location", location);
            OwnerUi.putIfNotEmpty(body, "price", price);
            body.addProperty("start_date", dates[0]);
            if (!dates[1].isEmpty()) {
                body.addProperty("end_date", dates[1]);
            }
            JsonCall.enqueue(this, OwnerUi.api().createEvent(OwnerUi.businessId(this), body), new JsonCall.Result() {
                @Override
                public void onSuccess(@NonNull JsonObject res) {
                    done.run();
                    ActionMessage.showSuccess(OwnerEventsFragment.this, JsonCall.message(res, getString(R.string.owner_saved)));
                    reload();
                }

                @Override
                public void onError(@NonNull String message) {
                    ActionMessage.showError(OwnerEventsFragment.this, message);
                }
            });
            return true;
        });
    }
}
