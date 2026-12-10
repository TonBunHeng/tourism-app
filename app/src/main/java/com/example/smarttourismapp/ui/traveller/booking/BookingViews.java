package com.example.smarttourismapp.ui.traveller.booking;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.traveller.base.UiKit;

/** Small pieces shared by the booking and payment detail screens. */
final class BookingViews {

    private BookingViews() {
    }

    /**
     * "Label   VALUE  [copy]": the value in monospace, ellipsized in the middle, with a button
     * that copies it and confirms with {@code copiedRes}.
     */
    @NonNull
    static View copyRow(@NonNull Fragment owner, @NonNull String label, @NonNull String value,
                        int copyCdRes, int copiedRes) {
        Context c = owner.requireContext();
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = UiKit.dp(c, 12);
        row.setLayoutParams(lp);
        row.addView(UiKit.text(c, label, 12.5f, R.color.traveller_text_hint, false));
        TextView tv = UiKit.text(c, value, 13f, R.color.traveller_text_dark, true);
        tv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        tv.setGravity(Gravity.END);
        tv.setSingleLine(true);
        tv.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        tv.setTextIsSelectable(true);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        vlp.setMarginStart(UiKit.dp(c, 10));
        row.addView(tv, vlp);
        ImageView copy = new ImageView(c);
        copy.setImageResource(R.drawable.ic_chat_copy);
        copy.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(c, R.color.traveller_navy)));
        int p = UiKit.dp(c, 8);
        copy.setPadding(p, p, p, p);
        copy.setContentDescription(c.getString(copyCdRes));
        UiKit.makeTappable(copy, v -> {
            ClipboardManager cm = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null && owner.isAdded()) {
                cm.setPrimaryClip(ClipData.newPlainText(label, value));
                ActionMessage.showSuccess(owner, owner.getString(copiedRes));
            }
        });
        LinearLayout.LayoutParams cpl = new LinearLayout.LayoutParams(UiKit.dp(c, 34), UiKit.dp(c, 34));
        cpl.setMarginStart(UiKit.dp(c, 4));
        row.addView(copy, cpl);
        return row;
    }
}
