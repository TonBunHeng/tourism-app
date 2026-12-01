package com.example.smarttourismapp.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Patterns;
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

public class ForgotPasswordActivity extends AppCompatActivity {

    public static final String EXTRA_EMAIL = "extra_email";
    private static final long SEND_LOADING_DELAY_MS = 400L;

    private TextView tvBack;
    private TextInputLayout tilEmail;
    private TextInputEditText etEmail;
    private MaterialButton btnSend;
    private View layoutSendLoading;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable pendingNavigateRunnable;
    private CharSequence originalSendText;
    private int originalSendMinWidth;
    private boolean isLoading = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_forgot_password);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            int bottomInset = Math.max(systemBars.bottom, ime.bottom);
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, bottomInset);
            return insets;
        });

        NestedScrollView scrollView = findViewById(R.id.scrollForgotPassword);
        KeyboardUtils.setupFormKeyboardAvoidance(scrollView);

        initViews();
        setupActions();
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
        tilEmail = findViewById(R.id.tilEmail);
        etEmail = findViewById(R.id.etEmail);
        btnSend = findViewById(R.id.btnSend);
        layoutSendLoading = findViewById(R.id.layoutSendLoading);
        originalSendText = btnSend.getText();
        originalSendMinWidth = btnSend.getMinWidth();
    }

    private void setupActions() {
        tvBack.setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());

        etEmail.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                tilEmail.setError(null);
                tilEmail.setErrorEnabled(false);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        etEmail.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                etEmail.clearFocus();
                KeyboardUtils.hideKeyboard(etEmail);
                handleSendClick();
                return true;
            }
            return false;
        });

        btnSend.setOnClickListener(v -> handleSendClick());
    }

    private void handleSendClick() {
        if (isLoading) {
            return;
        }
        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";

        if (TextUtils.isEmpty(email)) {
            tilEmail.setError(getString(R.string.auth_error_email_empty));
            etEmail.requestFocus();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError(getString(R.string.auth_error_email_invalid));
            etEmail.requestFocus();
            return;
        }

        KeyboardUtils.hideKeyboard(etEmail);
        setLoading(true);

        pendingNavigateRunnable = () -> {
            pendingNavigateRunnable = null;
            if (isFinishing() || isDestroyed()) {
                return;
            }
            Intent intent = new Intent(ForgotPasswordActivity.this, ResetPasswordActivity.class);
            intent.putExtra(EXTRA_EMAIL, email);
            ActionMessage.putPendingSuccess(
                    intent,
                    getString(R.string.auth_reset_code_sent),
                    getString(R.string.auth_msg_reset_code_body, email)
            );
            startActivity(intent);
        };
        handler.postDelayed(pendingNavigateRunnable, SEND_LOADING_DELAY_MS);
    }

    private void setLoading(boolean loading) {
        isLoading = loading;
        if (loading && btnSend.getWidth() > 0) {
            btnSend.setMinWidth(btnSend.getWidth());
        } else if (!loading) {
            btnSend.setMinWidth(originalSendMinWidth);
        }
        btnSend.setClickable(!loading);
        btnSend.setFocusable(!loading);
        btnSend.setAlpha(loading ? 0.85f : 1f);
        btnSend.setText(loading ? "" : originalSendText);
        if (layoutSendLoading != null) {
            layoutSendLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
        }
        tvBack.setEnabled(!loading);
        etEmail.setEnabled(!loading);
    }
}
