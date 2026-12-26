package ru.zograr.belguschedule;

import java.util.Arrays;
import java.util.Locale;
import java.util.regex.Pattern;

/** Search labels without losing the index of the actual room or department. */
final class DirectoryChoices {
    private static final Pattern DASH = Pattern.compile("[\\s\\p{Z}]*[\\p{Pd}−][\\s\\p{Z}]*");
    private static final Pattern SEPARATOR = Pattern.compile("[^\\p{L}\\p{N}/-]+");
    private static final Pattern LABEL = Pattern.compile("^(?:ауд|аудитория|корпус) ");
    private final String[] keys;
    private final String[] primary;

    DirectoryChoices(String[] labels) {
        keys = new String[labels.length];
        primary = new String[labels.length];
        for (int i = 0; i < labels.length; i++) {
            keys[i] = normalize(labels[i]);
            int line = labels[i].indexOf('\n');
            String first = line < 0 ? keys[i] : normalize(labels[i].substring(0, line));
            primary[i] = LABEL.matcher(first).replaceFirst("");
        }
    }

    private static String normalize(String text) {
        String lower = text.toLowerCase(Locale.ROOT).replace('ё', 'е');
        return SEPARATOR.matcher(DASH.matcher(lower).replaceAll("-")).replaceAll(" ").trim();
    }

    int[] filter(String query) {
        String text = query == null ? "" : normalize(query);
        String[] parts = text.split(" ");
        String name = LABEL.matcher(text).replaceFirst("");
        int[] order = new int[keys.length];
        int[] rank = new int[keys.length];
        Arrays.fill(rank, -1);
        int size = 0;
        outer: for (int i = 0; i < keys.length; i++) {
            for (String part : parts) if (!keys[i].contains(part)) continue outer;
            rank[i] = text.isEmpty() || primary[i].equals(name) ? 0
                    : primary[i].startsWith(name) ? 1 : primary[i].contains(name) ? 2 : 3;
        }
        // Keep the catalog order within each rank, including identical room names at different addresses.
        for (int priority = 0; priority <= 3; priority++) {
            for (int i = 0; i < keys.length; i++) {
                if (rank[i] == priority) order[size++] = i;
            }
        }
        return Arrays.copyOf(order, size);
    }
}
