package com.example.smarttourismapp.ui.common.message;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.Window;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.example.smarttourismapp.R;
import com.google.android.material.card.MaterialCardView;

public final class ActionMessage {

    public enum Type {
        SUCCESS,
        ERROR,
        WARNING,
        INFO
    }

    public static final long DURATION_SHORT = 2800L;
    public static final long DURATION_LONG = 4200L;

    private static final String EXTRA_PENDING_TYPE = "extra_action_msg_type";
    private static final String EXTRA_PENDING_TITLE = "extra_action_msg_title";
    private static final String EXTRA_PENDING_BODY = "extra_action_msg_body";
    private static final String VIEW_TAG = "smart_tourism_action_message_banner";

    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    private ActionMessage() {
    }

    // -------------------------------------------------------------------------
    // Activity helpers
    // -------------------------------------------------------------------------

    public static void showSuccess(@Nullable Activity activity, @NonNull String message) {
        show(activity, Type.SUCCESS, null, message, null, null, DURATION_SHORT);
    }

    public static void showSuccess(@Nullable Activity activity, @Nullable String title, @NonNull String message) {
        show(activity, Type.SUCCESS, title, message, null, null, DURATION_SHORT);
    }

    public static void showError(@Nullable Activity activity, @NonNull String message) {
        show(activity, Type.ERROR, null, message, null, null, DURATION_LONG);
    }

    public static void showError(@Nullable Activity activity, @Nullable String title, @NonNull String message) {
        show(activity, Type.ERROR, title, message, null, null, DURATION_LONG);
    }

    public static void showWarning(@Nullable Activity activity, @NonNull String message) {
        show(activity, Type.WARNING, null, message, null, null, DURATION_LONG);
    }

    public static void showWarning(@Nullable Activity activity, @Nullable String title, @NonNull String message) {
        show(activity, Type.WARNING, title, message, null, null, DURATION_LONG);
    }

    public static void showInfo(@Nullable Activity activity, @NonNull String message) {
        show(activity, Type.INFO, null, message, null, null, DURATION_SHORT);
    }

    public static void showInfo(@Nullable Activity activity, @Nullable String title, @NonNull String message) {
        show(activity, Type.INFO, title, message, null, null, DURATION_SHORT);
    }

    // -------------------------------------------------------------------------
    // Fragment helpers (safe against detached fragments)
    // -------------------------------------------------------------------------

    public static void showSuccess(@Nullable Fragment fragment, @NonNull String message) {
        if (fragment != null && fragment.isAdded()) {
            showSuccess(fragment.getActivity(), message);
        }
    }

    public static void showSuccess(@Nullable Fragment fragment, @Nullable String title, @NonNull String message) {
        if (fragment != null && fragment.isAdded()) {
            showSuccess(fragment.getActivity(), title, message);
        }
    }

    public static void showError(@Nullable Fragment fragment, @NonNull String message) {
        if (fragment != null && fragment.isAdded()) {
            showError(fragment.getActivity(), message);
        }
    }

    public static void showError(@Nullable Fragment fragment, @Nullable String title, @NonNull String message) {
        if (fragment != null && fragment.isAdded()) {
            showError(fragment.getActivity(), title, message);
        }
    }

    public static void showWarning(@Nullable Fragment fragment, @NonNull String message) {
        if (fragment != null && fragment.isAdded()) {
            showWarning(fragment.getActivity(), message);
        }
    }

    public static void showWarning(@Nullable Fragment fragment, @Nullable String title, @NonNull String message) {
        if (fragment != null && fragment.isAdded()) {
            showWarning(fragment.getActivity(), title, message);
        }
    }

    public static void showInfo(@Nullable Fragment fragment, @NonNull String message) {
        if (fragment != null && fragment.isAdded()) {
            showInfo(fragment.getActivity(), message);
        }
    }

    public static void showInfo(@Nullable Fragment fragment, @Nullable String title, @NonNull String message) {
        if (fragment != null && fragment.isAdded()) {
            showInfo(fragment.getActivity(), title, message);
        }
    }

    public static void showInfoWithAction(
            @Nullable Fragment fragment,
            @Nullable String title,
            @NonNull String message,
            @NonNull String actionLabel,
            @NonNull Runnable onAction
    ) {
        if (fragment != null && fragment.isAdded()) {
            show(fragment.getActivity(), Type.INFO, title, message, actionLabel, onAction, DURATION_LONG);
        }
    }

    public static void showInfoWithAction(
            @Nullable Activity activity,
            @Nullable String title,
            @NonNull String message,
            @NonNull String actionLabel,
            @NonNull Runnable onAction
    ) {
        show(activity, Type.INFO, title, message, actionLabel, onAction, DURATION_LONG);
    }

