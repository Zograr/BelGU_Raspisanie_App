package ru.zograr.belguschedule;

import android.animation.AnimatorInflater;
import android.content.Context;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

/** Icons use dp, independently of the baseline and scale of the surrounding text. */
final class UiIcons {
    private UiIcons() {}

    static ImageButton button(Context context, int icon, int color, String description) {
        ImageButton button = new ImageButton(context, null, 0);
        button.setPadding(0, 0, 0, 0);
        button.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        button.setImageDrawable(motion(context, icon));
        button.setColorFilter(color);
        button.setContentDescription(description);
        button.setFocusable(true);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) button.setTooltipText(description);
        press(button);
        return button;
    }

    static ImageView decoration(Context context, int icon, int color) {
        ImageView image = new ImageView(context);
        image.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        if (icon == R.drawable.ic_chevron_right) image.setDuplicateParentStateEnabled(true);
        show(image, icon);
        image.setColorFilter(color);
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return image;
    }

    private static MotionIcon motion(Context context, int icon) {
        return new MotionIcon(context.getDrawable(icon).mutate(), icon);
    }

    static void show(ImageView image, int icon) {
        MotionIcon drawable = motion(image.getContext(), icon);
        image.setImageDrawable(drawable);
        if (icon == R.drawable.ic_refresh) drawable.loading(true);
        else if (icon != R.drawable.ic_chevron_right) drawable.enter();
    }

    static void loading(ImageView image, boolean loading) {
        if (image != null && image.getDrawable() instanceof MotionIcon) {
            ((MotionIcon) image.getDrawable()).loading(loading);
        }
    }

    static void expanded(TextView label, boolean open) {
        if (label == null) return;
        Drawable icon = label.getCompoundDrawablesRelative()[2];
        if (icon instanceof MotionIcon) ((MotionIcon) icon).expanded(open);
    }

    static void loadingLabel(TextView label) {
        MotionIcon spinner = drawable(label, R.drawable.ic_refresh, 20);
        label.setCompoundDrawablePadding(dp(label, 8));
        label.setCompoundDrawablesRelative(spinner, null, null, null);
        spinner.loading(true);
    }

    /** Passing zero removes the previous icon from a recycled row. */
    static void end(TextView label, int icon, int sizeDp) {
        label.setCompoundDrawablePadding(icon == 0 ? 0 : dp(label, 3));
        label.setCompoundDrawablesRelative(null, null, drawable(label, icon, sizeDp), null);
    }

    static void search(TextView field) {
        field.setCompoundDrawablePadding(dp(field, 7));
        field.setCompoundDrawablesRelative(drawable(field, R.drawable.ic_search, 19), null, null, null);
    }

    private static MotionIcon drawable(TextView label, int icon, int sizeDp) {
        if (icon == 0) return null;
        MotionIcon drawable = motion(label.getContext(), icon);
        drawable.setTintList(label.getTextColors());
        int size = dp(label, sizeDp);
        drawable.setBounds(0, 0, size, size);
        return drawable;
    }

    // Let Android resolve the pressed state, including scroll cancellation and keyboard input.
    static void press(View control) {
        int motion = control instanceof ImageButton ? R.animator.press_icon : R.animator.press_scale;
        control.setStateListAnimator(AnimatorInflater.loadStateListAnimator(control.getContext(), motion));
    }

    static void appear(View view) {
        appear(view, 0);
    }

    static void appear(View view, long delay) {
        view.setTranslationY(dp(view, 8));
        view.setAlpha(.55f);
        view.animate().translationY(0).alpha(1).setStartDelay(delay).setDuration(185)
                .setInterpolator(new DecelerateInterpolator()).start();
    }

    private static int dp(View view, int value) {
        return Math.round(view.getResources().getDisplayMetrics().density * value);
    }
}
