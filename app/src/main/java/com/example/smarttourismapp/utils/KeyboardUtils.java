package com.example.smarttourismapp.utils;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ScrollView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsAnimationCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.widget.NestedScrollView;

import java.util.List;

public final class KeyboardUtils {

    private KeyboardUtils() {
    }

    public static void hideKeyboard(@Nullable View view) {
        if (view == null) {
            return;
        }
        Context context = view.getContext();
        InputMethodManager imm = (InputMethodManager) context.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
        }
    }

    public static void showKeyboard(@Nullable View view) {
        if (view == null) {
            return;
        }
        Context context = view.getContext();
        InputMethodManager imm = (InputMethodManager) context.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            view.requestFocus();
            imm.showSoftInput(view, InputMethodManager.SHOW_IMPLICIT);
        }
    }

    public static void setupFormKeyboardAvoidance(@NonNull ViewGroup scrollView) {
        if (!(scrollView instanceof NestedScrollView) && !(scrollView instanceof ScrollView)) {
            return;
        }
        scrollView.setClipToPadding(false);

        if (scrollView.getChildCount() > 0) {
            View content = scrollView.getChildAt(0);
            content.setSoundEffectsEnabled(false);
            content.setOnClickListener(v -> {
                View focused = scrollView.findFocus();
                if (focused instanceof EditText) {
                    focused.clearFocus();
                    hideKeyboard(focused);
                }
            });
        }

        ViewTreeObserver.OnGlobalFocusChangeListener focusListener = (oldFocus, newFocus) -> {
            if (newFocus instanceof EditText && isDescendantOf(newFocus, scrollView)) {
                scrollView.postDelayed(() -> ensureViewVisible(scrollView, newFocus), 160);
            }
        };

        ViewTreeObserver vto = scrollView.getViewTreeObserver();
        vto.addOnGlobalFocusChangeListener(focusListener);

        scrollView.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(@NonNull View v) {
            }

            @Override
            public void onViewDetachedFromWindow(@NonNull View v) {
                ViewTreeObserver observer = v.getViewTreeObserver();
                if (observer.isAlive()) {
                    observer.removeOnGlobalFocusChangeListener(focusListener);
                }
            }
        });

        ViewCompat.setWindowInsetsAnimationCallback(
                scrollView,
                new WindowInsetsAnimationCompat.Callback(
                        WindowInsetsAnimationCompat.Callback.DISPATCH_MODE_CONTINUE_ON_SUBTREE
                ) {
                    @NonNull
                    @Override
                    public WindowInsetsCompat onProgress(
                            @NonNull WindowInsetsCompat insets,
                            @NonNull List<WindowInsetsAnimationCompat> runningAnimations
                    ) {
                        return insets;
                    }

                    @Override
                    public void onEnd(@NonNull WindowInsetsAnimationCompat animation) {
                        super.onEnd(animation);
                        View focused = scrollView.findFocus();
                        if (focused instanceof EditText && isDescendantOf(focused, scrollView)) {
                            scrollView.post(() -> ensureViewVisible(scrollView, focused));
                        }
                    }
                }
        );
    }

    public static void ensureViewVisible(@NonNull ViewGroup scrollView, @NonNull View target) {
        if (!target.isAttachedToWindow() || !scrollView.isAttachedToWindow()) {
            return;
        }
        int[] targetLoc = new int[2];
        int[] scrollLoc = new int[2];
        target.getLocationInWindow(targetLoc);
        scrollView.getLocationInWindow(scrollLoc);

        int viewTop = targetLoc[1] - scrollLoc[1];
        int viewBottom = viewTop + target.getHeight();
        int visibleHeight = scrollView.getHeight() - scrollView.getPaddingBottom();
        int marginPx = Math.round(28 * scrollView.getResources().getDisplayMetrics().density);

        if (visibleHeight <= 0) {
            return;
        }

        if (viewBottom + marginPx > visibleHeight) {
            int dy = (viewBottom + marginPx) - visibleHeight;
            smoothScrollBy(scrollView, dy);
        } else if (viewTop - marginPx < 0) {
            int dy = viewTop - marginPx;
            smoothScrollBy(scrollView, dy);
        }
    }

    private static void smoothScrollBy(@NonNull ViewGroup scrollView, int dy) {
        if (scrollView instanceof NestedScrollView) {
            ((NestedScrollView) scrollView).smoothScrollBy(0, dy);
        } else if (scrollView instanceof ScrollView) {
            ((ScrollView) scrollView).smoothScrollBy(0, dy);
        }
    }

    private static boolean isDescendantOf(@NonNull View child, @NonNull ViewGroup parent) {
        if (child == parent) {
            return true;
        }
        if (child.getParent() instanceof ViewGroup) {
            return isDescendantOf((View) child.getParent(), parent);
        }
        return false;
    }

    public static void attachFocusHighlight(@NonNull EditText editText, @Nullable View boxContainer) {
        if (boxContainer == null) {
            return;
        }
        editText.setOnFocusChangeListener((v, hasFocus) -> {
            boxContainer.setSelected(hasFocus);
            if (hasFocus) {
                boxContainer.setActivated(false);
            }
        });
    }
}
