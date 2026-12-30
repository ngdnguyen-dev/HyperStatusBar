package com.hyperstatusbar;

import android.graphics.Color;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;

public class Config {
    // Master & Dual Row
    public boolean enabled = true;
    public boolean dualRowEnabled = true;
    public int statusBarHeightPx = 0; // 0 = native height
    public int marginTop = 0;
    public int marginBottom = 2;
    public int marginHoriz = 0;
    public int marginCorners = 20;
    public int row1MarginLeft = 18;
    public int row1MarginRight = 18;
    public int row2MarginLeft = 6;
    public int row2MarginRight = 6;
    public int row1OffsetY = 0;
    public int row2OffsetY = 0;
    public int collapsedOffsetY = 0;
    public int rowGap = 0;
    public int slotGap = 2; // 0..16 dp gap between adjacent groups
    public int leftRatio = 50;
    public boolean clockSpan2Rows = false;
    public String cameraLocation = "center"; // center, left, right, none
    public String cameraPosition = "both"; // top, bottom, both
    public int cameraWidth = 80;
    public boolean showCenterWhenIsland = true;
    public boolean showOnLockscreen = true;
    public String controlCenterBarMode = "smart"; // smart, hide_all, hide_fake, off
    public String landscapeMode = "auto_single"; // custom, auto_single, no_cam_gap, keep, stock
    public boolean autoCollapseLeft = true;
    public boolean autoCollapseRight = false;
    public String autoCollapseMode = "auto"; // auto, notif_only
    public int collapsedScale = 110; // 100..135 (%)
    public int collapsedMargin = -1; // -1 = auto (follow row1 margin), 0..60
    public boolean autoCollapseAnim = true;
    public int animDuration = 320; // 160..600 ms smooth FLIP animation duration (2<->1, 2<->3)

    // 4-quadrant + center layout
    public List<String> topLeft = new ArrayList<>(Arrays.asList("clock", "date"));
    public List<String> bottomLeft = new ArrayList<>(Arrays.asList("notifications"));
    public List<String> topRight = new ArrayList<>(Arrays.asList("status_icons", "wifi", "mobile", "battery"));
    public List<String> bottomRight = new ArrayList<>(Arrays.asList("temp_info", "power_info", "netspeed"));
    public List<String> center = new ArrayList<>();

    // Signal / Network / 5G / Wi-Fi
    public boolean dualRowSignal = true;
    public String signalDualOrder = "sim1_top"; // sim1_top, sim2_top, data_top
    public String signalStyle = "ios"; // ios, standard, thick, bars2, dots
    public int signalScale = 100;
    public int signalOffsetY = 0;
    public int signalSpacing = 0; // -4..16
    public boolean hideMobileType = false;
    public boolean hideNetTypeOnWifi = false;
    public boolean hideNetTypeWhenDataOff = true;
    public String mobileTypeSimSource = "data"; // data, sim1, sim2
    public String mobileTypePosition = "left"; // left, right
    public String mobileTypeLteLabel = "4g"; // 4g, lte
    public int mobileTypeSize = 11; // 7..18
    public boolean mobileTypeBold = true;
    public int mobileTypeColor = 0; // 0 = follow signal color / auto
    public int mobileTypeGap = 2; // 0..12
    public int mobileTypeOffsetY = 0; // -10..10
    public boolean showDbm = false;
    public boolean dbmTwoRows = true;
    public int dbmFontSize = 9;
    public int dbmColor = 0;
    public boolean hideVolte = true;
    public boolean hideVowifi = true;
    public boolean hideWifiActivity = false;
    public int networkColor = 0;
    public int sim2Color = 0;
    public int wifiColor = 0;
    public int wifiScale = 100;
    public int wifiOffsetY = 0;
    public int wifiSpacing = 0;

    // Battery Bar
    public boolean batteryBarEnabled = true;
    public boolean batteryBarLockscreen = true;
    public boolean batteryBarAnimateCharging = true;
    public String batteryBarStyle = "edge"; // edge, center, bottom
    public int batteryBarThickness = 2;
    public int batteryBarColor = 0xFF00E5B0;
    public int batteryBarChargingColor = 0xFF00FF2A;
    public int batteryBarLowColor = 0xFFFF1744;
    public boolean batteryBarGradient = false;
    public int batteryBarGradMiddle = 0xFFB71C1C;
    public int batteryBarGradEdge = 0xFF00E676;
    public int batteryBarGradShade = 0xFF1B5E20;

    // Battery Icon & Percent
    public boolean batteryShowIcon = true;
    public String batteryPercentMode = "inside"; // inside, outside, icon_only, text_only
    public String batteryIconStyle = "default"; // default (HyperOS native), rect, circle, oval
    public int batteryIconSize = 100;
    public int batteryIconScale = 100;
    public int batteryIconSpacing = 0; // -4..16
    public int batteryOffsetY = 0; // -14..14
    public int batteryPercentSize = 11;
    public int batteryPercentSpacing = 2;
    public int batteryPercentColor = 0;
    public int batteryChargeIconSize = 100;
    public int batteryChargeIconColor = 0;
    public boolean batteryHidePercentSign = true;
    public int batteryColor20 = 0xFFFF1744;
    public int batteryColor40 = 0xFFFF9100;
    public int batteryColor60 = 0;
    public int batteryColor80 = 0;
    public int batteryColor100 = 0xFF00E676;
    public int batteryInsideTextColor = 0xFF000000;

    // Clock
    public boolean clockShow = true;
    public int clockSize = 13;
    public int clockSpacing = 2;
    public int clockColor = 0xFF2196F3;
    public boolean clockGradient = false;
    public int clockColor2 = 0xFF64FFDA;
    public String clockGradientAngle = "horiz"; // horiz, diag, vert, aurora
    public String clockFont = "bold";
    public boolean clockShowSeconds = false;
    public boolean clock24h = true;
    public boolean clockLeadingZero = false;
    public boolean clockBlinkingColon = false;
    public String clockDigitsAnim = "move_down";
    public int clockOffsetY = 0;

    // Date
    public boolean dateShow = true;
    public int dateColor = 0;
    public int dateSize = 10;
    public int dateSpacing = 2;
    public int dateOffsetY = 0;
    public String dateFont = "default";
    public boolean dateCustomFormatEnabled = true;
    public String dateFormat = "EEE d MMM";
    public boolean dateShowLunar = false;
    public String dateLunarFormat = "short"; // short, al, full

    // Netspeed
    public String netspeedStyle = "two_lines"; // none, one_line, one_line_updown, two_lines
    public boolean netspeedShowArrows = true;
    public String netspeedUnitStyle = "short"; // short (K/M), per_sec (K/s), bytes_sec (KB/s)
    public int netspeedHideThresholdKb = 1; // 0..100 KB/s when hideZero=true
    public int netspeedSize = 8;
    public int netspeedSpacing = 2;
    public int netspeedOffsetY = 0;
    public int netspeedVerticalHeight = 45;
    public int netspeedColor = 0xFF2196F3;
    public int netspeedUpColor = 0;   // 0 = follow netspeedColor
    public int netspeedDownColor = 0; // 0 = follow netspeedColor
    public int netspeedIntervalMs = 1000;
    public boolean netspeedHideZero = false;
    public String netspeedFont = "default";

