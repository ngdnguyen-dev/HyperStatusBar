package com.hyperstatusbar;

import android.content.Context;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.hardware.display.DisplayManager;
import android.net.TrafficStats;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.HandlerThread;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.util.TypedValue;
import android.view.Display;
import android.view.Gravity;
import android.view.View;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * Battery-optimized status bar widgets:
 * - Zero wakeups on Screen-Off (pauseForScreenOff / staggered zero-jank resumeForScreenOn)
 * - Exact minute-boundary sleep for Clock when seconds & blinking colon are OFF (60x fewer wakeups!)
 * - Cached CPU thermal_zone File + dedicated low-priority background HandlerThread for ALL sysfs I/O (0ms main-thread I/O!)
 */
public class StatusBarWidgets {
    private final Context context;
    private final Handler mainHandler;
    private final Handler bgHandler;
    private Config cfg = new Config();
    private int tintColor = 0xFFFFFFFF;
    private volatile boolean isCharging = false;
    private volatile int cachedBatteryTempTenths = 0;
    private volatile int cachedVoltageMv = 0;
    private Runnable onVisualUpdate;

    public final RollingClockView clockView;
    public final TextView dateView;
    public final TextView netSpeedView;
    public final TextView weatherView;
    public final TextView tempInfoView;
    public final TextView powerInfoView;
    public final TextView sysInfoView;
    public final GradientTextView customTextView;

    private boolean colonVisible = true;
    private String lastClockText = "";
    private String lastNetSig = "";
    private String lastTempSig = "";
    private String lastPowerSig = "";
    private String lastSysSig = "";
    private String lastWeatherText = "";
    private WeatherSyncManager.WeatherData liveWeather;
    private boolean threeRowCompact = false;
    private TelemetrySnapshot lastTelemetrySnap;
    private volatile long lastRxBytes = -1;
    private volatile long lastTxBytes = -1;
    private volatile long lastNetTimeMs = 0;
    private volatile long lastRxRate = 0;
    private volatile long lastTxRate = 0;
    private boolean running = false;
    private boolean paused = false;

    // Reusable Date/Calendar & cached SimpleDateFormat instances (zero per-second GC!)
    private final Date reusableDate = new Date();
    private final Calendar reusableCal = Calendar.getInstance();
    private final float[] tmpHsv = new float[3];
    private SimpleDateFormat cachedClockFmt;
    private String cachedClockPat = "";
    private Locale cachedClockLocale;
    private SimpleDateFormat cachedDateFmt;
    private String cachedDatePat = "";
    private Locale cachedDateLocale;

    // Cached CPU thermal_zone file (discovered once, avoids scanning /sys/class/thermal repeatedly!)
    private File cachedCpuTempFile = null;
    private boolean cpuZoneSearched = false;

    private final Runnable clockTick = new Runnable() {
        @Override
        public void run() {
            if (!running || paused) return;
            updateClockAndDate(true);
            scheduleNextClockTick();
        }
    };

    private final Runnable netBgTick = new Runnable() {
        @Override
        public void run() {
            if (!running || paused) return;
            Config c = cfg;
            if ("none".equals(c.netspeedStyle) || "default".equals(c.netspeedStyle)) return;
            long rx = TrafficStats.getTotalRxBytes();
            long tx = TrafficStats.getTotalTxBytes();
            long now = System.currentTimeMillis();
            if (rx == TrafficStats.UNSUPPORTED || tx == TrafficStats.UNSUPPORTED) {
                mainHandler.post(() -> {
                    if (!lastNetSig.isEmpty()) {
                        lastNetSig = "";
                        netSpeedView.setText("");
                    }
                });
            } else {
                long rxRate = 0, txRate = 0;
                if (lastRxBytes >= 0 && lastNetTimeMs > 0 && now > lastNetTimeMs) {
                    long dtMs = now - lastNetTimeMs;
                    rxRate = Math.max(0, (rx - lastRxBytes) * 1000L / dtMs);
                    txRate = Math.max(0, (tx - lastTxBytes) * 1000L / dtMs);
                }
                lastRxBytes = rx;
                lastTxBytes = tx;
                lastNetTimeMs = now;
                lastRxRate = rxRate;
                lastTxRate = txRate;
                final long fRx = rxRate, fTx = txRate;
                mainHandler.post(() -> {
                    if (!running || paused) return;
                    renderNetSpeed(fRx, fTx);
                });
            }
            if (running && !paused && !"none".equals(cfg.netspeedStyle) && !"default".equals(cfg.netspeedStyle)) {
                bgHandler.postDelayed(this, Math.max(500, cfg.netspeedIntervalMs));
            }
        }
    };

    private final Runnable telemetryBgTick = new Runnable() {
        @Override
        public void run() {
            if (!running || paused) return;
            if (!cfg.tempInfoShow && !cfg.powerInfoShow && !cfg.sysInfoShow) return;
            final TelemetrySnapshot snap = readTelemetryOffMainThread();
            mainHandler.post(() -> {
                if (!running || paused) return;
                applyTelemetrySnapshot(snap);
            });
            bgHandler.postDelayed(this, 2500L);
        }
    };

    private static class TelemetrySnapshot {
        float batTemp;
        float cpuTemp;
        int rawSignedMa;
        float voltageV;
        float powerNowW;
        long ramTotalKb;
        long ramAvailKb;
        int refreshHz;
    }

    /** TextView with optional silky 2-color horizontal LinearGradient shader. */
    public static class GradientTextView extends TextView {
        private boolean gradEnabled = false;
        private int gradC1 = 0xFF00E676;
        private int gradC2 = 0xFF29B6F6;
        private int lastGradW = -1;

        public GradientTextView(Context ctx) {
            super(ctx);
            setIncludeFontPadding(false);
            setGravity(Gravity.CENTER_VERTICAL);
            setSingleLine(true);
        }

