package com.example.smarttourismapp.ui.business.owner;

import android.content.Context;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.traveller.base.BaseDetailFragment;
import com.example.smarttourismapp.ui.traveller.base.CardItem;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Finance dashboard per business: balance and earnings ({@code GET /business/finances}),
 * payout history ({@code GET /business/payouts}, paged) and payout requests
 * ({@code POST /business/payouts}).
 */
public class OwnerFinanceFragment extends BaseDetailFragment {

    private static final String[] METHODS = {"bakong", "bank_transfer", "aba_pay"};

    private final List<JsonObject> businesses = new ArrayList<>();
    private long businessId;
    private double available;
    private LinearLayout balanceSlot;
    private LinearLayout commissionsSlot;
    private LinearLayout payoutsSlot;
    private int payoutPage = 1;

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(R.string.owner_finance);
    }

    @Override
    protected void load() {
        showLoading(true);
        JsonCall.enqueue(this, OwnerUi.api().businesses(OwnerUi.query("per_page", "50")), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                businesses.clear();
                businesses.addAll(Json.list(JsonCall.data(body), "businesses"));
                if (businesses.isEmpty()) {
                    showLoading(false);
                    showMessage(getString(R.string.owner_no_businesses));
                    return;
                }
                if (businessId == 0 || indexOfBusiness(businessId) < 0) {
                    businessId = Json.id(businesses.get(0));
                }
                build();
                loadFinances();
                loadPayouts(1);
            }

            @Override
            public void onError(@NonNull String message) {
                showLoading(false);
                showMessage(message);
            }
        });
    }

    private int indexOfBusiness(long id) {
        for (int i = 0; i < businesses.size(); i++) {
            if (Json.id(businesses.get(i)) == id) {
                return i;
            }
        }
        return -1;
    }

    private void build() {
        Context c = requireContext();
        content.removeAllViews();
        TextView selector = OwnerUi.selectorField(content, getString(R.string.owner_business),
                Json.str(businesses.get(indexOfBusiness(businessId)), "name"));
        selector.setOnClickListener(v -> {
            String[] names = new String[businesses.size()];
            for (int i = 0; i < names.length; i++) {
                names[i] = Json.str(businesses.get(i), "name");
            }
            OwnerUi.choose(c, getString(R.string.owner_business), names, i -> {
                businessId = Json.id(businesses.get(i));
                build();
                loadFinances();
                loadPayouts(1);
            });
        });
        content.addView(UiKit.groupLabel(c, getString(R.string.owner_balance), true));
        balanceSlot = OwnerUi.form(c);
        content.addView(balanceSlot);
        content.addView(UiKit.groupLabel(c, getString(R.string.owner_recent_commissions), true));
        commissionsSlot = OwnerUi.form(c);
        content.addView(commissionsSlot);
        content.addView(UiKit.groupLabel(c, getString(R.string.owner_payout_history), true));
        payoutsSlot = OwnerUi.form(c);
        content.addView(payoutsSlot);
        setPrimary(getString(R.string.owner_request_payout), v -> showPayoutForm());
    }

    private void loadFinances() {
        JsonCall.enqueue(this, OwnerUi.api().finances(OwnerUi.query("business_id", String.valueOf(businessId))), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                showLoading(false);
                Context c = requireContext();
                JsonObject data = JsonCall.dataObject(body);
                JsonObject bal = Json.obj(data, "balance");
                String cur = Json.str(bal, "currency");
                available = Json.num(bal, "available_balance");
                List<String[]> tiles = new ArrayList<>();
                tiles.add(new String[]{getString(R.string.owner_available_balance), Json.money(available, cur)});
                tiles.add(new String[]{getString(R.string.owner_pending_balance), Json.money(Json.num(bal, "pending_balance"), cur)});
                tiles.add(new String[]{getString(R.string.owner_total_earnings), Json.money(Json.num(bal, "total_earnings"), cur)});
                tiles.add(new String[]{getString(R.string.owner_commission_paid), Json.money(Json.num(bal, "total_commission_paid"), cur)});
                tiles.add(new String[]{getString(R.string.owner_total_withdrawn), Json.money(Json.num(bal, "total_withdrawn"), cur)});
                tiles.add(new String[]{getString(R.string.owner_gross_revenue), Json.money(Json.num(data, "gross_revenue"), cur)});
                balanceSlot.removeAllViews();
                balanceSlot.addView(OwnerUi.statGrid(c, tiles));

                commissionsSlot.removeAllViews();
                List<JsonObject> commissions = Json.list(data == null ? null : data.get("recent_commissions"));
                if (commissions.isEmpty()) {
                    commissionsSlot.addView(OwnerUi.emptyNote(c, getString(R.string.owner_no_commissions)));
                } else {
                    LinearLayout card = UiKit.card(c);
                    for (JsonObject t : commissions) {
                        JsonObject booking = Json.obj(t, "booking");
                        String label = booking != null ? "#" + Json.str(booking, "booking_reference") : Json.date(Json.str(t, "created_at"));
                        UiKit.addInfo(card, label, getString(R.string.owner_commission_line,
                                Json.money(Json.num(t, "business_net_amount"), cur), Json.money(Json.num(t, "commission_amount"), cur)));
                    }
                    commissionsSlot.addView(card);
                }
            }

            @Override
            public void onError(@NonNull String message) {
                showLoading(false);
                balanceSlot.removeAllViews();
                balanceSlot.addView(OwnerUi.emptyNote(requireContext(), message));
            }
        });
    }

    private void loadPayouts(int page) {
        payoutPage = page;
        JsonCall.enqueue(this, OwnerUi.api().payouts(OwnerUi.query("business_id", String.valueOf(businessId), "page", String.valueOf(page))),
                new JsonCall.Result() {
                    @Override
                    public void onSuccess(@NonNull JsonObject body) {
                        Context c = requireContext();
                        JsonObject data = JsonCall.dataObject(body);
                        List<JsonObject> payouts = Json.list(JsonCall.data(body), "payouts");
                        if (page == 1) {
                            payoutsSlot.removeAllViews();
                        } else if (payoutsSlot.getChildCount() > 0) {
                            payoutsSlot.removeViewAt(payoutsSlot.getChildCount() - 1); // old "load more"
                        }
                        if (payouts.isEmpty() && page == 1) {
                            payoutsSlot.addView(OwnerUi.emptyNote(c, getString(R.string.owner_no_payouts)));
                            return;
                        }
                        for (JsonObject p : payouts) {
                            CardItem item = OwnerCards.payout(c, p);
                            LinearLayout row = UiKit.card(c);
                            row.addView(UiKit.title(c, item.title + "  " + (item.value == null ? "" : item.value)));
                            LinearLayout pills = UiKit.pillRow(c);
                            UiKit.addPill(pills, item.badge, item.badgeTone);
                            row.addView(pills);
                            row.addView(UiKit.caption(c, OwnerCards.joinDot(item.subtitle == null ? "" : item.subtitle,
                                    item.meta == null ? "" : item.meta.toString())));
                            payoutsSlot.addView(row);
                        }
                        int last = Json.integer(Json.obj(data, "pagination"), "last_page");
                        if (page < last) {
                            android.view.View more = UiKit.button(c, getString(R.string.owner_load_more), false);
                            more.setOnClickListener(v -> loadPayouts(payoutPage + 1));
                            payoutsSlot.addView(more);
                        }
                    }

                    @Override
                    public void onError(@NonNull String message) {
                        payoutsSlot.removeAllViews();
                        payoutsSlot.addView(OwnerUi.emptyNote(requireContext(), message));
                    }
                });
    }

    private void showPayoutForm() {
        Context c = requireContext();
        LinearLayout form = OwnerUi.form(c);
        form.addView(UiKit.caption(c, getString(R.string.owner_available_now, OwnerUi.money(available))));
        EditText amount = OwnerUi.field(form, getString(R.string.owner_field_amount) + " *", "50.00", null, OwnerUi.DECIMAL);
        EditText accountName = OwnerUi.field(form, getString(R.string.owner_field_account_name) + " *", null, null,
                android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        EditText accountNumber = OwnerUi.field(form, getString(R.string.owner_field_account_number) + " *", null, null, OwnerUi.TEXT);
        EditText bank = OwnerUi.field(form, getString(R.string.owner_field_bank), "ABA Bank", null, OwnerUi.TEXT);
        int[] method = {0};
        TextView methodSel = OwnerUi.selectorField(form, getString(R.string.owner_field_method), OwnerUi.status(METHODS[0]));
        methodSel.setOnClickListener(v -> {
            String[] labels = new String[METHODS.length];
            for (int i = 0; i < METHODS.length; i++) {
                labels[i] = OwnerUi.status(METHODS[i]);
            }
            OwnerUi.choose(c, getString(R.string.owner_field_method), labels, i -> {
                method[0] = i;
                methodSel.setText(labels[i]);
            });
        });

        OwnerUi.formDialog(c, getString(R.string.owner_request_payout), form, getString(R.string.owner_submit), done -> {
            Double a = OwnerUi.number(amount);
            if (a == null) {
                OwnerUi.required(amount);
                return false;
            }
            if (a.isNaN() || a < 5) {
                amount.setError(getString(R.string.owner_error_min, 5));
                return false;
            }
            if (a > available) {
                amount.setError(getString(R.string.owner_error_exceeds_balance, OwnerUi.money(available)));
                return false;
            }
            if (!OwnerUi.required(accountName) || !OwnerUi.required(accountNumber)) {
                return false;
            }
            JsonObject body = new JsonObject();
            body.addProperty("business_id", businessId);
            body.addProperty("amount", a);
            body.addProperty("account_name", OwnerUi.text(accountName));
            body.addProperty("account_number", OwnerUi.text(accountNumber));
            OwnerUi.putIfNotEmpty(body, "bank_name", bank);
            body.addProperty("payout_method", METHODS[method[0]]);
            JsonCall.enqueue(this, OwnerUi.api().requestPayout(body), new JsonCall.Result() {
                @Override
                public void onSuccess(@NonNull JsonObject res) {
                    done.run();
                    ActionMessage.showSuccess(OwnerFinanceFragment.this, JsonCall.message(res, getString(R.string.owner_saved)));
                    loadFinances();
                    loadPayouts(1);
                }

                @Override
                public void onError(@NonNull String message) {
                    ActionMessage.showError(OwnerFinanceFragment.this, message);
                }
            });
            return true;
        });
    }
}
