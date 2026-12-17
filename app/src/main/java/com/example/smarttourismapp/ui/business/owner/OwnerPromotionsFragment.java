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

/** Promotions of one business: list, create, edit, activate/deactivate, delete. */
public class OwnerPromotionsFragment extends BaseListFragment {

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(R.string.owner_promotions);
    }

    @Nullable
    @Override
    protected String screenSubtitle() {
        return OwnerUi.businessName(this);
    }

    @NonNull
    @Override
    protected Call<JsonObject> request(int page, @Nullable String filterKey) {
        return OwnerUi.api().promotions(OwnerUi.businessId(this));
    }

    @NonNull
    @Override
    protected List<CardItem> parse(@NonNull JsonObject body) {
        List<CardItem> items = new ArrayList<>();
        for (JsonObject p : Json.list(JsonCall.data(body), "promotions", "data")) {
            items.add(OwnerCards.promotion(requireContext(), p));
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
        return getString(R.string.owner_no_promotions);
    }

    @Nullable
    @Override
    protected String emptyActionLabel() {
        return getString(R.string.owner_add_promotion);
    }

    @Override
    protected void onEmptyAction() {
        showForm(null);
    }

    @Override
    protected int emptyIcon() {
        return R.drawable.ic_percent_tag;
    }

    @Override
    protected void onItemClick(@NonNull CardItem item) {
        boolean active = Json.bool(item.source, "is_active");
        OwnerUi.choose(requireContext(), item.title, new String[]{
                getString(R.string.owner_edit),
                getString(active ? R.string.owner_deactivate : R.string.owner_activate),
                getString(R.string.owner_delete)}, i -> {
            if (i == 0) {
                showForm(item.source);
            } else if (i == 1) {
                JsonObject body = new JsonObject();
                body.addProperty("is_active", !active);
                save(item.id, body, null);
            } else {
                Pickers.confirm(requireContext(), getString(R.string.owner_delete_promotion), item.title,
                        getString(R.string.owner_delete), true, () -> delete(item.id));
            }
        });
    }

    private void showForm(@Nullable JsonObject existing) {
        Context c = requireContext();
        LinearLayout form = OwnerUi.form(c);
        EditText title = OwnerUi.field(form, getString(R.string.owner_field_title) + " *", null, Json.str(existing, "title"), OwnerUi.TEXT);
        EditText desc = OwnerUi.field(form, getString(R.string.owner_field_description), null, Json.str(existing, "description"), OwnerUi.MULTILINE);
        EditText pct = OwnerUi.field(form, getString(R.string.owner_field_discount_pct), "10",
                existing == null || Json.num(existing, "discount_percentage") <= 0 ? null : Json.str(existing, "discount_percentage"), OwnerUi.DECIMAL);
        EditText amt = OwnerUi.field(form, getString(R.string.owner_field_discount_amount), "5.00",
                existing == null || Json.num(existing, "discount_amount") <= 0 ? null : Json.str(existing, "discount_amount"), OwnerUi.DECIMAL);
        EditText code = OwnerUi.field(form, getString(R.string.owner_field_promo_code), "SUMMER10", Json.str(existing, "promo_code"),
                android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        String[] dates = {Json.date(Json.str(existing, "start_date")), Json.date(Json.str(existing, "end_date"))};
        TextView start = OwnerUi.selectorField(form, getString(R.string.owner_field_start_date),
                dates[0].isEmpty() ? getString(R.string.owner_choose) : dates[0]);
        TextView end = OwnerUi.selectorField(form, getString(R.string.owner_field_end_date),
                dates[1].isEmpty() ? getString(R.string.owner_choose) : dates[1]);
        start.setOnClickListener(v -> Pickers.pickDate(this, getString(R.string.owner_field_start_date), dates[0], false, d -> {
            dates[0] = d;
            start.setText(d);
        }));
        end.setOnClickListener(v -> Pickers.pickDate(this, getString(R.string.owner_field_end_date), dates[1], false, d -> {
            dates[1] = d;
            end.setText(d);
        }));
        MaterialSwitch active = new MaterialSwitch(c);
        active.setText(R.string.owner_active);
        active.setChecked(existing == null || Json.bool(existing, "is_active"));
        form.addView(active);

        OwnerUi.formDialog(c, getString(existing == null ? R.string.owner_add_promotion : R.string.owner_edit_promotion), form,
                getString(R.string.owner_save), done -> {
                    if (!OwnerUi.required(title)) {
                        return false;
                    }
                    Double p = OwnerUi.number(pct);
                    if (p != null && (p.isNaN() || p < 0 || p > 100)) {
                        pct.setError(getString(R.string.owner_error_range, 0, 100));
                        return false;
                    }
                    Double a = OwnerUi.number(amt);
                    if (a != null && (a.isNaN() || a < 0)) {
                        amt.setError(getString(R.string.owner_error_min, 0));
                        return false;
                    }
                    if (!dates[0].isEmpty() && !dates[1].isEmpty() && dates[1].compareTo(dates[0]) < 0) {
                        ActionMessage.showError(this, getString(R.string.owner_error_end_before_start));
                        return false;
                    }
                    JsonObject body = new JsonObject();
                    body.addProperty("title", OwnerUi.text(title));
                    body.addProperty("description", OwnerUi.text(desc));
                    if (p != null) {
                        body.addProperty("discount_percentage", p);
                    }
                    if (a != null) {
                        body.addProperty("discount_amount", a);
                    }
                    OwnerUi.putIfNotEmpty(body, "promo_code", code);
                    if (!dates[0].isEmpty()) {
                        body.addProperty("start_date", dates[0]);
                    }
                    if (!dates[1].isEmpty()) {
                        body.addProperty("end_date", dates[1]);
                    }
                    body.addProperty("is_active", active.isChecked());
                    save(existing == null ? 0 : Json.id(existing), body, done);
                    return true;
                });
    }

    private void save(long promoId, @NonNull JsonObject body, @Nullable Runnable done) {
        long biz = OwnerUi.businessId(this);
        Call<JsonObject> call = promoId > 0 ? OwnerUi.api().updatePromotion(biz, promoId, body) : OwnerUi.api().createPromotion(biz, body);
        JsonCall.enqueue(this, call, new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject res) {
                if (done != null) {
                    done.run();
                }
                ActionMessage.showSuccess(OwnerPromotionsFragment.this, JsonCall.message(res, getString(R.string.owner_saved)));
                reload();
            }

            @Override
            public void onError(@NonNull String message) {
                ActionMessage.showError(OwnerPromotionsFragment.this, message);
            }
        });
    }

    private void delete(long promoId) {
        JsonCall.enqueue(this, OwnerUi.api().deletePromotion(OwnerUi.businessId(this), promoId), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject res) {
                ActionMessage.showSuccess(OwnerPromotionsFragment.this, getString(R.string.owner_deleted));
                reload();
            }

            @Override
            public void onError(@NonNull String message) {
                ActionMessage.showError(OwnerPromotionsFragment.this, message);
            }
        });
    }
}
