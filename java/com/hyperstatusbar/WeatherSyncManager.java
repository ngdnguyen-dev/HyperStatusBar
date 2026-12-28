package com.hyperstatusbar;

import android.content.Context;
import android.database.ContentObserver;
import android.database.Cursor;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Handler;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * Automatic, zero-main-thread-blocking weather sync manager running on shared HyperSB-IO thread.
 * 3-tier accuracy strategy:
 *  1) HyperOS native WeatherProvider (content://weather/actualWeatherData*) — 0 network, exact match to Xiaomi Weather!
 *  2) Open-Meteo HTTPS API with exact coordinates (manual city -> HyperOS cached lat/lon -> LocationManager GPS/Network)
 *  3) IP geolocation fallback -> Open-Meteo
 * Pauses completely on Screen-Off / Immersive Fullscreen and publishes status to SystemUI's own cache dir for WebUI.
 */
public class WeatherSyncManager {
    private static final String TAG = "HyperStatusBar";

    public static class WeatherData {
        public boolean valid = false;
        public int tempC = 24;
        public float tempExactC = 24f;
        public String conditionType = "sun"; // sun, clear_night, partly_cloudy, clouds, rain_clouds, thunder, snow, fog
        public boolean isNight = false;
        public String city = "";
        public String conditionTextVi = "Quang đãng";
        public String iconEmoji = "☀️";
        public String sourceName = "Mặc định";
        public long updatedAtMs = 0L;

        public String formatTemp(String unit) {
            String u = unit != null ? unit : "°C";
            if ("°F".equals(u)) {
                int f = Math.round(tempExactC * 9f / 5f + 32f);
                return f + "°F";
            }
            return tempC + u;
        }
    }

    public interface Listener {
        void onWeatherUpdated(WeatherData data);
    }

    private final Context context;
    private final Handler mainHandler;
    private final Handler bgHandler;
    private final Listener listener;

    private Config cfg = new Config();
    private volatile WeatherData current = new WeatherData();
    private boolean running = false;
    private boolean paused = false;
    private boolean observerRegistered = false;
    private boolean loggedProviderCols = false;

    // Geocoding cache so manual city isn't re-queried every cycle
    private String cachedGeoQuery = "";
    private double cachedGeoLat = Double.NaN;
    private double cachedGeoLon = Double.NaN;
    private String cachedGeoName = "";
    private volatile double bootFallbackLat = Double.NaN;
    private volatile double bootFallbackLon = Double.NaN;
    private volatile boolean usedIpFallback = false;

    private ContentObserver weatherObserver;

    private final Runnable syncTask = new Runnable() {
        @Override
        public void run() {
            if (!running || paused) return;
            if (!shouldSync(cfg)) return;
            performSyncOffMainThread(false);
            scheduleNextSync();
        }
    };

    private final Runnable observerDebounceTask = new Runnable() {
        @Override
        public void run() {
            if (!running || paused || !shouldSync(cfg)) return;
            performSyncOffMainThread(true);
        }
    };

    public WeatherSyncManager(Context context, Handler mainHandler, Handler bgHandler, Listener listener) {
        this.context = context;
        this.mainHandler = mainHandler;
        this.bgHandler = bgHandler;
        this.listener = listener;
    }

    public WeatherData getCurrent() {
        return current;
    }

    public void setBootFallbackLocationJson(String locJson) {
        if (locJson == null || locJson.trim().isEmpty()) return;
        try {
            JSONObject obj = new JSONObject(locJson.trim());
            double lat = obj.optDouble("latitude", Double.NaN);
            double lon = obj.optDouble("longitude", Double.NaN);
            if (!Double.isNaN(lat) && !Double.isNaN(lon) && Math.abs(lat) > 0.001 && Math.abs(lon) > 0.001) {
                boolean changed = Double.isNaN(bootFallbackLat)
                    || Math.abs(bootFallbackLat - lat) > 0.01
                    || Math.abs(bootFallbackLon - lon) > 0.01;
                bootFallbackLat = lat;
                bootFallbackLon = lon;
                if (changed && running && !paused && shouldSync(cfg) && (!current.valid || usedIpFallback)) {
                    forceRefreshNow();
                }
            }
        } catch (Throwable ignored) {
        }
    }

