package ru.zograr.belguschedule;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.Html;

import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

class ScheduleDataHelper {
    static final String PREFS = "schedule_cache";
    static final String KEY_TEXT = "last_text";
    static final String KEY_DATE = "last_date";
    static final String KEY_UPDATED = "last_updated";
    static final String KEY_GROUP = "selected_group";
    static final String KEY_SUBGROUP = "selected_subgroup";
    static final String DEFAULT_GROUP = "90002595";
    static final String KEY_AUTO_UPDATE_HOUR = "auto_update_hour";
    static final String KEY_AUTO_UPDATE_MINUTE = "auto_update_minute";
    static final String SUBGROUP_ALL = "all";
    static final String SUBGROUP_1 = "1";
    static final String SUBGROUP_2 = "2";
    static final String SCHEDULE_BASE_URL = "https://bsuedu.ru/bsu/education/schedule/groups/index.php?group=";

    private static final Locale RU = new Locale("ru", "RU");
    private static final String POST_SCHEDULE_URL =
            "https://bsuedu.ru/bsu/education/schedule/groups/show_schedule.php";
    private static final String KEY_CACHE_REVISION = "schedule_cache_revision";
    private static final String KEY_NEXT_WEEK = "preview_week";
    private static final String KEY_NEXT_TEXT = "preview_text";
    private static final String KEY_NEXT_UPDATED = "preview_updated";
    private static final String KEY_BROWSED_WEEKS = "browsed_weeks";
    private static final int MAX_BROWSED_WEEKS = 8;
    private static final int MAX_RESPONSE_CHARS = 2_000_000;
    private static final Pattern PAGE_WEEK = Pattern.compile(
            "(?is)<(?:span|input)\\b(?=[^>]*\\bid\\s*=\\s*['\"]week['\"])(?=[^>]*\\bname\\s*=\\s*['\"](\\d{16})['\"])[^>]*>");
    private static final Pattern GROUP_HEADER = Pattern.compile(
            "(?is)<span\\b[^>]*\\bid\\s*=\\s*['\"]h2['\"][^>]*>(.*?)</span>");
    private static final Pattern SCHEDULE_TABLE = Pattern.compile(
            "(?is)<table\\b[^>]*\\bid\\s*=\\s*['\"]shedule['\"][^>]*>(.*?)</table>");
    private static final Pattern TABLE_ROW = Pattern.compile("(?is)<tr\\b[^>]*>(.*?)</tr>");
    private static final Pattern TABLE_CELL = Pattern.compile("(?is)<td\\b([^>]*)>(.*?)</td>");
    private static final Pattern CELL_ID = Pattern.compile("(?i)\\bid\\s*=\\s*['\"](\\w+)['\"]");
    static final String COURSE_ADDRESS = "https://pegas.bsuedu.ru/course/view.php?id=";
    private static final Pattern COURSE_LINK = Pattern.compile(
            "(?is)<a\\b[^>]*?\\s+href\\s*=\\s*['\"]" + Pattern.quote(COURSE_ADDRESS) + "(\\d{1,10})['\"]");
    private static final Pattern INLINE_TAGS = Pattern.compile("(?i)</?(?:td|nobr|small|span|b|a|img)\\b[^<>]*>");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");
    private static final Pattern DAY_HEADER = Pattern.compile(
            "(?iu)^(\\d{2}\\.\\d{2}\\.\\d{4}\\s+(?:Понедельник|Вторник|Среда|Четверг|Пятница|Суббота|Воскресенье))(?:\\s*\\(сегодня\\))?");
    private static final Pattern PAIR_HEADING = Pattern.compile("(?iu)^\\d{1,2}\\s*пара$");
    private static final Pattern PAIR_TIME = Pattern.compile("^\\d{1,2}:\\d{2}\\s*-\\s*\\d{1,2}:\\d{2}$");
    private static final Pattern NO_LESSONS = Pattern.compile("(?imu)^Нет занятий[.!]?$");

    static String group(Context context) {
        return prefs(context).getString(KEY_GROUP, DEFAULT_GROUP);
    }

    static String subgroup(Context context) {
        return prefs(context).getString(KEY_SUBGROUP, SUBGROUP_ALL);
    }

