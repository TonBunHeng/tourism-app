package com.example.smarttourismapp.ui.traveller.booking;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.ui.traveller.base.JsonDetailFragment;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.DateText;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonObject;

import java.util.List;
import java.util.Locale;

import retrofit2.Call;

/**
 * Entry voucher from {@code GET travel/bookings/{id}/voucher}, laid out as a ticket: the venue on
 * a navy band, the QR the business scans with the reference under it, then a perforated stub with
 * what staff check at the door. Venue address and phone open Maps and the dialer. The screen is
 * brightened while a QR is showing so scanners read it easily. Shareable as text.
 */
public class VoucherFragment extends JsonDetailFragment {

    /** Voucher amounts carry no currency; bookings are priced in US dollars. */
    private static final String CURRENCY = "USD";

    private boolean showingQr;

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
    public void onResume() {
        super.onResume();
        brighten(showingQr);
    }

    @Override
    public void onPause() {
        brighten(false);
        super.onPause();
    }

    /** Full brightness while the QR is on screen; back to the user's setting otherwise. */
    private void brighten(boolean on) {
        if (getActivity() == null) {
            return;
        }
        Window w = requireActivity().getWindow();
        WindowManager.LayoutParams lp = w.getAttributes();
        float target = on ? WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL
                : WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE;
        if (lp.screenBrightness != target) {
            lp.screenBrightness = target;
            w.setAttributes(lp);
        }
    }

    @Override
    protected void render(@NonNull JsonObject data) {
        Context c = requireContext();
        JsonObject v = Json.obj(data, "voucher");
        if (v == null) {
            v = data;
        }
        String reference = Json.str(v, "booking_reference");
        String business = Json.str(v, "business_name");
        String scanned = Json.str(v, "qr_scanned_at");
        setHeaderSubtitle(null);

        content.addView(ticket(c, v, reference, business, scanned));

        LinearLayout venue = venueCard(c, v, business);
        if (venue.getChildCount() > 0) {
            content.addView(UiKit.groupLabel(c, getString(R.string.ix_voucher_venue), true));
            content.addView(venue);
        }

        List<JsonObject> items = Json.list(v, "items");
        if (!items.isEmpty()) {
            content.addView(UiKit.groupLabel(c, getString(R.string.ix_voucher_items), true));
            content.addView(itemsCard(c, items, v));
        }

        String summary = getString(R.string.ix_voucher_share_text, business, reference,
                Json.str(v, "booking_date", "check_in_date"));
        setPrimary(getString(R.string.ix_share), btn -> {
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/plain");
            send.putExtra(Intent.EXTRA_TEXT, summary);
            startActivity(Intent.createChooser(send, getString(R.string.ix_share)));
        });
        if (isResumed()) {
            brighten(showingQr);
        }
    }

    // ------------------------------------------------------------------ ticket

    private View ticket(Context c, JsonObject v, String reference, String business, String scanned) {
        LinearLayout ticket = new LinearLayout(c);
        ticket.setOrientation(LinearLayout.VERTICAL);
        ticket.setBackgroundResource(R.drawable.bg_profile_card);
        // Clip children to the rounded card so the band's corners and the notches stay inside.
        ticket.setClipToOutline(true);
        ticket.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ticket.addView(band(c, v, business));
        ticket.addView(qrSection(c, v, reference, scanned));
        ticket.addView(perforation(c));
        ticket.addView(stub(c, v));
        return ticket;
    }

