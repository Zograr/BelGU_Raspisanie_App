package ru.zograr.belguschedule;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** One group's published classes for a single semester, shared by all subject cards. */
final class SubjectSchedule {
    static final Pattern PRINTED_DATE = Pattern.compile("\\d{2}\\.\\d{2}\\.\\d{4}");
    private static final Pattern COURSE_ID = Pattern.compile("[0-9]{1,10}");
    private static final Pattern SPACES = Pattern.compile("\\s+");
    private static final Pattern TYPE_SPACING = Pattern.compile("[.\\s]");
    private static final Pattern CREDIT_SUFFIX = Pattern.compile("зач[её]т$");
    private static final Pattern TYPE = Pattern.compile(
            "(?iu)^((?:дифф?\\.?\\s*)?зач(?:[её]т)?(?:\\.|(?=\\s))|пр\\.\\s*з\\.|практ\\.|пр\\.|лаб\\.|лек\\.|сем\\."
                    + "|конс\\.|экз\\.|пер\\.|инд\\.р\\.|ком\\.|асс\\."
                    + "|(?:консультация|экзамен|пересдача|комиссия)(?=\\s))\\s*");
    private static final Pattern DISPLAY_TYPE = Pattern.compile(
            "(?iu)^(?:лекция|практика|лабораторная|(?:дифф?\\.?\\s*)?зач[ёе]т)\\s*•\\s*");
    private static final Pattern SECTION = Pattern.compile(
            "(?iu)^(?:\\(\\s*п/г\\s*[^)]*\\)|[12]\\s*(?:подгруппа\\s*)?•)\\s*");
    private final List<Lesson> lessons = new ArrayList<>();

    List<Lesson> lessons() {
        return Collections.unmodifiableList(lessons);
    }

    static String title(String label) {
        String text = SPACES.matcher(label.replace('\u00a0', ' ')).replaceAll(" ").trim();
        text = DISPLAY_TYPE.matcher(text).replaceFirst("");
        text = TYPE.matcher(text).replaceFirst("");
        return SECTION.matcher(text).replaceFirst("").trim();
    }

    static String searchTitle(String subject) {
        // Practice entries may wrap a real course name in two administrative
        // labels. Only the search query should lose them, never the counter key.
        String query = subject.replaceFirst("(?iu)^(?:учебная|производственная) практика\\s+", "")
                .replaceFirst("(?iu)\\s*\\(практика\\)$", "").trim();
        return query.isEmpty() ? subject : query;
    }

    private static String key(String title) {
        return title.toLowerCase(Locale.ROOT).replace('ё', 'е').replace('–', '-').replace('—', '-');
    }

    /** Keep the current week's verified links available while the count loads. */
    static final class WeekCourses {
        private final String group, first, last;
        private final Map<String, String> courses = new HashMap<>();

        WeekCourses(String group, String week) {
            this.group = group;
            first = ScheduleDataHelper.sortableDate(ScheduleDataHelper.weekDate(week, 0));
            last = ScheduleDataHelper.sortableDate(ScheduleDataHelper.weekDate(week, 8));
        }

        void add(String label, String id) {
            if (!COURSE_ID.matcher(id).matches()) return;
            String name = key(title(label));
            String previous = courses.get(name);
            // Ambiguous names must wait for the full date and subgroup match.
            courses.put(name, previous == null || previous.equals(id) ? id : "");
        }

        String lookup(String group, String date, String subject) {
            if (!this.group.equals(group)) return "";
            String stamp = ScheduleDataHelper.sortableDate(date);
            if (stamp.compareTo(first) < 0 || stamp.compareTo(last) > 0) return "";
            String id = courses.get(key(subject));
            return id == null ? "" : id;
        }
    }

    static SubjectSchedule parse(String html, String group, SemesterDates term) throws IOException {
        SubjectSchedule result = new SubjectSchedule();
        String parsed = ScheduleDataHelper.parseScheduleResponse(html, group, term.query,
                (date, time, label, place, id) -> result.add(term, date, time, label, place, id));
        if (result.lessons.isEmpty() && !parsed.endsWith("\nНет занятий")) {
            throw new IOException("Не удалось прочитать занятия за семестр");
        }
        return result;
    }

    private void add(SemesterDates term, String date, String time, String label, String room, String id)
            throws IOException {
        if (!PRINTED_DATE.matcher(date).matches() || (!id.isEmpty() && !COURSE_ID.matcher(id).matches())) {
            throw new IOException("Некорректная запись в расписании");
        }
        int day = Integer.parseInt(ScheduleDataHelper.sortableDate(date));
        int[] hours = ScheduleDataHelper.lessonTime(time);
        if (day < term.start || day > term.end || hours == null
                || !ScheduleDataHelper.validDate(day / 10000, day / 100 % 100, day % 100)) {
            throw new IOException("Дата или время не соответствуют периоду");
        }
        int start = hours[0];
        int end = hours[1];
        lessons.add(new Lesson(date, day, time, start, end, label, room, id));
    }