    static String cacheKey(String key, String group) {
        return key + "_" + group + "_week";
    }

    static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static WidgetPair nearestPair(Context context) {
        String group = group(context);
        CachedSchedule saved = scheduleCache(context, group, true, currentWeekKey());
        String cached = saved.text;
        String updated = saved.updated;

        if (cached.trim().isEmpty()) {
            return new WidgetPair("Нет данных", "Открой приложение", "Расписание ещё не загружено", "Группа " + group, autoUpdateText(context));
        }

        List<DaySchedule> days = splitDays(cleanupSection(cached));
        DaySchedule today = findToday(days);
        if (today == null && days.isEmpty()) {
            today = new DaySchedule(todayString(), "Сегодня", cached, splitPairs(cached), true);
        }

        if (today == null) {
            return new WidgetPair("Сегодня", "Пар не найдено", "В расписании нет сегодняшнего дня", "Группа " + group, updatedText(updated));
        }

        List<String> pairs = filterPairsForSubgroup(today.pairs, subgroup(context));
        if (pairs.isEmpty()) {
            return new WidgetPair("Сегодня", "Пар нет", "Для выбранной подгруппы пар нет", "Группа " + group, updatedText(updated));
        }

        int now = minutesNow();
        PairInfo firstFuture = null;
        PairInfo current = null;
        for (String pair : pairs) {
            PairInfo info = parsePair(pair);
            if (!info.hasTime()) continue;

            if (now >= info.start && now <= info.end) {
                current = info;
                break;
            }

            if (info.start > now && firstFuture == null) {
                firstFuture = info;
            }
        }

        PairInfo chosen = current != null ? current : firstFuture;
        if (chosen == null) {
            PairInfo last = parsePair(pairs.get(pairs.size() - 1));
            return new WidgetPair("Пары закончились", last.time, last.lesson, last.place, updatedText(updated));
        }

        String status = current != null ? "Сейчас идёт" : "Следующая пара";
        return new WidgetPair(status, chosen.time, chosen.lesson, chosen.place, updatedText(updated));
    }

    static String fetchScheduleText(String group) throws IOException {
        if (group == null || !group.matches("\\d{1,15}")) {
            throw new IOException("Неверный номер группы");
        }
        Matcher current = PAGE_WEEK.matcher(requestHtml(SCHEDULE_BASE_URL + group, null));
        if (!current.find()) throw new IOException("Не найдена текущая неделя на сайте БелГУ");

        return fetchScheduleText(group, current.group(1));
    }

    static String fetchScheduleText(String group, String week) throws IOException {
        return fetchScheduleText(group, week, null);
    }

    static String fetchScheduleText(String group, String week, LessonReader reader) throws IOException {
        String html = fetchScheduleHtml(group, week);
        String text = parseScheduleResponse(html, group, week, reader);
        if (!matchesWeek(text, week)) {
            throw new IOException("Сайт БелГУ вернул расписание за другую неделю");
        }
        return text;
    }

    static String fetchScheduleHtml(String group, String range) throws IOException {
        if (group == null || !group.matches("\\d{1,15}") || !range.matches("\\d{16}")) {
            throw new IOException("Неверно указаны группа или период");
        }
        return requestHtml(POST_SCHEDULE_URL, "group=" + group + "&week=" + range);
    }