    /** Navy band: booking type over the venue name, with the booking status on the right. */
    private View band(Context c, JsonObject v, String business) {
        LinearLayout band = new LinearLayout(c);
        band.setOrientation(LinearLayout.HORIZONTAL);
        band.setGravity(Gravity.CENTER_VERTICAL);
        band.setBackgroundColor(ContextCompat.getColor(c, R.color.traveller_navy));
        int pad = UiKit.dp(c, 18);
        band.setPadding(pad, UiKit.dp(c, 16), pad, UiKit.dp(c, 16));

        LinearLayout texts = new LinearLayout(c);
        texts.setOrientation(LinearLayout.VERTICAL);
        String type = Json.str(v, "booking_type");
        if (!type.isEmpty()) {
            TextView kicker = UiKit.text(c, BookingText.type(c, type), 11f, android.R.color.white, true);
            kicker.setAllCaps(true);
            kicker.setLetterSpacing(0.08f);
            kicker.setAlpha(0.75f);
            texts.addView(kicker);
        }
        TextView name = UiKit.text(c, business.isEmpty() ? getString(R.string.bk_voucher_title) : business,
                17f, android.R.color.white, true);
        name.setMaxLines(2);
        name.setEllipsize(TextUtils.TruncateAt.END);
        name.setPadding(0, UiKit.dp(c, 2), 0, 0);
        texts.addView(name);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.setMarginEnd(UiKit.dp(c, 10));
        band.addView(texts, tlp);

        String status = Json.str(v, "status");
        if (!status.isEmpty()) {
            band.addView(UiKit.pill(c, BookingText.status(c, status), UiKit.toneFor(status)));
        }
        return band;
    }

    /** QR in a frame (dimmed with a note once scanned), the reference to copy, and the hint. */
    private View qrSection(Context c, JsonObject v, String reference, String scanned) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        int pad = UiKit.dp(c, 18);
        box.setPadding(pad, UiKit.dp(c, 22), pad, UiKit.dp(c, 4));

        boolean used = !scanned.isEmpty();
        boolean voided = BookingText.voucherVoid(Json.str(v, "status"));
        if (voided) {
            TextView voidPill = UiKit.pill(c, getString(R.string.ix_voucher_void), UiKit.Tone.DANGER);
            LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            vlp.bottomMargin = UiKit.dp(c, 14);
            box.addView(voidPill, vlp);
        } else if (used) {
            TextView usedPill = UiKit.pill(c, getString(R.string.ix_voucher_used_on, DateText.instant(c, scanned)),
                    UiKit.Tone.NEUTRAL);
            LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            ulp.bottomMargin = UiKit.dp(c, 14);
            box.addView(usedPill, ulp);
        }