    public static boolean shouldSync(Config c) {
        if (c == null || !c.enabled || !c.weatherAutoSync) return false;
        if (c.weatherShow || (c.weatherAnimEnabled && "auto".equals(c.weatherAnimStyle))) return true;
        if (c.islandIndependentConfig && c.threeRowConfig != null && c.threeRowConfig != c) {
            Config c3 = c.threeRowConfig;
            if (c3.weatherShow || (c3.weatherAnimEnabled && "auto".equals(c3.weatherAnimStyle))) return true;
        }
        if (c.landscapeIndependentConfig && c.landscapeConfig != null && c.landscapeConfig != c) {
            Config cl = c.landscapeConfig;
            if (cl.weatherShow || (cl.weatherAnimEnabled && "auto".equals(cl.weatherAnimStyle))) return true;
        }
        return false;
    }

    public void start() {
        if (running) return;
        running = true;
        paused = false;
        registerWeatherObserver();
        if (shouldSync(cfg)) {
            bgHandler.postDelayed(syncTask, 600L);
        }
    }

    public void stop() {
        running = false;
        paused = true;
        bgHandler.removeCallbacks(syncTask);
        bgHandler.removeCallbacks(observerDebounceTask);
        unregisterWeatherObserver();
    }

    public void pauseForScreenOff() {
        paused = true;
        bgHandler.removeCallbacks(syncTask);
        bgHandler.removeCallbacks(observerDebounceTask);
    }

    public void resumeForScreenOn() {
        if (!running) return;
        paused = false;
        bgHandler.removeCallbacks(syncTask);
        if (!shouldSync(cfg)) return;

        long intervalMs = Math.max(10, cfg.weatherSyncIntervalMin) * 60_000L;
        long ageMs = System.currentTimeMillis() - current.updatedAtMs;
        if (!current.valid || ageMs >= intervalMs) {
            // Staggered 650ms past wake frames -> 0ms unlock jank
            bgHandler.postDelayed(syncTask, 650L);
        } else {
            long rem = Math.max(5_000L, intervalMs - ageMs);
            bgHandler.postDelayed(syncTask, rem);
        }
    }

    public void applyConfig(Config newCfg) {
        Config prev = this.cfg;
        this.cfg = newCfg;
        boolean needNow = shouldSync(newCfg);
        boolean sourceChanged = prev == null
            || !safeStr(prev.weatherSource).equals(safeStr(newCfg.weatherSource))
            || !safeStr(prev.weatherCity).equals(safeStr(newCfg.weatherCity))
            || prev.weatherAutoSync != newCfg.weatherAutoSync
            || Math.abs(prev.weatherLat - newCfg.weatherLat) > 0.01
            || Math.abs(prev.weatherLon - newCfg.weatherLon) > 0.01;

        if (!needNow) {
            bgHandler.removeCallbacks(syncTask);
            return;
        }
        if (running && !paused) {
            if (!current.valid || sourceChanged) {
                bgHandler.removeCallbacks(syncTask);
                bgHandler.postDelayed(syncTask, 150L);
            } else {
                scheduleNextSync();
            }
        }
    }

    public void forceRefreshNow() {
        if (!running) return;
        bgHandler.removeCallbacks(syncTask);
        bgHandler.post(() -> {
            performSyncOffMainThread(true);
            if (!paused && shouldSync(cfg)) scheduleNextSync();
        });
    }

    private void scheduleNextSync() {
        bgHandler.removeCallbacks(syncTask);
        if (!running || paused || !shouldSync(cfg)) return;
        long intervalMs = Math.max(10, cfg.weatherSyncIntervalMin) * 60_000L;
        bgHandler.postDelayed(syncTask, intervalMs);
    }

    private void registerWeatherObserver() {
        if (observerRegistered) return;
        try {
            weatherObserver = new ContentObserver(bgHandler) {
                @Override
                public void onChange(boolean selfChange) {
                    if (!running || paused) return;
                    bgHandler.removeCallbacks(observerDebounceTask);
                    bgHandler.postDelayed(observerDebounceTask, 2500L);
                }
            };
            context.getContentResolver().registerContentObserver(
                Uri.parse("content://weather/actualWeatherData"), true, weatherObserver
            );
            observerRegistered = true;
        } catch (Throwable ignored) {
        }
    }

