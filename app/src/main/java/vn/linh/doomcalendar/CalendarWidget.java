package vn.linh.doomcalendar;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.RemoteViews;

public class CalendarWidget extends AppWidgetProvider {
    static final String PREV_MONTH = "vn.linh.doomcalendar.PREV_MONTH";
    static final String NEXT_MONTH = "vn.linh.doomcalendar.NEXT_MONTH";
    static final String RESET_TODAY = "vn.linh.doomcalendar.RESET_TODAY";
    static final String NEXT_THEME = "vn.linh.doomcalendar.NEXT_THEME";
    static final String EXTRA_THEME = "theme";

    @Override
    public void onReceive(Context c, Intent intent) {
        String action = intent == null ? null : intent.getAction();
        Context app = c.getApplicationContext();
        int widgetId = intent == null
            ? AppWidgetManager.INVALID_APPWIDGET_ID
            : intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);

        if (PREV_MONTH.equals(action) && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            CalendarStore.shiftMonthOffset(app, widgetId, -1);
            renderOne(app, AppWidgetManager.getInstance(app), widgetId);
        } else if (NEXT_MONTH.equals(action) && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            CalendarStore.shiftMonthOffset(app, widgetId, 1);
            renderOne(app, AppWidgetManager.getInstance(app), widgetId);
        } else if (RESET_TODAY.equals(action) && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            CalendarStore.resetMonthOffset(app, widgetId);
            renderOne(app, AppWidgetManager.getInstance(app), widgetId);
        } else if (NEXT_THEME.equals(action)) {
            if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                AppWidgetManager manager = AppWidgetManager.getInstance(app);
                int[] allIds = manager.getAppWidgetIds(new ComponentName(app, CalendarWidget.class));
                boolean syncGlobal = allIds == null || allIds.length <= 1;
                CalendarStore.cycleWidgetTheme(app, widgetId, syncGlobal);
                renderOne(app, manager, widgetId);
            } else {
                render(app);
            }
        } else if (Intent.ACTION_DATE_CHANGED.equals(action)
            || Intent.ACTION_TIME_CHANGED.equals(action)
            || Intent.ACTION_TIMEZONE_CHANGED.equals(action)
            || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
            render(app);
        } else {
            super.onReceive(c, intent);
        }
    }

    @Override
    public void onUpdate(Context c, AppWidgetManager manager, int[] ids) {
        render(c.getApplicationContext());
    }

    @Override
    public void onAppWidgetOptionsChanged(Context c, AppWidgetManager m, int id, Bundle options) {
        renderOne(c.getApplicationContext(), m, id);
    }

    @Override
    public void onDeleted(Context c, int[] appWidgetIds) {
        if (appWidgetIds != null) {
            for (int id : appWidgetIds) {
                CalendarStore.clearWidget(c, id);
            }
        }
        super.onDeleted(c, appWidgetIds);
    }

    static void syncSingleWidgetTheme(Context c, String theme) {
        try {
            AppWidgetManager manager = AppWidgetManager.getInstance(c);
            int[] ids = manager.getAppWidgetIds(new ComponentName(c, CalendarWidget.class));
            if (ids != null && ids.length == 1) {
                CalendarStore.setWidgetTheme(c, ids[0], theme);
            }
        } catch (Exception e) {
            Log.w("DoomCalendar", "syncSingleWidgetTheme failed", e);
        }
    }

    static void render(Context c) {
        try {
            AppWidgetManager manager = AppWidgetManager.getInstance(c);
            int[] ids = manager.getAppWidgetIds(new ComponentName(c, CalendarWidget.class));
            for (int id : ids) {
                renderOne(c, manager, id);
            }
        } catch (Exception e) {
            Log.w("DoomCalendar", "Widget render failed", e);
        }
    }

    private static void renderOne(Context c, AppWidgetManager manager, int id) {
        try {
            Bundle options = manager.getAppWidgetOptions(id);
            int width = Math.max(170, Math.min(800, options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 260)));
            int height = Math.max(170, Math.min(800, options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 260)));
            String theme = CalendarStore.getWidgetTheme(c, id);
            int monthOffset = CalendarStore.getMonthOffset(c, id);

            Bitmap bitmap = CalendarWidgetPainter.paint(c, width, height, theme, monthOffset);
            RemoteViews views = new RemoteViews(c.getPackageName(), R.layout.calendar_widget);
            views.setViewVisibility(R.id.placeholder, View.GONE);
            views.setImageViewBitmap(R.id.calendar_image, bitmap);
            views.setContentDescription(R.id.calendar_image, CalendarWidgetPainter.description(c));

            int piFlags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;

            Intent openIntent = new Intent(c, MainActivity.class)
                .putExtra(EXTRA_THEME, theme)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent openPi = PendingIntent.getActivity(c, id, openIntent, piFlags);
            views.setOnClickPendingIntent(R.id.calendar_image, openPi);
            views.setOnClickPendingIntent(R.id.tap_open_app, openPi);

            views.setOnClickPendingIntent(R.id.tap_prev_month,
                PendingIntent.getBroadcast(c, 30000 + id,
                    new Intent(c, CalendarWidget.class).setAction(PREV_MONTH)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id), piFlags));

            views.setOnClickPendingIntent(R.id.tap_reset_today,
                PendingIntent.getBroadcast(c, 40000 + id,
                    new Intent(c, CalendarWidget.class).setAction(RESET_TODAY)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id), piFlags));

            views.setOnClickPendingIntent(R.id.tap_next_month,
                PendingIntent.getBroadcast(c, 50000 + id,
                    new Intent(c, CalendarWidget.class).setAction(NEXT_MONTH)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id), piFlags));

            views.setOnClickPendingIntent(R.id.tap_next_theme,
                PendingIntent.getBroadcast(c, 10000 + id,
                    new Intent(c, CalendarWidget.class).setAction(NEXT_THEME)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id), piFlags));

            manager.updateAppWidget(id, views);
        } catch (Exception e) {
            Log.w("DoomCalendar", "Widget renderOne failed for id=" + id, e);
        }
    }
}
