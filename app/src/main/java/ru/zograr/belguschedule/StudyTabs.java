package ru.zograr.belguschedule;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class StudyTabs {
    private static final String[] DEFAULT = {"today", "week", "grades", "pegas"};
    private static final Set<String> TABS = new HashSet<>(Arrays.asList(DEFAULT));
    static final String KEY = "study_tab_order";

    private StudyTabs() {}

    static String[] read(String saved) {
        if (saved == null || saved.isEmpty()) return DEFAULT.clone();
        List<String> parts = new ArrayList<>(Arrays.asList(saved.split(",", -1)));
        // In 1.22 the removed fifth tab could be anywhere in a custom order.
        parts.remove("session");
        return parts.size() == DEFAULT.length && parts.containsAll(TABS)
                ? parts.toArray(new String[0]) : DEFAULT.clone();
    }

    static String encode(String[] order) {
        StringBuilder result = new StringBuilder();
        for (String id : order) {
            if (result.length() != 0) result.append(',');
            result.append(id);
        }
        return result.toString();
    }

    static void swap(String[] order, int index, int other) {
        if (index < 0 || index >= order.length || other < 0 || other >= order.length) return;
        String value = order[index];
        order[index] = order[other];
        order[other] = value;
    }

    static String label(String key) {
        switch (key) {
            case "week": return "Неделя";
            case "grades": return "Оценки";
            case "pegas": return "Пегас";
            default: return "Сегодня";
        }
    }
}
