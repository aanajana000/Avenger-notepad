package com.cartooninc.avengersnotepad.util;

import android.animation.ObjectAnimator;
import android.content.Context;
import android.provider.Settings;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;

import com.cartooninc.avengersnotepad.data.SettingsManager;

/**
 * Smooth, lightweight animations for Avengers Notepad v2.1.0.
 * Automatically respects both the in-app animation toggle and Android's
 * system reduced-motion setting (ANIMATOR_DURATION_SCALE == 0).
 */
public final class AnimationHelper {
    private AnimationHelper() {}

    public static boolean shouldAnimate(Context ctx) {
        if (ctx == null) return false;
        try {
            float scale = Settings.Global.getFloat(
                    ctx.getContentResolver(),
                    Settings.Global.ANIMATOR_DURATION_SCALE,
                    1.0f
            );
            if (scale <= 0f) return false;
        } catch (Exception ignored) {}
        return new SettingsManager(ctx).isAnimationsEnabled();
    }

    public static void fadeSlideIn(View view, int delayMs) {
        if (view == null) return;
        if (!shouldAnimate(view.getContext())) {
            view.setAlpha(1f);
            view.setTranslationY(0f);
            return;
        }
        view.setAlpha(0f);
        view.setTranslationY(24f);
        view.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(Math.max(0, delayMs))
                .setDuration(260)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    public static void popIn(View view) {
        if (view == null) return;
        if (!shouldAnimate(view.getContext())) {
            view.setVisibility(View.VISIBLE);
            view.setAlpha(1f);
            view.setScaleX(1f);
            view.setScaleY(1f);
            return;
        }
        view.setVisibility(View.VISIBLE);
        view.setAlpha(0f);
        view.setScaleX(0.86f);
        view.setScaleY(0.86f);
        view.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(240)
                .setInterpolator(new OvershootInterpolator(1.1f))
                .start();
    }

    public static void popOut(View view, Runnable onEnd) {
        if (view == null) return;
        if (!shouldAnimate(view.getContext())) {
            view.setVisibility(View.GONE);
            if (onEnd != null) onEnd.run();
            return;
        }
        view.animate()
                .alpha(0f)
                .scaleX(0.9f)
                .scaleY(0.9f)
                .setDuration(150)
                .withEndAction(() -> {
                    view.setVisibility(View.GONE);
                    view.setAlpha(1f);
                    view.setScaleX(1f);
                    view.setScaleY(1f);
                    if (onEnd != null) onEnd.run();
                })
                .start();
    }

    public static void rotateView(View view, float toDegrees) {
        if (view == null) return;
        if (!shouldAnimate(view.getContext())) {
            view.setRotation(toDegrees);
            return;
        }
        ObjectAnimator anim = ObjectAnimator.ofFloat(view, "rotation", view.getRotation(), toDegrees);
        anim.setDuration(220);
        anim.setInterpolator(new DecelerateInterpolator());
        anim.start();
    }

    public static void pulseTap(View view) {
        if (view == null || !shouldAnimate(view.getContext())) return;
        view.animate().scaleX(0.94f).scaleY(0.94f).setDuration(80)
                .withEndAction(() -> view.animate().scaleX(1f).scaleY(1f).setDuration(120).start())
                .start();
    }
}
