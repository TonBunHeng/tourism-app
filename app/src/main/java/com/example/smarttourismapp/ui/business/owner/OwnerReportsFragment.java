package com.example.smarttourismapp.ui.business.owner;

import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.traveller.base.BaseDetailFragment;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.Json;
import com.google.gson.JsonObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Reports & analytics ({@code GET /business/reports}) for all businesses or one, by timeframe,
 * and CSV/JSON export ({@code GET /business/reports/export}) saved to Downloads and shared.
 */
public class OwnerReportsFragment extends BaseDetailFragment {

    private static final String[] TIMEFRAMES = {"this_month", "last_month", "this_year", "last_year", "all_time"};
    private static final ExecutorService IO = Executors.newSingleThreadExecutor();

    private String timeframe = "this_year";
    private long businessId;
    private final List<JsonObject> businesses = new ArrayList<>();
    private LinearLayout reportSlot;

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(R.string.owner_reports);
    }

    @Override
    protected void load() {
        if (businessId == 0) {
            businessId = OwnerUi.businessId(this);
        }
        setHeaderAction(getString(R.string.owner_export), v -> OwnerUi.choose(requireContext(), getString(R.string.owner_export),
                new String[]{getString(R.string.owner_export_csv), getString(R.string.owner_export_json)}, i -> export(i == 0 ? "csv" : "json")));
        build();
        JsonCall.enqueue(this, OwnerUi.api().businesses(OwnerUi.query("per_page", "50")), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                businesses.clear();
                businesses.addAll(Json.list(JsonCall.data(body), "businesses"));
            }

            @Override
            public void onError(@NonNull String message) {
            }
        });
        loadReport();
    }

    @NonNull
    private Map<String, String> query() {
        return OwnerUi.query("timeframe", timeframe, "business_id", businessId > 0 ? String.valueOf(businessId) : null);
    }

    private void build() {
        Context c = requireContext();
        content.removeAllViews();

        String scope = businessId > 0 && !OwnerUi.businessName(this).isEmpty() && businessId == OwnerUi.businessId(this)
                ? OwnerUi.businessName(this) : getString(R.string.owner_all_businesses);
        TextView bizSel = OwnerUi.selectorField(content, getString(R.string.owner_business), scope);
        bizSel.setOnClickListener(v -> {
            if (businesses.isEmpty()) {
                return;
            }
            String[] names = new String[businesses.size() + 1];
            names[0] = getString(R.string.owner_all_businesses);
            for (int i = 0; i < businesses.size(); i++) {
                names[i + 1] = Json.str(businesses.get(i), "name");
            }
            OwnerUi.choose(c, getString(R.string.owner_business), names, i -> {
                businessId = i == 0 ? 0 : Json.id(businesses.get(i - 1));
                bizSel.setText(names[i]);
                loadReport();
            });
        });

        HorizontalScrollView scroll = new HorizontalScrollView(c);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = new LinearLayout(c);
        chips.setPadding(0, UiKit.dp(c, 12), 0, 0);
        String[] labels = getResources().getStringArray(R.array.owner_timeframes);
        List<TextView> chipViews = new ArrayList<>();
        for (int i = 0; i < TIMEFRAMES.length; i++) {
            final String key = TIMEFRAMES[i];
            TextView chip = UiKit.chip(c, labels[i], key.equals(timeframe));
            chip.setOnClickListener(v -> {
                timeframe = key;
                for (TextView t : chipViews) {
                    UiKit.setChipSelected(t, t == chip);
                }
                loadReport();
            });
            chipViews.add(chip);
            chips.addView(chip);
        }
        scroll.addView(chips);
        content.addView(scroll);

        reportSlot = OwnerUi.form(c);
        content.addView(reportSlot);
    }

    private void loadReport() {
        showLoading(true);
        JsonCall.enqueue(this, OwnerUi.api().reports(query()), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                showLoading(false);
                render(JsonCall.dataObject(body));
            }

            @Override
            public void onError(@NonNull String message) {
                showLoading(false);
                reportSlot.removeAllViews();
                reportSlot.addView(OwnerUi.emptyNote(requireContext(), message));
            }
        });
    }

    private void render(@Nullable JsonObject r) {
        Context c = requireContext();
        reportSlot.removeAllViews();
        if (r == null) {
            return;
        }
        JsonObject tf = Json.obj(r, "timeframe");
        reportSlot.addView(UiKit.groupLabel(c, Json.str(tf, "label"), true));

        JsonObject s = Json.obj(r, "summary");
        String cur = Json.str(s, "currency");
        List<String[]> tiles = new ArrayList<>();
        tiles.add(new String[]{getString(R.string.owner_kpi_revenue), Json.money(Json.num(s, "total_revenue"), cur)});
        tiles.add(new String[]{getString(R.string.owner_paid_revenue), Json.money(Json.num(s, "paid_revenue"), cur)});
        tiles.add(new String[]{getString(R.string.owner_kpi_total), String.valueOf(Json.integer(s, "total_bookings"))});
        tiles.add(new String[]{getString(R.string.owner_kpi_guests), String.valueOf(Json.integer(s, "total_guests"))});
        tiles.add(new String[]{getString(R.string.owner_avg_booking_value), Json.money(Json.num(s, "average_booking_value"), cur)});
        tiles.add(new String[]{getString(R.string.owner_completion_rate), Json.num(s, "completion_rate") + "%"});
        tiles.add(new String[]{getString(R.string.owner_cancellation_rate), Json.num(s, "cancellation_rate") + "%"});
        tiles.add(new String[]{getString(R.string.owner_pending_revenue), Json.money(Json.num(s, "pending_revenue"), cur)});
        reportSlot.addView(OwnerUi.statGrid(c, tiles));

        reportSlot.addView(UiKit.groupLabel(c, getString(R.string.owner_booking_status_breakdown), true));
        LinearLayout statusCard = UiKit.card(c);
        for (JsonObject row : Json.list(r.get("booking_status_breakdown"))) {
            UiKit.addInfo(statusCard, Json.str(row, "name"),
                    getString(R.string.owner_count_pct, Json.integer(row, "count"), Json.num(row, "percentage")));
        }
        reportSlot.addView(statusCard);

        JsonObject pay = Json.obj(r, "payment_status_breakdown");
        reportSlot.addView(UiKit.groupLabel(c, getString(R.string.owner_payment_breakdown), true));
        LinearLayout payCard = UiKit.card(c);
        for (String k : new String[]{"paid", "unpaid", "refunded"}) {
            JsonObject p = Json.obj(pay, k);
            UiKit.addInfo(payCard, OwnerUi.status(k), getString(R.string.owner_count_amount,
                    Json.integer(p, "count"), Json.money(Json.num(p, "amount"), cur)));
        }
        reportSlot.addView(payCard);

        List<JsonObject> services = Json.list(r.get("top_services"));
        reportSlot.addView(UiKit.groupLabel(c, getString(R.string.owner_top_services), true));
        if (services.isEmpty()) {
            reportSlot.addView(OwnerUi.emptyNote(c, getString(R.string.owner_no_data)));
        } else {
            LinearLayout card = UiKit.card(c);
            for (int i = 0; i < Math.min(8, services.size()); i++) {
                JsonObject sv = services.get(i);
                UiKit.addInfo(card, Json.str(sv, "name", "service_name"), getString(R.string.owner_count_amount,
                        Json.integer(sv, "bookings", "bookings_count", "count"), Json.money(Json.num(sv, "revenue"), cur)));
            }
            reportSlot.addView(card);
        }

        JsonObject insights = Json.obj(r, "customer_insights");
        reportSlot.addView(UiKit.groupLabel(c, getString(R.string.owner_customers), true));
        LinearLayout cust = UiKit.card(c);
        UiKit.addInfo(cust, getString(R.string.owner_unique_customers), String.valueOf(Json.integer(insights, "total_unique_customers")));
        UiKit.addInfo(cust, getString(R.string.owner_repeat_customers), String.valueOf(Json.integer(insights, "repeat_customers")));
        UiKit.addInfo(cust, getString(R.string.owner_repeat_rate), Json.num(insights, "repeat_customer_rate") + "%");
        reportSlot.addView(cust);

        JsonObject ratings = Json.obj(r, "ratings_breakdown");
        reportSlot.addView(UiKit.groupLabel(c, getString(R.string.owner_reviews), true));
        LinearLayout rate = UiKit.card(c);
        UiKit.addInfo(rate, getString(R.string.owner_kpi_rating), UiKit.stars(Json.num(ratings, "average_rating")) + " " + Json.num(ratings, "average_rating"));
        UiKit.addInfo(rate, getString(R.string.owner_kpi_reviews), String.valueOf(Json.integer(ratings, "total_reviews")));
        UiKit.addInfo(rate, getString(R.string.owner_response_rate), Json.num(ratings, "response_rate") + "%");
        reportSlot.addView(rate);
    }

    // ------------------------------------------------------------------ export

    private void export(@NonNull String format) {
        Map<String, String> q = query();
        q.put("format", format);
        showLoading(true);
        ApiClient.getBusinessApi().exportReport(q).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                if (!isAdded()) {
                    return;
                }
                ResponseBody body = response.body();
                if (!response.isSuccessful() || body == null) {
                    showLoading(false);
                    ActionMessage.showError(OwnerReportsFragment.this,
                            ApiClient.parseErrorMessage(response, getString(R.string.parity_error_generic)));
                    return;
                }
                Context app = requireContext().getApplicationContext();
                String name = "business-report-" + new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date()) + "." + format;
                String mime = "csv".equals(format) ? "text/csv" : "application/json";
                IO.execute(() -> {
                    Uri shareUri = null;
                    boolean inDownloads = false;
                    String error = null;
                    try {
                        byte[] bytes = body.bytes();
                        File dir = new File(app.getFilesDir(), "reports");
                        if (!dir.exists() && !dir.mkdirs()) {
                            throw new java.io.IOException("Cannot create " + dir);
                        }
                        File file = new File(dir, name);
                        try (OutputStream out = new FileOutputStream(file)) {
                            out.write(bytes);
                        }
                        shareUri = FileProvider.getUriForFile(app, app.getPackageName() + ".fileprovider", file);
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            ContentValues values = new ContentValues();
                            values.put(MediaStore.Downloads.DISPLAY_NAME, name);
                            values.put(MediaStore.Downloads.MIME_TYPE, mime);
                            Uri dl = app.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                            if (dl != null) {
                                try (OutputStream out = app.getContentResolver().openOutputStream(dl)) {
                                    if (out != null) {
                                        out.write(bytes);
                                        inDownloads = true;
                                    }
                                }
                            }
                        }
                    } catch (Exception e) {
                        error = e.getMessage();
                    }
                    final Uri uri = shareUri;
                    final boolean saved = inDownloads;
                    final String err = error;
                    new Handler(Looper.getMainLooper()).post(() -> {
                        if (!isAdded()) {
                            return;
                        }
                        showLoading(false);
                        if (uri == null) {
                            ActionMessage.showError(OwnerReportsFragment.this, err == null ? getString(R.string.parity_error_generic) : err);
                            return;
                        }
                        ActionMessage.showSuccess(OwnerReportsFragment.this,
                                getString(saved ? R.string.owner_export_saved_downloads : R.string.owner_export_saved, name));
                        Intent share = new Intent(Intent.ACTION_SEND)
                                .setType(mime)
                                .putExtra(Intent.EXTRA_STREAM, uri)
                                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        startActivity(Intent.createChooser(share, getString(R.string.owner_share_report)));
                    });
                });
            }

            @Override
            public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                if (isAdded()) {
                    showLoading(false);
                    ActionMessage.showError(OwnerReportsFragment.this, getString(R.string.parity_error_network));
                }
            }
        });
    }
}
