package com.example.smarttourismapp.ui.common.loading;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.smarttourismapp.R;

/**
 * Modern diagonal shimmer skeleton container.
 * Sweeps a soft angled highlight gradient across child skeleton views using SRC_ATOP,
 * keeping transparent spacing untouched and adapting automatically to Day/Night themes.
 */
public class ShimmerLayout extends FrameLayout {

    private static final long SHIMMER_DURATION_MS = 1400L;

    private final Paint shimmerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix shaderMatrix = new Matrix();

    private LinearGradient shimmerGradient;
    private ValueAnimator animator;
    private float shimmerProgress = 0.45f;
    private boolean isShimmering = true;

    public ShimmerLayout(@NonNull Context context) {
        super(context);
        init(context);
    }

    public ShimmerLayout(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public ShimmerLayout(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(@NonNull Context context) {
        setWillNotDraw(false);
        shimmerPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP));
        int highlightColor = ContextCompat.getColor(context, R.color.shimmer_highlight_overlay);
        shimmerGradient = createGradient(1000f, highlightColor);
        shimmerPaint.setShader(shimmerGradient);
    }

    private LinearGradient createGradient(float width, int highlightColor) {
        float beamSpan = Math.max(width * 0.7f, 240f);
        float slant = beamSpan * 0.35f;
        return new LinearGradient(
                0f, 0f,
                beamSpan, slant,
                new int[]{0x00FFFFFF, highlightColor, 0x00FFFFFF},
                new float[]{0.0f, 0.5f, 1.0f},
                Shader.TileMode.CLAMP
        );
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w > 0) {
            int highlightColor = ContextCompat.getColor(getContext(), R.color.shimmer_highlight_overlay);
            shimmerGradient = createGradient(w, highlightColor);
            shimmerPaint.setShader(shimmerGradient);
        }
    }

    @Override
    protected void dispatchDraw(@NonNull Canvas canvas) {
        if (!isShimmering || getWidth() <= 0 || getHeight() <= 0) {
            super.dispatchDraw(canvas);
            return;
        }

        int width = getWidth();
        int height = getHeight();
        int layerId = canvas.saveLayer(0f, 0f, width, height, null);
        super.dispatchDraw(canvas);

        float beamSpan = Math.max(width * 0.7f, 240f);
        float totalTravel = width + beamSpan * 2f;
        float translateX = -beamSpan + (totalTravel * shimmerProgress);
        float translateY = -beamSpan * 0.25f + (height * 0.25f * shimmerProgress);

        shaderMatrix.reset();
        shaderMatrix.setTranslate(translateX, translateY);
        shimmerGradient.setLocalMatrix(shaderMatrix);
        canvas.drawRect(0f, 0f, width, height, shimmerPaint);
        canvas.restoreToCount(layerId);
    }

    public void startShimmer() {
        isShimmering = true;
        if (isInEditMode()) {
            return;
        }
        if (animator == null) {
            animator = ValueAnimator.ofFloat(0f, 1f);
            animator.setDuration(SHIMMER_DURATION_MS);
            animator.setRepeatCount(ValueAnimator.INFINITE);
            animator.setRepeatMode(ValueAnimator.RESTART);
            animator.setInterpolator(new LinearInterpolator());
            animator.addUpdateListener(animation -> {
                shimmerProgress = (float) animation.getAnimatedValue();
                invalidate();
            });
        }
        if (!animator.isStarted() && getVisibility() == View.VISIBLE && isAttachedToWindow()) {
            animator.start();
        }
    }

    public void stopShimmer() {
        isShimmering = false;
        if (animator != null) {
            animator.cancel();
        }
        invalidate();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (isShimmering && getVisibility() == View.VISIBLE) {
            startShimmer();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        if (animator != null) {
            animator.cancel();
        }
        super.onDetachedFromWindow();
    }

    @Override
    protected void onVisibilityChanged(@NonNull View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        if (visibility == View.VISIBLE && isShimmering && isAttachedToWindow()) {
            startShimmer();
        } else if (visibility != View.VISIBLE && animator != null && animator.isRunning()) {
            animator.cancel();
        }
    }
}
