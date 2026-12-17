package com.example.smarttourismapp.ui.business.owner;

import android.content.Context;

import androidx.annotation.NonNull;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.ui.traveller.base.CardItem;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonObject;

/** Turns Business Owner API objects into list cards. */
final class OwnerCards {

    private OwnerCards() {
    }

    @NonNull
    static CardItem business(@NonNull Context c, @NonNull JsonObject b) {
        String verification = Json.str(b, "verification_status");
        String status = Json.str(b, "status");
        String place = joinDot(Json.str(b, "category"), Json.str(b, "province"));
        String meta = c.getString(R.string.owner_business_counts,
                Json.integer(b, "services_count"), Json.integer(b, "images_count"));
        return CardItem.of(Json.id(b), b)
                .title(Json.str(b, "name"))
                .subtitle(place.isEmpty() ? Json.str(b, "address") : place)
                .meta(meta)
                .badge("approved".equalsIgnoreCase(verification) ? OwnerUi.status(status) : OwnerUi.status(verification),
                        "approved".equalsIgnoreCase(verification) ? UiKit.toneFor(status) : UiKit.toneFor(verification))
                .image(Json.str(b, "cover_image_url"))
                .build();
    }

    @NonNull
    static CardItem booking(@NonNull Context c, @NonNull JsonObject b) {
        String service = Json.str(b, "service_name");
        if (service.isEmpty()) {
            service = Json.str(b, "service");
        }
        String when = joinDot(Json.date(Json.str(b, "booking_date", "check_in_date")), Json.str(b, "booking_time"));
        String guests = c.getResources().getQuantityString(R.plurals.owner_guests,
                Math.max(1, Json.integer(b, "number_of_guests")), Math.max(1, Json.integer(b, "number_of_guests")));
        return CardItem.of(Json.id(b), b)
                .title(Json.str(b, "customer_name"))
                .subtitle(joinDot(Json.str(b, "business"), service))
                .meta(joinDot(when, guests) + "  •  #" + Json.str(b, "booking_reference"))
                .value(Json.money(Json.num(b, "total_price"), Json.str(b, "currency")))
                .badge(OwnerUi.status(Json.str(b, "status")), UiKit.toneFor(Json.str(b, "status")))
                .noImage()
                .build();
    }

    @NonNull
    static CardItem service(@NonNull Context c, @NonNull JsonObject s) {
        boolean available = Json.bool(s, "is_available");
        int minutes = Json.integer(s, "duration_minutes");
        return CardItem.of(Json.id(s), s)
                .title(Json.str(s, "name"))
                .subtitle(Json.str(s, "description"))
                .meta(minutes > 0 ? c.getString(R.string.owner_minutes, minutes) : null)
                .value(Json.money(Json.num(s, "price"), Json.str(s, "currency")))
                .badge(c.getString(available ? R.string.owner_available : R.string.owner_unavailable),
                        available ? UiKit.Tone.SUCCESS : UiKit.Tone.NEUTRAL)
                .noImage()
                .build();
    }

    @NonNull
    static CardItem promotion(@NonNull Context c, @NonNull JsonObject p) {
        boolean active = Json.bool(p, "is_active");
        double pct = Json.num(p, "discount_percentage");
        double amt = Json.num(p, "discount_amount");
        String pctText = pct == Math.rint(pct)
                ? String.format(java.util.Locale.US, "%.0f", pct)
                : String.format(java.util.Locale.US, "%.1f", pct);
        String value = pct > 0 ? c.getString(R.string.owner_percent_off, pctText)
                : amt > 0 ? c.getString(R.string.owner_amount_off, OwnerUi.money(amt)) : null;
        String dates = joinDash(Json.date(Json.str(p, "start_date")), Json.date(Json.str(p, "end_date")));
        String code = Json.str(p, "promo_code");
        return CardItem.of(Json.id(p), p)
                .title(Json.str(p, "title"))
                .subtitle(Json.str(p, "description"))
                .meta(joinDot(code.isEmpty() ? "" : c.getString(R.string.owner_code, code), dates))
                .value(value)
                .badge(c.getString(active ? R.string.owner_active : R.string.owner_inactive),
                        active ? UiKit.Tone.SUCCESS : UiKit.Tone.NEUTRAL)
                .image(Json.str(p, "banner_url"))
                .build();
    }

    @NonNull
    static CardItem event(@NonNull Context c, @NonNull JsonObject e) {
        String dates = joinDash(Json.date(Json.str(e, "start_date")), Json.date(Json.str(e, "end_date")));
        return CardItem.of(Json.id(e), e)
                .title(Json.str(e, "title"))
                .subtitle(joinDot(Json.str(e, "category"), Json.str(e, "location")))
                .meta(dates)
                .value(Json.str(e, "price"))
                .badge(OwnerUi.status(Json.str(e, "status")), UiKit.toneFor(Json.str(e, "status")))
                .image(Json.str(e, "image_url"))
                .build();
    }

    @NonNull
    static CardItem staff(@NonNull Context c, @NonNull JsonObject m) {
        boolean active = Json.bool(m, "is_active");
        return CardItem.of(Json.id(m), m)
                .title(Json.str(m, "name"))
                .subtitle(joinDot(OwnerUi.status(Json.str(m, "role")), Json.str(m, "business_name")))
                .meta(joinDot(Json.str(m, "email"), Json.str(m, "phone")))
                .badge(c.getString(active ? R.string.owner_active : R.string.owner_inactive),
                        active ? UiKit.Tone.SUCCESS : UiKit.Tone.NEUTRAL)
                .noImage()
                .build();
    }

    @NonNull
    static CardItem payout(@NonNull Context c, @NonNull JsonObject p) {
        return CardItem.of(Json.id(p), p)
                .title(Json.str(p, "payout_reference").isEmpty() ? c.getString(R.string.owner_payout) : Json.str(p, "payout_reference"))
                .subtitle(joinDot(Json.str(p, "bank_name"), Json.str(p, "account_name")))
                .meta(Json.date(Json.str(p, "created_at")))
                .value(Json.money(Json.num(p, "amount"), Json.str(p, "currency")))
                .badge(OwnerUi.status(Json.str(p, "status")), UiKit.toneFor(Json.str(p, "status")))
                .noImage()
                .build();
    }

    @NonNull
    static String joinDot(@NonNull String a, @NonNull String b) {
        if (a.isEmpty()) {
            return b;
        }
        return b.isEmpty() ? a : a + "  •  " + b;
    }

    @NonNull
    static String joinDash(@NonNull String a, @NonNull String b) {
        if (a.isEmpty()) {
            return b;
        }
        return b.isEmpty() ? a : a + " – " + b;
    }
}
