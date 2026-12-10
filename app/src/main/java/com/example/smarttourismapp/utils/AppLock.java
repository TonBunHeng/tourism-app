package com.example.smarttourismapp.utils;

import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.smarttourismapp.R;

/**
 * App lock backed by the phone's own screen lock (PIN, pattern, password or fingerprint). Nothing
 * secret is stored by the app: Android checks the credential and only tells us whether it passed.
 *
 * <p>The lock is asked for on a cold start and whenever the app comes back after more than
 * {@link #GRACE_MS} in the background. State lives in memory, so a killed process locks again.
 */
public final class AppLock {

    /** Short trips out of the app (dialer, browser, a photo picker) don't ask again. */
    private static final long GRACE_MS = 30_000L;

    private static boolean unlocked;
    private static boolean prompting;
    private static long backgroundedAt;

    private AppLock() {
    }

    /** True when the phone has a secure screen lock the app can ask for. */
    public static boolean isAvailable(@NonNull Context c) {
        KeyguardManager km = (KeyguardManager) c.getSystemService(Context.KEYGUARD_SERVICE);
        return km != null && km.isDeviceSecure();
    }

    public static boolean isEnabled(@NonNull Context c) {
        return new ProfilePreferences(c).isAppLockEnabled();
    }

    /** Whether the app should ask for the screen lock now (called from the activity's onStart). */
    public static boolean needsUnlock(@NonNull Context c) {
        if (prompting || !isEnabled(c) || !isAvailable(c)) {
            return false;
        }
        if (!unlocked) {
            return true;
        }
        return backgroundedAt > 0 && SystemClock.elapsedRealtime() - backgroundedAt > GRACE_MS;
    }

    /** The system screen-lock prompt, or null when the phone has no secure lock. */
    @Nullable
    @SuppressWarnings("deprecation") // still supported; the replacement needs androidx.biometric
    public static Intent unlockIntent(@NonNull Context c) {
        KeyguardManager km = (KeyguardManager) c.getSystemService(Context.KEYGUARD_SERVICE);
        if (km == null) {
            return null;
        }
        return km.createConfirmDeviceCredentialIntent(
                c.getString(R.string.ix_app_lock_title), c.getString(R.string.ix_app_lock_desc));
    }

    /** Call just before showing the prompt, so leaving for it doesn't count as backgrounding. */
    public static void setPrompting(boolean value) {
        prompting = value;
    }

    public static void markUnlocked() {
        unlocked = true;
        prompting = false;
        backgroundedAt = 0;
    }

    /** The prompt was dismissed without unlocking: the next start must ask again. */
    public static void markLocked() {
        unlocked = false;
        prompting = false;
        backgroundedAt = 0;
    }

    /** Call from the activity's onStop (not for configuration changes). */
    public static void markBackground() {
        if (!prompting && unlocked) {
            backgroundedAt = SystemClock.elapsedRealtime();
        }
    }

    /** Arriving in the foreground again within the grace period keeps the session unlocked. */
    public static void markForeground() {
        if (unlocked && backgroundedAt > 0 && SystemClock.elapsedRealtime() - backgroundedAt <= GRACE_MS) {
            backgroundedAt = 0;
        }
    }
}