    private void unregisterWeatherObserver() {
        if (!observerRegistered || weatherObserver == null) return;
        try {
            context.getContentResolver().unregisterContentObserver(weatherObserver);
        } catch (Throwable ignored) {
        }
        observerRegistered = false;
    }

    private void performSyncOffMainThread(boolean force) {
        final Config c = this.cfg;
        String src = safeStr(c.weatherSource);
        if (src.isEmpty()) src = "auto";

        WeatherData fetched = null;
        boolean hasManualCity = c.weatherCity != null && !c.weatherCity.trim().isEmpty();

        // If user entered a custom city name, use Open-Meteo geocoding directly
        if (hasManualCity && !"miui".equals(src)) {
            fetched = fetchFromOpenMeteo(c, true);
        } else if ("miui".equals(src)) {
            fetched = fetchFromHyperOsProvider();
        } else if ("online".equals(src)) {
            fetched = fetchFromOpenMeteo(c, false);
        } else {
            // "auto": Prefer HyperOS native WeatherProvider (0 network, exact match to MIUI/HyperOS widget),
            // then seamlessly fall back to Open-Meteo (with HyperOS coords / GPS / IP)!
            fetched = fetchFromHyperOsProvider();
            if (fetched == null || !fetched.valid) {
                fetched = fetchFromOpenMeteo(c, false);
            }
        }

        if (fetched != null && fetched.valid) {
            if ("HyperOS".equals(fetched.sourceName)) usedIpFallback = false;
            fetched.updatedAtMs = System.currentTimeMillis();
            this.current = fetched;
            writeCacheForWebUi(fetched);
            final WeatherData out = fetched;
            Log.i(TAG, "Weather synced [" + out.sourceName + "]: " + out.city + " "
                + out.tempC + "°C " + out.conditionType + " night=" + out.isNight + " (" + out.conditionTextVi + ")");
            mainHandler.post(() -> {
                if (listener != null) listener.onWeatherUpdated(out);
            });
        } else if (force) {
            Log.w(TAG, "Weather sync returned no data (src=" + src + ")");
        }
    }

    // ==================== TIER 1: HYPEROS XIAOMI WEATHER PROVIDER ====================
    private WeatherData fetchFromHyperOsProvider() {
        final String[] uris = {
            "content://weather/actualWeatherData/2/0",
            "content://weather/actualWeatherData/1/0",
            "content://weather/actualWeatherData/2/1",
            "content://weather/actualWeatherData",
            "content://weather/weather",
            "content://weatherinfo/actualWeatherData/2/0",
            "content://weatherinfo/weather"
        };
        final String[] defaultProj = {"city_name", "temperature", "weather_type", "description", "sunrise", "sunset"};
        for (String uriStr : uris) {
            for (int pass = 0; pass < 2; pass++) {
                Cursor cursor = null;
                try {
                    cursor = context.getContentResolver().query(
                        Uri.parse(uriStr), pass == 0 ? null : defaultProj, null, null, null
                    );
                    if (cursor != null && cursor.moveToFirst()) {
                        if (!loggedProviderCols) {
                            loggedProviderCols = true;
                            StringBuilder cols = new StringBuilder();
                            for (int i = 0; i < cursor.getColumnCount(); i++) {
                                if (i > 0) cols.append(',');
                                cols.append(cursor.getColumnName(i));
                            }
                            Log.i(TAG, "HyperOS WeatherProvider [" + uriStr + "] cols=" + cols);
                        }
                        WeatherData parsed = parseHyperOsCursor(cursor);
                        if (parsed != null && parsed.valid) {
                            return parsed;
                        }
                    }
                } catch (Throwable ignored) {
                } finally {
                    if (cursor != null) {
                        try { cursor.close(); } catch (Throwable ignored) {}
                    }
                }
            }
        }
        return null;
    }

