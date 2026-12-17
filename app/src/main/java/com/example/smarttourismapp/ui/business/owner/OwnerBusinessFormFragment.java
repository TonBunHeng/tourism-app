package com.example.smarttourismapp.ui.business.owner;

import android.content.Context;
import android.util.Patterns;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.traveller.base.BaseDetailFragment;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.Json;
import com.example.smarttourismapp.utils.KeyboardUtils;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Create ({@code POST /business/businesses}) or edit ({@code PUT /business/businesses/{id}}) a
 * business. Client checks mirror the backend rules (StoreBusinessRequest / UpdateBusinessRequest);
 * server validation messages are shown as they come back.
 */
public class OwnerBusinessFormFragment extends BaseDetailFragment {

    private long businessId;
    private EditText etName, etDescription, etAddress, etPhone, etEmail, etWebsite, etPrice, etLat, etLng;
    private TextView selCategory, selProvince, selStatus;
    private final List<JsonObject> categories = new ArrayList<>();
    private final List<JsonObject> provinces = new ArrayList<>();
    private long categoryId;
    private long provinceId;
    private String status = "active";

    private boolean isEdit() {
        return businessId > 0;
    }

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(OwnerUi.businessId(this) > 0 ? R.string.owner_edit_business : R.string.owner_create_business);
    }

    @Override
    protected boolean refreshable() {
        return false;
    }

    @Override
    protected void load() {
        // Not refreshable, so this runs once per view.
        businessId = OwnerUi.businessId(this);
        buildForm();
        loadLookups();
        if (isEdit()) {
            showLoading(true);
            JsonCall.enqueue(this, OwnerUi.api().business(businessId), new JsonCall.Result() {
                @Override
                public void onSuccess(@NonNull JsonObject body) {
                    showLoading(false);
                    fill(JsonCall.dataObject(body));
                }

                @Override
                public void onError(@NonNull String message) {
                    showLoading(false);
                    showMessage(message);
                }
            });
        }
        setPrimary(getString(isEdit() ? R.string.owner_save : R.string.owner_create), v -> submit());
    }

    private void buildForm() {
        Context c = requireContext();
        content.removeAllViews();
        LinearLayout form = UiKit.card(c);
        etName = OwnerUi.field(form, getString(R.string.owner_field_name) + " *", getString(R.string.owner_hint_business_name), null, OwnerUi.TEXT);
        etDescription = OwnerUi.field(form, getString(R.string.owner_field_description), null, null, OwnerUi.MULTILINE);
        selCategory = OwnerUi.selectorField(form, getString(R.string.owner_field_category), getString(R.string.owner_choose));
        selCategory.setOnClickListener(v -> pick(categories, R.string.owner_field_category, true));
        selProvince = OwnerUi.selectorField(form, getString(R.string.owner_field_province), getString(R.string.owner_choose));
        selProvince.setOnClickListener(v -> pick(provinces, R.string.owner_field_province, false));
        etAddress = OwnerUi.field(form, getString(R.string.owner_field_address), null, null, OwnerUi.TEXT);
        etPhone = OwnerUi.field(form, getString(R.string.owner_field_phone), null, null, OwnerUi.PHONE);
        etEmail = OwnerUi.field(form, getString(R.string.owner_field_email), null, null, OwnerUi.EMAIL);
        etWebsite = OwnerUi.field(form, getString(R.string.owner_field_website), "https://", null, OwnerUi.URI);
        etPrice = OwnerUi.field(form, getString(R.string.owner_field_price_range), "$$", null, OwnerUi.TEXT);
        etLat = OwnerUi.field(form, getString(R.string.owner_field_latitude), "11.5564", null, OwnerUi.SIGNED_DECIMAL);
        etLng = OwnerUi.field(form, getString(R.string.owner_field_longitude), "104.9282", null, OwnerUi.SIGNED_DECIMAL);
        if (isEdit()) {
            selStatus = OwnerUi.selectorField(form, getString(R.string.owner_field_status), OwnerUi.status(status));
            selStatus.setOnClickListener(v -> OwnerUi.choose(c, getString(R.string.owner_field_status),
                    new String[]{getString(R.string.owner_active), getString(R.string.owner_inactive)}, i -> {
                        status = i == 0 ? "active" : "inactive";
                        selStatus.setText(OwnerUi.status(status));
                    }));
        } else {
            form.addView(UiKit.caption(c, getString(R.string.owner_new_business_note)));
        }
        content.addView(form);
    }

    private void loadLookups() {
        JsonCall.enqueue(this, OwnerUi.api().categories(), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                categories.clear();
                categories.addAll(Json.list(JsonCall.data(body), "categories", "data"));
                syncSelectorLabels();
            }

            @Override
            public void onError(@NonNull String message) {
            }
        });
        JsonCall.enqueue(this, OwnerUi.api().provinces(), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                provinces.clear();
                provinces.addAll(Json.list(JsonCall.data(body), "provinces", "data"));
                syncSelectorLabels();
            }

            @Override
            public void onError(@NonNull String message) {
            }
        });
    }

    private void pick(@NonNull List<JsonObject> source, int title, boolean category) {
        if (source.isEmpty()) {
            ActionMessage.showWarning(this, getString(R.string.owner_lookup_unavailable));
            return;
        }
        String[] names = new String[source.size() + 1];
        names[0] = getString(R.string.owner_none);
        for (int i = 0; i < source.size(); i++) {
            names[i + 1] = Json.str(source.get(i), "name");
        }
        OwnerUi.choose(requireContext(), getString(title), names, i -> {
            long id = i == 0 ? 0 : Json.id(source.get(i - 1));
            if (category) {
                categoryId = id;
            } else {
                provinceId = id;
            }
            syncSelectorLabels();
        });
    }

    private void syncSelectorLabels() {
        if (selCategory == null) {
            return;
        }
        selCategory.setText(nameFor(categories, categoryId));
        selProvince.setText(nameFor(provinces, provinceId));
    }

    @NonNull
    private String nameFor(@NonNull List<JsonObject> source, long id) {
        if (id <= 0) {
            return getString(R.string.owner_choose);
        }
        for (JsonObject o : source) {
            if (Json.id(o) == id) {
                return Json.str(o, "name");
            }
        }
        return "#" + id;
    }

    private void fill(@Nullable JsonObject b) {
        if (b == null) {
            return;
        }
        etName.setText(Json.str(b, "name"));
        etDescription.setText(Json.str(b, "description"));
        etAddress.setText(Json.str(b, "address"));
        etPhone.setText(Json.str(b, "phone"));
        etEmail.setText(Json.str(b, "email"));
        etWebsite.setText(Json.str(b, "website"));
        etPrice.setText(Json.str(b, "price_range"));
        etLat.setText(Json.str(b, "latitude"));
        etLng.setText(Json.str(b, "longitude"));
        categoryId = Json.id(b, "category_id");
        provinceId = Json.id(b, "province_id");
        status = Json.str(b, "status").isEmpty() ? "active" : Json.str(b, "status");
        if (selStatus != null) {
            selStatus.setText(OwnerUi.status(status));
        }
        syncSelectorLabels();
    }

    private void submit() {
        if (!OwnerUi.required(etName)) {
            return;
        }
        if (OwnerUi.text(etName).length() > 150) {
            etName.setError(getString(R.string.owner_error_max, 150));
            return;
        }
        String email = OwnerUi.text(etEmail);
        if (!email.isEmpty() && !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError(getString(R.string.owner_error_email));
            etEmail.requestFocus();
            return;
        }
        Double lat = OwnerUi.number(etLat);
        Double lng = OwnerUi.number(etLng);
        if ((lat != null && (lat.isNaN() || lat < -90 || lat > 90))) {
            etLat.setError(getString(R.string.owner_error_range, -90, 90));
            return;
        }
        if ((lng != null && (lng.isNaN() || lng < -180 || lng > 180))) {
            etLng.setError(getString(R.string.owner_error_range, -180, 180));
            return;
        }

        JsonObject body = new JsonObject();
        body.addProperty("name", OwnerUi.text(etName));
        body.addProperty("description", OwnerUi.text(etDescription));
        body.addProperty("address", OwnerUi.text(etAddress));
        body.addProperty("phone", OwnerUi.text(etPhone));
        body.addProperty("website", OwnerUi.text(etWebsite));
        body.addProperty("price_range", OwnerUi.text(etPrice));
        if (!email.isEmpty()) {
            body.addProperty("email", email);
        }
        if (categoryId > 0) {
            body.addProperty("category_id", categoryId);
        }
        if (provinceId > 0) {
            body.addProperty("province_id", provinceId);
        }
        if (lat != null) {
            body.addProperty("latitude", lat);
        }
        if (lng != null) {
            body.addProperty("longitude", lng);
        }
        if (isEdit()) {
            body.addProperty("status", status);
        }

        KeyboardUtils.hideKeyboard(requireView());
        setBusy(true);
        JsonCall.enqueue(this, isEdit() ? OwnerUi.api().updateBusiness(businessId, body) : OwnerUi.api().createBusiness(body),
                new JsonCall.Result() {
                    @Override
                    public void onSuccess(@NonNull JsonObject res) {
                        ActionMessage.showSuccess(OwnerBusinessFormFragment.this,
                                JsonCall.message(res, getString(R.string.owner_saved)));
                        goBack();
                    }

                    @Override
                    public void onError(@NonNull String message) {
                        setBusy(false);
                        ActionMessage.showError(OwnerBusinessFormFragment.this, message);
                    }
                });
    }
}
