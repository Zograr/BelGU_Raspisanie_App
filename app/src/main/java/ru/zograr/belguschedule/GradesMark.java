package ru.zograr.belguschedule;

import java.util.Locale;
import java.util.regex.Pattern;

final class GradesMark {
    private static final String TOKEN = "(?:нн?|[2-5]|(?:не)?зач\\.?|дифф\\.?\\s*зач\\.?|з)";
    private static final Pattern CELL = Pattern.compile(TOKEN + "(?:\\s*[,;:/()]\\s*\\(?\\s*" + TOKEN + "\\)?)*");
    private static final Pattern FAIL = token("2");
    private static final Pattern ABSENCE = token("нн?");
    private static final Pattern CLOSED = Pattern.compile(
            "(?<![\\p{L}\\p{N}])нн?\\s*[,;:/()]\\s*\\(?\\s*(?:[345]|зач\\.?|з)(?![\\p{L}\\p{N}])");

    private static Pattern token(String alternatives) {
        return Pattern.compile("(?<![\\p{L}\\p{N}])(?:" + alternatives + ")(?![\\p{L}\\p{N}])");
    }

    static boolean closedAbsence(String mark) {
        return CLOSED.matcher(mark).find();
    }

    static boolean problem(String value) {
        String mark = value.toLowerCase(Locale.ROOT);
        return FAIL.matcher(mark).find() || ABSENCE.matcher(CLOSED.matcher(mark).replaceAll("")).find();
    }

    static String fromColumns(String raw, String subject) {
        if (subject.trim().isEmpty()) return "";
        boolean afterSubject = false;
        StringBuilder result = new StringBuilder();
        for (String part : raw.split("\\|")) {
            String cell = part.replace('\u00a0', ' ').trim();
            if (!afterSubject) {
                afterSubject = cell.equalsIgnoreCase(subject.trim());
            } else if (CELL.matcher(cell.toLowerCase(Locale.ROOT)).matches()) {
                if (result.length() > 0) result.append(", ");
                result.append(cell);
            }
        }
        return result.toString();
    }

    private GradesMark() {}
}
