package com.example.smarttourismapp.ui.business.owner;

import android.content.Context;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.traveller.base.BaseDetailFragment;
import com.example.smarttourismapp.ui.traveller.base.Pickers;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

/**
 * One business: {@code GET /business/businesses/{id}} plus {@code /statistics}, with entry points
 * to everything managed per business, edit and delete.
 */
public class OwnerBusinessDetailFragment extends BaseDetailFragment {

    private long businessId;
    private String name = "";
    private LinearLayout statsSlot;

    @NonNull
    @Override
    protected String screenTitle() {
        String n = OwnerUi.businessName(this);
        return n.isEmpty() ? getString(R.string.owner_business) : n;
    }

    @Override
    protected void load() {
        businessId = OwnerUi.businessId(this);
        showLoading(true);
        JsonCall.enqueue(this, OwnerUi.api().business(businessId), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                showLoading(false);
                JsonObject b = JsonCall.dataObject(body);
                if (b == null) {
                    showMessage(getString(R.string.parity_error_generic));
                    return;
                }
                render(b);
                loadStats();
            }

            @Override
            public void onError(@NonNull String message) {
                showLoading(false);
                showMessage(message);
            }
        });
    }

    private void render(@NonNull JsonObject b) {
        Context c = requireContext();
        content.removeAllViews();
        name = Json.str(b, "name");
        setHeaderTitle(name);
        setHeaderAction(getString(R.string.owner_edit), v ->
                OwnerUi.open(this, OwnerUi.withBusiness(new OwnerBusinessFormFragment(), businessId, name), "OWNER_BUSINESS_FORM"));

        String cover = Json.str(b, "cover_image_url");
        if (!cover.isEmpty()) {
            content.addView(UiKit.heroImage(c, cover, 180));
        }

        LinearLayout card = UiKit.card(c);
        card.addView(UiKit.title(c, name));
        LinearLayout pills = UiKit.pillRow(c);
        String verification = Json.str(b, "verification_status");
        UiKit.addPill(pills, getString(R.string.owner_verification_label, OwnerUi.status(verification)), UiKit.toneFor(verification));
        UiKit.addPill(pills, OwnerUi.status(Json.str(b, "status")), UiKit.toneFor(Json.str(b, "status")));
        card.addView(pills);
        String description = Json.str(b, "description");
        if (!description.isEmpty()) {
            card.addView(UiKit.body(c, description));
        }
        String rejection = Json.str(b, "rejection_reason");
        if ("rejected".equalsIgnoreCase(verification) && !rejection.isEmpty()) {
            card.addView(UiKit.caption(c, getString(R.string.owner_rejection_reason, rejection)));
        }
        content.addView(card);

        content.addView(UiKit.groupLabel(c, getString(R.string.owner_statistics), true));
        statsSlot = OwnerUi.form(c);
        content.addView(statsSlot);

        LinearLayout info = UiKit.card(c);
        UiKit.addInfo(info, getString(R.string.owner_field_category), Json.str(b, "category"));
        UiKit.addInfo(info, getString(R.string.owner_field_province), Json.str(b, "province"));
        UiKit.addInfo(info, getString(R.string.owner_field_address), Json.str(b, "address"));
        UiKit.addInfo(info, getString(R.string.owner_field_phone), Json.str(b, "phone"));
        UiKit.addInfo(info, getString(R.string.owner_field_email), Json.str(b, "email"));
        UiKit.addInfo(info, getString(R.string.owner_field_website), Json.str(b, "website"));
        UiKit.addInfo(info, getString(R.string.owner_field_price_range), Json.str(b, "price_range"));
        content.addView(UiKit.groupLabel(c, getString(R.string.owner_details), true));
        content.addView(info);

        content.addView(UiKit.groupLabel(c, getString(R.string.owner_manage), true));
        content.addView(OwnerUi.group(c,
                row(c, R.drawable.ic_ticket, R.string.owner_bookings, OwnerBookingsFragment::new, "OWNER_BOOKINGS"),
                row(c, R.drawable.ic_hl_camera, R.string.owner_images, OwnerImagesFragment::new, "OWNER_IMAGES"),
                row(c, R.drawable.ic_tag, R.string.owner_services, OwnerServicesFragment::new, "OWNER_SERVICES"),
                row(c, R.drawable.ic_biz_clock, R.string.owner_hours, OwnerHoursFragment::new, "OWNER_HOURS"),
                row(c, R.drawable.ic_percent_tag, R.string.owner_promotions, OwnerPromotionsFragment::new, "OWNER_PROMOS"),
                row(c, R.drawable.ic_star, R.string.owner_reviews, OwnerReviewsFragment::new, "OWNER_REVIEWS"),
                row(c, R.drawable.ic_calendar, R.string.owner_events, OwnerEventsFragment::new, "OWNER_EVENTS"),
                row(c, R.drawable.ic_nav_dashboard, R.string.owner_reports, OwnerReportsFragment::new, "OWNER_REPORTS")
        ));

        content.addView(UiKit.dangerButton(c, getString(R.string.owner_delete_business)));
        content.getChildAt(content.getChildCount() - 1).setOnClickListener(v -> confirmDelete());
    }

    @NonNull
    private android.view.View row(@NonNull Context c, int icon, int title,
                                  @NonNull java.util.function.Supplier<androidx.fragment.app.Fragment> target,
                                  @NonNull String tag) {
        return OwnerUi.navRow(c, icon, getString(title), null,
                v -> OwnerUi.open(this, OwnerUi.withBusiness(target.get(), businessId, name), tag));
    }

    private void loadStats() {
        JsonCall.enqueue(this, OwnerUi.api().statistics(businessId), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                JsonObject s = JsonCall.dataObject(body);
                List<String[]> tiles = new ArrayList<>();
                tiles.add(new String[]{getString(R.string.owner_kpi_total), String.valueOf(Json.integer(s, "total_bookings"))});
                tiles.add(new String[]{getString(R.string.owner_kpi_pending), String.valueOf(Json.integer(s, "pending_bookings"))});
                tiles.add(new String[]{getString(R.string.owner_kpi_revenue), Json.money(Json.num(s, "total_revenue"), Json.str(s, "currency"))});
                tiles.add(new String[]{getString(R.string.owner_kpi_guests), String.valueOf(Json.integer(s, "total_guests"))});
                tiles.add(new String[]{getString(R.string.owner_kpi_rating), UiKit.stars(Json.num(s, "rating")) + " " + Json.num(s, "rating")});
                tiles.add(new String[]{getString(R.string.owner_kpi_reviews), String.valueOf(Json.integer(s, "total_reviews"))});
                tiles.add(new String[]{getString(R.string.owner_services), String.valueOf(Json.integer(s, "total_services"))});
                tiles.add(new String[]{getString(R.string.owner_kpi_active_promos), String.valueOf(Json.integer(s, "active_promotions"))});
                statsSlot.removeAllViews();
                statsSlot.addView(OwnerUi.statGrid(requireContext(), tiles));
            }

            @Override
            public void onError(@NonNull String message) {
                statsSlot.removeAllViews();
                statsSlot.addView(OwnerUi.emptyNote(requireContext(), message));
            }
        });
    }

    private void confirmDelete() {
        Pickers.confirm(requireContext(), getString(R.string.owner_delete_business),
                getString(R.string.owner_delete_business_msg, name), getString(R.string.owner_delete), true, () -> {
                    setBusy(true);
                    JsonCall.enqueue(this, OwnerUi.api().deleteBusiness(businessId), new JsonCall.Result() {
                        @Override
                        public void onSuccess(@NonNull JsonObject body) {
                            ActionMessage.showSuccess(OwnerBusinessDetailFragment.this,
                                    JsonCall.message(body, getString(R.string.owner_deleted)));
                            goBack();
                        }

                        @Override
                        public void onError(@NonNull String message) {
                            setBusy(false);
                            ActionMessage.showError(OwnerBusinessDetailFragment.this, message);
                        }
                    });
                });
    }
}
