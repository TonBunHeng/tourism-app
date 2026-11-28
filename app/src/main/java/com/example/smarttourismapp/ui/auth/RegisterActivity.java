package com.example.smarttourismapp.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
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
import com.example.smarttourismapp.data.repository.AuthRepository;
import com.example.smarttourismapp.model.User;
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

    // Tourism Form Fields
    private TextInputEditText etTourismFirstName, etTourismLastName;
    private TextInputEditText etTourismEmail, etTourismPhone;
    private TextInputLayout tilDateOfBirth;
    private TextInputEditText etDatePicker;
    private TextInputEditText etTourismPassword, etTourismConfirmPassword;

    // Owner Form Fields
    private TextInputEditText etOwnerFirstName, etOwnerLastName, etBusinessOwnerName;
    private TextInputEditText etOwnerPhone, etOwnerEmail;
    private TextInputEditText etStreetAddress, etCity, etStateProvince, etCountry;
    private AutoCompleteTextView actBusinessType;
    private TextInputEditText etOwnerPassword, etOwnerConfirmPassword;

    // Action Buttons
    private MaterialButton btnSignUp;

    private AuthRepository authRepository;
    private CharSequence originalSignUpText;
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

        authRepository = new AuthRepository(this);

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

        // Tourism form
        etTourismFirstName = findViewById(R.id.etTourismFirstName);
        etTourismLastName = findViewById(R.id.etTourismLastName);
        etTourismEmail = findViewById(R.id.etTourismEmail);
        etTourismPhone = findViewById(R.id.etTourismPhone);
        tilDateOfBirth = findViewById(R.id.tilDateOfBirth);
        etDatePicker = findViewById(R.id.etDatePicker);
        etTourismPassword = findViewById(R.id.etTourismPassword);
        etTourismConfirmPassword = findViewById(R.id.etTourismConfirmPassword);

        // Owner form
        etOwnerFirstName = findViewById(R.id.etOwnerFirstName);
        etOwnerLastName = findViewById(R.id.etOwnerLastName);
        etBusinessOwnerName = findViewById(R.id.etBusinessOwnerName);
        etOwnerPhone = findViewById(R.id.etOwnerPhone);
        etOwnerEmail = findViewById(R.id.etOwnerEmail);
        etStreetAddress = findViewById(R.id.etStreetAddress);
        etCity = findViewById(R.id.etCity);
        etStateProvince = findViewById(R.id.etStateProvince);
        etCountry = findViewById(R.id.etCountry);
        actBusinessType = findViewById(R.id.actBusinessType);
        etOwnerPassword = findViewById(R.id.etOwnerPassword);
        etOwnerConfirmPassword = findViewById(R.id.etOwnerConfirmPassword);

        btnSignUp = findViewById(R.id.btnSignUp);
        originalSignUpText = btnSignUp.getText();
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
        btnSignUp.setOnClickListener(v -> attemptRegister());
    }

    private void attemptRegister() {
        if (isTourismSelected) {
            registerTourismUser();
        } else {
            registerBusinessOwner();
        }
    }

    private void registerTourismUser() {
        String firstName = readText(etTourismFirstName);
        String lastName = readText(etTourismLastName);
        String email = readText(etTourismEmail);
        String phone = readText(etTourismPhone);
        String password = etTourismPassword.getText() != null ? etTourismPassword.getText().toString() : "";
        String confirmPassword = etTourismConfirmPassword.getText() != null ? etTourismConfirmPassword.getText().toString() : "";

        if (TextUtils.isEmpty(firstName)) {
            etTourismFirstName.setError("Please enter your first name");
            etTourismFirstName.requestFocus();
            return;
        }
        String fullName = TextUtils.isEmpty(lastName) ? firstName : firstName + " " + lastName;

        if (!validateEmailAndPasswords(etTourismEmail, email, etTourismPassword, password, etTourismConfirmPassword, confirmPassword)) {
            return;
        }

        submitRegistration(fullName, email, password, confirmPassword, phone.isEmpty() ? null : phone, null, "user");
    }

    private void registerBusinessOwner() {
        String firstName = readText(etOwnerFirstName);
        String lastName = readText(etOwnerLastName);
        String bizName = readText(etBusinessOwnerName);
        String phone = readText(etOwnerPhone);
        String email = readText(etOwnerEmail);
        String street = readText(etStreetAddress);
        String city = readText(etCity);
        String province = readText(etStateProvince);
        String country = readText(etCountry);
        String password = etOwnerPassword.getText() != null ? etOwnerPassword.getText().toString() : "";
        String confirmPassword = etOwnerConfirmPassword.getText() != null ? etOwnerConfirmPassword.getText().toString() : "";

        String fullName;
        if (!TextUtils.isEmpty(firstName)) {
            fullName = TextUtils.isEmpty(lastName) ? firstName : firstName + " " + lastName;
        } else if (!TextUtils.isEmpty(bizName)) {
            fullName = bizName;
        } else {
            etOwnerFirstName.setError("Please enter owner name");
            etOwnerFirstName.requestFocus();
            return;
        }

        if (!validateEmailAndPasswords(etOwnerEmail, email, etOwnerPassword, password, etOwnerConfirmPassword, confirmPassword)) {
            return;
        }

        StringBuilder locBuilder = new StringBuilder();
        appendLocationPart(locBuilder, street);
        appendLocationPart(locBuilder, city);
        appendLocationPart(locBuilder, province);
        appendLocationPart(locBuilder, country);
        String location = locBuilder.length() > 0 ? locBuilder.toString() : null;

        submitRegistration(fullName, email, password, confirmPassword, phone.isEmpty() ? null : phone, location, "business_owner");
    }

    private boolean validateEmailAndPasswords(
            TextInputEditText emailField,
            String email,
            TextInputEditText passwordField,
            String password,
            TextInputEditText confirmField,
            String confirmPassword
    ) {
        if (TextUtils.isEmpty(email)) {
            emailField.setError(getString(R.string.auth_error_email_empty));
            emailField.requestFocus();
            return false;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailField.setError(getString(R.string.auth_error_email_invalid));
            emailField.requestFocus();
            return false;
        }
        if (TextUtils.isEmpty(password)) {
            passwordField.setError(getString(R.string.auth_error_password_empty));
            passwordField.requestFocus();
            return false;
        }
        if (password.length() < 6) {
            passwordField.setError(getString(R.string.auth_error_password_short));
            passwordField.requestFocus();
            return false;
        }
        if (TextUtils.isEmpty(confirmPassword)) {
            confirmField.setError(getString(R.string.auth_error_confirm_password_empty));
            confirmField.requestFocus();
            return false;
        }
        if (!password.equals(confirmPassword)) {
            confirmField.setError(getString(R.string.auth_error_password_mismatch));
            confirmField.requestFocus();
            return false;
        }
        return true;
    }

    private void submitRegistration(
            String name,
            String email,
            String password,
            String confirmPassword,
            String phone,
            String location,
            String role
    ) {
        KeyboardUtils.hideKeyboard(getCurrentFocus());
        setLoading(true);

        authRepository.register(name, email, password, confirmPassword, phone, location, role, new AuthRepository.AuthCallback<User>() {
            @Override
            public void onSuccess(User user) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                Toast.makeText(RegisterActivity.this, "Welcome, " + user.getName() + "!", Toast.LENGTH_SHORT).show();

                Class<?> targetActivity = user.isBusinessOwner()
                        ? BusinessMainActivity.class
                        : TravellerMainActivity.class;
                Intent intent = new Intent(RegisterActivity.this, targetActivity);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                Toast.makeText(RegisterActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setLoading(boolean loading) {
        btnSignUp.setEnabled(!loading);
        btnSignUp.setText(loading ? "Creating account..." : originalSignUpText);
    }

    private String readText(TextInputEditText field) {
        return field != null && field.getText() != null ? field.getText().toString().trim() : "";
    }

    private void appendLocationPart(StringBuilder sb, String part) {
        if (!TextUtils.isEmpty(part)) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(part);
        }
    }
}