    private WeatherData parseHyperOsCursor(Cursor cur) {
        String tempRaw = getColStr(cur, "temperature", "tmp", "temp", "current_temp");
        if (tempRaw == null || tempRaw.isEmpty()) return null;

        float tempVal;
        try {
            String cleaned = tempRaw.replaceAll("[^0-9.\\-]", "");
            if (cleaned.isEmpty()) return null;
            tempVal = Float.parseFloat(cleaned);
        } catch (Throwable t) {
            return null;
        }

        // Convert Fahrenheit if provider unit says F
        String unitRaw = getColStr(cur, "temperature_unit", "temp_unit");
        if (unitRaw != null && (unitRaw.equalsIgnoreCase("F") || unitRaw.contains("F") || "2".equals(unitRaw))) {
            tempVal = (tempVal - 32f) * 5f / 9f;
        }
        if (tempVal < -60f || tempVal > 65f) return null;

        int weatherType = getColInt(cur, -1, "weather_type", "weatherType", "type", "icon");
        String city = getColStr(cur, "city_name", "city", "location", "name");
        String desc = getColStr(cur, "description", "weather_desc", "desc", "weathernamesfrom");
        String sunrise = getColStr(cur, "sunrise", "sunrise_time");
        String sunset = getColStr(cur, "sunset", "sunset_time");
        boolean isNight = computeIsNight(sunrise, sunset);

        WeatherData wd = new WeatherData();
        wd.valid = true;
        wd.tempExactC = tempVal;
        wd.tempC = Math.round(tempVal);
        wd.city = city != null ? city.trim() : "";
        wd.isNight = isNight;
        wd.sourceName = "HyperOS";
        mapMiuiCondition(weatherType, desc, isNight, wd);
        return wd;
    }

    private String getColStr(Cursor cur, String... names) {
        for (String n : names) {
            int idx = cur.getColumnIndex(n);
            if (idx >= 0) {
                try {
                    String s = cur.getString(idx);
                    if (s != null && !s.trim().isEmpty()) return s.trim();
                } catch (Throwable ignored) {}
            }
        }
        return null;
    }

    private int getColInt(Cursor cur, int def, String... names) {
        for (String n : names) {
            int idx = cur.getColumnIndex(n);
            if (idx >= 0) {
                try {
                    return cur.getInt(idx);
                } catch (Throwable ignored) {
                    try {
                        String s = cur.getString(idx);
                        if (s != null) return Integer.parseInt(s.trim());
                    } catch (Throwable ignored2) {}
                }
            }
        }
        return def;
    }

    private boolean computeIsNight(String sunriseStr, String sunsetStr) {
        Calendar now = Calendar.getInstance();
        int nowMin = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        int srMin = parseTimeOfDayMinutes(sunriseStr);
        int ssMin = parseTimeOfDayMinutes(sunsetStr);
        if (srMin >= 0 && ssMin > srMin) {
            return nowMin < srMin || nowMin >= ssMin;
        }
        // Fallback: Vietnam / tropical standard daylight 05:45..18:00
        return nowMin < 345 || nowMin >= 1080;
    }

