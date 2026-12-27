package ru.zograr.belguschedule;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

final class StudyTabs {
    private static final String[] DEFAULT = {"today", "week", "grades", "pegas", "session"};
    private static final Set<String> TABS = new HashSet<>(Arrays.asList(DEFAULT));
    static final String KEY = "study_tab_order";

    private StudyTabs() {}

    static String[] read(String saved) {
        String[] parts = saved == null ? new String[0] : saved.split(",", -1);
        return parts.length == DEFAULT.length && TABS.equals(new HashSet<>(Arrays.asList(parts)))
                ? parts : DEFAULT.clone();
    }

    static String encode(String[] order) {
        StringBuilder result = new StringBuilder();
        for (String id : order) {
            if (result.length() != 0) result.append(',');
            result.append(id);
        }
        return result.toString();
    }

    static void move(String[] order, int index, int direction) {
        int other = index + direction;
        if (index < 0 || index >= order.length || other < 0 || other >= order.length) return;
        String value = order[index];
        order[index] = order[other];
        order[other] = value;
    }

    static int columns(int width, float scale, int sdk) {
        float available = width / Math.max(1f, scale);
        if (available < (sdk >= 26 ? 205 : 247)) return 2;
        return available < (sdk >= 26 ? 325 : 395) ? 3 : 5;
    }

    static String label(String key) {
        switch (key) {
            case "week": return "Неделя";
            case "grades": return "Оценки";
            case "pegas": return "Пегас";
            case "session": return "Сессия";
            default: return "Сегодня";
        }
    }
}