        public void setGradientStyle(boolean enabled, int c1, int c2) {
            boolean changed = (this.gradEnabled != enabled) || (this.gradC1 != c1) || (this.gradC2 != c2);
            this.gradEnabled = enabled;
            this.gradC1 = c1;
            this.gradC2 = c2;
            if (changed) {
                lastGradW = -1;
                updateShader(getWidth());
                invalidate();
            }
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            updateShader(w);
        }

        @Override
        protected void onTextChanged(CharSequence text, int start, int lengthBefore, int lengthAfter) {
            super.onTextChanged(text, start, lengthBefore, lengthAfter);
            lastGradW = -1;
            updateShader(getWidth());
        }

        private void updateShader(int w) {
            if (!gradEnabled) {
                if (getPaint().getShader() != null) getPaint().setShader(null);
                return;
            }
            float span = w > 0 ? w : Math.max(1f, getPaint().measureText(getText() != null ? getText().toString() : "A"));
            int wi = Math.round(span);
            if (wi == lastGradW && getPaint().getShader() != null) return;
            lastGradW = wi;
            getPaint().setShader(new LinearGradient(0f, 0f, span, 0f, gradC1, gradC2, Shader.TileMode.CLAMP));
        }
    }

    public StatusBarWidgets(Context ctx, Handler handler, Handler sharedBgHandler) {
        this.context = ctx;
        this.mainHandler = handler;
        if (sharedBgHandler != null) {
            this.bgHandler = sharedBgHandler;
        } else {
            HandlerThread ht = new HandlerThread("HyperSB-IO", android.os.Process.THREAD_PRIORITY_BACKGROUND);
            ht.start();
            this.bgHandler = new Handler(ht.getLooper());
        }

        clockView = new RollingClockView(ctx);
        dateView = makeTextView(ctx);
        netSpeedView = makeTextView(ctx);
        weatherView = makeTextView(ctx);
        tempInfoView = makeTextView(ctx);
        powerInfoView = makeTextView(ctx);
        sysInfoView = makeTextView(ctx);
        customTextView = new GradientTextView(ctx);

        netSpeedView.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        tempInfoView.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        powerInfoView.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        sysInfoView.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);

