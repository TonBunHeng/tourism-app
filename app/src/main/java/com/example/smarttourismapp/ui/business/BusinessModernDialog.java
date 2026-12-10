package com.example.smarttourismapp.ui.business;

import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.repository.BusinessRepository;
import com.example.smarttourismapp.model.BusinessReview;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;

public final class BusinessModernDialog {

    public interface OnChoiceSelectedListener {
        void onSelected(int index);
    }

    public interface OnReplySavedListener {
        void onReplySaved();
    }

    public interface OnSettingsSavedListener {
        void onSaved();
    }

    private BusinessModernDialog() {
    }

    public static void showInfoDialog(
            @NonNull Context context,
            @DrawableRes int iconRes,
            @NonNull String eyebrow,
            @NonNull String title,
            @NonNull String message,
            @Nullable String[] detailLines,
            @NonNull String primaryText,
            @Nullable Runnable onPrimary,
            @Nullable String secondaryText,
            boolean dangerPrimary
    ) {
        Dialog dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_biz_modern_info, null);
        dialog.setContentView(view);

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }

        FrameLayout flIconBg = view.findViewById(R.id.flDialogIconBg);
        ImageView ivIcon = view.findViewById(R.id.ivDialogIcon);
        TextView tvEyebrow = view.findViewById(R.id.tvDialogEyebrow);
        TextView tvTitle = view.findViewById(R.id.tvDialogTitle);
        TextView tvMessage = view.findViewById(R.id.tvDialogMessage);
        LinearLayout llDetails = view.findViewById(R.id.llDialogDetails);
        MaterialButton btnSecondary = view.findViewById(R.id.btnDialogSecondary);
        MaterialButton btnPrimary = view.findViewById(R.id.btnDialogPrimary);

        ivIcon.setImageResource(iconRes);
        tvEyebrow.setText(eyebrow);
        tvTitle.setText(title);
        tvMessage.setText(message);
        btnPrimary.setText(primaryText);

        int accentColor = ContextCompat.getColor(context, R.color.app_dialog_accent);
        int dangerColor = ContextCompat.getColor(context, R.color.app_danger);

        if (dangerPrimary) {
            flIconBg.setBackgroundResource(R.drawable.bg_biz_avatar_soft_red);
            ivIcon.setImageTintList(ColorStateList.valueOf(dangerColor));
            tvEyebrow.setBackgroundResource(R.drawable.bg_biz_complaint_count_pill);
            tvEyebrow.setTextColor(dangerColor);
            btnPrimary.setBackgroundTintList(ColorStateList.valueOf(dangerColor));
        } else {
            ivIcon.setImageTintList(ColorStateList.valueOf(accentColor));
        }

        if (detailLines != null && detailLines.length > 0) {
            llDetails.setVisibility(View.VISIBLE);
            int detailColor = ContextCompat.getColor(context, R.color.app_text_secondary);
            float density = context.getResources().getDisplayMetrics().density;
            for (int i = 0; i < detailLines.length; i++) {
                TextView row = new TextView(context);
                row.setText(detailLines[i]);
                row.setTextColor(detailColor);
                row.setTextSize(13f);
                row.setLineSpacing(Math.round(3 * density), 1f);
                if (i > 0) {
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                    );
                    lp.topMargin = Math.round(8 * density);
                    row.setLayoutParams(lp);
                }
                llDetails.addView(row);
            }
        } else {
            llDetails.setVisibility(View.GONE);
        }

        if (secondaryText != null && !secondaryText.isEmpty()) {
            btnSecondary.setVisibility(View.VISIBLE);
            btnSecondary.setText(secondaryText);
            btnSecondary.setOnClickListener(v -> dialog.dismiss());
        } else {
            btnSecondary.setVisibility(View.GONE);
        }

        btnPrimary.setOnClickListener(v -> {
            dialog.dismiss();
            if (onPrimary != null) {
                onPrimary.run();
            }
        });

        dialog.show();
    }

    public static void showSingleChoiceSheet(
            @NonNull Context context,
            @NonNull String title,
            @NonNull String subtitle,
            @NonNull String[] options,
            @Nullable String[] optionSubtitles,
            int selectedIndex,
            @NonNull OnChoiceSelectedListener listener
    ) {
        BottomSheetDialog sheet = createRoundedBottomSheet(context);
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_biz_single_choice, null);
        sheet.setContentView(view);

        TextView tvTitle = view.findViewById(R.id.tvSheetTitle);
        TextView tvSubtitle = view.findViewById(R.id.tvSheetSubtitle);
        LinearLayout llContainer = view.findViewById(R.id.llChoiceContainer);
        MaterialButton btnClose = view.findViewById(R.id.btnSheetClose);

        tvTitle.setText(title);
        tvSubtitle.setText(subtitle);

        int selectedColor = ContextCompat.getColor(context, R.color.app_dialog_accent);
        int defaultColor = ContextCompat.getColor(context, R.color.traveller_text_dark);

        LayoutInflater inflater = LayoutInflater.from(context);
        for (int i = 0; i < options.length; i++) {
            final int index = i;
            View item = inflater.inflate(R.layout.item_biz_choice_option, llContainer, false);
            TextView tvOptionTitle = item.findViewById(R.id.tvOptionTitle);
            TextView tvOptionSubtitle = item.findViewById(R.id.tvOptionSubtitle);
            ImageView ivCheck = item.findViewById(R.id.ivOptionCheck);

            tvOptionTitle.setText(options[i]);
            if (optionSubtitles != null && i < optionSubtitles.length && optionSubtitles[i] != null) {
                tvOptionSubtitle.setVisibility(View.VISIBLE);
                tvOptionSubtitle.setText(optionSubtitles[i]);
            }

            boolean selected = (i == selectedIndex);
            item.setBackgroundResource(
                    selected
                            ? R.drawable.bg_biz_dialog_option_selected
                            : R.drawable.bg_biz_dialog_option_unselected
            );
            tvOptionTitle.setTextColor(selected ? selectedColor : defaultColor);
            ivCheck.setImageTintList(ColorStateList.valueOf(selectedColor));
            ivCheck.setVisibility(selected ? View.VISIBLE : View.INVISIBLE);

            item.setOnClickListener(v -> {
                sheet.dismiss();
                listener.onSelected(index);
            });

            llContainer.addView(item);
        }

        btnClose.setOnClickListener(v -> sheet.dismiss());
        sheet.show();
    }

    public static void showReviewDetailSheet(
            @NonNull Context context,
            @NonNull BusinessReview review,
            @Nullable OnReplySavedListener listener
    ) {
        BottomSheetDialog sheet = createRoundedBottomSheet(context);
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_biz_review_detail, null);
        sheet.setContentView(view);

        TextView tvInitials = view.findViewById(R.id.tvDetailInitials);
        TextView tvAuthor = view.findViewById(R.id.tvDetailAuthor);
        TextView tvMeta = view.findViewById(R.id.tvDetailMeta);
        TextView tvBranchBadge = view.findViewById(R.id.tvDetailBranchBadge);
        TextView tvCategory = view.findViewById(R.id.tvDetailCategory);
        TextView tvQuote = view.findViewById(R.id.tvDetailQuote);
        EditText etReply = view.findViewById(R.id.etOwnerReply);
        MaterialButton btnCancel = view.findViewById(R.id.btnReplyCancel);
        MaterialButton btnSend = view.findViewById(R.id.btnReplySend);

        tvInitials.setText(review.getInitials());
        tvAuthor.setText(review.getAuthorName());
        tvMeta.setText(context.getString(R.string.biz_review_detail_meta, review.getRating(), review.getTimeAgo()));
        tvCategory.setText(review.getIssueCategory());
        tvQuote.setText(context.getString(R.string.biz_quote_fmt, review.getQuote()));

        if (review.isComplaint()) {
            tvInitials.setBackgroundResource(R.drawable.bg_biz_avatar_soft_red);
            tvInitials.setTextColor(ContextCompat.getColor(context, R.color.app_danger));
            tvBranchBadge.setBackgroundResource(R.drawable.bg_biz_complaint_tag);
            tvBranchBadge.setTextColor(ContextCompat.getColor(context, R.color.biz_complaint_text));
            tvBranchBadge.setText(context.getString(R.string.biz_review_badge_complaint, review.getBranchName()));
        } else {
            tvInitials.setBackgroundResource(R.drawable.bg_biz_avatar_soft_blue);
            tvInitials.setTextColor(ContextCompat.getColor(context, R.color.app_dialog_accent));
            tvBranchBadge.setBackgroundResource(R.drawable.bg_biz_recommendation_tag);
            tvBranchBadge.setTextColor(ContextCompat.getColor(context, R.color.biz_growth_text));
            tvBranchBadge.setText(context.getString(R.string.biz_review_badge_recommended, review.getBranchName()));
        }

        if (review.hasOwnerReply()) {
            etReply.setText(review.getOwnerReply());
            etReply.setSelection(review.getOwnerReply().length());
            btnSend.setText(R.string.biz_review_update_reply);
        }

        com.example.smarttourismapp.utils.KeyboardUtils.attachFocusHighlight(etReply, etReply);
        etReply.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                etReply.setActivated(false);
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
            }
        });

        btnCancel.setOnClickListener(v -> sheet.dismiss());
        btnSend.setOnClickListener(v -> {
            String replyText = etReply.getText().toString().trim();
            if (replyText.isEmpty()) {
                etReply.setActivated(true);
                etReply.requestFocus();
                ActionMessage.showInWindow(
                        sheet.getWindow(),
                        ActionMessage.Type.ERROR,
                        context.getString(R.string.auth_msg_validation_title),
                        context.getString(R.string.biz_review_reply_empty)
                );
                return;
            }
            review.setOwnerReply(replyText);
            sheet.dismiss();
            ActionMessage.showSuccess(context, context.getString(R.string.biz_review_reply_sent, review.getAuthorName()));
            if (listener != null) {
                listener.onReplySaved();
            }
        });

        sheet.show();
    }

    public static void showEditBusinessSettingsSheet(
            @NonNull Context context,
            @Nullable OnSettingsSavedListener listener
    ) {
        BottomSheetDialog sheet = createRoundedBottomSheet(context);
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_biz_settings_edit, null);
        sheet.setContentView(view);

        BusinessRepository repo = BusinessRepository.getInstance();
        EditText etName = view.findViewById(R.id.etBizName);
        EditText etHours = view.findViewById(R.id.etBizHours);
        EditText etLocation = view.findViewById(R.id.etBizLocation);
        TextView chipUsd = view.findViewById(R.id.chipCurrencyUsd);
        TextView chipKhr = view.findViewById(R.id.chipCurrencyKhr);
        MaterialButton btnCancel = view.findViewById(R.id.btnSettingsCancel);
        MaterialButton btnSave = view.findViewById(R.id.btnSettingsSave);

        com.example.smarttourismapp.utils.KeyboardUtils.attachFocusHighlight(etName, etName);
        com.example.smarttourismapp.utils.KeyboardUtils.attachFocusHighlight(etHours, etHours);
        com.example.smarttourismapp.utils.KeyboardUtils.attachFocusHighlight(etLocation, etLocation);
        attachClearActivatedWatcher(etName);
        attachClearActivatedWatcher(etHours);
        attachClearActivatedWatcher(etLocation);

        etName.setText(repo.getBusinessName(context));
        etHours.setText(repo.getOperatingHours(context));
        etLocation.setText(repo.getLocation(context));

        final String[] selectedCurrency = new String[]{repo.getCurrency(context)};
        updateCurrencyChips(context, chipUsd, chipKhr, selectedCurrency[0]);

        chipUsd.setOnClickListener(v -> {
            selectedCurrency[0] = "USD ($)";
            updateCurrencyChips(context, chipUsd, chipKhr, selectedCurrency[0]);
        });
        chipKhr.setOnClickListener(v -> {
            selectedCurrency[0] = "KHR (៛)";
            updateCurrencyChips(context, chipUsd, chipKhr, selectedCurrency[0]);
        });

        btnCancel.setOnClickListener(v -> sheet.dismiss());
        btnSave.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            String hours = etHours.getText().toString().trim();
            String location = etLocation.getText().toString().trim();

            EditText firstEmpty = null;
            if (name.isEmpty()) {
                etName.setActivated(true);
                firstEmpty = etName;
            }
            if (hours.isEmpty()) {
                etHours.setActivated(true);
                if (firstEmpty == null) firstEmpty = etHours;
            }
            if (location.isEmpty()) {
                etLocation.setActivated(true);
                if (firstEmpty == null) firstEmpty = etLocation;
            }

            if (firstEmpty != null) {
                firstEmpty.requestFocus();
                ActionMessage.showInWindow(
                        sheet.getWindow(),
                        ActionMessage.Type.ERROR,
                        context.getString(R.string.auth_msg_validation_title),
                        context.getString(R.string.biz_settings_fields_required)
                );
                return;
            }

            repo.saveBusinessSettings(context, name, hours, location, selectedCurrency[0]);
            sheet.dismiss();
            ActionMessage.showSuccess(context, context.getString(R.string.biz_settings_saved));
            if (listener != null) {
                listener.onSaved();
            }
        });

        sheet.show();
    }

    private static void attachClearActivatedWatcher(@NonNull EditText editText) {
        editText.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                editText.setActivated(false);
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
            }
        });
    }

    private static void updateCurrencyChips(
            @NonNull Context context,
            TextView chipUsd,
            TextView chipKhr,
            String currency
    ) {
        boolean isUsd = currency.startsWith("USD");
        int selectedColor = ContextCompat.getColor(context, R.color.app_dialog_accent);
        int unselectedColor = ContextCompat.getColor(context, R.color.app_text_secondary);

        chipUsd.setBackgroundResource(
                isUsd ? R.drawable.bg_biz_dialog_option_selected : R.drawable.bg_biz_dialog_option_unselected
        );
        chipUsd.setTextColor(isUsd ? selectedColor : unselectedColor);

        chipKhr.setBackgroundResource(
                !isUsd ? R.drawable.bg_biz_dialog_option_selected : R.drawable.bg_biz_dialog_option_unselected
        );
        chipKhr.setTextColor(!isUsd ? selectedColor : unselectedColor);
    }

    @NonNull
    private static BottomSheetDialog createRoundedBottomSheet(@NonNull Context context) {
        BottomSheetDialog sheet = new BottomSheetDialog(context);
        sheet.setOnShowListener(dialogInterface -> {
            View bottomSheet = sheet.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (bottomSheet != null) {
                bottomSheet.setBackgroundColor(Color.TRANSPARENT);
                BottomSheetBehavior<View> behavior = BottomSheetBehavior.from(bottomSheet);
                behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
                behavior.setSkipCollapsed(true);
            }
        });
        return sheet;
    }
}
