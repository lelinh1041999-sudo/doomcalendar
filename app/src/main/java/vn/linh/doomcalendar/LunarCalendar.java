package vn.linh.doomcalendar;

import java.util.Calendar;

/**
 * Vietnamese Lunar Calendar (UTC+7) using Ho Ngoc Duc's astronomical algorithm.
 */
final class LunarCalendar {
    private static final double PI = Math.PI;
    private static final double TZ = 7.0d;

    static final class LunarDate {
        final int day;
        final int month;
        final int year;
        final boolean leap;

        LunarDate(int day, int month, int year, boolean leap) {
            this.day = day;
            this.month = month;
            this.year = year;
            this.leap = leap;
        }

        String shortLabel() {
            return day + "/" + month + (leap ? "N" : "") + " ÂL";
        }

        String fullLabel() {
            String d = day <= 10 ? ("Mùng " + day) : String.valueOf(day);
            return d + " Th" + month + (leap ? " (Nhuận)" : "") + " ÂL";
        }
    }

    private LunarCalendar() {
    }

    static String vietnameseWeekday(Calendar cal) {
        switch (cal.get(Calendar.DAY_OF_WEEK)) {
            case Calendar.SUNDAY:
                return "Chủ nhật";
            case Calendar.MONDAY:
                return "Thứ 2";
            case Calendar.TUESDAY:
                return "Thứ 3";
            case Calendar.WEDNESDAY:
                return "Thứ 4";
            case Calendar.THURSDAY:
                return "Thứ 5";
            case Calendar.FRIDAY:
                return "Thứ 6";
            case Calendar.SATURDAY:
                return "Thứ 7";
            default:
                return "";
        }
    }

    static LunarDate fromSolar(int dd, int mm, int yy) {
        int dayNumber = jdFromDate(dd, mm, yy);
        int k = (int) Math.floor((dayNumber - 2415021.076998695d) / 29.530588853d);
        int monthStart = getNewMoonDay(k + 1, TZ);
        if (monthStart > dayNumber) {
            monthStart = getNewMoonDay(k, TZ);
        }
        int a11 = getLunarMonth11(yy, TZ);
        int b11 = a11;
        int lunarYear;
        if (a11 >= monthStart) {
            lunarYear = yy;
            a11 = getLunarMonth11(yy - 1, TZ);
        } else {
            lunarYear = yy + 1;
            b11 = getLunarMonth11(yy + 1, TZ);
        }
        int lunarDay = dayNumber - monthStart + 1;
        int diff = (int) Math.floor((monthStart - a11) / 29.0d);
        boolean lunarLeap = false;
        int lunarMonth = diff + 11;
        if (b11 - a11 > 365) {
            int leapMonthDiff = getLeapMonthOffset(a11, TZ);
            if (diff >= leapMonthDiff) {
                lunarMonth = diff + 10;
                if (diff == leapMonthDiff) {
                    lunarLeap = true;
                }
            }
        }
        if (lunarMonth > 12) {
            lunarMonth -= 12;
        }
        if (lunarMonth >= 11 && diff < 4) {
            lunarYear -= 1;
        }
        return new LunarDate(lunarDay, lunarMonth, lunarYear, lunarLeap);
    }

    private static int jdFromDate(int dd, int mm, int yy) {
        int a = (14 - mm) / 12;
        int y = yy + 4800 - a;
        int m = mm + 12 * a - 3;
        int jd = dd + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045;
        if (jd < 2299161) {
            jd = dd + (153 * m + 2) / 5 + 365 * y + y / 4 - 32083;
        }
        return jd;
    }

