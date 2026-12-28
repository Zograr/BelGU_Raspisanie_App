package ru.zograr.belguschedule;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.util.SizeF;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import ru.zograr.belguschedule.WidgetLayout.PausePosition;

public class ScheduleWidgetProvider extends AppWidgetProvider {
    private static final String KEY_THEME_MODE = "theme_mode";
    private static final Pattern RAW_LESSON_PREFIX = Pattern.compile(
            "(?iu)^(?:лек\\.|практ\\.|пр\\.з\\.|пр\\.|лаб\\.|сем\\.|конс\\.|экз\\.|зач\\.)\\s*");
    private static final Pattern FORMATTED_LESSON_PREFIX = Pattern.compile(
            "(?iu)^(?:Лекция|Практика|Лабораторная)\\s*•\\s*");
    private static final Pattern SUBGROUP_PREFIX = Pattern.compile(
            "(?iu)^(?:(?:[12])\\s*(?:подгруппа|п/г)?|п/г\\s*[12])\\s*•\\s*");
    private static final Pattern SUBGROUP_NUMBER = Pattern.compile("[12]");
    private static final String ROOM_SEGMENT = "\\p{L}?\\d+\\p{L}?";
    private static final String ROOM_NUMBER = ROOM_SEGMENT + "(?:\\s*[-/]\\s*" + ROOM_SEGMENT + ")*";
    private static final String ROOM_LIST = ROOM_NUMBER + "(?:\\s*[,;]\\s*" + ROOM_NUMBER + ")*";
    private static final Pattern ROOM_WITH_LABEL = Pattern.compile(
            "(?iu)(?<!\\p{L})(?:аудитория|ауд\\.?)[\\s:.]+(?:№\\s*)?(" + ROOM_LIST + "|\\p{L}+)");
    private static final Pattern ROOM_WITHOUT_LABEL = Pattern.compile(
            "(?<![\\p{L}\\p{N}/-])(" + ROOM_LIST + ")(?![\\p{L}\\p{N}/-])");
    private static final Pattern WIDGET_BUILDING = Pattern.compile(
            "(?iu)(?:(?:учебный\\s+)?(?:корпус|корп\\.)\\s*№?\\s*(\\d+\\p{L}?)"
                    + "|(?<![\\p{L}\\p{N}/-])(\\d+\\p{L}?)\\s+(?:учебный\\s+)?корпус)");

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] appWidgetIds) {
        WidgetUpdates.receive(context, goAsync(), WidgetUpdates.RENDER | WidgetUpdates.ALARMS);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager, int id, Bundle options) {
        WidgetUpdates.resize(context, goAsync(), id);
    }

    @Override
    public void onEnabled(Context context) {
        WidgetUpdates.receive(context, goAsync(), WidgetUpdates.ALARMS);
    }

    @Override
    public void onDisabled(Context context) {
        WidgetUpdates.receive(context, goAsync(), WidgetUpdates.ALARMS);
    }

    static boolean hasWidgets(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        for (WidgetType type : WidgetType.values()) {
            if (manager.getAppWidgetIds(new ComponentName(context, type.provider)).length > 0) return true;
        }
        return false;
    }

    static void updateAllWidgets(Context context) {
        WidgetUpdates.enqueue(context, WidgetUpdates.RENDER, null);
    }

    static void render(Context context, Set<Integer> resized) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        WidgetSchedule schedule = null;
        WidgetTheme theme = null;
        for (WidgetType type : WidgetType.values()) {
            int[] ids = manager.getAppWidgetIds(new ComponentName(context, type.provider));
            for (int id : ids) {
                if (resized != null && !resized.contains(id)) continue;
                if (schedule == null) {
                    schedule = WidgetSchedule.load(context);
                    theme = WidgetTheme.from(context);
                }
                try {
                    renderWidget(context, manager, id, type, schedule, theme);
                } catch (RuntimeException error) {
                    // A host can remove or resize one widget while the others are being updated.
                    Log.w("BelGUWidgets", "Could not update " + type, error);
                }
            }
        }
    }

    private static void renderWidget(Context context, AppWidgetManager manager, int id, WidgetType type,
                                     WidgetSchedule schedule, WidgetTheme theme) {
        Intent intent = new Intent(context, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                100 + id,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Intent refreshIntent = new Intent(context, DailyUpdateReceiver.class);
        refreshIntent.setAction(DailyUpdateReceiver.ACTION_REFRESH_WIDGETS);
        PendingIntent refreshPendingIntent = PendingIntent.getBroadcast(
                context,
                5000 + id,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        float scale = context.getResources().getConfiguration().fontScale;
        RemoteViews variants = widgetViews(manager.getAppWidgetOptions(id), type, scale, layout -> {
            RemoteViews views = type == WidgetType.TODAY
                    ? buildTodayWidget(context, schedule, theme, layout)
                    : buildPairWidget(context, type, schedule, theme, layout);
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent);
            views.setOnClickPendingIntent(R.id.widget_refresh, refreshPendingIntent);
            return views;
        });
        manager.updateAppWidget(id, variants);
    }

    private interface WidgetViews {
        RemoteViews create(WidgetLayout layout);
    }

    private static RemoteViews widgetViews(Bundle options, WidgetType type, float scale, WidgetViews factory) {
        if (Build.VERSION.SDK_INT >= 31) {
            List<?> sizes = options.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES);
            if (sizes != null && !sizes.isEmpty()) {
                // A launcher can report the same dimensions for several display configurations.
                Map<SizeF, RemoteViews> variants = new LinkedHashMap<>();
                for (Object value : sizes) {
                    if (!(value instanceof SizeF)) continue;
                    SizeF size = (SizeF) value;
                    if (size.getWidth() < 1 || size.getHeight() < 1 || variants.containsKey(size)) continue;
                    // RemoteViews supports at most 16 size variants. Use the bounds if they don't fit.
                    if (variants.size() == 16) {
                        variants.clear();
                        break;
                    }
                    variants.put(size, factory.create(new WidgetLayout(
                            (int) size.getWidth(), (int) size.getHeight(), scale)));
                }
                if (variants.size() == 1) return variants.values().iterator().next();
                if (!variants.isEmpty()) return new RemoteViews(variants);
            }
        }

        boolean narrow = type == WidgetType.COMPACT || type == WidgetType.TIME;
        int minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH);
        int minHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT);
        if (minWidth <= 0) minWidth = narrow ? 110 : 250;
        if (minHeight <= 0) minHeight = type == WidgetType.TODAY ? 180 : type == WidgetType.COMPACT ? 60 : 110;
        int maxWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH);
        int maxHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT);
        WidgetLayout portrait = WidgetLayout.fromBounds(minWidth, minHeight, maxWidth, maxHeight, scale, false);
        WidgetLayout landscape = WidgetLayout.fromBounds(minWidth, minHeight, maxWidth, maxHeight, scale, true);
        RemoteViews upright = factory.create(portrait);
        if (portrait.width == landscape.width && portrait.height == landscape.height) return upright;
        return new RemoteViews(factory.create(landscape), upright);
    }

    private static RemoteViews buildPairWidget(Context context, WidgetType type, WidgetSchedule schedule,
                                               WidgetTheme theme, WidgetLayout layout) {
        boolean compact = type == WidgetType.COMPACT;
        boolean detailed = type == WidgetType.NEXT;
        int resource = compact ? R.layout.widget_compact_pair
                : detailed ? R.layout.widget_next_pair : R.layout.widget_time_pair;
        RemoteViews views = new RemoteViews(context.getPackageName(), resource);
        theme.applyBase(views);
        theme.badge(views, R.id.widget_status);
        theme.refreshIcon(views);
        theme.text(views, R.id.widget_time, theme.main);
        theme.text(views, R.id.widget_lesson, compact ? theme.sub : theme.main);

        ScheduleDataHelper.WidgetPair pair = schedule.pair;
        String time = safe(pair.time).replace(" - ", "–");
        String lesson = widgetLessonFromText(pair.lesson, schedule.showSubgroup);
        String place = compact ? "" : formatWidgetPlace(pair.place);
        boolean small = layout.height < (compact ? 78 : detailed ? 146 : 134);
        int unit = TypedValue.COMPLEX_UNIT_DIP;
        float clockSize = layout.timeSize(compact ? 20 : detailed ? 22 : 28,
                compact ? (small ? 13 : 20) : (small ? 19 : 28));
        if (!time.contains(":")) clockSize = Math.min(clockSize, layout.width < 160 ? 11 : 17);
        float lessonSize = layout.size(detailed ? 15 : 12, compact ? (small ? 10 : 14) : (small ? 14 : 17));
        float placeSize = place.isEmpty() ? 0 : layout.size(12, small ? 12 : 14);
        PausePosition position = layout.pausePosition(pair.breakTime, compact, detailed, clockSize);
        boolean below = position == PausePosition.BELOW;
        boolean inBadge = position == PausePosition.BADGE;
        float pauseSize = layout.pauseSize(position, clockSize);
        float updatedSize = detailed && layout.height >= (below ? 150 : 125) ? layout.size(10, 12) : 0;
        String status = layout.status(schedule.status(detailed), detailed);
        String pause = layout.pairPause(pair.breakTime, position);
        String description = pair.breakTime.isEmpty() ? "" : "Пятиминутка " + pair.breakTime;
        views.setTextViewText(R.id.widget_status, inBadge ? status + "\n" + pause : status);
        views.setInt(R.id.widget_status, "setMaxLines", inBadge ? 2 : 1);
        views.setContentDescription(R.id.widget_status, schedule.description() + (inBadge ? ". " + description : ""));
        views.setViewVisibility(R.id.widget_break_side, position == PausePosition.BESIDE ? View.VISIBLE : View.GONE);
        views.setViewVisibility(R.id.widget_break_below, below ? View.VISIBLE : View.GONE);
        if (below || position == PausePosition.BESIDE) {
            int breakId = below ? R.id.widget_break_below : R.id.widget_break_side;
            views.setTextViewText(breakId, pause);
            views.setContentDescription(breakId, description);
            views.setTextViewTextSize(breakId, unit, pauseSize);
            theme.text(views, breakId, theme.sub);
        }
        views.setTextViewText(R.id.widget_time, time);
        views.setTextViewText(R.id.widget_lesson, lesson);
        float statusSize = layout.size(compact ? 10 : 11, layout.width < 160 ? 10 : 13);
        views.setTextViewTextSize(R.id.widget_status, unit, inBadge ? (compact || layout.width < 125 ? 9 : 10) : statusSize);
        views.setTextViewTextSize(R.id.widget_time, unit, clockSize);
        views.setTextViewTextSize(R.id.widget_lesson, unit, lessonSize);
        views.setInt(R.id.widget_lesson, "setMaxLines",
                layout.lessonLines(compact, detailed, clockSize, lessonSize, placeSize, updatedSize, below ? pauseSize : 0));
        if (!compact) {
            theme.text(views, R.id.widget_place, theme.sub);
            views.setTextViewText(R.id.widget_place, layout.place(place));
            views.setContentDescription(R.id.widget_place, place);
            views.setViewVisibility(R.id.widget_place, place.isEmpty() ? View.GONE : View.VISIBLE);
            if (!place.isEmpty()) views.setTextViewTextSize(R.id.widget_place, unit, placeSize);
        }
        if (detailed) {
            theme.text(views, R.id.widget_title, theme.main);
            views.setViewVisibility(R.id.widget_title,
                    layout.showPairTitle() && !inBadge ? View.VISIBLE : View.GONE);
            theme.text(views, R.id.widget_updated, theme.muted);
            views.setTextViewTextSize(R.id.widget_title, unit, layout.size(14, layout.width < 300 ? 13 : 16));
            views.setTextViewText(R.id.widget_updated, safe(pair.updated));
            views.setViewVisibility(R.id.widget_updated, updatedSize > 0 ? View.VISIBLE : View.GONE);
            if (updatedSize > 0) views.setTextViewTextSize(R.id.widget_updated, unit, updatedSize);
        }
        return views;
    }

    private static RemoteViews buildTodayWidget(Context context, WidgetSchedule schedule, WidgetTheme theme,
                                                WidgetLayout layout) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_today_schedule);
        theme.applyBase(views);
        theme.text(views, R.id.widget_today_title, theme.main);
        theme.badge(views, R.id.widget_today_date);
        theme.refreshIcon(views);
        theme.text(views, R.id.widget_updated, theme.muted);
        views.removeAllViews(R.id.widget_pairs_container);

        views.setTextViewText(R.id.widget_today_title, layout.dayTitle(schedule.title));
        views.setContentDescription(R.id.widget_today_title, schedule.title);
        views.setTextViewText(R.id.widget_today_date, layout.dayDate(schedule.date));
        views.setContentDescription(R.id.widget_today_date, schedule.date);
        int visible = Math.min(schedule.pairs.size(), layout.rows());
        views.setTextViewTextSize(R.id.widget_today_title, TypedValue.COMPLEX_UNIT_DIP, layout.size(15, 16));
        views.setTextViewTextSize(R.id.widget_today_date, TypedValue.COMPLEX_UNIT_DIP, layout.size(10, 12));
        views.setTextViewTextSize(R.id.widget_updated, TypedValue.COMPLEX_UNIT_DIP, layout.size(9, 11));
        for (int i = 0; i < visible; i++) {
            ScheduleDataHelper.PairInfo info = schedule.pairs.get(i);
            String separator = layout.width < 185 ? "\n" : "  ·  ";
            String main = safe(info.time).replace(" - ", "–") + separator + widgetLessonFromText(info.lesson, schedule.showSubgroup);
            views.addView(R.id.widget_pairs_container,
                    todayRow(context, theme, layout, visible, main, info.breakTime, formatWidgetPlace(info.place)));
        }

        if (schedule.pairs.isEmpty()) {
            views.addView(R.id.widget_pairs_container, todayRow(context, theme, layout, 1, schedule.emptyMessage, "", ""));
        }

        int remaining = schedule.pairs.size() - visible;
        String updated = safe(schedule.pair.updated);
        views.setTextViewText(R.id.widget_updated, layout.footer(remaining, updated));
        return views;
    }

    private static RemoteViews todayRow(Context context, WidgetTheme theme, WidgetLayout layout, int visible,
                                        String title, String breakTime, String place) {
        RemoteViews row = new RemoteViews(context.getPackageName(), R.layout.widget_today_row);
        theme.lineBox(row, R.id.widget_today_row);
        theme.text(row, R.id.widget_today_row_title, theme.main);
        theme.text(row, R.id.widget_today_row_break, theme.sub);
        theme.text(row, R.id.widget_today_row_place, theme.sub);
        row.setTextViewTextSize(R.id.widget_today_row_title, TypedValue.COMPLEX_UNIT_DIP,
                Math.min(layout.size(11, 14), Math.max(10, (layout.width - 34) / 6f)));
        row.setTextViewTextSize(R.id.widget_today_row_break, TypedValue.COMPLEX_UNIT_DIP, layout.size(9, 11));
        row.setTextViewTextSize(R.id.widget_today_row_place, TypedValue.COMPLEX_UNIT_DIP, layout.size(9, 12));
        row.setTextViewText(R.id.widget_today_row_title, title);
        row.setContentDescription(R.id.widget_today_row_title, title);
        boolean stacked = layout.width < 185 && !breakTime.isEmpty() && !place.isEmpty();
        int pauseId = stacked ? R.id.widget_break_below : R.id.widget_today_row_break;
        row.setContentDescription(pauseId, breakTime.isEmpty() ? "" : "Пятиминутка " + breakTime);
        breakTime = layout.breakLabel(breakTime, !place.isEmpty());
        boolean details = !breakTime.isEmpty() || !place.isEmpty();
        row.setInt(R.id.widget_today_row_title, "setMaxLines", layout.rowTitleLines(visible, details));
        row.setTextViewText(pauseId, breakTime);
        row.setViewVisibility(R.id.widget_today_row_break, stacked || breakTime.isEmpty() ? View.GONE : View.VISIBLE);
        row.setViewVisibility(R.id.widget_break_below, stacked ? View.VISIBLE : View.GONE);
        if (stacked) {
            theme.text(row, pauseId, theme.sub);
            row.setTextViewTextSize(pauseId, TypedValue.COMPLEX_UNIT_DIP, layout.size(9, 11));
        }
        row.setContentDescription(R.id.widget_today_row_place, place);
        row.setTextViewText(R.id.widget_today_row_place, layout.dayPlace(place, !breakTime.isEmpty()));
        row.setViewVisibility(R.id.widget_today_row_place, place.isEmpty() ? View.GONE : View.VISIBLE);
        row.setViewVisibility(R.id.widget_today_row_details, details ? View.VISIBLE : View.GONE);
        return row;
    }

    private static String widgetLessonFromText(String lesson, boolean showSubgroup) {
        String clean = safe(lesson)
                .replace('\n', ' ')
                .replaceAll("\\s+", " ")
                .trim();

        if (clean.isEmpty() || clean.equalsIgnoreCase("Пара")) return "Пара";

        clean = RAW_LESSON_PREFIX.matcher(clean).replaceFirst("");
        clean = FORMATTED_LESSON_PREFIX.matcher(clean).replaceFirst("");
        Matcher subgroup = SUBGROUP_PREFIX.matcher(clean);
        if (subgroup.find()) {
            Matcher number = SUBGROUP_NUMBER.matcher(subgroup.group());
            String prefix = showSubgroup && number.find() ? number.group() + " п/г • " : "";
            clean = prefix + clean.substring(subgroup.end());
        }

        clean = clean.replaceAll("(?iu)\\s*Для студентов с возможностью подключиться он[-–]?лайн(?:\\s*[.;])?", " • Онлайн");
        clean = clean.replaceAll("\\s*•\\s*•\\s*", " • ");
        clean = clean.replaceAll("^\\s*•\\s*", "");
        clean = clean.replace("  ", " ").trim();

        return clean.isEmpty() ? "Пара" : clean;
    }


    static String formatWidgetPlace(String place) {
        String clean = safe(place)
                .replace('\n', ' ')
                .replace('\u00a0', ' ')
                .replace('\u202f', ' ')
                .replaceAll("[\u2010-\u2015\u2212]", "-")
                .replaceAll("\\s+", " ")
                .trim();

        clean = ScheduleDataHelper.presentRoom(clean);
        if (clean.isEmpty()) return "";
        if (clean.toLowerCase(new java.util.Locale("ru", "RU")).contains("не указана")) return "";
        if (clean.startsWith("Группа ")) return clean;
        if (clean.equalsIgnoreCase("Хоркина")) return "Корпус: Хоркина";

        String auditorium = "";
        String building = "";

        Matcher buildingMatcher = WIDGET_BUILDING.matcher(clean);
        if (buildingMatcher.find()) {
            building = safe(buildingMatcher.group(1));
            if (building.isEmpty()) building = safe(buildingMatcher.group(2));
            // In "Ауд. 12-2, 12 учебный корпус" the last 12 is not a second room.
            clean = clean.substring(0, buildingMatcher.start()) + " " + clean.substring(buildingMatcher.end());
        }

        Matcher audMatcher = ROOM_WITH_LABEL.matcher(clean);
        if (audMatcher.find()) {
            auditorium = audMatcher.group(1);
        } else {
            Matcher firstCode = ROOM_WITHOUT_LABEL.matcher(clean);
            if (firstCode.find()) auditorium = firstCode.group(1);
        }
        auditorium = auditorium.replaceAll("\\s*([-/])\\s*", "$1").replaceAll("\\s*[,;]\\s*", ", ");

        if (!auditorium.isEmpty() && !building.isEmpty()) {
            return "Ауд. " + auditorium + " • Корп. " + building;
        }
        if (!auditorium.isEmpty()) {
            return "Ауд. " + auditorium;
        }
        if (!building.isEmpty()) {
            return "Корп. " + building;
        }

        return "Ауд./корпус: " + clean;
    }

    private static String safe(String value) {
        return value == null ? "" : value.trim();
    }

    private enum WidgetType {
        NEXT(ScheduleWidgetProvider.class),
        COMPACT(ScheduleCompactWidgetProvider.class),
        TODAY(ScheduleTodayWidgetProvider.class),
        TIME(ScheduleTimeWidgetProvider.class);

        final Class<?> provider;

        WidgetType(Class<?> provider) {
            this.provider = provider;
        }
    }

    private static class WidgetTheme {
        final int bgRes;
        final int badgeRes;
        final int lineRes;
        final int main;
        final int sub;
        final int muted;

        WidgetTheme(int bgRes, int badgeRes, int lineRes, int main, int sub, int muted) {
            this.bgRes = bgRes;
            this.badgeRes = badgeRes;
            this.lineRes = lineRes;
            this.main = main;
            this.sub = sub;
            this.muted = muted;
        }

        static WidgetTheme from(Context context) {
            String mode = ScheduleDataHelper.prefs(context).getString(KEY_THEME_MODE, "green_light");
            ScheduleTheme theme = ScheduleTheme.find(mode);
            if ("amoled_mono".equals(theme.id)) {
                return new WidgetTheme(theme.widgetRoot, theme.widgetBadge, theme.widgetRow,
                        theme.text, theme.accentText, theme.muted);
            }
            return theme.isDark()
                    ? dark(theme.widgetRoot, theme.widgetBadge, theme.widgetRow)
                    : light(theme.widgetRoot, theme.widgetBadge, theme.widgetRow);
        }

        private static WidgetTheme light(int bgRes, int badgeRes, int lineRes) {
            return new WidgetTheme(
                    bgRes,
                    badgeRes,
                    lineRes,
                    Color.rgb(20, 25, 22),
                    Color.rgb(58, 70, 63),
                    Color.rgb(83, 97, 87)
            );
        }

        private static WidgetTheme dark(int bgRes, int badgeRes, int lineRes) {
            return new WidgetTheme(
                    bgRes,
                    badgeRes,
                    lineRes,
                    Color.rgb(248, 252, 249),
                    Color.rgb(222, 238, 225),
                    Color.rgb(172, 196, 180)
            );
        }

        void applyBase(RemoteViews views) {
            views.setInt(R.id.widget_root, "setBackgroundResource", bgRes);
        }

        void text(RemoteViews views, int id, int color) {
            views.setTextColor(id, color);
        }

        void refreshIcon(RemoteViews views) {
            views.setInt(R.id.widget_refresh, "setColorFilter", main);
            views.setInt(R.id.widget_refresh, "setBackgroundResource", badgeRes);
        }

        void badge(RemoteViews views, int id) {
            views.setTextColor(id, main);
            views.setInt(id, "setBackgroundResource", badgeRes);
        }

        void lineBox(RemoteViews views, int id) {
            views.setInt(id, "setBackgroundResource", lineRes);
        }
    }

}
