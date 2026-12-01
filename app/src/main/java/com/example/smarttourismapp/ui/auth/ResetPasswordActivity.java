package com.example.smarttourismapp.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.widget.NestedScrollView;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.utils.KeyboardUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class ResetPasswordActivity extends AppCompatActivity {

    private static final long RESET_LOADING_DELAY_MS = 400L;

    private TextView tvBack;
    private TextInputLayout tilNewPassword, tilConfirmPassword;
    private TextInputEditText etNewPassword, etConfirmPassword;
    private MaterialButton btnSetNewPassword;
    private View layoutResetLoading;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable pendingNavigateRunnable;
    private CharSequence originalResetText;
    private int originalResetMinWidth;
    private boolean isLoading = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_reset_password);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            int bottomInset = Math.max(systemBars.bottom, ime.bottom);
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, bottomInset);
            return insets;
        });

        NestedScrollView scrollView = findViewById(R.id.scrollResetPassword);
        KeyboardUtils.setupFormKeyboardAvoidance(scrollView);

        initViews();
        setupActions();
        ActionMessage.consumePending(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (pendingNavigateRunnable == null && isLoading) {
            setLoading(false);
        }
    }

    @Override
    protected void onDestroy() {
        if (pendingNavigateRunnable != null) {
            handler.removeCallbacks(pendingNavigateRunnable);
            pendingNavigateRunnable = null;
        }
        super.onDestroy();
    }

    private void initViews() {
        tvBack = findViewById(R.id.tvBack);
        tilNewPassword = findViewById(R.id.tilNewPassword);
        tilConfirmPassword = findViewById(R.id.tilConfirmPassword);
        etNewPassword = findViewById(R.id.etNewPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        btnSetNewPassword = findViewById(R.id.btnSetNewPassword);
        layoutResetLoading = findViewById(R.id.layoutResetLoading);
        originalResetText = btnSetNewPassword.getText();
        originalResetMinWidth = btnSetNewPassword.getMinWidth();
    }

    private void setupActions() {
        tvBack.setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());

        etNewPassword.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                tilNewPassword.setError(null);
                tilNewPassword.setErrorEnabled(false);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        etConfirmPassword.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                tilConfirmPassword.setError(null);
                tilConfirmPassword.setErrorEnabled(false);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        etConfirmPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                etConfirmPassword.clearFocus();
                KeyboardUtils.hideKeyboard(etConfirmPassword);
                handleResetPassword();
                return true;
            }
            return false;
        });

        btnSetNewPassword.setOnClickListener(v -> handleResetPassword());
    }

    private void handleResetPassword() {
        if (isLoading) {
            return;
        }
        String newPassword = etNewPassword.getText() != null ? etNewPassword.getText().toString() : "";
        String confirmPassword = etConfirmPassword.getText() != null ? etConfirmPassword.getText().toString() : "";

        if (TextUtils.isEmpty(newPassword)) {
            tilNewPassword.setError(getString(R.string.auth_error_password_empty));
            etNewPassword.requestFocus();
            return;
        }

        if (newPassword.length() < 6) {
            tilNewPassword.setError(getString(R.string.auth_error_password_short));
            etNewPassword.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(confirmPassword)) {
            tilConfirmPassword.setError(getString(R.string.auth_error_confirm_password_empty));
            etConfirmPassword.requestFocus();
            return;
        }

        if (!newPassword.equals(confirmPassword)) {
            tilConfirmPassword.setError(getString(R.string.auth_error_password_mismatch));
            etConfirmPassword.requestFocus();
            return;
        }

        KeyboardUtils.hideKeyboard(etConfirmPassword);
        setLoading(true);

        pendingNavigateRunnable = () -> {
            pendingNavigateRunnable = null;
            if (isFinishing() || isDestroyed()) {
                return;
            }
            Intent intent = new Intent(ResetPasswordActivity.this, SignInActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            ActionMessage.putPendingSuccess(
                    intent,
                    getString(R.string.auth_msg_password_updated_title),
                    getString(R.string.auth_password_reset_success)
            );
            startActivity(intent);
            finish();
        };
        handler.postDelayed(pendingNavigateRunnable, RESET_LOADING_DELAY_MS);
    }

    private void setLoading(boolean loading) {
        isLoading = loading;
        if (loading && btnSetNewPassword.getWidth() > 0) {
            btnSetNewPassword.setMinWidth(btnSetNewPassword.getWidth());
        } else if (!loading) {
            btnSetNewPassword.setMinWidth(originalResetMinWidth);
        }
        btnSetNewPassword.setClickable(!loading);
        btnSetNewPassword.setFocusable(!loading);
        btnSetNewPassword.setAlpha(loading ? 0.85f : 1f);
        btnSetNewPassword.setText(loading ? "" : originalResetText);
        if (layoutResetLoading != null) {
            layoutResetLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
        }
        tvBack.setEnabled(!loading);
        etNewPassword.setEnabled(!loading);
        etConfirmPassword.setEnabled(!loading);
    }
}
