package com.example.smarttourismapp.ui.business.owner;

import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.widget.LinearLayout;

import androidx.activity.result.ActivityResultLauncher;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.ui.traveller.base.BaseDetailFragment;
import com.example.smarttourismapp.ui.traveller.base.Pickers;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;

/**
 * Ticket check-in: scans the traveller's voucher QR (it encodes the booking's
 * {@code qr_code_token}) or takes the code typed in, then calls
 * {@code POST /business/bookings/verify-qr}. The server rejects unknown, foreign, already
 * used and not-confirmed tickets; the result is shown either way.
 */
public class OwnerScanTicketFragment extends BaseDetailFragment {

    private ActivityResultLauncher<ScanOptions> scanLauncher;
    private LinearLayout resultSlot;

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(R.string.owner_scan_title);
    }

    @Override
    protected boolean refreshable() {
        return false;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        scanLauncher = registerForActivityResult(new ScanContract(), result -> {
            if (result != null && result.getContents() != null) {
                verify(extractToken(result.getContents()));
            }
        });
    }

    @Override
    protected void load() {
        Context c = requireContext();
        content.removeAllViews();
        LinearLayout intro = UiKit.card(c);
        intro.addView(UiKit.iconCircle(c, R.drawable.ic_qr_code, 56, false));
        intro.addView(UiKit.title(c, getString(R.string.owner_scan_title)));
        intro.addView(UiKit.body(c, getString(R.string.owner_scan_intro)));
        content.addView(intro);
        resultSlot = OwnerUi.form(c);
        content.addView(resultSlot);

        setPrimary(getString(R.string.owner_scan_camera), v -> {
            ScanOptions options = new ScanOptions()
                    .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                    .setPrompt(getString(R.string.owner_scan_prompt))
                    .setBeepEnabled(true)
                    .setOrientationLocked(false);
            scanLauncher.launch(options);
        });
        setSecondary(getString(R.string.owner_scan_manual), v -> Pickers.promptText(requireContext(),
                getString(R.string.owner_scan_manual), getString(R.string.owner_scan_manual_msg),
                getString(R.string.owner_scan_code_hint), null, false, true, getString(R.string.owner_verify),
                text -> verify(extractToken(text))));
    }

    /** The voucher QR holds the raw token; also accept a URL with ?token= or a JSON payload. */
    @NonNull
    static String extractToken(@NonNull String raw) {
        String s = raw.trim();
        if (s.startsWith("{")) {
            try {
                JsonObject o = JsonParser.parseString(s).getAsJsonObject();
                String t = Json.str(o, "qr_code_token", "token");
                if (!t.isEmpty()) {
                    return t;
                }
            } catch (RuntimeException ignored) {
            }
        }
        if (s.startsWith("http://") || s.startsWith("https://")) {
            Uri uri = Uri.parse(s);
            String t = uri.getQueryParameter("qr_code_token");
            if (t == null) {
                t = uri.getQueryParameter("token");
            }
            if (t != null && !t.isEmpty()) {
                return t;
            }
        }
        return s;
    }

    private void verify(@NonNull String token) {
        if (token.isEmpty()) {
            return;
        }
        JsonObject body = new JsonObject();
        body.addProperty("qr_code_token", token);
        setBusy(true);
        showLoading(true);
        JsonCall.enqueue(this, OwnerUi.api().verifyQr(body), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject res) {
                setBusy(false);
                showLoading(false);
                JsonObject data = JsonCall.dataObject(res);
                showResult(true, JsonCall.message(res, getString(R.string.owner_ticket_valid)), Json.obj(data, "booking"));
            }

            @Override
            public void onError(@NonNull String message) {
                setBusy(false);
                showLoading(false);
                showResult(false, message, null);
            }
        });
    }

    private void showResult(boolean valid, @NonNull String message, @Nullable JsonObject booking) {
        Context c = requireContext();
        resultSlot.removeAllViews();
        LinearLayout card = UiKit.card(c);
        LinearLayout pills = UiKit.pillRow(c);
        UiKit.addPill(pills, getString(valid ? R.string.owner_ticket_checked_in : R.string.owner_ticket_rejected),
                valid ? UiKit.Tone.SUCCESS : UiKit.Tone.DANGER);
        card.addView(pills);
        card.addView(UiKit.body(c, message));
        if (booking != null) {
            UiKit.addInfo(card, getString(R.string.owner_customer), Json.str(booking, "customer_name"));
            UiKit.addInfo(card, getString(R.string.owner_business), Json.str(booking, "business"));
            UiKit.addInfo(card, getString(R.string.owner_service), Json.str(booking, "service_name", "service"));
            UiKit.addInfo(card, getString(R.string.owner_field_date), Json.date(Json.str(booking, "booking_date")));
            UiKit.addInfo(card, getString(R.string.owner_field_guests), String.valueOf(Json.integer(booking, "number_of_guests")));
            UiKit.addInfo(card, getString(R.string.owner_reference), Json.str(booking, "booking_reference"));
            long id = Json.id(booking);
            android.view.View open = UiKit.button(c, getString(R.string.owner_open_booking), false);
            open.setOnClickListener(v -> OwnerUi.open(this, OwnerUi.withId(new OwnerBookingDetailFragment(), id), "OWNER_BOOKING"));
            card.addView(open);
        }
        resultSlot.addView(card);
    }
}
