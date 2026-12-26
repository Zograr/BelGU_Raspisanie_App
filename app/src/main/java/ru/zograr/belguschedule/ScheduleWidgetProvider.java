package ru.zograr.belguschedule;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;

import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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
        updateNextWidgets(context, manager, appWidgetIds);
        DailyUpdateReceiver.scheduleDailyUpdate(context);
    }

    @Override public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager, int id, Bundle options) {
        updateNextWidgets(context, manager, new int[]{id});
    }

    @Override
    public void onEnabled(Context context) {
        DailyUpdateReceiver.scheduleDailyUpdate(context);
    }

    @Override
    public void onDisabled(Context context) {
        DailyUpdateReceiver.scheduleDailyUpdate(context);
    }

    static boolean hasWidgets(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        Class<?>[] providers = {
                ScheduleWidgetProvider.class, ScheduleCompactWidgetProvider.class,
                ScheduleTodayWidgetProvider.class, ScheduleTimeWidgetProvider.class
        };
        for (Class<?> provider : providers) {
            if (manager.getAppWidgetIds(new ComponentName(context, provider)).length > 0) return true;
        }
        return false;
    }

    static void updateAllWidgets(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);

        updateProvider(context, manager, ScheduleWidgetProvider.class, WidgetType.NEXT);
        updateProvider(context, manager, ScheduleCompactWidgetProvider.class, WidgetType.COMPACT);
        updateProvider(context, manager, ScheduleTodayWidgetProvider.class, WidgetType.TODAY);
        updateProvider(context, manager, ScheduleTimeWidgetProvider.class, WidgetType.TIME);
    }

    static void updateCompactWidgets(Context context, AppWidgetManager manager, int[] ids) {
        updateWidgets(context, manager, ids, WidgetType.COMPACT);
    }

    static void updateTodayWidgets(Context context, AppWidgetManager manager, int[] ids) {
        updateWidgets(context, manager, ids, WidgetType.TODAY);
    }

    static void updateTimeWidgets(Context context, AppWidgetManager manager, int[] ids) {
        updateWidgets(context, manager, ids, WidgetType.TIME);
    }

    private static void updateNextWidgets(Context context, AppWidgetManager manager, int[] ids) {
        updateWidgets(context, manager, ids, WidgetType.NEXT);
    }

    private static void updateProvider(Context context, AppWidgetManager manager, Class<?> provider, WidgetType type) {
        ComponentName component = new ComponentName(context, provider);
        int[] ids = manager.getAppWidgetIds(component);
        updateWidgets(context, manager, ids, type);
    }

    private static void updateWidgets(Context context, AppWidgetManager manager, int[] ids, WidgetType type) {
        if (ids == null || ids.length == 0) return;

        WidgetPreview preview = nextWeekPreview(context);
        ScheduleDataHelper.WidgetPair pair = preview == null
                ? ScheduleDataHelper.nearestPair(context) : preview.firstPair(context, type == WidgetType.NEXT);
        WidgetTheme theme = WidgetTheme.from(context);

        for (int id : ids) {
            RemoteViews views;
            Bundle options = manager.getAppWidgetOptions(id);
            boolean narrow = type == WidgetType.COMPACT || type == WidgetType.TIME;
            int width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH);
            int height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT);
            WidgetLayout layout = new WidgetLayout(width > 0 ? width : (narrow ? 110 : 250),
                    height > 0 ? height : (type == WidgetType.TODAY ? 180 : type == WidgetType.COMPACT ? 60 : 110),
                    context.getResources().getConfiguration().fontScale);

            if (type == WidgetType.COMPACT) {
                views = buildCompactWidget(context, pair, theme);
            } else if (type == WidgetType.TODAY) {
                views = buildTodayWidget(context, pair, preview, theme, layout);
            } else if (type == WidgetType.TIME) {
                views = buildTimeWidget(context, pair, theme);
            } else {
                views = buildNextWidget(context, pair, theme);
            }
            if (type != WidgetType.TODAY) {
                fitPairWidget(views, pair, layout, type);
                views.setContentDescription(R.id.widget_status, preview == null ? pair.status : preview.description());
            }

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

            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent);
            views.setOnClickPendingIntent(R.id.widget_refresh, refreshPendingIntent);
            manager.updateAppWidget(id, views);
        }
    }
    private static void fitPairWidget(RemoteViews views, ScheduleDataHelper.WidgetPair pair,
                                      WidgetLayout layout, WidgetType type) {
        boolean compact = type == WidgetType.COMPACT;
        boolean detailed = type == WidgetType.NEXT;
        boolean small = layout.height < (compact ? 78 : 134);
        String time = safe(pair.time).replace(" - ", "–");
        views.setTextViewText(R.id.widget_status, layout.status(safe(pair.status), detailed));
        views.setTextViewText(R.id.widget_time, time);
        int unit = TypedValue.COMPLEX_UNIT_DIP;
        // The circular arrow is an icon inside a fixed-size button.
        views.setTextViewTextSize(R.id.widget_refresh, unit, compact ? 14 : 16);
        views.setTextViewTextSize(R.id.widget_status, unit, layout.size(compact ? 10 : 11, layout.width < 160 ? 10 : 13));
        float clockSize = layout.timeSize(compact ? 20 : detailed ? 22 : 28,
                compact ? (small ? 13 : 20) : (small ? 19 : 28));
        if (!time.contains(":")) clockSize = Math.min(clockSize, layout.width < 160 ? 11 : 17);
        views.setTextViewTextSize(R.id.widget_time, unit, clockSize);
        views.setTextViewTextSize(R.id.widget_lesson, unit, layout.size(detailed ? 15 : 12,
                compact ? (small ? 10 : 14) : (small ? 14 : 17)));
        if (!compact) {
            views.setTextViewTextSize(R.id.widget_place, unit, layout.size(12, small ? 12 : 14));
            views.setViewVisibility(R.id.widget_place, safe(pair.place).isEmpty() ? View.GONE : View.VISIBLE);
        }
        if (detailed) {
            views.setTextViewTextSize(R.id.widget_title, unit, layout.size(14, layout.width < 300 ? 13 : 16));
            views.setInt(R.id.widget_lesson, "setMaxLines", layout.height >= 150 ? 2 : 1);
            views.setViewVisibility(R.id.widget_updated, layout.height >= 125 ? View.VISIBLE : View.GONE);
            views.setTextViewTextSize(R.id.widget_updated, unit, layout.size(10, 12));
        }
    }

    private static RemoteViews buildNextWidget(Context context, ScheduleDataHelper.WidgetPair pair, WidgetTheme theme) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_next_pair);
        theme.applyBase(views);
        theme.text(views, R.id.widget_title, theme.main);
        theme.badge(views, R.id.widget_status);
        theme.badge(views, R.id.widget_refresh);
        theme.text(views, R.id.widget_time, theme.main);
        theme.text(views, R.id.widget_lesson, theme.main);
        theme.text(views, R.id.widget_place, theme.sub);
        theme.text(views, R.id.widget_updated, theme.muted);

        boolean showSubgroup = ScheduleDataHelper.SUBGROUP_ALL.equals(ScheduleDataHelper.subgroup(context));

        views.setTextViewText(R.id.widget_lesson, widgetLessonFromText(pair.lesson, showSubgroup));
        views.setTextViewText(R.id.widget_place, formatWidgetPlace(pair.place));
        views.setTextViewText(R.id.widget_updated, safe(pair.updated));
        return views;
    }
    private static RemoteViews buildCompactWidget(Context context, ScheduleDataHelper.WidgetPair pair, WidgetTheme theme) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_compact_pair);
        theme.applyBase(views);
        theme.badge(views, R.id.widget_status);
        theme.badge(views, R.id.widget_refresh);
        theme.text(views, R.id.widget_time, theme.main);
        theme.text(views, R.id.widget_lesson, theme.sub);

        boolean showSubgroup = ScheduleDataHelper.SUBGROUP_ALL.equals(ScheduleDataHelper.subgroup(context));

        views.setTextViewText(R.id.widget_lesson, widgetLessonFromText(pair.lesson, showSubgroup));
        return views;
    }
    private static RemoteViews buildTimeWidget(Context context, ScheduleDataHelper.WidgetPair pair, WidgetTheme theme) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_time_pair);
        theme.applyBase(views);
        theme.badge(views, R.id.widget_status);
        theme.badge(views, R.id.widget_refresh);
        theme.text(views, R.id.widget_time, theme.main);
        theme.text(views, R.id.widget_lesson, theme.main);
        theme.text(views, R.id.widget_place, theme.sub);

        boolean showSubgroup = ScheduleDataHelper.SUBGROUP_ALL.equals(ScheduleDataHelper.subgroup(context));

        views.setTextViewText(R.id.widget_lesson, oneLine(widgetLessonFromText(pair.lesson, showSubgroup)));
        views.setTextViewText(R.id.widget_place, formatWidgetPlace(pair.place));
        return views;
    }
    private static RemoteViews buildTodayWidget(Context context, ScheduleDataHelper.WidgetPair pair,
                                                WidgetPreview preview, WidgetTheme theme, WidgetLayout layout) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_today_schedule);
        theme.applyBase(views);
        theme.text(views, R.id.widget_today_title, theme.main);
        theme.badge(views, R.id.widget_today_date);
        theme.badge(views, R.id.widget_refresh);
        theme.text(views, R.id.widget_updated, theme.muted);
        views.removeAllViews(R.id.widget_pairs_container);

        ScheduleDataHelper.DaySchedule day = preview == null ? todaySchedule(context) : preview.firstDay;
        views.setTextViewText(R.id.widget_today_title, day != null ? day.dayName
                : preview == null ? "Сегодня" : "След. неделя");
        views.setTextViewText(R.id.widget_today_date, day != null ? day.displayDate
                : preview == null ? ScheduleDataHelper.todayString() : preview.weekStart);

        List<String> pairs = preview == null ? todayPairs(context, day) : preview.pairs;
        int visible = Math.min(pairs.size(), layout.rows());
        views.setTextViewTextSize(R.id.widget_refresh, TypedValue.COMPLEX_UNIT_DIP, 15);
        views.setTextViewTextSize(R.id.widget_today_title, TypedValue.COMPLEX_UNIT_DIP, layout.size(15, 16));
        views.setTextViewTextSize(R.id.widget_today_date, TypedValue.COMPLEX_UNIT_DIP, layout.size(10, 12));
        views.setTextViewTextSize(R.id.widget_updated, TypedValue.COMPLEX_UNIT_DIP, layout.size(9, 11));
        boolean showSubgroup = ScheduleDataHelper.SUBGROUP_ALL.equals(ScheduleDataHelper.subgroup(context));
        for (int i = 0; i < visible; i++) {
            ScheduleDataHelper.PairInfo info = ScheduleDataHelper.parsePair(pairs.get(i));
            String main = safe(info.time).replace(" - ", "–") + "  ·  " + widgetLessonFromText(info.lesson, showSubgroup);
            views.addView(R.id.widget_pairs_container,
                    todayRow(context, theme, layout, main, fiveMinuteBreak(info), formatWidgetPlace(info.place)));
        }

        if (pairs.isEmpty()) {
            views.addView(R.id.widget_pairs_container,
                    todayRow(context, theme, layout, preview == null ? "Пар на сегодня не найдено"
                            : preview.emptyMessage(), "", ""));
        }

        int remaining = pairs.size() - visible;
        String updated = safe(pair.updated);
        views.setTextViewText(R.id.widget_updated,
                remaining == 0 ? updated : "Ещё " + remaining + " в приложении  •  " + updated);
        return views;
    }

    private static RemoteViews todayRow(Context context, WidgetTheme theme, WidgetLayout layout,
                                        String title, String breakTime, String place) {
        RemoteViews row = new RemoteViews(context.getPackageName(), R.layout.widget_today_row);
        theme.lineBox(row, R.id.widget_today_row);
        theme.text(row, R.id.widget_today_row_title, theme.main);
        theme.text(row, R.id.widget_today_row_break, theme.sub);
        theme.text(row, R.id.widget_today_row_place, theme.sub);
        row.setTextViewTextSize(R.id.widget_today_row_title, TypedValue.COMPLEX_UNIT_DIP, layout.size(11, 14));
        row.setTextViewTextSize(R.id.widget_today_row_break, TypedValue.COMPLEX_UNIT_DIP, layout.size(9, 11));
        row.setTextViewTextSize(R.id.widget_today_row_place, TypedValue.COMPLEX_UNIT_DIP, layout.size(9, 12));
        row.setTextViewText(R.id.widget_today_row_title, title);
        row.setTextViewText(R.id.widget_today_row_break, breakTime.isEmpty() ? "" : "5 мин: " + breakTime);
        row.setViewVisibility(R.id.widget_today_row_break, breakTime.isEmpty() ? View.GONE : View.VISIBLE);
        row.setTextViewText(R.id.widget_today_row_place, place);
        row.setViewVisibility(R.id.widget_today_row_place, place.isEmpty() ? View.GONE : View.VISIBLE);
        row.setViewVisibility(R.id.widget_today_row_details,
                breakTime.isEmpty() && place.isEmpty() ? View.GONE : View.VISIBLE);
        return row;
    }

    private static ScheduleDataHelper.DaySchedule todaySchedule(Context context) {
        String group = ScheduleDataHelper.group(context);
        String cached = ScheduleDataHelper.scheduleCache(context, group, true, ScheduleDataHelper.currentWeekKey()).text;

        if (cached.trim().isEmpty()) return null;

        List<ScheduleDataHelper.DaySchedule> days = ScheduleDataHelper.splitDays(
                ScheduleDataHelper.cleanupSection(cached)
        );

        ScheduleDataHelper.DaySchedule today = ScheduleDataHelper.findToday(days);
        if (today != null) return today;

        if (days.isEmpty()) {
            return new ScheduleDataHelper.DaySchedule(
                    ScheduleDataHelper.todayString(),
                    "Сегодня",
                    cached,
                    ScheduleDataHelper.splitPairs(cached),
                    true
            );
        }

        return null;
    }

    private static List<String> todayPairs(Context context, ScheduleDataHelper.DaySchedule today) {
        if (today == null) return Collections.emptyList();
        return ScheduleDataHelper.filterPairsForSubgroup(today.pairs, ScheduleDataHelper.subgroup(context));
    }

    private static WidgetPreview nextWeekPreview(Context context) {
        Calendar date = Calendar.getInstance();
        String group = ScheduleDataHelper.group(context);
        String subgroup = ScheduleDataHelper.subgroup(context);
        String week = ScheduleDataHelper.weekKey(date, false);
        String current = ScheduleDataHelper.scheduleCache(context, group, true, week).text;
        if (!ScheduleDataHelper.shouldPreviewNextWeek(current, date, subgroup)) return null;

        String nextWeek = ScheduleDataHelper.nextWeekKey(date);
        ScheduleDataHelper.CachedSchedule next = ScheduleDataHelper.scheduleCache(context, group, true, nextWeek);
        String weekStart = ScheduleDataHelper.weekDate(nextWeek, 0);
        if (!ScheduleDataHelper.matchesWeek(next.text, nextWeek)) {
            return new WidgetPreview(weekStart, null, Collections.emptyList(), false, "");
        }
        for (ScheduleDataHelper.DaySchedule day : ScheduleDataHelper.splitDays(ScheduleDataHelper.cleanupSection(next.text))) {
            List<String> pairs = ScheduleDataHelper.filterPairsForSubgroup(day.pairs, subgroup);
            if (!pairs.isEmpty()) return new WidgetPreview(weekStart, day, pairs, true, next.updated);
        }
        Calendar nextMonday = ScheduleDataHelper.calendarMonday(date, false);
        nextMonday.add(Calendar.DATE, 7);
        boolean knownEmpty = ScheduleDataHelper.shouldPreviewNextWeek(next.text, nextMonday, subgroup);
        return new WidgetPreview(weekStart, null, Collections.emptyList(), knownEmpty, next.updated);
    }

    private static class WidgetPreview {
        final String weekStart;
        final ScheduleDataHelper.DaySchedule firstDay;
        final List<String> pairs;
        final boolean loaded;
        final String updated;

        WidgetPreview(String weekStart, ScheduleDataHelper.DaySchedule firstDay, List<String> pairs,
                      boolean loaded, String updated) {
            this.weekStart = weekStart;
            this.firstDay = firstDay;
            this.pairs = pairs;
            this.loaded = loaded;
            this.updated = updated;
        }

        String emptyMessage() {
            return loaded ? "На следующей неделе пар нет" : "Следующая неделя ещё не загружена";
        }

        String description() {
            return firstDay == null ? "Следующая неделя с " + weekStart
                    : firstDay.dayName + ", " + firstDay.displayDate;
        }

        ScheduleDataHelper.WidgetPair firstPair(Context context, boolean wide) {
            String date = firstDay == null ? weekStart : firstDay.displayDate;
            String shortDate = date.substring(0, 5);
            String status = wide ? (firstDay == null ? "С " + shortDate : firstDay.dayName + ", " + shortDate)
                    : shortDate;
            String lastUpdate = loaded ? ScheduleDataHelper.updatedText(updated)
                    : ScheduleDataHelper.autoUpdateText(context);
            if (pairs.isEmpty()) {
                return new ScheduleDataHelper.WidgetPair(status, loaded ? "Пар нет" : "Нет данных",
                        emptyMessage(), "", lastUpdate);
            }
            ScheduleDataHelper.PairInfo info = ScheduleDataHelper.parsePair(pairs.get(0));
            return new ScheduleDataHelper.WidgetPair(status, info.time, info.lesson, info.place, lastUpdate);
        }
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


    private static String formatWidgetPlace(String place) {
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
        if (clean.equalsIgnoreCase("Хоркина")) return "Корпус: Хоркина";

        String auditorium = "";
        String building = "";

        Matcher audMatcher = ROOM_WITH_LABEL.matcher(clean);
        if (audMatcher.find()) {
            auditorium = audMatcher.group(1);
        }

        Matcher buildingMatcher = WIDGET_BUILDING.matcher(clean);
        int buildingStart = clean.length();
        if (buildingMatcher.find()) {
            buildingStart = buildingMatcher.start();
            building = safe(buildingMatcher.group(1));
            if (building.isEmpty()) building = safe(buildingMatcher.group(2));
        }

        if (auditorium.isEmpty()) {
            Matcher firstCode = ROOM_WITHOUT_LABEL.matcher(clean.substring(0, buildingStart));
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

    private static String fiveMinuteBreak(ScheduleDataHelper.PairInfo info) {
        String pair = safe(info.pairName);

        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("(\\d+)")
                .matcher(pair);

        if (!matcher.find()) return "";

        int number;
        try {
            number = Integer.parseInt(matcher.group(1));
        } catch (Exception e) {
            return "";
        }

        return WidgetLayout.breakTime(number, info.start, info.end);
    }

    private static String safe(String value) {
        return value == null ? "" : value.trim();
    }

    private static String oneLine(String value) {
        String v = safe(value).replace('\n', ' ');
        return v.length() > 55 ? v.substring(0, 52) + "..." : v;
    }

    private enum WidgetType {
        NEXT,
        COMPACT,
        TODAY,
        TIME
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

        void badge(RemoteViews views, int id) {
            views.setTextColor(id, main);
            views.setInt(id, "setBackgroundResource", badgeRes);
        }

        void line(RemoteViews views, int id) {
            views.setTextColor(id, main);
            views.setInt(id, "setBackgroundResource", lineRes);
        }

        void lineBox(RemoteViews views, int id) {
            views.setInt(id, "setBackgroundResource", lineRes);
        }
    }

}
