package com.example.smarttourismapp.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Patterns;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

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
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.traveller.TravellerMainActivity;
import com.example.smarttourismapp.utils.KeyboardUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class RegisterActivity extends AppCompatActivity {

    private TextView tvBack;
    private TextView btnTabTourism, btnTabOwner;
    private LinearLayout layoutTourismForm, layoutOwnerForm;
    private NestedScrollView scrollRegister;

    // Tourism Form Fields
    private TextInputLayout tilTourismFirstName, tilTourismEmail, tilDateOfBirth;
    private TextInputLayout tilTourismPassword, tilTourismConfirmPassword;
    private TextInputEditText etTourismFirstName, etTourismLastName;
    private TextInputEditText etTourismEmail, etTourismPhone;
    private TextInputEditText etDatePicker;
    private TextInputEditText etTourismPassword, etTourismConfirmPassword;

    // Owner Form Fields
    private TextInputLayout tilOwnerFirstName, tilOwnerEmail, tilBusinessType;
    private TextInputLayout tilOwnerPassword, tilOwnerConfirmPassword;
    private TextInputEditText etOwnerFirstName, etOwnerLastName, etBusinessOwnerName;
    private TextInputEditText etOwnerPhone, etOwnerEmail;
    private TextInputEditText etStreetAddress, etCity, etStateProvince, etCountry;
    private AutoCompleteTextView actBusinessType;
    private TextInputEditText etOwnerPassword, etOwnerConfirmPassword;

    // Action Buttons
    private MaterialButton btnSignUp;
    private View layoutSignUpLoading;

    private AuthRepository authRepository;
    private CharSequence originalSignUpText;
    private boolean isTourismSelected = true;
    private boolean isLoading = false;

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

        scrollRegister = findViewById(R.id.scrollRegister);
        KeyboardUtils.setupFormKeyboardAvoidance(scrollRegister);

        authRepository = new AuthRepository(this);

        initViews();
        setupToggle();
        setupDatePicker();
        setupBusinessTypeDropdown();
        setupErrorWatchers();
        setupActions();
    }

    private void initViews() {
        tvBack = findViewById(R.id.tvBack);
        btnTabTourism = findViewById(R.id.btnTabTourism);
        btnTabOwner = findViewById(R.id.btnTabOwner);
        layoutTourismForm = findViewById(R.id.layoutTourismForm);
        layoutOwnerForm = findViewById(R.id.layoutOwnerForm);

        // Tourism form
        tilTourismFirstName = findViewById(R.id.tilTourismFirstName);
        tilTourismEmail = findViewById(R.id.tilTourismEmail);
        tilDateOfBirth = findViewById(R.id.tilDateOfBirth);
        tilTourismPassword = findViewById(R.id.tilTourismPassword);
        tilTourismConfirmPassword = findViewById(R.id.tilTourismConfirmPassword);

        etTourismFirstName = findViewById(R.id.etTourismFirstName);
        etTourismLastName = findViewById(R.id.etTourismLastName);
        etTourismEmail = findViewById(R.id.etTourismEmail);
        etTourismPhone = findViewById(R.id.etTourismPhone);
        etDatePicker = findViewById(R.id.etDatePicker);
        etTourismPassword = findViewById(R.id.etTourismPassword);
        etTourismConfirmPassword = findViewById(R.id.etTourismConfirmPassword);

        // Owner form
        tilOwnerFirstName = findViewById(R.id.tilOwnerFirstName);
        tilOwnerEmail = findViewById(R.id.tilOwnerEmail);
        tilBusinessType = findViewById(R.id.tilBusinessType);
        tilOwnerPassword = findViewById(R.id.tilOwnerPassword);
        tilOwnerConfirmPassword = findViewById(R.id.tilOwnerConfirmPassword);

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
        layoutSignUpLoading = findViewById(R.id.layoutSignUpLoading);
        originalSignUpText = btnSignUp.getText();
    }

    private void setupToggle() {
        btnTabTourism.setOnClickListener(v -> selectTab(true));
        btnTabOwner.setOnClickListener(v -> selectTab(false));
    }

    private void selectTab(boolean tourism) {
        if (isLoading) {
            return;
        }
        KeyboardUtils.hideKeyboard(getCurrentFocus());
        clearAllErrors();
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

        View.OnClickListener showDropdown = v -> {
            KeyboardUtils.hideKeyboard(getCurrentFocus());
            clearTilError(tilBusinessType);
            actBusinessType.showDropDown();
        };
        actBusinessType.setOnClickListener(showDropdown);
        tilBusinessType.setEndIconOnClickListener(showDropdown);
    }

    private void setupErrorWatchers() {
        attachClearErrorWatcher(etTourismFirstName, tilTourismFirstName);
        attachClearErrorWatcher(etTourismEmail, tilTourismEmail);
        attachClearErrorWatcher(etTourismPassword, tilTourismPassword);
        attachClearErrorWatcher(etTourismConfirmPassword, tilTourismConfirmPassword);

        attachClearErrorWatcher(etOwnerFirstName, tilOwnerFirstName);
        attachClearErrorWatcher(etBusinessOwnerName, tilOwnerFirstName);
        attachClearErrorWatcher(etOwnerEmail, tilOwnerEmail);
        attachClearErrorWatcher(etOwnerPassword, tilOwnerPassword);
        attachClearErrorWatcher(etOwnerConfirmPassword, tilOwnerConfirmPassword);
    }

    private void attachClearErrorWatcher(EditText editText, TextInputLayout til) {
        editText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                clearTilError(til);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void setupActions() {
        tvBack.setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        // Opened from SignInActivity, which is still underneath.
        findViewById(R.id.btnGoToSignIn).setOnClickListener(v -> finish());
        btnSignUp.setOnClickListener(v -> attemptRegister());

        etTourismConfirmPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptRegister();
                return true;
            }
            return false;
        });

        etOwnerConfirmPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptRegister();
                return true;
            }
            return false;
        });
    }

    private void attemptRegister() {
        if (isLoading) {
            return;
        }
        if (isTourismSelected) {
            registerTourismUser();
        } else {
            registerBusinessOwner();
        }
    }

    private void registerTourismUser() {
        clearAllErrors();
        String firstName = readText(etTourismFirstName);
        String lastName = readText(etTourismLastName);
        String email = readText(etTourismEmail);
        String phone = readText(etTourismPhone);
        String password = etTourismPassword.getText() != null ? etTourismPassword.getText().toString() : "";
        String confirmPassword = etTourismConfirmPassword.getText() != null ? etTourismConfirmPassword.getText().toString() : "";

        if (TextUtils.isEmpty(firstName)) {
            showFieldError(tilTourismFirstName, etTourismFirstName, "Please enter your first name");
            return;
        }
        String fullName = TextUtils.isEmpty(lastName) ? firstName : firstName + " " + lastName;

        if (!validateEmailAndPasswords(
                tilTourismEmail, etTourismEmail, email,
                tilTourismPassword, etTourismPassword, password,
                tilTourismConfirmPassword, etTourismConfirmPassword, confirmPassword
        )) {
            return;
        }

        submitRegistration(fullName, email, password, confirmPassword, phone.isEmpty() ? null : phone, null, "user");
    }

    private void registerBusinessOwner() {
        clearAllErrors();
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
            showFieldError(tilOwnerFirstName, etOwnerFirstName, "Please enter owner name");
            return;
        }

        if (!validateEmailAndPasswords(
                tilOwnerEmail, etOwnerEmail, email,
                tilOwnerPassword, etOwnerPassword, password,
                tilOwnerConfirmPassword, etOwnerConfirmPassword, confirmPassword
        )) {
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
            TextInputLayout emailLayout,
            TextInputEditText emailField,
            String email,
            TextInputLayout passwordLayout,
            TextInputEditText passwordField,
            String password,
            TextInputLayout confirmLayout,
            TextInputEditText confirmField,
            String confirmPassword
    ) {
        if (TextUtils.isEmpty(email)) {
            showFieldError(emailLayout, emailField, getString(R.string.auth_error_email_empty));
            return false;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            showFieldError(emailLayout, emailField, getString(R.string.auth_error_email_invalid));
            return false;
        }
        if (TextUtils.isEmpty(password)) {
            showFieldError(passwordLayout, passwordField, getString(R.string.auth_error_password_empty));
            return false;
        }
        if (password.length() < 6) {
            showFieldError(passwordLayout, passwordField, getString(R.string.auth_error_password_short));
            return false;
        }
        if (TextUtils.isEmpty(confirmPassword)) {
            showFieldError(confirmLayout, confirmField, getString(R.string.auth_error_confirm_password_empty));
            return false;
        }
        if (!password.equals(confirmPassword)) {
            showFieldError(confirmLayout, confirmField, getString(R.string.auth_error_password_mismatch));
            return false;
        }
        return true;
    }

    private void showFieldError(TextInputLayout til, View field, String error) {
        til.setErrorEnabled(true);
        til.setError(error);
        field.requestFocus();
        scrollRegister.post(() -> KeyboardUtils.ensureViewVisible(scrollRegister, til));
    }

    private void clearTilError(TextInputLayout til) {
        if (til != null && til.getError() != null) {
            til.setError(null);
            til.setErrorEnabled(false);
        }
    }

    private void clearAllErrors() {
        clearTilError(tilTourismFirstName);
        clearTilError(tilTourismEmail);
        clearTilError(tilTourismPassword);
        clearTilError(tilTourismConfirmPassword);
        clearTilError(tilOwnerFirstName);
        clearTilError(tilOwnerEmail);
        clearTilError(tilBusinessType);
        clearTilError(tilOwnerPassword);
        clearTilError(tilOwnerConfirmPassword);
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

                String displayName = !TextUtils.isEmpty(user.getName()) ? user.getName() : name;
                Class<?> targetActivity = user.isBusinessOwner()
                        ? BusinessMainActivity.class
                        : TravellerMainActivity.class;
                Intent intent = new Intent(RegisterActivity.this, targetActivity);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                ActionMessage.putPendingSuccess(
                        intent,
                        getString(R.string.auth_msg_account_created_title),
                        getString(R.string.auth_msg_account_created_body, displayName)
                );
                startActivity(intent);
                finish();
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                ActionMessage.showError(
                        RegisterActivity.this,
                        getString(R.string.auth_msg_register_failed_title),
                        message
                );
            }
        });
    }

    private void setLoading(boolean loading) {
        isLoading = loading;
        btnSignUp.setClickable(!loading);
        btnSignUp.setFocusable(!loading);
        btnSignUp.setAlpha(loading ? 0.85f : 1f);
        btnSignUp.setText(loading ? "" : originalSignUpText);
        if (layoutSignUpLoading != null) {
            layoutSignUpLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
        }
        tvBack.setEnabled(!loading);
        findViewById(R.id.btnGoToSignIn).setEnabled(!loading);
        btnTabTourism.setEnabled(!loading);
        btnTabOwner.setEnabled(!loading);

        etTourismFirstName.setEnabled(!loading);
        etTourismLastName.setEnabled(!loading);
        etTourismEmail.setEnabled(!loading);
        etTourismPhone.setEnabled(!loading);
        etDatePicker.setEnabled(!loading);
        etTourismPassword.setEnabled(!loading);
        etTourismConfirmPassword.setEnabled(!loading);

        etOwnerFirstName.setEnabled(!loading);
        etOwnerLastName.setEnabled(!loading);
        etBusinessOwnerName.setEnabled(!loading);
        etOwnerPhone.setEnabled(!loading);
        etOwnerEmail.setEnabled(!loading);
        etStreetAddress.setEnabled(!loading);
        etCity.setEnabled(!loading);
        etStateProvince.setEnabled(!loading);
        etCountry.setEnabled(!loading);
        actBusinessType.setEnabled(!loading);
        etOwnerPassword.setEnabled(!loading);
        etOwnerConfirmPassword.setEnabled(!loading);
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
