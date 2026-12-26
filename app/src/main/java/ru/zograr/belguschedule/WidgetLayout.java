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

    String status(String label, boolean hasTitle) {
        if (width >= (hasTitle ? 300 : 160)) return label;
        switch (label) {
            case "Сейчас идёт": return "Сейчас";
            case "Следующая пара": return "Далее";
            case "Пары закончились": return "Завершено";
            default:
                // Preserve the date of the next teaching day.
                int comma = label.indexOf(", ");
                return comma < 0 ? label : label.substring(comma + 2);
        }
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
        return Math.max(1, (height - 72) / Math.round(30 * Math.min(scale, 1.4f)));
    }

    float size(int normal, int limit) {
        return Math.min(normal * scale, limit);
    }

    float timeSize(int normal, int limit) {
        return Math.min(size(normal, limit), Math.max(11f, (width - 20) / 5.95f));
    }
}
