package com.example.smarttourismapp.ui.traveller.account;

import android.content.Context;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.local.preferences.SessionManager;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.model.User;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.traveller.base.JsonDetailFragment;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.Json;
import com.example.smarttourismapp.utils.KeyboardUtils;
import com.google.android.material.button.MaterialButton;
import com.google.gson.JsonObject;

import java.util.List;

import retrofit2.Call;

/** Help center (web: /support): emergency hotlines, FAQs and a contact form. */
public class HelpCenterFragment extends JsonDetailFragment {

    private boolean sending;

    @NonNull
    public static HelpCenterFragment newInstance() {
        return new HelpCenterFragment();
    }

    @NonNull
    @Override
    protected String screenTitle() {
        return getString(R.string.hc_title);
    }

    @NonNull
    @Override
    protected Call<JsonObject> request() {
        return ApiClient.getTravelApi().getSupportContent();
    }

    @Override
    protected void render(@NonNull JsonObject data) {
        Context c = requireContext();
        setHeaderSubtitle(getString(R.string.hc_subtitle));

        List<JsonObject> hotlines = Json.list(data, "hotlines");
        if (!hotlines.isEmpty()) {
            LinearLayout card = UiKit.card(c);
            card.addView(UiKit.sectionTitle(c, getString(R.string.hc_hotlines)));
            for (int i = 0; i < hotlines.size(); i++) {
                JsonObject h = hotlines.get(i);
                if (i > 0) {
                    card.addView(UiKit.divider(c));
                }
                String number = Json.str(h, "dial_number", "full_number");
                LinearLayout row = UiKit.infoRow(c, Json.str(h, "title"), number);
                if (!number.isEmpty()) {
                    String dial = Json.str(h, "full_number", "dial_number").replace(" ", "");
                    row.setOnClickListener(v -> openExternal("tel:" + dial));
                    row.setContentDescription(getString(R.string.dc_call, Json.str(h, "title") + " " + number));
                }
                card.addView(row);
                String meta = join(Json.str(h, "subtitle"), Json.str(h, "hours"), Json.str(h, "location"));
                if (!meta.isEmpty()) {
                    card.addView(UiKit.caption(c, meta));
                }
            }
            content.addView(card);
        }

        List<JsonObject> faqs = Json.list(data, "faqs");
        if (!faqs.isEmpty()) {
            LinearLayout card = UiKit.card(c);
            card.addView(UiKit.sectionTitle(c, getString(R.string.hc_faqs)));
            for (int i = 0; i < faqs.size(); i++) {
                JsonObject f = faqs.get(i);
                if (i > 0) {
                    card.addView(UiKit.divider(c));
                }
                TextView question = UiKit.text(c, "＋  " + Json.str(f, "title"), 14f, R.color.traveller_text_dark, true);
                question.setPadding(0, UiKit.dp(c, 6), 0, UiKit.dp(c, 4));
                TextView answer = UiKit.body(c, Json.str(f, "content", "subtitle"));
                answer.setVisibility(View.GONE);
                String q = Json.str(f, "title");
                question.setOnClickListener(v -> {
                    boolean open = answer.getVisibility() != View.VISIBLE;
                    answer.setVisibility(open ? View.VISIBLE : View.GONE);
                    question.setText((open ? "−  " : "＋  ") + q);
                });
                card.addView(question);
                card.addView(answer);
            }
            content.addView(card);
        }

        List<JsonObject> about = Json.list(data, "about");
        for (JsonObject a : about) {
            LinearLayout card = UiKit.card(c);
            card.addView(UiKit.sectionTitle(c, Json.str(a, "title")));
            card.addView(UiKit.body(c, Json.str(a, "content", "subtitle")));
            content.addView(card);
        }

        content.addView(contactForm(c));
    }

    private LinearLayout contactForm(Context c) {
        LinearLayout card = UiKit.card(c);
        card.addView(UiKit.sectionTitle(c, getString(R.string.hc_contact)));
        card.addView(UiKit.body(c, getString(R.string.hc_contact_subtitle)));
        User user = SessionManager.getInstance(c).getUser();
        card.addView(UiKit.label(c, getString(R.string.common_label_name)));
        EditText name = UiKit.input(c, getString(R.string.bk_name_hint), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        card.addView(name);
        card.addView(UiKit.label(c, getString(R.string.common_label_email)));
        EditText email = UiKit.input(c, getString(R.string.common_hint_email), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        card.addView(email);
        if (user != null) {
            name.setText(user.getName());
            email.setText(user.getEmail());
        }
        card.addView(UiKit.label(c, getString(R.string.hc_subject)));
        EditText subject = UiKit.input(c, getString(R.string.hc_subject_hint), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        card.addView(subject);
        card.addView(UiKit.label(c, getString(R.string.hc_message)));
        EditText message = UiKit.input(c, getString(R.string.hc_message_hint),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        card.addView(message);
        MaterialButton send = UiKit.button(c, getString(R.string.hc_send), true);
        send.setOnClickListener(v -> {
            if (sending) {
                return;
            }
            String n = name.getText().toString().trim();
            String e = email.getText().toString().trim();
            String m = message.getText().toString().trim();
            if (n.isEmpty()) {
                name.setError(getString(R.string.parity_error_required));
                return;
            }
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(e).matches()) {
                email.setError(getString(R.string.auth_error_email_invalid));
                return;
            }
            if (m.length() < 5) {
                message.setError(getString(R.string.hc_error_message));
                return;
            }
            KeyboardUtils.hideKeyboard(message);
            JsonObject body = new JsonObject();
            body.addProperty("name", n);
            body.addProperty("email", e);
            String s = subject.getText().toString().trim();
            if (!s.isEmpty()) {
                body.addProperty("subject", s);
            }
            body.addProperty("message", m);
            sending = true;
            send.setEnabled(false);
            JsonCall.enqueue(this, ApiClient.getTravelApi().submitContact(body), new JsonCall.Result() {
                @Override
                public void onSuccess(@NonNull JsonObject response) {
                    sending = false;
                    send.setEnabled(true);
                    JsonObject data = JsonCall.dataObject(response);
                    String code = Json.str(data, "ticket_code");
                    ActionMessage.showSuccess(HelpCenterFragment.this, getString(R.string.hc_sent_title),
                            code.isEmpty() ? getString(R.string.hc_sent) : getString(R.string.hc_sent_code, code));
                    subject.setText("");
                    message.setText("");
                }

                @Override
                public void onError(@NonNull String msg) {
                    sending = false;
                    send.setEnabled(true);
                    ActionMessage.showError(HelpCenterFragment.this, msg);
                }
            });
        });
        card.addView(send);
        return card;
    }

    private static String join(String... parts) {
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p != null && !p.isEmpty()) {
                if (sb.length() > 0) {
                    sb.append(" • ");
                }
                sb.append(p);
            }
        }
        return sb.toString();
    }
}
