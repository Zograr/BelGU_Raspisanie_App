package ru.zograr.belguschedule;

/** Space available inside a widget is reported in dp by the launcher. */
final class WidgetLayout {
    final int width;
    final int height;
    private final float scale;

    WidgetLayout(int width, int height, float fontScale) {
        this.width = width;
        this.height = height;
        this.scale = Math.max(1f, fontScale);
    }

    // Older launchers provide the extrema across rotations, not the size of one view.
    static WidgetLayout fromBounds(int minWidth, int minHeight, int maxWidth, int maxHeight,
                                   float fontScale, boolean landscape) {
        return new WidgetLayout(landscape ? Math.max(minWidth, maxWidth) : minWidth,
                landscape ? minHeight : Math.max(minHeight, maxHeight), fontScale);
    }

    String status(String label, boolean hasTitle) {
        if (width >= (hasTitle ? 300 : 160) * Math.min(scale, 1.2f)) return label;
        switch (label) {
            case "Сейчас идёт": return "Сейчас";
            case "Следующая пара": return "Далее";
            case "Пары закончились": return width < 130 ? "Прошла" : "Завершено";
            default:
                // Preserve the date of the next teaching day.
                int comma = label.indexOf(", ");
                return comma < 0 ? label : label.substring(comma + 2);
        }
    }

    boolean showPairTitle() {
        return width >= 220 * Math.min(scale, 1.10f);
    }

    String dayTitle(String title) {
        if (width >= 218) return title;
        switch (title) {
            case "Понедельник": return "Пн";
            case "Вторник": return "Вт";
            case "Среда": return "Ср";
            case "Четверг": return "Чт";
            case "Пятница": return "Пт";
            case "Суббота": return "Сб";
            case "Воскресенье": return "Вс";
            case "Сегодня": return width < 175 ? "Сег." : title;
            case "След. неделя": return "С";
            default: return title;
        }
    }

    String dayDate(String date) {
        return width < 270 && date.length() == 10 ? date.substring(0, 5) : date;
    }

    String footer(int remaining, String updated) {
        if (remaining == 0) return updated;
        if (width >= 264) return "Ещё " + remaining + " в приложении  •  " + updated;
        String suffix = updated.replaceFirst("^обновлено ", "");
        return "Ещё " + remaining + (suffix.matches("\\d{1,2}:\\d{2}") ? " • " + suffix : "");
    }

    String place(String full) {
        return width < 160 ? full.replace(" • Корп. ", " · к. ") : full;
    }

    String breakLabel(String pause, boolean hasPlace) {
        if (pause.isEmpty() || hasPlace && width < 170) return "";
        return hasPlace && width < 240 * Math.min(scale, 1.25f) ? pause : "5 мин: " + pause;
    }

    int lessonLines(boolean compact, boolean detailed, float clock, float lesson, float place, float updated) {
        int fixed = compact ? 30 : detailed ? 48 : 46;
        if (place > 0) fixed += Math.ceil(place * 1.25f) + (detailed ? 2 : 0);
        if (updated > 0) fixed += Math.ceil(updated * 1.25f) + 2;
        int available = height - fixed - (int) Math.ceil(clock * 1.25f);
        return Math.max(1, Math.min(3, available / (int) Math.ceil(lesson * 1.25f)));
    }

    static String breakTime(int number, int start, int end) {
        int pause;
        switch (number) {
            case 1: pause = 9 * 60 + 15; break;
            case 2: pause = 11 * 60; break;
            case 3: pause = 13 * 60 + 5; break;
            case 4: pause = 14 * 60 + 50; break;
            case 5: pause = 16 * 60 + 35; break;
            default: return "";
        }
        if (start < 0 || start >= pause || end <= pause + 5) return "";
        return String.format(java.util.Locale.ROOT, "%d:%02d–%d:%02d",
                pause / 60, pause % 60, (pause + 5) / 60, (pause + 5) % 60);
    }

    int rows() {
        // Header, footer, outer padding and margins take 72dp. Each row
        // includes two lines of text, its inter-row gap and internal spacing.
        int rowHeight = width < 185 ? 46 : 30;
        return Math.max(1, (height - 72) / Math.round(rowHeight * Math.min(scale, 1.4f)));
    }

    int rowTitleLines(int visible, boolean showDetails) {
        int available = (height - 72) / Math.max(1, visible) - 2;
        if (showDetails) available -= (int) Math.ceil(size(9, 12) * 1.25f);
        return Math.max(1, Math.min(3, available / (int) Math.ceil(size(11, 14) * 1.25f)));
    }

    float size(int normal, int limit) {
        return Math.min(normal * scale, limit);
    }

    float timeSize(int normal, int limit) {
        return Math.min(size(normal, limit), Math.max(11f, (width - 20) / 5.95f));
    }
}
