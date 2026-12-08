package vn.linh.doomcalendar;

import android.content.Context;
import android.content.SharedPreferences;

final class CalendarStore {
    static final String[] THEMES = {
        "doomsday",
        "doom",
        "mcu",
        "mcu_ironman",
        "mcu_spiderman",
        "mcu_thor",
        "mcu_strange",
        "ios",
        "wallpaper",
        "midnight",
        "glass",
        "transparent",
        "liquid_glass"
    };

    private CalendarStore() {
    }

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("doom_calendar", Context.MODE_PRIVATE);
    }

    static String normalizeTheme(String theme) {
        if (theme != null) {
            for (String valid : THEMES) {
                if (valid.equals(theme)) {
                    return valid;
                }
            }
        }
        return "doomsday";
    }

    static String getTheme(Context c) {
        return normalizeTheme(prefs(c).getString("theme", "doomsday"));
    }

    static synchronized void setTheme(Context c, String theme) {
        prefs(c).edit().putString("theme", normalizeTheme(theme)).apply();
    }

    static String getWidgetTheme(Context c, int appWidgetId) {
        String custom = prefs(c).getString("widget_theme_" + appWidgetId, null);
        return custom == null ? getTheme(c) : normalizeTheme(custom);
    }

    static synchronized void setWidgetTheme(Context c, int appWidgetId, String theme) {
        prefs(c).edit().putString("widget_theme_" + appWidgetId, normalizeTheme(theme)).apply();
    }

    static int getMonthOffset(Context c, int appWidgetId) {
        return prefs(c).getInt("widget_month_off_" + appWidgetId, 0);
    }

    static synchronized void shiftMonthOffset(Context c, int appWidgetId, int delta) {
        int next = Math.max(-24, Math.min(24, getMonthOffset(c, appWidgetId) + delta));
        prefs(c).edit().putInt("widget_month_off_" + appWidgetId, next).apply();
    }

    static synchronized void resetMonthOffset(Context c, int appWidgetId) {
        prefs(c).edit().putInt("widget_month_off_" + appWidgetId, 0).apply();
    }

    static synchronized void clearWidget(Context c, int appWidgetId) {
        prefs(c).edit()
            .remove("widget_theme_" + appWidgetId)
            .remove("widget_month_off_" + appWidgetId)
            .apply();
    }

    static String nextTheme(String current) {
        String normalized = normalizeTheme(current);
        for (int i = 0; i < THEMES.length; i++) {
            if (THEMES[i].equals(normalized)) {
                return THEMES[(i + 1) % THEMES.length];
            }
        }
        return THEMES[0];
    }

    static synchronized String cycleWidgetTheme(Context c, int appWidgetId, boolean syncGlobal) {
        String next = nextTheme(getWidgetTheme(c, appWidgetId));
        setWidgetTheme(c, appWidgetId, next);
        if (syncGlobal) {
            setTheme(c, next);
        }
        return next;
    }
}