    private static double newMoon(int k) {
        double T = k / 1236.85d;
        double T2 = T * T;
        double T3 = T2 * T;
        double dr = PI / 180.0d;
        double Jd1 = 2415020.75933d + 29.53058868d * k + 0.0001178d * T2 - 0.000000155d * T3;
        Jd1 += 0.00033d * Math.sin((166.56d + 132.87d * T - 0.009173d * T2) * dr);
        double M = 359.2242d + 29.10535608d * k - 0.0000333d * T2 - 0.00000347d * T3;
        double Mpr = 306.0253d + 385.81691806d * k + 0.0107306d * T2 + 0.00001236d * T3;
        double F = 21.2964d + 390.67050646d * k - 0.0016528d * T2 - 0.00000239d * T3;
        double C1 = (0.1734d - 0.000393d * T) * Math.sin(M * dr) + 0.0021d * Math.sin(2 * dr * M);
        C1 = C1 - 0.4068d * Math.sin(Mpr * dr) + 0.0161d * Math.sin(dr * 2 * Mpr);
        C1 -= 0.0004d * Math.sin(dr * 3 * Mpr);
        C1 = C1 + 0.0104d * Math.sin(dr * 2 * F) - 0.0051d * Math.sin(dr * (M + Mpr));
        C1 = C1 - 0.0074d * Math.sin(dr * (M - Mpr)) + 0.0004d * Math.sin(dr * (2 * F + M));
        C1 = C1 - 0.0004d * Math.sin(dr * (2 * F - M)) - 0.0006d * Math.sin(dr * (2 * F + Mpr));
        C1 = C1 + 0.0010d * Math.sin(dr * (2 * F - Mpr)) + 0.0005d * Math.sin(dr * (2 * Mpr + M));
        double deltaT;
        if (T < -11) {
            deltaT = 0.001d + 0.000839d * T + 0.0002261d * T2 - 0.00000845d * T3 - 0.000000081d * T * T3;
        } else {
            deltaT = -0.000278d + 0.000265d * T + 0.000262d * T2;
        }
        return Jd1 + C1 - deltaT;
    }

    private static double sunLongitude(double jdn) {
        double T = (jdn - 2451545.0d) / 36525.0d;
        double T2 = T * T;
        double dr = PI / 180.0d;
        double M = 357.52910d + 35999.05030d * T - 0.0001559d * T2 - 0.00000048d * T * T2;
        double L0 = 280.46645d + 36000.76983d * T + 0.0003032d * T2;
        double DL = (1.914600d - 0.004817d * T - 0.000014d * T2) * Math.sin(dr * M);
        DL += (0.019993d - 0.000101d * T) * Math.sin(dr * 2 * M) + 0.000290d * Math.sin(dr * 3 * M);
        double L = (L0 + DL) * dr;
        L = L - PI * 2 * Math.floor(L / (PI * 2));
        return L;
    }

    private static int getSunLongitude(int dayNumber, double timeZone) {
        return (int) Math.floor(sunLongitude(dayNumber - 0.5d - timeZone / 24.0d) / PI * 6.0d);
    }

    private static int getNewMoonDay(int k, double timeZone) {
        return (int) Math.floor(newMoon(k) + 0.5d + timeZone / 24.0d);
    }

    private static int getLunarMonth11(int yy, double timeZone) {
        int off = jdFromDate(31, 12, yy) - 2415021;
        int k = (int) Math.floor(off / 29.530588853d);
        int nm = getNewMoonDay(k, timeZone);
        int sunLong = getSunLongitude(nm, timeZone);
        if (sunLong >= 9) {
            nm = getNewMoonDay(k - 1, timeZone);
        }
        return nm;
    }

    private static int getLeapMonthOffset(int a11, double timeZone) {
        int k = (int) Math.floor((a11 - 2415021.076998695d) / 29.530588853d + 0.5d);
        int last;
        int i = 1;
        int arc = getSunLongitude(getNewMoonDay(k + i, timeZone), timeZone);
        do {
            last = arc;
            i++;
            arc = getSunLongitude(getNewMoonDay(k + i, timeZone), timeZone);
        } while (arc != last && i < 14);
        return i - 1;
    }
}
