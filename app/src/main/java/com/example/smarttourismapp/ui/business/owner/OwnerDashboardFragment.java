package com.example.smarttourismapp.ui.business.owner;

import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.ui.business.BusinessOwnerEditProfileFragment;
import com.example.smarttourismapp.ui.business.BusinessSecurityFragment;
import com.example.smarttourismapp.ui.traveller.base.BaseDetailFragment;
import com.example.smarttourismapp.ui.traveller.base.CardItem;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Business Owner dashboard (bottom-bar tab): owner summary, booking and revenue KPIs from
 * {@code /business/bookings/statistics} and {@code /business/finances}, shortcuts to every
 * management screen, and the bookings waiting for a decision.
 */
public class OwnerDashboardFragment extends BaseDetailFragment {

    private LinearLayout profileSlot;
    private LinearLayout kpiSlot;
    private LinearLayout pendingSlot;
    private int pendingCalls;

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(R.string.owner_dashboard_title);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        view.findViewById(R.id.btnBack).setVisibility(View.GONE);
        setHeaderAction(getString(R.string.owner_scan_short),
                v -> OwnerUi.open(this, new OwnerScanTicketFragment(), "OWNER_SCAN"));
    }

    @Override
    protected void load() {
        Context c = requireContext();
        content.removeAllViews();
        profileSlot = section();
        content.addView(UiKit.groupLabel(c, getString(R.string.owner_overview), true));
        kpiSlot = section();
        buildQuickActions(c);
        content.addView(UiKit.groupLabel(c, getString(R.string.owner_pending_bookings), true));
        pendingSlot = section();

        pendingCalls = 3;
        showLoading(true);
        loadProfile();
        loadKpis();
        loadPending();
    }

    @NonNull
    private LinearLayout section() {
        LinearLayout l = OwnerUi.form(requireContext());
        content.addView(l);
        return l;
    }

    private void callDone() {
        if (--pendingCalls <= 0) {
            showLoading(false);
        }
    }

    private void loadProfile() {
        JsonCall.enqueue(this, OwnerUi.api().profile(), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                callDone();
                JsonObject data = JsonCall.dataObject(body);
                JsonObject user = Json.obj(data, "user");
                Context c = requireContext();
                LinearLayout card = UiKit.card(c);
                card.addView(UiKit.title(c, getString(R.string.owner_hello, Json.str(user, "name"))));
                card.addView(UiKit.caption(c, getString(R.string.owner_businesses_count, Json.integer(data, "businesses_count"))));
                LinearLayout pills = UiKit.pillRow(c);
                UiKit.addPill(pills, OwnerUi.status(Json.str(user, "role")), UiKit.Tone.INFO);
                UiKit.addPill(pills, OwnerUi.status(Json.str(user, "status")), UiKit.toneFor(Json.str(user, "status")));
                card.addView(pills);
                profileSlot.removeAllViews();
                profileSlot.addView(card);
            }

            @Override
            public void onError(@NonNull String message) {
                callDone();
                profileSlot.removeAllViews();
                profileSlot.addView(OwnerUi.emptyNote(requireContext(), message));
            }
        });
    }

    private void loadKpis() {
        JsonCall.enqueue(this, OwnerUi.api().bookingStatistics(OwnerUi.query()), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                callDone();
                JsonObject s = JsonCall.dataObject(body);
                List<String[]> tiles = new ArrayList<>();
                tiles.add(new String[]{getString(R.string.owner_kpi_total), String.valueOf(Json.integer(s, "total_bookings"))});
                tiles.add(new String[]{getString(R.string.owner_kpi_pending), String.valueOf(Json.integer(s, "pending_bookings"))});
                tiles.add(new String[]{getString(R.string.owner_kpi_upcoming), String.valueOf(Json.integer(s, "upcoming_bookings"))});
                tiles.add(new String[]{getString(R.string.owner_kpi_completed), String.valueOf(Json.integer(s, "completed_bookings"))});
                tiles.add(new String[]{getString(R.string.owner_kpi_revenue), Json.money(Json.num(s, "total_revenue"), Json.str(s, "currency"))});
                tiles.add(new String[]{getString(R.string.owner_kpi_cancelled), String.valueOf(Json.integer(s, "cancelled_bookings"))});
                kpiSlot.removeAllViews();
                kpiSlot.addView(OwnerUi.statGrid(requireContext(), tiles));
            }

            @Override
            public void onError(@NonNull String message) {
                callDone();
                kpiSlot.removeAllViews();
                kpiSlot.addView(OwnerUi.emptyNote(requireContext(), message));
            }
        });
    }

    private void loadPending() {
        JsonCall.enqueue(this, OwnerUi.api().bookings(OwnerUi.query("status", "pending", "per_page", "5")), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                callDone();
                Context c = requireContext();
                pendingSlot.removeAllViews();
                List<JsonObject> list = Json.list(JsonCall.data(body), "bookings");
                if (list.isEmpty()) {
                    pendingSlot.addView(OwnerUi.emptyNote(c, getString(R.string.owner_no_pending)));
                    return;
                }
                View[] rows = new View[list.size()];
                for (int i = 0; i < list.size(); i++) {
                    CardItem item = OwnerCards.booking(c, list.get(i));
                    rows[i] = OwnerUi.navRow(c, R.drawable.ic_ticket, item.title,
                            OwnerCards.joinDot(item.subtitle == null ? "" : item.subtitle, item.value == null ? "" : item.value),
                            v -> OwnerUi.open(OwnerDashboardFragment.this,
                                    OwnerUi.withId(new OwnerBookingDetailFragment(), item.id), "OWNER_BOOKING"));
                }
                pendingSlot.addView(OwnerUi.group(c, rows));
            }

            @Override
            public void onError(@NonNull String message) {
                callDone();
                pendingSlot.removeAllViews();
                pendingSlot.addView(OwnerUi.emptyNote(requireContext(), message));
            }
        });
    }

    private void buildQuickActions(@NonNull Context c) {
        content.addView(UiKit.groupLabel(c, getString(R.string.owner_manage), true));
        content.addView(OwnerUi.group(c,
                OwnerUi.navRow(c, R.drawable.ic_biz_store, getString(R.string.owner_my_businesses), getString(R.string.owner_my_businesses_hint),
                        v -> OwnerUi.open(this, new OwnerBusinessesFragment(), "OWNER_BUSINESSES")),
                OwnerUi.navRow(c, R.drawable.ic_ticket, getString(R.string.owner_bookings), getString(R.string.owner_bookings_hint),
                        v -> OwnerUi.open(this, new OwnerBookingsFragment(), "OWNER_BOOKINGS")),
                OwnerUi.navRow(c, R.drawable.ic_qr_code, getString(R.string.owner_scan_title), getString(R.string.owner_scan_hint),
                        v -> OwnerUi.open(this, new OwnerScanTicketFragment(), "OWNER_SCAN")),
                OwnerUi.navRow(c, R.drawable.ic_biz_group, getString(R.string.owner_staff), getString(R.string.owner_staff_hint),
                        v -> OwnerUi.open(this, new OwnerStaffFragment(), "OWNER_STAFF")),
                OwnerUi.navRow(c, R.drawable.ic_biz_wallet, getString(R.string.owner_finance), getString(R.string.owner_finance_hint),
                        v -> OwnerUi.open(this, new OwnerFinanceFragment(), "OWNER_FINANCE")),
                OwnerUi.navRow(c, R.drawable.ic_nav_dashboard, getString(R.string.owner_reports), getString(R.string.owner_reports_hint),
                        v -> OwnerUi.open(this, new OwnerReportsFragment(), "OWNER_REPORTS"))
        ));
        content.addView(UiKit.groupLabel(c, getString(R.string.owner_account), true));
        content.addView(OwnerUi.group(c,
                OwnerUi.navRow(c, R.drawable.ic_profile_settings, getString(R.string.owner_account_info), getString(R.string.owner_account_info_hint),
                        v -> OwnerUi.open(this, new BusinessOwnerEditProfileFragment(), "BIZ_EDIT_PROFILE")),
                OwnerUi.navRow(c, R.drawable.ic_profile_shield, getString(R.string.owner_security), getString(R.string.owner_security_hint),
                        v -> OwnerUi.open(this, new BusinessSecurityFragment(), "BIZ_SECURITY"))
        ));
    }
}
