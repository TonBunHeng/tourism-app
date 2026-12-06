package com.example.smarttourismapp.ui.traveller.base;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.data.local.preferences.SessionManager;
import com.example.smarttourismapp.ui.common.message.ActionMessage;

/** Opens traveller sub-screens on top of the current tab, the same way Profile → Settings does. */
public final class TravellerNav {

    private TravellerNav() {
    }

    public static void push(@NonNull Fragment from, @NonNull Fragment target) {
        FragmentActivity activity = from.getActivity();
        if (activity == null || activity.isFinishing() || activity.findViewById(R.id.navHostFragment) == null) {
            return;
        }
        String tag = target.getClass().getSimpleName();
        activity.getSupportFragmentManager()
                .beginTransaction()
                .setReorderingAllowed(true)
                .replace(R.id.navHostFragment, target, tag)
                .addToBackStack(tag)
                .commit();
    }

    /** Replaces the current screen (e.g. booking form → checkout) so Back skips it. */
    public static void replaceCurrent(@NonNull Fragment from, @NonNull Fragment target) {
        FragmentActivity activity = from.getActivity();
        if (activity == null || activity.isFinishing()) {
            return;
        }
        activity.getSupportFragmentManager().popBackStack();
        push(from, target);
    }

    /** Pushes the screen only for signed-in travellers; otherwise explains why not. */
    public static void pushSignedIn(@NonNull Fragment from, @NonNull Fragment target) {
        if (isSignedIn(from)) {
            push(from, target);
        }
    }

    public static boolean isSignedIn(@NonNull Fragment from) {
        if (from.getContext() != null && SessionManager.getInstance(from.requireContext()).isLoggedIn()) {
            return true;
        }
        ActionMessage.showWarning(from, from.getString(R.string.parity_error_login_required));
        return false;
    }
}
