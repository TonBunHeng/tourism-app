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
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;

/** Services of one business: list, add, edit, toggle availability, delete. */
public class OwnerServicesFragment extends BaseListFragment {

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(R.string.owner_services);
    }

    @Nullable
    @Override
    protected String screenSubtitle() {
        return OwnerUi.businessName(this);
    }

    @NonNull
    @Override
    protected Call<JsonObject> request(int page, @Nullable String filterKey) {
        return OwnerUi.api().services(OwnerUi.businessId(this));
    }

    @NonNull
    @Override
    protected List<CardItem> parse(@NonNull JsonObject body) {
        List<CardItem> items = new ArrayList<>();
        for (JsonObject s : Json.list(JsonCall.data(body), "services", "data")) {
            items.add(OwnerCards.service(requireContext(), s));
        }
        return items;
    }

    @Override
    protected void configureHeaderAction(@NonNull TextView action) {
        action.setText(R.string.owner_new);
        action.setVisibility(View.VISIBLE);
        action.setOnClickListener(v -> showForm(null));
    }

    @NonNull
    @Override
    protected String emptyMessage() {
        return getString(R.string.owner_no_services);
    }

    @Nullable
    @Override
    protected String emptyActionLabel() {
        return getString(R.string.owner_add_service);
    }

    @Override
    protected void onEmptyAction() {
        showForm(null);
    }

    @Override
    protected int emptyIcon() {
        return R.drawable.ic_tag;
    }

    @Override
    protected void onItemClick(@NonNull CardItem item) {
        boolean available = Json.bool(item.source, "is_available");
        OwnerUi.choose(requireContext(), item.title, new String[]{
                getString(R.string.owner_edit),
                getString(available ? R.string.owner_mark_unavailable : R.string.owner_mark_available),
                getString(R.string.owner_delete)}, i -> {
            if (i == 0) {
                showForm(item.source);
            } else if (i == 1) {
                JsonObject body = new JsonObject();
                body.addProperty("is_available", !available);
                save(item.id, body, null);
            } else {
                Pickers.confirm(requireContext(), getString(R.string.owner_delete_service), item.title,
                        getString(R.string.owner_delete), true, () -> delete(item.id));
            }
        });
    }

    private void showForm(@Nullable JsonObject existing) {
        Context c = requireContext();
        LinearLayout form = OwnerUi.form(c);
        EditText name = OwnerUi.field(form, getString(R.string.owner_field_name) + " *", null, Json.str(existing, "name"), OwnerUi.TEXT);
        EditText desc = OwnerUi.field(form, getString(R.string.owner_field_description), null, Json.str(existing, "description"), OwnerUi.MULTILINE);
        EditText price = OwnerUi.field(form, getString(R.string.owner_field_price), "0.00", existing == null ? null : Json.str(existing, "price"), OwnerUi.DECIMAL);
        EditText currency = OwnerUi.field(form, getString(R.string.owner_field_currency), "USD",
                existing == null ? "USD" : Json.str(existing, "currency"), OwnerUi.TEXT);
        EditText duration = OwnerUi.field(form, getString(R.string.owner_field_duration), "60",
                existing == null || Json.integer(existing, "duration_minutes") <= 0 ? null : String.valueOf(Json.integer(existing, "duration_minutes")),
                OwnerUi.NUMBER);
        MaterialSwitch available = new MaterialSwitch(c);
        available.setText(R.string.owner_available);
        available.setChecked(existing == null || Json.bool(existing, "is_available"));
        form.addView(available);

        OwnerUi.formDialog(c, getString(existing == null ? R.string.owner_add_service : R.string.owner_edit_service), form,
                getString(R.string.owner_save), done -> {
                    if (!OwnerUi.required(name)) {
                        return false;
                    }
                    Double p = OwnerUi.number(price);
                    if (p != null && (p.isNaN() || p < 0)) {
                        price.setError(getString(R.string.owner_error_min, 0));
                        return false;
                    }
                    Double d = OwnerUi.number(duration);
                    if (d != null && (d.isNaN() || d < 1)) {
                        duration.setError(getString(R.string.owner_error_min, 1));
                        return false;
                    }
                    JsonObject body = new JsonObject();
                    body.addProperty("name", OwnerUi.text(name));
                    body.addProperty("description", OwnerUi.text(desc));
                    if (p != null) {
                        body.addProperty("price", p);
                    }
                    String cur = OwnerUi.text(currency);
                    if (!cur.isEmpty()) {
                        body.addProperty("currency", cur.toUpperCase(java.util.Locale.US));
                    }
                    if (d != null) {
                        body.addProperty("duration_minutes", d.intValue());
                    }
                    body.addProperty("is_available", available.isChecked());
                    save(existing == null ? 0 : Json.id(existing), body, done);
                    return true;
                });
    }

    private void save(long serviceId, @NonNull JsonObject body, @Nullable Runnable done) {
        long biz = OwnerUi.businessId(this);
        Call<JsonObject> call = serviceId > 0 ? OwnerUi.api().updateService(biz, serviceId, body) : OwnerUi.api().createService(biz, body);
        JsonCall.enqueue(this, call, new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject res) {
                if (done != null) {
                    done.run();
                }
                ActionMessage.showSuccess(OwnerServicesFragment.this, JsonCall.message(res, getString(R.string.owner_saved)));
                reload();
            }

            @Override
            public void onError(@NonNull String message) {
                ActionMessage.showError(OwnerServicesFragment.this, message);
            }
        });
    }

    private void delete(long serviceId) {
        JsonCall.enqueue(this, OwnerUi.api().deleteService(OwnerUi.businessId(this), serviceId), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject res) {
                ActionMessage.showSuccess(OwnerServicesFragment.this, getString(R.string.owner_deleted));
                reload();
            }

            @Override
            public void onError(@NonNull String message) {
                ActionMessage.showError(OwnerServicesFragment.this, message);
            }
        });
    }
}
