package ru.zograr.belguschedule;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.os.Bundle;

public class ScheduleTodayWidgetProvider extends AppWidgetProvider {
    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] appWidgetIds) {
        ScheduleWidgetProvider.updateTodayWidgets(context, manager, appWidgetIds);
        DailyUpdateReceiver.scheduleDailyUpdate(context);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager, int id, Bundle options) {
        ScheduleWidgetProvider.updateTodayWidgets(context, manager, new int[]{id});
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
