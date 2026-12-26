package ru.zograr.belguschedule;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.os.Bundle;

public class ScheduleCompactWidgetProvider extends AppWidgetProvider {
    @Override public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager, int id, Bundle options) {
        ScheduleWidgetProvider.updateCompactWidgets(context, manager, new int[]{id});
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] appWidgetIds) {
        ScheduleWidgetProvider.updateCompactWidgets(context, manager, appWidgetIds);
        DailyUpdateReceiver.scheduleDailyUpdate(context);
    }

    @Override
    public void onEnabled(Context context) {
        DailyUpdateReceiver.scheduleDailyUpdate(context);
    }

    @Override
    public void onDisabled(Context context) {
        DailyUpdateReceiver.scheduleDailyUpdate(context);
    }
}