    public static void showSuccessWithAction(
            @Nullable Fragment fragment,
            @Nullable String title,
            @NonNull String message,
            @NonNull String actionLabel,
            @NonNull Runnable onAction
    ) {
        if (fragment != null && fragment.isAdded()) {
            show(fragment.getActivity(), Type.SUCCESS, title, message, actionLabel, onAction, DURATION_LONG);
        }
    }

    // -------------------------------------------------------------------------
    // Context helpers (resolves Activity or falls back to Toast)
    // -------------------------------------------------------------------------

    public static void showSuccess(@Nullable Context context, @NonNull String message) {
        showFromContext(context, Type.SUCCESS, null, message, DURATION_SHORT);
    }

    public static void showError(@Nullable Context context, @NonNull String message) {
        showFromContext(context, Type.ERROR, null, message, DURATION_LONG);
    }

    public static void showWarning(@Nullable Context context, @NonNull String message) {
        showFromContext(context, Type.WARNING, null, message, DURATION_LONG);
    }

    public static void showInfo(@Nullable Context context, @NonNull String message) {
        showFromContext(context, Type.INFO, null, message, DURATION_SHORT);
    }

    // -------------------------------------------------------------------------
    // Cross-Activity pending message helpers
    // -------------------------------------------------------------------------

    public static void putPendingSuccess(@NonNull Intent intent, @Nullable String title, @NonNull String message) {
        putPending(intent, Type.SUCCESS, title, message);
    }

    public static void putPendingError(@NonNull Intent intent, @Nullable String title, @NonNull String message) {
        putPending(intent, Type.ERROR, title, message);
    }

    public static void putPendingWarning(@NonNull Intent intent, @Nullable String title, @NonNull String message) {
        putPending(intent, Type.WARNING, title, message);
    }

    public static void putPendingInfo(@NonNull Intent intent, @Nullable String title, @NonNull String message) {
        putPending(intent, Type.INFO, title, message);
    }

    public static void putPending(
            @NonNull Intent intent,
            @NonNull Type type,
            @Nullable String title,
            @NonNull String message
    ) {
        intent.putExtra(EXTRA_PENDING_TYPE, type.name());
        if (title != null) {
            intent.putExtra(EXTRA_PENDING_TITLE, title);
        }
        intent.putExtra(EXTRA_PENDING_BODY, message);
    }

    public static void consumePending(@Nullable Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
            return;
        }
        Intent intent = activity.getIntent();
        if (intent == null || !intent.hasExtra(EXTRA_PENDING_BODY)) {
            return;
        }

        String typeName = intent.getStringExtra(EXTRA_PENDING_TYPE);
        String title = intent.getStringExtra(EXTRA_PENDING_TITLE);
        String body = intent.getStringExtra(EXTRA_PENDING_BODY);

        intent.removeExtra(EXTRA_PENDING_TYPE);
        intent.removeExtra(EXTRA_PENDING_TITLE);
        intent.removeExtra(EXTRA_PENDING_BODY);

        if (TextUtils.isEmpty(body)) {
            return;
        }

        Type type = Type.INFO;
        if (typeName != null) {
            try {
                type = Type.valueOf(typeName);
            } catch (IllegalArgumentException ignored) {
            }
        }

