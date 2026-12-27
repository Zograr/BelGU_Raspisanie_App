package ru.zograr.belguschedule;

import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.text.InputType;
import android.text.TextUtils;
import android.text.method.PasswordTransformationMethod;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.inputmethod.EditorInfo;
import android.webkit.WebView;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

/** Native controls use exactly the same palette as the schedule and subject card. */
final class PegasViews {
    static final String BROWSER = "Открыть в\u00a0браузере";

    private final PegasActivity activity;
    private final ScheduleTheme colors;
    private final FrameLayout body;
    private final ProgressBar progress;
    private final TextView heading;
    private final ImageButton tasks;
    private WebView web;
    private ScrollView overlay;
    private EditText login, password;
    private CheckBox remember;
    private TextView message, signIn;
    private boolean savedLogin;
    private AlertDialog popup;

    PegasViews(PegasActivity activity, ScheduleTheme colors, WebView web) {
        this.activity = activity;
        this.colors = colors;
        this.web = web;
        LinearLayout root = column();
        root.setBackgroundColor(colors.background);
        LinearLayout bar = row();
        bar.setPadding(dp(8), dp(4), dp(8), dp(4));
        GradientDrawable gradient = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{colors.headerStart, colors.headerEnd});
        bar.setBackground(gradient);
        bar.addView(headerButton(R.drawable.ic_back, "Назад", activity::onBackPressed), square());
        LinearLayout titles = column();
        titles.setPadding(dp(12), 0, dp(8), 0);
        heading = label("Пегас", 18, Color.WHITE, true);
        heading.setSingleLine();
        heading.setEllipsize(TextUtils.TruncateAt.END);
        titles.addView(heading);
        titles.addView(label("pegas.bsuedu.ru", 11, 0xefffffff, false));
        bar.addView(titles, new LinearLayout.LayoutParams(0, -2, 1));
        tasks = headerButton(R.drawable.ic_calendar, "Ближайшие задания", activity::showTasks);
        tasks.setVisibility(View.GONE);
        bar.addView(tasks, square());
        bar.addView(headerButton(R.drawable.ic_more, "Меню Пегаса", activity::menu), square());
        root.addView(bar);
        progress = new ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal);
        progress.setProgressTintList(ColorStateList.valueOf(colors.accentText));
        progress.setIndeterminateTintList(ColorStateList.valueOf(colors.primary));
        progress.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        root.addView(progress, new LinearLayout.LayoutParams(-1, dp(3)));
        body = new FrameLayout(activity);
        root.addView(body, new LinearLayout.LayoutParams(-1, 0, 1));
        body.addView(web, new FrameLayout.LayoutParams(-1, -1));
        if (Build.VERSION.SDK_INT >= 30) {
            activity.getWindow().setDecorFitsSystemWindows(false);
            root.setOnApplyWindowInsetsListener((view, insets) -> {
                android.graphics.Insets edges = insets.getInsets(WindowInsets.Type.systemBars()
                        | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                bar.setPadding(dp(8), edges.top + dp(4), dp(8), dp(4));
                view.setPadding(edges.left, 0, edges.right, edges.bottom);
                return WindowInsets.CONSUMED;
            });
        }
        activity.setContentView(root);
        SystemBars.apply(activity.getWindow(), colors.headerStart, colors.background, false, !colors.isDark());
    }

    void progress(int value) {
        progress.setVisibility(value >= 100 ? View.INVISIBLE : View.VISIBLE);
        progress.setIndeterminate(value < 0);
        if (value >= 0) progress.setProgress(value);
    }

    void beginNavigation() {
        tasks.setVisibility(View.GONE);
        if (web != null) {
            web.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            web.setVisibility(View.INVISIBLE);
        }
        progress(-1);
    }

    private LinearLayout cover() {
        removeOverlay();
        beginNavigation();
        overlay = new ScrollView(activity);
        overlay.setFillViewport(true);
        overlay.setBackgroundColor(colors.background);
        FrameLayout center = new FrameLayout(activity) {
            @Override protected void onMeasure(int widthSpec, int heightSpec) {
                // The window can shrink after rotation, split-screen or a display cutout.
                int width = Math.max(0, MeasureSpec.getSize(widthSpec) - getPaddingLeft() - getPaddingRight());
                getChildAt(0).getLayoutParams().width = Math.min(width, dp(500));
                super.onMeasure(widthSpec, heightSpec);
            }
        };
        center.setPadding(dp(16), dp(20), dp(16), dp(20));
        LinearLayout box = column();
        box.setPadding(dp(16), dp(20), dp(16), dp(16));
        box.setBackground(shape(colors.surface, colors.border, 16));
        center.addView(box, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER));
        overlay.addView(center);
        body.addView(overlay, new FrameLayout.LayoutParams(-1, -1));
        return box;
    }

    private void removeOverlay() {
        if (password != null) password.getText().clear();
        if (overlay != null) body.removeView(overlay);
        overlay = null;
        login = null;
        password = null;
        remember = null;
        signIn = null;
        message = null;
    }

    void website(String title, boolean signedIn) {
        tasks.setVisibility(signedIn ? View.VISIBLE : View.GONE);
        removeOverlay();
        heading.setText(title.isEmpty() ? "Пегас" : title);
        web.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        web.setVisibility(View.VISIBLE);
        progress(100);
    }

    void waiting(String title) {
        heading.setText("Пегас");
        LinearLayout box = cover();
        TextView text = label(title, 17, colors.text, true);
        text.setGravity(Gravity.CENTER);
        text.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        UiIcons.loadingLabel(text);
        box.addView(text);
        progress(-1);
    }

    void error(String description) {
        heading.setText("Пегас");
        LinearLayout box = cover();
        box.addView(label("Не удалось открыть страницу", 21, colors.text, true));
        box.addView(label(description, 15, colors.muted, false), spaced(9));
        TextView retry = button("Повторить", true, activity::retry);
        UiIcons.end(retry, R.drawable.ic_refresh, 18);
        box.addView(retry, spaced(20));
        UiIcons.appear(box);
        box.addView(button(BROWSER, false, activity::browser), spaced(8));
        progress(100);
    }

    boolean showingLogin() {
        return signIn != null;
    }

    void login(String subject, boolean saved, String error) {
        heading.setText("Пегас");
        LinearLayout box = cover();
        UiIcons.appear(box);
        savedLogin = saved;
        box.addView(label("Вход в Пегас", 22, colors.text, true));
        String context = subject.isEmpty() ? "Войди с учётной записью БелГУ, чтобы открыть свои курсы."
                : "Откроется курс «" + subject + "»";
        box.addView(label(context, 14, colors.muted, false), spaced(8));
        message = label("", 14, colors.accentText, true);
        message.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        box.addView(message, spaced(12));
        notice(error);
        if (!saved) {
            box.addView(label("Логин или почта БелГУ", 14, colors.text, true), spaced(18));
            login = field(false);
            box.addView(login, spaced(6));
            LinearLayout line = row();
            TextView passwordLabel = label("Пароль", 14, colors.text, true);
            line.addView(passwordLabel, new LinearLayout.LayoutParams(0, -2, 1));
            password = field(true);
            TextView show = label("Показать", 13, colors.accentText, true);
            show.setContentDescription("Показать пароль");
            show.setGravity(Gravity.CENTER);
            show.setMinHeight(dp(48));
            show.setPadding(dp(6), 0, dp(2), 0);
            show.setFocusable(true);
            UiIcons.press(show);
            show.setOnClickListener(v -> {
                int position = password.getSelectionStart();
                boolean hidden = password.getTransformationMethod() != null;
                password.setTransformationMethod(hidden ? null : PasswordTransformationMethod.getInstance());
                show.setText(hidden ? "Скрыть" : "Показать");
                show.setContentDescription(hidden ? "Скрыть пароль" : "Показать пароль");
                password.setSelection(Math.max(0, position));
            });
            line.addView(show);
            box.addView(line, spaced(4));
            box.addView(password, spaced(0));
            remember = new CheckBox(activity);
            remember.setText("Запомнить вход на этом устройстве");
            remember.setTextColor(colors.text);
            remember.setTextSize(14);
            remember.setMinHeight(dp(48));
            remember.setSaveEnabled(false);
            remember.setButtonTintList(ColorStateList.valueOf(colors.accentText));
            UiIcons.press(remember);
            box.addView(remember, spaced(7));
            TextView hint = label("После успешного входа приложение зашифрует логин и пароль и сохранит их на телефоне.",
                    13, colors.muted, false);
            hint.setVisibility(View.GONE);
            remember.setOnCheckedChangeListener((check, checked) -> hint.setVisibility(checked ? View.VISIBLE : View.GONE));
            box.addView(hint);
            login.setOnEditorActionListener((v, action, key) -> {
                if (action != EditorInfo.IME_ACTION_NEXT) return false;
                password.requestFocus();
                return true;
            });
            password.setOnEditorActionListener((v, action, key) -> {
                if (action != EditorInfo.IME_ACTION_DONE) return false;
                signIn.performClick();
                return true;
            });
        }
        signIn = button(saved ? "Войти сохранённым аккаунтом" : "Войти", true, this::submit);
        box.addView(signIn, spaced(16));
        if (saved) {
            box.addView(button("Сменить аккаунт", false, activity::forgetDialog), spaced(9));
        } else {
            TextView recover = link("Восстановить пароль", activity::recover);
            UiIcons.end(recover, R.drawable.ic_external, 16);
            box.addView(recover, spaced(4));
        }
        box.addView(link("Войти через форму сайта", activity::manualLogin));
        progress(100);
    }

    private void submit() {
        if (!signIn.isEnabled()) return;
        if (savedLogin) {
            activity.signInSaved();
            return;
        }
        String user = login.getText().toString().trim();
        if (user.isEmpty() || password.length() == 0) {
            notice(user.isEmpty() ? "Введи логин или почту БелГУ." : "Введи пароль.");
            (user.isEmpty() ? login : password).requestFocus();
            return;
        }
        activity.signIn(new PegasAccountStore.Account(user, password.getText().toString()), remember.isChecked());
    }

    void notice(String notice) {
        if (message == null) return;
        message.setText(notice);
        message.setVisibility(notice.isEmpty() ? View.GONE : View.VISIBLE);
    }

    void busy() {
        if (password != null) password.getText().clear();
        waiting("Выполняю вход…");
    }

    void choices(String title, String detail, String[] labels, Runnable[] actions) {
        if (popup != null) popup.dismiss();
        LinearLayout box = column();
        box.setPadding(dp(18), dp(18), dp(18), dp(16));
        box.addView(label(title, 21, colors.text, true));
        if (!detail.isEmpty()) box.addView(label(detail, 14, colors.muted, false), spaced(7));
        ScrollView scroll = new ScrollView(activity);
        scroll.addView(box);
        AlertDialog dialog = new AlertDialog.Builder(activity, colors.isDark()
                ? android.R.style.Theme_Material_Dialog_Alert : android.R.style.Theme_Material_Light_Dialog_Alert)
                .setView(scroll).create();
        popup = dialog;
        for (int i = 0; i < labels.length; i++) {
            final Runnable action = actions[i];
            TextView choice = button(labels[i], i == 0, () -> {
                dialog.dismiss();
                action.run();
            });
            box.addView(choice, spaced(i == 0 ? 16 : 8));
            UiIcons.appear(choice, Math.min(i, 5) * 18);
        }
        dialog.getWindow().setBackgroundDrawable(shape(colors.surface, colors.border, 23));
        dialog.getWindow().setWindowAnimations(R.style.AppDialogMotion);
        dialog.show();
    }

    void destroy() {
        if (popup != null) popup.dismiss();
        removeOverlay();
        if (web != null) body.removeView(web);
        web = null;
    }

    private EditText field(boolean secret) {
        EditText field = new EditText(activity);
        field.setTextSize(16);
        field.setTextColor(colors.text);
        field.setHintTextColor(colors.muted);
        field.setHint(secret ? "Введи пароль" : "Логин или почта");
        field.setSingleLine();
        field.setInputType(InputType.TYPE_CLASS_TEXT | (secret ? InputType.TYPE_TEXT_VARIATION_PASSWORD
                : InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS));
        field.setImeOptions(secret ? EditorInfo.IME_ACTION_DONE : EditorInfo.IME_ACTION_NEXT);
        field.setMinHeight(dp(51));
        field.setPadding(dp(14), dp(10), dp(10), dp(10));
        field.setBackground(shape(colors.background, colors.border, 15));
        field.setSaveEnabled(false);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            field.setAutofillHints(secret ? View.AUTOFILL_HINT_PASSWORD : View.AUTOFILL_HINT_USERNAME);
        }
        return field;
    }

    private TextView button(String title, boolean primary, Runnable click) {
        TextView text = link(title, click);
        text.setPadding(dp(12), dp(11), dp(12), dp(11));
        text.setTextSize(15);
        int fill = primary ? colors.primary : colors.surface;
        text.setTextColor(primary ? Color.WHITE : colors.accentText);
        if (BROWSER.equals(title)) UiIcons.end(text, R.drawable.ic_external, 17);
        text.setBackground(new RippleDrawable(ColorStateList.valueOf(0x28888888),
                shape(fill, primary ? fill : colors.border, 16), null));
        return text;
    }

    private TextView link(String title, Runnable click) {
        TextView view = label(title, 14, colors.accentText, true);
        view.setGravity(Gravity.CENTER);
        view.setMinHeight(dp(48));
        view.setFocusable(true);
        view.setOnClickListener(v -> click.run());
        UiIcons.press(view);
        return view;
    }

    private ImageButton headerButton(int icon, String description, Runnable click) {
        ImageButton button = UiIcons.button(activity, icon, Color.WHITE, description);
        button.setOnClickListener(v -> click.run());
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x38ffffff),
                shape(0x24ffffff, 0x52ffffff, 25), null));
        return button;
    }

    private TextView label(String value, int size, int color, boolean bold) {
        TextView view = new TextView(activity);
        view.setText(value);
        view.setTextColor(color);
        view.setTextSize(size);
        if (bold) view.setTypeface(Typeface.DEFAULT_BOLD);
        return view;
    }

    private GradientDrawable shape(int color, int stroke, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(radius));
        shape.setStroke(dp(1), stroke);
        return shape;
    }

    private LinearLayout column() {
        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        return box;
    }

    private LinearLayout row() {
        LinearLayout box = new LinearLayout(activity);
        box.setGravity(Gravity.CENTER_VERTICAL);
        return box;
    }

    private LinearLayout.LayoutParams spaced(int top) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(top);
        return params;
    }

    private LinearLayout.LayoutParams square() {
        return new LinearLayout.LayoutParams(dp(48), dp(48));
    }

    private int dp(int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }
}