        netSpeedView.setFontFeatureSettings("tnum");
        tempInfoView.setFontFeatureSettings("tnum");
        powerInfoView.setFontFeatureSettings("tnum");
        sysInfoView.setFontFeatureSettings("tnum");
    }

    public void setOnVisualUpdate(Runnable cb) {
        this.onVisualUpdate = cb;
    }

    private void notifyUpdated() {
        if (onVisualUpdate != null) onVisualUpdate.run();
    }

    private TextView makeTextView(Context ctx) {
        TextView tv = new TextView(ctx);
        tv.setIncludeFontPadding(false);
        tv.setGravity(Gravity.CENTER_VERTICAL);
        tv.setSingleLine(true);
        return tv;
    }

    private Typeface resolveTypeface(String font) {
        if (font == null) return Typeface.DEFAULT;
        switch (font) {
            case "bold": return Typeface.DEFAULT_BOLD;
            case "condensed": return Typeface.create("sans-serif-condensed", Typeface.BOLD);
            case "mono": return Typeface.MONOSPACE;
            case "serif": return Typeface.SERIF;
            case "thin": return Typeface.create("sans-serif-light", Typeface.NORMAL);
            default: return Typeface.DEFAULT;
        }
    }

    public void start() {
        if (running) return;
        running = true;
        paused = false;
        mainHandler.post(clockTick);
        bgHandler.post(netBgTick);
        bgHandler.post(telemetryBgTick);
    }

    public void stop() {
        running = false;
        paused = true;
        mainHandler.removeCallbacks(clockTick);
        bgHandler.removeCallbacks(netBgTick);
        bgHandler.removeCallbacks(telemetryBgTick);
    }

    /** Freezes all periodic wakeups when display turns OFF -> 0% standby battery drain. */
    public void pauseForScreenOff() {
        paused = true;
        mainHandler.removeCallbacks(clockTick);
        bgHandler.removeCallbacks(netBgTick);
        bgHandler.removeCallbacks(telemetryBgTick);
    }

    /** Zero-lag staggered resume on Screen-ON: updates clock immediately, delays IO/netspeed ~180ms past wake animation. */
    public void resumeForScreenOn() {
        if (!running) return;
        paused = false;
        mainHandler.removeCallbacks(clockTick);
        bgHandler.removeCallbacks(netBgTick);
        bgHandler.removeCallbacks(telemetryBgTick);

        // Reset netspeed baseline so first tick doesn't spike after sleep
        lastRxBytes = -1;
        lastNetTimeMs = 0;

        // Instant clock & date refresh (<0.1ms)
        updateClockAndDate(false);
        scheduleNextClockTick();

        // Staggered resume past unlock frame so 0 frames drop
        if (!"none".equals(cfg.netspeedStyle) && !"default".equals(cfg.netspeedStyle)) {
            bgHandler.postDelayed(netBgTick, 180L);
        }
        if (cfg.tempInfoShow || cfg.powerInfoShow || cfg.sysInfoShow) {
            bgHandler.postDelayed(telemetryBgTick, 220L);
        }
    }

    private void scheduleNextClockTick() {
        mainHandler.removeCallbacks(clockTick);
        if (!running || paused) return;
        if (cfg.clockShowSeconds || cfg.clockBlinkingColon) {
            long now = System.currentTimeMillis();
            long nextSecDelay = Math.max(200L, 1000L - (now % 1000L) + 20L);
            mainHandler.postDelayed(clockTick, nextSecDelay);
        } else {
            // Sleep right until the exact :00 boundary of the next minute (60x fewer wakeups!)
            long now = System.currentTimeMillis();
            long nextMinDelay = Math.max(500L, 60000L - (now % 60000L) + 40L);
            mainHandler.postDelayed(clockTick, nextMinDelay);
        }
    }

    public void setBatteryTelemetry(boolean charging, int tempTenths, int voltageMv) {
        this.isCharging = charging;
        if (tempTenths > 0) this.cachedBatteryTempTenths = tempTenths;
        if (voltageMv > 0) this.cachedVoltageMv = voltageMv;
    }

    public void setTintColor(int color) {
        if (this.tintColor == color) return;
        this.tintColor = color;
        applyColors();
        applyShadowToAll();
        if (!paused) {
            lastNetSig = "";
            lastTempSig = "";
            lastPowerSig = "";
            lastSysSig = "";
            renderNetSpeed(lastRxRate, lastTxRate);
            if (lastTelemetrySnap != null) {
                applyTelemetrySnapshot(lastTelemetrySnap);
            } else if (cfg.tempInfoShow || cfg.powerInfoShow || cfg.sysInfoShow) {
                bgHandler.post(() -> {
                    TelemetrySnapshot snap = readTelemetryOffMainThread();
                    mainHandler.post(() -> applyTelemetrySnapshot(snap));
                });
            }
        }
    }

    public void setThreeRowCompact(boolean compact) {
        if (this.threeRowCompact == compact) return;
        this.threeRowCompact = compact;
        applyCompactLineModes();
        lastNetSig = "";
        lastTempSig = "";
        lastPowerSig = "";
        lastSysSig = "";
        renderNetSpeed(lastRxRate, lastTxRate);
        if (lastTelemetrySnap != null) {
            applyTelemetrySnapshot(lastTelemetrySnap);
        }
    }

    private void applyCompactLineModes() {
        boolean showNet = !"none".equals(cfg.netspeedStyle) && !"default".equals(cfg.netspeedStyle);
        netSpeedView.setVisibility(showNet ? View.VISIBLE : View.GONE);
        boolean netTwoLines = "two_lines".equals(cfg.netspeedStyle) && !threeRowCompact;
        boolean netOneUpDown = "one_line_updown".equals(cfg.netspeedStyle);
        netSpeedView.setSingleLine(!netTwoLines);
        netSpeedView.setMaxLines(netTwoLines ? 2 : 1);
        float lineMult = 0.72f + (cfg.netspeedVerticalHeight / 100f) * 0.34f;
        netSpeedView.setLineSpacing(0f, lineMult);
        float effNetSize = threeRowCompact
            ? Math.min(cfg.netspeedSize, 8.5f)
            : ((netTwoLines && cfg.dualRowEnabled) ? Math.min(cfg.netspeedSize, 8.8f) : cfg.netspeedSize);
        netSpeedView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, effNetSize);
        int minNetW;
        if (netOneUpDown) {
            minNetW = threeRowCompact ? dpInt(34f) : dpInt(44f);
        } else if (netTwoLines) {
            minNetW = dpInt(32f);
        } else {
            minNetW = threeRowCompact ? dpInt(20f) : dpInt(26f);
        }
        netSpeedView.setMinWidth(minNetW);

        boolean tempTwoRows = cfg.tempInfoTwoRows && !threeRowCompact;
        tempInfoView.setSingleLine(!tempTwoRows);
        tempInfoView.setMaxLines(tempTwoRows ? 2 : 1);
        tempInfoView.setLineSpacing(0f, cfg.tempInfoLineSpacing / 100f);
        float effTempSz = threeRowCompact
            ? Math.min(cfg.tempInfoSize, 8.5f)
            : ((tempTwoRows && cfg.dualRowEnabled) ? Math.min(cfg.tempInfoSize, 9.0f) : cfg.tempInfoSize);
        tempInfoView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, effTempSz);

        boolean powTwoRows = cfg.powerInfoTwoRows && !threeRowCompact;
        powerInfoView.setSingleLine(!powTwoRows);
        powerInfoView.setMaxLines(powTwoRows ? 2 : 1);
        powerInfoView.setLineSpacing(0f, cfg.powerInfoLineSpacing / 100f);
        float effPowSz = threeRowCompact
            ? Math.min(cfg.powerInfoSize, 8.5f)
            : ((powTwoRows && cfg.dualRowEnabled) ? Math.min(cfg.powerInfoSize, 9.0f) : cfg.powerInfoSize);
        powerInfoView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, effPowSz);
        powerInfoView.setMinWidth(threeRowCompact ? dpInt(20f) : (powTwoRows ? dpInt(26f) : dpInt(42f)));

        boolean sysTwoRows = cfg.sysInfoTwoRows && !threeRowCompact;
        sysInfoView.setSingleLine(!sysTwoRows);
        sysInfoView.setMaxLines(sysTwoRows ? 2 : 1);
        sysInfoView.setLineSpacing(0f, cfg.sysInfoLineSpacing / 100f);
        float effSysSz = threeRowCompact
            ? Math.min(cfg.sysInfoSize, 8.5f)
            : ((sysTwoRows && cfg.dualRowEnabled) ? Math.min(cfg.sysInfoSize, 9.0f) : cfg.sysInfoSize);
        sysInfoView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, effSysSz);
    }

    public void applyConfig(Config c) {
        this.cfg = c;

        clockView.setVisibility(c.clockShow ? View.VISIBLE : View.GONE);
        clockView.setTranslationY(dp(c.clockOffsetY * 0.5f));
        clockView.setStyle(c.clockSize, resolveTypeface(c.clockFont), adjustContrast(c.clockColor), c.clockDigitsAnim);

        dateView.setVisibility(c.dateShow ? View.VISIBLE : View.GONE);
        dateView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, c.dateSize);
        dateView.setTypeface(resolveTypeface(c.dateFont));
        dateView.setTranslationY(dp(c.dateOffsetY * 0.5f));

        boolean showNet = !"none".equals(c.netspeedStyle) && !"default".equals(c.netspeedStyle);
        netSpeedView.setTypeface(resolveTypeface(c.netspeedFont));
        netSpeedView.setTranslationY(dp(c.netspeedOffsetY * 0.5f));

        weatherView.setVisibility(c.weatherShow ? View.VISIBLE : View.GONE);
        weatherView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, c.weatherSize);
        weatherView.setTypeface(resolveTypeface(c.weatherFont));
        weatherView.setTranslationY(dp(c.weatherOffsetY * 0.5f));
        lastWeatherText = "";
        updateWeatherDisplay();

        tempInfoView.setVisibility(c.tempInfoShow ? View.VISIBLE : View.GONE);
        tempInfoView.setTypeface(c.tempInfoBold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        tempInfoView.setTranslationY(dp(c.tempInfoOffsetY * 0.5f));

        powerInfoView.setVisibility(c.powerInfoShow ? View.VISIBLE : View.GONE);
        powerInfoView.setTypeface(c.powerInfoBold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        powerInfoView.setTranslationY(dp(c.powerInfoOffsetY * 0.5f));

        sysInfoView.setVisibility(c.sysInfoShow ? View.VISIBLE : View.GONE);
        sysInfoView.setTypeface(c.sysInfoBold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        sysInfoView.setTranslationY(dp(c.sysInfoOffsetY * 0.5f));

        String cTxt = c.customTextValue != null ? c.customTextValue : "";
        boolean showCustom = c.customTextShow && !cTxt.trim().isEmpty();
        customTextView.setVisibility(showCustom ? View.VISIBLE : View.GONE);
        customTextView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, c.customTextSize);
        customTextView.setTypeface(resolveTypeface(c.customTextFont));
        customTextView.setTranslationY(dp(c.customTextOffsetY * 0.5f));
        if (!cTxt.contentEquals(customTextView.getText())) {
            customTextView.setText(cTxt);
        }

        applyCompactLineModes();
        applyColors();
        applyShadowToAll();
        lastNetSig = "";
        lastTempSig = "";
        lastPowerSig = "";
        lastSysSig = "";
        updateClockAndDate(false);
        if (showNet) {
            renderNetSpeed(lastRxRate, lastTxRate);
        }
        if (lastTelemetrySnap != null) {
            applyTelemetrySnapshot(lastTelemetrySnap);
        }
        if (running && !paused) {
            scheduleNextClockTick();
            bgHandler.removeCallbacks(netBgTick);
            if (showNet) bgHandler.postDelayed(netBgTick, Math.max(500, cfg.netspeedIntervalMs));
            bgHandler.removeCallbacks(telemetryBgTick);
            if (c.tempInfoShow || c.powerInfoShow || c.sysInfoShow) bgHandler.post(telemetryBgTick);
        }
    }

    /** Darkens overly-bright custom colors when placed over light app backgrounds (if smartContrast is enabled). */
    private int adjustContrast(int color) {
        if (color == 0) return tintColor;
        if (!cfg.styleSmartContrast) return color;
        boolean lightBg = Color.luminance(tintColor) < 0.45f;
        if (lightBg && Color.luminance(color) > 0.48f) {
            int alpha = Color.alpha(color);
            Color.colorToHSV(color, tmpHsv);
            tmpHsv[1] = Math.min(1f, tmpHsv[1] * 1.18f);
            tmpHsv[2] = Math.min(0.55f, tmpHsv[2] * 0.58f);
            return Color.HSVToColor(alpha, tmpHsv);
        }
        return color;
    }

    private void applyShadowToAll() {
        if (cfg.styleTextShadow) {
            float rad = dp(1.8f);
            float dy = dp(0.7f);
            int alpha = Math.max(30, Math.min(230, Math.round(cfg.styleShadowStrength * 2.2f)));
            boolean lightBg = Color.luminance(tintColor) < 0.45f;
            int shCol = lightBg ? Color.argb(alpha / 2, 255, 255, 255) : Color.argb(alpha, 0, 0, 0);
            clockView.setShadowCompat(rad, dy, shCol);
            dateView.setShadowLayer(rad, 0f, dy, shCol);
            netSpeedView.setShadowLayer(rad, 0f, dy, shCol);
            weatherView.setShadowLayer(rad, 0f, dy, shCol);
            tempInfoView.setShadowLayer(rad, 0f, dy, shCol);
            powerInfoView.setShadowLayer(rad, 0f, dy, shCol);
            sysInfoView.setShadowLayer(rad, 0f, dy, shCol);
            customTextView.setShadowLayer(rad, 0f, dy, shCol);
        } else {
            clockView.setShadowCompat(0f, 0f, 0);
            dateView.setShadowLayer(0f, 0f, 0f, 0);
            netSpeedView.setShadowLayer(0f, 0f, 0f, 0);
            weatherView.setShadowLayer(0f, 0f, 0f, 0);
            tempInfoView.setShadowLayer(0f, 0f, 0f, 0);
            powerInfoView.setShadowLayer(0f, 0f, 0f, 0);
            sysInfoView.setShadowLayer(0f, 0f, 0f, 0);
            customTextView.setShadowLayer(0f, 0f, 0f, 0);
        }
    }

    private void applyColors() {
        int clk1 = adjustContrast(cfg.clockColor);
        int clk2 = adjustContrast(cfg.clockColor2 != 0 ? cfg.clockColor2 : clk1);
        clockView.setGradientStyle(cfg.clockGradient, clk1, clk2, cfg.clockGradientAngle);
        dateView.setTextColor(adjustContrast(cfg.dateColor));
        netSpeedView.setTextColor(adjustContrast(cfg.netspeedColor));
        weatherView.setTextColor(adjustContrast(cfg.weatherColor));
        tempInfoView.setTextColor(adjustContrast(cfg.tempInfoColor));
        powerInfoView.setTextColor(adjustContrast(cfg.powerInfoColor));
        sysInfoView.setTextColor(adjustContrast(cfg.sysInfoColor));
        int ct1 = adjustContrast(cfg.customTextColor);
        int ct2 = adjustContrast(cfg.customTextColor2 != 0 ? cfg.customTextColor2 : ct1);
        customTextView.setTextColor(ct1);
        customTextView.setGradientStyle(cfg.customTextGradient, ct1, ct2);
    }

    public void triggerClockDemoAnim() {
        clockView.playDemoRoll();
        notifyUpdated();
    }

    public void setLiveWeather(WeatherSyncManager.WeatherData wd) {
        this.liveWeather = wd;
        if (updateWeatherDisplay()) {
            notifyUpdated();
        }
    }

    private boolean updateWeatherDisplay() {
        String display;
        if (cfg.weatherAutoSync && liveWeather != null && liveWeather.valid) {
            String customIc = (cfg.weatherIcon != null) ? cfg.weatherIcon.trim() : "";
            String ic = !customIc.isEmpty() ? customIc : (cfg.weatherShowIcon ? liveWeather.iconEmoji : "");
            String temp = liveWeather.formatTemp(cfg.weatherUnit);
            String cond = (cfg.weatherShowCondition && liveWeather.conditionTextVi != null && !liveWeather.conditionTextVi.isEmpty())
                ? (" " + liveWeather.conditionTextVi) : "";
            display = (ic.isEmpty() ? "" : (ic + " ")) + temp + cond;
        } else {
            String wt = (cfg.weatherText == null || cfg.weatherText.isEmpty()) ? "24°C" : cfg.weatherText;
            String wi = (cfg.weatherIcon == null || cfg.weatherIcon.isEmpty()) ? "" : (cfg.weatherIcon + " ");
            display = wi + wt;
        }
        if (!display.equals(lastWeatherText)) {
            lastWeatherText = display;
            weatherView.setText(display);
            return true;
        }
        return false;
    }

    private void updateClockAndDate(boolean animate) {
        reusableDate.setTime(System.currentTimeMillis());
        Locale curLocale = Locale.getDefault();
        boolean changed = false;
        if (cfg.clockShow) {
            String hourPat = cfg.clock24h ? (cfg.clockLeadingZero ? "HH" : "H") : (cfg.clockLeadingZero ? "hh" : "h");
            String sep = (cfg.clockBlinkingColon && !colonVisible) ? " " : ":";
            colonVisible = !colonVisible;
            String pat = hourPat + "'" + sep + "'mm" + (cfg.clockShowSeconds ? "'" + sep + "'ss" : "");
            String text;
            try {
                if (cachedClockFmt == null || !pat.equals(cachedClockPat) || !curLocale.equals(cachedClockLocale)) {
                    cachedClockFmt = new SimpleDateFormat(pat, curLocale);
                    cachedClockPat = pat;
                    cachedClockLocale = curLocale;
                }
                text = cachedClockFmt.format(reusableDate);
            } catch (Throwable ignored) {
                text = new SimpleDateFormat("HH:mm", curLocale).format(reusableDate);
            }
            if (!text.equals(lastClockText)) {
                lastClockText = text;
                clockView.setTimeText(text, animate);
                changed = true;
            }
        }

        if (cfg.dateShow) {
            String fmt = (cfg.dateCustomFormatEnabled && cfg.dateFormat != null && !cfg.dateFormat.trim().isEmpty())
                ? cfg.dateFormat : "EEE d MMM";
            String dStr;
            try {
                if (cachedDateFmt == null || !fmt.equals(cachedDatePat) || !curLocale.equals(cachedDateLocale)) {
                    cachedDateFmt = new SimpleDateFormat(fmt, curLocale);
                    cachedDatePat = fmt;
                    cachedDateLocale = curLocale;
                }
                dStr = cachedDateFmt.format(reusableDate);
            } catch (Throwable ignored) {
                dStr = new SimpleDateFormat("dd/MM", curLocale).format(reusableDate);
            }
            if (cfg.dateShowLunar) {
                reusableCal.setTimeInMillis(reusableDate.getTime());
                String lunar = LunarCalendar.formatLunar(reusableCal, cfg.dateLunarFormat);
                dStr = dStr + " " + lunar;
            }
            if (!dStr.contentEquals(dateView.getText())) {
                dateView.setText(dStr);
                changed = true;
            }
        }
        if (changed) notifyUpdated();
    }

    private void renderNetSpeed(long rxRate, long txRate) {
        if ("none".equals(cfg.netspeedStyle) || "default".equals(cfg.netspeedStyle)) return;
        long threshBytes = Math.max(512L, cfg.netspeedHideThresholdKb * 1024L);
        if (cfg.netspeedHideZero && rxRate < threshBytes && txRate < threshBytes) {
            if (netSpeedView.getVisibility() != View.GONE) {
                netSpeedView.setVisibility(View.GONE);
                lastNetSig = "GONE";
                notifyUpdated();
            }
            return;
        }
        if (netSpeedView.getVisibility() != View.VISIBLE) {
            netSpeedView.setVisibility(View.VISIBLE);
        }

        int baseNetCol = adjustContrast(cfg.netspeedColor);
        int upCol = cfg.netspeedUpColor != 0 ? adjustContrast(cfg.netspeedUpColor) : baseNetCol;
        int downCol = cfg.netspeedDownColor != 0 ? adjustContrast(cfg.netspeedDownColor) : baseNetCol;
        String upArr = cfg.netspeedShowArrows ? "▲" : "";
        String dnArr = cfg.netspeedShowArrows ? "▼" : "";

        if ("two_lines".equals(cfg.netspeedStyle) && !threeRowCompact) {
            String upStr = formatCompact(txRate) + upArr;
            String downStr = formatCompact(rxRate) + dnArr;
            String sig = "2L|" + upStr + '|' + downStr + '|' + upCol + '|' + downCol;
            if (sig.equals(lastNetSig)) return; // Unchanged -> zero layout/draw!
            lastNetSig = sig;
            if (upCol == downCol) {
                netSpeedView.setTextColor(upCol);
                netSpeedView.setText(upStr + "\n" + downStr);
            } else {
                SpannableStringBuilder ssb = new SpannableStringBuilder();
                appendColored(ssb, upStr, upCol);
                ssb.append('\n');
                appendColored(ssb, downStr, downCol);
                netSpeedView.setText(ssb);
            }
        } else if ("one_line_updown".equals(cfg.netspeedStyle)) {
            String upStr = formatCompact(txRate) + upArr;
            String downStr = formatCompact(rxRate) + dnArr;
            String sig = "1UD|" + upStr + '|' + downStr + '|' + upCol + '|' + downCol;
            if (sig.equals(lastNetSig)) return;
            lastNetSig = sig;
            if (upCol == downCol) {
                netSpeedView.setTextColor(upCol);
                netSpeedView.setText(upStr + " " + downStr);
            } else {
                SpannableStringBuilder ssb = new SpannableStringBuilder();
                appendColored(ssb, upStr, upCol);
                ssb.append(' ');
                appendColored(ssb, downStr, downCol);
                netSpeedView.setText(ssb);
            }
        } else if (threeRowCompact && "two_lines".equals(cfg.netspeedStyle)) {
            boolean isDown = rxRate >= txRate;
            String oneStr = formatCompact(isDown ? rxRate : txRate) + (isDown ? dnArr : upArr);
            int col = isDown ? downCol : upCol;
            String sig = "3R|" + oneStr + '|' + col;
            if (sig.equals(lastNetSig)) return;
            lastNetSig = sig;
            netSpeedView.setTextColor(col);
            netSpeedView.setText(oneStr);
        } else {
            // one_line: gộp tổng (rx + tx), hiện mũi tên theo chiều lớn hơn nếu showArrows=true
            boolean isDown = rxRate >= txRate;
            String oneStr = formatCompact(rxRate + txRate) + (isDown ? dnArr : upArr);
            String sig = "1T|" + oneStr + '|' + baseNetCol;
            if (sig.equals(lastNetSig)) return;
            lastNetSig = sig;
            netSpeedView.setTextColor(baseNetCol);
            netSpeedView.setText(oneStr);
        }
        notifyUpdated();
    }

    private String formatCompact(long bps) {
        String uStyle = cfg.netspeedUnitStyle != null ? cfg.netspeedUnitStyle : "short";
        String mUnit = "bytes_sec".equals(uStyle) ? "MB/s" : ("per_sec".equals(uStyle) ? "M/s" : "M");
        String kUnit = "bytes_sec".equals(uStyle) ? "KB/s" : ("per_sec".equals(uStyle) ? "K/s" : "K");
        if (bps >= 1024 * 1024) {
            return String.format(Locale.US, "%.2f", bps / (1024f * 1024f)) + mUnit;
        } else if (bps >= 1024 * 10) {
            return String.format(Locale.US, "%.1f", bps / 1024f) + kUnit;
        } else {
            return String.format(Locale.US, "%.2f", bps / 1024f) + kUnit;
        }
    }

    private TelemetrySnapshot readTelemetryOffMainThread() {
        TelemetrySnapshot snap = new TelemetrySnapshot();
        snap.batTemp = cachedBatteryTempTenths > 0 ? (cachedBatteryTempTenths / 10f) : 0f;
        snap.voltageV = cachedVoltageMv > 0 ? (cachedVoltageMv / 1000f) : 0f;

        try {
            File f = new File("/sys/class/power_supply/battery/uevent");
            if (f.canRead()) {
                try (BufferedReader br = new BufferedReader(new FileReader(f))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        if (line.startsWith("POWER_SUPPLY_TEMP=")) {
                            snap.batTemp = Integer.parseInt(line.substring(18).trim()) / 10f;
                        } else if (line.startsWith("POWER_SUPPLY_CURRENT_NOW=")) {
                            int raw = Integer.parseInt(line.substring(25).trim());
                            snap.rawSignedMa = Math.abs(raw) > 20000 ? raw / 1000 : raw;
                        } else if (line.startsWith("POWER_SUPPLY_VOLTAGE_NOW=")) {
                            int raw = Integer.parseInt(line.substring(25).trim());
                            snap.voltageV = raw > 100000 ? raw / 1000000f : raw / 1000f;
                        } else if (line.startsWith("POWER_SUPPLY_POWER_NOW=")) {
                            long raw = Long.parseLong(line.substring(23).trim());
                            if (Math.abs(raw) > 10000) snap.powerNowW = Math.abs(raw) / 1000000f;
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }

        if (snap.rawSignedMa == 0) {
            try {
                BatteryManager bm = (BatteryManager) context.getSystemService(Context.BATTERY_SERVICE);
                if (bm != null) {
                    int rawUa = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW);
                    if (rawUa != Integer.MIN_VALUE && rawUa != 0) {
                        snap.rawSignedMa = Math.abs(rawUa) > 20000 ? rawUa / 1000 : rawUa;
                    }
                }
            } catch (Throwable ignored) {
            }
        }

        if (cfg.tempInfoShow && cfg.tempInfoCpu) {
            snap.cpuTemp = readCpuTempCached();
        }
        if (cfg.sysInfoShow && cfg.sysInfoRam) {
            readMemInfo(snap);
        }
        if (cfg.sysInfoShow && cfg.sysInfoHz) {
            try {
                DisplayManager dm = (DisplayManager) context.getSystemService(Context.DISPLAY_SERVICE);
                Display d = dm != null ? dm.getDisplay(Display.DEFAULT_DISPLAY) : null;
                if (d != null) snap.refreshHz = Math.round(d.getRefreshRate());
            } catch (Throwable ignored) {
            }
        }
        return snap;
    }

    private void readMemInfo(TelemetrySnapshot snap) {
        try {
            File f = new File("/proc/meminfo");
            if (!f.canRead()) return;
            try (BufferedReader br = new BufferedReader(new FileReader(f))) {
                String line;
                int found = 0;
                while ((line = br.readLine()) != null && found < 2) {
                    if (line.startsWith("MemTotal:")) {
                        snap.ramTotalKb = parseFirstLong(line);
                        found++;
                    } else if (line.startsWith("MemAvailable:")) {
                        snap.ramAvailKb = parseFirstLong(line);
                        found++;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private long parseFirstLong(String s) {
        long val = 0;
        boolean started = false;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= '0' && ch <= '9') {
                val = val * 10 + (ch - '0');
                started = true;
            } else if (started) {
                break;
            }
        }
        return val;
    }

    private int resolveThermalColor(float tempC, boolean isCpu) {
        if (isCpu) {
            if (tempC >= 65f) return adjustContrast(0xFFFF5252);
            if (tempC >= 52f) return adjustContrast(0xFFFFB74D);
            return adjustContrast(0xFF00E676);
        } else {
            if (tempC >= 40f) return adjustContrast(0xFFFF5252);
            if (tempC >= 36f) return adjustContrast(0xFFFFD54F);
            return adjustContrast(0xFF00E676);
        }
    }

    private int resolvePowerColor(float watt, boolean charging) {
        if (charging) {
            if (watt >= 35f) return adjustContrast(0xFFFFD740);
            if (watt >= 15f) return adjustContrast(0xFF00E5FF);
            return adjustContrast(0xFF69F0AE);
        } else {
            if (watt >= 6.5f) return adjustContrast(0xFFFF7043);
            if (watt >= 3.5f) return adjustContrast(0xFFFFD54F);
            return tintColor;
        }
    }

    private void applyTelemetrySnapshot(TelemetrySnapshot snap) {
        if (snap == null) return;
        this.lastTelemetrySnap = snap;
        boolean anyChanged = false;

        if (cfg.tempInfoShow) {
            int baseCol = adjustContrast(cfg.tempInfoColor);
            int batCol = cfg.tempInfoDynamicColor && snap.batTemp > 0f
                ? resolveThermalColor(snap.batTemp, false)
                : (cfg.tempInfoBatteryColor != 0 ? adjustContrast(cfg.tempInfoBatteryColor) : baseCol);
            int cpuCol = cfg.tempInfoDynamicColor && snap.cpuTemp > 0f
                ? resolveThermalColor(snap.cpuTemp, true)
                : (cfg.tempInfoCpuColor != 0 ? adjustContrast(cfg.tempInfoCpuColor) : baseCol);
            String unit = cfg.tempInfoUnit != null ? cfg.tempInfoUnit : "°C";
            boolean tTwo = cfg.tempInfoTwoRows && !threeRowCompact;
            String sep = tTwo ? "\n" : " ";

            String batStr = "";
            if (cfg.tempInfoBattery && snap.batTemp > 0f) {
                String lbl = cfg.tempInfoBatteryLabel != null ? cfg.tempInfoBatteryLabel : "";
                String val = cfg.tempInfoBatteryDecimal
                    ? String.format(Locale.US, "%.1f", snap.batTemp)
                    : String.format(Locale.US, "%.0f", snap.batTemp);
                batStr = lbl + val + unit;
            }
            String cpuStr = "";
            if (cfg.tempInfoCpu && snap.cpuTemp > 0f) {
                String lbl = cfg.tempInfoCpuLabel != null ? cfg.tempInfoCpuLabel : "";
                cpuStr = lbl + String.format(Locale.US, "%.0f", snap.cpuTemp) + unit;
            }
            String sig = batStr + '|' + cpuStr + '|' + sep + '|' + batCol + '|' + cpuCol;
            if (!sig.equals(lastTempSig)) {
                lastTempSig = sig;
                anyChanged = true;
                if (batStr.isEmpty() && cpuStr.isEmpty()) {
                    tempInfoView.setVisibility(View.GONE);
                } else {
                    if (tempInfoView.getVisibility() != View.VISIBLE) tempInfoView.setVisibility(View.VISIBLE);
                    if (batCol == cpuCol || batStr.isEmpty() || cpuStr.isEmpty()) {
                        tempInfoView.setTextColor(batStr.isEmpty() ? cpuCol : batCol);
                        tempInfoView.setText(batStr.isEmpty() ? cpuStr : (cpuStr.isEmpty() ? batStr : (batStr + sep + cpuStr)));
                    } else {
                        SpannableStringBuilder ssb = new SpannableStringBuilder();
                        appendColored(ssb, batStr, batCol);
                        ssb.append(sep);
                        appendColored(ssb, cpuStr, cpuCol);
                        tempInfoView.setText(ssb);
                    }
                }
            }
        }

        if (cfg.powerInfoShow) {
            if (cfg.powerInfoChargingOnly && !isCharging) {
                if (powerInfoView.getVisibility() != View.GONE) {
                    powerInfoView.setVisibility(View.GONE);
                    lastPowerSig = "GONE";
                    anyChanged = true;
                }
            } else {
                int absMa = Math.abs(snap.rawSignedMa);
                float watt = (snap.voltageV > 0f && absMa > 0) ? (absMa * snap.voltageV / 1000f) : snap.powerNowW;
                int baseCol = adjustContrast(cfg.powerInfoColor);
                int dynPwrCol = cfg.powerInfoDynamicColor ? resolvePowerColor(watt, isCharging) : 0;
                int currCol = dynPwrCol != 0 ? dynPwrCol : (cfg.powerInfoCurrentColor != 0 ? adjustContrast(cfg.powerInfoCurrentColor) : baseCol);
                int wattCol = dynPwrCol != 0 ? dynPwrCol : (cfg.powerInfoWattColor != 0 ? adjustContrast(cfg.powerInfoWattColor) : baseCol);
                boolean pTwo = cfg.powerInfoTwoRows && !threeRowCompact;
                String sep = pTwo ? "\n" : " ";
                String sign = cfg.powerInfoShowSign ? (isCharging ? "+" : "-") : "";

                String curStr = "";
                if (cfg.powerInfoCurrent) {
                    String cu = cfg.powerInfoCurrentUnit != null ? cfg.powerInfoCurrentUnit : "mA";
                    curStr = "A".equals(cu)
                        ? (sign + String.format(Locale.US, "%.2fA", absMa / 1000f))
                        : (sign + absMa + cu);
                }
                String wattStr = "";
                if (cfg.powerInfoWatt) {
                    String wu = cfg.powerInfoWattUnit != null ? cfg.powerInfoWattUnit : "W";
                    String wVal = cfg.powerInfoWattDecimal
                        ? String.format(Locale.US, "%.1f", watt)
                        : String.format(Locale.US, "%.0f", watt);
                    wattStr = wVal + wu;
                }
                String sig = curStr + '|' + wattStr + '|' + sep + '|' + currCol + '|' + wattCol;
                if (!sig.equals(lastPowerSig)) {
                    lastPowerSig = sig;
                    anyChanged = true;
                    if (curStr.isEmpty() && wattStr.isEmpty()) {
                        powerInfoView.setVisibility(View.GONE);
                    } else {
                        if (powerInfoView.getVisibility() != View.VISIBLE) powerInfoView.setVisibility(View.VISIBLE);
                        if (currCol == wattCol || curStr.isEmpty() || wattStr.isEmpty()) {
                            powerInfoView.setTextColor(curStr.isEmpty() ? wattCol : currCol);
                            powerInfoView.setText(curStr.isEmpty() ? wattStr : (wattStr.isEmpty() ? curStr : (curStr + sep + wattStr)));
                        } else {
                            SpannableStringBuilder ssb = new SpannableStringBuilder();
                            appendColored(ssb, curStr, currCol);
                            ssb.append(sep);
                            appendColored(ssb, wattStr, wattCol);
                            powerInfoView.setText(ssb);
                        }
                    }
                }
            }
        }
        if (cfg.sysInfoShow) {
            int baseCol = adjustContrast(cfg.sysInfoColor);
            int ramCol = cfg.sysInfoRamColor != 0 ? adjustContrast(cfg.sysInfoRamColor) : baseCol;
            int hzCol = cfg.sysInfoHzColor != 0 ? adjustContrast(cfg.sysInfoHzColor) : baseCol;
            boolean sTwo = cfg.sysInfoTwoRows && !threeRowCompact;
            String sep = sTwo ? "\n" : " ";

            String ramStr = "";
            if (cfg.sysInfoRam && snap.ramTotalKb > 0) {
                long usedKb = Math.max(0L, snap.ramTotalKb - snap.ramAvailKb);
                String rm = cfg.sysInfoRamMode != null ? cfg.sysInfoRamMode : "used_pct";
                if ("free_gb".equals(rm)) {
                    ramStr = String.format(Locale.US, "%.1fG", snap.ramAvailKb / (1024f * 1024f));
                } else if ("used_gb".equals(rm)) {
                    ramStr = String.format(Locale.US, "%.1fG", usedKb / (1024f * 1024f));
                } else {
                    int pct = Math.min(100, Math.round(usedKb * 100f / snap.ramTotalKb));
                    ramStr = "RAM " + pct + "%";
                }
            }
            String hzStr = "";
            if (cfg.sysInfoHz && snap.refreshHz > 0) {
                hzStr = snap.refreshHz + "Hz";
            }
            String sig = ramStr + '|' + hzStr + '|' + sep + '|' + ramCol + '|' + hzCol;
            if (!sig.equals(lastSysSig)) {
                lastSysSig = sig;
                anyChanged = true;
                if (ramStr.isEmpty() && hzStr.isEmpty()) {
                    sysInfoView.setVisibility(View.GONE);
                } else {
                    if (sysInfoView.getVisibility() != View.VISIBLE) sysInfoView.setVisibility(View.VISIBLE);
                    if (ramCol == hzCol || ramStr.isEmpty() || hzStr.isEmpty()) {
                        sysInfoView.setTextColor(ramStr.isEmpty() ? hzCol : ramCol);
                        sysInfoView.setText(ramStr.isEmpty() ? hzStr : (hzStr.isEmpty() ? ramStr : (ramStr + sep + hzStr)));
                    } else {
                        SpannableStringBuilder ssb = new SpannableStringBuilder();
                        appendColored(ssb, ramStr, ramCol);
                        ssb.append(sep);
                        appendColored(ssb, hzStr, hzCol);
                        sysInfoView.setText(ssb);
                    }
                }
            }
        }
        if (anyChanged) notifyUpdated();
    }

    private void appendColored(SpannableStringBuilder ssb, String text, int color) {
        int start = ssb.length();
        ssb.append(text);
        ssb.setSpan(new ForegroundColorSpan(color), start, ssb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }

    private float readCpuTempCached() {
        if (cachedCpuTempFile != null) {
            float v = parseTempValue(readFirstLine(cachedCpuTempFile));
            if (v > 15f && v < 120f) return v;
        }
        if (cpuZoneSearched) return 0f;
        cpuZoneSearched = true;

        File fallbackFile = null;
        try {
            File thermalDir = new File("/sys/class/thermal");
            File[] zones = thermalDir.listFiles();
            if (zones != null) {
                for (File z : zones) {
                    if (!z.getName().startsWith("thermal_zone")) continue;
                    File typeF = new File(z, "type");
                    File tempF = new File(z, "temp");
                    if (!tempF.canRead()) continue;
                    String type = readFirstLine(typeF).toLowerCase(Locale.US);
                    if (type.contains("cpu_therm") || type.contains("cpuss-0") || type.contains("cpu-0-0") || type.contains("cpu-1-0") || type.contains("soc_therm")) {
                        float v = parseTempValue(readFirstLine(tempF));
                        if (v > 15f && v < 120f) {
                            cachedCpuTempFile = tempF;
                            return v;
                        }
                    } else if (fallbackFile == null && (type.contains("cpu") || type.contains("tsens"))) {
                        float v = parseTempValue(readFirstLine(tempF));
                        if (v > 15f && v < 120f) fallbackFile = tempF;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        if (fallbackFile != null) {
            cachedCpuTempFile = fallbackFile;
            return parseTempValue(readFirstLine(fallbackFile));
        }
        return 0f;
    }

    private String readFirstLine(File f) {
        if (f == null || !f.canRead()) return "";
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String s = br.readLine();
            return s != null ? s.trim() : "";
        } catch (Throwable ignored) {
            return "";
        }
    }

    private float parseTempValue(String s) {
        if (s == null || s.isEmpty()) return 0f;
        try {
            float v = Float.parseFloat(s);
            if (v > 1000f) v /= 1000f;
            else if (v > 150f) v /= 10f;
            return v;
        } catch (Throwable ignored) {
            return 0f;
        }
    }

    private float dp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, context.getResources().getDisplayMetrics());
    }

    private int dpInt(float v) {
        return Math.round(dp(v));
    }
}
