package ru.zograr.belguschedule;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Compare occupied grade slots. Reordering or correcting a mark must not send a new alert. */
final class GradeChanges {
    private GradeChanges() {}

    static List<String> observe(Set<String> seen, String week, List<GradesReport.Row> rows, int enabledDay) {
        MessageDigest sha;
        try {
            sha = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException unavailable) {
            throw new IllegalStateException(unavailable);
        }
        List<String> changes = new ArrayList<>();
        Map<String, Integer> counts = new HashMap<>();
        int first = GradesWeek.firstDay(week);
        String identity = first == 0 ? week : String.valueOf(first);
        String marker = hash(sha, "week|" + identity);
        boolean known = seen.contains(marker);
        for (GradesReport.Row row : rows) {
            if (row.key.isEmpty() || row.slot.isEmpty()) continue;
            int day = GradesWeek.firstDay(row.date);
            if (day == 0) continue;
            // A valid but ungraded lesson establishes a baseline. An invalid table cannot.
            if (!known) seen.add(marker);
            if (row.marks.isEmpty()) continue;
            String lesson = day + "|" + row.slot + "|" + row.key;
            Integer previous = counts.get(lesson);
            int position = previous == null ? 0 : previous;
            for (String grade : row.marks) {
                if (seen.add(hash(sha, lesson + "|" + ++position)) && (known || day > enabledDay)) {
                    changes.add(row.subject + " · " + grade);
                }
            }
            counts.put(lesson, position);
        }
        return changes;
    }

    private static String hash(MessageDigest sha, String text) {
        byte[] digest = sha.digest(text.getBytes(StandardCharsets.UTF_8));
        StringBuilder id = new StringBuilder(32);
        for (int i = 0; i < 16; i++) {
            id.append(Character.forDigit((digest[i] & 255) >>> 4, 16));
            id.append(Character.forDigit(digest[i] & 15, 16));
        }
        return id.toString();
    }
}
