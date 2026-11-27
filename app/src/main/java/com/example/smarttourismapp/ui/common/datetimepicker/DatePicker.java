package com.example.smarttourismapp.ui.common.datetimepicker;

import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.utils.KeyboardUtils;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class DatePicker {

    private final AppCompatActivity activity;
    private final TextInputLayout tilDateOfBirth;
    private final TextInputEditText etDatePicker;

    public DatePicker(
            AppCompatActivity activity,
            TextInputLayout tilDateOfBirth,
            TextInputEditText etDatePicker
    ) {
        this.activity = activity;
        this.tilDateOfBirth = tilDateOfBirth;
        this.etDatePicker = etDatePicker;

        setup();
    }

    private void setup() {

        View.OnClickListener openDatePicker = v -> {
            KeyboardUtils.hideKeyboard(etDatePicker);
            showDatePicker();
        };

        etDatePicker.setOnClickListener(openDatePicker);

        tilDateOfBirth.setEndIconOnClickListener(openDatePicker);
    }

    private void showDatePicker() {

        MaterialDatePicker<Long> datePicker =
                MaterialDatePicker.Builder.datePicker()
                        .setTitleText("Select date of birth")
                        .setSelection(
                                MaterialDatePicker.todayInUtcMilliseconds()
                        )
                        .build();

        datePicker.addOnPositiveButtonClickListener(selection -> {

            Calendar calendar = Calendar.getInstance();
            calendar.setTimeInMillis(selection);

            SimpleDateFormat sdf =
                    new SimpleDateFormat(
                            "dd/MM/yyyy",
                            Locale.getDefault()
                    );

            etDatePicker.setText(
                    sdf.format(calendar.getTime())
            );
        });

        datePicker.show(
                activity.getSupportFragmentManager(),
                "DATE_PICKER"
        );
    }
}