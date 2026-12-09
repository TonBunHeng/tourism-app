package com.example.smarttourismapp.ui.traveller.booking;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.ui.traveller.base.JsonDetailFragment;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonObject;

import java.util.List;

import retrofit2.Call;

/**
 * Entry voucher from {@code GET travel/bookings/{id}/voucher}: the QR the business scans, plus
 * everything staff check at the door. Shareable as text.
 */
public class VoucherFragment extends JsonDetailFragment {

    @NonNull
    public static VoucherFragment newInstance(long bookingId) {
        VoucherFragment f = new VoucherFragment();
        f.setArguments(idArgs(bookingId));
        return f;
    }

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(R.string.bk_voucher_title);
    }

    @NonNull
    @Override
    protected Call<JsonObject> request() {
        return ApiClient.getTravelApi().getVoucher(argId());
    }

    @Override
    protected void render(@NonNull JsonObject data) {
        Context c = requireContext();
        JsonObject v = Json.obj(data, "voucher");
        if (v == null) {
            v = data;
        }
        String reference = Json.str(v, "booking_reference");
        setHeaderSubtitle(reference);

        LinearLayout qrCard = UiKit.card(c);
        qrCard.setGravity(Gravity.CENTER_HORIZONTAL);
        String token = Json.str(v, "qr_code_token");
        Bitmap bmp = token.isEmpty() ? null : UiKit.qrBitmap(token, UiKit.dp(c, 240));
        if (bmp != null) {
            ImageView qr = new ImageView(c);
            qr.setImageBitmap(bmp);
            qr.setBackgroundColor(0xFFFFFFFF);
            int pad = UiKit.dp(c, 12);
            qr.setPadding(pad, pad, pad, pad);
            qr.setContentDescription(getString(R.string.bk_voucher_cd));
            qrCard.addView(qr, new LinearLayout.LayoutParams(UiKit.dp(c, 264), UiKit.dp(c, 264)));
        } else {
            qrCard.addView(UiKit.body(c, getString(R.string.ix_voucher_no_qr)));
        }
        TextView ref = UiKit.text(c, reference, 18f, R.color.traveller_text_dark, true);
        ref.setGravity(Gravity.CENTER);
        qrCard.addView(ref);
        String scanned = Json.str(v, "qr_scanned_at");
        LinearLayout pills = UiKit.pillRow(c);
        pills.setGravity(Gravity.CENTER);
        UiKit.addPill(pills, Json.humanize(Json.str(v, "status")), UiKit.toneFor(Json.str(v, "status")));
        UiKit.addPill(pills, Json.humanize(Json.str(v, "payment_status")), UiKit.toneFor(Json.str(v, "payment_status")));
        if (!scanned.isEmpty()) {
            UiKit.addPill(pills, getString(R.string.ix_voucher_used), UiKit.Tone.NEUTRAL);
        }
        qrCard.addView(pills);
        qrCard.addView(UiKit.caption(c, getString(R.string.bk_voucher_hint)));
        content.addView(qrCard);

        LinearLayout details = UiKit.card(c);
        details.addView(UiKit.sectionTitle(c, Json.str(v, "business_name")));
        UiKit.addInfo(details, getString(R.string.common_label_address), Json.str(v, "business_address"));
        UiKit.addInfo(details, getString(R.string.common_label_phone), Json.str(v, "business_phone"));
        UiKit.addInfo(details, getString(R.string.ix_voucher_guest), Json.str(v, "customer_name"));
        UiKit.addInfo(details, getString(R.string.ix_voucher_type), Json.humanize(Json.str(v, "booking_type")));
        UiKit.addInfo(details, getString(R.string.ix_voucher_date), Json.str(v, "booking_date"));
        UiKit.addInfo(details, getString(R.string.ix_voucher_time), Json.str(v, "booking_time"));
        UiKit.addInfo(details, getString(R.string.ix_voucher_check_in), Json.str(v, "check_in_date"));
        UiKit.addInfo(details, getString(R.string.ix_voucher_check_out), Json.str(v, "check_out_date"));
        int guests = Json.integer(v, "guests");
        if (guests > 0) {
            UiKit.addInfo(details, getString(R.string.ix_voucher_guests), String.valueOf(guests));
        }
        UiKit.addInfo(details, getString(R.string.ix_voucher_total), Json.money(Json.num(v, "total_price"), "USD"));
        UiKit.addInfo(details, getString(R.string.ix_voucher_paid), Json.money(Json.num(v, "paid_amount"), "USD"));
        if (!scanned.isEmpty()) {
            UiKit.addInfo(details, getString(R.string.ix_voucher_scanned), Json.date(scanned));
        }
        List<JsonObject> items = Json.list(v, "items");
        for (JsonObject item : items) {
            details.addView(UiKit.infoRow(c,
                    Json.str(item, "item_name", "name", "description", "item_type"),
                    Json.money(Json.num(item, "subtotal", "total_price", "unit_price", "price"), "USD")));
        }
        content.addView(details);

        String summary = getString(R.string.ix_voucher_share_text, Json.str(v, "business_name"), reference,
                Json.str(v, "booking_date", "check_in_date"));
        setPrimary(getString(R.string.ix_share), btn -> {
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/plain");
            send.putExtra(Intent.EXTRA_TEXT, summary);
            startActivity(Intent.createChooser(send, getString(R.string.ix_share)));
        });
    }
}
