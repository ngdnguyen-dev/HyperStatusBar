package com.hyperstatusbar;

import java.util.Calendar;

/**
 * Exact offline Vietnamese Lunar Calendar (UTC+7, Ho Ngoc Duc astronomical algorithm).
 * Zero allocations after daily cache; accurate from 1900 to 2100.
 */
public final class LunarCalendar {
    private static final double PI = Math.PI;
    private static final double TZ = 7.0;

    private static int cachedY = -1, cachedM = -1, cachedD = -1;
    private static int cachedLunarD = 1, cachedLunarM = 1;
    private static boolean cachedLeap = false;

    private LunarCalendar() {}

    public static String formatLunar(Calendar cal, String mode) {
        int dd = cal.get(Calendar.DAY_OF_MONTH);
        int mm = cal.get(Calendar.MONTH) + 1;
        int yy = cal.get(Calendar.YEAR);
        if (dd != cachedD || mm != cachedM || yy != cachedY) {
            int[] res = solarToLunar(dd, mm, yy);
            cachedD = dd;
            cachedM = mm;
            cachedY = yy;
            cachedLunarD = res[0];
            cachedLunarM = res[1];
            cachedLeap = res[2] == 1;
        }
        String dm = cachedLunarD + "/" + cachedLunarM + (cachedLeap ? "N" : "");
        if ("al".equals(mode)) return "(" + dm + " ÂL)";
        if ("full".equals(mode)) return dm + " ÂL";
        return "• " + dm;
    }

    /** Returns {lunarDay, lunarMonth, isLeap (0|1)}. */
    public static int[] solarToLunar(int dd, int mm, int yy) {
        int dayNumber = jdFromDate(dd, mm, yy);
        int k = (int) Math.floor((dayNumber - 2415021.076998695) / 29.530588853);
        int monthStart = getNewMoonDay(k + 1, TZ);
        if (monthStart > dayNumber) {
            monthStart = getNewMoonDay(k, TZ);
        }
        int a11 = getLunarMonth11(yy, TZ);
        int b11 = a11;
        if (a11 >= monthStart) {
            a11 = getLunarMonth11(yy - 1, TZ);
        } else {
            b11 = getLunarMonth11(yy + 1, TZ);
        }
        int lunarDay = dayNumber - monthStart + 1;
        int diff = (int) Math.floor((monthStart - a11) / 29.0);
        int lunarLeap = 0;
        int lunarMonth = diff + 11;
        if (b11 - a11 > 365) {
            int leapMonthDiff = getLeapMonthOffset(a11, TZ);
            if (diff >= leapMonthDiff) {
                lunarMonth = diff + 10;
                if (diff == leapMonthDiff) {
                    lunarLeap = 1;
                }
            }
        }
        if (lunarMonth > 12) lunarMonth -= 12;
        return new int[]{lunarDay, lunarMonth, lunarLeap};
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
        double T = k / 1236.85;
        double T2 = T * T;
        double T3 = T2 * T;
        double dr = PI / 180.0;
        double Jd1 = 2415020.75933 + 29.53058868 * k + 0.0001178 * T2 - 0.000000155 * T3;
        Jd1 += 0.00033 * Math.sin((166.56 + 132.87 * T - 0.009173 * T2) * dr);
        double M = 359.2242 + 29.10535608 * k - 0.0000333 * T2 - 0.00000347 * T3;
        double Mpr = 306.0253 + 385.81691806 * k + 0.0107306 * T2 + 0.00001236 * T3;
        double F = 21.2964 + 390.67050646 * k - 0.0016528 * T2 - 0.00000239 * T3;
        double C1 = (0.1734 - 0.000393 * T) * Math.sin(M * dr) + 0.0021 * Math.sin(2 * dr * M);
        C1 = C1 - 0.4068 * Math.sin(Mpr * dr) + 0.0161 * Math.sin(dr * 2 * Mpr);
        C1 -= 0.0004 * Math.sin(dr * 3 * Mpr);
        C1 = C1 + 0.0104 * Math.sin(dr * 2 * F) - 0.0051 * Math.sin(dr * (M + Mpr));
        C1 = C1 - 0.0074 * Math.sin(dr * (M - Mpr)) + 0.0004 * Math.sin(dr * (2 * F + M));
        C1 = C1 - 0.0004 * Math.sin(dr * (2 * F - M)) - 0.0006 * Math.sin(dr * (2 * F + Mpr));
        C1 = C1 + 0.0010 * Math.sin(dr * (2 * F - Mpr)) + 0.0005 * Math.sin(dr * (2 * Mpr + M));
        double deltat;
        if (T < -11) {
            deltat = 0.001 + 0.000839 * T + 0.0002261 * T2 - 0.00000845 * T3 - 0.000000081 * T * T3;
        } else {
            deltat = -0.000278 + 0.000265 * T + 0.000262 * T2;
        }
        return Jd1 + C1 - deltat;
    }

    private static double sunLongitude(double jdn) {
        double T = (jdn - 2451545.0) / 36525.0;
        double T2 = T * T;
        double dr = PI / 180.0;
        double M = 357.52910 + 35999.05030 * T - 0.0001559 * T2 - 0.00000048 * T * T2;
        double L0 = 280.46645 + 36000.76983 * T + 0.0003032 * T2;
        double DL = (1.914600 - 0.004817 * T - 0.000014 * T2) * Math.sin(dr * M);
        DL += (0.019993 - 0.000101 * T) * Math.sin(dr * 2 * M) + 0.000290 * Math.sin(dr * 3 * M);
        double L = (L0 + DL) * dr;
        L = L - PI * 2 * Math.floor(L / (PI * 2));
        return L;
    }

    private static int getSunLongitudeSector(int dayNumber, double tz) {
        return (int) Math.floor(sunLongitude(dayNumber - 0.5 - tz / 24.0) / PI * 6.0);
    }

    private static int getNewMoonDay(int k, double tz) {
        return (int) Math.floor(newMoon(k) + 0.5 + tz / 24.0);
    }

    private static int getLunarMonth11(int yy, double tz) {
        int off = jdFromDate(31, 12, yy) - 2415021;
        int k = (int) Math.floor(off / 29.530588853);
        int nm = getNewMoonDay(k, tz);
        int sunLong = getSunLongitudeSector(nm, tz);
        if (sunLong >= 9) {
            nm = getNewMoonDay(k - 1, tz);
        }
        return nm;
    }

    private static int getLeapMonthOffset(int a11, double tz) {
        int k = (int) Math.floor((a11 - 2415021.076998695) / 29.530588853 + 0.5);
        int last = 0;
        int i = 1;
        int arc = getSunLongitudeSector(getNewMoonDay(k + i, tz), tz);
        do {
            last = arc;
            i++;
            arc = getSunLongitudeSector(getNewMoonDay(k + i, tz), tz);
        } while (arc != last && i < 14);
        return i - 1;
    }
}
