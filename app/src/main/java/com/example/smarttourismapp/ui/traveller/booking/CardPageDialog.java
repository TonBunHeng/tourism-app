package com.example.smarttourismapp.ui.traveller.booking;

import android.annotation.SuppressLint;
import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.ComponentDialog;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.DialogFragment;

import com.example.smarttourismapp.R;
import com.example.smarttourismapp.ui.traveller.base.Pickers;
import com.google.gson.JsonObject;

import java.nio.charset.StandardCharsets;

/**
 * ABA's hosted card page (card entry and 3-D Secure) over the checkout. It closes itself when
 * ABA sends the traveller back to our site. However it closes, it posts {@link #RESULT}; it never
 * says whether the payment succeeded, because only the payment status from the API can.
 */
public class CardPageDialog extends DialogFragment {

    static final String TAG = "card_page";
    static final String RESULT = "card_page_closed";
    /** True in the result when ABA's page could not be loaded. */
    static final String RESULT_LOAD_FAILED = "load_failed";

    private static final String ARG_URL = "url";
    private static final String ARG_FORM = "form";
    private static final String ARG_RETURN_URL = "return_url";
    private static final String ARG_CANCEL_URL = "cancel_url";

    @Nullable
    private WebView web;
    private boolean loadFailed;
    private int previousOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED;

    @NonNull
    static CardPageDialog newInstance(@NonNull String url, @NonNull JsonObject params) {
        Bundle args = new Bundle();
        args.putString(ARG_URL, url);
        args.putString(ARG_FORM, CardForm.encode(params));
        args.putString(ARG_RETURN_URL, string(params, "continue_success_url"));
        args.putString(ARG_CANCEL_URL, string(params, "cancel_url"));
        CardPageDialog d = new CardPageDialog();
        d.setArguments(args);
        return d;
    }

    @Nullable
    private static String string(@NonNull JsonObject params, @NonNull String key) {
        return params.has(key) && params.get(key).isJsonPrimitive() ? params.get(key).getAsString() : null;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setStyle(STYLE_NO_TITLE, R.style.Theme_SmartTourismApp);
        // Rotating would recreate the page and lose a payment that is under way.
        previousOrientation = requireActivity().getRequestedOrientation();
        requireActivity().setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LOCKED);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        ComponentDialog dialog = (ComponentDialog) super.onCreateDialog(savedInstanceState);
        dialog.getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                askLeave();
            }
        });
        return dialog;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.dialog_card_page, container, false);
    }

    @SuppressLint("SetJavaScriptEnabled") // ABA's card page and 3-D Secure need it
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
        ((TextView) view.findViewById(R.id.tvHeaderTitle)).setText(R.string.pay_card_title);
        view.findViewById(R.id.btnBack).setOnClickListener(v -> askLeave());

        // Restored after the system closed the app: the page is gone, so let the checkout look it up.
        if (savedInstanceState != null) {
            dismissAllowingStateLoss();
            return;
        }

        ProgressBar progress = view.findViewById(R.id.progress);
        web = view.findViewById(R.id.web);
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        // The bank's 3-D Secure step runs in a frame from another site.
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView v, int percent) {
                progress.setProgress(percent);
                progress.setVisibility(percent < 100 ? View.VISIBLE : View.INVISIBLE);
            }
        });
        web.setWebViewClient(new PageClient());
        Bundle args = requireArguments();
        web.postUrl(args.getString(ARG_URL, ""), args.getString(ARG_FORM, "").getBytes(StandardCharsets.UTF_8));
    }

    /** Edge-to-edge (Android 15+): status bar icons as dark or light as on the screen behind. */
    @Override
    public void onStart() {
        super.onStart();
        Window window = requireDialog().getWindow();
        if (window != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            Window host = requireActivity().getWindow();
            WindowCompat.getInsetsController(window, window.getDecorView()).setAppearanceLightStatusBars(
                    WindowCompat.getInsetsController(host, host.getDecorView()).isAppearanceLightStatusBars());
        }
    }

    private void askLeave() {
        Pickers.confirm(requireContext(), getString(R.string.pay_card_leave_title),
                getString(R.string.pay_card_leave_message), getString(R.string.pay_card_leave_confirm),
                false, this::close);
    }

    private void close() {
        if (isAdded()) {
            dismissAllowingStateLoss();
        }
    }

    @Override
    public void onDismiss(@NonNull DialogInterface dialog) {
        super.onDismiss(dialog);
        if (isAdded()) {
            Bundle result = new Bundle();
            result.putBoolean(RESULT_LOAD_FAILED, loadFailed);
            getParentFragmentManager().setFragmentResult(RESULT, result);
        }
    }

    @Override
    public void onDestroyView() {
        if (web != null) {
            web.stopLoading();
            ((FrameLayout) web.getParent()).removeView(web);
            web.destroy();
            web = null;
        }
        super.onDestroyView();
    }

    @Override
    public void onDestroy() {
        requireActivity().setRequestedOrientation(previousOrientation);
        super.onDestroy();
    }

    private final class PageClient extends WebViewClient {

        @Override
        public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest request) {
            Uri uri = request.getUrl();
            if (request.isForMainFrame() && isReturn(uri.toString())) {
                close();
                return true;
            }
            String scheme = uri.getScheme();
            if ("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme)) {
                return false;
            }
            if (request.isForMainFrame() && request.hasGesture()) {
                openApp(uri);
            }
            return true;
        }

        /** Also catches a return sent as a form post, which shouldOverrideUrlLoading never sees. */
        @Override
        public void onPageStarted(WebView v, String url, Bitmap favicon) {
            if (isReturn(url)) {
                v.stopLoading();
                close();
            }
        }

        @Override
        public void onReceivedError(WebView v, WebResourceRequest request, WebResourceError error) {
            if (request.isForMainFrame() && !isReturn(request.getUrl().toString())) {
                loadFailed = true;
                close();
            }
        }

        private boolean isReturn(String url) {
            Bundle args = requireArguments();
            return CardForm.samePage(url, args.getString(ARG_RETURN_URL))
                    || CardForm.samePage(url, args.getString(ARG_CANCEL_URL));
        }

        /** A bank app asked to confirm the payment (3-D Secure in the bank's own app). */
        private void openApp(Uri uri) {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE));
            } catch (ActivityNotFoundException | SecurityException ignored) {
                // The page itself offers another way when the app is missing.
            }
        }
    }
}
