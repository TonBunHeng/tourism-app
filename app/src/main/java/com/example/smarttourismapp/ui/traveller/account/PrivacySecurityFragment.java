package com.example.smarttourismapp.ui.traveller.account;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.local.preferences.SessionManager;
import com.example.smarttourismapp.data.remote.ApiClient;
import com.example.smarttourismapp.data.remote.JsonCall;
import com.example.smarttourismapp.model.User;
import com.example.smarttourismapp.ui.common.message.ActionMessage;
import com.example.smarttourismapp.ui.traveller.TravellerSettingsFragment;
import com.example.smarttourismapp.ui.traveller.base.TravellerNav;
import com.example.smarttourismapp.utils.Json;
import com.example.smarttourismapp.ui.traveller.base.UiKit;
import com.example.smarttourismapp.utils.AppLock;
import com.example.smarttourismapp.utils.ProfilePreferences;
import com.google.gson.JsonObject;

/**
 * Privacy &amp; Security: change password, app-lock status, the signed-in email, the legal links
 * from {@code GET travel/settings} and the account deletion request.
 */
public class PrivacySecurityFragment extends Fragment {

    public static PrivacySecurityFragment newInstance() {
        return new PrivacySecurityFragment();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_privacy_security, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                requireActivity().getOnBackPressedDispatcher().onBackPressed());
        view.findViewById(R.id.rowChangePassword).setOnClickListener(v -> PasswordChange.start(this));
        view.findViewById(R.id.rowAppLock).setOnClickListener(v ->
                TravellerNav.push(this, new TravellerSettingsFragment()));
        view.findViewById(R.id.rowDeletion).setOnClickListener(v ->
                TravellerNav.pushSignedIn(this, DeletionRequestFragment.newInstance()));
        bindAccount(view);
        loadLegalLinks(view);
    }

    @Override
    public void onResume() {
        super.onResume();
        View view = getView();
        if (view != null) {
            bindAccount(view); // app lock may have changed in Settings
        }
    }

    private void bindAccount(@NonNull View view) {
        // Only "on" when it is really enforced: the phone also needs a screen lock.
        boolean appLock = new ProfilePreferences(requireContext()).isAppLockEnabled()
                && AppLock.isAvailable(requireContext());
        TextView lockValue = view.findViewById(R.id.tvAppLockValue);
        lockValue.setText(appLock ? R.string.ix_state_on : R.string.ix_state_off);
        UiKit.stylePill(lockValue, appLock ? UiKit.Tone.SUCCESS : UiKit.Tone.NEUTRAL);

        // The signed-in account's email, never a stored default.
        User user = SessionManager.getInstance(requireContext()).isLoggedIn()
                ? SessionManager.getInstance(requireContext()).getUser() : null;
        String email = user != null ? user.getEmail() : null;
        boolean hasEmail = email != null && !email.trim().isEmpty();
        view.findViewById(R.id.rowAccountEmail).setVisibility(hasEmail ? View.VISIBLE : View.GONE);
        view.findViewById(R.id.dividerEmail).setVisibility(hasEmail ? View.VISIBLE : View.GONE);
        if (hasEmail) {
            ((TextView) view.findViewById(R.id.tvAccountEmail)).setText(email.trim());
        }
    }

    /** Privacy policy and terms URLs come from the public settings; rows stay hidden without them. */
    private void loadLegalLinks(@NonNull View view) {
        JsonCall.enqueue(this, ApiClient.getTravelApi().getPublicSettings(), new JsonCall.Result() {
            @Override
            public void onSuccess(@NonNull JsonObject body) {
                JsonObject legal = Json.obj(JsonCall.dataObject(body), "legal");
                String privacy = Json.str(legal, "privacy_url");
                String terms = Json.str(legal, "terms_url");
                boolean hasPrivacy = isWebUrl(privacy);
                boolean hasTerms = isWebUrl(terms);
                bindLink(view, R.id.rowPrivacyPolicy, hasPrivacy, privacy);
                bindLink(view, R.id.rowTerms, hasTerms, terms);
                view.findViewById(R.id.dividerTerms).setVisibility(hasPrivacy && hasTerms ? View.VISIBLE : View.GONE);
                int legalVisibility = hasPrivacy || hasTerms ? View.VISIBLE : View.GONE;
                view.findViewById(R.id.tvSectionLegal).setVisibility(legalVisibility);
                view.findViewById(R.id.cardLegal).setVisibility(legalVisibility);
            }

            @Override
            public void onError(@NonNull String message) {
                // The deletion row still works; the policies just can't be linked right now.
            }
        });
    }

    private void bindLink(@NonNull View view, int rowId, boolean show, @Nullable String url) {
        View row = view.findViewById(rowId);
        row.setVisibility(show ? View.VISIBLE : View.GONE);
        if (show) {
            row.setOnClickListener(v -> openUrl(url));
        }
    }

    private void openUrl(@Nullable String url) {
        if (!isWebUrl(url)) {
            ActionMessage.showInfo(this, getString(R.string.ix_privacy_links_unavailable));
            return;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException e) {
            ActionMessage.showInfo(this, getString(R.string.parity_no_app));
        }
    }

    static boolean isWebUrl(@Nullable String url) {
        if (url == null) {
            return false;
        }
        String u = url.trim().toLowerCase(java.util.Locale.US);
        return u.startsWith("https://") || u.startsWith("http://");
    }
}