    // Weather
    public boolean weatherShow = false;
    public boolean weatherAutoSync = true;
    public String weatherSource = "auto"; // auto, miui, online
    public String weatherCity = "";
    public double weatherLat = 0.0;
    public double weatherLon = 0.0;
    public String weatherCachedCity = "";
    public String weatherUnit = "°C"; // °C, °, °F
    public boolean weatherShowIcon = true;
    public boolean weatherShowCondition = false;
    public int weatherSyncIntervalMin = 30;
    public boolean weatherAnimEnabled = false;
    public String weatherAnimStyle = "auto"; // auto, sun, clear_night, partly_cloudy, clouds, rain_clouds, thunder, snow, fog
    public int weatherAnimOpacity = 80; // 25..100
    public int weatherAnimIntensity = 100; // 40..150
    public int weatherAnimFps = 24; // 15, 24, 30
    public int weatherColor = 0xFFF44336;
    public int weatherSize = 11;
    public int weatherSpacing = 2;
    public int weatherOffsetY = 0;
    public String weatherText = "24°C";
    public String weatherIcon = "";
    public String weatherFont = "default";

    // Block 1: Temperature (Battery + CPU)
    public boolean tempInfoShow = true;
    public boolean tempInfoBattery = true;
    public boolean tempInfoCpu = true;
    public String tempInfoBatteryLabel = "Pin ";
    public String tempInfoCpuLabel = "CPU ";
    public String tempInfoUnit = "°C"; // "°C", "°", ""
    public boolean tempInfoBatteryDecimal = true;
    public boolean tempInfoTwoRows = true;
    public int tempInfoLineSpacing = 88; // 60..130 (%)
    public int tempInfoSize = 8;
    public boolean tempInfoBold = false;
    public int tempInfoSpacing = 2;
    public int tempInfoOffsetY = 0;
    public int tempInfoColor = 0;
    public int tempInfoBatteryColor = 0;
    public int tempInfoCpuColor = 0;
    public boolean tempInfoDynamicColor = false;

    // Block 2: Power (mA + W)
    public boolean powerInfoShow = true;
    public boolean powerInfoCurrent = true;
    public boolean powerInfoWatt = true;
    public String powerInfoCurrentUnit = "mA"; // "mA", "A", ""
    public String powerInfoWattUnit = "W";     // "W", "w", ""
    public boolean powerInfoShowSign = false;
    public boolean powerInfoWattDecimal = true;
    public boolean powerInfoChargingOnly = false;
    public boolean powerInfoTwoRows = true;
    public int powerInfoLineSpacing = 88;
    public int powerInfoSize = 8;
    public boolean powerInfoBold = false;
    public int powerInfoSpacing = 2;
    public int powerInfoOffsetY = 0;
    public int powerInfoColor = 0;
    public int powerInfoCurrentColor = 0;
    public int powerInfoWattColor = 0;
    public boolean powerInfoDynamicColor = false;

    // Block 3: System Info (RAM + Screen Refresh Rate Hz)
    public boolean sysInfoShow = true;
    public boolean sysInfoRam = true;
    public String sysInfoRamMode = "used_pct"; // used_pct, free_gb, used_gb
    public boolean sysInfoHz = true;
    public boolean sysInfoTwoRows = true;
    public int sysInfoLineSpacing = 88;
    public int sysInfoSize = 8;
    public boolean sysInfoBold = false;
    public int sysInfoSpacing = 2;
    public int sysInfoOffsetY = 0;
    public int sysInfoColor = 0;
    public int sysInfoRamColor = 0;
    public int sysInfoHzColor = 0;

    // Custom Signature / Label Widget (with optional 2-color Gradient!)
    public boolean customTextShow = true;
    public String customTextValue = "⚡ HyperOS";
    public int customTextSize = 10;
    public String customTextFont = "bold";
    public int customTextColor = 0xFF00E676;
    public boolean customTextGradient = true;
    public int customTextColor2 = 0xFF29B6F6;
    public int customTextSpacing = 2;
    public int customTextOffsetY = 0;

    // Visual Style (Text Shadow & Smart Contrast on light apps)
    public boolean styleTextShadow = false;
    public int styleShadowStrength = 60; // 20..100
    public boolean styleSmartContrast = false;

    // Status Bar Gestures (Global)
    public String gestureSlideAction = "none"; // none, brightness, volume
    public String gestureDoubleTap = "none";   // none, lock, flashlight, expand_qs
    public String gestureLongPress = "none";   // none, lock, flashlight, expand_qs

    // System Tweaks (Global)
    public boolean systemHideGesturePill = false;   // Transparent home_handle: invisible bar while keeping long-press Circle-to-Search!
    public boolean systemReclaimGestureSpace = true; // Zero navigationBars inset (60px->0px) so apps & IME expand edge-to-edge while keeping gesture/long-press intact!
    public int systemGesturePillAlpha = 0;          // 0..100 (%) when systemHideGesturePill is true

    // Notification Icons
    public boolean notifReverseOrder = false;
    public boolean notifColored = true;
    public int notifColor = 0;
    public int notifSize = 100;
    public int notifScale = 100;
    public int notifSpacing = 0;
    public int notifOffsetY = 0;

    // Status Icons
    public int statusIconsColor = 0;
    public int statusIconsSize = 100;
    public int statusIconsScale = 100;
    public int statusIconsSpacing = 0; // -6..16
    public int statusIconsOffsetY = 0;
    public boolean hideAlarm = false;
    public boolean hideBluetooth = false;
    public boolean showBtBattery = true;
    public String btBatteryStyle = "strip"; // strip, strip_pct, bar, bar_pct, pct, stock
    public boolean btBatteryDynamicColor = true;
    public int btBatteryColor = 0;
    public boolean hideNfc = false;
    public boolean hideVpn = false;
    public boolean hideHeadset = false;
    public boolean hideMute = false;
    public boolean hidePrivacyDots = false;

    // Icon Background Pill
    public boolean iconBgEnabled = false;
    public int iconBgColor = 0x66000000;
    public int iconBgCornerRadius = 10;