        Type finalType = type;
        long duration = (finalType == Type.ERROR || finalType == Type.WARNING)
                ? DURATION_LONG
                : DURATION_SHORT;
        View content = activity.findViewById(android.R.id.content);
        if (content != null) {
            content.post(() -> show(activity, finalType, title, body, null, null, duration));
        } else {
            show(activity, finalType, title, body, null, null, duration);
        }
    }

    // -------------------------------------------------------------------------
    // Core display logic
    // -------------------------------------------------------------------------

    public static void show(
            @Nullable Activity activity,
            @NonNull Type type,
            @Nullable String title,
            @NonNull String message,
            @Nullable String actionLabel,
            @Nullable Runnable onAction,
            long durationMs
    ) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
            return;
        }
        if (Looper.myLooper() != Looper.getMainLooper()) {
            MAIN_HANDLER.post(() -> show(activity, type, title, message, actionLabel, onAction, durationMs));
            return;
        }
        ViewGroup content = activity.findViewById(android.R.id.content);
        if (content == null) {
            Toast.makeText(activity, message, Toast.LENGTH_SHORT).show();
            return;
        }
        showInContainer(activity, content, type, title, message, actionLabel, onAction, durationMs);
    }

    public static void showInWindow(
            @Nullable Window window,
            @NonNull Type type,
            @Nullable String title,
            @NonNull String message
    ) {
        if (window == null) {
            return;
        }
        View decor = window.getDecorView();
        if (decor instanceof ViewGroup) {
            long duration = (type == Type.ERROR || type == Type.WARNING) ? DURATION_LONG : DURATION_SHORT;
            showInContainer(decor.getContext(), (ViewGroup) decor, type, title, message, null, null, duration);
        }
    }

    private static void showFromContext(
            @Nullable Context context,
            @NonNull Type type,
            @Nullable String title,
            @NonNull String message,
            long durationMs
    ) {
        if (context == null) {
            return;
        }
        Activity activity = findActivity(context);
        if (activity != null && !activity.isFinishing() && !activity.isDestroyed()) {
            show(activity, type, title, message, null, null, durationMs);
        } else {
            Toast.makeText(
                    context.getApplicationContext(),
                    message,
                    durationMs >= DURATION_LONG ? Toast.LENGTH_LONG : Toast.LENGTH_SHORT
            ).show();
        }
    }

    @Nullable
    private static Activity findActivity(@Nullable Context context) {
        Context current = context;
        while (current instanceof ContextWrapper) {
            if (current instanceof Activity) {
                return (Activity) current;
            }
            current = ((ContextWrapper) current).getBaseContext();
        }
        return null;
    }

    @SuppressLint("ClickableViewAccessibility")
    private static void showInContainer(
            @NonNull Context context,
            @NonNull ViewGroup container,
            @NonNull Type type,
            @Nullable String title,
            @NonNull String message,
            @Nullable String actionLabel,
            @Nullable Runnable onAction,
            long durationMs
    ) {
        removeExistingBanner(container);

        View bannerRoot = LayoutInflater.from(context).inflate(R.layout.layout_action_message, container, false);
        bannerRoot.setTag(VIEW_TAG);

        MaterialCardView card = bannerRoot.findViewById(R.id.cardActionMessage);
        FrameLayout flIconBg = bannerRoot.findViewById(R.id.flMsgIconBg);
        ImageView ivIcon = bannerRoot.findViewById(R.id.ivMsgIcon);
        TextView tvTitle = bannerRoot.findViewById(R.id.tvMsgTitle);
        TextView tvBody = bannerRoot.findViewById(R.id.tvMsgBody);
        TextView tvAction = bannerRoot.findViewById(R.id.tvMsgAction);
        ImageButton btnClose = bannerRoot.findViewById(R.id.btnMsgClose);

        StyleSpec spec = resolveStyle(type);
        card.setStrokeColor(ContextCompat.getColor(context, spec.strokeColorRes));
        flIconBg.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(context, spec.bgColorRes)));
        ivIcon.setImageResource(spec.iconRes);
        ivIcon.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(context, spec.accentColorRes)));

        String resolvedTitle = !TextUtils.isEmpty(title) ? title : context.getString(spec.defaultTitleRes);
        tvTitle.setText(resolvedTitle);
        tvBody.setText(message);

        if (!TextUtils.isEmpty(actionLabel) && onAction != null) {
            tvAction.setVisibility(View.VISIBLE);
            tvAction.setText(actionLabel);
            tvAction.setTextColor(ContextCompat.getColor(context, spec.accentColorRes));
            tvAction.setOnClickListener(v -> {
                dismissBanner(container, bannerRoot);
                onAction.run();
            });
        } else {
            tvAction.setVisibility(View.GONE);
        }

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP
        );
        // The layout root pads 8dp sideways and 4dp on top for the card's shadow, so these
        // margins keep the card itself 16dp from the sides and 12dp below the status bar.
        int horizontalMargin = dp(context, 8);
        int baseTopMargin = dp(context, 8);
        params.setMargins(horizontalMargin, baseTopMargin, horizontalMargin, 0);

        WindowInsetsCompat rootInsets = ViewCompat.getRootWindowInsets(container);
        if (rootInsets != null) {
            applyInsetsToMargins(container, params, rootInsets, horizontalMargin, baseTopMargin);
        }

        ViewCompat.setOnApplyWindowInsetsListener(bannerRoot, (v, insets) -> {
            ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) v.getLayoutParams();
            if (lp != null) {
                applyInsetsToMargins(container, lp, insets, horizontalMargin, baseTopMargin);
                v.setLayoutParams(lp);
            }
            return insets;
        });

        container.addView(bannerRoot, params);
        ViewCompat.requestApplyInsets(bannerRoot);

        Runnable autoDismiss = () -> dismissBanner(container, bannerRoot);
        bannerRoot.setTag(R.id.cardActionMessage, autoDismiss);

        btnClose.setOnClickListener(v -> dismissBanner(container, bannerRoot));

        final int touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        final float[] downPos = new float[2];
        card.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downPos[0] = event.getRawX();
                    downPos[1] = event.getRawY();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float dx = event.getRawX() - downPos[0];
                    float dy = event.getRawY() - downPos[1];
                    if (dy < -touchSlop) {
                        bannerRoot.setTranslationY(Math.max(dy, -dp(context, 80)));
                    } else if (Math.abs(dx) > touchSlop) {
                        bannerRoot.setTranslationX(dx);
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    float upDx = event.getRawX() - downPos[0];
                    float upDy = event.getRawY() - downPos[1];
                    if (Math.abs(upDx) < touchSlop && Math.abs(upDy) < touchSlop) {
                        dismissBanner(container, bannerRoot);
                    } else if (upDy < -dp(context, 24) || Math.abs(upDx) > dp(context, 56)) {
                        dismissBanner(container, bannerRoot);
                    } else {
                        bannerRoot.animate()
                                .translationX(0f)
                                .translationY(0f)
                                .setDuration(150L)
                                .start();
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    bannerRoot.animate()
                            .translationX(0f)
                            .translationY(0f)
                            .setDuration(150L)
                            .start();
                    return true;
                default:
                    return false;
            }
        });

        bannerRoot.setAlpha(0f);
        bannerRoot.setTranslationY(-dp(context, 28));
        bannerRoot.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(240L)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        MAIN_HANDLER.postDelayed(autoDismiss, durationMs > 0 ? durationMs : DURATION_SHORT);
    }

    private static void applyInsetsToMargins(
            @NonNull ViewGroup container,
            @NonNull ViewGroup.MarginLayoutParams params,
            @NonNull WindowInsetsCompat insets,
            int horizontalMargin,
            int baseTopMargin
    ) {
        Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
        int topInset = systemBars.top;
        if (topInset == 0) {
            int[] loc = new int[2];
            container.getLocationOnScreen(loc);
            if (loc[1] == 0) {
                topInset = insets.getInsetsIgnoringVisibility(WindowInsetsCompat.Type.statusBars()).top;
            }
        }
        params.leftMargin = systemBars.left + horizontalMargin;
        params.rightMargin = systemBars.right + horizontalMargin;
        params.topMargin = topInset + baseTopMargin;
    }

    private static void removeExistingBanner(@NonNull ViewGroup container) {
        View existing = container.findViewWithTag(VIEW_TAG);
        if (existing != null) {
            Object token = existing.getTag(R.id.cardActionMessage);
            if (token instanceof Runnable) {
                MAIN_HANDLER.removeCallbacks((Runnable) token);
            }
            existing.animate().cancel();
            container.removeView(existing);
        }
    }

    private static void dismissBanner(@NonNull ViewGroup container, @NonNull View bannerRoot) {
        if (bannerRoot.getParent() != container) {
            return;
        }
        Object token = bannerRoot.getTag(R.id.cardActionMessage);
        if (token instanceof Runnable) {
            MAIN_HANDLER.removeCallbacks((Runnable) token);
            bannerRoot.setTag(R.id.cardActionMessage, null);
        }
        bannerRoot.animate()
                .alpha(0f)
                .translationY(-dp(bannerRoot.getContext(), 24))
                .setDuration(180L)
                .setInterpolator(new AccelerateInterpolator())
                .withEndAction(() -> container.removeView(bannerRoot))
                .start();
    }

    private static int dp(@NonNull Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    private static StyleSpec resolveStyle(@NonNull Type type) {
        switch (type) {
            case SUCCESS:
                return new StyleSpec(
                        R.drawable.ic_msg_success,
                        R.color.msg_success_accent,
                        R.color.msg_success_bg,
                        R.color.msg_success_stroke,
                        R.string.msg_default_success_title
                );
            case ERROR:
                return new StyleSpec(
                        R.drawable.ic_msg_error,
                        R.color.msg_error_accent,
                        R.color.msg_error_bg,
                        R.color.msg_error_stroke,
                        R.string.msg_default_error_title
                );
            case WARNING:
                return new StyleSpec(
                        R.drawable.ic_msg_warning,
                        R.color.msg_warning_accent,
                        R.color.msg_warning_bg,
                        R.color.msg_warning_stroke,
                        R.string.msg_default_warning_title
                );
            case INFO:
            default:
                return new StyleSpec(
                        R.drawable.ic_msg_info,
                        R.color.msg_info_accent,
                        R.color.msg_info_bg,
                        R.color.msg_info_stroke,
                        R.string.msg_default_info_title
                );
        }
    }

    private static final class StyleSpec {
        @DrawableRes
        final int iconRes;
        @ColorRes
        final int accentColorRes;
        @ColorRes
        final int bgColorRes;
        @ColorRes
        final int strokeColorRes;
        final int defaultTitleRes;

        StyleSpec(
                @DrawableRes int iconRes,
                @ColorRes int accentColorRes,
                @ColorRes int bgColorRes,
                @ColorRes int strokeColorRes,
                int defaultTitleRes
        ) {
            this.iconRes = iconRes;
            this.accentColorRes = accentColorRes;
            this.bgColorRes = bgColorRes;
            this.strokeColorRes = strokeColorRes;
            this.defaultTitleRes = defaultTitleRes;
        }
    }
}
