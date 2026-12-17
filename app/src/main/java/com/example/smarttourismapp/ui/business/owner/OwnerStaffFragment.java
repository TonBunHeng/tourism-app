package com.example.smarttourismapp.ui.business.owner;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.util.Patterns;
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
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;

/**
 * Staff across the owner's businesses ({@code /business/staff}): add, change role,
 * activate/deactivate and remove. A new account without a chosen password gets a one-time
 * password from the server, shown once here so the owner can pass it on.
 */
public class OwnerStaffFragment extends BaseListFragment {

    static final String[] ROLES = {"business_manager", "hotel_staff", "restaurant_staff", "tour_guide", "driver", "booking_manager", "finance_staff"};

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(R.string.owner_staff);
    }

    @NonNull
    @Override
    protected Call<JsonObject> request(int page, @Nullable String filterKey) {
        return OwnerUi.api().staff(OwnerUi.query());
    }

    @NonNull
    @Override
    protected List<CardItem> parse(@NonNull JsonObject body) {
        List<CardItem> items = new ArrayList<>();
        for (JsonObject m : Json.list(JsonCall.data(body), "members")) {
            items.add(OwnerCards.staff(requireContext(), m));
        }
        return items;
    }

    @Override
    protected void configureHeaderAction(@NonNull TextView action) {
        action.setText(R.string.owner_add);
        action.setVisibility(View.VISIBLE);
        action.setOnClickListener(v -> startAdd());
    }

    @NonNull
    @Override
    protected String emptyMessage() {
        return getString(R.string.owner_no_staff);
    }

    @Nullable
    @Override
    protected String emptyActionLabel() {
        return getString(R.string.owner_add_staff);
    }

    @Override
    protected void onEmptyAction() {
        startAdd();
    }

    @Override
    protected int emptyIcon() {
        return R.drawable.ic_biz_group;
    }

    @NonNull
    private String[] roleLabels() {
        String[] labels = new String[ROLES.length];
        for (int i = 0; i < ROLES.length; i++) {
            labels[i] = OwnerUi.status(ROLES[i]);
        }
        return labels;
    }

    @Override
    protected void onItemClick(@NonNull CardItem item) {
        boolean active = Json.bool(item.source, "is_active");
        OwnerUi.choose(requireContext(), item.title, new String[]{
                getString(R.string.owner_change_role),
                getString(active ? R.string.owner_deactivate : R.string.owner_activate),
                getString(R.string.owner_remove)}, i -> {
            if (i == 0) {
                OwnerUi.choose(requireContext(), getString(R.string.owner_change_role), roleLabels(), r -> {
                    JsonObject body = new JsonObject();
                    body.addProperty("role", ROLES[r]);
                    update(item.id, body);
                });
            } else if (i == 1) {
                JsonObject body = new JsonObject();
                body.addProperty("is_active", !active);
                update(item.id, body);
            } else {
                Pickers.confirm(requireContext(), getString(R.string.owner_remove_staff), getString(R.string.owner_remove_staff_msg, item.title),
                        getString(R.string.owner_remove), true, () -> remove(item.id));
            }
        });
    }

    /** Loads the owner's businesses first so the employee can be attached to one. */
    private void startAdd() {
        JsonCall.enqueue(this, OwnerUi.api().businesses(OwnerUi.query("per_page", "50")), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                List<JsonObject> businesses = Json.list(JsonCall.data(body), "businesses");
                if (businesses.isEmpty()) {
                    ActionMessage.showWarning(OwnerStaffFragment.this, getString(R.string.owner_create_business_first));
                    return;
                }
                showAddForm(businesses);
            }

            @Override
            public void onError(@NonNull String message) {
                ActionMessage.showError(OwnerStaffFragment.this, message);
            }
        });
    }

    private void showAddForm(@NonNull List<JsonObject> businesses) {
        Context c = requireContext();
        LinearLayout form = OwnerUi.form(c);
        long[] businessId = {Json.id(businesses.get(0))};
        int[] role = {1};
        TextView biz = OwnerUi.selectorField(form, getString(R.string.owner_business) + " *", Json.str(businesses.get(0), "name"));
        biz.setOnClickListener(v -> {
            String[] names = new String[businesses.size()];
            for (int i = 0; i < names.length; i++) {
                names[i] = Json.str(businesses.get(i), "name");
            }
            OwnerUi.choose(c, getString(R.string.owner_business), names, i -> {
                businessId[0] = Json.id(businesses.get(i));
                biz.setText(names[i]);
            });
        });
        EditText email = OwnerUi.field(form, getString(R.string.owner_field_email) + " *", "staff@example.com", null, OwnerUi.EMAIL);
        EditText name = OwnerUi.field(form, getString(R.string.owner_field_name), null, null,
                android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        EditText phone = OwnerUi.field(form, getString(R.string.owner_field_phone), null, null, OwnerUi.PHONE);
        TextView roleSel = OwnerUi.selectorField(form, getString(R.string.owner_field_role), OwnerUi.status(ROLES[role[0]]));
        roleSel.setOnClickListener(v -> OwnerUi.choose(c, getString(R.string.owner_field_role), roleLabels(), i -> {
            role[0] = i;
            roleSel.setText(OwnerUi.status(ROLES[i]));
        }));
        EditText password = OwnerUi.field(form, getString(R.string.owner_field_password), getString(R.string.owner_hint_staff_password), null, OwnerUi.PASSWORD);
        form.addView(com.example.smarttourismapp.ui.traveller.base.UiKit.caption(c, getString(R.string.owner_staff_password_note)));

        OwnerUi.formDialog(c, getString(R.string.owner_add_staff), form, getString(R.string.owner_add), done -> {
            String mail = OwnerUi.text(email);
            if (!Patterns.EMAIL_ADDRESS.matcher(mail).matches()) {
                email.setError(getString(R.string.owner_error_email));
                email.requestFocus();
                return false;
            }
            String pw = OwnerUi.text(password);
            if (!pw.isEmpty() && pw.length() < 8) {
                password.setError(getString(R.string.owner_error_password_min, 8));
                return false;
            }
            JsonObject body = new JsonObject();
            body.addProperty("business_id", businessId[0]);
            body.addProperty("email", mail);
            OwnerUi.putIfNotEmpty(body, "name", name);
            OwnerUi.putIfNotEmpty(body, "phone", phone);
            body.addProperty("role", ROLES[role[0]]);
            if (!pw.isEmpty()) {
                body.addProperty("password", pw);
            }
            JsonCall.enqueue(this, OwnerUi.api().addStaff(body), new JsonCall.Result() {
                @Override
                public void onSuccess(@NonNull JsonObject res) {
                    done.run();
                    ActionMessage.showSuccess(OwnerStaffFragment.this, JsonCall.message(res, getString(R.string.owner_saved)));
                    String temp = Json.str(JsonCall.dataObject(res), "temporary_password");
                    if (!temp.isEmpty()) {
                        showTemporaryPassword(mail, temp);
                    }
                    reload();
                }

                @Override
                public void onError(@NonNull String message) {
                    ActionMessage.showError(OwnerStaffFragment.this, message);
                }
            });
            return true;
        });
    }

    private void showTemporaryPassword(@NonNull String email, @NonNull String password) {
        Context c = requireContext();
        new MaterialAlertDialogBuilder(c)
                .setTitle(R.string.owner_temp_password_title)
                .setMessage(getString(R.string.owner_temp_password_msg, email, password))
                .setCancelable(false)
                .setPositiveButton(R.string.owner_copy, (d, w) -> {
                    ClipboardManager cm = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
                    if (cm != null) {
                        cm.setPrimaryClip(ClipData.newPlainText("password", password));
                        ActionMessage.showSuccess(this, getString(R.string.owner_copied));
                    }
                })
                .setNegativeButton(R.string.owner_done, null)
                .show();
    }

    private void update(long memberId, @NonNull JsonObject body) {
        JsonCall.enqueue(this, OwnerUi.api().updateStaff(memberId, body), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject res) {
                ActionMessage.showSuccess(OwnerStaffFragment.this, JsonCall.message(res, getString(R.string.owner_saved)));
                reload();
            }

            @Override
            public void onError(@NonNull String message) {
                ActionMessage.showError(OwnerStaffFragment.this, message);
            }
        });
    }

    private void remove(long memberId) {
        JsonCall.enqueue(this, OwnerUi.api().removeStaff(memberId), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject res) {
                ActionMessage.showSuccess(OwnerStaffFragment.this, JsonCall.message(res, getString(R.string.owner_deleted)));
                reload();
            }

            @Override
            public void onError(@NonNull String message) {
                ActionMessage.showError(OwnerStaffFragment.this, message);
            }
        });
    }
}
