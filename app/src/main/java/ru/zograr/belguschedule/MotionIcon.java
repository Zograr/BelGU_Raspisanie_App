package ru.zograr.belguschedule;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.DrawableWrapper;
import android.os.Build;
import android.provider.Settings;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;

/** Only the vector moves. Its host keeps its original hit area, background and text layout. */
final class MotionIcon extends DrawableWrapper {
    private static final LinearInterpolator LINEAR = new LinearInterpolator();
    private static final DecelerateInterpolator EASE_OUT = new DecelerateInterpolator();
    private final int icon;
    private boolean pressed;
    private boolean focused;
    private boolean busy;
    private boolean expanded;
    private boolean entering;
    private float progress;
    private ValueAnimator animator;

    MotionIcon(Drawable artwork, int icon) {
        super(artwork);
        this.icon = icon;
    }

    @Override public boolean isStateful() {
        return true;
    }

    @Override protected boolean onStateChange(int[] states) {
        boolean changed = super.onStateChange(states);
        boolean down = false, focus = false, enabled = false;
        for (int state : states) {
            if (state == android.R.attr.state_pressed) down = true;
            if (state == android.R.attr.state_focused) focus = true;
            if (state == android.R.attr.state_enabled) enabled = true;
        }
        if (enabled && ((down && !pressed) || (focus && !focused && icon == R.drawable.ic_search))) {
            play();
        }
        pressed = down;
        focused = focus;
        return changed;
    }

    void enter() {
        entering = true;
        invalidateSelf();
    }

    void expanded(boolean open) {
        if (expanded == open) return;
        expanded = open;
        animate(progress, open ? 1f : 0f, 190, false);
    }

    void loading(boolean loading) {
        if (busy == loading) return;
        busy = loading;
        if (loading) {
            invalidateSelf();
            if (visibleHost()) spin();
        } else if (animator != null && animator.isRunning()) {
            float turn = progress % 1f;
            animate(turn, IconMotion.stopAt(turn), IconMotion.stopDuration(turn), false);
        } else {
            reset();
        }
    }

    private boolean visibleHost() {
        if (!isVisible() || !(getCallback() instanceof View)) return false;
        View host = (View) getCallback();
        return host.isShown() && host.getWindowVisibility() == View.VISIBLE;
    }

    private boolean animationsEnabled() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) return ValueAnimator.areAnimatorsEnabled();
        if (!(getCallback() instanceof View)) return false;
        View host = (View) getCallback();
        return Settings.Global.getFloat(host.getContext().getContentResolver(),
                Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0;
    }

    private void spin() {
        if (!animationsEnabled()) return;
        float turn = progress % 1f;
        animate(turn, turn + 1f, 840, true);
    }

    private void play() {
        if (icon == R.drawable.ic_refresh || icon == R.drawable.ic_chevron_down) return;
        animate(0f, 1f, icon == R.drawable.ic_more ? 380 : 270, false);
    }

    private void animate(float from, float to, int duration, boolean loop) {
        if (animator != null) animator.cancel();
        if (!animationsEnabled()) {
            reset();
            return;
        }
        animator = ValueAnimator.ofFloat(from, to);
        animator.setDuration(duration);
        animator.setInterpolator(loop || icon == R.drawable.ic_more ? LINEAR : EASE_OUT);
        if (loop) animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.addUpdateListener(value -> {
            // A replaced row or a dismissed dialog must never keep an animator alive.
            // On older Android, only read Settings at startup, never on every frame.
            if (loop && (!visibleHost() || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                    && !ValueAnimator.areAnimatorsEnabled()))) {
                reset();
                return;
            }
            progress = (float) value.getAnimatedValue();
            invalidateSelf();
        });
        animator.start();
    }

    private void reset() {
        if (animator != null) animator.cancel();
        animator = null;
        progress = expanded ? 1f : 0f;
        invalidateSelf();
    }

    @Override public boolean setVisible(boolean visible, boolean restart) {
        if (!visible && animator != null) reset();
        return super.setVisible(visible, restart);
    }

    @Override public void draw(Canvas canvas) {
        if (entering) {
            entering = false;
            play();
        }
        if (busy && animator == null && visibleHost()) spin();
        if (animator == null || !animator.isRunning()) {
            if (expanded) {
                int save = canvas.save();
                canvas.rotate(180, getBounds().exactCenterX(), getBounds().exactCenterY());
                super.draw(canvas);
                canvas.restoreToCount(save);
            } else {
                super.draw(canvas);
            }
            return;
        }

        Rect box = getBounds();
        float x = box.exactCenterX(), y = box.exactCenterY();
        float unit = box.width() / 24f;
        float pulse = IconMotion.nudge(progress);
        int save = canvas.save();
        if (icon == R.drawable.ic_refresh) {
            canvas.rotate(360f * progress, x, y);
        } else if (icon == R.drawable.ic_settings || icon == R.drawable.ic_close) {
            canvas.rotate(90f * progress, x, y);
        } else if (icon == R.drawable.ic_chevron_down) {
            canvas.rotate(180f * progress, x, y);
        } else if (icon == R.drawable.ic_back || icon == R.drawable.ic_chevron_left) {
            canvas.translate(-3f * unit * pulse, 0);
        } else if (icon == R.drawable.ic_chevron_right) {
            canvas.translate(3f * unit * pulse, 0);
        } else if (icon == R.drawable.ic_reset_week) {
            canvas.rotate(-360f * progress, x, y);
        } else if (icon == R.drawable.ic_more) {
            for (int i = 0; i < 3; i++) {
                int dot = canvas.save();
                canvas.clipRect(box.left + i * 8f * unit, box.top, box.left + (i + 1) * 8f * unit, box.bottom);
                canvas.translate(0, -4f * unit * IconMotion.dot(progress, i));
                super.draw(canvas);
                canvas.restoreToCount(dot);
            }
            canvas.restoreToCount(save);
            return;
        } else if (icon == R.drawable.ic_external) {
            canvas.translate(2f * unit * pulse, -2f * unit * pulse);
        } else if (icon == R.drawable.ic_download || icon == R.drawable.ic_update) {
            canvas.translate(0, (icon == R.drawable.ic_download ? 2f : -2f) * unit * pulse);
        } else if (icon == R.drawable.ic_search) {
            canvas.rotate(-16f * pulse, x, y);
            canvas.scale(1f + .08f * pulse, 1f + .08f * pulse, x, y);
        } else {
            float scale = .68f + .32f * progress + .20f * pulse;
            canvas.scale(scale, scale, x, y);
        }
        super.draw(canvas);
        canvas.restoreToCount(save);
    }
}
