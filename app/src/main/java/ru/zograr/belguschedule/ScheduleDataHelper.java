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
    private static final Pattern RAW_LESSON = Pattern.compile(
            "^(?:лек\\.|пр\\.з\\.|практ\\.|пр\\.|лаб\\.|сем\\.|конс\\.|экз\\.|зач(?:ёт)?\\.).*");
    private static final Pattern SUBGROUP_LABEL = Pattern.compile(
            "(?iu)(?<![\\p{L}\\p{N}_])([12])\\s*подгруппа(?![\\p{L}\\p{N}_])");
    private static final Pattern SUBGROUP_SHORT = Pattern.compile("(?iu)п/г\\s*([12])\\b");
    private static final Pattern PRACTICE = Pattern.compile("(?iu)^(пр\\.з\\.|лаб\\.)\\s*\\(п/г\\s*([^)]*)\\)\\s*(.+)$");
    private static final Pattern CREDIT = Pattern.compile("(?iu)^((?:дифф?\\.?\\s*)?зач(?:[её]т)?)(?:\\.|(?=\\s))\\s*(.+)$");
    private static final Pattern LECTURE = Pattern.compile("(?iu)^лек\\.\\s*(.+)$");
    private static final Pattern TEACHER_PREFIX = Pattern.compile("(?iu)(?<!\\p{L})преп\\.[ \\t]*:?[ \\t]*");
    private static final Pattern ROOM_PREFIX = Pattern.compile("(?iu)(?<!\\p{L})ауд\\.[ \\t]*:?[ \\t]*");
    private static final Pattern BUILDING = Pattern.compile("(?iu)Учебный корпус");
    private static final Pattern INLINE_SPACES = Pattern.compile("[ \\t]+");
    private static final Pattern NEWLINE_SPACES = Pattern.compile(" *\\n\\s*");
    private static final Pattern PRETTY_TEACHER = Pattern.compile("Преподаватель:\\s*");
    private static final Pattern PRETTY_ROOM = Pattern.compile("Аудитория:\\s*");
    private static final Pattern HYPHEN = Pattern.compile("\\s*-\\s*");
    private static final Pattern DAY_HEADER = Pattern.compile(
            "(?iu)^(\\d{2}\\.\\d{2}\\.\\d{4}\\s+(?:Понедельник|Вторник|Среда|Четверг|Пятница|Суббота|Воскресенье))(?:\\s*\\(сегодня\\))?");
    private static final Pattern PAIR_HEADING = Pattern.compile("(?iu)^\\d{1,2}\\s*пара$");
    private static final String CLOCK = "([01]?\\d|2[0-3]):([0-5]\\d)";
    private static final String RANGE = CLOCK + "\\s*-\\s*" + CLOCK;
    private static final Pattern PAIR_TIME = Pattern.compile(RANGE);
    private static final Pattern PAIR_START = Pattern.compile(
            "(?iu)(?<!\\d)(\\d{1,2}\\s*пара)\\s+(" + RANGE + ")(?!\\d)");
    private static final String DAY_LABEL = "([0-9]{2}\\.[0-9]{2}\\.[0-9]{4})[\\s\\u00a0\\u202f]+"
            + "(Понедельник|Вторник|Среда|Четверг|Пятница|Суббота|Воскресенье)";
    private static final Pattern DAY_START = Pattern.compile("(?iu)" + DAY_LABEL);
    private static final Pattern JOINED_DAY = Pattern.compile("(?iu)(?<!\\n)(?=" + DAY_LABEL + ")");
    private static final Pattern NO_LESSONS = Pattern.compile("(?imu)^Нет занятий[.!]?$");
    private static final Pattern WEEK_KEY = Pattern.compile("[0-9]{16}");
    private static final Pattern GROUP_LINK = Pattern.compile("(?i)<a\\b[^>]*\\bhref\\s*=\\s*['\"][^'\"]*\\?group=([0-9]{4,12})['\"]");
    private static final Pattern EMPTY_TABLE = Pattern.compile("(?iu)>\\s*Нет\\s+занятий[.!]?\\s*<");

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


    static WidgetPair widgetPair(List<String> pairs, int now, String updated) {
        List<PairInfo> parsed = new ArrayList<>(pairs.size());
        for (String pair : pairs) parsed.add(parsePair(pair));
        return widgetPairFromParsed(parsed, now, updated);
    }

    static WidgetPair widgetPairFromParsed(List<PairInfo> pairs, int now, String updated) {
        PairInfo firstFuture = null;
        PairInfo current = null;
        PairInfo last = null;
        for (PairInfo info : pairs) {
            if (!info.hasTime()) continue;
            if (isInProgress(info.start, info.end, now)) {
                current = info;
                break;
            }
            if (info.start > now && (firstFuture == null || info.start < firstFuture.start)) firstFuture = info;
            if (last == null || info.end > last.end) last = info;
        }
        PairInfo chosen = current != null ? current : firstFuture;
        if (chosen == null) {
            if (last == null) return new WidgetPair("Нет данных", "Нет времени", "Обнови расписание", "", updatedText(updated));
            return new WidgetPair("Пары закончились", last.time, last.lesson, last.place, updatedText(updated));
        }
        String status = current != null ? "Сейчас идёт" : "Следующая пара";
        return new WidgetPair(status, chosen.time, chosen.lesson, chosen.place, updatedText(updated));
    }

    // A pair ends at its published end time. Adjacent pairs cannot both be active.
    static boolean isInProgress(int start, int end, int now) {
        if (start < 0 || end < 0 || start == end) return false;
        return end < start ? now >= start || now < end : now >= start && now < end;
    }

    static int[] lessonTime(String time) {
        if (time == null) return null;
        Matcher match = PAIR_TIME.matcher(normalizeSpacing(time).trim());
        if (!match.matches()) return null;
        int start = Integer.parseInt(match.group(1)) * 60 + Integer.parseInt(match.group(2));
        int end = Integer.parseInt(match.group(3)) * 60 + Integer.parseInt(match.group(4));
        return start == end ? null : new int[]{start, end};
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

    static String shiftWeek(String week, int offset) {
        Calendar monday = Calendar.getInstance();
        if (week != null && WEEK_KEY.matcher(week).matches()) {
            Calendar candidate = (Calendar) monday.clone();
            candidate.set(Integer.parseInt(week.substring(4, 8)), Integer.parseInt(week.substring(2, 4)) - 1,
                    Integer.parseInt(week.substring(0, 2)));
            if (week.equals(weekKey(candidate, false))) monday = candidate;
        }
        monday.add(Calendar.DATE, offset * 7);
        return weekKey(monday, false);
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
        if (text == null || text.isEmpty() || week == null || !WEEK_KEY.matcher(week).matches()) return false;
        // A cache lookup only needs the dates. Don't parse and format every lesson here.
        String start = sortableDate(weekDate(week, 0));
        String end = sortableDate(weekDate(week, 8));
        Matcher header = DAY_START.matcher(text);
        if (!header.find()) return false;
        do {
            if (!dateInRange(header.group(1), start, end)) return false;
        } while (header.find());
        return true;
    }

    static boolean matchesWeek(List<DaySchedule> days, String week) {
        if (days.isEmpty() || week == null || !WEEK_KEY.matcher(week).matches()) return false;
        String start = sortableDate(weekDate(week, 0));
        String end = sortableDate(weekDate(week, 8));
        for (DaySchedule day : days) {
            if (!dateInRange(day.displayDate, start, end)) return false;
        }
        return true;
    }

    private static boolean dateInRange(String date, String start, String end) {
        String value = sortableDate(date);
        if (value.compareTo(start) < 0 || value.compareTo(end) > 0) return false;
        return validDate(Integer.parseInt(date.substring(6, 10)), Integer.parseInt(date.substring(3, 5)),
                Integer.parseInt(date.substring(0, 2)));
    }

    static boolean validDate(int year, int month, int day) {
        if (year < 1 || day < 1 || month < 1 || month > 12) return false;
        if (month == 2) {
            boolean leap = year % 4 == 0 && (year % 100 != 0 || year % 400 == 0);
            return day <= (leap ? 29 : 28);
        }
        return day <= (month == 4 || month == 6 || month == 9 || month == 11 ? 30 : 31);
    }

    static boolean shouldPreviewNextWeek(String currentWeekText, Calendar date, String subgroup) {
        String text = cleanupSection(currentWeekText);
        return shouldPreviewNextWeek(text, splitDays(text), date, subgroup);
    }

    static boolean shouldPreviewNextWeek(String text, List<DaySchedule> days, Calendar date, String subgroup) {
        if (!matchesWeek(days, weekKey(date, false))) return false;

        SimpleDateFormat format = new SimpleDateFormat("yyyyMMdd", Locale.ROOT);
        format.setTimeZone(date.getTimeZone());
        String today = format.format(date.getTime());
        boolean hasKnownSchedule = NO_LESSONS.matcher(text).find();
        for (DaySchedule day : days) {
            if (day.pairs.isEmpty()) {
                if (sortableDate(day.displayDate).compareTo(today) >= 0
                        && !NO_LESSONS.matcher(day.fullText).find()) return false;
                continue;
            }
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
        if (matchesWeek(savedText, week)) {
            return new CachedSchedule(weekDate(week, 0), savedText,
                    prefs.getString(cacheKey(KEY_UPDATED + "_" + week, group), ""));
        }
        if (week.equals(prefs.getString(cacheKey(KEY_NEXT_WEEK, group), ""))) {
            String next = prefs.getString(cacheKey(KEY_NEXT_TEXT, group), "");
            if (matchesWeek(next, week)) return new CachedSchedule(weekDate(week, 0), next,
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

    enum Directory {
        TEACHER("teachers", "teach", "teacher"),
        ROOM("auditories", "aud", "auditory");

        private final String url, field;
        private final Pattern selfLink;

        Directory(String path, String field, String parameter) {
            url = "https://bsuedu.ru/bsu/education/schedule/" + path + "/show_schedule.php";
            this.field = field;
            selfLink = Pattern.compile("(?i)<a\\b[^>]*\\bhref\\s*=\\s*['\"](?:\\./)?index\\.php\\?"
                    + parameter + "=([0-9]+)['\"]");
        }

        String fetch(String id, String week) throws IOException {
            if (!id.matches("[0-9]{1,15}") || !WEEK_KEY.matcher(week).matches()) throw new IOException("Некорректный запрос");
            return parse(requestHtml(url, field + "=" + id + "&week=" + week), id, week);
        }

        String parse(String html, String id, String week) throws IOException {
            String page = html.replaceAll("(?s)<!--.*?-->", "");
            Matcher link = selfLink.matcher(page);
            Matcher table = SCHEDULE_TABLE.matcher(page);
            if (!link.find() || !id.equals(link.group(1)) || !table.find() || link.start() > table.start()) {
                throw new IOException("Сайт не подтвердил выбранное расписание");
            }
            String text = parseTable(page, table.group(1), week, null, this);
            if (!matchesWeek(text, week)) throw new IOException("Получена другая неделя");
            return text.endsWith("\nНет занятий") ? "" : text;
        }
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
        return parseTable(html, table.group(1), week, reader, null);
    }

    private static String parseTable(String html, String table, String week, LessonReader reader,
                                     Directory directory) throws IOException {
        StringBuilder result = new StringBuilder();
        Matcher rows = TABLE_ROW.matcher(table);
        int pairCount = 0;
        boolean hasLesson = false;
        String currentDay = "";
        String currentTime = "";
        String currentNumber = "";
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
            String groups = "";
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
                    case "group":
                    case "aud":
                        // The room page uses id="aud" for the groups in that room.
                        if (directory == Directory.ROOM || "group".equalsIgnoreCase(id.group(1))) {
                            Matcher links = GROUP_LINK.matcher(cells.group(2));
                            StringBuilder found = new StringBuilder();
                            while (links.find()) appendLine(found, "гр. " + links.group(1));
                            groups = found.length() == 0 ? content : found.toString();
                        } else {
                            place = presentRoom(content.replaceFirst("(?iu)^ауд\\.[\\s:]*", ""));
                        }
                        break;
                    default: break;
                }
            }

            if (!number.isEmpty() || !time.isEmpty()) {
                if (!PAIR_HEADING.matcher(number).matches() || lessonTime(time) == null) {
                    throw new IOException("В таблице отсутствует номер или время пары");
                }
                currentTime = normalizeSpacing(time);
                currentNumber = number;
                appendLine(result, currentNumber + " " + currentTime);
                pairCount++;
            } else if (directory != null && !currentTime.isEmpty() && !lesson.isEmpty()) {
                // A rowspan on a directory page can span several unrelated lessons.
                appendLine(result, currentNumber + " " + currentTime);
                pairCount++;
            }

            if (currentTime.isEmpty()) continue;
            if (!lesson.isEmpty()) hasLesson = true;
            if (reader != null && !lesson.isEmpty()) {
                // Subgroup rows share the preceding date and time through HTML rowspan.
                reader.read(currentDay, currentTime, lesson, place, courseId);
            }
            appendLine(result, lesson);
            if (!teacher.isEmpty()) appendLine(result, "Преп.: " + teacher);
            if (!groups.isEmpty()) appendLine(result, groups);
            if (!place.isEmpty()) appendLine(result, "Ауд.: " + place);
        }

        if (pairCount > 0) {
            if (!hasLesson) throw new IOException("В таблице не указаны предметы");
            return result.toString();
        }
        if (EMPTY_TABLE.matcher(html.replaceAll("(?is)<script\\b[^>]*>.*?</script>", "")).find()) {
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
        List<DaySchedule> days = new ArrayList<>();
        Matcher header = DAY_START.matcher(fullWeekText);
        String today = todayString();
        int start = -1;
        String date = "", name = "";
        while (header.find()) {
            if (start >= 0) addDay(days, date, name, fullWeekText.substring(start, header.start()), today);
            start = header.start();
            date = header.group(1);
            name = header.group(2);
        }
        if (start >= 0) addDay(days, date, name, fullWeekText.substring(start), today);
        return days;
    }

    private static void addDay(List<DaySchedule> days, String date, String name, String content, String today) {
        String block = content.trim();
        days.add(new DaySchedule(date, name, block, splitPairs(block), date.equals(today)));
    }

    static DaySchedule findToday(List<DaySchedule> days) {
        String today = todayString();
        for (DaySchedule day : days) {
            if (today.equals(day.displayDate)) return day;
        }
        return null;
    }

    static List<String> splitPairs(String sectionText) {
        List<String> pairs = new ArrayList<>();
        String normalized = normalizeSpacing(sectionText);
        Matcher header = PAIR_START.matcher(normalized);
        String label = "";
        int start = -1;
        while (header.find()) {
            if (start >= 0) pairs.add(formatPair(label, normalized.substring(start, header.start())));
            label = WHITESPACE.matcher(header.group(1)).replaceAll(" ") + "  •  "
                    + HYPHEN.matcher(header.group(2)).replaceAll(" - ");
            start = header.end();
        }
        if (start >= 0) pairs.add(formatPair(label, normalized.substring(start)));
        return pairs;
    }

    private static String formatPair(String label, String raw) {
        String body = TEACHER_PREFIX.matcher(raw).replaceAll("\nПреп.: ");
        body = ROOM_PREFIX.matcher(body).replaceAll("\nАуд.: ");
        body = BUILDING.matcher(body).replaceAll("учебный корпус");
        body = INLINE_SPACES.matcher(body).replaceAll(" ");
        body = NEWLINE_SPACES.matcher(body).replaceAll("\n").trim();
        return body.isEmpty() ? label : label + "\n" + body;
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
        return RAW_LESSON.matcher(lower).matches();
    }

    static String extractSubgroupFromLine(String line) {
        Matcher direct = SUBGROUP_LABEL.matcher(line);
        if (direct.find()) return direct.group(1);

        Matcher shortForm = SUBGROUP_SHORT.matcher(line);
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

        int[] range = lessonTime(time);
        return new PairInfo(pairName, time, lesson, place, range == null ? -1 : range[0], range == null ? -1 : range[1]);
    }

    static String prettifyLessonLine(String line) {
        String clean = WHITESPACE.matcher(line.trim()).replaceAll(" ");
        if (clean.contains("Ауд.")) clean = clean.replace("Ауд.:", "Аудитория:");
        if (clean.contains("Преп.")) clean = clean.replace("Преп.:", "Преподаватель:");
        if (clean.contains("Аудитория:")) clean = PRETTY_ROOM.matcher(clean).replaceAll("Аудитория: ");
        if (clean.contains("Преподаватель:")) clean = PRETTY_TEACHER.matcher(clean).replaceAll("Преподаватель: ");

        Matcher practice = PRACTICE.matcher(clean);
        if (practice.find()) {
            String type = practice.group(1).toLowerCase(RU).startsWith("лаб") ? "Лабораторная" : "Практика";
            String group = practice.group(2).trim();
            String subject = practice.group(3).trim();
            return type + " • " + group + " • " + subject;
        }

        Matcher exam = CREDIT.matcher(clean);
        if (exam.find()) {
            String type = exam.group(1).toLowerCase(RU).startsWith("ди") ? "Дифф. зачёт" : "Зачёт";
            return type + " • " + exam.group(2).trim();
        }

        Matcher lecture = LECTURE.matcher(clean);
        if (lecture.find()) {
            return "Лекция • " + lecture.group(1).trim();
        }
        return clean;
    }

    private static final Pattern SPORTS_CENTRE = Pattern.compile("(?<![\\p{L}\\p{N}])уск(?![\\p{L}\\p{N}])");

    static boolean isHorkinaPlace(String place) {
        if (place == null) return false;
        String lower = place.toLowerCase(RU);
        return lower.contains("универсальный") && lower.contains("спортив")
                || SPORTS_CENTRE.matcher(lower).find()
                || lower.contains("хоркин");
    }

    private static String normalizeSpacing(String text) {
        return removeInlineImagePlaceholders(text).replace('\u00A0', ' ').replace('\u202F', ' ')
                .replace('\u2013', '-').replace('\u2014', '-').replace('\u2212', '-')
                .replace('\r', '\n');
    }

    static String cleanupSection(String text) {
        if (text == null) return "";
        text = JOINED_DAY.matcher(normalizeSpacing(text)).replaceAll("\n");
        text = text.replaceAll("(?iu)Нашли ошибку[\\s\\S]*$", "");
        text = text.replaceAll("(?m)^\\s*Ссылка на расписание этой группы\\s*$", "");
        text = text.replaceAll("(?m)^\\s*Группа\\s+\\d+\\s*$", "");
        text = INLINE_SPACES.matcher(text).replaceAll(" ");
        text = text.replaceAll("(?m)^\\s+|\\s+$", "");
        return text.replaceAll("\\n{2,}", "\n").trim();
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