    // The schedule parser already collapses whitespace in each cell. Store only the
    // displayed fields, not the original HTML or a separate copy for each subject.
    String encode() {
        StringBuilder text = new StringBuilder("v1\n");
        for (Lesson item : lessons) {
            text.append(item.date).append('\t').append(item.time).append('\t').append(item.label)
                    .append('\t').append(item.place).append('\t').append(item.courseId).append('\n');
        }
        return text.toString();
    }

    static SubjectSchedule decode(String text, SemesterDates term) throws IOException {
        if (!text.startsWith("v1\n")) throw new IOException("Неизвестный формат расписания");
        SubjectSchedule schedule = new SubjectSchedule();
        for (String line : text.substring(3).split("\n")) {
            if (line.isEmpty()) continue;
            String[] fields = line.split("\t", -1);
            if (fields.length != 5) throw new IOException("Неполная запись в расписании");
            schedule.add(term, fields[0], fields[1], fields[2], fields[3], fields[4]);
        }
        return schedule;
    }

    Summary forSubject(String title, String subgroup, String selectedDate, String selectedTime, Calendar now) {
        Summary summary = new Summary();
        int today = SemesterDates.dayKey(now);
        int minutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        String wanted = key(title);
        Set<String> slots = new HashSet<>();
        Set<String> courses = new HashSet<>();
        Set<String> exactCourses = new HashSet<>();
        int[] selected = ScheduleDataHelper.lessonTime(selectedTime);
        for (Lesson lesson : lessons) {
            if (!lesson.subject.equals(wanted)) continue;
            if (lesson.subgroup != null && !ScheduleDataHelper.SUBGROUP_ALL.equals(subgroup)
                    && !lesson.subgroup.equals(subgroup)) continue;
            if (!lesson.courseId.isEmpty()) {
                courses.add(lesson.courseId);
                if (selected != null && lesson.date.equals(selectedDate)
                        && lesson.start == selected[0] && lesson.end == selected[1]) {
                    exactCourses.add(lesson.courseId);
                }
            }
            // Merge simultaneous subgroup classes, but keep assessments separate.
            String category = lesson.regular ? "class" : lesson.kind;
            if (!slots.add(lesson.date + "/" + lesson.start + "/" + lesson.end + "/" + category)) continue;
            if (lesson.regular) summary.total++;
            if (lesson.day > today || (lesson.day == today && lesson.start > minutes)) {
                if (lesson.regular) summary.remaining++;
                summary.upcoming.add(lesson);
            }
        }
        if (exactCourses.size() == 1) {
            summary.courseId = exactCourses.iterator().next();
        } else if (courses.size() == 1) {
            summary.courseId = courses.iterator().next();
        }
        summary.found = !slots.isEmpty();
        Collections.sort(summary.upcoming, (left, right) -> left.day == right.day
                ? Integer.compare(left.start, right.start) : Integer.compare(left.day, right.day));
        return summary;
    }

    static final class Summary {
        final List<Lesson> upcoming = new ArrayList<>();
        String courseId = "";
        boolean found;
        int total;
        int remaining;
    }

    static final class Lesson {
        final String date;
        final int day;
        final String time;
        final int start;
        final int end;
        final String label;
        final String subject;
        final String subgroup;
        final String place;
        final String courseId;
        final String kind;
        final boolean regular;

        Lesson(String date, int day, String time, int start, int end, String label, String place, String id) {
            this.date = date;
            this.day = day;
            this.time = time;
            this.start = start;
            this.end = end;
            this.label = label;
            this.subject = key(title(label));
            this.subgroup = ScheduleDataHelper.extractSubgroupFromLine(label);
            this.place = place;
            this.courseId = id;
            Matcher type = TYPE.matcher(label);
            String code = type.find() ? TYPE_SPACING.matcher(type.group(1).toLowerCase(Locale.ROOT)).replaceAll("") : "";
            code = CREDIT_SUFFIX.matcher(code).replaceFirst("зач");
            switch (code) {
                case "лек": kind = "Лекция"; break;
                case "пр": case "прз": case "практ": kind = "Практика"; break;
                case "лаб": kind = "Лабораторная"; break;
                case "сем": kind = "Семинар"; break;
                case "конс": case "консультация": kind = "Консультация"; break;
                case "экз": case "экзамен": kind = "Экзамен"; break;
                case "зач": kind = "Зачёт"; break;
                case "дифзач": case "диффзач": kind = "Дифф. зачёт"; break;
                case "пер": case "пересдача": kind = "Пересдача"; break;
                case "ком": case "комиссия": kind = "Комиссия"; break;
                default: kind = "Занятие";
            }
            regular = !code.endsWith("зач") && !code.startsWith("конс")
                    && !code.startsWith("экз") && !code.startsWith("пер") && !code.startsWith("ком");
        }
    }
}
