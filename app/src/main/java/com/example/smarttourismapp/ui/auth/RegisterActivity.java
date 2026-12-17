package com.example.smarttourismapp.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Patterns;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.widget.NestedScrollView;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.repository.AuthRepository;
import com.example.smarttourismapp.model.User;
import com.example.smarttourismapp.ui.common.datetimepicker.DatePicker;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.traveller.TravellerMainActivity;
import com.example.smarttourismapp.utils.KeyboardUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class RegisterActivity extends AppCompatActivity {

    private TextView tvBack;
    private NestedScrollView scrollRegister;

    // Tourism Form Fields
    private TextInputLayout tilTourismFirstName, tilTourismEmail, tilDateOfBirth;
    private TextInputLayout tilTourismPassword, tilTourismConfirmPassword;
    private TextInputEditText etTourismFirstName, etTourismLastName;
    private TextInputEditText etTourismEmail, etTourismPhone;
    private TextInputEditText etDatePicker;
    private TextInputEditText etTourismPassword, etTourismConfirmPassword;

    // Action Buttons
    private MaterialButton btnSignUp;
    private View layoutSignUpLoading;

    private AuthRepository authRepository;
    private CharSequence originalSignUpText;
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
        setupDatePicker();
        setupErrorWatchers();
        setupActions();
    }

    private void initViews() {
        tvBack = findViewById(R.id.tvBack);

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

        btnSignUp = findViewById(R.id.btnSignUp);
        layoutSignUpLoading = findViewById(R.id.layoutSignUpLoading);
        originalSignUpText = btnSignUp.getText();
    }

    private void setupDatePicker() {
        new DatePicker(this, tilDateOfBirth, etDatePicker);
    }

    private void setupErrorWatchers() {
        attachClearErrorWatcher(etTourismFirstName, tilTourismFirstName);
        attachClearErrorWatcher(etTourismEmail, tilTourismEmail);
        attachClearErrorWatcher(etTourismPassword, tilTourismPassword);
        attachClearErrorWatcher(etTourismConfirmPassword, tilTourismConfirmPassword);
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
    }

    private void attemptRegister() {
        if (isLoading) {
            return;
        }
        registerTourismUser();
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

        submitRegistration(fullName, email, password, confirmPassword, phone.isEmpty() ? null : phone, null);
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
    }

    private void submitRegistration(
            String name,
            String email,
            String password,
            String confirmPassword,
            String phone,
            String location
    ) {
        KeyboardUtils.hideKeyboard(getCurrentFocus());
        setLoading(true);

        // The mobile app is for travellers only; business owners sign up on the web Business Hub.
        authRepository.register(name, email, password, confirmPassword, phone, location, "user", new AuthRepository.AuthCallback<User>() {
            @Override
            public void onSuccess(User user) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);

                String displayName = !TextUtils.isEmpty(user.getName()) ? user.getName() : name;
                Intent intent = new Intent(RegisterActivity.this, TravellerMainActivity.class);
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

        etTourismFirstName.setEnabled(!loading);
        etTourismLastName.setEnabled(!loading);
        etTourismEmail.setEnabled(!loading);
        etTourismPhone.setEnabled(!loading);
        etDatePicker.setEnabled(!loading);
        etTourismPassword.setEnabled(!loading);
        etTourismConfirmPassword.setEnabled(!loading);
    }

    private String readText(TextInputEditText field) {
        return field != null && field.getText() != null ? field.getText().toString().trim() : "";
    }
}
