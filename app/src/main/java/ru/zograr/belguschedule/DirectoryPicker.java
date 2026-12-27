package ru.zograr.belguschedule;

import android.app.Dialog;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ImageButton;
import android.widget.ListView;
import android.widget.TextView;

/** The visible rows are recycled. The selection always uses the source catalog index. */
final class DirectoryPicker extends Dialog {
    enum Kind {
        BUILDING("Корпуса", "Номер или название"),
        ROOM("Аудитории", "Номер аудитории"),
        FACULTY("Факультеты", "Название факультета"),
        DEPARTMENT("Кафедры", "Название кафедры");

        final String title;
        final String hint;

        Kind(String title, String hint) {
            this.title = title;
            this.hint = hint;
        }
    }

    interface Selection { void pick(int index); }

    private final Kind kind;
    private final EditText search;
    private final ListView list;

    DirectoryPicker(Context owner, int style, ScheduleTheme colors, Kind kind, String[] labels,
                    int checked, Bundle restore, Selection selection) {
        super(owner, style);
        this.kind = kind;
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setTitle(kind.title);
        setCanceledOnTouchOutside(true);
        Context context = getContext();
        boolean shortScreen = context.getResources().getConfiguration().screenHeightDp < 420;
        LinearLayout body = new LinearLayout(context);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(12), dp(shortScreen ? 4 : 10), dp(12), dp(8));
        body.setFocusableInTouchMode(true);

        LinearLayout bar = new LinearLayout(context);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        body.addView(bar, new LinearLayout.LayoutParams(-1, -2));
        ImageButton close = icon(R.drawable.ic_back, "Закрыть", colors.text);
        close.setOnClickListener(v -> dismiss());
        bar.addView(close, new LinearLayout.LayoutParams(dp(48), dp(48)));
        if (!shortScreen) {
            TextView title = new TextView(context);
            title.setText(kind.title);
            title.setTextColor(colors.text);
            title.setTextSize(18);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            title.setPadding(dp(6), 0, 0, 0);
            bar.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        }

        LinearLayout field = new LinearLayout(context);
        field.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable edge = new GradientDrawable();
        edge.setColor(colors.background);
        edge.setCornerRadius(dp(15));
        edge.setStroke(dp(1), colors.border);
        field.setBackground(edge);
        if (shortScreen) bar.addView(field, new LinearLayout.LayoutParams(0, -2, 1));
        else body.addView(field, new LinearLayout.LayoutParams(-1, -2));

        search = new EditText(context);
        search.setHint(kind.hint);
        search.setTextColor(colors.text);
        search.setHintTextColor(colors.muted);
        UiIcons.search(search);
        search.setTextSize(15);
        search.setMinHeight(dp(48));
        search.setPadding(dp(12), dp(6), dp(4), dp(6));
        search.setBackground(null);
        search.setSingleLine(true);
        search.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        search.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        search.setFilters(new InputFilter[]{new InputFilter.LengthFilter(120)});
        field.addView(search, new LinearLayout.LayoutParams(0, -2, 1));
        ImageButton clear = icon(R.drawable.ic_close, "Очистить поиск", colors.muted);
        clear.setOnClickListener(v -> search.setText(""));
        field.addView(clear, new LinearLayout.LayoutParams(dp(48), dp(48)));

        list = new ListView(context);
        list.setDivider(new ColorDrawable(colors.border));
        list.setDividerHeight(dp(1));
        body.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));
        TextView empty = new TextView(context);
        empty.setText("Ничего не найдено");
        empty.setGravity(Gravity.CENTER);
        empty.setTextColor(colors.muted);
        empty.setTextSize(15);
        body.addView(empty, new LinearLayout.LayoutParams(-1, 0, 1));
        list.setEmptyView(empty);

        String query = restore == null ? "" : restore.getString("query", "");
        search.setText(query);
        search.setSelection(query.length());
        clear.setVisibility(query.isEmpty() ? View.GONE : View.VISIBLE);
        DirectoryChoices choices = new DirectoryChoices(labels);
        class Rows extends BaseAdapter {
            int[] visible = choices.filter(query);

            @Override public int getCount() { return visible.length; }
            @Override public String getItem(int position) { return labels[visible[position]]; }
            @Override public long getItemId(int position) { return visible[position]; }

            @Override public View getView(int position, View recycled, ViewGroup parent) {
                TextView row = (TextView) recycled;
                if (row == null) {
                    row = new TextView(context);
                    row.setGravity(Gravity.CENTER_VERTICAL);
                    row.setPadding(dp(10), dp(10), dp(10), dp(10));
                    row.setMinHeight(dp(48));
                    row.setTextSize(15);
                    UiIcons.press(row);
                }
                boolean selected = visible[position] == checked;
                row.setText(getItem(position));
                row.setContentDescription(selected ? "Выбрано. " + getItem(position) : null);
                row.setTextColor(selected ? colors.accentText : colors.text);
                UiIcons.end(row, selected ? R.drawable.ic_check : 0, 20);
                row.setBackgroundColor(selected ? colors.accentSurface : Color.TRANSPARENT);
                row.setTypeface(selected ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
                return row;
            }
        }
        Rows rows = new Rows();
        list.setAdapter(rows);
        list.setOnItemClickListener((parent, view, position, id) -> {
            dismiss();
            selection.pick((int) id);
        });
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence value, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence value, int start, int before, int count) {
                if (value.length() == 0) {
                    clear.setVisibility(View.GONE);
                } else if (clear.getVisibility() != View.VISIBLE) {
                    clear.setVisibility(View.VISIBLE);
                    UiIcons.appear(clear);
                }
                rows.visible = choices.filter(value.toString());
                rows.notifyDataSetChanged();
                list.setSelection(0);
            }
            @Override public void afterTextChanged(Editable value) {}
        });
        setContentView(body);
        body.requestFocus();
        list.setSelection(restore == null ? Math.max(0, checked) : restore.getInt("first"));
    }

    @Override protected void onStart() {
        super.onStart();
        Window window = getWindow();
        if (window == null) return;
        Configuration config = getContext().getResources().getConfiguration();
        window.setLayout(dp(Math.min(config.screenWidthDp - 24, 520)),
                dp(Math.min(config.screenHeightDp - 54, 590)));
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
                | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    }

    Bundle snapshot() {
        Bundle state = new Bundle();
        state.putString("picker", kind.name());
        state.putString("query", search.getText().toString());
        state.putInt("first", Math.max(0, list.getFirstVisiblePosition()));
        return state;
    }

    private ImageButton icon(int icon, String label, int color) {
        ImageButton view = UiIcons.button(getContext(), icon, color, label);
        view.setBackgroundResource(android.R.drawable.list_selector_background);
        return view;
    }

    private int dp(int value) {
        return Math.round(value * getContext().getResources().getDisplayMetrics().density);
    }
}