    // Dynamic Island & 3-Row Compact Mode
    public int islandScale = 100;
    public int islandOffsetY = 0;
    public String islandMode = "auto_3row"; // auto_3row, always_3row, off
    public String islandApplySides = "both"; // both, left, right
    public boolean islandAutoDetectWidth = true;
    public int islandWidthPct = 46; // 18..68 (% of screen width)
    public int islandExtraGap = 3; // -4..20 dp extra breathing room next to island
    public int islandRow3Scale = 82; // 55..115 (%)
    public int islandHeightPx = 0; // 0 = keep normal height, 90..180 px
    public boolean islandCompactSingleLine = true;
    public boolean islandAutoCollapseEmpty = true;
    public boolean islandAnimEnabled = true;
    public boolean islandKeepIcons = true;
    public boolean islandIndependentConfig = true;
    public int islandMarginTop = 1;
    public int islandMarginBottom = 1;
    public int islandMarginHoriz = 0;
    public int islandLeftRatio = 50;
    public int islandRowGap = -2; // -16..16
    public int islandSlotGap = 1; // 0..12 dp
    public int islandRow1MarginLeft = 16;
    public int islandRow1MarginRight = 16;
    public int islandRow2MarginLeft = 6;
    public int islandRow2MarginRight = 6;
    public int islandRow3MarginLeft = 2;
    public int islandRow3MarginRight = 2;
    public int islandRow1OffsetY = 0;
    public int islandRow2OffsetY = 0;
    public int islandRow3OffsetY = 0;
    public List<String> islandRow1Left = new ArrayList<>(Arrays.asList("clock"));
    public List<String> islandRow2Left = new ArrayList<>(Arrays.asList("date"));
    public List<String> islandRow3Left = new ArrayList<>(Arrays.asList("notifications"));
    public List<String> islandRow1Right = new ArrayList<>(Arrays.asList("mobile", "wifi", "battery"));
    public List<String> islandRow2Right = new ArrayList<>(Arrays.asList("temp_info", "power_info"));
    public List<String> islandRow3Right = new ArrayList<>(Arrays.asList("netspeed", "status_icons"));

    // Completely independent resolved Config for 3-row mode (merged from root + island.profile3)
    public Config threeRowConfig = null;

    // Independent Landscape Mode (Chế độ màn hình ngang riêng biệt)
    public boolean landscapeDualRow = true;
    public boolean landscapeIndependentConfig = true;
    public boolean landscapeCutoutAvoid = false;
    public boolean landscapeAllowIsland3Row = false;
    public int landscapeHeightPx = 0; // 0 = native landscape height
    public int landscapeScale = 100;  // 65..125 (%)
    public int landscapeMarginTop = 0;
    public int landscapeMarginBottom = 0;
    public int landscapeMarginHoriz = 10;
    public int landscapeRow1MarginLeft = 8;
    public int landscapeRow1MarginRight = 8;
    public int landscapeRow2MarginLeft = 6;
    public int landscapeRow2MarginRight = 6;
    public int landscapeRow1OffsetY = 0;
    public int landscapeRow2OffsetY = 0;
    public int landscapeRowGap = 0;
    public int landscapeSlotGap = 3;
    public int landscapeLeftRatio = 50;
    public boolean landscapeAutoCollapseLeft = true;
    public boolean landscapeAutoCollapseRight = false;
    public List<String> landscapeTopLeft = new ArrayList<>(Arrays.asList("clock", "date"));
    public List<String> landscapeBottomLeft = new ArrayList<>(Arrays.asList("notifications"));
    public List<String> landscapeTopRight = new ArrayList<>(Arrays.asList("status_icons", "wifi", "mobile", "battery"));
    public List<String> landscapeBottomRight = new ArrayList<>(Arrays.asList("temp_info", "power_info", "netspeed"));
    public List<String> landscapeCenter = new ArrayList<>();

    // Completely independent resolved Config for Landscape mode (merged from root + landscape.profile)
    public Config landscapeConfig = null;

    private static final String[] PROFILE3_SECTIONS = {
        "signal", "battery", "clock", "date", "netspeed", "weather",
        "tempInfo", "powerInfo", "sysInfo", "customText", "style",
        "notifications", "statusIcons", "iconBg"
    };

    public static Config fromJson(String jsonStr) {
        if (jsonStr == null || jsonStr.trim().isEmpty()) {
            Config def = new Config();
            def.threeRowConfig = def;
            def.landscapeConfig = def;
            return def;
        }
        try {
            return fromJsonObject(new JSONObject(jsonStr), true);
        } catch (Throwable ignored) {
            Config def = new Config();
            def.threeRowConfig = def;
            def.landscapeConfig = def;
            return def;
        }
    }

