package com.example.smarttourismapp.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Patterns;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.CheckBox;
import android.widget.ScrollView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.local.preferences.SessionManager;
import com.example.smarttourismapp.data.repository.AuthRepository;
import com.example.smarttourismapp.model.User;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.traveller.TravellerMainActivity;
import com.example.smarttourismapp.utils.KeyboardUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class SignInActivity extends AppCompatActivity {
    private TextInputLayout emailLayout, passwordLayout;
    private TextInputEditText etEmail, etPassword;
    private CheckBox cbRemember;
    private MaterialButton btnSignIn, btnForgotPassword, btnSignUp, btnGoogle;
    private View layoutSignInLoading;

    private AuthRepository authRepository;
    private GoogleAuthHelper googleAuth;
    private SessionManager sessionManager;
    private CharSequence originalSignInText;
    private boolean isLoading = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_sign_in);
        ScrollView mainScroll = findViewById(R.id.main);
        int baseBottomPadding = mainScroll.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(mainScroll, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            int bottomInset = Math.max(systemBars.bottom, ime.bottom);
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, baseBottomPadding + bottomInset);
            return insets;
        });
        KeyboardUtils.setupFormKeyboardAvoidance(mainScroll);

        authRepository = new AuthRepository(this);
        googleAuth = new GoogleAuthHelper(this, new GoogleAuthHelper.Listener() {
            @Override
            public void onIdToken(@androidx.annotation.NonNull String idToken) {
                signInWithGoogle(idToken);
            }

            @Override
            public void onFailure(String message) {
                setLoading(false);
                if (message != null) {
                    ActionMessage.showError(SignInActivity.this, getString(R.string.auth_msg_sign_in_failed_title), message);
                }
            }
        });
        sessionManager = SessionManager.getInstance(this);

        // Bind to UI by id
        emailLayout = findViewById(R.id.emailLayout);
        passwordLayout = findViewById(R.id.passwordLayout);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        cbRemember = findViewById(R.id.cbRemember);
        btnForgotPassword = findViewById(R.id.btnForgotPassword);
        btnSignIn = findViewById(R.id.btnSignIn);
        layoutSignInLoading = findViewById(R.id.layoutSignInLoading);
        btnSignUp = findViewById(R.id.btnSignUp);
        btnGoogle = findViewById(R.id.btnGoogle);
        originalSignInText = btnSignIn.getText();

        etEmail.addTextChangedListener(clearErrorWatcher(emailLayout));
        etPassword.addTextChangedListener(clearErrorWatcher(passwordLayout));

        if (sessionManager.isRememberMe()) {
            cbRemember.setChecked(true);
            String savedEmail = sessionManager.getSavedEmail();
            if (!savedEmail.isEmpty()) {
                etEmail.setText(savedEmail);
            }
        }

        etPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                etPassword.clearFocus();
                KeyboardUtils.hideKeyboard(etPassword);
                attemptSignIn();
                return true;
            }
            return false;
        });

        // Click on Sign in button
        btnSignIn.setOnClickListener(v -> attemptSignIn());

        // Click on Forgot password button
        btnForgotPassword.setOnClickListener(v ->
                startActivity(new Intent(SignInActivity.this, ForgotPasswordActivity.class)));

        // Click on Sign up button
        btnSignUp.setOnClickListener(v ->
                startActivity(new Intent(SignInActivity.this, RegisterActivity.class)));

        btnGoogle.setOnClickListener(v -> {
            if (isLoading) {
                return;
            }
            if (!GoogleAuthHelper.isConfigured(this)) {
                ActionMessage.showInfo(this, getString(R.string.ix_google_not_configured));
                return;
            }
            setLoading(true);
            googleAuth.start();
        });

        ActionMessage.consumePending(this);
    }

    @Override
    protected void onNewIntent(@androidx.annotation.NonNull Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        ActionMessage.consumePending(this);
    }

    private void attemptSignIn() {
        if (isLoading) {
            return;
        }
        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        String password = etPassword.getText() != null ? etPassword.getText().toString() : "";

        emailLayout.setError(null);
        passwordLayout.setError(null);

        if (TextUtils.isEmpty(email)) {
            emailLayout.setError(getString(R.string.auth_error_email_empty));
            etEmail.requestFocus();
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailLayout.setError(getString(R.string.auth_error_email_invalid));
            etEmail.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(password)) {
            passwordLayout.setError(getString(R.string.auth_error_password_empty));
            etPassword.requestFocus();
            return;
        }

        KeyboardUtils.hideKeyboard(etPassword);
        setLoading(true);

        authRepository.login(email, password, new AuthRepository.AuthCallback<User>() {
            @Override
            public void onSuccess(User user) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                sessionManager.setRememberMe(cbRemember.isChecked(), email);
                openHome(user, email);
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                showSignInError(message);
            }
        });
    }

    private void signInWithGoogle(String idToken) {
        authRepository.googleLogin(idToken, new AuthRepository.AuthCallback<User>() {
            @Override
            public void onSuccess(User user) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                openHome(user, user.getEmail());
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setLoading(false);
                showSignInError(message);
            }
        });
    }

    /** Business owner accounts are not an error: they are pointed to the web Business Hub. */
    private void showSignInError(String message) {
        String businessMessage = getString(R.string.auth_business_account_web);
        if (businessMessage.equals(message)) {
            ActionMessage.showInfo(this, getString(R.string.auth_business_account_title), message);
        } else {
            ActionMessage.showError(this, getString(R.string.auth_msg_sign_in_failed_title), message);
        }
    }

    private void openHome(User user, String fallbackName) {
        String displayName = !TextUtils.isEmpty(user.getName()) ? user.getName() : fallbackName;
        Intent intent = new Intent(SignInActivity.this, TravellerMainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        ActionMessage.putPendingSuccess(
                intent,
                getString(R.string.auth_msg_welcome_back_title),
                getString(R.string.auth_msg_welcome_back_body, displayName)
        );
        startActivity(intent);
        finish();
    }

    private void setLoading(boolean loading) {
        isLoading = loading;
        btnSignIn.setClickable(!loading);
        btnSignIn.setFocusable(!loading);
        btnSignIn.setAlpha(loading ? 0.85f : 1f);
        btnSignIn.setText(loading ? "" : originalSignInText);
        if (layoutSignInLoading != null) {
            layoutSignInLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
        }
        etEmail.setEnabled(!loading);
        etPassword.setEnabled(!loading);
        cbRemember.setEnabled(!loading);
        btnForgotPassword.setEnabled(!loading);
        btnSignUp.setEnabled(!loading);
        btnGoogle.setEnabled(!loading);
    }

    private TextWatcher clearErrorWatcher(TextInputLayout layout) {
        return new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                layout.setError(null);
                layout.setErrorEnabled(false);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        };
    }
}