    private int parseTimeOfDayMinutes(String s) {
        if (s == null || s.trim().isEmpty()) return -1;
        s = s.trim();
        try {
            if (s.contains(":")) {
                String[] parts = s.split(":");
                int h = Integer.parseInt(parts[0].replaceAll("[^0-9]", ""));
                int m = parts.length > 1 ? Integer.parseInt(parts[1].replaceAll("[^0-9]", "")) : 0;
                if (h >= 0 && h < 24 && m >= 0 && m < 60) return h * 60 + m;
            } else {
                long num = Long.parseLong(s);
                if (num > 1_000_000_000L) {
                    long ms = num > 100_000_000_000L ? num : num * 1000L;
                    Calendar c = Calendar.getInstance();
                    c.setTimeInMillis(ms);
                    return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE);
                }
            }
        } catch (Throwable ignored) {
        }
        return -1;
    }

    private void mapMiuiCondition(int wt, String desc, boolean isNight, WeatherData out) {
        // Standard MIUI / HyperOS weather_type table
        if (wt == 0) {
            applyCondition(out, isNight ? "clear_night" : "sun", isNight, isNight ? "Đêm quang" : "Quang đãng");
            return;
        } else if (wt == 1) {
            applyCondition(out, "partly_cloudy", isNight, "Ít mây");
            return;
        } else if (wt == 2) {
            applyCondition(out, "clouds", isNight, "Nhiều mây");
            return;
        } else if (wt == 3 || (wt >= 18 && wt <= 21) || wt == 23 || wt == 24) {
            applyCondition(out, "fog", isNight, (wt == 3) ? "Sương mù" : "Mù sương");
            return;
        } else if (wt == 4 || wt == 7 || wt == 22) {
            applyCondition(out, "thunder", isNight, "Giông sét");
            return;
        } else if ((wt >= 5 && wt <= 11) || wt == 25) {
            applyCondition(out, "rain_clouds", isNight, (wt == 11) ? "Mưa nhẹ" : "Có mưa");
            return;
        } else if (wt >= 12 && wt <= 17) {
            applyCondition(out, "snow", isNight, "Tuyết rơi");
            return;
        }

        // Secondary fallback via localized description text
        String d = desc != null ? desc.toLowerCase(Locale.ROOT) : "";
        if (d.contains("sét") || d.contains("giông") || d.contains("dông") || d.contains("thunder") || d.contains("storm")) {
            applyCondition(out, "thunder", isNight, "Giông sét");
        } else if (d.contains("tuyết") || d.contains("snow") || d.contains("sleet")) {
            applyCondition(out, "snow", isNight, "Tuyết rơi");
        } else if (d.contains("mưa") || d.contains("rain") || d.contains("drizzle") || d.contains("shower")) {
            applyCondition(out, "rain_clouds", isNight, "Có mưa");
        } else if (d.contains("sương") || d.contains("mù") || d.contains("fog") || d.contains("mist") || d.contains("haze")) {
            applyCondition(out, "fog", isNight, "Sương mù");
        } else if (d.contains("u ám") || d.contains("nhiều mây") || d.contains("overcast")) {
            applyCondition(out, "clouds", isNight, "Nhiều mây");
        } else if (d.contains("mây") || d.contains("cloud")) {
            applyCondition(out, "partly_cloudy", isNight, "Ít mây");
        } else {
            applyCondition(out, isNight ? "clear_night" : "sun", isNight, isNight ? "Đêm quang" : "Quang đãng");
        }
    }

    // ==================== TIER 2 & 3: OPEN-METEO HTTPS API ====================
    private WeatherData fetchFromOpenMeteo(Config c, boolean manualCity) {
        double lat = Double.NaN;
        double lon = Double.NaN;
        String resolvedCity = "";

        if (manualCity && c.weatherCity != null && !c.weatherCity.trim().isEmpty()) {
            String query = c.weatherCity.trim();
            if (query.equalsIgnoreCase(cachedGeoQuery) && !Double.isNaN(cachedGeoLat) && !Double.isNaN(cachedGeoLon)) {
                lat = cachedGeoLat;
                lon = cachedGeoLon;
                resolvedCity = cachedGeoName;
            } else {
                try {
                    String enc = URLEncoder.encode(query, "UTF-8");
                    String geoResp = httpGet("https://geocoding-api.open-meteo.com/v1/search?name=" + enc + "&count=1&language=vi&format=json");
                    if (geoResp != null) {
                        JSONObject root = new JSONObject(geoResp);
                        JSONArray arr = root.optJSONArray("results");
                        if (arr != null && arr.length() > 0) {
                            JSONObject r0 = arr.getJSONObject(0);
                            lat = r0.optDouble("latitude", Double.NaN);
                            lon = r0.optDouble("longitude", Double.NaN);
                            resolvedCity = r0.optString("name", query);
                            if (!Double.isNaN(lat) && !Double.isNaN(lon)) {
                                cachedGeoQuery = query;
                                cachedGeoLat = lat;
                                cachedGeoLon = lon;
                                cachedGeoName = resolvedCity;
                            }
                        }
                    }
                } catch (Throwable t) {
                    Log.w(TAG, "Geocoding failed: " + t.getMessage());
                }
            }
        }

        // Next: precise coordinates synced from HyperOS Weather / WebUI config / boot broadcast
        if (Double.isNaN(lat) || Double.isNaN(lon)) {
            if (Math.abs(c.weatherLat) > 0.001 && Math.abs(c.weatherLon) > 0.001) {
                lat = c.weatherLat;
                lon = c.weatherLon;
                resolvedCity = (c.weatherCachedCity != null && !c.weatherCachedCity.isEmpty()) ? c.weatherCachedCity : "Vị trí hiện tại";
            } else if (!Double.isNaN(bootFallbackLat) && !Double.isNaN(bootFallbackLon)) {
                lat = bootFallbackLat;
                lon = bootFallbackLon;
                resolvedCity = "Vị trí hiện tại";
            }
        }

        // Next: Android LocationManager last known location (GPS / Network / Fused)
        if (Double.isNaN(lat) || Double.isNaN(lon)) {
            Location loc = getBestLastKnownLocation();
            if (loc != null) {
                lat = loc.getLatitude();
                lon = loc.getLongitude();
                resolvedCity = "GPS";
            }
        }

        // Final fallback: IP geolocation
        boolean fromIp = false;
        if (Double.isNaN(lat) || Double.isNaN(lon)) {
            double[] ipCoords = fetchIpCoordinates();
            if (ipCoords != null) {
                lat = ipCoords[0];
                lon = ipCoords[1];
                resolvedCity = lastIpCity;
                fromIp = true;
            }
        }
        usedIpFallback = fromIp;

        if (Double.isNaN(lat) || Double.isNaN(lon)) return null;

        try {
            String url = String.format(Locale.US,
                "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,weather_code,is_day&timezone=auto",
                lat, lon);
            String body = httpGet(url);
            if (body == null || body.isEmpty()) return null;

            JSONObject root = new JSONObject(body);
            JSONObject cur = root.optJSONObject("current");
            if (cur == null) return null;

            double temp = cur.optDouble("temperature_2m", Double.NaN);
            if (Double.isNaN(temp)) return null;
            int wmo = cur.optInt("weather_code", 0);
            int isDayInt = cur.optInt("is_day", -1);
            boolean isNight = (isDayInt == 0) || (isDayInt < 0 && computeIsNight(null, null));

            WeatherData wd = new WeatherData();
            wd.valid = true;
            wd.tempExactC = (float) temp;
            wd.tempC = Math.round((float) temp);
            wd.city = resolvedCity;
            wd.isNight = isNight;
            wd.sourceName = "Open-Meteo";
            mapWmoCondition(wmo, isNight, wd);
            return wd;
        } catch (Throwable t) {
            Log.w(TAG, "Open-Meteo fetch failed: " + t.getMessage());
            return null;
        }
    }

    private void mapWmoCondition(int wmo, boolean isNight, WeatherData out) {
        if (wmo == 0) {
            applyCondition(out, isNight ? "clear_night" : "sun", isNight, isNight ? "Đêm quang" : "Trời nắng");
        } else if (wmo == 1 || wmo == 2) {
            applyCondition(out, "partly_cloudy", isNight, wmo == 1 ? "Quang ít mây" : "Có mây");
        } else if (wmo == 3) {
            applyCondition(out, "clouds", isNight, "Nhiều mây");
        } else if (wmo == 45 || wmo == 48) {
            applyCondition(out, "fog", isNight, "Sương mù");
        } else if (wmo == 51 || wmo == 53 || wmo == 55 || wmo == 56 || wmo == 57) {
            applyCondition(out, "rain_clouds", isNight, "Mưa phùn");
        } else if ((wmo >= 61 && wmo <= 67) || (wmo >= 80 && wmo <= 82)) {
            applyCondition(out, "rain_clouds", isNight, (wmo == 65 || wmo == 82) ? "Mưa lớn" : "Mưa rào");
        } else if ((wmo >= 71 && wmo <= 77) || wmo == 85 || wmo == 86) {
            applyCondition(out, "snow", isNight, "Tuyết rơi");
        } else if (wmo >= 95) {
            applyCondition(out, "thunder", isNight, "Giông sét");
        } else {
            applyCondition(out, isNight ? "clear_night" : "sun", isNight, isNight ? "Đêm quang" : "Quang đãng");
        }
    }

    private void applyCondition(WeatherData out, String type, boolean isNight, String labelVi) {
        out.conditionType = type;
        out.conditionTextVi = labelVi;
        switch (type) {
            case "sun": out.iconEmoji = "☀️"; break;
            case "clear_night": out.iconEmoji = "🌙"; break;
            case "partly_cloudy": out.iconEmoji = isNight ? "☁️" : "⛅"; break;
            case "clouds": out.iconEmoji = "☁️"; break;
            case "rain_clouds": out.iconEmoji = "🌧️"; break;
            case "thunder": out.iconEmoji = "⛈️"; break;
            case "snow": out.iconEmoji = "❄️"; break;
            case "fog": out.iconEmoji = "🌫️"; break;
            default: out.iconEmoji = isNight ? "🌙" : "☀️"; break;
        }
    }

    private Location getBestLastKnownLocation() {
        try {
            LocationManager lm = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
            if (lm == null) return null;
            Location best = null;
            List<String> providers = lm.getProviders(true);
            if (providers == null) return null;
            for (String p : providers) {
                try {
                    Location l = lm.getLastKnownLocation(p);
                    if (l != null && (best == null || l.getTime() > best.getTime())) {
                        best = l;
                    }
                } catch (SecurityException ignored) {}
            }
            return best;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private String lastIpCity = "";

    private double[] fetchIpCoordinates() {
        try {
            String resp = httpGet("http://ip-api.com/json/?fields=status,city,lat,lon");
            if (resp != null && resp.contains("success")) {
                JSONObject o = new JSONObject(resp);
                double lat = o.optDouble("lat", Double.NaN);
                double lon = o.optDouble("lon", Double.NaN);
                if (!Double.isNaN(lat) && !Double.isNaN(lon)) {
                    lastIpCity = o.optString("city", "");
                    return new double[]{lat, lon};
                }
            }
        } catch (Throwable ignored) {}

        try {
            String resp = httpGet("https://ipinfo.io/json");
            if (resp != null && resp.contains("loc")) {
                JSONObject o = new JSONObject(resp);
                String loc = o.optString("loc", "");
                String[] parts = loc.split(",");
                if (parts.length == 2) {
                    lastIpCity = o.optString("city", "");
                    return new double[]{Double.parseDouble(parts[0].trim()), Double.parseDouble(parts[1].trim())};
                }
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private String httpGet(String urlStr) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(6000);
            conn.setReadTimeout(6000);
            conn.setRequestProperty("User-Agent", "HyperStatusBar/2.7");
            int code = conn.getResponseCode();
            if (code != 200) return null;
            StringBuilder sb = new StringBuilder();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
            }
            return sb.toString();
        } catch (Throwable ignored) {
            return null;
        } finally {
            if (conn != null) {
                try { conn.disconnect(); } catch (Throwable ignored) {}
            }
        }
    }

    /** Writes synced weather JSON into SystemUI's own sandbox cache dir (100% SELinux-safe) for WebUI status card. */
    private void writeCacheForWebUi(WeatherData wd) {
        try {
            JSONObject obj = new JSONObject();
            obj.put("valid", wd.valid);
            obj.put("tempC", wd.tempC);
            obj.put("tempExactC", Math.round(wd.tempExactC * 10f) / 10f);
            obj.put("conditionType", wd.conditionType);
            obj.put("isNight", wd.isNight);
            obj.put("city", wd.city);
            obj.put("conditionTextVi", wd.conditionTextVi);
            obj.put("iconEmoji", wd.iconEmoji);
            obj.put("sourceName", wd.sourceName);
            obj.put("updatedAtMs", wd.updatedAtMs);

            File f = new File(context.getCacheDir(), "hyperstatusbar_weather.json");
            try (FileOutputStream fos = new FileOutputStream(f)) {
                fos.write(obj.toString().getBytes(StandardCharsets.UTF_8));
            }
        } catch (Throwable ignored) {
        }
    }

    private static String safeStr(String s) {
        return s != null ? s : "";
    }
}
