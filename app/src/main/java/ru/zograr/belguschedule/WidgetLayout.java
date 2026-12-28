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
        if (pause.isEmpty()) return "";
        if (width < 135 || (hasPlace && width >= 185 && width < 220)) return shortPause(pause);
        if (width < 185) return "5 мин " + pause;
        return "5 мин · " + pause;
    }

    String dayPlace(String place, boolean hasBreak) {
        if (width < 185 || (hasBreak && width < 232 * Math.min(scale, 1.25f))) {
            return place.replaceFirst("^Ауд\\. ", "").replace(" • Корп. ", " · к. ");
        }
        return place;
    }

    private static String shortPause(String pause) {
        return "5 мин с " + pause.substring(0, pause.indexOf('–'));
    }

    enum PausePosition { NONE, BESIDE, BELOW, BADGE }

    private float besideSize(float clock) {
        // The text spans about 6 em for the clock and 10.25 em for the label and break range.
        return (width - 32 - 6 * clock) / 10.25f;
    }

    float pauseSize(PausePosition position, float clock) {
        if (position == PausePosition.BESIDE) return Math.min(size(10, 12), besideSize(clock));
        return width < 125 ? 9.5f : size(10, width < 145 ? 11 : 12);
    }

    PausePosition pausePosition(String pause, boolean compact, boolean detailed, float clock) {
        if (pause.isEmpty()) return PausePosition.NONE;
        if (besideSize(clock) >= 9.5f) return PausePosition.BESIDE;
        if (height >= (compact ? 90 : detailed ? 132 : 108)) return PausePosition.BELOW;
        return PausePosition.BADGE;
    }

    String pairPause(String pause, PausePosition position) {
        if (position == PausePosition.NONE) return "";
        if ((position == PausePosition.BADGE && width < 174) || width < 110) return shortPause(pause);
        return width < 145 ? "5 мин " + pause : "Перерыв " + pause;
    }

    int lessonLines(boolean compact, boolean detailed, float clock, float lesson, float place, float updated,
                    float pause) {
        int fixed = compact ? 30 : detailed ? 48 : 46;
        if (place > 0) fixed += Math.ceil(place * 1.25f) + (detailed ? 2 : 0);
        if (updated > 0) fixed += Math.ceil(updated * 1.25f) + 2;
        if (pause > 0) fixed += Math.ceil(pause * 1.25f);
        int available = height - fixed - (int) Math.ceil(clock * 1.25f);
        return Math.max(1, Math.min(3, available / (int) Math.ceil(lesson * 1.25f)));
    }

    int rows() {
        // Narrow rows stack time, subject, break and room instead of using two lines.
        int rowHeight = width < 185 ? 58 : 30;
        return Math.max(1, (height - 72) / Math.round(rowHeight * Math.min(scale, 1.4f)));
    }

    int rowTitleLines(int visible, boolean showDetails) {
        int available = (height - 72) / Math.max(1, visible) - 2;
        if (showDetails) available -= (width < 185 ? 2 : 1) * (int) Math.ceil(size(9, 12) * 1.25f);
        return Math.max(1, Math.min(3, available / (int) Math.ceil(size(11, 14) * 1.25f)));
    }

    float size(int normal, int limit) {
        return Math.min(normal * scale, limit);
    }

    float timeSize(int normal, int limit) {
        return Math.min(size(normal, limit), Math.max(11f, (width - 20) / 5.95f));
    }
}
