package com.example.smarttourismapp.ui.common.dialog;

import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.text.TextUtils;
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
import androidx.fragment.app.FragmentManager;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.datepicker.MaterialDatePicker;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public final class ModernDialog {

    public interface OnChoiceSelectedListener {
        void onSelected(int index);
    }

    public interface OnCollectionCreatedListener {
        void onCreated(@NonNull String title, @NonNull String subtitle);
    }

    public interface OnDateSelectedListener {
        void onDateSelected(@NonNull String formattedDate);
    }

    public interface OnPasswordSubmitListener {
        void onSubmit(@NonNull String currentPassword, @NonNull String newPassword, @NonNull String confirmPassword);
    }

    private ModernDialog() {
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
        if (subtitle.isEmpty()) {
            tvSubtitle.setVisibility(View.GONE);
        } else {
            tvSubtitle.setVisibility(View.VISIBLE);
            tvSubtitle.setText(subtitle);
        }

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

    public static void showCreateCollectionSheet(
            @NonNull Context context,
            @NonNull OnCollectionCreatedListener listener
    ) {
        BottomSheetDialog sheet = createRoundedBottomSheet(context);
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_modern_create_collection, null);
        sheet.setContentView(view);

        EditText etName = view.findViewById(R.id.etCollectionName);
        EditText etSubtitle = view.findViewById(R.id.etCollectionSubtitle);
        MaterialButton btnCancel = view.findViewById(R.id.btnCreateCancel);
        MaterialButton btnConfirm = view.findViewById(R.id.btnCreateConfirm);

        com.example.smarttourismapp.utils.KeyboardUtils.attachFocusHighlight(etName, etName);
        com.example.smarttourismapp.utils.KeyboardUtils.attachFocusHighlight(etSubtitle, etSubtitle);
        etName.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                etName.setActivated(false);
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
            }
        });

        btnCancel.setOnClickListener(v -> sheet.dismiss());
        btnConfirm.setOnClickListener(v -> {
            String title = etName.getText() == null ? "" : etName.getText().toString().trim();
            String subtitle = etSubtitle.getText() == null ? "" : etSubtitle.getText().toString().trim();
            if (TextUtils.isEmpty(title)) {
                etName.setActivated(true);
                etName.requestFocus();
                ActionMessage.showInWindow(
                        sheet.getWindow(),
                        ActionMessage.Type.ERROR,
                        context.getString(R.string.auth_msg_validation_title),
                        "Please enter a collection name"
                );
                return;
            }
            if (TextUtils.isEmpty(subtitle)) {
                subtitle = "Cambodia Favorites";
            }
            sheet.dismiss();
            listener.onCreated(title, subtitle);
        });

        sheet.show();
    }

    public static void showChangePasswordSheet(
            @NonNull Context context,
            @NonNull OnPasswordSubmitListener listener
    ) {
        BottomSheetDialog sheet = createRoundedBottomSheet(context);
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_modern_change_password, null);
        sheet.setContentView(view);

        EditText etCurrent = view.findViewById(R.id.etCurrentPassword);
        EditText etNew = view.findViewById(R.id.etNewPassword);
        EditText etConfirm = view.findViewById(R.id.etConfirmNewPassword);
        MaterialButton btnCancel = view.findViewById(R.id.btnChangePwdCancel);
        MaterialButton btnConfirm = view.findViewById(R.id.btnChangePwdConfirm);

        com.example.smarttourismapp.utils.KeyboardUtils.attachFocusHighlight(etCurrent, etCurrent);
        com.example.smarttourismapp.utils.KeyboardUtils.attachFocusHighlight(etNew, etNew);
        com.example.smarttourismapp.utils.KeyboardUtils.attachFocusHighlight(etConfirm, etConfirm);

        android.text.TextWatcher clearWatcher = new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                etCurrent.setActivated(false);
                etNew.setActivated(false);
                etConfirm.setActivated(false);
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
            }
        };
        etCurrent.addTextChangedListener(clearWatcher);
        etNew.addTextChangedListener(clearWatcher);
        etConfirm.addTextChangedListener(clearWatcher);

        btnCancel.setOnClickListener(v -> sheet.dismiss());
        btnConfirm.setOnClickListener(v -> {
            String currentPwd = etCurrent.getText() == null ? "" : etCurrent.getText().toString();
            String newPwd = etNew.getText() == null ? "" : etNew.getText().toString();
            String confirmPwd = etConfirm.getText() == null ? "" : etConfirm.getText().toString();

            if (TextUtils.isEmpty(currentPwd)) {
                etCurrent.setActivated(true);
                etCurrent.requestFocus();
                ActionMessage.showInWindow(
                        sheet.getWindow(),
                        ActionMessage.Type.ERROR,
                        context.getString(R.string.auth_msg_validation_title),
                        "Please enter your current password"
                );
                return;
            }
            if (newPwd.length() < 6) {
                etNew.setActivated(true);
                etNew.requestFocus();
                ActionMessage.showInWindow(
                        sheet.getWindow(),
                        ActionMessage.Type.ERROR,
                        context.getString(R.string.auth_msg_validation_title),
                        "New password must be at least 6 characters"
                );
                return;
            }
            if (!newPwd.equals(confirmPwd)) {
                etConfirm.setActivated(true);
                etConfirm.requestFocus();
                ActionMessage.showInWindow(
                        sheet.getWindow(),
                        ActionMessage.Type.ERROR,
                        context.getString(R.string.auth_msg_validation_title),
                        "New password and confirmation do not match"
                );
                return;
            }

            sheet.dismiss();
            listener.onSubmit(currentPwd, newPwd, confirmPwd);
        });

        sheet.show();
    }

    public static void showDatePicker(
            @NonNull FragmentManager fragmentManager,
            @Nullable String currentDob,
            @NonNull OnDateSelectedListener listener
    ) {
        long initialSelection = MaterialDatePicker.todayInUtcMilliseconds();
        if (currentDob != null && !currentDob.trim().isEmpty()) {
            try {
                SimpleDateFormat parser = new SimpleDateFormat("d MMM yyyy", Locale.US);
                parser.setTimeZone(TimeZone.getTimeZone("UTC"));
                Date parsed = parser.parse(currentDob.trim());
                if (parsed != null) {
                    initialSelection = parsed.getTime();
                }
            } catch (Exception ignored) {
            }
        }

        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText("Select Date of Birth")
                .setSelection(initialSelection)
                .build();

        picker.addOnPositiveButtonClickListener(selection -> {
            SimpleDateFormat formatter = new SimpleDateFormat("d MMM yyyy", Locale.US);
            formatter.setTimeZone(TimeZone.getTimeZone("UTC"));
            listener.onDateSelected(formatter.format(new Date(selection)));
        });

        picker.show(fragmentManager, "MODERN_DATE_PICKER");
    }

    @NonNull
    public static BottomSheetDialog createRoundedBottomSheet(@NonNull Context context) {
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
