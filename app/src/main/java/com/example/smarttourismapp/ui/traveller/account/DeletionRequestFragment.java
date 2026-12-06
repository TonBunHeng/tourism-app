package com.example.smarttourismapp.ui.traveller.account;

import android.content.Context;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.ui.common.dialog.ModernDialog;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.traveller.base.BaseDetailFragment;
import com.example.smarttourismapp.ui.traveller.base.Pickers;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.Json;
import com.example.smarttourismapp.utils.KeyboardUtils;
import com.google.gson.JsonObject;

import java.util.List;

/**
 * Account deletion / data removal request (web: Profile → "Request account deletion"),
 * plus the status of earlier requests.
 */
public class DeletionRequestFragment extends BaseDetailFragment {

    private static final String[] URGENCY = {"medium", "low", "high", "critical"};

    private int urgencyIndex;
    private boolean sending;

    @NonNull
    public static DeletionRequestFragment newInstance() {
        return new DeletionRequestFragment();
    }

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(R.string.dr_title);
    }

    @Override
    protected void load() {
        showLoading(true);
        JsonCall.enqueue(this, ApiClient.getTravelApi().getDeletionRequests(), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                showLoading(false);
                render(Json.list(JsonCall.data(body), "data", "requests"));
            }

            @Override
            public void onError(@NonNull String message) {
                showLoading(false);
                render(java.util.Collections.emptyList());
            }
        });
    }

    private void render(List<JsonObject> previous) {
        Context c = requireContext();
        content.removeAllViews();

        LinearLayout info = UiKit.card(c);
        info.addView(UiKit.sectionTitle(c, getString(R.string.dr_heading)));
        info.addView(UiKit.body(c, getString(R.string.dr_explainer)));
        content.addView(info);

        LinearLayout form = UiKit.card(c);
        form.addView(UiKit.label(c, getString(R.string.dr_reason)));
        EditText reason = UiKit.input(c, getString(R.string.dr_reason_hint),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        form.addView(reason);
        form.addView(UiKit.label(c, getString(R.string.dr_details)));
        EditText details = UiKit.input(c, getString(R.string.dr_details_hint),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        form.addView(details);
        form.addView(UiKit.label(c, getString(R.string.dr_urgency)));
        TextView urgency = UiKit.selector(c, urgencyLabel(urgencyIndex));
        urgency.setOnClickListener(v -> {
            String[] labels = new String[URGENCY.length];
            for (int i = 0; i < URGENCY.length; i++) {
                labels[i] = urgencyLabel(i);
            }
            ModernDialog.showSingleChoiceSheet(c, getString(R.string.dr_urgency), "", labels, null, urgencyIndex, index -> {
                urgencyIndex = index;
                urgency.setText(labels[index]);
            });
        });
        form.addView(urgency);
        content.addView(form);

        if (!previous.isEmpty()) {
            LinearLayout history = UiKit.card(c);
            history.addView(UiKit.sectionTitle(c, getString(R.string.dr_history)));
            for (int i = 0; i < previous.size(); i++) {
                JsonObject r = previous.get(i);
                if (i > 0) {
                    history.addView(UiKit.divider(c));
                }
                String status = Json.str(r, "status");
                LinearLayout pills = UiKit.pillRow(c);
                UiKit.addPill(pills, Json.humanize(status), UiKit.toneFor(status));
                UiKit.addPill(pills, Json.date(Json.str(r, "created_at")), UiKit.Tone.NEUTRAL);
                history.addView(pills);
                history.addView(UiKit.body(c, Json.str(r, "reason")));
                String notes = Json.str(r, "admin_notes");
                if (!notes.isEmpty()) {
                    history.addView(UiKit.caption(c, getString(R.string.dr_admin_notes, notes)));
                }
            }
            content.addView(history);
        }

        setPrimary(getString(R.string.dr_submit), v -> {
            String text = reason.getText().toString().trim();
            if (text.isEmpty()) {
                reason.setError(getString(R.string.parity_error_required));
                reason.requestFocus();
                return;
            }
            KeyboardUtils.hideKeyboard(reason);
            Pickers.confirm(c, getString(R.string.dr_confirm_title), getString(R.string.dr_confirm_message),
                    getString(R.string.dr_submit), true, () -> submit(text, details.getText().toString().trim()));
        });
    }

    private String urgencyLabel(int index) {
        switch (URGENCY[index]) {
            case "low": return getString(R.string.dr_urgency_low);
            case "high": return getString(R.string.dr_urgency_high);
            case "critical": return getString(R.string.dr_urgency_critical);
            default: return getString(R.string.dr_urgency_medium);
        }
    }

    private void submit(String reason, String details) {
        if (sending) {
            return;
        }
        sending = true;
        setBusy(true);
        JsonObject body = new JsonObject();
        body.addProperty("request_type", "account");
        body.addProperty("reason", reason);
        if (!details.isEmpty()) {
            body.addProperty("additional_info", details);
        }
        body.addProperty("urgency", URGENCY[urgencyIndex]);
        JsonCall.enqueue(this, ApiClient.getTravelApi().createDeletionRequest(body), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject response) {
                sending = false;
                setBusy(false);
                ActionMessage.showSuccess(DeletionRequestFragment.this, getString(R.string.dr_sent_title), getString(R.string.dr_sent));
                load();
            }

            @Override
            public void onError(@NonNull String message) {
                sending = false;
                setBusy(false);
                ActionMessage.showError(DeletionRequestFragment.this, message);
            }
        });
    }
}
