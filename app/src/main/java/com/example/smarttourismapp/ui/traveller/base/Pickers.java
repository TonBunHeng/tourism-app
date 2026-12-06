package com.example.smarttourismapp.ui.traveller.base;

import android.content.Context;
import android.text.InputType;
import android.widget.EditText;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointForward;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** Date, time and free-text pickers that hand back API-ready strings. */
public final class Pickers {

    public interface OnText {
        void onText(@NonNull String value);
    }

    private static final String ISO = "yyyy-MM-dd";

    private Pickers() {
    }

    @NonNull
    public static String today() {
        return isoFormat().format(new Date());
    }

    @NonNull
    public static String plusDays(@NonNull String isoDate, int days) {
        try {
            Date d = isoFormat().parse(isoDate);
            if (d != null) {
                return isoFormat().format(new Date(d.getTime() + days * 86_400_000L));
            }
        } catch (ParseException ignored) {
        }
        return isoDate;
    }

    /** Whole days from {@code from} to {@code to}; at least 1. */
    public static int nightsBetween(@NonNull String from, @NonNull String to) {
        try {
            Date a = isoFormat().parse(from);
            Date b = isoFormat().parse(to);
            if (a != null && b != null) {
                return (int) Math.max(1, Math.round((b.getTime() - a.getTime()) / 86_400_000.0));
            }
        } catch (ParseException ignored) {
        }
        return 1;
    }

    private static SimpleDateFormat isoFormat() {
        SimpleDateFormat f = new SimpleDateFormat(ISO, Locale.US);
        f.setTimeZone(TimeZone.getTimeZone("UTC"));
        return f;
    }

    /** Material date picker; {@code futureOnly} blocks past days (bookings). */
    public static void pickDate(@NonNull Fragment host, @NonNull String title, @Nullable String currentIso,
                                boolean futureOnly, @NonNull OnText listener) {
        long selection = MaterialDatePicker.todayInUtcMilliseconds();
        if (currentIso != null && !currentIso.isEmpty()) {
            try {
                Date d = isoFormat().parse(currentIso);
                if (d != null) {
                    selection = d.getTime();
                }
            } catch (ParseException ignored) {
            }
        }
        MaterialDatePicker.Builder<Long> builder = MaterialDatePicker.Builder.datePicker()
                .setTitleText(title)
                .setSelection(selection);
        if (futureOnly) {
            builder.setCalendarConstraints(new CalendarConstraints.Builder()
                    .setValidator(DateValidatorPointForward.from(MaterialDatePicker.todayInUtcMilliseconds()))
                    .build());
        }
        MaterialDatePicker<Long> picker = builder.build();
        picker.addOnPositiveButtonClickListener(ms -> listener.onText(isoFormat().format(new Date(ms))));
        picker.show(host.getChildFragmentManager(), "parity_date");
    }

    /** Material time picker returning "HH:mm". */
    public static void pickTime(@NonNull Fragment host, @NonNull String title, @Nullable String currentHm,
                                @NonNull OnText listener) {
        int hour = 10;
        int minute = 0;
        if (currentHm != null && currentHm.matches("\\d{1,2}:\\d{2}.*")) {
            String[] parts = currentHm.split(":");
            hour = Integer.parseInt(parts[0]);
            minute = Integer.parseInt(parts[1].substring(0, 2));
        }
        MaterialTimePicker picker = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(hour)
                .setMinute(minute)
                .setTitleText(title)
                .build();
        picker.addOnPositiveButtonClickListener(v ->
                listener.onText(String.format(Locale.US, "%02d:%02d", picker.getHour(), picker.getMinute())));
        picker.show(host.getChildFragmentManager(), "parity_time");
    }

    /**
     * Asks for a line or paragraph of text. When {@code required}, an empty answer is
     * rejected and the dialog stays open.
     */
    public static void promptText(@NonNull Context context, @NonNull String title, @Nullable String message,
                                  @Nullable String hint, @Nullable String initial, boolean multiline,
                                  boolean required, @NonNull String confirmLabel, @NonNull OnText listener) {
        int type = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES;
        if (multiline) {
            type |= InputType.TYPE_TEXT_FLAG_MULTI_LINE;
        }
        EditText input = UiKit.input(context, hint, type);
        if (initial != null) {
            input.setText(initial);
            input.setSelection(initial.length());
        }
        FrameLayout wrap = new FrameLayout(context);
        int pad = UiKit.dp(context, 20);
        wrap.setPadding(pad, UiKit.dp(context, 8), pad, 0);
        wrap.addView(input);

        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setTitle(title)
                .setMessage(message)
                .setView(wrap)
                .setNegativeButton(R.string.common_cancel, null)
                .setPositiveButton(confirmLabel, null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String value = input.getText().toString().trim();
                    if (required && value.isEmpty()) {
                        input.setError(context.getString(R.string.parity_error_required));
                        return;
                    }
                    dialog.dismiss();
                    listener.onText(value);
                }));
        dialog.show();
    }

    /** Yes/no confirmation using the app's modern dialog. */
    public static void confirm(@NonNull Context context, @NonNull String title, @NonNull String message,
                               @NonNull String confirmLabel, boolean danger, @NonNull Runnable onConfirm) {
        com.example.smarttourismapp.ui.common.dialog.ModernDialog.showInfoDialog(
                context,
                danger ? R.drawable.ic_msg_warning : R.drawable.ic_msg_info,
                context.getString(danger ? R.string.parity_confirm_eyebrow_danger : R.string.parity_confirm_eyebrow),
                title,
                message,
                null,
                confirmLabel,
                onConfirm,
                context.getString(R.string.common_cancel),
                danger
        );
    }
}
