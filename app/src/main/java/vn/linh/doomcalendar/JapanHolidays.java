package vn.linh.doomcalendar;

import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

/**
 * Official Japanese National Holidays (国民の祝日), including:
 * - Fixed & Happy Monday holidays
 * - Vernal & Autumnal Equinox astronomical calculation
 * - Substitute holidays (振替休日)
 * - Citizens' holidays (国民の休日)
 */
final class JapanHolidays {
    private static final Map<Integer, Map<Integer, String>> CACHE = new HashMap<>();

    private JapanHolidays() {
    }

    static boolean isHoliday(int year, int month, int day) {
        return getHolidayName(year, month, day) != null;
    }

    static String getHolidayName(int year, int month, int day) {
        Map<Integer, String> map = forYear(year);
        return map.get(month * 100 + day);
    }

    private static synchronized Map<Integer, String> forYear(int year) {
        Map<Integer, String> cached = CACHE.get(year);
        if (cached != null) {
            return cached;
        }
        Map<Integer, String> base = new HashMap<>();
        put(base, 1, 1, "元日 (Tết Dương lịch)");
        put(base, 1, nthWeekday(year, 1, Calendar.MONDAY, 2), "成人の日 (Lễ Thành nhân)");
        put(base, 2, 11, "建国記念の日 (Quốc khánh Nhật)");
        put(base, 2, 23, "天皇誕生日 (Sinh nhật Thiên hoàng)");
        put(base, 3, vernalEquinox(year), "春分の日 (Xuân phân)");
        put(base, 4, 29, "昭和の日 (Ngày Chiêu Hòa)");
        put(base, 5, 3, "憲法記念日 (Ngày Hiến pháp)");
        put(base, 5, 4, "みどりの日 (Ngày Cây xanh)");
        put(base, 5, 5, "こどもの日 (Ngày Thiếu nhi)");
        put(base, 7, nthWeekday(year, 7, Calendar.MONDAY, 3), "海の日 (Ngày của Biển)");
        put(base, 8, 11, "山の日 (Ngày của Núi)");
        put(base, 9, nthWeekday(year, 9, Calendar.MONDAY, 3), "敬老の日 (Ngày Kính lão)");
        put(base, 9, autumnalEquinox(year), "秋分の日 (Thu phân)");
        put(base, 10, nthWeekday(year, 10, Calendar.MONDAY, 2), "スポーツの日 (Ngày Thể thao)");
        put(base, 11, 3, "文化の日 (Ngày Văn hóa)");
        put(base, 11, 23, "勤労感謝の日 (Ngày Cảm tạ Lao động)");

        Map<Integer, String> full = new HashMap<>(base);

        // 1. Substitute holidays (振替休日): if a holiday falls on Sunday, next non-holiday weekday is a holiday
        Calendar cal = Calendar.getInstance();
        for (Map.Entry<Integer, String> entry : base.entrySet()) {
            int key = entry.getKey();
            int m = key / 100;
            int d = key % 100;
            cal.set(year, m - 1, d);
            if (cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) {
                Calendar sub = (Calendar) cal.clone();
                do {
                    sub.add(Calendar.DAY_OF_MONTH, 1);
                } while (full.containsKey((sub.get(Calendar.MONTH) + 1) * 100 + sub.get(Calendar.DAY_OF_MONTH)));
                if (sub.get(Calendar.YEAR) == year) {
                    put(full, sub.get(Calendar.MONTH) + 1, sub.get(Calendar.DAY_OF_MONTH), "振替休日 (Nghỉ bù)");
                }
            }
        }

        // 2. Citizens' holiday (国民の休日): a non-Sunday weekday sandwiched between two national holidays
        Calendar iter = Calendar.getInstance();
        iter.set(year, Calendar.JANUARY, 2);
        while (iter.get(Calendar.YEAR) == year) {
            int m = iter.get(Calendar.MONTH) + 1;
            int d = iter.get(Calendar.DAY_OF_MONTH);
            int key = m * 100 + d;
            if (!full.containsKey(key) && iter.get(Calendar.DAY_OF_WEEK) != Calendar.SUNDAY) {
                Calendar prev = (Calendar) iter.clone();
                prev.add(Calendar.DAY_OF_MONTH, -1);
                Calendar next = (Calendar) iter.clone();
                next.add(Calendar.DAY_OF_MONTH, 1);
                int prevKey = (prev.get(Calendar.MONTH) + 1) * 100 + prev.get(Calendar.DAY_OF_MONTH);
                int nextKey = (next.get(Calendar.MONTH) + 1) * 100 + next.get(Calendar.DAY_OF_MONTH);
                if (prev.get(Calendar.YEAR) == year && next.get(Calendar.YEAR) == year
                    && base.containsKey(prevKey) && base.containsKey(nextKey)) {
                    put(full, m, d, "国民の休日 (Ngày nghỉ Quốc dân)");
                }
            }
            iter.add(Calendar.DAY_OF_MONTH, 1);
        }

        CACHE.put(year, full);
        return full;
    }

    private static void put(Map<Integer, String> map, int month, int day, String name) {
        map.put(month * 100 + day, name);
    }

    private static int nthWeekday(int year, int month, int weekday, int n) {
        Calendar cal = Calendar.getInstance();
        cal.set(year, month - 1, 1);
        int dow = cal.get(Calendar.DAY_OF_WEEK);
        int offset = (weekday - dow + 7) % 7;
        return 1 + offset + (n - 1) * 7;
    }

    private static int vernalEquinox(int year) {
        return (int) Math.floor(20.8431d + 0.242194d * (year - 1980) - Math.floor((year - 1980) / 4.0d));
    }

    private static int autumnalEquinox(int year) {
        return (int) Math.floor(23.2488d + 0.242194d * (year - 1980) - Math.floor((year - 1980) / 4.0d));
    }
}
