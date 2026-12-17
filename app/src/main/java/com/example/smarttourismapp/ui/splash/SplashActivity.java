package com.example.smarttourismapp.ui.splash;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.splashscreen.SplashScreen;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.local.preferences.SessionManager;
import com.example.smarttourismapp.data.repository.AuthRepository;
import com.example.smarttourismapp.ui.auth.SignInActivity;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.onboarding.OnboardingActivity;
import com.example.smarttourismapp.ui.traveller.TravellerMainActivity;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SplashScreen.installSplashScreen(this);

        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_splash);
        // The logo arrives where the system splash left it, then rises to make room for the name.
        findViewById(R.id.imageView).animate()
                .translationY(-getResources().getDimension(R.dimen.splash_logo_lift))
                .setDuration(480)
                .setInterpolator(new DecelerateInterpolator())
                .start();
        fadeIn(findViewById(R.id.splashTexts), 120);
        fadeIn(findViewById(R.id.progressSplash), 380);

        // No system-bar padding here: the logo must sit at the exact window center, where the system
        // splash drew it, or it visibly jumps on hand-over. Nothing on this screen reaches the bars.

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            SessionManager session = SessionManager.getInstance(this);
            if (session.isLoggedIn() && session.isBusinessOwner()) {
                // Saved by an older version of the app. Owners use the web Business Hub now.
                signOutBusinessOwner();
                return;
            }
            Class<?> nextActivity;
            if (session.isLoggedIn()) {
                nextActivity = TravellerMainActivity.class;
            } else {
                nextActivity = OnboardingActivity.class;
            }
            Intent intent = new Intent(SplashActivity.this, nextActivity);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        }, 2000);
    }

    private void signOutBusinessOwner() {
        new AuthRepository(this).logout(() -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            Intent intent = new Intent(SplashActivity.this, SignInActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
            ActionMessage.putPendingInfo(
                    intent,
                    getString(R.string.auth_business_account_title),
                    getString(R.string.auth_business_account_web)
            );
            startActivity(intent);
            finish();
        });
    }

    /** Fades a view in while it rises a little into place. */
    private void fadeIn(View view, long delayMs) {
        view.setTranslationY(getResources().getDisplayMetrics().density * 12);
        view.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(delayMs)
                .setDuration(420)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }
}
