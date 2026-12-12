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
import com.example.smarttourismapp.ui.business.BusinessMainActivity;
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
            Class<?> nextActivity;
            if (session.isLoggedIn()) {
                nextActivity = session.isBusinessOwner()
                        ? BusinessMainActivity.class
                        : TravellerMainActivity.class;
            } else {
                nextActivity = OnboardingActivity.class;
            }
            Intent intent = new Intent(SplashActivity.this, nextActivity);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        }, 2000);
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
