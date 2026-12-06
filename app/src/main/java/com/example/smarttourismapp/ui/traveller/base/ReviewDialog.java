package com.example.smarttourismapp.ui.traveller.base;

import android.content.Context;
import android.text.InputType;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.example.smarttourismapp.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** Star rating + title + comment dialog for place and business reviews. */
public final class ReviewDialog {

    public interface OnSubmit {
        void onSubmit(int rating, @NonNull String title, @NonNull String comment);
    }

    private ReviewDialog() {
    }

    public static void show(@NonNull Context c, @NonNull String heading, int initialRating,
                            @Nullable String initialTitle, @Nullable String initialComment,
                            @NonNull OnSubmit listener) {
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = UiKit.dp(c, 20);
        root.setPadding(pad, UiKit.dp(c, 4), pad, 0);

        int[] rating = {Math.max(0, Math.min(5, initialRating))};
        LinearLayout stars = new LinearLayout(c);
        stars.setOrientation(LinearLayout.HORIZONTAL);
        stars.setGravity(Gravity.CENTER);
        TextView[] starViews = new TextView[5];
        for (int i = 0; i < 5; i++) {
            final int value = i + 1;
            TextView star = UiKit.text(c, "★", 34f, R.color.traveller_text_hint, false);
            star.setPadding(UiKit.dp(c, 4), 0, UiKit.dp(c, 4), 0);
            star.setContentDescription(c.getResources().getQuantityString(R.plurals.rv_cd_stars, value, value));
            star.setOnClickListener(v -> {
                rating[0] = value;
                paintStars(c, starViews, value);
            });
            starViews[i] = star;
            stars.addView(star);
        }
        paintStars(c, starViews, rating[0]);
        root.addView(stars);

        root.addView(UiKit.label(c, c.getString(R.string.rv_title_label)));
        EditText title = UiKit.input(c, c.getString(R.string.rv_title_hint),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        if (initialTitle != null) {
            title.setText(initialTitle);
        }
        root.addView(title);
        root.addView(UiKit.label(c, c.getString(R.string.rv_comment_label)));
        EditText comment = UiKit.input(c, c.getString(R.string.rv_comment_hint),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        if (initialComment != null) {
            comment.setText(initialComment);
        }
        root.addView(comment);

        android.widget.ScrollView scroll = new android.widget.ScrollView(c);
        scroll.addView(root);

        AlertDialog dialog = new MaterialAlertDialogBuilder(c)
                .setTitle(heading)
                .setView(scroll)
                .setNegativeButton(R.string.common_cancel, null)
                .setPositiveButton(R.string.rv_submit, null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String text = comment.getText().toString().trim();
            if (rating[0] < 1) {
                com.example.smarttourismapp.ui.common.message.ActionMessage.showWarning(c, c.getString(R.string.rv_error_rating));
                return;
            }
            if (text.isEmpty()) {
                comment.setError(c.getString(R.string.parity_error_required));
                return;
            }
            dialog.dismiss();
            listener.onSubmit(rating[0], title.getText().toString().trim(), text);
        }));
        dialog.show();
    }

    private static void paintStars(Context c, TextView[] stars, int rating) {
        int on = androidx.core.content.ContextCompat.getColor(c, R.color.traveller_star);
        int off = androidx.core.content.ContextCompat.getColor(c, R.color.traveller_text_hint);
        for (int i = 0; i < stars.length; i++) {
            stars[i].setTextColor(i < rating ? on : off);
        }
    }
}
