package com.example.smarttourismapp.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.inputmethod.EditorInfo;
import android.widget.CheckBox;
import android.widget.ScrollView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.local.preferences.SessionManager;
import com.example.smarttourismapp.data.repository.AuthRepository;
import com.example.smarttourismapp.model.User;
import com.example.smarttourismapp.ui.business.BusinessMainActivity;
import com.example.smarttourismapp.ui.traveller.TravellerMainActivity;
import com.example.smarttourismapp.utils.KeyboardUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public class SignInActivity extends AppCompatActivity {
    private TextInputEditText etEmail, etPassword;
    private CheckBox cbRemember;
    private MaterialButton btnSignIn, btnForgotPassword, btnSignUp, btnFacebook, btnGoogle;

    private AuthRepository authRepository;
    private SessionManager sessionManager;
    private CharSequence originalSignInText;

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
        sessionManager = SessionManager.getInstance(this);

        // Bind to UI by id
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        cbRemember = findViewById(R.id.cbRemember);
        btnForgotPassword = findViewById(R.id.btnForgotPassword);
        btnSignIn = findViewById(R.id.btnSignIn);
        btnSignUp = findViewById(R.id.btnSignUp);
        btnFacebook = findViewById(R.id.btnFacebook);
        btnGoogle = findViewById(R.id.btnGoogle);
        originalSignInText = btnSignIn.getText();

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

        btnFacebook.setOnClickListener(v ->
                Toast.makeText(this, "Facebook login coming soon", Toast.LENGTH_SHORT).show());

        btnGoogle.setOnClickListener(v ->
                Toast.makeText(this, "Google login coming soon", Toast.LENGTH_SHORT).show());
    }

    private void attemptSignIn() {
        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        String password = etPassword.getText() != null ? etPassword.getText().toString() : "";

        if (TextUtils.isEmpty(email)) {
            etEmail.setError(getString(R.string.auth_error_email_empty));
            etEmail.requestFocus();
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError(getString(R.string.auth_error_email_invalid));
            etEmail.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(password)) {
            etPassword.setError(getString(R.string.auth_error_password_empty));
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

                Class<?> target = user.isBusinessOwner()
                        ? BusinessMainActivity.class
                        : TravellerMainActivity.class;
                Intent intent = new Intent(SignInActivity.this, target);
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
                Toast.makeText(SignInActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setLoading(boolean loading) {
        btnSignIn.setEnabled(!loading);
        btnSignIn.setText(loading ? "Signing in..." : originalSignInText);
    }
}
