package ru.zograr.belguschedule;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

import java.util.List;
import java.util.Locale;

/** Weekly arithmetic means. Missing values are omitted, never graphed as zero. */
@android.annotation.SuppressLint("ViewConstructor") // Created in code with points and the active palette only.
final class GradePlot extends View {
    private static final String[] LABELS = {"5", "4", "3", "2"};
    private static final Locale RU = new Locale("ru");
    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final ScheduleTheme colors;
    private final float density;
    private final List<GradesReport.Point> points;
    private int selected;

    GradePlot(Context context, ScheduleTheme colors, List<GradesReport.Point> points) {
        super(context);
        this.points = points;
        this.colors = colors;
        density = getResources().getDisplayMetrics().density;
        ink.setTextSize(12 * density);
        ink.setStrokeCap(Paint.Cap.ROUND);
        StringBuilder alt = new StringBuilder("Средний балл по неделям");
        for (GradesReport.Point p : points) {
            alt.append(". ").append(p.week).append(" — ").append(String.format(RU, "%.2f", p.mean));
        }
        setContentDescription(alt);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    }

    void select(int point) {
        selected = point;
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float left = 20 * density;
        float right = getWidth() - 9 * density;
        float top = 11 * density;
        float step = (getHeight() - top * 2) / 3;
        ink.setStyle(Paint.Style.FILL);
        ink.setStrokeWidth(density);
        for (int i = 0; i < 4; i++) {
            float y = top + step * i;
            ink.setColor(colors.border);
            canvas.drawLine(left, y, right, y, ink);
            ink.setColor(colors.muted);
            canvas.drawText(LABELS[i], 0, y + 4 * density, ink);
        }
        path.rewind();
        float dx = (right - left) / Math.max(1, points.size() - 1);
        float x0 = points.size() == 1 ? (right + left) / 2 : left;
        ink.setColor(colors.accentText);
        for (int i = 0; i < points.size(); i++) {
            float x = x0 + dx * i;
            float y = top + (float) (5 - points.get(i).mean) * step;
            if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
            canvas.drawCircle(x, y, density * (i == selected ? 5 : 2.6f), ink);
        }
        ink.setStyle(Paint.Style.STROKE);
        ink.setStrokeWidth(2 * density);
        canvas.drawPath(path, ink);
    }
}
