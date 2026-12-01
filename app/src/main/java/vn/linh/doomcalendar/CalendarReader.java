package vn.linh.doomcalendar;

import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CalendarContract;
import android.util.Log;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import org.json.JSONArray;
import org.json.JSONObject;

final class CalendarReader {
    static final class EventItem {
        final String title;
        final long beginMs;
        final long endMs;
        final boolean allDay;
        final int color;
        final String location;

        EventItem(String title, long beginMs, long endMs, boolean allDay, int color, String location) {
            this.title = title;
            this.beginMs = beginMs;
            this.endMs = endMs;
            this.allDay = allDay;
            this.color = color;
            this.location = location;
        }
    }

    private CalendarReader() {
    }

    static boolean hasPermission(Context c) {
        return c != null && c.checkSelfPermission("android.permission.READ_CALENDAR") == 0;
    }

    static List<EventItem> readUpcoming(Context c, int daysAhead, int maxItems) {
        List<EventItem> out = new ArrayList<>();
        if (!hasPermission(c)) {
            return out;
        }
        Calendar startCal = Calendar.getInstance();
        startCal.set(Calendar.HOUR_OF_DAY, 0);
        startCal.set(Calendar.MINUTE, 0);
        startCal.set(Calendar.SECOND, 0);
        startCal.set(Calendar.MILLISECOND, 0);
        long startOfToday = startCal.getTimeInMillis();
        long nowMs = System.currentTimeMillis();
        long endRange = startOfToday + daysAhead * 86_400_000L;

        Uri.Builder builder = CalendarContract.Instances.CONTENT_URI.buildUpon();
        ContentUris.appendId(builder, startOfToday - 86_400_000L);
        ContentUris.appendId(builder, endRange);

        String[] projection = {
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.DISPLAY_COLOR,
            CalendarContract.Instances.EVENT_LOCATION
        };

        try (Cursor cur = c.getContentResolver().query(
            builder.build(),
            projection,
            null,
            null,
            CalendarContract.Instances.BEGIN + " ASC"
        )) {
            if (cur == null) {
                return out;
            }
            TimeZone localTz = TimeZone.getDefault();
            while (cur.moveToNext()) {
                String title = cur.getString(0);
                if (title == null || title.trim().isEmpty()) {
                    title = "(Không có tiêu đề)";
                }
                long begin = cur.getLong(1);
                long end = cur.getLong(2);
                boolean allDay = cur.getInt(3) != 0;
                int color = cur.isNull(4) ? 0xFF6EE7B7 : (0xFF000000 | cur.getInt(4));
                String location = cur.getString(5);
                if (location == null) {
                    location = "";
                }

                if (allDay) {
                    // CalendarContract stores all-day timestamps in UTC midnight; convert to local midnight
                    long localBegin = begin - localTz.getOffset(begin);
                    long localEnd = end - localTz.getOffset(end);
                    if (localEnd <= startOfToday || localBegin >= endRange) {
                        continue;
                    }
                    out.add(new EventItem(title.trim(), localBegin, localEnd, true, color, location.trim()));
                } else {
                    if (end < nowMs || begin >= endRange) {
                        continue;
                    }
                    out.add(new EventItem(title.trim(), begin, end, false, color, location.trim()));
                }
            }
        } catch (Exception e) {
            Log.w("DoomCalendar", "Failed reading CalendarContract", e);
        }

        Collections.sort(out, Comparator.comparingLong(e -> e.beginMs));
        if (out.size() > maxItems) {
            return new ArrayList<>(out.subList(0, maxItems));
        }
        return out;
    }

    static String formatEventWhen(EventItem item, Calendar today) {
        Calendar ev = Calendar.getInstance();
        ev.setTimeInMillis(item.beginMs);
        boolean isToday = sameDay(ev, today);
        Calendar tomorrow = (Calendar) today.clone();
        tomorrow.add(Calendar.DAY_OF_YEAR, 1);
        boolean isTomorrow = sameDay(ev, tomorrow);

        String dayPrefix;
        if (isToday) {
            dayPrefix = item.allDay ? "Hôm nay" : "";
        } else if (isTomorrow) {
            dayPrefix = "Mai";
        } else {
            dayPrefix = String.format(Locale.US, "%d/%d", ev.get(Calendar.DAY_OF_MONTH), ev.get(Calendar.MONTH) + 1);
        }

        if (item.allDay) {
            return dayPrefix.isEmpty() ? "Cả ngày" : (dayPrefix + " · Cả ngày");
        }
        String hm = String.format(Locale.US, "%02d:%02d", ev.get(Calendar.HOUR_OF_DAY), ev.get(Calendar.MINUTE));
        return dayPrefix.isEmpty() ? hm : (dayPrefix + " " + hm);
    }

    static boolean sameDay(Calendar a, Calendar b) {
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR)
            && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR);
    }

    static JSONArray toJsonArray(List<EventItem> items) {
        JSONArray arr = new JSONArray();
        Calendar today = Calendar.getInstance();
        for (EventItem item : items) {
            try {
                Calendar c = Calendar.getInstance();
                c.setTimeInMillis(item.beginMs);
                String dateKey = String.format(Locale.US, "%04d-%02d-%02d",
                    c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH));
                arr.put(new JSONObject()
                    .put("title", item.title)
                    .put("beginMs", item.beginMs)
                    .put("endMs", item.endMs)
                    .put("allDay", item.allDay)
                    .put("color", String.format(Locale.US, "#%06X", 0xFFFFFF & item.color))
                    .put("location", item.location)
                    .put("dateKey", dateKey)
                    .put("whenLabel", formatEventWhen(item, today)));
            } catch (Exception ignored) {
            }
        }
        return arr;
    }

    static java.util.Map<Integer, Integer> readEventColorsForMonth(Context c, int year, int month) {
        java.util.Map<Integer, Integer> map = new java.util.HashMap<>();
        if (!hasPermission(c)) {
            return map;
        }
        Calendar start = Calendar.getInstance();
        start.set(year, month - 1, 1, 0, 0, 0);
        start.set(Calendar.MILLISECOND, 0);
        Calendar end = (Calendar) start.clone();
        end.add(Calendar.MONTH, 1);

        Uri.Builder builder = CalendarContract.Instances.CONTENT_URI.buildUpon();
        ContentUris.appendId(builder, start.getTimeInMillis() - 86_400_000L);
        ContentUris.appendId(builder, end.getTimeInMillis() + 86_400_000L);

        String[] projection = {
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.DISPLAY_COLOR
        };
        try (Cursor cur = c.getContentResolver().query(builder.build(), projection, null, null, null)) {
            if (cur == null) {
                return map;
            }
            TimeZone tz = TimeZone.getDefault();
            Calendar ev = Calendar.getInstance();
            while (cur.moveToNext()) {
                long begin = cur.getLong(0);
                boolean allDay = cur.getInt(1) != 0;
                int color = cur.isNull(2) ? 0xFF6EE7B7 : (0xFF000000 | cur.getInt(2));
                if (allDay) {
                    begin -= tz.getOffset(begin);
                }
                ev.setTimeInMillis(begin);
                if (ev.get(Calendar.YEAR) == year && (ev.get(Calendar.MONTH) + 1) == month) {
                    int day = ev.get(Calendar.DAY_OF_MONTH);
                    if (!map.containsKey(day)) {
                        map.put(day, color);
                    }
                }
            }
        } catch (Exception e) {
            Log.w("DoomCalendar", "readEventColorsForMonth failed", e);
        }
        return map;
    }
}
