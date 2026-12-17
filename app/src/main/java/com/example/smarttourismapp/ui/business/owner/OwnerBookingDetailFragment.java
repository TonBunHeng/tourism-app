package com.example.smarttourismapp.ui.business.owner;

import android.content.Context;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.traveller.base.BaseDetailFragment;
import com.example.smarttourismapp.ui.traveller.base.Pickers;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;

/**
 * One booking ({@code GET /business/bookings/{id}}) with the actions its status allows:
 * confirm / reject, start, complete, cancel, operational status, staff assignment and
 * refund review. The server enforces the same transitions and answers 422 otherwise.
 */
public class OwnerBookingDetailFragment extends BaseDetailFragment {

    private static final List<String> OPEN = Arrays.asList("pending", "awaiting_payment", "pending_confirmation");
    private static final List<String> OPERABLE = Arrays.asList("pending", "awaiting_payment", "pending_confirmation", "confirmed", "in_progress");
    private static final String[] OPERATIONAL = {"ASSIGNED", "ACCEPTED", "PREPARING", "READY", "CHECKED_IN", "IN_PROGRESS", "COMPLETED", "NO_SHOW"};

    @Nullable
    private JsonObject booking;

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(R.string.owner_booking);
    }

    @Override
    protected void load() {
        showLoading(true);
        JsonCall.enqueue(this, OwnerUi.api().booking(OwnerUi.id(this)), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                showLoading(false);
                booking = JsonCall.dataObject(body);
                if (booking == null) {
                    showMessage(getString(R.string.parity_error_generic));
                    return;
                }
                render(booking);
            }

            @Override
            public void onError(@NonNull String message) {
                showLoading(false);
                showMessage(message);
            }
        });
    }

    @NonNull
    private String status() {
        return Json.str(booking, "status").toLowerCase(Locale.US);
    }

    private void render(@NonNull JsonObject b) {
        Context c = requireContext();
        content.removeAllViews();
        setHeaderSubtitle("#" + Json.str(b, "booking_reference"));

        LinearLayout head = UiKit.card(c);
        head.addView(UiKit.title(c, Json.str(b, "customer_name")));
        LinearLayout pills = UiKit.pillRow(c);
        UiKit.addPill(pills, OwnerUi.status(Json.str(b, "status")), UiKit.toneFor(Json.str(b, "status")));
        UiKit.addPill(pills, getString(R.string.owner_payment_label, OwnerUi.status(Json.str(b, "payment_status"))),
                UiKit.toneFor(Json.str(b, "payment_status")));
        UiKit.addPill(pills, OwnerUi.status(Json.str(b, "operational_status")), UiKit.Tone.INFO);
        head.addView(pills);
        String reason = Json.str(b, "rejection_reason", "cancellation_reason");
        if (!reason.isEmpty() && ("rejected".equals(status()) || "cancelled".equals(status()))) {
            head.addView(UiKit.caption(c, getString(R.string.owner_reason, reason)));
        }
        content.addView(head);

        content.addView(UiKit.groupLabel(c, getString(R.string.owner_customer), true));
        LinearLayout customer = UiKit.card(c);
        UiKit.addInfo(customer, getString(R.string.owner_field_email), Json.str(b, "customer_email"));
        UiKit.addInfo(customer, getString(R.string.owner_field_phone), Json.str(b, "customer_phone"));
        content.addView(customer);

        content.addView(UiKit.groupLabel(c, getString(R.string.owner_booking_details), true));
        LinearLayout details = UiKit.card(c);
        UiKit.addInfo(details, getString(R.string.owner_business), Json.str(b, "business"));
        UiKit.addInfo(details, getString(R.string.owner_service), Json.str(b, "service_name", "service"));
        UiKit.addInfo(details, getString(R.string.owner_field_type), OwnerUi.status(Json.str(b, "booking_type")));
        UiKit.addInfo(details, getString(R.string.owner_field_date), Json.date(Json.str(b, "booking_date")));
        UiKit.addInfo(details, getString(R.string.owner_field_time), Json.str(b, "booking_time"));
        UiKit.addInfo(details, getString(R.string.owner_field_check_in), Json.date(Json.str(b, "check_in_date")));
        UiKit.addInfo(details, getString(R.string.owner_field_check_out), Json.date(Json.str(b, "check_out_date")));
        UiKit.addInfo(details, getString(R.string.owner_field_guests), String.valueOf(Json.integer(b, "number_of_guests")));
        UiKit.addInfo(details, getString(R.string.owner_field_pickup), Json.str(b, "pickup_location"));
        UiKit.addInfo(details, getString(R.string.owner_field_dropoff), Json.str(b, "dropoff_location"));
        UiKit.addInfo(details, getString(R.string.owner_field_requests), Json.str(b, "special_requests"));
        UiKit.addInfo(details, getString(R.string.owner_field_checked_in_at), Json.date(Json.str(b, "qr_scanned_at")));
        content.addView(details);

        String cur = Json.str(b, "currency");
        content.addView(UiKit.groupLabel(c, getString(R.string.owner_payment), true));
        LinearLayout pay = UiKit.card(c);
        UiKit.addInfo(pay, getString(R.string.owner_field_total), Json.money(Json.num(b, "total_price"), cur));
        UiKit.addInfo(pay, getString(R.string.owner_field_paid), Json.money(Json.num(b, "paid_amount"), cur));
        UiKit.addInfo(pay, getString(R.string.owner_field_remaining), Json.money(Json.num(b, "remaining_balance"), cur));
        for (JsonObject p : Json.list(b.get("payments"))) {
            UiKit.addInfo(pay, Json.str(p, "payment_reference"),
                    Json.money(Json.num(p, "amount"), Json.str(p, "currency")) + " • " + OwnerUi.status(Json.str(p, "status")));
        }
        content.addView(pay);

        List<JsonObject> assignments = Json.list(b.get("assignments"));
        if (!assignments.isEmpty()) {
            content.addView(UiKit.groupLabel(c, getString(R.string.owner_assigned_staff), true));
            LinearLayout staff = UiKit.card(c);
            for (JsonObject a : assignments) {
                UiKit.addInfo(staff, Json.str(a, "assigned_staff"), OwnerUi.status(Json.str(a, "role")) + " • " + OwnerUi.status(Json.str(a, "status")));
            }
            content.addView(staff);
        }

        List<JsonObject> refunds = Json.list(b.get("refunds"));
        if (!refunds.isEmpty()) {
            content.addView(UiKit.groupLabel(c, getString(R.string.owner_refunds), true));
            LinearLayout rf = UiKit.card(c);
            for (JsonObject r : refunds) {
                UiKit.addInfo(rf, Json.str(r, "refund_reference"),
                        Json.money(Json.num(r, "net_refund_amount", "amount"), cur) + " • " + OwnerUi.status(Json.str(r, "status")));
                UiKit.addInfo(rf, getString(R.string.owner_reason_label), Json.str(r, "reason"));
            }
            content.addView(rf);
        }

        renderActions(c);
    }

    private void renderActions(@NonNull Context c) {
        String s = status();
        setPrimary(null, null);
        setSecondary(null, null);
        if (OPEN.contains(s)) {
            setPrimary(getString(R.string.owner_confirm), v -> run(OwnerUi.api().confirmBooking(OwnerUi.id(this), new JsonObject())));
            setSecondary(getString(R.string.owner_reject), v -> reject());
        } else if ("confirmed".equals(s)) {
            setPrimary(getString(R.string.owner_complete), v -> complete());
            setSecondary(getString(R.string.owner_start), v -> setStatus("in_progress", null, null));
        } else if ("in_progress".equals(s)) {
            setPrimary(getString(R.string.owner_complete), v -> complete());
        } else if ("refund_pending".equals(s)) {
            setPrimary(getString(R.string.owner_review_refund), v -> reviewRefund());
        }

        if (!OPERABLE.contains(s)) {
            return;
        }
        content.addView(UiKit.groupLabel(c, getString(R.string.owner_more_actions), true));
        content.addView(OwnerUi.group(c,
                OwnerUi.navRow(c, R.drawable.ic_biz_toggles, getString(R.string.owner_operational_status),
                        OwnerUi.status(Json.str(booking, "operational_status")), v -> chooseOperational()),
                OwnerUi.navRow(c, R.drawable.ic_biz_group, getString(R.string.owner_assign_staff), null, v -> assignStaff()),
                OwnerUi.navRow(c, R.drawable.ic_msg_close, getString(R.string.owner_cancel_booking), null, v -> cancel())
        ));
    }

    private void reject() {
        Pickers.promptText(requireContext(), getString(R.string.owner_reject), getString(R.string.owner_reject_msg),
                getString(R.string.owner_reason_hint), null, true, true, getString(R.string.owner_reject), text -> {
                    JsonObject body = new JsonObject();
                    body.addProperty("rejection_reason", text);
                    run(OwnerUi.api().rejectBooking(OwnerUi.id(this), body));
                });
    }

    private void cancel() {
        Pickers.promptText(requireContext(), getString(R.string.owner_cancel_booking), getString(R.string.owner_cancel_msg),
                getString(R.string.owner_reason_hint), null, true, true, getString(R.string.owner_cancel_booking),
                text -> setStatus("cancelled", "cancellation_reason", text));
    }

    private void complete() {
        OwnerUi.choose(requireContext(), getString(R.string.owner_complete_payment_q), new String[]{
                getString(R.string.owner_paid_in_full), getString(R.string.owner_not_paid)}, i -> {
            JsonObject body = new JsonObject();
            body.addProperty("payment_status", i == 0 ? "paid" : "unpaid");
            run(OwnerUi.api().completeBooking(OwnerUi.id(this), body));
        });
    }

    private void setStatus(@NonNull String status, @Nullable String key, @Nullable String value) {
        JsonObject body = new JsonObject();
        body.addProperty("status", status);
        if (key != null && value != null) {
            body.addProperty(key, value);
        }
        run(OwnerUi.api().updateBookingStatus(OwnerUi.id(this), body));
    }

    private void chooseOperational() {
        String[] labels = new String[OPERATIONAL.length];
        for (int i = 0; i < OPERATIONAL.length; i++) {
            labels[i] = OwnerUi.status(OPERATIONAL[i]);
        }
        OwnerUi.choose(requireContext(), getString(R.string.owner_operational_status), labels, i -> {
            JsonObject body = new JsonObject();
            body.addProperty("operational_status", OPERATIONAL[i]);
            run(OwnerUi.api().updateOperationalStatus(OwnerUi.id(this), body));
        });
    }

    private void assignStaff() {
        long businessId = Json.id(booking, "business_id");
        showLoading(true);
        JsonCall.enqueue(this, OwnerUi.api().staff(OwnerUi.query("business_id", String.valueOf(businessId))), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                showLoading(false);
                List<JsonObject> members = new ArrayList<>();
                for (JsonObject m : Json.list(JsonCall.data(body), "members")) {
                    if (Json.bool(m, "is_active")) {
                        members.add(m);
                    }
                }
                if (members.isEmpty()) {
                    ActionMessage.showWarning(OwnerBookingDetailFragment.this, getString(R.string.owner_no_active_staff));
                    return;
                }
                String[] names = new String[members.size()];
                for (int i = 0; i < members.size(); i++) {
                    names[i] = Json.str(members.get(i), "name") + " • " + OwnerUi.status(Json.str(members.get(i), "role"));
                }
                OwnerUi.choose(requireContext(), getString(R.string.owner_assign_staff), names, i -> {
                    JsonObject req = new JsonObject();
                    req.addProperty("assigned_user_id", Json.id(members.get(i), "user_id"));
                    req.addProperty("role", Json.str(members.get(i), "role"));
                    run(OwnerUi.api().assignStaff(OwnerUi.id(OwnerBookingDetailFragment.this), req));
                });
            }

            @Override
            public void onError(@NonNull String message) {
                showLoading(false);
                ActionMessage.showError(OwnerBookingDetailFragment.this, message);
            }
        });
    }

    private void reviewRefund() {
        OwnerUi.choose(requireContext(), getString(R.string.owner_review_refund), new String[]{
                getString(R.string.owner_approve_refund), getString(R.string.owner_decline_refund)}, i -> {
            if (i == 0) {
                Pickers.confirm(requireContext(), getString(R.string.owner_approve_refund), getString(R.string.owner_approve_refund_msg),
                        getString(R.string.owner_approve_refund), false, () -> {
                            JsonObject body = new JsonObject();
                            body.addProperty("action", "approve");
                            run(OwnerUi.api().reviewRefund(OwnerUi.id(this), body));
                        });
            } else {
                Pickers.promptText(requireContext(), getString(R.string.owner_decline_refund), null,
                        getString(R.string.owner_reason_hint), null, true, true, getString(R.string.owner_decline_refund), text -> {
                            JsonObject body = new JsonObject();
                            body.addProperty("action", "reject");
                            body.addProperty("rejection_reason", text);
                            run(OwnerUi.api().reviewRefund(OwnerUi.id(this), body));
                        });
            }
        });
    }

    /** Runs a booking action, then reloads to show the server's resulting state. */
    private void run(@NonNull Call<JsonObject> call) {
        setBusy(true);
        showLoading(true);
        JsonCall.enqueue(this, call, new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                setBusy(false);
                ActionMessage.showSuccess(OwnerBookingDetailFragment.this, JsonCall.message(body, getString(R.string.owner_saved)));
                load();
            }

            @Override
            public void onError(@NonNull String message) {
                setBusy(false);
                showLoading(false);
                ActionMessage.showError(OwnerBookingDetailFragment.this, message);
            }
        });
    }
}
