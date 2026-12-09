package com.example.smarttourismapp.ui.auth;

import android.content.Intent;

import androidx.activity.ComponentActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;

import com.example.smarttourismapp.R;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.common.api.CommonStatusCodes;
import com.google.android.gms.tasks.Task;

/**
 * Native Google Sign-In that yields an ID token for {@code POST travel/auth/google}. The
 * backend's browser redirect/callback routes send users back to the web portal, so the app uses
 * this SDK flow instead. Must be created before the activity is started (registers a result
 * launcher).
 */
@SuppressWarnings("deprecation") // GoogleSignIn still ships in play-services-auth 21 and needs no extra dependency.
public final class GoogleAuthHelper {

    public interface Listener {
        void onIdToken(@NonNull String idToken);

        /** @param message localized reason, or null when the user just closed the picker */
        void onFailure(String message);
    }

    private final ComponentActivity activity;
    private final ActivityResultLauncher<Intent> launcher;

    public GoogleAuthHelper(@NonNull ComponentActivity activity, @NonNull Listener listener) {
        this.activity = activity;
        this.launcher = activity.registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
            Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(result.getData());
            try {
                GoogleSignInAccount account = task.getResult(ApiException.class);
                String token = account != null ? account.getIdToken() : null;
                if (token == null || token.isEmpty()) {
                    listener.onFailure(activity.getString(R.string.ix_google_failed));
                } else {
                    listener.onIdToken(token);
                }
            } catch (ApiException e) {
                if (e.getStatusCode() == CommonStatusCodes.CANCELED || e.getStatusCode() == 12501) {
                    listener.onFailure(null); // closed by the user
                } else if (e.getStatusCode() == CommonStatusCodes.DEVELOPER_ERROR) {
                    listener.onFailure(activity.getString(R.string.ix_google_misconfigured));
                } else {
                    listener.onFailure(activity.getString(R.string.ix_google_failed));
                }
            }
        });
    }

    public static boolean isConfigured(@NonNull ComponentActivity activity) {
        return !activity.getString(R.string.google_web_client_id).trim().isEmpty();
    }

    /** Opens the account picker; always asks which account so switching accounts works. */
    public void start() {
        GoogleSignInOptions options = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(activity.getString(R.string.google_web_client_id).trim())
                .requestEmail()
                .build();
        GoogleSignInClient client = GoogleSignIn.getClient(activity, options);
        client.signOut().addOnCompleteListener(t -> launcher.launch(client.getSignInIntent()));
    }
}
