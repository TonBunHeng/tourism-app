package com.example.smarttourismapp.ui.traveller.account;

import android.content.Context;
import android.content.res.ColorStateList;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.ImageView;
import androidx.core.content.ContextCompat;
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
        boolean first = true;

        List<JsonObject> hotlines = Json.list(data, "hotlines");
        if (!hotlines.isEmpty()) {
            content.addView(UiKit.groupLabel(c, getString(R.string.hc_hotlines), !first));
            first = false;
            LinearLayout card = UiKit.groupCard(c);
            for (JsonObject h : hotlines) {
                if (card.getChildCount() > 0) {
                    card.addView(UiKit.groupDivider(c));
                }
                card.addView(hotlineRow(c, h));
            }
            content.addView(card);
        }

        List<JsonObject> faqs = Json.list(data, "faqs");
        if (!faqs.isEmpty()) {
            content.addView(UiKit.groupLabel(c, getString(R.string.hc_faqs), !first));
            first = false;
            LinearLayout card = UiKit.groupCard(c);
            for (JsonObject f : faqs) {
                if (card.getChildCount() > 0) {
                    card.addView(faqDivider(c));
                }
                card.addView(faqRow(c, Json.str(f, "title"), Json.str(f, "content", "subtitle")));
            }
            content.addView(card);
        }

        List<JsonObject> about = Json.list(data, "about");
        if (!about.isEmpty()) {
            content.addView(UiKit.groupLabel(c, getString(R.string.ix_help_about), !first));
            first = false;
            LinearLayout card = UiKit.groupCard(c);
            for (JsonObject a : about) {
                if (card.getChildCount() > 0) {
                    card.addView(UiKit.groupDivider(c));
                }
                String title = Json.str(a, "title");
                LinearLayout row = UiKit.iconRow(c, aboutIcon(title), title, null, false);
                row.setGravity(Gravity.TOP);
                // The description reads as body text, not a one-line hint.
                LinearLayout texts = (LinearLayout) row.getChildAt(1);
                TextView body = UiKit.text(c, Json.str(a, "content", "subtitle"), 13f, R.color.traveller_text_muted, false);
                body.setLineSpacing(UiKit.dp(c, 2), 1f);
                body.setPadding(0, UiKit.dp(c, 4), 0, 0);
                texts.addView(body);
                card.addView(row);
            }
            content.addView(card);
        }

        content.addView(UiKit.groupLabel(c, getString(R.string.hc_contact), !first));
        content.addView(contactForm(c));
    }

    /** Red phone circle, name over who/when, the number on the right; the whole row dials. */
    private View hotlineRow(Context c, JsonObject h) {
        String title = Json.str(h, "title");
        String meta = join(Json.str(h, "subtitle"), Json.str(h, "hours"), Json.str(h, "location"));
        LinearLayout row = UiKit.iconRow(c, R.drawable.ic_profile_phone, title, meta, true);
        LinearLayout texts = (LinearLayout) row.getChildAt(1);
        if (texts.getChildCount() > 1) {
            TextView hint = (TextView) texts.getChildAt(1);
            hint.setMaxLines(2);
            hint.setEllipsize(TextUtils.TruncateAt.END);
        }
        String number = Json.str(h, "dial_number", "full_number");
        if (!number.isEmpty()) {
            row.addView(UiKit.text(c, number, 15f, R.color.traveller_navy, true));
            String dial = Json.str(h, "full_number", "dial_number").replaceAll("[^0-9+]", "");
            UiKit.makeTappable(row, v -> openExternal("tel:" + dial));
            row.setContentDescription(getString(R.string.dc_call, title + " " + number));
        }
        return row;
    }

    /** Question with a chevron; tapping shows the answer underneath. */
    private View faqRow(Context c, String question, String answer) {
        LinearLayout item = new LinearLayout(c);
        item.setOrientation(LinearLayout.VERTICAL);

        LinearLayout head = new LinearLayout(c);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        int pad = UiKit.dp(c, 16);
        head.setPadding(pad, UiKit.dp(c, 14), pad, UiKit.dp(c, 14));
        TextView q = UiKit.text(c, question, 14f, R.color.traveller_text_dark, true);
        q.setLineSpacing(UiKit.dp(c, 2), 1f);
        LinearLayout.LayoutParams qlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        qlp.setMarginEnd(UiKit.dp(c, 12));
        head.addView(q, qlp);
        ImageView chevron = new ImageView(c);
        chevron.setImageResource(R.drawable.ic_chevron_down);
        chevron.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(c, R.color.notif_chevron_color)));
        head.addView(chevron, new LinearLayout.LayoutParams(UiKit.dp(c, 18), UiKit.dp(c, 18)));
        item.addView(head);

        TextView a = UiKit.text(c, answer, 13.5f, R.color.traveller_text_muted, false);
        a.setLineSpacing(UiKit.dp(c, 3), 1f);
        a.setPadding(pad, 0, pad, UiKit.dp(c, 16));
        a.setVisibility(View.GONE);
        item.addView(a);

        head.setContentDescription(question);
        androidx.core.view.ViewCompat.setStateDescription(head, getString(R.string.ix_collapsed));
        UiKit.makeTappable(head, v -> {
            boolean open = a.getVisibility() != View.VISIBLE;
            a.setVisibility(open ? View.VISIBLE : View.GONE);
            chevron.animate().rotation(open ? 180f : 0f).setDuration(150).start();
            androidx.core.view.ViewCompat.setStateDescription(head,
                    getString(open ? R.string.ix_expanded : R.string.ix_collapsed));
        });
        return item;
    }

    private View faqDivider(Context c) {
        View v = new View(c);
        v.setBackgroundColor(ContextCompat.getColor(c, R.color.app_divider));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, UiKit.dp(c, 1));
        lp.setMarginStart(UiKit.dp(c, 16));
        v.setLayoutParams(lp);
        return v;
    }

    private static int aboutIcon(String title) {
        String t = title == null ? "" : title.toLowerCase(java.util.Locale.US);
        if (t.startsWith("about")) {
            return R.drawable.ic_msg_info;
        }
        if (t.contains("safety") || t.contains("standard") || t.contains("verified")) {
            return R.drawable.ic_profile_shield;
        }
        if (t.contains("visitor") || t.contains("office") || t.contains("center") || t.contains("centre")) {
            return R.drawable.ic_location_pin;
        }
        return R.drawable.ic_msg_info;
    }

    private LinearLayout contactForm(Context c) {
        LinearLayout card = UiKit.groupCard(c);
        int pad = UiKit.dp(c, 16);
        card.setPadding(pad, UiKit.dp(c, 12), pad, pad);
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