        String token = Json.str(v, "qr_code_token");
        int size = UiKit.dp(c, 220);
        Bitmap bmp = token.isEmpty() ? null : UiKit.qrBitmap(token, size);
        boolean inactive = used || voided;
        showingQr = bmp != null && !inactive;
        if (bmp != null) {
            ImageView qr = new ImageView(c);
            qr.setImageBitmap(bmp);
            GradientDrawable frame = new GradientDrawable();
            frame.setColor(0xFFFFFFFF);
            frame.setCornerRadius(UiKit.dp(c, 16));
            frame.setStroke(UiKit.dp(c, 1), ContextCompat.getColor(c, R.color.app_divider));
            qr.setBackground(frame);
            int p = UiKit.dp(c, 14);
            qr.setPadding(p, p, p, p);
            qr.setContentDescription(getString(R.string.bk_voucher_cd));
            if (inactive) {
                qr.setAlpha(0.3f);
            }
            box.addView(qr, new LinearLayout.LayoutParams(size + 2 * p, size + 2 * p));
        } else {
            LinearLayout empty = new LinearLayout(c);
            empty.setOrientation(LinearLayout.VERTICAL);
            empty.setGravity(Gravity.CENTER);
            empty.setBackground(UiKit.rounded(c, R.color.app_surface_subtle, 16));
            int ep = UiKit.dp(c, 20);
            empty.setPadding(ep, ep, ep, ep);
            ImageView iv = new ImageView(c);
            iv.setImageResource(R.drawable.ic_biz_clock);
            iv.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(c, R.color.traveller_text_hint)));
            empty.addView(iv, new LinearLayout.LayoutParams(UiKit.dp(c, 28), UiKit.dp(c, 28)));
            TextView msg = UiKit.text(c, getString(R.string.ix_voucher_no_qr), 13.5f, R.color.traveller_text_hint, false);
            msg.setGravity(Gravity.CENTER);
            msg.setPadding(0, UiKit.dp(c, 10), 0, 0);
            empty.addView(msg);
            box.addView(empty, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, size));
        }

        if (!reference.isEmpty()) {
            box.addView(BookingViews.copyRow(this, getString(R.string.bk_reference), reference,
                    R.string.ix_bk_copy_reference, R.string.ix_bk_reference_copied));
            ((LinearLayout.LayoutParams) box.getChildAt(box.getChildCount() - 1).getLayoutParams()).topMargin =
                    UiKit.dp(c, 16);
        }
        if (bmp != null && !inactive) {
            TextView hint = UiKit.text(c, getString(R.string.bk_voucher_hint), 12.5f, R.color.traveller_text_hint, false);
            hint.setGravity(Gravity.CENTER);
            hint.setPadding(0, UiKit.dp(c, 6), 0, 0);
            box.addView(hint);
        }
        return box;
    }

    /** Dashed line with a half-circle punched out of each edge, like a tear-off stub. */
    private View perforation(Context c) {
        FrameLayout row = new FrameLayout(c);
        int notch = UiKit.dp(c, 22);
        row.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, notch));

        View dash = new View(c);
        GradientDrawable line = new GradientDrawable();
        line.setShape(GradientDrawable.LINE);
        line.setStroke(UiKit.dp(c, 1), ContextCompat.getColor(c, R.color.app_divider), UiKit.dp(c, 6), UiKit.dp(c, 5));
        dash.setBackground(line);
        dash.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        FrameLayout.LayoutParams dlp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, UiKit.dp(c, 3), Gravity.CENTER_VERTICAL);
        dlp.leftMargin = notch / 2 + UiKit.dp(c, 6);
        dlp.rightMargin = notch / 2 + UiKit.dp(c, 6);
        row.addView(dash, dlp);

        for (int gravity : new int[]{Gravity.START, Gravity.END}) {
            View hole = new View(c);
            GradientDrawable d = new GradientDrawable();
            d.setShape(GradientDrawable.OVAL);
            d.setColor(ContextCompat.getColor(c, R.color.traveller_screen_bg));
            d.setStroke(UiKit.dp(c, 1), ContextCompat.getColor(c, R.color.traveller_card_stroke));
            hole.setBackground(d);
            FrameLayout.LayoutParams hlp = new FrameLayout.LayoutParams(notch, notch, gravity | Gravity.CENTER_VERTICAL);
            if (gravity == Gravity.START) {
                hlp.setMarginStart(-notch / 2);
            } else {
                hlp.setMarginEnd(-notch / 2);
            }
            row.addView(hole, hlp);
        }
        row.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return row;
    }

    /** Two-column fields: guest and party size, when, and what has been paid. */
    private View stub(Context c, JsonObject v) {
        LinearLayout stub = new LinearLayout(c);
        stub.setOrientation(LinearLayout.VERTICAL);
        int pad = UiKit.dp(c, 18);
        stub.setPadding(pad, UiKit.dp(c, 6), pad, UiKit.dp(c, 18));

        int guests = Json.integer(v, "guests");
        addPair(stub, getString(R.string.ix_voucher_guest), Json.str(v, "customer_name"),
                getString(R.string.ix_voucher_guests), guests > 0 ? String.format(Locale.getDefault(), "%d", guests) : "");
        String checkIn = Json.str(v, "check_in_date");
        if (!checkIn.isEmpty()) {
            addPair(stub, getString(R.string.ix_voucher_check_in), DateText.dayAndTime(c, checkIn, null),
                    getString(R.string.ix_voucher_check_out), DateText.dayAndTime(c, Json.str(v, "check_out_date"), null));
        }
        String date = Json.str(v, "booking_date");
        String time = Json.str(v, "booking_time");
        if (checkIn.isEmpty() || !time.isEmpty()) {
            addPair(stub, getString(R.string.ix_voucher_date), checkIn.isEmpty() ? DateText.dayAndTime(c, date, null) : "",
                    getString(R.string.ix_voucher_time), time.isEmpty() ? "" : DateText.dayAndTime(c, null, time));
        }
        double total = Json.num(v, "total_price");
        double paid = Json.num(v, "paid_amount");
        addPair(stub, getString(R.string.ix_voucher_total), total > 0 ? Json.money(total, CURRENCY) : "",
                getString(R.string.ix_voucher_paid), paid > 0 ? Json.money(paid, CURRENCY) : "");
        return stub;
    }

    /** One row of two label-over-value fields; a row with neither value is skipped. */
    private void addPair(LinearLayout stub, String l1, String v1, String l2, String v2) {
        boolean has1 = v1 != null && !v1.isEmpty();
        boolean has2 = v2 != null && !v2.isEmpty();
        if (!has1 && !has2) {
            return;
        }
        Context c = stub.getContext();
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setBaselineAligned(false);
        row.setPadding(0, UiKit.dp(c, 12), 0, 0);
        row.addView(field(c, has1 ? l1 : l2, has1 ? v1 : v2),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (has1 && has2) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMarginStart(UiKit.dp(c, 12));
            row.addView(field(c, l2, v2), lp);
        }
        stub.addView(row);
    }

    private View field(Context c, String label, String value) {
        LinearLayout f = new LinearLayout(c);
        f.setOrientation(LinearLayout.VERTICAL);
        TextView l = UiKit.text(c, label, 11.5f, R.color.traveller_text_hint, false);
        l.setAllCaps(true);
        l.setLetterSpacing(0.05f);
        f.addView(l);
        TextView v = UiKit.text(c, value, 15f, R.color.traveller_text_dark, true);
        v.setPadding(0, UiKit.dp(c, 3), 0, 0);
        f.addView(v);
        return f;
    }

    // ------------------------------------------------------------------ venue and items

    /** Address (opens Maps) and phone (opens the dialer), when the venue has them. */
    private LinearLayout venueCard(Context c, JsonObject v, String business) {
        LinearLayout card = UiKit.groupCard(c);
        String address = Json.str(v, "business_address");
        String phone = Json.str(v, "business_phone");
        if (!address.isEmpty()) {
            LinearLayout row = UiKit.iconRow(c, R.drawable.ic_location_pin, address,
                    getString(R.string.ix_ai_open_maps), false);
            row.addView(UiKit.chevron(c));
            String query = business.isEmpty() ? address : business + ", " + address;
            UiKit.makeTappable(row, x -> openExternal(mapUri(0, 0, query)));
            card.addView(row);
        }
        if (!phone.isEmpty()) {
            if (card.getChildCount() > 0) {
                card.addView(UiKit.groupDivider(c));
            }
            LinearLayout row = UiKit.iconRow(c, R.drawable.ic_biz_phone, phone,
                    getString(R.string.ix_voucher_call), false);
            row.addView(UiKit.chevron(c));
            UiKit.makeTappable(row, x -> openExternal("tel:" + phone.replaceAll("[^0-9+]", "")));
            card.addView(row);
        }
        return card;
    }

    /** What was booked, line by line. */
    private View itemsCard(Context c, List<JsonObject> items, JsonObject v) {
        LinearLayout card = UiKit.groupCard(c);
        int pad = UiKit.dp(c, 16);
        card.setPadding(pad, UiKit.dp(c, 4), pad, UiKit.dp(c, 14));
        for (JsonObject item : items) {
            LinearLayout row = new LinearLayout(c);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, UiKit.dp(c, 10), 0, 0);
            String name = Json.str(item, "item_name", "name", "description", "item_type");
            int qty = Json.integer(item, "quantity");
            TextView n = UiKit.text(c, qty > 1 ? String.format(Locale.getDefault(), "%d × %s", qty, name) : name,
                    14f, R.color.traveller_text_dark, false);
            row.addView(n, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView amount = UiKit.text(c,
                    Json.money(Json.num(item, "subtotal", "total_price", "unit_price", "price"), CURRENCY),
                    14f, R.color.traveller_text_dark, true);
            LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            alp.setMarginStart(UiKit.dp(c, 12));
            row.addView(amount, alp);
            card.addView(row);
        }
        return card;
    }
}
