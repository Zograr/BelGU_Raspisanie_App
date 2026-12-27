package ru.zograr.belguschedule;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Rect;
import android.os.Build;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.LinearLayout;

/** Only the details change height. The parent scroll view and its other rows retain their state. */
final class LessonReveal extends LinearLayout {
    private ValueAnimator running;
    private boolean open;

    LessonReveal(Context context) {
        super(context);
        setOrientation(VERTICAL);
        setVisibility(GONE);
    }

    boolean isOpen() {
        return open;
    }

    void reveal(boolean visible, boolean animate) {
        if (open == visible) return;
        open = visible;
        int from = getVisibility() == GONE ? 0 : getHeight();
        stop();
        View parent = getParent() instanceof View ? (View) getParent() : null;
        int width = parent == null ? 0 : parent.getWidth() - parent.getPaddingLeft() - parent.getPaddingRight();
        boolean motion = animate && isAttachedToWindow() && motionAllowed();
        if (!motion || width <= 0) {
            finish();
            if (animate && visible) showDetails(false);
            return;
        }
        setVisibility(VISIBLE);
        measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
        int full = getMeasuredHeight();
        if (full == 0) {
            finish();
            return;
        }
        running = ValueAnimator.ofInt(from, visible ? full : 0);
        running.setDuration(visible ? 215 : 165);
        running.setInterpolator(new DecelerateInterpolator());
        running.addUpdateListener(a -> {
            int height = (int) a.getAnimatedValue();
            getLayoutParams().height = height;
            setAlpha(Math.min(1f, 1.4f * height / full));
            requestLayout();
        });
        running.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                if (running == animation) {
                    running = null;
                    finish();
                    if (open) showDetails(true);
                }
            }
        });
        running.start();
    }

    private void showDetails(boolean animate) {
        post(() -> {
            if (!open || !isShown() || !isAttachedToWindow()) return;
            Rect area = new Rect();
            getDrawingRect(area);
            requestRectangleOnScreen(area, !animate);
        });
    }

    private boolean motionAllowed() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) return ValueAnimator.areAnimatorsEnabled();
        return Settings.Global.getFloat(getContext().getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0;
    }

    private void stop() {
        ValueAnimator old = running;
        running = null;
        if (old != null) old.cancel();
    }

    private void finish() {
        getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;
        setAlpha(1f);
        setVisibility(open ? VISIBLE : GONE);
        requestLayout();
    }

    @Override protected void onDetachedFromWindow() {
        if (running != null) {
            stop();
            finish();
        }
        super.onDetachedFromWindow();
    }
}
