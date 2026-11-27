package com.example.smarttourismapp.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.widget.NestedScrollView;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.ui.business.BusinessMainActivity;
import com.example.smarttourismapp.ui.common.datetimepicker.DatePicker;
import com.example.smarttourismapp.ui.traveller.TravellerMainActivity;
import com.example.smarttourismapp.utils.KeyboardUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class RegisterActivity extends AppCompatActivity {

    private TextView tvBack;
    private TextView btnTabTourism, btnTabOwner;
    private LinearLayout layoutTourismForm, layoutOwnerForm;

    // Date Picker for Tourism
    private TextInputLayout tilDateOfBirth;
    private TextInputEditText etDatePicker;

    // Business Type Dropdown for Owner
    private AutoCompleteTextView actBusinessType;

    // Action Buttons
    private MaterialButton btnSignUp;
//    private TextView tvSignIn;

    private boolean isTourismSelected = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_register);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            int bottomInset = Math.max(systemBars.bottom, ime.bottom);
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, bottomInset);
            return insets;
        });

        NestedScrollView scrollRegister = findViewById(R.id.scrollRegister);
        KeyboardUtils.setupFormKeyboardAvoidance(scrollRegister);

        initViews();
        setupToggle();
        setupDatePicker();
        setupBusinessTypeDropdown();
        setupActions();
    }

    private void initViews() {
        tvBack = findViewById(R.id.tvBack);
        btnTabTourism = findViewById(R.id.btnTabTourism);
        btnTabOwner = findViewById(R.id.btnTabOwner);
        layoutTourismForm = findViewById(R.id.layoutTourismForm);
        layoutOwnerForm = findViewById(R.id.layoutOwnerForm);

        tilDateOfBirth = findViewById(R.id.tilDateOfBirth);
        etDatePicker = findViewById(R.id.etDatePicker);

        actBusinessType = findViewById(R.id.actBusinessType);

        btnSignUp = findViewById(R.id.btnSignUp);
//        tvSignIn = findViewById(R.id.tvSignIn);
    }

    private void setupToggle() {
        btnTabTourism.setOnClickListener(v -> selectTab(true));
        btnTabOwner.setOnClickListener(v -> selectTab(false));
    }

    private void selectTab(boolean tourism) {
        KeyboardUtils.hideKeyboard(getCurrentFocus());
        isTourismSelected = tourism;

        if (tourism) {
            btnTabTourism.setBackgroundResource(R.drawable.bg_toggle_active);
            btnTabTourism.setTextColor(ContextCompat.getColor(this, R.color.on_primary));

            btnTabOwner.setBackgroundResource(R.drawable.bg_toggle_inactive);
            btnTabOwner.setTextColor(ContextCompat.getColor(this, R.color.text_subdued));

            layoutTourismForm.setVisibility(View.VISIBLE);
            layoutOwnerForm.setVisibility(View.GONE);
        } else {
            btnTabTourism.setBackgroundResource(R.drawable.bg_toggle_inactive);
            btnTabTourism.setTextColor(ContextCompat.getColor(this, R.color.text_subdued));

            btnTabOwner.setBackgroundResource(R.drawable.bg_toggle_active);
            btnTabOwner.setTextColor(ContextCompat.getColor(this, R.color.on_primary));

            layoutTourismForm.setVisibility(View.GONE);
            layoutOwnerForm.setVisibility(View.VISIBLE);
        }
    }

    private void setupDatePicker() {
        new DatePicker(this, tilDateOfBirth, etDatePicker);
    }

    private void setupBusinessTypeDropdown() {
        String[] businessTypes = new String[]{
                "Hotel & Accommodation",
                "Restaurant & Dining",
                "Travel Agency & Tours",
                "Transportation & Rental",
                "Attraction & Entertainment",
                "Souvenir & Local Products",
                "Other"
        };

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                businessTypes
        );
        actBusinessType.setAdapter(adapter);
    }

    private void setupActions() {
        tvBack.setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());

//        tvSignIn.setOnClickListener(v -> {
//            startActivity(new Intent(RegisterActivity.this, SignInActivity.class));
//            finish();
//        });

        btnSignUp.setOnClickListener(v -> {
            Class<?> targetActivity = isTourismSelected
                    ? TravellerMainActivity.class
                    : BusinessMainActivity.class;
            Intent i = new Intent(RegisterActivity.this, targetActivity);
            startActivity(i);
            finish();
        });
    }
}
