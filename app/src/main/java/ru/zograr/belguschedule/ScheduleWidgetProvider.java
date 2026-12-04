package ru.zograr.belguschedule;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.view.View;
import android.widget.RemoteViews;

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

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] appWidgetIds) {
        updateNextWidgets(context, manager, appWidgetIds);
        DailyUpdateReceiver.scheduleDailyUpdate(context);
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

        ScheduleDataHelper.WidgetPair pair = ScheduleDataHelper.nearestPair(context);
        WidgetTheme theme = WidgetTheme.from(context);

        for (int id : ids) {
            RemoteViews views;

            if (type == WidgetType.COMPACT) {
                views = buildCompactWidget(context, pair, theme);
            } else if (type == WidgetType.TODAY) {
                views = buildTodayWidget(context, pair, theme,
                        manager.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 180));
            } else if (type == WidgetType.TIME) {
                views = buildTimeWidget(context, pair, theme);
            } else {
                views = buildNextWidget(context, pair, theme);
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

        views.setTextViewText(R.id.widget_status, safe(pair.status));
        views.setTextViewText(R.id.widget_time, safe(pair.time));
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

        views.setTextViewText(R.id.widget_status, safe(pair.status));
        views.setTextViewText(R.id.widget_time, safe(pair.time));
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

        views.setTextViewText(R.id.widget_status, safe(pair.status));
        views.setTextViewText(R.id.widget_time, safe(pair.time));
        views.setTextViewText(R.id.widget_lesson, oneLine(widgetLessonFromText(pair.lesson, showSubgroup)));
        views.setTextViewText(R.id.widget_place, formatWidgetPlace(pair.place));
        return views;
    }
    private static RemoteViews buildTodayWidget(Context context, ScheduleDataHelper.WidgetPair pair,
                                                WidgetTheme theme, int height) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_today_schedule);
        theme.applyBase(views);
        theme.text(views, R.id.widget_today_title, theme.main);
        theme.badge(views, R.id.widget_today_date);
        theme.badge(views, R.id.widget_refresh);
        theme.text(views, R.id.widget_updated, theme.muted);
        views.removeAllViews(R.id.widget_pairs_container);

        ScheduleDataHelper.DaySchedule today = todaySchedule(context);
        views.setTextViewText(R.id.widget_today_title, today == null ? "Сегодня" : today.dayName);
        views.setTextViewText(R.id.widget_today_date,
                today == null ? ScheduleDataHelper.todayString() : today.displayDate);

        List<String> pairs = todayPairs(context, today);
        int visible = Math.min(pairs.size(), Math.max(1, (height - 59) / 30));
        boolean showSubgroup = ScheduleDataHelper.SUBGROUP_ALL.equals(ScheduleDataHelper.subgroup(context));
        for (int i = 0; i < visible; i++) {
            ScheduleDataHelper.PairInfo info = ScheduleDataHelper.parsePair(pairs.get(i));
            String main = safe(info.time) + "  •  " + widgetLessonFromText(info.lesson, showSubgroup);
            views.addView(R.id.widget_pairs_container,
                    todayRow(context, theme, main, fiveMinuteBreak(info), formatWidgetPlace(info.place)));
        }

        if (pairs.isEmpty()) {
            views.addView(R.id.widget_pairs_container,
                    todayRow(context, theme, "Пар на сегодня не найдено", "", ""));
        }

        int remaining = pairs.size() - visible;
        String updated = safe(pair.updated);
        views.setTextViewText(R.id.widget_updated,
                remaining == 0 ? updated : "Ещё " + remaining + " в приложении  •  " + updated);
        return views;
    }

    private static RemoteViews todayRow(Context context, WidgetTheme theme, String title, String breakTime, String place) {
        RemoteViews row = new RemoteViews(context.getPackageName(), R.layout.widget_today_row);
        theme.lineBox(row, R.id.widget_today_row);
        theme.text(row, R.id.widget_today_row_title, theme.main);
        theme.badge(row, R.id.widget_today_row_break);
        theme.text(row, R.id.widget_today_row_place, theme.sub);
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
        String cached = ScheduleDataHelper.prefs(context).getString(
                ScheduleDataHelper.cacheKey(ScheduleDataHelper.KEY_TEXT, group),
                ""
        );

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
                .replaceAll("\\s+", " ")
                .trim();

        clean = ScheduleDataHelper.presentRoom(clean);
        if (clean.isEmpty()) return "";
        if (clean.toLowerCase(new java.util.Locale("ru", "RU")).contains("не указана")) return "";
        if (clean.equalsIgnoreCase("Хоркина")) return "Корпус: Хоркина";

        String auditorium = "";
        String building = "";

        java.util.regex.Matcher audMatcher = java.util.regex.Pattern
                .compile("(?iu)(?:аудитория|ауд\\.?)\\s*[:.]?\\s*([А-Яа-яA-Za-z0-9\\-/.]+)")
                .matcher(clean);
        if (audMatcher.find()) {
            auditorium = audMatcher.group(1).trim();
        }

        java.util.regex.Matcher buildingMatcher = java.util.regex.Pattern
                .compile("(?i)(?:корпус\\s*№?\\s*(\\d+[А-Яа-яA-Za-z]?)|(\\d+[А-Яа-яA-Za-z]?)\\s*(?:учебный\\s*)?корпус)")
                .matcher(clean);
        if (buildingMatcher.find()) {
            building = safe(buildingMatcher.group(1));
            if (building.isEmpty()) building = safe(buildingMatcher.group(2));
        }

        if (auditorium.isEmpty()) {
            java.util.regex.Matcher firstCode = java.util.regex.Pattern
                    .compile("\\b([А-Яа-яA-Za-z]?\\d{2,4}[А-Яа-яA-Za-z]?|\\d+[\\-/]\\d+)\\b")
                    .matcher(clean);
            if (firstCode.find() && (building.isEmpty() || firstCode.start() < buildingMatcher.start())) {
                auditorium = firstCode.group(1).trim();
            }
        }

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

        switch (number) {
            case 1: return "9:15–9:20";
            case 2: return "11:00–11:05";
            case 3: return "13:05–13:10";
            case 4: return "14:50–14:55";
            case 5: return "16:35–16:40";
            default: return "";
        }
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

            switch (mode) {
                case "green_dark":
                    return dark(R.drawable.widget_root_green_dark, R.drawable.widget_badge_green_dark, R.drawable.widget_line_green_dark);
                case "blue_light":
                    return light(R.drawable.widget_root_blue_light, R.drawable.widget_badge_blue_light, R.drawable.widget_line_blue_light);
                case "blue_dark":
                    return dark(R.drawable.widget_root_blue_dark, R.drawable.widget_badge_blue_dark, R.drawable.widget_line_blue_dark);
                case "purple_light":
                    return light(R.drawable.widget_root_purple_light, R.drawable.widget_badge_purple_light, R.drawable.widget_line_purple_light);
                case "purple_dark":
                    return dark(R.drawable.widget_root_purple_dark, R.drawable.widget_badge_purple_dark, R.drawable.widget_line_purple_dark);
                case "amber_light":
                    return light(R.drawable.widget_root_amber_light, R.drawable.widget_badge_amber_light, R.drawable.widget_line_amber_light);
                case "amber_dark":
                    return dark(R.drawable.widget_root_amber_dark, R.drawable.widget_badge_amber_dark, R.drawable.widget_line_amber_dark);
                case "mono_light":
                    return light(R.drawable.widget_root_mono_light, R.drawable.widget_badge_mono_light, R.drawable.widget_line_mono_light);
                case "mono_dark":
                    return dark(R.drawable.widget_root_mono_dark, R.drawable.widget_badge_mono_dark, R.drawable.widget_line_mono_dark);
                case "red_light":
                    return light(R.drawable.widget_root_red_light, R.drawable.widget_badge_red_light, R.drawable.widget_line_red_light);
                case "red_dark":
                    return dark(R.drawable.widget_root_red_dark, R.drawable.widget_badge_red_dark, R.drawable.widget_line_red_dark);
                case "teal_light":
                    return light(R.drawable.widget_root_teal_light, R.drawable.widget_badge_teal_light, R.drawable.widget_line_teal_light);
                case "teal_dark":
                    return dark(R.drawable.widget_root_teal_dark, R.drawable.widget_badge_teal_dark, R.drawable.widget_line_teal_dark);
                case "slate_light":
                    return light(R.drawable.widget_root_slate_light, R.drawable.widget_badge_slate_light, R.drawable.widget_line_slate_light);
                case "slate_dark":
                    return dark(R.drawable.widget_root_slate_dark, R.drawable.widget_badge_slate_dark, R.drawable.widget_line_slate_dark);
                case "material_light":
                    return light(R.drawable.widget_root_material_light, R.drawable.widget_badge_material_light, R.drawable.widget_line_material_light);
                case "material_dark":
                    return dark(R.drawable.widget_root_material_dark, R.drawable.widget_badge_material_dark, R.drawable.widget_line_material_dark);
                case "amoled_green":
                    return dark(R.drawable.widget_root_amoled_green, R.drawable.widget_badge_amoled_green, R.drawable.widget_line_amoled_green);
                case "amoled_blue":
                    return dark(R.drawable.widget_root_amoled_blue, R.drawable.widget_badge_amoled_blue, R.drawable.widget_line_amoled_blue);
                case "amoled_purple":
                    return dark(R.drawable.widget_root_amoled_purple, R.drawable.widget_badge_amoled_purple, R.drawable.widget_line_amoled_purple);
                case "amoled_red":
                    return dark(R.drawable.widget_root_amoled_red, R.drawable.widget_badge_amoled_red, R.drawable.widget_line_amoled_red);
                case "amoled_teal":
                    return dark(R.drawable.widget_root_amoled_teal, R.drawable.widget_badge_amoled_teal, R.drawable.widget_line_amoled_teal);
                case "amoled_orange":
                    return dark(R.drawable.widget_root_amoled_orange, R.drawable.widget_badge_amoled_orange, R.drawable.widget_line_amoled_orange);
                default:
                    return light(R.drawable.widget_root_green_light, R.drawable.widget_badge_green_light, R.drawable.widget_line_green_light);
            }
        }

        private static WidgetTheme light(int bgRes, int badgeRes, int lineRes) {
            return new WidgetTheme(
                    bgRes,
                    badgeRes,
                    lineRes,
                    Color.rgb(20, 25, 22),
                    Color.rgb(58, 70, 63),
                    Color.rgb(95, 110, 101)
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