    static Calendar calendarMonday(Calendar day, boolean upcomingSunday) {
        Calendar monday = (Calendar) day.clone();
        int offset = (monday.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7;
        monday.add(Calendar.DATE, upcomingSunday && offset == 6 ? 1 : -offset);
        return monday;
    }

    static String weekKey(Calendar date, boolean upcomingSunday) {
        Calendar monday = calendarMonday(date, upcomingSunday);
        SimpleDateFormat compact = new SimpleDateFormat("ddMMyyyy", Locale.ROOT);
        compact.setTimeZone(monday.getTimeZone());
        String first = compact.format(monday.getTime());
        monday.add(Calendar.DATE, 6);
        return first + compact.format(monday.getTime());
    }

    static String currentWeekKey() {
        return weekKey(Calendar.getInstance(), false);
    }

    static String nextWeekKey(Calendar date) {
        Calendar next = (Calendar) date.clone();
        next.add(Calendar.DATE, 7);
        return weekKey(next, false);
    }

    static String weekDate(String week, int offset) {
        return week.substring(offset, offset + 2) + "." + week.substring(offset + 2, offset + 4)
                + "." + week.substring(offset + 4, offset + 8);
    }

    static String weekLabel(String week) {
        return weekDate(week, 0) + " — " + weekDate(week, 8);
    }

    static boolean matchesWeek(String text, String week) {
        return text != null && matchesWeek(splitDays(text), week);
    }

    private static boolean matchesWeek(List<DaySchedule> days, String week) {
        if (days.isEmpty()) return false;
        String start = sortableDate(weekDate(week, 0));
        String end = sortableDate(weekDate(week, 8));
        for (DaySchedule day : days) {
            String sortable = sortableDate(day.displayDate);
            if (sortable.compareTo(start) < 0 || sortable.compareTo(end) > 0) return false;
        }
        return true;
    }

    static boolean shouldPreviewNextWeek(String currentWeekText, Calendar date, String subgroup) {
        String text = cleanupSection(currentWeekText);
        List<DaySchedule> days = splitDays(text);
        if (!matchesWeek(days, weekKey(date, false))) return false;

        SimpleDateFormat format = new SimpleDateFormat("yyyyMMdd", Locale.ROOT);
        format.setTimeZone(date.getTimeZone());
        String today = format.format(date.getTime());
        boolean hasKnownSchedule = NO_LESSONS.matcher(text).find();
        for (DaySchedule day : days) {
            if (day.pairs.isEmpty()) continue;
            hasKnownSchedule = true;
            if (sortableDate(day.displayDate).compareTo(today) >= 0
                    && !filterPairsForSubgroup(day.pairs, subgroup).isEmpty()) {
                return false;
            }
        }
        return hasKnownSchedule;
    }

    static String sortableDate(String date) {
        return date.substring(6, 10) + date.substring(3, 5) + date.substring(0, 2);
    }

    static CachedSchedule scheduleCache(Context context, String group, boolean exactWeek, String week) {
        SharedPreferences prefs = prefs(context);
        String legacyText = prefs.getString(cacheKey(KEY_TEXT, group), "");
        String oldDate = prefs.getString(cacheKey(KEY_DATE, group), todayString());
        String oldUpdated = prefs.getString(cacheKey(KEY_UPDATED, group), "");
        if (matchesWeek(legacyText, week)) return new CachedSchedule(oldDate, legacyText, oldUpdated);

        String savedText = prefs.getString(cacheKey(KEY_TEXT + "_" + week, group), "");
        if (!savedText.isEmpty()) {
            return new CachedSchedule(weekDate(week, 0), savedText,
                    prefs.getString(cacheKey(KEY_UPDATED + "_" + week, group), ""));
        }
        if (week.equals(prefs.getString(cacheKey(KEY_NEXT_WEEK, group), ""))) {
            String next = prefs.getString(cacheKey(KEY_NEXT_TEXT, group), "");
            if (!next.isEmpty()) return new CachedSchedule(weekDate(week, 0), next,
                    prefs.getString(cacheKey(KEY_NEXT_UPDATED, group), ""));
        }
        return exactWeek ? new CachedSchedule(weekDate(week, 0), "", "")
                : new CachedSchedule(oldDate, legacyText, oldUpdated);
    }

    static synchronized void saveBrowsedWeek(Context context, String group, String week, String text) {
        SharedPreferences prefs = prefs(context);
        String indexKey = cacheKey(KEY_BROWSED_WEEKS, group);
        List<String> recent = new ArrayList<>();
        recent.add(week);
        SharedPreferences.Editor edit = prefs.edit();
        for (String saved : prefs.getString(indexKey, "").split(",")) {
            if (saved.isEmpty() || saved.equals(week)) continue;
            if (recent.size() < MAX_BROWSED_WEEKS) {
                recent.add(saved);
            } else {
                edit.remove(cacheKey(KEY_TEXT + "_" + saved, group));
                edit.remove(cacheKey(KEY_UPDATED + "_" + saved, group));
            }
        }
        edit.putString(indexKey, android.text.TextUtils.join(",", recent))
                .putString(cacheKey(KEY_TEXT + "_" + week, group), text)
                .putString(cacheKey(KEY_UPDATED + "_" + week, group), nowString()).apply();
    }

    static final class CachedSchedule {
        final String date;
        final String text;
        final String updated;

        CachedSchedule(String date, String text, String updated) {
            this.date = date;
            this.text = removeInlineImagePlaceholders(text);
            this.updated = updated;
        }
    }

    private static String requestHtml(String address, String form) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
        try {
            connection.setInstanceFollowRedirects(false);
            connection.setRequestProperty("User-Agent", "BelGUScheduleApp");
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(10000);
            if (form != null) {
                connection.setRequestMethod("POST");
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");
                connection.setRequestProperty("X-Requested-With", "XMLHttpRequest");
                byte[] encoded = form.getBytes(StandardCharsets.UTF_8);
                connection.setFixedLengthStreamingMode(encoded.length);
                try (java.io.OutputStream out = connection.getOutputStream()) {
                    out.write(encoded);
                }
            }

            int code = connection.getResponseCode();
            if (code < 200 || code >= 300) throw new IOException("Сайт вернул HTTP " + code);

            try (InputStreamReader reader =
                         new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8)) {
                StringBuilder html = new StringBuilder();
                char[] buffer = new char[4096];
                int size;
                while ((size = reader.read(buffer)) != -1) {
                    if (Thread.currentThread().isInterrupted()) throw new IOException("Загрузка отменена");
                    if (html.length() + size > MAX_RESPONSE_CHARS) {
                        throw new IOException("Ответ сайта слишком большой");
                    }
                    html.append(buffer, 0, size);
                }
                return html.toString();
            }
        } finally {
            connection.disconnect();
        }
    }

    interface LessonReader {
        void read(String date, String time, String lesson, String place, String courseId) throws IOException;
    }

    private static String parseScheduleResponse(String html, String group, String week) throws IOException {
        return parseScheduleResponse(html, group, week, null);
    }

    static String parseScheduleResponse(String html, String group, String week, LessonReader reader) throws IOException {
        html = html.replaceAll("(?s)<!--.*?-->", "");
        Matcher heading = GROUP_HEADER.matcher(html);
        Matcher table = SCHEDULE_TABLE.matcher(html);
        if (!heading.find() || !("Группа " + group).equalsIgnoreCase(htmlText(heading.group(1))) || !table.find()) {
            throw new IOException("Сайт не вернул таблицу выбранной группы");
        }

        StringBuilder result = new StringBuilder();
        Matcher rows = TABLE_ROW.matcher(table.group(1));
        int pairCount = 0;
        String currentDay = "";
        String currentTime = "";
        while (rows.find()) {
            if (Thread.currentThread().isInterrupted()) throw new IOException("Загрузка отменена");
            String row = rows.group(1);
            if (!row.contains("lesson") || row.contains("colspan")) {
                Matcher date = DAY_HEADER.matcher(htmlText(row));
                if (date.find()) {
                    appendLine(result, date.group());
                    currentDay = date.group(1).substring(0, 10);
                    currentTime = "";
                    continue;
                }
            }
            if (currentDay.isEmpty()) continue;

            Matcher cells = TABLE_CELL.matcher(row);
            String number = "";
            String time = "";
            String lesson = "";
            String teacher = "";
            String place = "";
            String courseId = "";

            while (cells.find()) {
                Matcher id = CELL_ID.matcher(cells.group(1));
                if (!id.find()) continue;
                String content = htmlText(cells.group(2));
                if (content.isEmpty()) continue;
                switch (id.group(1).toLowerCase(Locale.ROOT)) {
                    case "num": number = content; break;
                    case "time": time = content.replace('–', '-').replace('—', '-'); break;
                    case "lesson":
                        lesson = lesson.isEmpty() ? content : lesson + " " + content;
                        if (reader != null) {
                            Matcher link = COURSE_LINK.matcher(cells.group(2));
                            if (link.find()) courseId = link.group(1);
                        }
                        break;
                    case "teacher": teacher = presentRoom(content.replaceFirst("(?iu)^преп\\.\\s*", "")); break;
                    case "aud": place = presentRoom(content.replaceFirst("(?iu)^ауд\\.\\s*", "")); break;
                    default: break;
                }
            }

            if (!number.isEmpty() || !time.isEmpty()) {
                if (!PAIR_HEADING.matcher(number).matches() || !PAIR_TIME.matcher(time).matches()) {
                    throw new IOException("В таблице отсутствует номер или время пары");
                }
                currentTime = time;
                appendLine(result, number + " " + time);
                pairCount++;
            }

            if (currentTime.isEmpty()) continue;
            if (reader != null && !lesson.isEmpty()) {
                // Subgroup rows share the preceding date and time through HTML rowspan.
                reader.read(currentDay, currentTime, lesson, place, courseId);
            }
            appendLine(result, lesson);
            if (!teacher.isEmpty()) appendLine(result, "Преп.: " + teacher);
            if (!place.isEmpty()) appendLine(result, "Ауд.: " + place);
        }

        if (pairCount > 0) return result.toString();
        String message = htmlText(html.replaceAll("(?is)<script\\b[^>]*>.*?</script>", ""));
        if (message.contains("Нет занятий")) {
            return weekDate(week, 0) + " Понедельник\nНет занятий";
        }
        throw new IOException("Таблица БелГУ пуста без подтверждения отсутствия занятий");
    }

    private static String htmlText(String html) {
        // A semester contains thousands of plain inline cells. Avoid constructing
        // an Android styled document per cell unless it needs HTML decoding.
        String plain = INLINE_TAGS.matcher(html).replaceAll("");
        if (plain.indexOf('<') < 0 && plain.indexOf('>') < 0 && plain.indexOf('&') < 0) {
            return WHITESPACE.matcher(removeInlineImagePlaceholders(plain).replace('\u00A0', ' ')).replaceAll(" ").trim();
        }
        String prepared = html.replaceAll("(?i)<br\\s*/?>", " ");
        CharSequence value = android.os.Build.VERSION.SDK_INT >= 24
                ? Html.fromHtml(prepared, Html.FROM_HTML_MODE_LEGACY) : Html.fromHtml(prepared);
        return WHITESPACE.matcher(removeInlineImagePlaceholders(value.toString()).replace('\u00A0', ' ')).replaceAll(" ").trim();
    }

    private static String removeInlineImagePlaceholders(String text) {
        // Html.fromHtml represents the site's tooltip images as U+FFFC in plain text.
        return text.replace("\uFFFC", "");
    }

    private static void appendLine(StringBuilder result, String line) {
        if (line.isEmpty()) return;
        if (result.length() > 0) result.append('\n');
        result.append(line);
    }

    static String presentRoom(String place) {
        if (place == null) return "";
        String value = place.replace('\u00A0', ' ').replaceAll("^[\\s,;·•]+|[\\s,;·•]+$", "");
        for (int i = 0; i < value.length(); i++) {
            if (Character.isLetterOrDigit(value.charAt(i))) return value;
        }
        return "";
    }

    static synchronized long cacheRevision(Context context, String group) {
        return prefs(context).getLong(cacheKey(KEY_CACHE_REVISION, group), 0);
    }

    static synchronized void saveFetchedSchedule(Context context, String group, String date, String text) {
        prefs(context).edit()
                .putString(cacheKey(KEY_DATE, group), date)
                .putString(cacheKey(KEY_TEXT, group), text)
                .putString(cacheKey(KEY_UPDATED, group), nowString())
                .putLong(cacheKey(KEY_CACHE_REVISION, group), cacheRevision(context, group) + 1)
                .apply();
    }

    static synchronized void saveFetchedScheduleIfCurrent(Context context, String group, long revision, String text) {
        if (group.equals(group(context)) && revision == cacheRevision(context, group)) {
            saveFetchedSchedule(context, group, todayString(), text);
        }
    }

    static String updatedText(String updated) {
        return updated == null || updated.trim().isEmpty() ? "автообновление включено" : "обновлено " + updated;
    }

    static String autoUpdateText(Context context) {
        int hour = prefs(context).getInt(KEY_AUTO_UPDATE_HOUR, 7);
        int minute = prefs(context).getInt(KEY_AUTO_UPDATE_MINUTE, 0);
        return String.format(RU, "автообновление %02d:%02d", hour, minute);
    }

    static List<DaySchedule> splitDays(String fullWeekText) {
        List<DaySchedule> result = new ArrayList<>();

        String prepared = fullWeekText.replaceAll(
                "(?i)(?<!\\n)(\\d{2}\\.\\d{2}\\.\\d{4}\\s+(?:Понедельник|Вторник|Среда|Четверг|Пятница|Суббота|Воскресенье))",
                "\n$1"
        );

        Pattern dayPattern = Pattern.compile(
                "(?i)(\\d{2}\\.\\d{2}\\.\\d{4})\\s+" +
                        "(Понедельник|Вторник|Среда|Четверг|Пятница|Суббота|Воскресенье)" +
                        "(\\s*\\(сегодня\\))?"
        );
        Matcher matcher = dayPattern.matcher(prepared);

        List<Integer> starts = new ArrayList<>();
        List<String> dates = new ArrayList<>();
        List<String> names = new ArrayList<>();
        List<Boolean> todayMarks = new ArrayList<>();

        while (matcher.find()) {
            starts.add(matcher.start());
            dates.add(matcher.group(1));
            names.add(matcher.group(2));
            todayMarks.add(matcher.group(3) != null);
        }

        for (int i = 0; i < starts.size(); i++) {
            int start = starts.get(i);
            int end = (i + 1 < starts.size()) ? starts.get(i + 1) : prepared.length();
            String block = prepared.substring(start, end).trim();
            List<String> pairs = splitPairs(block);
            boolean isActualToday = dates.get(i).equals(todayString());
            result.add(new DaySchedule(dates.get(i), names.get(i), block, pairs, isActualToday));
        }

        return result;
    }

    static DaySchedule findToday(List<DaySchedule> days) {
        String today = todayString();
        for (DaySchedule day : days) {
            if (today.equals(day.displayDate)) return day;
        }

        for (DaySchedule day : days) {
            if (day.isToday && today.equals(day.displayDate)) return day;
        }

        return null;
    }

    static List<String> splitPairs(String sectionText) {
        List<String> pairs = new ArrayList<>();
        String normalized = sectionText.replace('\r', '\n')
                .replaceAll("[ \\t]+", " ")
                .replaceAll("\\n+", "\n");

        Pattern pairPattern = Pattern.compile(
                "(?is)(\\d+\\s*пара)\\s+(\\d{1,2}:\\d{2}\\s*-\\s*\\d{1,2}:\\d{2})(.*?)(?=\\n?\\s*\\d+\\s*пара\\s+\\d{1,2}:\\d{2}\\s*-\\s*\\d{1,2}:\\d{2}|$)"
        );
        Matcher matcher = pairPattern.matcher(normalized);
        while (matcher.find()) {
            String pairNumber = matcher.group(1).replaceAll("\\s+", " ").trim();
            String time = matcher.group(2).replaceAll("\\s*-\\s*", " - ").trim();
            String body = matcher.group(3).trim();

            body = body.replaceAll("(?i)\\bпреп\\.", "\nПреп.:");
            body = body.replaceAll("(?i)\\bауд\\.", "\nАуд.:");
            body = body.replaceAll("(?i)Учебный корпус", "учебный корпус");
            body = body.replaceAll("[ \\t]+", " ");
            body = body.replaceAll("\\n\\s+", "\n");
            body = body.replaceAll("\\n{2,}", "\n").trim();

            String formatted = pairNumber + "  •  " + time;
            if (!body.isEmpty()) formatted += "\n" + body;
            pairs.add(formatted.trim());
        }
        return pairs;
    }

    static List<String> filterPairsForSubgroup(List<String> pairs, String subgroup) {
        List<String> visible = new ArrayList<>();
        if (SUBGROUP_ALL.equals(subgroup)) {
            for (String pair : pairs) {
                visible.addAll(splitPairForAllSubgroups(pair));
            }
            return visible;
        }
        for (String pair : pairs) {
            String filtered = filterPairForSubgroup(pair, subgroup);
            if (!filtered.isEmpty()) {
                visible.add(filtered);
            }
        }
        return visible;
    }

    static List<String> splitPairForAllSubgroups(String pair) {
        List<String> result = new ArrayList<>();
        String first = filterPairForSubgroup(pair, SUBGROUP_1);
        String second = filterPairForSubgroup(pair, SUBGROUP_2);

        if (first.isEmpty() && second.isEmpty()) {
            if (!pair.trim().isEmpty()) result.add(pair.trim());
            return result;
        }

        if (!first.isEmpty() && first.equals(second)) {
            result.add(first);
            return result;
        }

        if (!first.isEmpty()) result.add(first);
        if (!second.isEmpty()) result.add(second);
        return result;
    }

    static String filterPairForSubgroup(String pair, String subgroup) {
        String[] parts = pair.split("\n");
        if (parts.length <= 1) return pair.trim();

        List<String> kept = new ArrayList<>();
        kept.add(parts[0].trim());

        boolean sawSubgroup = false;
        boolean keptSelected = false;
        boolean keptCommonLesson = false;
        boolean keepCurrentBlock = true;

        for (int i = 1; i < parts.length; i++) {
            String line = parts[i].trim();
            if (line.isEmpty()) continue;

            boolean startsLesson = isRawLessonLine(line);
            String lineSubgroup = extractSubgroupFromLine(line);

            if (startsLesson || lineSubgroup != null) {
                if (lineSubgroup != null) {
                    sawSubgroup = true;
                    keepCurrentBlock = subgroup.equals(lineSubgroup);
                    if (keepCurrentBlock) keptSelected = true;
                } else {
                    keepCurrentBlock = true;
                    keptCommonLesson = true;
                }
            }

            if (keepCurrentBlock) {
                kept.add(line);
            }
        }

        if (sawSubgroup && !keptSelected && !keptCommonLesson) return "";
        if (kept.size() <= 1) return "";

        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < kept.size(); i++) {
            if (i > 0) builder.append('\n');
            builder.append(kept.get(i));
        }
        return builder.toString().trim();
    }

    static boolean isRawLessonLine(String line) {
        String lower = line.trim().toLowerCase(RU);
        return lower.matches("^(?:лек\\.|пр\\.з\\.|практ\\.|пр\\.|лаб\\.|сем\\.|конс\\.|экз\\.|зач(?:ёт)?\\.).*");
    }

    static String extractSubgroupFromLine(String line) {
        Matcher direct = Pattern.compile("(?iu)(?<![\\p{L}\\p{N}_])([12])\\s*подгруппа(?![\\p{L}\\p{N}_])").matcher(line);
        if (direct.find()) return direct.group(1);

        Matcher shortForm = Pattern.compile("(?iu)п/г\\s*([12])\\b").matcher(line);
        if (shortForm.find()) return shortForm.group(1);

        return null;
    }

    static PairInfo parsePair(String text) {
        String[] parts = text.split("\\n");
        String first = parts.length > 0 ? parts[0].trim() : "Пара";
        String pairName = first;
        String time = "";
        if (first.contains("•")) {
            String[] head = first.split("•", 2);
            pairName = head[0].trim();
            time = head[1].trim();
        }

        String lesson = "Пара";
        String place = "Аудитория не указана";

        for (int i = 1; i < parts.length; i++) {
            String pretty = prettifyLessonLine(parts[i]);
            if (pretty.startsWith("Аудитория:")) {
                place = presentRoom(pretty.replaceFirst("(?i)^Аудитория:\\s*", ""));
                if (isHorkinaPlace(place)) place = "Хоркина";
            } else if (!pretty.startsWith("Преподаватель:") && lesson.equals("Пара")) {
                lesson = pretty;
            }
        }

        int start = -1;
        int end = -1;
        Matcher matcher = Pattern.compile("(\\d{1,2}):(\\d{2})\\s*-\\s*(\\d{1,2}):(\\d{2})").matcher(time);
        if (matcher.find()) {
            start = Integer.parseInt(matcher.group(1)) * 60 + Integer.parseInt(matcher.group(2));
            end = Integer.parseInt(matcher.group(3)) * 60 + Integer.parseInt(matcher.group(4));
        }

        return new PairInfo(pairName, time, lesson, place, start, end);
    }

    static String prettifyLessonLine(String line) {
        String clean = line.trim().replaceAll("\\s+", " ");
        clean = clean.replace("Преп.:", "Преподаватель:");
        clean = clean.replace("Ауд.:", "Аудитория:");
        clean = clean.replace("Аудитория:", "Аудитория: ").replaceAll("Аудитория:\\s+", "Аудитория: ");
        clean = clean.replace("Преподаватель:", "Преподаватель: ").replaceAll("Преподаватель:\\s+", "Преподаватель: ");

        Matcher practice = Pattern.compile("(?i)^(пр\\.з\\.|лаб\\.)\\s*\\(п/г\\s*([^)]*)\\)\\s*(.+)$").matcher(clean);
        if (practice.find()) {
            String type = practice.group(1).toLowerCase(RU).startsWith("лаб") ? "Лабораторная" : "Практика";
            String group = practice.group(2).replaceAll("\\s+", " ").trim();
            String subject = practice.group(3).trim();
            return type + " • " + group + " • " + subject;
        }

        Matcher lecture = Pattern.compile("(?i)^лек\\.\\s*(.+)$").matcher(clean);
        if (lecture.find()) {
            return "Лекция • " + lecture.group(1).trim();
        }
        return clean;
    }

    static boolean isHorkinaPlace(String place) {
        String lower = place.toLowerCase(RU);
        return lower.contains("универсальный") && lower.contains("спортив")
                || lower.contains("уск")
                || lower.contains("хоркин");
    }

    static String cleanupSection(String text) {
        if (text == null) return "";

        text = text.replace('\u00A0', ' ');
        text = text.replaceAll("(?i)(?<!\\n)(\\d{2}\\.\\d{2}\\.\\d{4}\\s+(?:Понедельник|Вторник|Среда|Четверг|Пятница|Суббота|Воскресенье))", "\n$1");
        text = text.replaceAll("(?i)Нашли ошибку[\\s\\S]*$", "");
        text = text.replaceAll("(?m)^\\s*Ссылка на расписание этой группы\\s*$", "");
        text = text.replaceAll("[ \\t]+", " ");
        text = text.replaceAll("\\n\\s+", "\n");
        text = text.replaceAll("\\n{3,}", "\n\n");
        return text.trim();
    }

    static String todayString() {
        return new SimpleDateFormat("dd.MM.yyyy", RU).format(Calendar.getInstance().getTime());
    }

    static String nowString() {
        return new SimpleDateFormat("dd.MM.yyyy HH:mm", RU).format(Calendar.getInstance().getTime());
    }

    static int minutesNow() {
        Calendar now = Calendar.getInstance();
        return now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
    }

    static class DaySchedule {
        final String displayDate;
        final String dayName;
        final String fullText;
        final List<String> pairs;
        final boolean isToday;

        DaySchedule(String displayDate, String dayName, String fullText, List<String> pairs, boolean isToday) {
            this.displayDate = displayDate;
            this.dayName = dayName;
            this.fullText = fullText;
            this.pairs = pairs;
            this.isToday = isToday;
        }
    }

    static class PairInfo {
        final String pairName;
        final String time;
        final String lesson;
        final String place;
        final int start;
        final int end;

        PairInfo(String pairName, String time, String lesson, String place, int start, int end) {
            this.pairName = pairName;
            this.time = time;
            this.lesson = lesson;
            this.place = place;
            this.start = start;
            this.end = end;
        }

        boolean hasTime() {
            return start >= 0 && end >= 0;
        }
    }

    static class WidgetPair {
        final String status;
        final String time;
        final String lesson;
        final String place;
        final String updated;

        WidgetPair(String status, String time, String lesson, String place, String updated) {
            this.status = status;
            this.time = time;
            this.lesson = lesson;
            this.place = place;
            this.updated = updated;
        }
    }
}
