package ru.zograr.belguschedule;

import android.app.Activity;
import android.app.Dialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Theme-aware, scrollable content with an always reachable close button. */
class StudySheet extends Dialog {
    final Activity host;
    final ScheduleTheme colors;
    final LinearLayout body;
    final LinearLayout header;
    final ScrollView scroll;

    StudySheet(Activity host, ScheduleTheme colors, String title) {
        super(host, colors.isDark() ? android.R.style.Theme_Material_Dialog_NoActionBar
                : android.R.style.Theme_Material_Light_Dialog_NoActionBar);
        this.host = host;
        this.colors = colors;
        setTitle(title);
        LinearLayout root = column();
        root.setPadding(dp(13), dp(8), dp(13), dp(12));
        header = new LinearLayout(host);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView heading = text(title, 21, colors.text, true);
        if (Build.VERSION.SDK_INT >= 28) heading.setAccessibilityHeading(true);
        heading.setPadding(dp(4), 0, dp(4), 0);
        header.addView(heading, new LinearLayout.LayoutParams(0, -2, 1));
        header.addView(icon(R.drawable.ic_close, "Закрыть", this::dismiss), square());
        root.addView(header, gap(0));
        scroll = new ScrollView(host);
        scroll.setClipToPadding(false);
        body = column();
        body.setPadding(0, 0, 0, dp(4));
        scroll.addView(body);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, -2, 1));
        setContentView(root);
        setCanceledOnTouchOutside(true);
        Window window = getWindow();
        if (window != null) {
            window.setBackgroundDrawable(shape(colors.background, colors.border, 22));
            window.setWindowAnimations(R.style.AppDialogMotion);
            window.setDimAmount(.5f);
            window.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
    }

    @Override protected void onStart() {
        super.onStart();
        Window window = getWindow();
        if (window != null) {
            int width = dp(host.getResources().getConfiguration().screenWidthDp);
            window.setLayout(Math.min(dp(540), width - dp(20)), -2);
        }
    }

    final int dp(int value) {
        return Math.round(host.getResources().getDisplayMetrics().density * value);
    }

    final LinearLayout.LayoutParams square() {
        return new LinearLayout.LayoutParams(dp(46), dp(46));
    }

    final LinearLayout.LayoutParams gap(int top) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(top);
        return params;
    }

    final LinearLayout column() {
        LinearLayout out = new LinearLayout(host);
        out.setOrientation(LinearLayout.VERTICAL);
        return out;
    }

    final GradientDrawable shape(int fill, int edge, int radius) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(fill);
        bg.setCornerRadius(dp(radius));
        bg.setStroke(dp(1), edge);
        return bg;
    }

    final LinearLayout card(boolean highlight) {
        LinearLayout box = column();
        box.setBackground(shape(highlight ? colors.accentSurface : colors.surface, colors.border, 16));
        box.setPadding(dp(13), dp(11), dp(13), dp(11));
        return box;
    }

    final TextView text(String label, int size, int color, boolean bold) {
        TextView view = new TextView(host);
        view.setText(label);
        view.setTextColor(color);
        view.setTextSize(size);
        if (bold) view.setTypeface(Typeface.DEFAULT_BOLD);
        return view;
    }

    final TextView note(String label) {
        return text(label, 13, colors.muted, false);
    }

    final TextView action(String label, boolean primary, Runnable click) {
        int ink = primary ? Color.WHITE : colors.accentText;
        int fill = primary ? colors.primary : colors.surface;
        TextView view = text(label, 15, ink, true);
        view.setGravity(Gravity.CENTER);
        view.setMinHeight(dp(46));
        view.setPadding(dp(10), dp(8), dp(10), dp(8));
        view.setBackground(new RippleDrawable(ColorStateList.valueOf(ink & 0x22ffffff),
                shape(fill, primary ? fill : colors.border, 14), null));
        view.setFocusable(true);
        view.setOnClickListener(v -> click.run());
        UiIcons.press(view);
        return view;
    }

    final ImageButton icon(int drawable, String label, Runnable click) {
        ImageButton view = UiIcons.button(host, drawable, colors.accentText, label);
        view.setOnClickListener(v -> click.run());
        view.setBackground(new RippleDrawable(ColorStateList.valueOf(colors.accentText & 0x22ffffff),
                shape(Color.TRANSPARENT, Color.TRANSPARENT, 15), null));
        return view;
    }
}