    private static Config fromJsonObject(JSONObject root, boolean parseSubProfiles) {
        Config c = new Config();
        if (root == null) {
            c.threeRowConfig = c;
            c.landscapeConfig = c;
            return c;
        }
        try {
            c.enabled = root.optBoolean("enabled", c.enabled);

            JSONObject dr = root.optJSONObject("dualRow");
            if (dr != null) {
                c.dualRowEnabled = dr.optBoolean("enabled", c.dualRowEnabled);
                c.statusBarHeightPx = clamp(dr.optInt("heightPx", c.statusBarHeightPx), 0, 200);
                c.marginTop = clamp(dr.optInt("marginTop", c.marginTop), 0, 40);
                c.marginBottom = clamp(dr.optInt("marginBottom", c.marginBottom), 0, 40);
                c.marginHoriz = clamp(dr.optInt("marginHoriz", c.marginHoriz), 0, 60);
                c.marginCorners = clamp(dr.optInt("marginCorners", c.marginCorners), 0, 100);
                c.row1MarginLeft = clamp(dr.optInt("row1MarginLeft", c.row1MarginLeft), 0, 100);
                c.row1MarginRight = clamp(dr.optInt("row1MarginRight", c.row1MarginRight), 0, 100);
                c.row2MarginLeft = clamp(dr.optInt("row2MarginLeft", c.row2MarginLeft), 0, 100);
                c.row2MarginRight = clamp(dr.optInt("row2MarginRight", c.row2MarginRight), 0, 100);
                c.row1OffsetY = clamp(dr.optInt("row1OffsetY", c.row1OffsetY), -24, 24);
                c.row2OffsetY = clamp(dr.optInt("row2OffsetY", c.row2OffsetY), -24, 24);
                c.collapsedOffsetY = clamp(dr.optInt("collapsedOffsetY", c.collapsedOffsetY), -24, 24);
                c.rowGap = clamp(dr.optInt("rowGap", c.rowGap), -24, 32);
                c.slotGap = clamp(dr.optInt("slotGap", c.slotGap), 0, 16);
                c.leftRatio = clamp(dr.optInt("leftRatio", c.leftRatio), 25, 75);
                c.clockSpan2Rows = dr.optBoolean("clockSpan2Rows", c.clockSpan2Rows);
                c.cameraLocation = dr.optString("cameraLocation", c.cameraLocation);
                c.cameraPosition = dr.optString("cameraPosition", c.cameraPosition);
                c.cameraWidth = clamp(dr.optInt("cameraWidth", c.cameraWidth), 0, 200);
                c.showCenterWhenIsland = dr.optBoolean("showCenterWhenIsland", c.showCenterWhenIsland);
                c.showOnLockscreen = dr.optBoolean("showOnLockscreen", c.showOnLockscreen);
                if (dr.has("controlCenterBarMode")) {
                    c.controlCenterBarMode = dr.optString("controlCenterBarMode", c.controlCenterBarMode);
                } else if (dr.has("hideControlCenterFakeBar")) {
                    c.controlCenterBarMode = dr.optBoolean("hideControlCenterFakeBar", true) ? "smart" : "off";
                }
                c.landscapeMode = dr.optString("landscapeMode", c.landscapeMode);
                c.autoCollapseLeft = dr.optBoolean("autoCollapseLeft", c.autoCollapseLeft);
                c.autoCollapseRight = dr.optBoolean("autoCollapseRight", c.autoCollapseRight);
                c.autoCollapseMode = dr.optString("autoCollapseMode", c.autoCollapseMode);
                c.collapsedScale = clamp(dr.optInt("collapsedScale", c.collapsedScale), 100, 135);
                c.collapsedMargin = clamp(dr.optInt("collapsedMargin", c.collapsedMargin), -1, 60);
                c.autoCollapseAnim = dr.optBoolean("autoCollapseAnim", c.autoCollapseAnim);
                c.animDuration = clamp(dr.optInt("animDuration", c.animDuration), 160, 600);
            }

            JSONObject ly = root.optJSONObject("layout");
            if (ly != null) {
                c.topLeft = readStringList(ly.optJSONArray("topLeft"), c.topLeft);
                c.bottomLeft = readStringList(ly.optJSONArray("bottomLeft"), c.bottomLeft);
                c.topRight = readStringList(ly.optJSONArray("topRight"), c.topRight);
                c.bottomRight = readStringList(ly.optJSONArray("bottomRight"), c.bottomRight);
                c.center = readStringList(ly.optJSONArray("center"), c.center);
            }

            JSONObject sig = root.optJSONObject("signal");
            if (sig != null) {
                c.dualRowSignal = sig.optBoolean("dualRowSignal", c.dualRowSignal);
                c.signalDualOrder = sig.optString("dualOrder", c.signalDualOrder);
                c.signalStyle = sig.optString("style", c.signalStyle);
                c.signalScale = clamp(sig.optInt("scale", c.signalScale), 50, 160);
                c.signalOffsetY = clamp(sig.optInt("offsetY", c.signalOffsetY), -20, 20);
                c.signalSpacing = clamp(sig.optInt("spacing", c.signalSpacing), -4, 16);
                c.hideMobileType = sig.optBoolean("hideMobileType", c.hideMobileType);
                c.hideNetTypeOnWifi = sig.optBoolean("hideNetTypeOnWifi", c.hideNetTypeOnWifi);
                c.hideNetTypeWhenDataOff = sig.optBoolean("hideNetTypeWhenDataOff", c.hideNetTypeWhenDataOff);
                c.mobileTypeSimSource = sig.optString("typeSimSource", c.mobileTypeSimSource);
                c.mobileTypePosition = sig.optString("typePosition", c.mobileTypePosition);
                c.mobileTypeLteLabel = sig.optString("typeLteLabel", c.mobileTypeLteLabel);
                c.mobileTypeSize = clamp(sig.optInt("typeSize", c.mobileTypeSize), 7, 18);
                c.mobileTypeBold = sig.optBoolean("typeBold", c.mobileTypeBold);
                c.mobileTypeColor = parseColor(sig.optString("typeColor", ""), c.mobileTypeColor);
                c.mobileTypeGap = clamp(sig.optInt("typeGap", c.mobileTypeGap), 0, 12);
                c.mobileTypeOffsetY = clamp(sig.optInt("typeOffsetY", c.mobileTypeOffsetY), -10, 10);
                c.showDbm = sig.optBoolean("showDbm", c.showDbm);
                c.dbmTwoRows = sig.optBoolean("dbmTwoRows", c.dbmTwoRows);
                c.dbmFontSize = clamp(sig.optInt("dbmFontSize", c.dbmFontSize), 6, 16);
                c.dbmColor = parseColor(sig.optString("dbmColor", ""), c.dbmColor);
                c.hideVolte = sig.optBoolean("hideVolte", c.hideVolte);
                c.hideVowifi = sig.optBoolean("hideVowifi", c.hideVowifi);
                c.hideWifiActivity = sig.optBoolean("hideWifiActivity", c.hideWifiActivity);
                c.networkColor = parseColor(sig.optString("color", ""), c.networkColor);
                c.sim2Color = parseColor(sig.optString("sim2Color", ""), c.sim2Color);
                c.wifiColor = parseColor(sig.optString("wifiColor", ""), c.wifiColor);
                c.wifiScale = clamp(sig.optInt("wifiScale", c.wifiScale), 50, 160);
                c.wifiOffsetY = clamp(sig.optInt("wifiOffsetY", c.wifiOffsetY), -14, 14);
                c.wifiSpacing = clamp(sig.optInt("wifiSpacing", c.wifiSpacing), -4, 16);
            }

            JSONObject bat = root.optJSONObject("battery");
            if (bat != null) {
                c.batteryBarEnabled = bat.optBoolean("barEnabled", c.batteryBarEnabled);
                c.batteryBarLockscreen = bat.optBoolean("barLockscreen", c.batteryBarLockscreen);
                c.batteryBarAnimateCharging = bat.optBoolean("barAnimateCharging", c.batteryBarAnimateCharging);
                c.batteryBarStyle = bat.optString("barStyle", c.batteryBarStyle);
                c.batteryBarThickness = clamp(bat.optInt("barThickness", c.batteryBarThickness), 1, 10);
                c.batteryBarColor = parseColor(bat.optString("barColor", ""), c.batteryBarColor);
                c.batteryBarChargingColor = parseColor(bat.optString("barChargingColor", ""), c.batteryBarChargingColor);
                c.batteryBarLowColor = parseColor(bat.optString("barLowColor", ""), c.batteryBarLowColor);
                c.batteryBarGradient = bat.optBoolean("barGradient", c.batteryBarGradient);
                c.batteryBarGradMiddle = parseColor(bat.optString("barGradMiddle", ""), c.batteryBarGradMiddle);
                c.batteryBarGradEdge = parseColor(bat.optString("barGradEdge", ""), c.batteryBarGradEdge);
                c.batteryBarGradShade = parseColor(bat.optString("barGradShade", ""), c.batteryBarGradShade);

                c.batteryShowIcon = bat.optBoolean("showIcon", c.batteryShowIcon);
                c.batteryPercentMode = bat.optString("percentMode", c.batteryPercentMode);
                c.batteryIconStyle = bat.optString("iconStyle", c.batteryIconStyle);
                c.batteryIconSize = clamp(bat.optInt("iconSize", c.batteryIconSize), 50, 160);
                c.batteryIconScale = clamp(bat.optInt("iconScale", c.batteryIconScale), 50, 160);
                c.batteryIconSpacing = clamp(bat.optInt("iconSpacing", c.batteryIconSpacing), -4, 24);
                c.batteryOffsetY = clamp(bat.optInt("offsetY", c.batteryOffsetY), -14, 14);
                c.batteryPercentSize = clamp(bat.optInt("percentSize", c.batteryPercentSize), 7, 20);
                c.batteryPercentSpacing = clamp(bat.optInt("percentSpacing", c.batteryPercentSpacing), 0, 24);
                c.batteryPercentColor = parseColor(bat.optString("percentColor", ""), c.batteryPercentColor);
                c.batteryChargeIconSize = clamp(bat.optInt("chargeIconSize", c.batteryChargeIconSize), 50, 160);
                c.batteryChargeIconColor = parseColor(bat.optString("chargeIconColor", ""), c.batteryChargeIconColor);
                c.batteryHidePercentSign = bat.optBoolean("hidePercentSign", c.batteryHidePercentSign);
                c.batteryColor20 = parseColor(bat.optString("color20", ""), c.batteryColor20);
                c.batteryColor40 = parseColor(bat.optString("color40", ""), c.batteryColor40);
                c.batteryColor60 = parseColor(bat.optString("color60", ""), c.batteryColor60);
                c.batteryColor80 = parseColor(bat.optString("color80", ""), c.batteryColor80);
                c.batteryColor100 = parseColor(bat.optString("color100", ""), c.batteryColor100);
                c.batteryInsideTextColor = parseColor(bat.optString("insideTextColor", ""), c.batteryInsideTextColor);
            }

            JSONObject clk = root.optJSONObject("clock");
            if (clk != null) {
                c.clockShow = clk.optBoolean("show", c.clockShow);
                c.clockSize = clamp(clk.optInt("size", c.clockSize), 8, 24);
                c.clockSpacing = clamp(clk.optInt("spacing", c.clockSpacing), 0, 30);
                c.clockColor = parseColor(clk.optString("color", ""), c.clockColor);
                c.clockGradient = clk.optBoolean("gradient", c.clockGradient);
                c.clockColor2 = parseColor(clk.optString("color2", ""), c.clockColor2);
                c.clockGradientAngle = clk.optString("gradientAngle", c.clockGradientAngle);
                c.clockFont = clk.optString("font", clk.optBoolean("bold", true) ? "bold" : "default");
                c.clockShowSeconds = clk.optBoolean("showSeconds", c.clockShowSeconds);
                c.clock24h = clk.optBoolean("format24h", c.clock24h);
                c.clockLeadingZero = clk.optBoolean("leadingZero", c.clockLeadingZero);
                c.clockBlinkingColon = clk.optBoolean("blinkingColon", c.clockBlinkingColon);
                c.clockDigitsAnim = clk.optString("digitsAnim", c.clockDigitsAnim);
                c.clockOffsetY = clamp(clk.optInt("offsetY", c.clockOffsetY), -20, 20);
            }

            JSONObject dt = root.optJSONObject("date");
            if (dt != null) {
                c.dateShow = dt.optBoolean("show", c.dateShow);
                c.dateColor = parseColor(dt.optString("color", ""), c.dateColor);
                c.dateSize = clamp(dt.optInt("size", c.dateSize), 7, 18);
                c.dateSpacing = clamp(dt.optInt("spacing", c.dateSpacing), 0, 30);
                c.dateOffsetY = clamp(dt.optInt("offsetY", c.dateOffsetY), -14, 14);
                c.dateFont = dt.optString("font", dt.optBoolean("bold", false) ? "bold" : "default");
                c.dateCustomFormatEnabled = dt.optBoolean("customFormatEnabled", c.dateCustomFormatEnabled);
                c.dateFormat = dt.optString("format", c.dateFormat);
                c.dateShowLunar = dt.optBoolean("showLunar", c.dateShowLunar);
                c.dateLunarFormat = dt.optString("lunarFormat", c.dateLunarFormat);
            }

            JSONObject ns = root.optJSONObject("netspeed");
            if (ns != null) {
                c.netspeedStyle = ns.optString("style", c.netspeedStyle);
                c.netspeedShowArrows = ns.optBoolean("showArrows", c.netspeedShowArrows);
                c.netspeedUnitStyle = ns.optString("unitStyle", c.netspeedUnitStyle);
                c.netspeedHideThresholdKb = clamp(ns.optInt("hideThresholdKb", c.netspeedHideThresholdKb), 0, 200);
                c.netspeedSize = clamp(ns.optInt("size", c.netspeedSize), 6, 18);
                c.netspeedSpacing = clamp(ns.optInt("spacing", c.netspeedSpacing), 0, 30);
                c.netspeedOffsetY = clamp(ns.optInt("offsetY", c.netspeedOffsetY), -14, 14);
                c.netspeedVerticalHeight = clamp(ns.optInt("verticalHeight", c.netspeedVerticalHeight), 10, 100);
                c.netspeedColor = parseColor(ns.optString("color", ""), c.netspeedColor);
                c.netspeedUpColor = parseColor(ns.optString("upColor", ""), c.netspeedUpColor);
                c.netspeedDownColor = parseColor(ns.optString("downColor", ""), c.netspeedDownColor);
                c.netspeedIntervalMs = clamp(ns.optInt("intervalMs", c.netspeedIntervalMs), 500, 5000);
                c.netspeedHideZero = ns.optBoolean("hideZero", c.netspeedHideZero);
                c.netspeedFont = ns.optString("font", ns.optBoolean("bold", false) ? "bold" : "default");
            }

            JSONObject wt = root.optJSONObject("weather");
            if (wt != null) {
                c.weatherShow = wt.optBoolean("show", c.weatherShow);
                c.weatherAutoSync = wt.optBoolean("autoSync", c.weatherAutoSync);
                c.weatherSource = wt.optString("source", c.weatherSource);
                c.weatherCity = wt.optString("city", c.weatherCity);
                c.weatherLat = wt.optDouble("lat", c.weatherLat);
                c.weatherLon = wt.optDouble("lon", c.weatherLon);
                c.weatherCachedCity = wt.optString("cachedCity", c.weatherCachedCity);
                c.weatherUnit = wt.optString("unit", c.weatherUnit);
                c.weatherShowIcon = wt.optBoolean("showIcon", c.weatherShowIcon);
                c.weatherShowCondition = wt.optBoolean("showCondition", c.weatherShowCondition);
                c.weatherSyncIntervalMin = clamp(wt.optInt("syncIntervalMin", c.weatherSyncIntervalMin), 10, 180);
                c.weatherAnimEnabled = wt.optBoolean("animEnabled", c.weatherAnimEnabled);
                c.weatherAnimStyle = wt.optString("animStyle", c.weatherAnimStyle);
                c.weatherAnimOpacity = clamp(wt.optInt("animOpacity", c.weatherAnimOpacity), 25, 100);
                c.weatherAnimIntensity = clamp(wt.optInt("animIntensity", c.weatherAnimIntensity), 40, 150);
                c.weatherAnimFps = clamp(wt.optInt("animFps", c.weatherAnimFps), 12, 30);
                c.weatherColor = parseColor(wt.optString("color", ""), c.weatherColor);
                c.weatherSize = clamp(wt.optInt("size", c.weatherSize), 7, 18);
                c.weatherSpacing = clamp(wt.optInt("spacing", c.weatherSpacing), 0, 30);
                c.weatherOffsetY = clamp(wt.optInt("offsetY", c.weatherOffsetY), -14, 14);
                c.weatherText = wt.optString("text", c.weatherText);
                c.weatherIcon = wt.optString("icon", c.weatherIcon);
                c.weatherFont = wt.optString("font", c.weatherFont);
            }

            JSONObject ti = root.optJSONObject("tempInfo");
            if (ti != null) {
                c.tempInfoShow = ti.optBoolean("show", c.tempInfoShow);
                c.tempInfoBattery = ti.optBoolean("batteryTemp", c.tempInfoBattery);
                c.tempInfoCpu = ti.optBoolean("cpuTemp", c.tempInfoCpu);
                if (ti.has("batteryLabel")) {
                    c.tempInfoBatteryLabel = ti.optString("batteryLabel", c.tempInfoBatteryLabel);
                } else if (ti.has("showLabel") && !ti.optBoolean("showLabel", true)) {
                    c.tempInfoBatteryLabel = "";
                }
                if (ti.has("cpuLabel")) {
                    c.tempInfoCpuLabel = ti.optString("cpuLabel", c.tempInfoCpuLabel);
                } else if (ti.has("showLabel") && !ti.optBoolean("showLabel", true)) {
                    c.tempInfoCpuLabel = "";
                }
                c.tempInfoUnit = ti.optString("unit", c.tempInfoUnit);
                c.tempInfoBatteryDecimal = ti.optBoolean("batteryDecimal", c.tempInfoBatteryDecimal);
                c.tempInfoTwoRows = ti.optBoolean("twoRows", c.tempInfoTwoRows);
                c.tempInfoLineSpacing = clamp(ti.optInt("lineSpacing", c.tempInfoLineSpacing), 60, 130);
                c.tempInfoSize = clamp(ti.optInt("size", c.tempInfoSize), 6, 16);
                c.tempInfoBold = ti.optBoolean("bold", c.tempInfoBold);
                c.tempInfoSpacing = clamp(ti.optInt("spacing", c.tempInfoSpacing), 0, 16);
                c.tempInfoOffsetY = clamp(ti.optInt("offsetY", c.tempInfoOffsetY), -14, 14);
                c.tempInfoColor = parseColor(ti.optString("color", ""), c.tempInfoColor);
                c.tempInfoBatteryColor = parseColor(ti.optString("batteryColor", ""), c.tempInfoBatteryColor);
                c.tempInfoCpuColor = parseColor(ti.optString("cpuColor", ""), c.tempInfoCpuColor);
                c.tempInfoDynamicColor = ti.optBoolean("dynamicColor", c.tempInfoDynamicColor);
            }

            JSONObject pi = root.optJSONObject("powerInfo");
            if (pi != null) {
                c.powerInfoShow = pi.optBoolean("show", c.powerInfoShow);
                c.powerInfoCurrent = pi.optBoolean("current", c.powerInfoCurrent);
                c.powerInfoWatt = pi.optBoolean("watt", c.powerInfoWatt);
                c.powerInfoCurrentUnit = pi.optString("currentUnit", c.powerInfoCurrentUnit);
                c.powerInfoWattUnit = pi.optString("wattUnit", c.powerInfoWattUnit);
                c.powerInfoShowSign = pi.optBoolean("showSign", c.powerInfoShowSign);
                c.powerInfoWattDecimal = pi.optBoolean("wattDecimal", c.powerInfoWattDecimal);
                c.powerInfoChargingOnly = pi.optBoolean("chargingOnly", c.powerInfoChargingOnly);
                c.powerInfoTwoRows = pi.optBoolean("twoRows", c.powerInfoTwoRows);
                c.powerInfoLineSpacing = clamp(pi.optInt("lineSpacing", c.powerInfoLineSpacing), 60, 130);
                c.powerInfoSize = clamp(pi.optInt("size", c.powerInfoSize), 6, 16);
                c.powerInfoBold = pi.optBoolean("bold", c.powerInfoBold);
                c.powerInfoSpacing = clamp(pi.optInt("spacing", c.powerInfoSpacing), 0, 16);
                c.powerInfoOffsetY = clamp(pi.optInt("offsetY", c.powerInfoOffsetY), -14, 14);
                c.powerInfoColor = parseColor(pi.optString("color", ""), c.powerInfoColor);
                c.powerInfoCurrentColor = parseColor(pi.optString("currentColor", ""), c.powerInfoCurrentColor);
                c.powerInfoWattColor = parseColor(pi.optString("wattColor", ""), c.powerInfoWattColor);
                c.powerInfoDynamicColor = pi.optBoolean("dynamicColor", c.powerInfoDynamicColor);
            }

            JSONObject sy = root.optJSONObject("sysInfo");
            if (sy != null) {
                c.sysInfoShow = sy.optBoolean("show", c.sysInfoShow);
                c.sysInfoRam = sy.optBoolean("ram", c.sysInfoRam);
                c.sysInfoRamMode = sy.optString("ramMode", c.sysInfoRamMode);
                c.sysInfoHz = sy.optBoolean("hz", c.sysInfoHz);
                c.sysInfoTwoRows = sy.optBoolean("twoRows", c.sysInfoTwoRows);
                c.sysInfoLineSpacing = clamp(sy.optInt("lineSpacing", c.sysInfoLineSpacing), 60, 130);
                c.sysInfoSize = clamp(sy.optInt("size", c.sysInfoSize), 6, 16);
                c.sysInfoBold = sy.optBoolean("bold", c.sysInfoBold);
                c.sysInfoSpacing = clamp(sy.optInt("spacing", c.sysInfoSpacing), 0, 16);
                c.sysInfoOffsetY = clamp(sy.optInt("offsetY", c.sysInfoOffsetY), -14, 14);
                c.sysInfoColor = parseColor(sy.optString("color", ""), c.sysInfoColor);
                c.sysInfoRamColor = parseColor(sy.optString("ramColor", ""), c.sysInfoRamColor);
                c.sysInfoHzColor = parseColor(sy.optString("hzColor", ""), c.sysInfoHzColor);
            }

            JSONObject ct = root.optJSONObject("customText");
            if (ct != null) {
                c.customTextShow = ct.optBoolean("show", c.customTextShow);
                c.customTextValue = ct.optString("text", c.customTextValue);
                c.customTextSize = clamp(ct.optInt("size", c.customTextSize), 6, 20);
                c.customTextFont = ct.optString("font", c.customTextFont);
                c.customTextColor = parseColor(ct.optString("color", ""), c.customTextColor);
                c.customTextGradient = ct.optBoolean("gradient", c.customTextGradient);
                c.customTextColor2 = parseColor(ct.optString("color2", ""), c.customTextColor2);
                c.customTextSpacing = clamp(ct.optInt("spacing", c.customTextSpacing), 0, 24);
                c.customTextOffsetY = clamp(ct.optInt("offsetY", c.customTextOffsetY), -14, 14);
            }

            JSONObject sty = root.optJSONObject("style");
            if (sty != null) {
                c.styleTextShadow = sty.optBoolean("textShadow", c.styleTextShadow);
                c.styleShadowStrength = clamp(sty.optInt("shadowStrength", c.styleShadowStrength), 20, 100);
                c.styleSmartContrast = sty.optBoolean("smartContrast", c.styleSmartContrast);
            }

            JSONObject ges = root.optJSONObject("gestures");
            if (ges != null) {
                c.gestureSlideAction = ges.optString("slideAction", c.gestureSlideAction);
                c.gestureDoubleTap = ges.optString("doubleTap", c.gestureDoubleTap);
                c.gestureLongPress = ges.optString("longPress", c.gestureLongPress);
            }

            JSONObject sys = root.optJSONObject("system");
            if (sys != null) {
                c.systemHideGesturePill = sys.optBoolean("hideGesturePill", c.systemHideGesturePill);
                c.systemReclaimGestureSpace = sys.optBoolean("reclaimGestureSpace", c.systemReclaimGestureSpace);
                c.systemGesturePillAlpha = clamp(sys.optInt("gesturePillAlpha", c.systemGesturePillAlpha), 0, 100);
            }

            JSONObject nf = root.optJSONObject("notifications");
            if (nf != null) {
                c.notifReverseOrder = nf.optBoolean("reverseOrder", c.notifReverseOrder);
                c.notifColored = nf.optBoolean("colored", c.notifColored);
                c.notifColor = parseColor(nf.optString("color", ""), c.notifColor);
                c.notifSize = clamp(nf.optInt("size", c.notifSize), 50, 160);
                c.notifScale = clamp(nf.optInt("scale", c.notifScale), 50, 160);
                c.notifSpacing = clamp(nf.optInt("spacing", c.notifSpacing), 0, 20);
                c.notifOffsetY = clamp(nf.optInt("offsetY", c.notifOffsetY), -14, 14);
            }

            JSONObject si = root.optJSONObject("statusIcons");
            if (si != null) {
                c.statusIconsColor = parseColor(si.optString("color", ""), c.statusIconsColor);
                c.statusIconsSize = clamp(si.optInt("size", c.statusIconsSize), 50, 160);
                c.statusIconsScale = clamp(si.optInt("scale", c.statusIconsScale), 50, 160);
                c.statusIconsSpacing = clamp(si.optInt("spacing", c.statusIconsSpacing), -6, 16);
                c.statusIconsOffsetY = clamp(si.optInt("offsetY", c.statusIconsOffsetY), -14, 14);
                c.hideAlarm = si.optBoolean("hideAlarm", c.hideAlarm);
                c.hideBluetooth = si.optBoolean("hideBluetooth", c.hideBluetooth);
                c.showBtBattery = si.optBoolean("showBtBattery", c.showBtBattery);
                c.btBatteryStyle = si.optString("btBatteryStyle", c.btBatteryStyle);
                c.btBatteryDynamicColor = si.optBoolean("btBatteryDynamicColor", c.btBatteryDynamicColor);
                c.btBatteryColor = parseColor(si.optString("btBatteryColor", ""), c.btBatteryColor);
                c.hideNfc = si.optBoolean("hideNfc", c.hideNfc);
                c.hideVpn = si.optBoolean("hideVpn", c.hideVpn);
                c.hideHeadset = si.optBoolean("hideHeadset", c.hideHeadset);
                c.hideMute = si.optBoolean("hideMute", c.hideMute);
                c.hidePrivacyDots = si.optBoolean("hidePrivacyDots", c.hidePrivacyDots);
            }

            JSONObject bg = root.optJSONObject("iconBg");
            if (bg != null) {
                c.iconBgEnabled = bg.optBoolean("enabled", c.iconBgEnabled);
                c.iconBgColor = parseColor(bg.optString("color", ""), c.iconBgColor);
                c.iconBgCornerRadius = clamp(bg.optInt("cornerRadius", c.iconBgCornerRadius), 0, 30);
            }

            JSONObject isl = root.optJSONObject("island");
            if (isl != null) {
                c.islandScale = clamp(isl.optInt("scale", c.islandScale), 50, 150);
                c.islandOffsetY = clamp(isl.optInt("offsetY", c.islandOffsetY), -30, 30);
                c.islandMode = isl.optString("mode", c.islandMode);
                c.islandApplySides = isl.optString("applySides", c.islandApplySides);
                c.islandAutoDetectWidth = isl.optBoolean("autoDetectWidth", c.islandAutoDetectWidth);
                c.islandWidthPct = clamp(isl.optInt("widthPct", c.islandWidthPct), 18, 68);
                c.islandExtraGap = clamp(isl.optInt("extraGap", c.islandExtraGap), -4, 20);
                c.islandRow3Scale = clamp(isl.optInt("row3Scale", c.islandRow3Scale), 55, 115);
                c.islandHeightPx = clamp(isl.optInt("heightPx", c.islandHeightPx), 0, 190);
                c.islandCompactSingleLine = isl.optBoolean("compactSingleLine", c.islandCompactSingleLine);
                c.islandAutoCollapseEmpty = isl.optBoolean("autoCollapseEmpty", c.islandAutoCollapseEmpty);
                c.islandAnimEnabled = isl.optBoolean("animEnabled", c.islandAnimEnabled);
                c.islandKeepIcons = isl.optBoolean("keepIcons", c.islandKeepIcons);
                c.islandIndependentConfig = isl.optBoolean("independentConfig", c.islandIndependentConfig);
                c.islandMarginTop = clamp(isl.optInt("marginTop", c.islandMarginTop), 0, 24);
                c.islandMarginBottom = clamp(isl.optInt("marginBottom", c.islandMarginBottom), 0, 24);
                c.islandMarginHoriz = clamp(isl.optInt("marginHoriz", c.islandMarginHoriz), 0, 60);
                c.islandLeftRatio = clamp(isl.optInt("leftRatio", c.islandLeftRatio), 25, 75);
                c.islandRowGap = clamp(isl.optInt("rowGap", c.islandRowGap), -16, 16);
                c.islandSlotGap = clamp(isl.optInt("slotGap", c.islandSlotGap), 0, 12);
                c.islandRow1MarginLeft = clamp(isl.optInt("row1MarginLeft", c.islandRow1MarginLeft), 0, 60);
                c.islandRow1MarginRight = clamp(isl.optInt("row1MarginRight", c.islandRow1MarginRight), 0, 60);
                c.islandRow2MarginLeft = clamp(isl.optInt("row2MarginLeft", c.islandRow2MarginLeft), 0, 60);
                c.islandRow2MarginRight = clamp(isl.optInt("row2MarginRight", c.islandRow2MarginRight), 0, 60);
                c.islandRow3MarginLeft = clamp(isl.optInt("row3MarginLeft", c.islandRow3MarginLeft), 0, 60);
                c.islandRow3MarginRight = clamp(isl.optInt("row3MarginRight", c.islandRow3MarginRight), 0, 60);
                c.islandRow1OffsetY = clamp(isl.optInt("row1OffsetY", c.islandRow1OffsetY), -16, 16);
                c.islandRow2OffsetY = clamp(isl.optInt("row2OffsetY", c.islandRow2OffsetY), -16, 16);
                c.islandRow3OffsetY = clamp(isl.optInt("row3OffsetY", c.islandRow3OffsetY), -16, 16);
                JSONObject l3 = isl.optJSONObject("layout3");
                if (l3 != null) {
                    c.islandRow1Left = readStringList(l3.optJSONArray("row1Left"), c.islandRow1Left);
                    c.islandRow2Left = readStringList(l3.optJSONArray("row2Left"), c.islandRow2Left);
                    c.islandRow3Left = readStringList(l3.optJSONArray("row3Left"), c.islandRow3Left);
                    c.islandRow1Right = readStringList(l3.optJSONArray("row1Right"), c.islandRow1Right);
                    c.islandRow2Right = readStringList(l3.optJSONArray("row2Right"), c.islandRow2Right);
                    c.islandRow3Right = readStringList(l3.optJSONArray("row3Right"), c.islandRow3Right);
                }
                if (parseSubProfiles) {
                    JSONObject p3 = isl.optJSONObject("profile3");
                    if (p3 != null) {
                        JSONObject merged = new JSONObject();
                        merged.put("enabled", root.optBoolean("enabled", true));
                        if (root.has("dualRow")) merged.put("dualRow", root.optJSONObject("dualRow"));
                        if (root.has("layout")) merged.put("layout", root.optJSONObject("layout"));
                        if (root.has("island")) merged.put("island", isl);
                        for (String sec : PROFILE3_SECTIONS) {
                            JSONObject baseSec = root.optJSONObject(sec);
                            JSONObject overSec = p3.optJSONObject(sec);
                            if (baseSec != null || overSec != null) {
                                merged.put(sec, mergeSection(baseSec, overSec));
                            }
                        }
                        c.threeRowConfig = fromJsonObject(merged, false);
                    }
                }
            }

            JSONObject land = root.optJSONObject("landscape");
            if (land != null) {
                if (land.has("mode")) {
                    c.landscapeMode = land.optString("mode", c.landscapeMode);
                }
                c.landscapeDualRow = land.optBoolean("dualRow", c.landscapeDualRow);
                c.landscapeIndependentConfig = land.optBoolean("independentConfig", c.landscapeIndependentConfig);
                c.landscapeCutoutAvoid = land.optBoolean("cutoutAvoid", c.landscapeCutoutAvoid);
                c.landscapeAllowIsland3Row = land.optBoolean("allowIsland3Row", c.landscapeAllowIsland3Row);
                c.landscapeHeightPx = clamp(land.optInt("heightPx", c.landscapeHeightPx), 0, 160);
                c.landscapeScale = clamp(land.optInt("scale", c.landscapeScale), 65, 125);
                c.landscapeMarginTop = clamp(land.optInt("marginTop", c.landscapeMarginTop), 0, 30);
                c.landscapeMarginBottom = clamp(land.optInt("marginBottom", c.landscapeMarginBottom), 0, 30);
                c.landscapeMarginHoriz = clamp(land.optInt("marginHoriz", c.landscapeMarginHoriz), 0, 60);
                c.landscapeRow1MarginLeft = clamp(land.optInt("row1MarginLeft", c.landscapeRow1MarginLeft), 0, 80);
                c.landscapeRow1MarginRight = clamp(land.optInt("row1MarginRight", c.landscapeRow1MarginRight), 0, 80);
                c.landscapeRow2MarginLeft = clamp(land.optInt("row2MarginLeft", c.landscapeRow2MarginLeft), 0, 80);
                c.landscapeRow2MarginRight = clamp(land.optInt("row2MarginRight", c.landscapeRow2MarginRight), 0, 80);
                c.landscapeRow1OffsetY = clamp(land.optInt("row1OffsetY", c.landscapeRow1OffsetY), -24, 24);
                c.landscapeRow2OffsetY = clamp(land.optInt("row2OffsetY", c.landscapeRow2OffsetY), -24, 24);
                c.landscapeRowGap = clamp(land.optInt("rowGap", c.landscapeRowGap), -24, 32);
                c.landscapeSlotGap = clamp(land.optInt("slotGap", c.landscapeSlotGap), 0, 16);
                c.landscapeLeftRatio = clamp(land.optInt("leftRatio", c.landscapeLeftRatio), 25, 75);
                c.landscapeAutoCollapseLeft = land.optBoolean("autoCollapseLeft", c.landscapeAutoCollapseLeft);
                c.landscapeAutoCollapseRight = land.optBoolean("autoCollapseRight", c.landscapeAutoCollapseRight);
                JSONObject lLy = land.optJSONObject("layout");
                if (lLy != null) {
                    c.landscapeTopLeft = readStringList(lLy.optJSONArray("topLeft"), c.landscapeTopLeft);
                    c.landscapeBottomLeft = readStringList(lLy.optJSONArray("bottomLeft"), c.landscapeBottomLeft);
                    c.landscapeTopRight = readStringList(lLy.optJSONArray("topRight"), c.landscapeTopRight);
                    c.landscapeBottomRight = readStringList(lLy.optJSONArray("bottomRight"), c.landscapeBottomRight);
                    c.landscapeCenter = readStringList(lLy.optJSONArray("center"), c.landscapeCenter);
                }
                if (parseSubProfiles) {
                    JSONObject lp = land.optJSONObject("profile");
                    if (lp != null) {
                        JSONObject merged = new JSONObject();
                        merged.put("enabled", root.optBoolean("enabled", true));
                        if (root.has("dualRow")) merged.put("dualRow", root.optJSONObject("dualRow"));
                        if (root.has("layout")) merged.put("layout", root.optJSONObject("layout"));
                        if (root.has("island")) merged.put("island", root.optJSONObject("island"));
                        merged.put("landscape", land);
                        for (String sec : PROFILE3_SECTIONS) {
                            JSONObject baseSec = root.optJSONObject(sec);
                            JSONObject overSec = lp.optJSONObject(sec);
                            if (baseSec != null || overSec != null) {
                                merged.put(sec, mergeSection(baseSec, overSec));
                            }
                        }
                        c.landscapeConfig = fromJsonObject(merged, false);
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        if (parseSubProfiles) {
            if (c.threeRowConfig == null) c.threeRowConfig = c;
            if (c.landscapeConfig == null) c.landscapeConfig = c;
        }
        return c;
    }

    private static JSONObject mergeSection(JSONObject base, JSONObject override) {
        JSONObject out = new JSONObject();
        try {
            if (base != null) {
                Iterator<String> it = base.keys();
                while (it.hasNext()) {
                    String k = it.next();
                    out.put(k, base.get(k));
                }
            }
            if (override != null) {
                Iterator<String> it = override.keys();
                while (it.hasNext()) {
                    String k = it.next();
                    out.put(k, override.get(k));
                }
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    private static List<String> readStringList(JSONArray arr, List<String> fallback) {
        if (arr == null) return fallback;
        List<String> out = new ArrayList<>();
        for (int i = 0; i < arr.length(); i++) {
            String v = arr.optString(i, "");
            if ("device_info".equals(v)) {
                out.add("temp_info");
                out.add("power_info");
            } else if (!v.isEmpty()) {
                out.add(v);
            }
        }
        return out;
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    public static int parseColor(String hex, int fallback) {
        if (hex == null || hex.trim().isEmpty()) return fallback;
        String s = hex.trim();
        if (s.equalsIgnoreCase("auto") || s.equalsIgnoreCase("#00000000") || s.equalsIgnoreCase("00000000")) return 0;
        try {
            if (!s.startsWith("#")) s = "#" + s;
            return Color.parseColor(s);
        } catch (Throwable ignored) {
            return fallback;
        }
    }
}
