const CFG_PATH = "/data/adb/hyperstatusbar/config.json";
const PRESETS_PATH = "/data/adb/hyperstatusbar/presets.json";
const BACKUP_PATH = "/sdcard/Download/HyperStatusBar_backup.json";
const TMP_PATH = "/data/local/tmp/hyperstatusbar_config.json";
const DEFAULT_PATH = "/data/adb/modules/hyperstatusbar/config.default.json";

const ALL_TILES = [
  { id: "clock", icon: "🕒", short: "Giờ", color: "#2196F3" },
  { id: "date", icon: "📅", short: "Ngày", color: "#FF9800" },
  { id: "notifications", icon: "🔔", short: "TB", color: "#4CAF50" },
  { id: "weather", icon: "☀", short: "T.Tiết", color: "#F44336" },
  { id: "status_icons", icon: "ᛒ", short: "T.Thái", color: "#9C27B0" },
  { id: "wifi", icon: "📡", short: "WiFi", color: "#00BCD4" },
  { id: "mobile", icon: "📶", short: "Sóng", color: "#3F51B5" },
  { id: "netspeed", icon: "↕", short: "Mạng", color: "#03A9F4" },
  { id: "battery", icon: "🔋", short: "Pin", color: "#00E676" },
  { id: "temp_info", icon: "🌡", short: "Nhiệt", color: "#FF5722" },
  { id: "power_info", icon: "⚡", short: "mA/W", color: "#FFC107" },
  { id: "sys_info", icon: "🧠", short: "RAM/Hz", color: "#00BFA5" },
  { id: "custom_text", icon: "✨", short: "Chữ ký", color: "#E040FB" }
];

const SIGNAL_STYLE_NAMES = {
  ios: "Sóng kép iOS",
  standard: "MIUI 2 hàng",
  thick: "MIUI Dày",
  bars2: "Bậc thang 2 hàng",
  dots: "Chấm tròn 2 hàng"
};

const SWATCH_COLORS = [
  "#FFFFFFFF", "#FF000000", "#FFFF5722", "#FFE91E63", "#FF9C27B0", "#FF3F51B5", "#FF2196F3", "#FF03A9F4",
  "#FF00BCD4", "#FF00E676", "#FF8BC34A", "#FFFFEB3B", "#FFFFC107", "#FFFF9800", "#FFF44336", "#FF90A4AE"
];

const DEFAULT_CONFIG = {
  enabled: true,
  dualRow: {
    enabled: true, showOnLockscreen: true, controlCenterBarMode: "smart", landscapeMode: "auto_single",
    autoCollapseLeft: true, autoCollapseRight: false, autoCollapseMode: "auto",
    collapsedScale: 110, collapsedMargin: -1, autoCollapseAnim: true, animDuration: 320,
    heightPx: 0, marginTop: 0, marginBottom: 2, marginHoriz: 0, marginCorners: 20,
    row1MarginLeft: 18, row1MarginRight: 18, row2MarginLeft: 6, row2MarginRight: 6,
    row1OffsetY: 0, row2OffsetY: 0, collapsedOffsetY: 0, rowGap: 0, slotGap: 2,
    leftRatio: 50, clockSpan2Rows: false, cameraLocation: "center", cameraPosition: "both",
    cameraWidth: 80, showCenterWhenIsland: true
  },
  layout: {
    topLeft: ["clock", "date"],
    bottomLeft: ["notifications"],
    topRight: ["status_icons", "wifi", "mobile", "battery"],
    bottomRight: ["temp_info", "power_info", "netspeed"],
    center: []
  },
  signal: {
    dualRowSignal: true, dualOrder: "sim1_top", style: "ios", scale: 100, offsetY: 0, spacing: 0,
    hideMobileType: false, hideNetTypeOnWifi: false, hideNetTypeWhenDataOff: true,
    typeSimSource: "data", typePosition: "left", typeLteLabel: "4g",
    typeSize: 11, typeBold: true, typeColor: "#00000000", typeGap: 2, typeOffsetY: 0,
    showDbm: false, dbmTwoRows: true, dbmFontSize: 9, dbmColor: "#00000000",
    hideVolte: true, hideVowifi: true, hideWifiActivity: false,
    color: "#00000000", sim2Color: "#00000000", wifiColor: "#00000000", wifiScale: 100, wifiOffsetY: 0, wifiSpacing: 0
  },
  battery: {
    barEnabled: true, barLockscreen: true, barAnimateCharging: true, barStyle: "edge",
    barThickness: 2, barColor: "#FF00E5B0", barChargingColor: "#FF00FF2A", barLowColor: "#FFFF1744",
    barGradient: false, barGradMiddle: "#FFB71C1C", barGradEdge: "#FF00E676", barGradShade: "#FF1B5E20",
    showIcon: true, percentMode: "inside", iconStyle: "default", iconSize: 100, iconScale: 100,
    iconSpacing: 0, offsetY: 0, percentSize: 11, percentSpacing: 2, percentColor: "#00000000",
    chargeIconSize: 100, chargeIconColor: "#00000000", hidePercentSign: true,
    color20: "#FFFF1744", color40: "#FFFF9100", color60: "#00000000", color80: "#00000000",
    color100: "#FF00E676", insideTextColor: "#FF000000"
  },
  clock: {
    show: true, size: 13, spacing: 2, color: "#FF2196F3",
    gradient: false, color2: "#FF64FFDA", gradientAngle: "horiz", font: "bold",
    showSeconds: false, format24h: true, leadingZero: false, blinkingColon: false,
    digitsAnim: "move_down", offsetY: 0
  },
  date: {
    show: true, color: "#00000000", size: 10, spacing: 2, offsetY: 0, font: "default",
    customFormatEnabled: true, format: "EEE d MMM", showLunar: false, lunarFormat: "short"
  },
  netspeed: {
    style: "two_lines", showArrows: true, unitStyle: "short", hideThresholdKb: 1, size: 8, spacing: 2, offsetY: 0, verticalHeight: 45,
    color: "#FF2196F3", upColor: "#00000000", downColor: "#00000000", intervalMs: 1000, hideZero: false, font: "default"
  },
  weather: {
    show: false, autoSync: true, source: "auto", city: "", lat: 0, lon: 0, cachedCity: "",
    unit: "°C", showIcon: true, showCondition: false, syncIntervalMin: 30,
    animEnabled: false, animStyle: "auto", animOpacity: 80, animIntensity: 100, animFps: 24,
    color: "#FFF44336", size: 11, spacing: 2, offsetY: 0, text: "24°C", icon: "", font: "default"
  },
  tempInfo: {
    show: true, batteryTemp: true, cpuTemp: true, batteryLabel: "Pin ", cpuLabel: "CPU ",
    unit: "°C", batteryDecimal: true, twoRows: true, lineSpacing: 88, size: 8, bold: false,
    spacing: 2, offsetY: 0, color: "#00000000", batteryColor: "#00000000", cpuColor: "#00000000", dynamicColor: false
  },
  powerInfo: {
    show: true, current: true, watt: true, currentUnit: "mA", wattUnit: "W",
    showSign: false, wattDecimal: true, chargingOnly: false, twoRows: true, lineSpacing: 88,
    size: 8, bold: false, spacing: 2, offsetY: 0, color: "#00000000", currentColor: "#00000000", wattColor: "#00000000", dynamicColor: false
  },
  sysInfo: {
    show: true, ram: true, ramMode: "used_pct", hz: true, twoRows: true, lineSpacing: 88,
    size: 8, bold: false, spacing: 2, offsetY: 0, color: "#00000000", ramColor: "#00000000", hzColor: "#00000000"
  },
  customText: {
    show: true, text: "⚡ HyperOS", size: 10, font: "bold", color: "#FF00E676",
    gradient: true, color2: "#FF29B6F6", spacing: 2, offsetY: 0
  },
  style: {
    textShadow: false, shadowStrength: 60, smartContrast: false
  },
  gestures: {
    slideAction: "none", doubleTap: "none", longPress: "none"
  },
  system: {
    hideGesturePill: false, reclaimGestureSpace: true, gesturePillAlpha: 0
  },
  notifications: { reverseOrder: false, colored: true, color: "#00000000", size: 100, scale: 100, spacing: 0, offsetY: 0 },
  statusIcons: {
    color: "#00000000", size: 100, scale: 100, spacing: 0, offsetY: 0,
    hideAlarm: false, hideBluetooth: false,
    showBtBattery: true, btBatteryStyle: "strip", btBatteryDynamicColor: true, btBatteryColor: "#00000000",
    hideNfc: false, hideVpn: false,
    hideHeadset: false, hideMute: false, hidePrivacyDots: false
  },
  iconBg: { enabled: false, color: "#66000000", cornerRadius: 10 },
  island: {
    mode: "auto_3row", applySides: "both", autoDetectWidth: true,
    widthPct: 46, extraGap: 3, row3Scale: 82, heightPx: 0,
    compactSingleLine: true, autoCollapseEmpty: true, animEnabled: true, keepIcons: true,
    independentConfig: true,
    marginTop: 1, marginBottom: 1, marginHoriz: 0, leftRatio: 50, rowGap: -2, slotGap: 1,
    row1MarginLeft: 16, row1MarginRight: 16,
    row2MarginLeft: 6, row2MarginRight: 6,
    row3MarginLeft: 2, row3MarginRight: 2,
    row1OffsetY: 0, row2OffsetY: 0, row3OffsetY: 0,
    scale: 100, offsetY: 0,
    layout3: {
      row1Left: ["clock"],
      row2Left: ["date"],
      row3Left: ["notifications"],
      row1Right: ["mobile", "wifi", "battery"],
      row2Right: ["temp_info", "power_info"],
      row3Right: ["netspeed", "status_icons"]
    },
    profile3: {}
  },
  landscape: {
    mode: "custom",
    dualRow: true,
    independentConfig: true,
    cutoutAvoid: false,
    allowIsland3Row: false,
    heightPx: 0,
    scale: 100,
    marginTop: 0,
    marginBottom: 0,
    marginHoriz: 10,
    row1MarginLeft: 8,
    row1MarginRight: 8,
    row2MarginLeft: 6,
    row2MarginRight: 6,
    row1OffsetY: 0,
    row2OffsetY: 0,
    rowGap: 0,
    slotGap: 3,
    leftRatio: 50,
    autoCollapseLeft: true,
    autoCollapseRight: false,
    layout: {
      topLeft: ["clock", "date"],
      bottomLeft: ["notifications"],
      topRight: ["status_icons", "wifi", "mobile", "battery"],
      bottomRight: ["temp_info", "power_info", "netspeed"],
      center: []
    },
    profile: {}
  }
};

const DEFAULT_LANDSCAPE_LAYOUT = {
  topLeft: ["clock", "date"],
  bottomLeft: ["notifications"],
  topRight: ["status_icons", "wifi", "mobile", "battery"],
  bottomRight: ["temp_info", "power_info", "netspeed"],
  center: []
};

const DEFAULT_LAYOUT3 = {
  row1Left: ["clock"],
  row2Left: ["date"],
  row3Left: ["notifications"],
  row1Right: ["mobile", "wifi", "battery"],
  row2Right: ["temp_info", "power_info"],
  row3Right: ["netspeed", "status_icons"]
};

const PROFILE3_SECTIONS = [
  "signal", "battery", "clock", "date", "netspeed", "weather",
  "tempInfo", "powerInfo", "sysInfo", "customText", "style",
  "notifications", "statusIcons", "iconBg"
];
const WEATHER_SYNC_ONLY = new Set([
  "weather.autoSync", "weather.source", "weather.city",
  "weather.syncIntervalMin", "weather.lat", "weather.lon", "weather.cachedCity"
]);

let cfg = structuredClone(DEFAULT_CONFIG);
let editingProfile = "2row"; // "2row" | "3row"
let currentPageId = "home";
let activeColorPath = null;
let activeTile = null;
let activeTile3 = null;
let autoSaveTimer = null;
let pvLightMode = false;
let pvHasNotif = true;
let pvWifiOn = true;
let pvIslandOn = false;
let deviceIslandTestOn = false;
let deviceLandTestOn = false;
let pvColonOn = true;
let pvWeatherRaf = null;
let pvWeatherState = null;

// Dữ liệu thực tế từ máy cho khung xem trước (cập nhật định kỳ khi chạy trong KSU)
const liveStats = {
  batPct: 72,
  charging: true,
  batTemp: "38.2°C",
  cpuTemp: "54°",
  currentMa: "516mA",
  watt: "2.0W",
  ramPct: 74,
  ramFreeGb: 2.9,
  ramUsedGb: 8.6,
  refreshHz: 120,
  weather: {
    valid: false,
    tempC: 24,
    tempExactC: 24,
    conditionType: "sun",
    isNight: false,
    city: "",
    conditionTextVi: "Quang đãng",
    iconEmoji: "☀️",
    sourceName: "",
    updatedAtMs: 0
  }
};

function ksuExec(cmd) {
  return new Promise((resolve) => {
    try {
      if (typeof window.ksu !== "undefined" && typeof window.ksu.exec === "function") {
        const cb = "ksu_cb_" + Date.now() + "_" + Math.floor(Math.random() * 100000);
        window[cb] = (errno, stdout, stderr) => {
          delete window[cb];
          resolve({ errno, stdout: stdout || "", stderr: stderr || "" });
        };
        window.ksu.exec(cmd, "{}", cb);
        return;
      }
    } catch (e) {
      resolve({ errno: -1, stdout: "", stderr: String(e) });
      return;
    }
    resolve({ errno: 0, stdout: "", stderr: "preview" });
  });
}

function showToast(msg) {
  const el = document.getElementById("toast");
  el.textContent = msg;
  el.classList.add("show");
  clearTimeout(window._tt);
  window._tt = setTimeout(() => el.classList.remove("show"), 1800);
}

function getPath(obj, p) {
  return p.split(".").reduce((o, k) => (o ? o[k] : undefined), obj);
}

function setPath(obj, p, val) {
  const parts = p.split(".");
  let cur = obj;
  for (let i = 0; i < parts.length - 1; i++) {
    if (!cur[parts[i]] || typeof cur[parts[i]] !== "object") cur[parts[i]] = {};
    cur = cur[parts[i]];
  }
  cur[parts[parts.length - 1]] = val;
}

function isProfile3Path(p) {
  if (!p || WEATHER_SYNC_ONLY.has(p)) return false;
  const sec = p.split(".")[0];
  return PROFILE3_SECTIONS.includes(sec);
}

function effectivePath(p) {
  if (editingProfile === "3row" && isProfile3Path(p)) {
    return "island.profile3." + p;
  }
  if (editingProfile === "landscape" && isProfile3Path(p)) {
    return "landscape.profile." + p;
  }
  return p;
}

function ensureProfile3() {
  if (!cfg.island) cfg.island = structuredClone(DEFAULT_CONFIG.island);
  if (!cfg.island.profile3 || typeof cfg.island.profile3 !== "object") {
    cfg.island.profile3 = {};
  }
  PROFILE3_SECTIONS.forEach((sec) => {
    const base = cfg[sec] || DEFAULT_CONFIG[sec] || {};
    if (!cfg.island.profile3[sec] || typeof cfg.island.profile3[sec] !== "object") {
      cfg.island.profile3[sec] = structuredClone(base);
    } else {
      cfg.island.profile3[sec] = deepMerge(structuredClone(base), cfg.island.profile3[sec]);
    }
  });
}

function ensureLandscapeProfile() {
  if (!cfg.landscape) cfg.landscape = structuredClone(DEFAULT_CONFIG.landscape);
  if (!cfg.landscape.layout) cfg.landscape.layout = structuredClone(DEFAULT_LANDSCAPE_LAYOUT);
  ["topLeft", "bottomLeft", "topRight", "bottomRight", "center"].forEach((z) => {
    if (!Array.isArray(cfg.landscape.layout[z])) cfg.landscape.layout[z] = [];
  });
  if (!cfg.landscape.profile || typeof cfg.landscape.profile !== "object") {
    cfg.landscape.profile = {};
  }
  PROFILE3_SECTIONS.forEach((sec) => {
    const base = cfg[sec] || DEFAULT_CONFIG[sec] || {};
    if (!cfg.landscape.profile[sec] || typeof cfg.landscape.profile[sec] !== "object") {
      cfg.landscape.profile[sec] = structuredClone(base);
    } else {
      cfg.landscape.profile[sec] = deepMerge(structuredClone(base), cfg.landscape.profile[sec]);
    }
  });
}

function copy2RowTo3Row() {
  if (!cfg.island) cfg.island = structuredClone(DEFAULT_CONFIG.island);
  cfg.island.profile3 = {};
  PROFILE3_SECTIONS.forEach((sec) => {
    cfg.island.profile3[sec] = structuredClone(cfg[sec] || DEFAULT_CONFIG[sec] || {});
  });
}

function reset3RowProfile() {
  if (!cfg.island) cfg.island = structuredClone(DEFAULT_CONFIG.island);
  cfg.island.profile3 = {};
  PROFILE3_SECTIONS.forEach((sec) => {
    cfg.island.profile3[sec] = structuredClone(DEFAULT_CONFIG[sec] || {});
  });
}

function copy2RowToLandscape() {
  ensureLandscapeProfile();
  cfg.landscape.profile = {};
  PROFILE3_SECTIONS.forEach((sec) => {
    cfg.landscape.profile[sec] = structuredClone(cfg[sec] || DEFAULT_CONFIG[sec] || {});
  });
}

function resetLandscapeProfile() {
  const mode = (cfg.landscape && cfg.landscape.mode) || "custom";
  cfg.landscape = structuredClone(DEFAULT_CONFIG.landscape);
  cfg.landscape.mode = mode;
  ensureLandscapeProfile();
}

function getPreviewCfg() {
  if (editingProfile === "landscape") {
    const land = cfg.landscape || DEFAULT_CONFIG.landscape;
    if (land.mode === "custom" && land.independentConfig !== false && land.profile) {
      const merged = { ...cfg };
      PROFILE3_SECTIONS.forEach((sec) => {
        merged[sec] = { ...(cfg[sec] || {}), ...(land.profile[sec] || {}) };
      });
      return merged;
    }
    return cfg;
  }
  const isl = cfg.island || DEFAULT_CONFIG.island;
  const islMode = isl.mode || "auto_3row";
  const want3RowPv = islMode === "always_3row" || (islMode === "auto_3row" && pvIslandOn);
  if (want3RowPv && isl.independentConfig !== false && isl.profile3) {
    const merged = { ...cfg };
    PROFILE3_SECTIONS.forEach((sec) => {
      merged[sec] = { ...(cfg[sec] || {}), ...(isl.profile3[sec] || {}) };
    });
    return merged;
  }
  return cfg;
}

function deepMerge(target, src) {
  if (!src || typeof src !== "object") return target;
  for (const k of Object.keys(src)) {
    if (src[k] && typeof src[k] === "object" && !Array.isArray(src[k])) {
      if (!target[k] || typeof target[k] !== "object") target[k] = {};
      deepMerge(target[k], src[k]);
    } else {
      target[k] = src[k];
    }
  }
  return target;
}

function isAutoColor(hex) {
  return !hex || hex === "auto" || hex === "#00000000" || hex === "00000000";
}

function argbToCss(hex, fallback = null) {
  if (isAutoColor(hex)) return fallback || "transparent";
  const s = hex.replace("#", "");
  if (s.length === 8) {
    const a = parseInt(s.slice(0, 2), 16) / 255;
    const r = parseInt(s.slice(2, 4), 16);
    const g = parseInt(s.slice(4, 6), 16);
    const b = parseInt(s.slice(6, 8), 16);
    return `rgba(${r},${g},${b},${a.toFixed(2)})`;
  }
  return "#" + s;
}

function parseArgb(hex) {
  if (isAutoColor(hex)) return { a: 0, r: 0, g: 0, b: 0 };
  let s = hex.replace("#", "");
  if (s.length === 6) s = "FF" + s;
  if (s.length !== 8) return { a: 255, r: 255, g: 255, b: 255 };
  return {
    a: parseInt(s.slice(0, 2), 16) || 0,
    r: parseInt(s.slice(2, 4), 16) || 0,
    g: parseInt(s.slice(4, 6), 16) || 0,
    b: parseInt(s.slice(6, 8), 16) || 0
  };
}

function toArgbHex(a, r, g, b) {
  const h = (n) => Math.max(0, Math.min(255, n | 0)).toString(16).padStart(2, "0").toUpperCase();
  return "#" + h(a) + h(r) + h(g) + h(b);
}

function scheduleLiveSync(silent = true, demoClock = false, delayMs = 90) {
  renderLivePreview();
  clearTimeout(autoSaveTimer);
  if (delayMs <= 0) {
    saveAndApply(silent, demoClock);
  } else {
    autoSaveTimer = setTimeout(() => saveAndApply(silent, demoClock), delayMs);
  }
}

async function saveAndApply(silent = false, demoClock = false, refreshWeather = false) {
  const jsonStr = JSON.stringify(cfg, null, 2);
  const b64 = btoa(unescape(encodeURIComponent(jsonStr)));
  const extraDemo = demoClock ? " --ez demo_clock true" : "";
  const extraWeather = refreshWeather ? " --ez refresh_weather true" : "";
  const cmd = [
    `mkdir -p /data/adb/hyperstatusbar`,
    `printf '%s' '${b64}' | base64 -d > "${CFG_PATH}"`,
    `chmod 0644 "${CFG_PATH}"`,
    `am broadcast -a com.hyperstatusbar.RELOAD_CONFIG --es config_b64 "${b64}"${extraDemo}${extraWeather} >/dev/null 2>&1`
  ].join(" && ");
  const res = await ksuExec(cmd);
  if (!silent) {
    showToast(res.errno === 0 ? "Đã lưu & áp dụng lên thanh trạng thái!" : "Lỗi lưu cấu hình: " + (res.stderr || res.errno));
  }
}

// ==================== XEM TRƯỚC 1:1 TRỰC QUAN (WYSIWYG) ====================
function fontStyleCss(font) {
  switch (font) {
    case "bold": return "font-weight:700;";
    case "condensed": return "font-family:'Roboto Condensed',sans-serif;font-weight:700;letter-spacing:-0.3px;";
    case "mono": return "font-family:monospace;font-weight:600;";
    case "serif": return "font-family:serif;font-weight:600;";
    case "thin": return "font-weight:300;";
    default: return "font-weight:500;";
  }
}

function formatPreviewClock(c = cfg) {
  const now = new Date();
  let h = now.getHours();
  if (!c.clock.format24h) h = h % 12 || 12;
  const hStr = c.clock.leadingZero ? String(h).padStart(2, "0") : String(h);
  const mStr = String(now.getMinutes()).padStart(2, "0");
  const sStr = String(now.getSeconds()).padStart(2, "0");
  const sep = (c.clock.blinkingColon && !pvColonOn) ? " " : ":";
  return hStr + sep + mStr + (c.clock.showSeconds ? sep + sStr : "");
}

function formatPreviewLunarJs(dateObj, mode) {
  // Exact Ho Ngoc Duc Vietnamese Lunar (UTC+7)
  const PI = Math.PI, TZ = 7;
  const jd = (dd, mm, yy) => {
    const a = Math.floor((14 - mm) / 12), y = yy + 4800 - a, m = mm + 12 * a - 3;
    let j = dd + Math.floor((153 * m + 2) / 5) + 365 * y + Math.floor(y / 4) - Math.floor(y / 100) + Math.floor(y / 400) - 32045;
    if (j < 2299161) j = dd + Math.floor((153 * m + 2) / 5) + 365 * y + Math.floor(y / 4) - 32083;
    return j;
  };
  const nm = (k) => {
    const T = k / 1236.85, T2 = T * T, T3 = T2 * T, dr = PI / 180;
    let J = 2415020.75933 + 29.53058868 * k + 0.0001178 * T2 - 0.000000155 * T3 + 0.00033 * Math.sin((166.56 + 132.87 * T - 0.009173 * T2) * dr);
    const M = 359.2242 + 29.10535608 * k - 0.0000333 * T2 - 0.00000347 * T3;
    const Mp = 306.0253 + 385.81691806 * k + 0.0107306 * T2 + 0.00001236 * T3;
    const F = 21.2964 + 390.67050646 * k - 0.0016528 * T2 - 0.00000239 * T3;
    let C = (0.1734 - 0.000393 * T) * Math.sin(M * dr) + 0.0021 * Math.sin(2 * dr * M) - 0.4068 * Math.sin(Mp * dr) + 0.0161 * Math.sin(dr * 2 * Mp) - 0.0004 * Math.sin(dr * 3 * Mp) + 0.0104 * Math.sin(dr * 2 * F) - 0.0051 * Math.sin(dr * (M + Mp)) - 0.0074 * Math.sin(dr * (M - Mp)) + 0.0004 * Math.sin(dr * (2 * F + M)) - 0.0004 * Math.sin(dr * (2 * F - M)) - 0.0006 * Math.sin(dr * (2 * F + Mp)) + 0.0010 * Math.sin(dr * (2 * F - Mp)) + 0.0005 * Math.sin(dr * (2 * Mp + M));
    const dt = T < -11 ? (0.001 + 0.000839 * T + 0.0002261 * T2 - 0.00000845 * T3 - 0.000000081 * T * T3) : (-0.000278 + 0.000265 * T + 0.000262 * T2);
    return Math.floor(J + C - dt + 0.5 + TZ / 24);
  };
  const sunSec = (dn) => {
    const T = (dn - 0.5 - TZ / 24 - 2451545) / 36525, T2 = T * T, dr = PI / 180;
    const M = 357.52910 + 35999.05030 * T - 0.0001559 * T2 - 0.00000048 * T * T2;
    const L0 = 280.46645 + 36000.76983 * T + 0.0003032 * T2;
    const DL = (1.914600 - 0.004817 * T - 0.000014 * T2) * Math.sin(dr * M) + (0.019993 - 0.000101 * T) * Math.sin(dr * 2 * M) + 0.000290 * Math.sin(dr * 3 * M);
    let L = (L0 + DL) * dr; L -= PI * 2 * Math.floor(L / (PI * 2));
    return Math.floor(L / PI * 6);
  };
  const lm11 = (yy) => {
    const k = Math.floor((jd(31, 12, yy) - 2415021) / 29.530588853);
    let m = nm(k); if (sunSec(m) >= 9) m = nm(k - 1); return m;
  };
  const dn = jd(dateObj.getDate(), dateObj.getMonth() + 1, dateObj.getFullYear());
  const k = Math.floor((dn - 2415021.076998695) / 29.530588853);
  let ms = nm(k + 1); if (ms > dn) ms = nm(k);
  let a11 = lm11(dateObj.getFullYear()), b11 = a11;
  if (a11 >= ms) a11 = lm11(dateObj.getFullYear() - 1); else b11 = lm11(dateObj.getFullYear() + 1);
  const ld = dn - ms + 1, diff = Math.floor((ms - a11) / 29);
  let lm = diff + 11, leap = false;
  if (b11 - a11 > 365) {
    const k0 = Math.floor((a11 - 2415021.076998695) / 29.530588853 + 0.5);
    let last = 0, i = 1, arc = sunSec(nm(k0 + i));
    while (arc !== last && i < 14) { last = arc; i++; arc = sunSec(nm(k0 + i)); }
    if (diff >= i - 1) { lm = diff + 10; if (diff === i - 1) leap = true; }
  }
  if (lm > 12) lm -= 12;
  const dm = `${ld}/${lm}${leap ? "N" : ""}`;
  if (mode === "al") return `(${dm} ÂL)`;
  if (mode === "full") return `${dm} ÂL`;
  return `• ${dm}`;
}

function formatPreviewDate(c = cfg) {
  const now = new Date();
  const daysShort = ["CN", "Th 2", "Th 3", "Th 4", "Th 5", "Th 6", "Th 7"];
  const daysFull = ["Chủ nhật", "Thứ 2", "Thứ 3", "Thứ 4", "Thứ 5", "Thứ 6", "Thứ 7"];
  const d = now.getDate();
  const m = now.getMonth() + 1;
  const y = String(now.getFullYear()).slice(-2);
  const fmt = (c.date.customFormatEnabled && c.date.format) ? c.date.format : "EEE d MMM";
  let out;
  if (fmt.includes("EEEE")) out = `${daysFull[now.getDay()]} ${d} Thg ${m}`;
  else if (fmt.includes("EEE")) out = `${daysShort[now.getDay()]} ${d} Thg ${m}`;
  else if (fmt.includes("yy")) out = `${String(d).padStart(2,"0")}/${String(m).padStart(2,"0")}/${y}`;
  else out = `${String(d).padStart(2,"0")}/${String(m).padStart(2,"0")}`;
  if (c.date.showLunar) out += " " + formatPreviewLunarJs(now, c.date.lunarFormat || "short");
  return out;
}

function buildSignalSvg(baseTint, c = cfg) {
  const sc = (c.signal.scale || 100) / 100;
  // Tách biệt hoàn toàn màu SIM 1, SIM 2 & chữ 5G (không bị dính nhau!)
  const s1Col = argbToCss(c.signal.color, baseTint);
  const s2Col = argbToCss(c.signal.sim2Color, baseTint);
  const typeCol = argbToCss(c.signal.typeColor, baseTint);
  const sim2Top = c.signal.dualOrder === "sim2_top";
  const topCol = sim2Top ? s2Col : s1Col;
  const botCol = sim2Top ? s1Col : s2Col;
  const dimCol = pvLightMode ? "rgba(0,0,0,0.22)" : "rgba(255,255,255,0.28)";
  const st = c.signal.style || "ios";
  const dual = !!c.signal.dualRowSignal;
  const w = (st === "ios" ? 18.0 : 19.5) * sc;
  const h = 13.0 * sc;
  const topLv4 = sim2Top ? 3 : 4, botLv4 = sim2Top ? 4 : 3;
  const topLv5 = sim2Top ? 4 : 5, botLv5 = sim2Top ? 5 : 4;

  let shapes = "";
  if (dual) {
    if (st === "ios") {
      const gap = 1.5 * sc, bw = (w - gap * 3) / 4, r = bw / 2;
      const dotH = Math.max(2.1 * sc, h * 0.18), gapY = 1.5 * sc, topH = h - dotH - gapY;
      const fracs = [0.46, 0.64, 0.82, 1.0];
      for (let i = 0; i < 4; i++) {
        const x = i * (bw + gap);
        const bh = Math.max(bw, topH * fracs[i]);
        shapes += `<rect x="${x.toFixed(1)}" y="${(topH - bh).toFixed(1)}" width="${bw.toFixed(1)}" height="${bh.toFixed(1)}" rx="${r.toFixed(1)}" fill="${i < topLv4 ? topCol : dimCol}"/>`;
        shapes += `<rect x="${x.toFixed(1)}" y="${(topH + gapY).toFixed(1)}" width="${bw.toFixed(1)}" height="${dotH.toFixed(1)}" rx="${(dotH/2).toFixed(1)}" fill="${i < botLv4 ? botCol : dimCol}"/>`;
      }
    } else if (st === "dots") {
      const gap = 1.3 * sc, d = Math.min((w - gap * 4) / 5, (h - 2.0 * sc) / 2), r = d / 2;
      for (let i = 0; i < 5; i++) {
        const cx = i * (d + gap) + r;
        shapes += `<circle cx="${cx.toFixed(1)}" cy="${(h*0.26).toFixed(1)}" r="${r.toFixed(1)}" fill="${i < topLv5 ? topCol : dimCol}"/>`;
        shapes += `<circle cx="${cx.toFixed(1)}" cy="${(h*0.74).toFixed(1)}" r="${r.toFixed(1)}" fill="${i < botLv5 ? botCol : dimCol}"/>`;
      }
    } else if (st === "bars2") {
      const gap = 1.2 * sc, bw = (w - gap * 4) / 5, gapY = 1.5 * sc, rowH = (h - gapY) / 2;
      for (let i = 0; i < 5; i++) {
        const x = i * (bw + gap), bh = Math.max(1.6 * sc, rowH * (0.40 + 0.60 * ((i + 1) / 5)));
        shapes += `<rect x="${x.toFixed(1)}" y="${(rowH - bh).toFixed(1)}" width="${bw.toFixed(1)}" height="${bh.toFixed(1)}" rx="0.8" fill="${i < topLv5 ? topCol : dimCol}"/>`;
        shapes += `<rect x="${x.toFixed(1)}" y="${(h - bh).toFixed(1)}" width="${bw.toFixed(1)}" height="${bh.toFixed(1)}" rx="0.8" fill="${i < botLv5 ? botCol : dimCol}"/>`;
      }
    } else {
      const thick = st === "thick";
      const gap = (thick ? 1.0 : 1.3) * sc, bw = (w - gap * 4) / 5;
      const dashH = Math.max((thick ? 2.4 : 1.9) * sc, h * (thick ? 0.21 : 0.17));
      const gapY = 1.5 * sc, topH = h - dashH - gapY;
      for (let i = 0; i < 5; i++) {
        const x = i * (bw + gap), bh = Math.max(2.0 * sc, topH * (0.36 + 0.64 * ((i + 1) / 5)));
        shapes += `<rect x="${x.toFixed(1)}" y="${(topH - bh).toFixed(1)}" width="${bw.toFixed(1)}" height="${bh.toFixed(1)}" rx="0.9" fill="${i < topLv5 ? topCol : dimCol}"/>`;
        shapes += `<rect x="${x.toFixed(1)}" y="${(topH + gapY).toFixed(1)}" width="${bw.toFixed(1)}" height="${dashH.toFixed(1)}" rx="${(dashH/2).toFixed(1)}" fill="${i < botLv5 ? botCol : dimCol}"/>`;
      }
    }
  } else {
    const cnt = st === "ios" ? 4 : 5;
    const gap = 1.5 * sc, bw = (w - gap * (cnt - 1)) / cnt;
    for (let i = 0; i < cnt; i++) {
      const x = i * (bw + gap), bh = h * (0.34 + 0.66 * ((i + 1) / cnt));
      shapes += `<rect x="${x.toFixed(1)}" y="${(h - bh).toFixed(1)}" width="${bw.toFixed(1)}" height="${bh.toFixed(1)}" rx="${st==='ios'?bw/2:0.9}" fill="${i < cnt-1 ? topCol : dimCol}"/>`;
    }
  }

  const tSz = (c.signal.typeSize || 11) * sc;
  const tGap = (c.signal.typeGap ?? 2) * sc;
  const tDy = (c.signal.typeOffsetY || 0) * 0.5;
  const tWeight = c.signal.typeBold === false ? 500 : 800;
  const typeRight = c.signal.typePosition === "right";
  const hideByWifi = !!c.signal.hideNetTypeOnWifi && pvWifiOn;
  const sampleNetLabel = c.signal.typeLteLabel === "lte"
    ? (c.signal.typeSimSource === "sim2" ? "LTE" : "5G")
    : (c.signal.typeSimSource === "sim2" ? "4G" : "5G");
  const netHtml = (!c.signal.hideMobileType && !hideByWifi)
    ? `<span style="font-size:${tSz.toFixed(1)}px;font-weight:${tWeight};color:${typeCol};${typeRight ? `margin-left:${tGap.toFixed(1)}px` : `margin-right:${tGap.toFixed(1)}px`};line-height:1;letter-spacing:-0.4px;transform:translateY(${tDy}px);">${sampleNetLabel}</span>`
    : "";
  let dbmHtml = "";
  if (c.signal.showDbm) {
    const dc = argbToCss(c.signal.dbmColor, baseTint);
    const fs = c.signal.dbmFontSize || 9;
    dbmHtml = c.signal.dbmTwoRows
      ? `<span class="pv-two-line" style="font-size:${fs}px;color:${dc};margin-left:2px;"><span>${sim2Top ? "-91" : "-85"}</span><span>${sim2Top ? "-85" : "-91"}</span></span>`
      : `<span style="font-size:${fs}px;color:${dc};margin-left:2px;">-85dBm</span>`;
  }
  const dy = (c.signal.offsetY || 0) * 0.5;
  const svgHtml = `<svg width="${w.toFixed(1)}" height="${h.toFixed(1)}" viewBox="0 0 ${w.toFixed(1)} ${h.toFixed(1)}">${shapes}</svg>`;
  return `<span class="pv-item" style="transform:translateY(${dy}px)">${typeRight ? (svgHtml + netHtml) : (netHtml + svgHtml)}${dbmHtml}</span>`;
}

function buildWifiSvg(baseTint, c = cfg) {
  if (!pvWifiOn) return "";
  const sc = (c.signal.wifiScale || 100) / 100;
  const col = argbToCss(c.signal.wifiColor, baseTint);
  const w = 17.0 * sc, h = 13.5 * sc;
  const dy = (c.signal.wifiOffsetY || 0) * 0.5;
  return `<span class="pv-item" style="transform:translateY(${dy}px)"><svg width="${w.toFixed(1)}" height="${h.toFixed(1)}" viewBox="0 0 24 20" fill="none">
    <path d="M2 7.5C7.6 2.5 16.4 2.5 22 7.5" stroke="${col}" stroke-width="2.4" stroke-linecap="round"/>
    <path d="M5.5 11.2C9.2 7.8 14.8 7.8 18.5 11.2" stroke="${col}" stroke-width="2.4" stroke-linecap="round"/>
    <path d="M9 14.8C10.7 13.2 13.3 13.2 15 14.8" stroke="${col}" stroke-width="2.4" stroke-linecap="round"/>
    <circle cx="12" cy="18" r="1.8" fill="${col}"/>
  </svg></span>`;
}

function buildStatusIconsHtml(baseTint, c = cfg) {
  // Mô phỏng 1:1: khi hiện Đảo và tắt "Chống hệ thống tự ẩn icon", HyperOS sẽ tự ẩn cụm icon trạng thái
  if (pvIslandOn && cfg.island && cfg.island.keepIcons === false) return "";
  const sc = ((c.statusIcons.size || 100) / 100) * ((c.statusIcons.scale || 100) / 100);
  const col = argbToCss(c.statusIcons.color, baseTint);
  const dim = Math.round(14.5 * sc);
  const gap = Math.max(-2, Math.round(2 + (c.statusIcons.spacing || 0)));
  const dy = (c.statusIcons.offsetY || 0) * 0.5;
  const icons = [];
  if (!c.statusIcons.hideBluetooth) {
    icons.push(`<svg width="${dim}" height="${dim}" viewBox="0 0 24 24" fill="none"><path d="M6.5 6.5l11 11L12 23V1l5.5 5.5-11 11" stroke="${col}" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"/></svg>`);
  }
  if (c.statusIcons.showBtBattery !== false) {
    const btSt = c.statusIcons.btBatteryStyle || "strip";
    const btDyn = c.statusIcons.btBatteryDynamicColor !== false;
    const btCustom = argbToCss(c.statusIcons.btBatteryColor, col);
    const btFill = btDyn ? "#34D399" : btCustom;
    const btOutline = btDyn ? col : btCustom;
    const btPct = 60;
    const stripW = Math.max(2.6, 3.0 * sc), stripH = Math.round(12.6 * sc);
    const stripSvg = `<svg width="${stripW.toFixed(1)}" height="${stripH}" viewBox="0 0 4 16" fill="none" style="margin-left:-1px;"><rect x="0.5" y="0.5" width="3" height="15" rx="1.5" fill="${btOutline}" fill-opacity="0.30"/><rect x="0.5" y="6.5" width="3" height="9" rx="1.5" fill="${btFill}"/></svg>`;
    const barW = Math.round(7.5 * sc), barH = Math.round(13.2 * sc);
    const barSvg = `<svg width="${barW}" height="${barH}" viewBox="0 0 9 16" fill="none"><rect x="2.7" y="0.4" width="3.6" height="1.5" rx="0.7" fill="${btOutline}"/><rect x="1" y="2.4" width="7" height="12.8" rx="1.8" fill="${btOutline}" fill-opacity="0.18" stroke="${btOutline}" stroke-width="1.35"/><rect x="2.4" y="6.8" width="4.2" height="7.0" rx="0.8" fill="${btFill}"/></svg>`;
    const pctSpan = `<span style="font-size:${(9.6 * sc).toFixed(1)}px;font-weight:800;color:${btDyn ? btFill : btOutline};line-height:1;letter-spacing:-0.3px;">${btPct}%</span>`;
    if (btSt === "pct") {
      icons.push(pctSpan);
    } else if (btSt === "strip_pct") {
      icons.push(`<span style="display:inline-flex;align-items:center;gap:2px;">${stripSvg}${pctSpan}</span>`);
    } else if (btSt === "bar_pct") {
      icons.push(`<span style="display:inline-flex;align-items:center;gap:1.5px;">${barSvg}${pctSpan}</span>`);
    } else if (btSt === "bar") {
      icons.push(barSvg);
    } else {
      icons.push(stripSvg);
    }
  }
  if (!c.statusIcons.hideMute) {
    icons.push(`<svg width="${dim}" height="${dim}" viewBox="0 0 24 24" fill="none"><path d="M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9" stroke="${col}" stroke-width="2"/><path d="M2 2l20 20" stroke="${col}" stroke-width="2.2" stroke-linecap="round"/></svg>`);
  }
  if (!c.statusIcons.hideAlarm) {
    icons.push(`<svg width="${dim}" height="${dim}" viewBox="0 0 24 24" fill="none"><circle cx="12" cy="13" r="8" stroke="${col}" stroke-width="2"/><path d="M12 9v4l2.5 2" stroke="${col}" stroke-width="2" stroke-linecap="round"/></svg>`);
  }
  if (icons.length === 0) return "";
  return `<span class="pv-item" style="gap:${gap}px;transform:translateY(${dy}px)">${icons.join("")}</span>`;
}

function buildBatteryHtml(baseTint, c = cfg) {
  if (!c.battery.showIcon) return "";
  const pct = liveStats.batPct;
  const s = ((c.battery.iconSize || 100) / 100) * ((c.battery.iconScale || 100) / 100);
  const baseCol = argbToCss(c.battery.percentColor, baseTint);
  let fillCol = baseCol;
  if (pct <= 20 && !isAutoColor(c.battery.color20)) fillCol = argbToCss(c.battery.color20);
  else if (pct <= 40 && !isAutoColor(c.battery.color40)) fillCol = argbToCss(c.battery.color40);
  else if (pct <= 60 && !isAutoColor(c.battery.color60)) fillCol = argbToCss(c.battery.color60);
  else if (pct <= 80 && !isAutoColor(c.battery.color80)) fillCol = argbToCss(c.battery.color80);
  else if (!isAutoColor(c.battery.color100)) fillCol = argbToCss(c.battery.color100);

  const mode = c.battery.percentMode || "inside";
  const style = c.battery.iconStyle || "rect";
  const pctStr = pct + (c.battery.hidePercentSign ? "" : "%");
  const boltCol = argbToCss(c.battery.chargeIconColor, baseCol);
  const boltSz = 10 * ((c.battery.chargeIconSize || 100) / 100);
  const boltSvg = liveStats.charging
    ? `<svg width="${(boltSz*0.75).toFixed(1)}" height="${boltSz.toFixed(1)}" viewBox="0 0 10 14" style="margin-left:2px;"><path d="M6.2 0L0 7.8h4.4L3.2 14 10 5.8H5.6z" fill="${boltCol}"/></svg>`
    : "";

  if (mode === "text_only") {
    return `<span class="pv-item" style="font-size:${c.battery.percentSize}px;font-weight:700;color:${fillCol}">${pctStr}${boltSvg}</span>`;
  }

  if (style === "circle") {
    const d = 14 * s, r = 5.5, circ = 2 * Math.PI * r, dash = circ * (pct / 100);
    const outTxt = mode === "outside" ? `<span style="font-size:${c.battery.percentSize}px;font-weight:700;color:${baseCol};margin-left:2px">${pctStr}</span>` : "";
    return `<span class="pv-item"><svg width="${d.toFixed(1)}" height="${d.toFixed(1)}" viewBox="0 0 15 15">
      <circle cx="7.5" cy="7.5" r="${r}" fill="none" stroke="rgba(140,140,140,0.35)" stroke-width="1.8"/>
      <circle cx="7.5" cy="7.5" r="${r}" fill="none" stroke="${fillCol}" stroke-width="1.8" stroke-dasharray="${dash.toFixed(1)} ${circ.toFixed(1)}" transform="rotate(-90 7.5 7.5)"/>
      ${mode === "inside" ? `<text x="7.5" y="10" text-anchor="middle" font-size="6.2" font-weight="800" fill="${baseCol}">${pct}</text>` : ""}
    </svg>${outTxt}${boltSvg}</span>`;
  }

  const batDy = (c.battery.offsetY || 0) * 0.5;
  if (style === "default") {
    const bw = 24.5 * s, bh = 13.0 * s;
    const fillColDef = !isAutoColor(c.battery.percentColor) ? argbToCss(c.battery.percentColor) : (liveStats.charging ? "#34C759" : baseTint);
    const txtColDef = liveStats.charging ? "#FFFFFF" : (pvLightMode ? "#ffffff" : "#000000");
    return `<span class="pv-item" style="transform:translateY(${batDy}px)"><svg width="${(bw+3).toFixed(1)}" height="${bh.toFixed(1)}" viewBox="0 0 ${(bw+3).toFixed(1)} ${bh.toFixed(1)}">
      <rect x="0" y="0" width="${bw.toFixed(1)}" height="${bh.toFixed(1)}" rx="3.4" fill="rgba(140,140,140,0.4)"/>
      <rect x="0" y="0" width="${Math.max(4, bw*(pct/100)).toFixed(1)}" height="${bh.toFixed(1)}" rx="3.4" fill="${fillColDef}"/>
      <rect x="${(bw+0.9).toFixed(1)}" y="${(bh*0.28).toFixed(1)}" width="1.6" height="${(bh*0.44).toFixed(1)}" rx="0.8" fill="${baseTint}"/>
      <text x="${(bw/2).toFixed(1)}" y="${(bh*0.77).toFixed(1)}" text-anchor="middle" font-size="${(9.4*s).toFixed(1)}" font-weight="800" fill="${txtColDef}">${pct}</text>
    </svg>${boltSvg}</span>`;
  }

  const oval = style === "oval";
  const bw = (mode === "inside" ? 26 : 22) * s, bh = 13 * s, rx = oval ? bh / 2 : 3 * s;
  const fw = Math.max(rx, bw * (pct / 100));
  const insideCol = argbToCss(c.battery.insideTextColor, "#000000");
  const nub = oval ? "" : `<rect x="${(bw + 0.8).toFixed(1)}" y="${(bh*0.28).toFixed(1)}" width="1.8" height="${(bh*0.44).toFixed(1)}" rx="0.9" fill="${baseCol}"/>`;
  const svgW = bw + (oval ? 1 : 3.2);

  let body = "";
  if (mode === "inside") {
    body = `<rect x="0" y="0" width="${bw.toFixed(1)}" height="${bh.toFixed(1)}" rx="${rx.toFixed(1)}" fill="rgba(140,140,140,0.38)"/>
      <rect x="0" y="0" width="${fw.toFixed(1)}" height="${bh.toFixed(1)}" rx="${rx.toFixed(1)}" fill="${fillCol}"/>
      <text x="${(bw/2).toFixed(1)}" y="${(bh*0.76).toFixed(1)}" text-anchor="middle" font-size="${Math.min(c.battery.percentSize, 9.8*s).toFixed(1)}" font-weight="800" fill="${insideCol}">${pctStr}</text>`;
  } else {
    body = `<rect x="0.8" y="0.8" width="${(bw-1.6).toFixed(1)}" height="${(bh-1.6).toFixed(1)}" rx="${rx.toFixed(1)}" fill="none" stroke="${baseCol}" stroke-width="1.3"/>
      <rect x="2.2" y="2.2" width="${Math.max(1, (bw-4.4)*(pct/100)).toFixed(1)}" height="${(bh-4.4).toFixed(1)}" rx="1.2" fill="${fillCol}"/>`;
  }

  const outTxt = mode === "outside" ? `<span style="font-size:${c.battery.percentSize}px;font-weight:700;color:${baseCol};margin-left:3px">${pctStr}</span>` : "";
  return `<span class="pv-item"><svg width="${svgW.toFixed(1)}" height="${bh.toFixed(1)}" viewBox="0 0 ${svgW.toFixed(1)} ${bh.toFixed(1)}">${body}${nub}</svg>${outTxt}${boltSvg}</span>`;
}

function buildTempInfoHtml(baseTint, compact1Line = false, c = cfg) {
  if (!c.tempInfo || !c.tempInfo.show) return "";
  const batNum = parseFloat(liveStats.batTemp) || 38.5;
  const cpuNum = parseFloat(liveStats.cpuTemp) || 51;
  const baseCol = argbToCss(c.tempInfo.color, baseTint);
  const dynBat = batNum >= 40 ? "#FF5252" : (batNum >= 36 ? "#FFD54F" : "#00E676");
  const dynCpu = cpuNum >= 65 ? "#FF5252" : (cpuNum >= 52 ? "#FFB74D" : "#00E676");
  const batCol = c.tempInfo.dynamicColor ? dynBat : argbToCss(c.tempInfo.batteryColor, baseCol);
  const cpuCol = c.tempInfo.dynamicColor ? dynCpu : argbToCss(c.tempInfo.cpuColor, baseCol);
  const twoRows = c.tempInfo.twoRows && !compact1Line;
  const fs = compact1Line ? Math.min(c.tempInfo.size || 8, 8.5) : ((twoRows && cfg.dualRow.enabled) ? Math.min(c.tempInfo.size || 8, 9.0) : (c.tempInfo.size || 8));
  const unit = c.tempInfo.unit ?? "°C";
  const fw = c.tempInfo.bold ? 700 : 500;
  const lh = ((c.tempInfo.lineSpacing || 88) / 100 + 0.1).toFixed(2);
  const dy = (c.tempInfo.offsetY || 0) * 0.5;
  const parts = [];
  if (c.tempInfo.batteryTemp) {
    const val = c.tempInfo.batteryDecimal === false ? Math.round(batNum) : batNum.toFixed(1);
    parts.push(`<span style="color:${batCol}">${c.tempInfo.batteryLabel ?? "Pin "}${val}${unit}</span>`);
  }
  if (c.tempInfo.cpuTemp) {
    parts.push(`<span style="color:${cpuCol}">${c.tempInfo.cpuLabel ?? "CPU "}${Math.round(cpuNum)}${unit}</span>`);
  }
  if (parts.length === 0) return "";
  if (!twoRows || parts.length === 1) {
    return `<span class="pv-item" style="font-size:${fs}px;font-weight:${fw};gap:3px;transform:translateY(${dy}px)">${parts.join("")}</span>`;
  }
  return `<span class="pv-two-line" style="font-size:${fs}px;font-weight:${fw};line-height:${lh};transform:translateY(${dy}px)">${parts.join("")}</span>`;
}

function buildPowerInfoHtml(baseTint, compact1Line = false, c = cfg) {
  if (!c.powerInfo || !c.powerInfo.show) return "";
  const wNum = parseFloat(liveStats.watt) || 1.8;
  const baseCol = argbToCss(c.powerInfo.color, baseTint);
  const dynPwr = liveStats.charging
    ? (wNum >= 35 ? "#FFD740" : (wNum >= 15 ? "#00E5FF" : "#69F0AE"))
    : (wNum >= 6.5 ? "#FF7043" : (wNum >= 3.5 ? "#FFD54F" : baseTint));
  const currCol = c.powerInfo.dynamicColor ? dynPwr : argbToCss(c.powerInfo.currentColor, baseCol);
  const wattCol = c.powerInfo.dynamicColor ? dynPwr : argbToCss(c.powerInfo.wattColor, baseCol);
  const twoRows = c.powerInfo.twoRows && !compact1Line;
  const fs = compact1Line ? Math.min(c.powerInfo.size || 8, 8.5) : ((twoRows && cfg.dualRow.enabled) ? Math.min(c.powerInfo.size || 8, 9.0) : (c.powerInfo.size || 8));
  const fw = c.powerInfo.bold ? 700 : 500;
  const lh = ((c.powerInfo.lineSpacing || 88) / 100 + 0.1).toFixed(2);
  const dy = (c.powerInfo.offsetY || 0) * 0.5;
  const sign = c.powerInfo.showSign ? (liveStats.charging ? "+" : "-") : "";
  const parts = [];
  if (c.powerInfo.current) {
    const ma = parseInt(liveStats.currentMa, 10) || 463;
    const cu = c.powerInfo.currentUnit ?? "mA";
    const cStr = cu === "A" ? `${sign}${(ma/1000).toFixed(2)}A` : `${sign}${ma}${cu}`;
    parts.push(`<span style="color:${currCol}">${cStr}</span>`);
  }
  if (c.powerInfo.watt) {
    const wu = c.powerInfo.wattUnit ?? "W";
    const wStr = (c.powerInfo.wattDecimal === false ? Math.round(wNum) : wNum.toFixed(1)) + wu;
    parts.push(`<span style="color:${wattCol}">${wStr}</span>`);
  }
  if (parts.length === 0) return "";
  if (!twoRows || parts.length === 1) {
    return `<span class="pv-item" style="font-size:${fs}px;font-weight:${fw};gap:3px;transform:translateY(${dy}px)">${parts.join("")}</span>`;
  }
  return `<span class="pv-two-line" style="font-size:${fs}px;font-weight:${fw};line-height:${lh};transform:translateY(${dy}px)">${parts.join("")}</span>`;
}

function buildSysInfoHtml(baseTint, compact1Line = false, c = cfg) {
  if (!c.sysInfo || !c.sysInfo.show) return "";
  const baseCol = argbToCss(c.sysInfo.color, baseTint);
  const ramCol = argbToCss(c.sysInfo.ramColor, baseCol);
  const hzCol = argbToCss(c.sysInfo.hzColor, baseCol);
  const twoRows = c.sysInfo.twoRows && !compact1Line;
  const fs = compact1Line ? Math.min(c.sysInfo.size || 8, 8.5) : ((twoRows && cfg.dualRow.enabled) ? Math.min(c.sysInfo.size || 8, 9.0) : (c.sysInfo.size || 8));
  const fw = c.sysInfo.bold ? 700 : 500;
  const lh = ((c.sysInfo.lineSpacing || 88) / 100 + 0.1).toFixed(2);
  const dy = (c.sysInfo.offsetY || 0) * 0.5;
  const parts = [];
  if (c.sysInfo.ram) {
    const rm = c.sysInfo.ramMode || "used_pct";
    const rTxt = rm === "free_gb" ? `${liveStats.ramFreeGb.toFixed(1)}G`
      : (rm === "used_gb" ? `${liveStats.ramUsedGb.toFixed(1)}G` : `RAM ${liveStats.ramPct}%`);
    parts.push(`<span style="color:${ramCol}">${rTxt}</span>`);
  }
  if (c.sysInfo.hz) {
    parts.push(`<span style="color:${hzCol}">${liveStats.refreshHz}Hz</span>`);
  }
  if (parts.length === 0) return "";
  if (!twoRows || parts.length === 1) {
    return `<span class="pv-item" style="font-size:${fs}px;font-weight:${fw};gap:3px;transform:translateY(${dy}px)">${parts.join("")}</span>`;
  }
  return `<span class="pv-two-line" style="font-size:${fs}px;font-weight:${fw};line-height:${lh};transform:translateY(${dy}px)">${parts.join("")}</span>`;
}

function buildCustomTextHtml(baseTint, c = cfg) {
  if (!c.customText || !c.customText.show) return "";
  const txt = (c.customText.text || "").trim();
  if (!txt) return "";
  const safe = txt.replace(/[&<>]/g, (m) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;" }[m]));
  const c1 = argbToCss(c.customText.color, baseTint);
  const c2 = argbToCss(c.customText.color2, c1);
  const dy = (c.customText.offsetY || 0) * 0.5;
  if (c.customText.gradient) {
    return `<span class="pv-item pv-grad-text" style="font-size:${c.customText.size || 10}px;${fontStyleCss(c.customText.font)}background:linear-gradient(90deg,${c1},${c2});transform:translateY(${dy}px)">${safe}</span>`;
  }
  return `<span class="pv-item" style="font-size:${c.customText.size || 10}px;color:${c1};${fontStyleCss(c.customText.font)}transform:translateY(${dy}px)">${safe}</span>`;
}

function renderSlotPreview(slot, baseTint, compact1Line = false, c = cfg) {
  switch (slot) {
    case "clock": {
      if (!c.clock.show) return "";
      const col = argbToCss(c.clock.color, baseTint);
      const dy = (c.clock.offsetY || 0) * 0.5;
      const pad = (c.clock.spacing || 0) * 0.25;
      if (c.clock.gradient) {
        const col2 = argbToCss(c.clock.color2, col);
        const ang = c.clock.gradientAngle || "horiz";
        const bgGrad = ang === "diag" ? `linear-gradient(135deg,${col},${col2})`
          : (ang === "vert" ? `linear-gradient(180deg,${col},${col2})`
          : (ang === "aurora" ? `linear-gradient(110deg,${col},${col2},${col})`
          : `linear-gradient(90deg,${col},${col2})`));
        return `<span class="pv-item pv-clock-el pv-grad-text" style="font-size:${c.clock.size}px;${fontStyleCss(c.clock.font)}background:${bgGrad};transform:translateY(${dy}px);padding:0 ${pad}px;">${formatPreviewClock(c)}</span>`;
      }
      return `<span class="pv-item pv-clock-el" style="font-size:${c.clock.size}px;color:${col};${fontStyleCss(c.clock.font)}transform:translateY(${dy}px);padding:0 ${pad}px;">${formatPreviewClock(c)}</span>`;
    }
    case "date": {
      if (!c.date.show) return "";
      const col = argbToCss(c.date.color, baseTint);
      const dy = (c.date.offsetY || 0) * 0.5;
      const pad = (c.date.spacing || 0) * 0.25;
      return `<span class="pv-item" style="font-size:${c.date.size}px;color:${col};${fontStyleCss(c.date.font)}transform:translateY(${dy}px);padding:0 ${pad}px;">${formatPreviewDate(c)}</span>`;
    }
    case "weather": {
      if (!c.weather.show) return "";
      const col = argbToCss(c.weather.color, baseTint);
      const dy = (c.weather.offsetY || 0) * 0.5;
      let txt = "";
      if (cfg.weather.autoSync && liveStats.weather.valid) {
        const w = liveStats.weather;
        const unit = c.weather.unit ?? "°C";
        const tempStr = unit === "°F" ? (Math.round(w.tempExactC * 9 / 5 + 32) + "°F") : (w.tempC + unit);
        const customIc = (c.weather.icon || "").trim();
        const ic = customIc || (c.weather.showIcon !== false ? w.iconEmoji : "");
        const cond = (c.weather.showCondition && w.conditionTextVi) ? (" " + w.conditionTextVi) : "";
        txt = ((ic ? ic + " " : "") + tempStr + cond).trim();
      } else {
        txt = ((c.weather.icon || "") + " " + (c.weather.text || "24°C")).trim();
      }
      return `<span class="pv-item" style="font-size:${c.weather.size}px;color:${col};${fontStyleCss(c.weather.font)}transform:translateY(${dy}px);">${txt}</span>`;
    }
    case "notifications": {
      if (!pvHasNotif) return "";
      const osHideNotif = pvIslandOn && cfg.island && cfg.island.keepIcons === false;
      const sc = ((c.notifications.size || 100) / 100) * ((c.notifications.scale || 100) / 100);
      const sz = Math.round(13 * sc);
      const colored = c.notifications.colored !== false;
      const monoCol = argbToCss(c.notifications.color, baseTint);
      const list = osHideNotif
        ? [{ bg: "#2196F3", ch: "Z" }]
        : [
            { bg: "#2196F3", ch: "Z" },
            { bg: "#00C853", ch: "M" },
            { bg: "#FF5722", ch: "S" }
          ];
      if (c.notifications.reverseOrder) list.reverse();
      return `<span class="pv-notif-group">${list.map(n =>
        `<span class="pv-notif-dot" style="width:${sz}px;height:${sz}px;background:${colored ? n.bg : monoCol};color:${colored ? '#fff' : (pvLightMode ? '#fff' : '#000')}">${n.ch}</span>`
      ).join("")}</span>`;
    }
    case "status_icons":
      return buildStatusIconsHtml(baseTint, c);
    case "wifi":
      return buildWifiSvg(baseTint, c);
    case "mobile":
      return buildSignalSvg(baseTint, c);
    case "netspeed": {
      if (c.netspeed.style === "none") return "";
      const col = argbToCss(c.netspeed.color, baseTint);
      const upCol = argbToCss(c.netspeed.upColor, col);
      const dnCol = argbToCss(c.netspeed.downColor, col);
      const showArr = c.netspeed.showArrows !== false;
      const upA = showArr ? "▲" : "";
      const dnA = showArr ? "▼" : "";
      const uSt = c.netspeed.unitStyle || "short";
      const kU = uSt === "bytes_sec" ? "KB/s" : (uSt === "per_sec" ? "K/s" : "K");
      const twoLines = c.netspeed.style === "two_lines" && !compact1Line;
      const fs = compact1Line ? Math.min(c.netspeed.size, 8.5) : ((twoLines && cfg.dualRow.enabled) ? Math.min(c.netspeed.size, 8.8) : c.netspeed.size);
      const lh = (0.85 + (c.netspeed.verticalHeight / 100) * 0.35).toFixed(2);
      const dy = (c.netspeed.offsetY || 0) * 0.5;
      if (twoLines) {
        return `<span class="pv-two-line" style="font-size:${fs}px;line-height:${lh};${fontStyleCss(c.netspeed.font)}transform:translateY(${dy}px)"><span style="color:${upCol}">14.4${kU}${upA}</span><span style="color:${dnCol}">15.6${kU}${dnA}</span></span>`;
      }
      if (c.netspeed.style === "one_line_updown") {
        return `<span class="pv-item" style="font-size:${fs}px;gap:3px;${fontStyleCss(c.netspeed.font)}transform:translateY(${dy}px)"><span style="color:${upCol}">14.4${kU}${upA}</span><span style="color:${dnCol}">15.6${kU}${dnA}</span></span>`;
      }
      if (compact1Line && c.netspeed.style === "two_lines") {
        return `<span class="pv-item" style="font-size:${fs}px;color:${dnCol};${fontStyleCss(c.netspeed.font)}transform:translateY(${dy}px)">15.6${kU}${dnA}</span>`;
      }
      return `<span class="pv-item" style="font-size:${fs}px;color:${col};${fontStyleCss(c.netspeed.font)}transform:translateY(${dy}px)">30.0${kU}${dnA}</span>`;
    }
    case "temp_info":
      return buildTempInfoHtml(baseTint, compact1Line, c);
    case "power_info":
      return buildPowerInfoHtml(baseTint, compact1Line, c);
    case "sys_info":
      return buildSysInfoHtml(baseTint, compact1Line, c);
    case "custom_text":
      return buildCustomTextHtml(baseTint, c);
    case "battery":
      return buildBatteryHtml(baseTint, c);
    default:
      return "";
  }
}

function renderLivePreview() {
  const shell = document.getElementById("liveSbShell");
  const content = document.getElementById("pvContent");
  const batBar = document.getElementById("pvBatBar");
  const subInfo = document.getElementById("pvSubInfo");

  shell.className = "live-sb-shell " + (pvLightMode ? "light" : "dark") + (editingProfile === "landscape" ? " land-mode" : "");
  const baseTint = pvLightMode ? "#1b1f26" : "#ffffff";

  const isLandPv = editingProfile === "landscape";
  const land = cfg.landscape || DEFAULT_CONFIG.landscape;
  const isl = cfg.island || DEFAULT_CONFIG.island;
  const islMode = isl.mode || "auto_3row";
  const want3RowPv = !isLandPv && (islMode === "always_3row" || (islMode === "auto_3row" && pvIslandOn));
  const showIslandPill = !isLandPv && pvIslandOn;
  const c = getPreviewCfg();

  // Chiều cao tương đối theo heightPx (hỗ trợ chiều cao riêng cho 3 dòng & Máy ngang)
  const effH = isLandPv
    ? (land.heightPx > 0 ? land.heightPx : 0)
    : ((want3RowPv && isl.heightPx > 0) ? isl.heightPx : cfg.dualRow.heightPx);
  const hPx = effH > 0
    ? Math.max(28, Math.round(effH * 0.38))
    : (isLandPv ? (land.dualRow ? 42 : 34) : (want3RowPv ? 48 : 44));
  shell.style.height = hPx + "px";

  if (isLandPv) {
    const mNames = { custom: land.dualRow ? "Ngang 2 hàng" : "Ngang 1 hàng", auto_single: "Ngang gọn 1H", no_cam_gap: "Ngang 2H dọc", keep: "Ngang như dọc", stock: "Ngang (Gốc)" };
    subInfo.textContent = mNames[land.mode || "custom"] || "Máy ngang";
  } else {
    subInfo.textContent = want3RowPv
      ? (isl.independentConfig !== false ? "3 hàng (Riêng)" : "3 hàng (Đảo)")
      : `${cfg.dualRow.enabled ? "2 hàng" : "1 hàng"}`;
  }

  // Thanh pin trên/dưới
  if (cfg.enabled && c.battery.barEnabled) {
    batBar.style.display = "block";
    batBar.style.height = Math.max(1, c.battery.barThickness) + "px";
    batBar.style.top = c.battery.barStyle === "bottom" ? "auto" : "0";
    batBar.style.bottom = c.battery.barStyle === "bottom" ? "0" : "auto";
    const pct = liveStats.batPct;
    const bg = c.battery.barGradient
      ? `linear-gradient(90deg, ${argbToCss(c.battery.barGradShade)}, ${argbToCss(c.battery.barGradEdge)}, ${argbToCss(c.battery.barGradMiddle)}, ${argbToCss(c.battery.barGradEdge)}, ${argbToCss(c.battery.barGradShade)})`
      : argbToCss(liveStats.charging ? c.battery.barChargingColor : (pct <= 20 ? c.battery.barLowColor : c.battery.barColor));
    batBar.style.background = bg;
    if (c.battery.barStyle === "center") {
      const m = (100 - pct) / 2;
      batBar.style.left = m + "%";
      batBar.style.right = m + "%";
      batBar.style.width = "auto";
    } else {
      batBar.style.left = "0";
      batBar.style.right = "auto";
      batBar.style.width = pct + "%";
    }
  } else {
    batBar.style.display = "none";
  }

  // Tắt hoàn toàn -> báo trạng thái mặc định
  if (!cfg.enabled) {
    content.innerHTML = `<div style="text-align:center;font-size:11px;opacity:0.65;">Đang tắt HyperStatusBar (dùng thanh trạng thái gốc của máy)</div>`;
    stopPreviewWeatherAnim();
    return;
  }

  // Xem trước chế độ Máy ngang chọn Thanh HyperOS gốc
  if (isLandPv && land.mode === "stock") {
    batBar.style.display = "none";
    content.style.padding = "0 12px";
    content.innerHTML = `<div style="text-align:center;font-size:11px;opacity:0.75;">📱 Khi xoay ngang sẽ dùng thanh trạng thái HyperOS gốc</div>`;
    stopPreviewWeatherAnim();
    return;
  }

  // Lề trên/dưới + lề riêng cho từng dòng (Hàng 1 & Hàng 2) + khoảng cách & dịch chuyển dọc
  const useLandCustom = isLandPv && land.mode === "custom";
  const baseH = Math.round((want3RowPv ? (isl.marginHoriz || 0) : (useLandCustom ? (land.marginHoriz ?? 10) : (cfg.dualRow.marginHoriz || 0))) * 0.4);
  const topMVal = want3RowPv ? (isl.marginTop ?? 1) : (useLandCustom ? (land.marginTop || 0) : (cfg.dualRow.marginTop || 0));
  const botMVal = want3RowPv ? (isl.marginBottom ?? 1) : (useLandCustom ? (land.marginBottom || 0) : (cfg.dualRow.marginBottom ?? 2));
  const padTop = Math.round(topMVal * 0.35) + (c.battery.barEnabled && c.battery.barStyle !== "bottom" ? c.battery.barThickness + 1 : 0);
  const padBot = Math.round(botMVal * 0.35) + (c.battery.barEnabled && c.battery.barStyle === "bottom" ? c.battery.barThickness + 1 : 0);
  content.style.padding = `${padTop}px ${baseH}px ${padBot}px ${baseH}px`;
  if (c.style && c.style.textShadow) {
    const a = Math.max(0.18, Math.min(0.92, (c.style.shadowStrength || 60) / 100)).toFixed(2);
    content.style.textShadow = pvLightMode ? `0 1px 2px rgba(255,255,255,${a})` : `0 1px 2.5px rgba(0,0,0,${a})`;
  } else {
    content.style.textShadow = "none";
  }

  const r1L = Math.round(((useLandCustom ? land.row1MarginLeft : cfg.dualRow.row1MarginLeft) ?? 18) * 0.45);
  const r1R = Math.round(((useLandCustom ? land.row1MarginRight : cfg.dualRow.row1MarginRight) ?? 18) * 0.45);
  const r2L = Math.round(((useLandCustom ? land.row2MarginLeft : cfg.dualRow.row2MarginLeft) ?? 10) * 0.45);
  const r2R = Math.round(((useLandCustom ? land.row2MarginRight : cfg.dualRow.row2MarginRight) ?? 10) * 0.45);
  const rGap = Math.round(((useLandCustom ? land.rowGap : cfg.dualRow.rowGap) || 0) * 0.45);
  const r1Dy = Math.round(((useLandCustom ? land.row1OffsetY : cfg.dualRow.row1OffsetY) || 0) * 0.45);
  const r2Dy = Math.round(((useLandCustom ? land.row2OffsetY : cfg.dualRow.row2OffsetY) || 0) * 0.45);
  const colDy = useLandCustom ? r1Dy : Math.round((cfg.dualRow.collapsedOffsetY || 0) * 0.45);
  const padH = r1L;

  const leftW = want3RowPv ? (isl.leftRatio || 50) : (useLandCustom ? (land.leftRatio || 50) : (cfg.dualRow.leftRatio || 50));
  const rightW = 100 - leftW;
  const camW = (isLandPv && land.mode !== "keep")
    ? 0
    : ((cfg.dualRow.cameraLocation === "none" || cfg.dualRow.cameraWidth <= 0) ? 0 : Math.round(cfg.dualRow.cameraWidth * 0.34));
  const pillStyle = c.iconBg.enabled
    ? `background:${argbToCss(c.iconBg.color)};border-radius:${c.iconBg.cornerRadius}px;padding:1px 5px;`
    : "";

  const slotGap = useLandCustom ? (land.slotGap ?? 3) : (cfg.dualRow.slotGap ?? 2);
  const effLayout = useLandCustom ? (land.layout || DEFAULT_LANDSCAPE_LAYOUT) : cfg.layout;
  const effDualRow = useLandCustom ? !!land.dualRow : (isLandPv && land.mode === "auto_single" ? false : !!cfg.dualRow.enabled);
  const effClockSpan = !useLandCustom && !isLandPv && !!cfg.dualRow.clockSpan2Rows;
  const landScaleCss = useLandCustom && (land.scale || 100) !== 100 ? `scale(${(land.scale / 100).toFixed(2)})` : "";
  const getExtraGap = (s) => ({
    mobile: c.signal.spacing || 0,
    wifi: c.signal.wifiSpacing || 0,
    battery: c.battery.iconSpacing || 0,
    temp_info: c.tempInfo.spacing || 0,
    power_info: c.powerInfo.spacing || 0,
    sys_info: (c.sysInfo && c.sysInfo.spacing) || 0,
    custom_text: (c.customText && c.customText.spacing) || 0,
    netspeed: c.netspeed.spacing || 0,
    clock: c.clock.spacing || 0,
    date: c.date.spacing || 0,
    weather: c.weather.spacing || 0,
    notifications: c.notifications.spacing || 0
  }[s] || 0);

  const makeZone = (list, align) => {
    const items = (list || [])
      .filter(s => !(effDualRow && effClockSpan && s === "clock"))
      .map((s) => ({ s, html: renderSlotPreview(s, baseTint, false, c) }))
      .filter(x => !!x.html);
    const html = items.map((x, idx) => {
      const ml = idx === 0 ? Math.max(0, getExtraGap(x.s)) : (slotGap + getExtraGap(x.s));
      return `<span style="display:inline-flex;align-items:center;margin-left:${ml}px">${x.html}</span>`;
    }).join("");
    const st = html && pillStyle ? pillStyle : "";
    const scTf = landScaleCss ? `transform:${landScaleCss};transform-origin:${align === "left" ? "left" : "right"} center;` : "";
    return `<div class="pv-side ${align}" style="flex:${align==='left'?leftW:rightW};"><span style="display:inline-flex;align-items:center;${st}${scTf}">${html}</span></div>`;
  };

  const makeRow = (lList, rList, showCamSpacer, includeCenter, pL, pR, extraStyle = "") => {
    const camSpacer = showCamSpacer && camW > 0
      ? `<div class="pv-cam-hole" style="width:${camW}px"></div>`
      : "";
    const centerHtml = includeCenter && (effLayout.center || []).length && (useLandCustom || cfg.dualRow.showCenterWhenIsland)
      ? `<div class="pv-side center">${effLayout.center.map(s => renderSlotPreview(s, baseTint, false, c)).join("")}</div>`
      : "";

    let mid = "";
    if (!isLandPv && cfg.dualRow.cameraLocation === "left") {
      mid = camSpacer + makeZone(lList, "left") + centerHtml + makeZone(rList, "right");
    } else if (!isLandPv && cfg.dualRow.cameraLocation === "right") {
      mid = makeZone(lList, "left") + centerHtml + makeZone(rList, "right") + camSpacer;
    } else {
      mid = makeZone(lList, "left") + (centerHtml || camSpacer) + makeZone(rList, "right");
    }
    return `<div class="pv-row" style="padding-left:${pL}px;padding-right:${pR}px;${extraStyle}">${mid}</div>`;
  };

  // Vẽ đúng 1 nốt ruồi camera duy nhất tại vị trí thật (màn hình ngang không có camera trên thanh trạng thái!)
  let singleCamDot = "";
  if (!isLandPv && cfg.dualRow.cameraLocation !== "none" && camW > 0) {
    const posStyle = cfg.dualRow.cameraLocation === "left"
      ? `left:${padH + Math.round(camW / 2)}px;`
      : (cfg.dualRow.cameraLocation === "right"
        ? `right:${r1R + Math.round(camW / 2)}px;`
        : "left:50%;transform:translate(-50%,-50%);");
    const tf = cfg.dualRow.cameraLocation === "center" ? "" : "transform:translateY(-50%);";
    const topPos = cfg.dualRow.enabled && cfg.dualRow.cameraPosition === "top"
      ? "28%" : (cfg.dualRow.enabled && cfg.dualRow.cameraPosition === "bottom" ? "72%" : "50%");
    singleCamDot = `<div class="pv-cam-dot" style="position:absolute;top:${topPos};${posStyle}${tf}z-index:4;pointer-events:none;"></div>`;
  }

  if (want3RowPv) {
    const sides = isl.applySides || "both";
    const left3 = sides === "both" || sides === "left";
    const right3 = sides === "both" || sides === "right";
    const l3 = isl.layout3 || DEFAULT_LAYOUT3;
    const sc3 = (isl.row3Scale ?? 82) / 100;
    const sGap3 = isl.slotGap ?? 1;
    const rGap3 = Math.round((isl.rowGap ?? -2) * 0.42);
    const compact1L = isl.compactSingleLine !== false;
    const autoCol3 = isl.autoCollapseEmpty !== false;

    const renderRow3Zone = (list, gapPx, c1L) => {
      const items = (list || [])
        .map((s) => ({ s, html: renderSlotPreview(s, baseTint, c1L, c) }))
        .filter((x) => !!x.html);
      const html = items.map((x, idx) => {
        const ml = idx === 0 ? Math.max(0, getExtraGap(x.s)) : (gapPx + getExtraGap(x.s));
        return `<span style="display:inline-flex;align-items:center;margin-left:${ml}px">${x.html}</span>`;
      }).join("");
      const st = html && pillStyle ? pillStyle : "";
      return { html, wrapped: `<span style="display:inline-flex;align-items:center;${st}">${html}</span>` };
    };

    const build3Col = (side, rowsList, margins, offsets) => {
      const sideFlex = side === "left" ? leftW : rightW;
      const mProp = side === "left" ? "padding-left" : "padding-right";
      const rendered = rowsList.map((list, idx) => ({
        idx, ...renderRow3Zone(list, sGap3, compact1L),
        m: Math.round((margins[idx] ?? 0) * 0.45),
        dy: Math.round((offsets[idx] ?? 0) * 0.42)
      }));
      let active = autoCol3 ? rendered.filter((r) => !!r.html) : rendered;
      if (active.length === 0) active = [rendered[0]];
      const rowsHtml = active.map((r, pos) => {
        const mt = pos === 0 ? 0 : rGap3;
        return `<div class="pv-r3-wrap ${side}" style="${mProp}:${r.m}px;margin-top:${mt}px;">
          <span class="pv-r3-inner" style="transform:translateY(${r.dy}px) scale(${sc3});">${r.wrapped}</span>
        </div>`;
      }).join("");
      return `<div class="pv-col-3row" style="flex:${sideFlex};">${rowsHtml}</div>`;
    };

    const build2FallbackCol = (side, topL, botL, m1, m2) => {
      const sideFlex = side === "left" ? leftW : rightW;
      const mProp = side === "left" ? "padding-left" : "padding-right";
      const t = renderRow3Zone(topL, slotGap, false);
      const b = renderRow3Zone(botL, slotGap, false);
      return `<div class="pv-col" style="flex:${sideFlex};">
        <div class="pv-col-row ${side}" style="${mProp}:${m1}px;transform:translateY(${r1Dy}px);">${t.wrapped}</div>
        <div class="pv-col-row ${side}" style="${mProp}:${m2}px;margin-top:${rGap}px;transform:translateY(${r2Dy}px);">${b.wrapped}</div>
      </div>`;
    };

    const leftColHtml = left3
      ? build3Col("left", [l3.row1Left, l3.row2Left, l3.row3Left],
          [isl.row1MarginLeft ?? 16, isl.row2MarginLeft ?? 6, isl.row3MarginLeft ?? 2],
          [isl.row1OffsetY ?? 0, isl.row2OffsetY ?? 0, isl.row3OffsetY ?? 0])
      : build2FallbackCol("left", cfg.layout.topLeft, cfg.layout.bottomLeft, r1L, r2L);

    const rightColHtml = right3
      ? build3Col("right", [l3.row1Right, l3.row2Right, l3.row3Right],
          [isl.row1MarginRight ?? 16, isl.row2MarginRight ?? 6, isl.row3MarginRight ?? 2],
          [isl.row1OffsetY ?? 0, isl.row2OffsetY ?? 0, isl.row3OffsetY ?? 0])
      : build2FallbackCol("right", cfg.layout.topRight, cfg.layout.bottomRight, r1R, r2R);

    const shellW = shell.offsetWidth || 360;
    const midPx = showIslandPill
      ? Math.max(camW, Math.round(shellW * ((isl.widthPct ?? 46) / 100)) + Math.round((isl.extraGap ?? 3) * 1.4))
      : camW;
    const midSpacer = `<div class="pv-cam-hole" style="width:${midPx}px"></div>`;
    const pillOverlay = showIslandPill
      ? `<div class="pv-island-pill" style="width:${Math.max(72, Math.round(shellW * ((isl.widthPct ?? 46) / 100)))}px;">
           <span class="pv-isl-art">♪</span>
           <span class="pv-isl-txt">Dynamic Island</span>
           <span class="pv-isl-bars"><i></i><i></i><i></i></span>
         </div>`
      : singleCamDot;
    content.innerHTML = pillOverlay + `<div class="pv-cols-wrap">${leftColHtml}${midSpacer}${rightColHtml}</div>`;
  } else if (effDualRow) {
    const camTop = cfg.dualRow.cameraPosition === "top" || cfg.dualRow.cameraPosition === "both";
    const camBot = cfg.dualRow.cameraPosition === "bottom" || cfg.dualRow.cameraPosition === "both";
    const acMode = cfg.dualRow.autoCollapseMode || "auto";
    const baseSc = useLandCustom ? ((land.scale || 100) / 100) : 1;
    const colScale = baseSc * ((cfg.dualRow.collapsedScale || 100) / 100);
    const customColM = (!useLandCustom && (cfg.dualRow.collapsedMargin ?? -1) >= 0) ? Math.round((cfg.dualRow.collapsedMargin || 0) * 0.45) : -1;

    const renderZoneInner = (list) => {
      const items = (list || [])
        .filter(s => !(effDualRow && effClockSpan && s === "clock"))
        .map((s) => ({ s, html: renderSlotPreview(s, baseTint, false, c) }))
        .filter(x => !!x.html);
      const html = items.map((x, idx) => {
        const ml = idx === 0 ? Math.max(0, getExtraGap(x.s)) : (slotGap + getExtraGap(x.s));
        return `<span style="display:inline-flex;align-items:center;margin-left:${ml}px">${x.html}</span>`;
      }).join("");
      const st = html && pillStyle ? pillStyle : "";
      return { html, wrapped: `<span style="display:inline-flex;align-items:center;${st}">${html}</span>` };
    };

    const isQuadEmpty = (list, renderedHtml) => {
      if (renderedHtml) return false;
      if (acMode === "notif_only") return (list || []).includes("notifications");
      return true;
    };

    const buildColHtml = (side, topList, botList, allowCollapse, m1, m2) => {
      const topR = renderZoneInner(topList);
      const botR = renderZoneInner(botList);
      const topEmpty = allowCollapse && isQuadEmpty(topList, topR.html);
      const botEmpty = allowCollapse && isQuadEmpty(botList, botR.html);
      const sideFlex = side === "left" ? leftW : rightW;
      const mProp = side === "left" ? "padding-left" : "padding-right";
      const colM = customColM >= 0 ? customColM : m1;

      if (botEmpty && !topEmpty) {
        return `<div class="pv-col" style="flex:${sideFlex};"><div class="pv-col-row ${side}" style="${mProp}:${colM}px;transform:translateY(${colDy}px) scale(${colScale.toFixed(2)});">${topR.wrapped}</div></div>`;
      }
      if (topEmpty && !botEmpty) {
        return `<div class="pv-col" style="flex:${sideFlex};"><div class="pv-col-row ${side}" style="${mProp}:${colM}px;transform:translateY(${colDy}px) scale(${colScale.toFixed(2)});">${botR.wrapped}</div></div>`;
      }
      const scStr = baseSc !== 1 ? ` scale(${baseSc.toFixed(2)})` : "";
      return `<div class="pv-col" style="flex:${sideFlex};">
        <div class="pv-col-row ${side}" style="${mProp}:${m1}px;transform:translateY(${r1Dy}px)${scStr};">${topR.wrapped}</div>
        <div class="pv-col-row ${side}" style="${mProp}:${m2}px;margin-top:${rGap}px;transform:translateY(${r2Dy}px)${scStr};">${botR.wrapped}</div>
      </div>`;
    };

    const acLeft = useLandCustom ? !!land.autoCollapseLeft : !!cfg.dualRow.autoCollapseLeft;
    const acRight = useLandCustom ? !!land.autoCollapseRight : !!cfg.dualRow.autoCollapseRight;
    const legacyAsymCam = !useLandCustom && !cfg.dualRow.autoCollapseLeft && !cfg.dualRow.autoCollapseRight
      && (cfg.dualRow.cameraPosition === "top" || cfg.dualRow.cameraPosition === "bottom");

    if (effClockSpan && c.clock.show) {
      const leftColHtml = buildColHtml("left", effLayout.topLeft, effLayout.bottomLeft, acLeft, 0, 0);
      const rightColHtml = buildColHtml("right", effLayout.topRight, effLayout.bottomRight, acRight, 0, 0);
      const camSpacer = camW > 0 ? `<div class="pv-cam-hole" style="width:${camW}px"></div>` : "";
      const centerHtml = (effLayout.center || []).length && cfg.dualRow.showCenterWhenIsland
        ? `<div class="pv-side center">${effLayout.center.map(s => renderSlotPreview(s, baseTint, false, c)).join("")}</div>` : "";
      content.innerHTML = singleCamDot + `<div class="pv-cols-wrap" style="gap:4px;padding:0 ${r1R}px 0 ${r1L}px;">
        ${renderSlotPreview("clock", baseTint, false, c)}
        ${leftColHtml}${centerHtml || camSpacer}${rightColHtml}
      </div>`;
    } else if (!legacyAsymCam) {
      const leftColHtml = buildColHtml("left", effLayout.topLeft, effLayout.bottomLeft, acLeft, r1L, r2L);
      const rightColHtml = buildColHtml("right", effLayout.topRight, effLayout.bottomRight, acRight, r1R, r2R);
      const camSpacer = camW > 0 ? `<div class="pv-cam-hole" style="width:${camW}px"></div>` : "";
      const centerHtml = (effLayout.center || []).length && (useLandCustom || cfg.dualRow.showCenterWhenIsland)
        ? `<div class="pv-side center">${effLayout.center.map(s => renderSlotPreview(s, baseTint, false, c)).join("")}</div>` : "";
      let mid = "";
      if (!isLandPv && cfg.dualRow.cameraLocation === "left") mid = camSpacer + leftColHtml + centerHtml + rightColHtml;
      else if (!isLandPv && cfg.dualRow.cameraLocation === "right") mid = leftColHtml + centerHtml + rightColHtml + camSpacer;
      else mid = leftColHtml + (centerHtml || camSpacer) + rightColHtml;
      content.innerHTML = singleCamDot + `<div class="pv-cols-wrap">${mid}</div>`;
    } else {
      content.innerHTML = singleCamDot
        + makeRow(effLayout.topLeft, effLayout.topRight, camTop, true, r1L, r1R)
        + makeRow(effLayout.bottomLeft, effLayout.bottomRight, camBot, false, r2L, r2R, `margin-top:${rGap}px;`);
    }
  } else {
    content.innerHTML = singleCamDot + makeRow(effLayout.topLeft, effLayout.topRight, true, true, r1L, r1R);
  }

  // Nếu bật giả lập Đảo mà chế độ 3 dòng đang tắt -> vẫn vẽ viên thuốc Đảo đè lên để so sánh!
  if (showIslandPill && !want3RowPv) {
    const shellW = shell.offsetWidth || 360;
    const pillW = Math.max(72, Math.round(shellW * ((isl.widthPct ?? 46) / 100)));
    content.insertAdjacentHTML("afterbegin",
      `<div class="pv-island-pill" style="width:${pillW}px;"><span class="pv-isl-art">♪</span><span class="pv-isl-txt">Dynamic Island</span><span class="pv-isl-bars"><i></i><i></i><i></i></span></div>`
    );
  }

  // Hiệu ứng thời tiết ngay trong khung xem trước
  if (c.weather.animEnabled) startPreviewWeatherAnim();
  else stopPreviewWeatherAnim();
}

function resolvePreviewWeatherStyle(c = getPreviewCfg()) {
  const s = c.weather.animStyle || "auto";
  if (s !== "auto") return s;
  if (liveStats.weather && liveStats.weather.valid && liveStats.weather.conditionType) {
    return liveStats.weather.conditionType;
  }
  const hr = new Date().getHours();
  return (hr < 6 || hr >= 18) ? "clear_night" : "sun";
}

function hash2dJs(x, y, seed) {
  let h = (Math.imul(x, 374761393) + Math.imul(y, 668265263) + Math.imul(seed, 1442695041)) | 0;
  h = Math.imul(h ^ (h >>> 13), 1274126177);
  return ((h ^ (h >>> 16)) & 0xFFFF) / 65535;
}
function worleyBillowJs(x, y, periodX, seed) {
  const ix = Math.floor(x), iy = Math.floor(y);
  let minD2 = 4.0;
  for (let dy = -1; dy <= 1; dy++) {
    const cy = iy + dy;
    for (let dx = -1; dx <= 1; dx++) {
      const cx = ix + dx, wx = ((cx % periodX) + periodX) % periodX;
      const px = cx + 0.15 + 0.70 * hash2dJs(wx, cy, seed);
      const py = cy + 0.15 + 0.70 * hash2dJs(wx, cy, seed + 313);
      const d2 = (px - x) * (px - x) + (py - y) * (py - y);
      if (d2 < minD2) minD2 = d2;
    }
  }
  return Math.max(0, Math.min(1, 1.0 - Math.sqrt(minD2) * 0.92));
}
function fbmIsoJs(xn, wy, periodX, seed, octaves) {
  let sum = 0, amp = 0.54, norm = 0, px = periodX;
  for (let o = 0; o < octaves; o++) {
    const x = xn * px, y = wy * px;
    const ix = Math.floor(x), iy = Math.floor(y), fx = x - ix, fy = y - iy;
    const u = fx * fx * (3 - 2 * fx), v = fy * fy * (3 - 2 * fy);
    const x0 = ((ix % px) + px) % px, x1 = (x0 + 1) % px, sd = seed + o * 97;
    const nx0 = hash2dJs(x0, iy, sd) * (1 - u) + hash2dJs(x1, iy, sd) * u;
    const nx1 = hash2dJs(x0, iy + 1, sd) * (1 - u) + hash2dJs(x1, iy + 1, sd) * u;
    sum += (nx0 * (1 - v) + nx1 * v) * amp;
    norm += amp; px <<= 1; amp *= 0.5;
  }
  return sum / norm;
}
function makeFbmStripCanvas(w, h, seed, mode, denseNear) {
  const oc = document.createElement("canvas");
  oc.width = w; oc.height = h;
  const g = oc.getContext("2d");
  const img = g.createImageData(w, h);
  const d = img.data;
  const densMap = new Float32Array(w * h);
  const aspect = w / h, covP = denseNear ? 3 : 4, wP = denseNear ? 12 : 16, fP = denseNear ? 16 : 20;
  const ss = (e0, e1, x) => { const t = Math.max(0, Math.min(1, (x - e0) / (e1 - e0))); return t * t * (3 - 2 * t); };
  for (let y = 0; y < h; y++) {
    const yn = y / (h - 1);
    const ve = yn < 0.34 ? 1 : (yn < 0.92 ? (() => { const s = 1 - (yn - 0.34) / 0.58; return s * s * (3 - 2 * s); })() : 0);
    if (ve <= 0.002) continue;
    const wy = yn / aspect;
    for (let x = 0; x < w; x++) {
      const xn = x / w;
      const cov = fbmIsoJs(xn, wy * 0.8, covP, seed + 5, 2);
      const bm = mode === 2 ? ss(0.22, 0.68, cov) : ss(0.26, 0.72, cov);
      const b1 = worleyBillowJs(xn * wP, wy * wP * 1.15, wP, seed + 13);
      const b2 = worleyBillowJs(xn * (wP * 2), wy * (wP * 2) * 1.15, wP * 2, seed + 41);
      const wisp = fbmIsoJs(xn, wy * 1.1, fP, seed + 79, 2);
      const shaped = ((b1 * 0.68 + b2 * 0.32) * 0.62 + wisp * 0.38) * (0.46 + 0.54 * bm);
      const er = (denseNear ? 0.31 : 0.36) + yn * 0.22;
      const dn = ss(er, er + 0.30, shaped) * ve;
      if (dn > 0.003) densMap[y * w + x] = dn;
    }
  }
  for (let y = 0; y < h; y++) {
    const yn = y / (h - 1);
    for (let x = 0; x < w; x++) {
      const dn = densMap[y * w + x];
      if (dn <= 0.004) continue;
      let occ = 0;
      for (let s = 1; s <= 4; s++) {
        const sy = Math.max(0, y - s * 2), sx = (x + s * 2) % w;
        occ += densMap[sy * w + sx] * (0.42 - s * 0.06);
      }
      const dl = Math.exp(-occ * 2.15), pw = 0.72 + 0.28 * (1 - Math.exp(-dn * 3.2));
      const light = Math.max(0, Math.min(1, dl * pw * 0.84 + (1 - yn) * 0.16));
      const rim = Math.max(0, Math.min(1, (1 - dn) * dl * 0.55));
      const idx = (y * w + x) * 4;
      if (mode === 2) { const l = Math.min(1, light + rim * 0.38); d[idx] = 36 + l * 108; d[idx + 1] = 48 + l * 116; d[idx + 2] = 70 + l * 126; d[idx + 3] = dn * (denseNear ? 224 : 168); }
      else if (mode === 3) { const l = Math.min(1, light + rim * 0.50); d[idx] = 68 + l * 150; d[idx + 1] = 88 + l * 148; d[idx + 2] = 122 + l * 128; d[idx + 3] = dn * (denseNear ? 204 : 148); }
      else if (mode === 1) { const l = Math.min(1, light + rim * 0.28); d[idx] = 112 + l * 78; d[idx + 1] = 136 + l * 72; d[idx + 2] = 168 + l * 62; d[idx + 3] = dn * 164; }
      else { const l = Math.min(1, light + rim * 0.45); d[idx] = 156 + l * 99; d[idx + 1] = 178 + l * 77; d[idx + 2] = 206 + l * 49; d[idx + 3] = dn * (denseNear ? 220 : 158); }
    }
  }
  g.putImageData(img, 0, 0);
  return oc;
}

function initPreviewWeatherState(w, h) {
  const rain = Array.from({ length: 64 }, () => {
    const d = 0.25 + Math.random() * 0.75;
    return { x: Math.random() * w, y: Math.random() * h, v: 95 + d * 150, len: 8 + d * 11, d };
  });
  const snow = Array.from({ length: 48 }, () => {
    const d = 0.25 + Math.random() * 0.75;
    return { x: Math.random() * w, y: Math.random() * h, v: 9 + d * 18, r: 0.6 + d * 1.1, phase: Math.random() * 6.28, freq: 1.2 + Math.random() * 2.1, d };
  });
  const temps = ["212,233,255", "242,247,255", "255,255,255", "255,241,214", "188,217,255"];
  const stars = Array.from({ length: 40 }, (_, i) => ({
    x: (i + 0.15 + Math.random() * 0.7) * (w / 40),
    y: 2 + Math.random() * (h * 0.68),
    r: (i % 7 === 0) ? (0.75 + Math.random() * 0.35) : (0.35 + Math.random() * 0.35),
    bright: i % 7 === 0,
    col: temps[i % temps.length],
    phase: Math.random() * 6.28,
    spd: 0.9 + Math.random() * 2.1
  }));
  const motes = Array.from({ length: 14 }, () => ({
    x: Math.random() * w, y: 2 + Math.random() * (h * 0.72), vx: 4 + Math.random() * 6, r: 0.8 + Math.random() * 1.1, phase: Math.random() * 6.28
  }));
  return {
    w, h, t: 0, lastTs: performance.now(),
    dayFar: makeFbmStripCanvas(320, 40, 17, 0, false),
    dayNear: makeFbmStripCanvas(320, 40, 73, 0, true),
    nightFar: makeFbmStripCanvas(320, 40, 31, 3, false),
    nightNear: makeFbmStripCanvas(320, 40, 89, 3, true),
    lightCloud: makeFbmStripCanvas(320, 40, 73, 1, true),
    stormFar: makeFbmStripCanvas(320, 40, 107, 2, false),
    stormNear: makeFbmStripCanvas(320, 40, 151, 2, true),
    scFar: 0, scNear: 0.37,
    rain, snow, stars, motes,
    meteor: { active: false, x: 0, y: 0, vx: 0, vy: 0, life: 0, maxLife: 0.55, cd: 2.2 },
    bolt: { elapsed: -1, dur: 0.4, cd: 1.6, intensity: 0, ox: w * 0.7, pts: [], br1: [], br2: [] }
  };
}

function buildFractalBoltJs(x0, y0, x1, y1, disp, depth) {
  let pts = [[x0, y0], [x1, y1]], d = disp;
  for (let it = 0; it < depth; it++) {
    const nxt = [];
    for (let i = 0; i < pts.length - 1; i++) {
      const [ax, ay] = pts[i], [bx, by] = pts[i + 1];
      nxt.push(pts[i], [(ax + bx) * 0.5 + (Math.random() - 0.5) * 2 * d, (ay + by) * 0.5 + (Math.random() - 0.5) * 0.4 * d]);
    }
    nxt.push(pts[pts.length - 1]);
    pts = nxt; d *= 0.54;
  }
  return pts;
}

function startPreviewWeatherAnim() {
  const cvs = document.getElementById("pvWeatherCanvas");
  if (!cvs) return;
  const ctx = cvs.getContext("2d");
  if (pvWeatherRaf) return;

  const tick = (now) => {
    const pc = getPreviewCfg();
    if (!cfg.enabled || !pc.weather.animEnabled) { stopPreviewWeatherAnim(); return; }
    const w = cvs.offsetWidth || 360;
    const h = cvs.offsetHeight || 44;
    if (cvs.width !== w || cvs.height !== h || !pvWeatherState || pvWeatherState.w !== w || pvWeatherState.h !== h) {
      cvs.width = w; cvs.height = h;
      pvWeatherState = initPreviewWeatherState(w, h);
    }
    const S = pvWeatherState;
    const dt = Math.min(0.05, Math.max(0.008, (now - S.lastTs) / 1000));
    S.lastTs = now;
    S.t += dt;

    const style = resolvePreviewWeatherStyle(pc);
    const hr = new Date().getHours();
    const isNight = style === "clear_night" || ((liveStats.weather.valid ? liveStats.weather.isNight : (hr < 6 || hr >= 18)) && style !== "sun");
    const op = Math.max(0.2, Math.min(1.0, (pc.weather.animOpacity ?? 80) / 100));
    const inten = Math.max(0.4, Math.min(1.5, (pc.weather.animIntensity ?? 100) / 100));

    ctx.clearRect(0, 0, w, h);

    // 1) Cubic-feathered sky wash reaching 0% BEFORE bottom edge
    const washes = {
      sun: ["rgba(255,194,78,0.28)", "rgba(255,218,128,0.08)"],
      clear_night: ["rgba(12,24,58,0.38)", "rgba(20,38,84,0.13)"],
      partly_cloudy: isNight ? ["rgba(16,30,64,0.32)", "rgba(28,46,86,0.10)"] : ["rgba(108,174,238,0.23)", "rgba(164,208,246,0.07)"],
      clouds: isNight ? ["rgba(24,34,52,0.33)", "rgba(34,46,66,0.11)"] : ["rgba(114,138,168,0.26)", "rgba(142,164,192,0.09)"],
      rain_clouds: ["rgba(20,34,56,0.38)", "rgba(34,54,84,0.13)"],
      thunder: ["rgba(14,22,42,0.44)", "rgba(26,38,66,0.16)"],
      snow: ["rgba(118,166,216,0.28)", "rgba(162,202,238,0.09)"],
      fog: ["rgba(176,194,212,0.28)", "rgba(194,210,224,0.10)"]
    };
    const [wt, wm] = washes[style] || washes.sun;
    const wg = ctx.createLinearGradient(0, 0, 0, h * 0.94);
    wg.addColorStop(0, wt); wg.addColorStop(0.40, wm); wg.addColorStop(1, "rgba(0,0,0,0)");
    ctx.save(); ctx.globalAlpha = op; ctx.fillStyle = wg; ctx.fillRect(0, 0, w, h); ctx.restore();

    const drawTiled = (img, scroll01, a) => {
      ctx.save(); ctx.globalAlpha = Math.max(0, Math.min(1, a));
      const drawH = h * 0.98, tw = drawH * (img.width / img.height), ox = (scroll01 * tw) % tw;
      for (let x = ox - tw; x < w; x += tw) ctx.drawImage(img, x, 0, tw, drawH);
      ctx.restore();
    };

    const drawClouds = (storm, alphaMul) => {
      const sp = style === "thunder" ? 1.55 : (style === "rain_clouds" ? 1.25 : 0.75);
      S.scFar = (S.scFar + 0.0085 * sp * dt) % 1;
      S.scNear = (S.scNear + 0.0165 * sp * dt) % 1;
      const farImg = storm ? S.stormFar : (pvLightMode ? S.lightCloud : (isNight ? S.nightFar : S.dayFar));
      const nearImg = storm ? S.stormNear : (pvLightMode ? S.lightCloud : (isNight ? S.nightNear : S.dayNear));
      drawTiled(farImg, S.scFar, 0.84 * op * alphaMul);
      drawTiled(nearImg, S.scNear, 0.95 * op * alphaMul);
    };

    const drawRain = (heavy) => {
      const cnt = Math.min(S.rain.length, Math.round((heavy ? 54 : 38) * inten));
      const slant = heavy ? 0.27 : 0.18, sp = heavy ? 1.30 : 1.0;
      const baseRgb = pvLightMode ? "46,108,186" : "210,230,252";
      const tipRgb = pvLightMode ? "30,88,172" : "244,250,255";
      ctx.lineCap = "round";
      for (let i = 0; i < cnt; i++) {
        const p = S.rain[i];
        const dy = p.v * sp * dt;
        p.y += dy; p.x += dy * slant;
        if (p.y > h) { p.y = -p.len - Math.random() * h * 0.45; p.x = Math.random() * (w + 30) - 20; }
        const len = p.len * (heavy ? 1.18 : 1.0), dx = len * slant;
        const botFade = Math.max(0, Math.min(1, (h * 0.96 - (p.y + len * 0.5)) / (h * 0.34)));
        if (botFade <= 0.02) continue;
        const a = (0.18 + p.d * 0.44) * op * botFade;
        const lw = 0.35 + p.d * 0.45;
        ctx.lineWidth = lw * 0.65; ctx.strokeStyle = `rgba(${baseRgb},${(a * 0.30).toFixed(2)})`;
        ctx.beginPath(); ctx.moveTo(p.x, p.y); ctx.lineTo(p.x + dx * 0.45, p.y + len * 0.45); ctx.stroke();
        ctx.lineWidth = lw * 0.90; ctx.strokeStyle = `rgba(${baseRgb},${(a * 0.62).toFixed(2)})`;
        ctx.beginPath(); ctx.moveTo(p.x + dx * 0.45, p.y + len * 0.45); ctx.lineTo(p.x + dx * 0.80, p.y + len * 0.80); ctx.stroke();
        ctx.lineWidth = lw; ctx.strokeStyle = `rgba(${tipRgb},${(a * 0.90).toFixed(2)})`;
        ctx.beginPath(); ctx.moveTo(p.x + dx * 0.80, p.y + len * 0.80); ctx.lineTo(p.x + dx, p.y + len); ctx.stroke();
      }
    };

    const drawSunHalo = (aMul) => {
      const sx = w * 0.68, sy = -h * 0.22;
      const g = ctx.createRadialGradient(sx, sy, 1, sx, sy, Math.min(h * 1.15, w * 0.28));
      g.addColorStop(0, `rgba(255,218,118,${(0.54 * op * aMul).toFixed(2)})`);
      g.addColorStop(0.35, `rgba(255,192,82,${(0.25 * op * aMul).toFixed(2)})`);
      g.addColorStop(1, "rgba(255,213,79,0)");
      ctx.fillStyle = g; ctx.fillRect(0, 0, w, h);
    };
    const drawMoonHalo = (aMul) => {
      const mx = w * 0.33, my = h * 0.08;
      const g = ctx.createRadialGradient(mx, my, 1, mx, my, h * 0.95);
      g.addColorStop(0, `rgba(214,234,255,${(0.42 * op * aMul).toFixed(2)})`);
      g.addColorStop(0.45, `rgba(128,176,242,${(0.14 * op * aMul).toFixed(2)})`);
      g.addColorStop(1, "rgba(100,149,237,0)");
      ctx.fillStyle = g; ctx.fillRect(0, 0, w, h);
    };

    if (style === "sun") {
      drawSunHalo(0.92 + 0.08 * Math.sin(S.t * 0.95));
      const mc = Math.min(S.motes.length, Math.round(10 * inten));
      for (let i = 0; i < mc; i++) {
        const m = S.motes[i];
        m.x += m.vx * dt; m.y += Math.sin(S.t * 0.9 + m.phase) * 2.0 * dt;
        if (m.x > w + 6) { m.x = -6; m.y = 2 + Math.random() * (h * 0.70); }
        const sh = 0.38 + 0.62 * Math.sin(S.t * 1.4 + m.phase);
        const bf = Math.max(0, Math.min(1, (h * 0.88 - m.y) / (h * 0.26)));
        const mg = ctx.createRadialGradient(m.x, m.y, 0.1, m.x, m.y, m.r * 2.4);
        mg.addColorStop(0, `rgba(255,248,215,${(0.38 * op * sh * bf).toFixed(2)})`);
        mg.addColorStop(1, "rgba(255,248,215,0)");
        ctx.fillStyle = mg; ctx.beginPath(); ctx.arc(m.x, m.y, m.r * 2.4, 0, Math.PI * 2); ctx.fill();
      }
    } else if (style === "clear_night") {
      drawMoonHalo(0.65);
      const sc = Math.min(S.stars.length, Math.round(32 * inten));
      for (let i = 0; i < sc; i++) {
        const st = S.stars[i];
        const tw = 0.28 + 0.72 * (0.5 + 0.5 * Math.sin(S.t * st.spd + st.phase));
        const bf = Math.max(0, Math.min(1, (h * 0.86 - st.y) / (h * 0.26)));
        const a = (st.bright ? 0.92 : 0.62) * op * tw * bf;
        ctx.fillStyle = `rgba(${pvLightMode ? "62,104,154" : st.col},${a.toFixed(2)})`;
        ctx.beginPath(); ctx.arc(st.x, st.y, st.r, 0, Math.PI * 2); ctx.fill();
      }
      const M = S.meteor;
      if (M.active) {
        M.life += dt; M.x += M.vx * dt; M.y += M.vy * dt;
        const prog = M.life / M.maxLife;
        if (prog >= 1 || M.x > w + 20 || M.y > h * 0.85) { M.active = false; M.cd = 5.0 + Math.random() * 6.5; }
        else {
          const env = prog < 0.22 ? (prog / 0.22) : (1 - (prog - 0.22) / 0.78);
          const norm = Math.hypot(M.vx, M.vy) || 1;
          const dx = (M.vx / norm) * 28, dy = (M.vy / norm) * 28;
          const mg = ctx.createLinearGradient(M.x, M.y, M.x - dx, M.y - dy);
          mg.addColorStop(0, `rgba(255,255,255,${(0.92 * op * env).toFixed(2)})`);
          mg.addColorStop(0.35, `rgba(200,232,255,${(0.45 * op * env).toFixed(2)})`);
          mg.addColorStop(1, "rgba(160,212,255,0)");
          ctx.strokeStyle = mg; ctx.lineWidth = 0.9;
          ctx.beginPath(); ctx.moveTo(M.x, M.y); ctx.lineTo(M.x - dx, M.y - dy); ctx.stroke();
        }
      } else {
        M.cd -= dt;
        if (M.cd <= 0) {
          M.active = true; M.life = 0; M.maxLife = 0.48 + Math.random() * 0.24;
          M.x = w * (0.14 + Math.random() * 0.54); M.y = h * (0.05 + Math.random() * 0.16);
          M.vx = 190 + Math.random() * 85; M.vy = 34 + Math.random() * 22;
        }
      }
    } else if (style === "partly_cloudy") {
      if (isNight) {
        drawMoonHalo(0.60);
        for (let i = 0; i < Math.min(18, Math.round(15 * inten)); i++) {
          const st = S.stars[i];
          const tw = 0.30 + 0.70 * (0.5 + 0.5 * Math.sin(S.t * st.spd + st.phase));
          ctx.fillStyle = `rgba(${st.col},${(0.58 * op * tw).toFixed(2)})`;
          ctx.beginPath(); ctx.arc(st.x, st.y, st.r * 0.85, 0, Math.PI * 2); ctx.fill();
        }
        drawClouds(false, 0.62);
      } else {
        drawSunHalo(0.76);
        drawClouds(false, 0.74);
      }
    } else if (style === "clouds") {
      drawClouds(false, 0.92);
    } else if (style === "rain_clouds") {
      drawClouds(true, 0.96);
      drawRain(false);
    } else if (style === "thunder") {
      drawClouds(true, 1.0);
      const B = S.bolt;
      if (B.elapsed >= 0) {
        B.elapsed += dt;
        const p = B.elapsed / B.dur;
        if (p >= 1) { B.elapsed = -1; B.intensity = 0; B.cd = 3.5 + Math.random() * 5.0; }
        else if (p < 0.14) B.intensity = (p / 0.14) * 0.68;
        else if (p < 0.28) B.intensity = 0.18;
        else if (p < 0.44) B.intensity = 1.0;
        else { const f = 1 - (p - 0.44) / 0.56; B.intensity = f * f * f; }
      } else {
        B.cd -= dt;
        if (B.cd <= 0) {
          B.elapsed = 0; B.dur = 0.36 + Math.random() * 0.16;
          B.ox = Math.random() > 0.5 ? w * (0.58 + Math.random() * 0.30) : w * (0.10 + Math.random() * 0.30);
          B.pts = buildFractalBoltJs(B.ox, 0, B.ox + (Math.random() - 0.5) * 26, h * 0.82, 10, 4);
          const p1 = B.pts[4] || B.pts[1], d1 = Math.random() > 0.5 ? 1 : -1;
          B.br1 = buildFractalBoltJs(p1[0], p1[1], p1[0] + d1 * 16, Math.min(h * 0.80, p1[1] + h * 0.34), 4.5, 3);
          const p2 = B.pts[8] || p1;
          B.br2 = buildFractalBoltJs(p2[0], p2[1], p2[0] - d1 * 12, Math.min(h * 0.82, p2[1] + h * 0.24), 3.5, 2);
        }
      }
      if (B.intensity > 0.01 && B.pts.length > 1) {
        const li = op * B.intensity;
        const lg = ctx.createRadialGradient(B.ox, h * 0.16, 1, B.ox, h * 0.16, Math.max(h * 1.45, w * 0.24));
        lg.addColorStop(0, `rgba(224,238,255,${(0.56 * li).toFixed(2)})`);
        lg.addColorStop(0.36, `rgba(152,192,248,${(0.24 * li).toFixed(2)})`);
        lg.addColorStop(1, "rgba(100,149,237,0)");
        ctx.fillStyle = lg; ctx.fillRect(0, 0, w, h);
        const tr = (arr) => { ctx.beginPath(); ctx.moveTo(arr[0][0], arr[0][1]); for (let i = 1; i < arr.length; i++) ctx.lineTo(arr[i][0], arr[i][1]); ctx.stroke(); };
        ctx.lineCap = "round"; ctx.lineJoin = "round";
        ctx.strokeStyle = `rgba(132,182,255,${(0.25 * li).toFixed(2)})`; ctx.lineWidth = 4.0; tr(B.pts);
        ctx.strokeStyle = `rgba(186,222,255,${(0.55 * li).toFixed(2)})`; ctx.lineWidth = 1.6; tr(B.pts);
        if (B.br1.length) { ctx.lineWidth = 0.95; tr(B.br1); }
        if (B.br2.length) { ctx.lineWidth = 0.75; tr(B.br2); }
        ctx.strokeStyle = `rgba(255,255,255,${(0.96 * li).toFixed(2)})`; ctx.lineWidth = 0.75; tr(B.pts);
        if (B.br1.length) { ctx.lineWidth = 0.45; tr(B.br1); }
      }
      drawRain(true);
    } else if (style === "snow") {
      drawClouds(false, 0.56);
      const cnt = Math.min(S.snow.length, Math.round(36 * inten));
      const gust = Math.sin(S.t * 0.45) * 7;
      for (let i = 0; i < cnt; i++) {
        const f = S.snow[i];
        f.y += f.v * dt; f.x += (Math.sin(S.t * f.freq + f.phase) * 9 + gust) * f.d * dt;
        if (f.y > h) { f.y = -f.r * 2; f.x = Math.random() * w; }
        const bf = Math.max(0, Math.min(1, (h * 0.94 - f.y) / (h * 0.30)));
        if (bf <= 0.02) continue;
        ctx.fillStyle = `rgba(${pvLightMode ? "98,154,212" : "242,249,255"},${((0.52 + f.d * 0.42) * op * bf).toFixed(2)})`;
        ctx.beginPath(); ctx.arc(f.x, f.y, f.r * 0.85, 0, Math.PI * 2); ctx.fill();
      }
    } else if (style === "fog") {
      S.scFar = (S.scFar + 0.011 * dt) % 1;
      S.scNear = (S.scNear - 0.007 * dt + 1) % 1;
      drawTiled(pvLightMode ? S.lightCloud : S.dayFar, S.scFar, 0.72 * op);
      drawTiled(pvLightMode ? S.lightCloud : S.dayNear, S.scNear, 0.56 * op);
    }

    pvWeatherRaf = requestAnimationFrame(tick);
  };
  pvWeatherRaf = requestAnimationFrame(tick);
}

function stopPreviewWeatherAnim() {
  if (pvWeatherRaf) { cancelAnimationFrame(pvWeatherRaf); pvWeatherRaf = null; }
  const cvs = document.getElementById("pvWeatherCanvas");
  if (cvs) {
    const ctx = cvs.getContext("2d");
    ctx.clearRect(0, 0, cvs.width, cvs.height);
  }
}

// ==================== BẢNG KÉO THẢ 4 GÓC (2 DÒNG & MÁY NGANG) ====================
function getActiveBoardLayout() {
  if (editingProfile === "landscape") {
    ensureLandscapeProfile();
    return cfg.landscape.layout;
  }
  return cfg.layout;
}

function renderBoard() {
  const layoutObj = getActiveBoardLayout();
  const isLand = editingProfile === "landscape";
  const showRow2 = !isLand || !!(cfg.landscape && cfg.landscape.dualRow);

  const midTag = document.getElementById("boardHeadMid");
  if (midTag) {
    midTag.classList.toggle("hidden", !isLand);
    midTag.textContent = showRow2 ? "📱 NGANG • 2 HÀNG ⇄" : "📱 NGANG • 1 HÀNG ⇄";
  }
  document.getElementById("boardRow2Div")?.classList.toggle("hidden", !showRow2);
  document.getElementById("boardRow2Wrap")?.classList.toggle("hidden", !showRow2);
  document.querySelectorAll('[data-move="bottomLeft"], [data-move="bottomRight"]').forEach((btn) => {
    btn.classList.toggle("hidden", !showRow2);
  });

  const zones = showRow2 ? ["topLeft", "topRight", "bottomLeft", "bottomRight", "center"] : ["topLeft", "topRight", "center"];
  const used = new Set();
  ["topLeft", "topRight", "bottomLeft", "bottomRight", "center"].forEach((z) => {
    const el = document.getElementById("zone_" + z);
    if (!el) return;
    el.innerHTML = "";
    if (!zones.includes(z)) return;
    (layoutObj[z] || []).forEach((id) => {
      used.add(id);
      el.appendChild(createTile(id, z));
    });
  });

  const tray = document.getElementById("zone_hidden");
  tray.innerHTML = "";
  ALL_TILES.forEach((t) => {
    if (!used.has(t.id)) tray.appendChild(createTile(t.id, "hidden"));
  });
}

function createTile(id, zone) {
  const meta = ALL_TILES.find((t) => t.id === id) || { id, icon: "?", short: id, color: "#64748b" };
  const div = document.createElement("div");
  div.className = "tile";
  div.style.borderColor = meta.color;
  div.innerHTML = `<span>${meta.icon}</span><span class="t-sub">${meta.short}</span>`;

  let startX = 0, startY = 0, moved = false, ghost = null, currentDrop = null;

  div.addEventListener("pointerdown", (e) => {
    div.setPointerCapture(e.pointerId);
    startX = e.clientX;
    startY = e.clientY;
    moved = false;
  });

  div.addEventListener("pointermove", (e) => {
    if (!div.hasPointerCapture(e.pointerId)) return;
    if (!moved && Math.hypot(e.clientX - startX, e.clientY - startY) > 8) {
      moved = true;
      div.classList.add("dragging");
      ghost = div.cloneNode(true);
      ghost.classList.remove("dragging");
      ghost.classList.add("drag-ghost");
      document.body.appendChild(ghost);
    }
    if (moved && ghost) {
      ghost.style.left = e.clientX + "px";
      ghost.style.top = e.clientY + "px";
      document.querySelectorAll(".drop-zone").forEach((z) => z.classList.remove("drag-over"));
      const hit = document.elementsFromPoint(e.clientX, e.clientY).find((el) => el.classList && el.classList.contains("drop-zone"));
      currentDrop = hit ? hit.dataset.zone : null;
      if (hit) hit.classList.add("drag-over");
    }
  });

  const finishDrag = (e) => {
    if (div.hasPointerCapture(e.pointerId)) div.releasePointerCapture(e.pointerId);
    document.querySelectorAll(".drop-zone").forEach((z) => z.classList.remove("drag-over"));
    div.classList.remove("dragging");
    if (ghost) { ghost.remove(); ghost = null; }

    if (moved) {
      if (currentDrop) {
        moveTileTo(id, currentDrop);
        scheduleLiveSync(true);
      }
      moved = false;
      currentDrop = null;
    } else {
      activeTile = { id, zone };
      document.getElementById("tileModalTitle").textContent = meta.icon + " " + meta.short;
      document.getElementById("tileModal").classList.remove("hidden");
    }
  };

  div.addEventListener("pointerup", finishDrag);
  div.addEventListener("pointercancel", finishDrag);
  return div;
}

function moveTileTo(id, targetZone) {
  const layoutObj = getActiveBoardLayout();
  ["topLeft", "topRight", "bottomLeft", "bottomRight", "center"].forEach((z) => {
    layoutObj[z] = (layoutObj[z] || []).filter((x) => x !== id);
  });
  if (targetZone !== "hidden") {
    if (!Array.isArray(layoutObj[targetZone])) layoutObj[targetZone] = [];
    layoutObj[targetZone].push(id);
  }
  renderBoard();
}

function shiftTile(dir) {
  if (!activeTile || activeTile.zone === "hidden") return;
  const layoutObj = getActiveBoardLayout();
  const list = layoutObj[activeTile.zone];
  const idx = list.indexOf(activeTile.id);
  const nxt = idx + dir;
  if (idx < 0 || nxt < 0 || nxt >= list.length) return;
  [list[idx], list[nxt]] = [list[nxt], list[idx]];
  renderBoard();
  scheduleLiveSync(true);
}

// ==================== BẢNG KÉO THẢ 6 Ô RIÊNG CHO BỐ CỤC 3 DÒNG ====================
const ZONES_3 = ["row1Left", "row2Left", "row3Left", "row1Right", "row2Right", "row3Right"];

function ensureIslandLayout3() {
  if (!cfg.island) cfg.island = structuredClone(DEFAULT_CONFIG.island);
  if (!cfg.island.layout3) cfg.island.layout3 = structuredClone(DEFAULT_LAYOUT3);
  ZONES_3.forEach((z) => {
    if (!Array.isArray(cfg.island.layout3[z])) cfg.island.layout3[z] = [];
  });
}

function renderBoard3() {
  ensureIslandLayout3();
  const used = new Set();
  ZONES_3.forEach((z) => {
    const el = document.getElementById("zone3_" + z);
    if (!el) return;
    el.innerHTML = "";
    cfg.island.layout3[z].forEach((id) => {
      used.add(id);
      el.appendChild(createTile3(id, z));
    });
  });
  const tray = document.getElementById("zone3_hidden");
  if (!tray) return;
  tray.innerHTML = "";
  ALL_TILES.forEach((t) => {
    if (!used.has(t.id)) tray.appendChild(createTile3(t.id, "hidden"));
  });
}

function createTile3(id, zone) {
  const meta = ALL_TILES.find((t) => t.id === id) || { id, icon: "?", short: id, color: "#64748b" };
  const div = document.createElement("div");
  div.className = "tile";
  div.style.borderColor = meta.color;
  div.innerHTML = `<span>${meta.icon}</span><span class="t-sub">${meta.short}</span>`;

  let startX = 0, startY = 0, moved = false, ghost = null, currentDrop = null;

  div.addEventListener("pointerdown", (e) => {
    div.setPointerCapture(e.pointerId);
    startX = e.clientX; startY = e.clientY; moved = false;
  });

  div.addEventListener("pointermove", (e) => {
    if (!div.hasPointerCapture(e.pointerId)) return;
    if (!moved && Math.hypot(e.clientX - startX, e.clientY - startY) > 8) {
      moved = true;
      div.classList.add("dragging");
      ghost = div.cloneNode(true);
      ghost.classList.remove("dragging");
      ghost.classList.add("drag-ghost");
      document.body.appendChild(ghost);
    }
    if (moved && ghost) {
      ghost.style.left = e.clientX + "px";
      ghost.style.top = e.clientY + "px";
      document.querySelectorAll("[data-zone3]").forEach((z) => z.classList.remove("drag-over"));
      const hit = document.elementsFromPoint(e.clientX, e.clientY).find((el) => el.dataset && el.dataset.zone3);
      currentDrop = hit ? hit.dataset.zone3 : null;
      if (hit) hit.classList.add("drag-over");
    }
  });

  const finishDrag = (e) => {
    if (div.hasPointerCapture(e.pointerId)) div.releasePointerCapture(e.pointerId);
    document.querySelectorAll("[data-zone3]").forEach((z) => z.classList.remove("drag-over"));
    div.classList.remove("dragging");
    if (ghost) { ghost.remove(); ghost = null; }

    if (moved) {
      if (currentDrop) {
        moveTile3To(id, currentDrop);
        scheduleLiveSync(true, false, 0);
      }
      moved = false; currentDrop = null;
    } else {
      activeTile3 = { id, zone };
      document.getElementById("tileModal3Title").textContent = meta.icon + " " + meta.short + " (3 dòng)";
      document.getElementById("tileModal3").classList.remove("hidden");
    }
  };

  div.addEventListener("pointerup", finishDrag);
  div.addEventListener("pointercancel", finishDrag);
  return div;
}

function moveTile3To(id, targetZone) {
  ensureIslandLayout3();
  ZONES_3.forEach((z) => {
    cfg.island.layout3[z] = cfg.island.layout3[z].filter((x) => x !== id);
  });
  if (targetZone !== "hidden") cfg.island.layout3[targetZone].push(id);
  renderBoard3();
}

function shiftTile3(dir) {
  if (!activeTile3 || activeTile3.zone === "hidden") return;
  ensureIslandLayout3();
  const list = cfg.island.layout3[activeTile3.zone];
  const idx = list.indexOf(activeTile3.id);
  const nxt = idx + dir;
  if (idx < 0 || nxt < 0 || nxt >= list.length) return;
  [list[idx], list[nxt]] = [list[nxt], list[idx]];
  renderBoard3();
  scheduleLiveSync(true, false, 0);
}

// ==================== HIỂN THỊ TOÀN BỘ GIAO DIỆN ====================
function syncBoard3Mount() {
  const b2 = document.getElementById("homeBoard2Card");
  const homeSlot = document.getElementById("homeBoard3Slot");
  const islSlot = document.getElementById("islandBoard3Slot");
  const b3 = document.getElementById("board3Card");
  if (!b2 || !homeSlot || !islSlot || !b3) return;
  if (currentPageId === "home" && editingProfile === "3row") {
    b2.classList.add("hidden");
    homeSlot.classList.remove("hidden");
    if (b3.parentElement !== homeSlot) homeSlot.appendChild(b3);
  } else {
    b2.classList.remove("hidden");
    homeSlot.classList.add("hidden");
    if (b3.parentElement !== islSlot) islSlot.appendChild(b3);
  }
}

function setEditingProfile(mode, silentToast = false) {
  editingProfile = (mode === "3row" || mode === "landscape") ? mode : "2row";
  if (editingProfile === "3row") {
    ensureProfile3();
    if (cfg.island.independentConfig === false) {
      cfg.island.independentConfig = true;
      scheduleLiveSync(true, false, 0);
    }
    setPvIslandState(true);
  } else if (editingProfile === "landscape") {
    ensureLandscapeProfile();
    if (cfg.landscape.mode !== "custom" && cfg.landscape.mode !== "stock") {
      cfg.landscape.mode = "custom";
      scheduleLiveSync(true, false, 0);
    }
    if (cfg.landscape.independentConfig === false) {
      cfg.landscape.independentConfig = true;
      scheduleLiveSync(true, false, 0);
    }
    setPvIslandState(false);
  } else {
    setPvIslandState(false);
  }
  document.getElementById("pfTab2")?.classList.toggle("active", editingProfile === "2row");
  document.getElementById("pfTab3")?.classList.toggle("active", editingProfile === "3row");
  document.getElementById("pfTabLand")?.classList.toggle("active", editingProfile === "landscape");
  document.getElementById("pf3Strip")?.classList.toggle("hidden", editingProfile !== "3row");
  document.getElementById("pfLandStrip")?.classList.toggle("hidden", editingProfile !== "landscape");
  document.body.classList.toggle("editing-3row", editingProfile === "3row");
  document.body.classList.toggle("editing-land", editingProfile === "landscape");
  syncBoard3Mount();
  renderAll();
  if (!silentToast) {
    const msgs = {
      "3row": "Đang chỉnh Hồ sơ 3 dòng (Độc lập) — mọi mục lưu riêng cho 3 dòng!",
      "landscape": "Đang chỉnh Hồ sơ Máy ngang (Độc lập) — mọi mục lưu riêng cho màn ngang!",
      "2row": "Đang chỉnh Hồ sơ 2 dòng (Màn hình dọc)"
    };
    showToast(msgs[editingProfile] || msgs["2row"]);
  }
}

async function toggleDeviceIslandPreview() {
  deviceIslandTestOn = !deviceIslandTestOn;
  if (deviceIslandTestOn && deviceLandTestOn) {
    deviceLandTestOn = false;
    syncLandPreviewButtons();
  }
  const btn = document.getElementById("btnTestIslandDevice");
  if (btn) {
    btn.textContent = deviceIslandTestOn ? "⏹ Dừng thử" : "▶ Thử ngay";
    btn.classList.toggle("danger-btn", deviceIslandTestOn);
    btn.classList.toggle("accent-btn", !deviceIslandTestOn);
  }
  const btn2 = document.getElementById("btnPf3PreviewDev");
  if (btn2) {
    btn2.textContent = deviceIslandTestOn ? "⏹ Dừng" : "▶ Thử máy";
    btn2.classList.toggle("active", deviceIslandTestOn);
  }
  const sub = document.getElementById("islandTestSub");
  if (sub) {
    sub.textContent = deviceIslandTestOn
      ? "Đang ép hiển thị 3 dòng trực tiếp trên thanh trạng thái thật — hãy kéo thanh trượt để chỉnh!"
      : "Bật tạm chế độ 3 dòng ngay trên thanh trạng thái thật để tinh chỉnh kể cả khi chưa có Đảo";
  }
  await ksuExec(`am broadcast -a com.hyperstatusbar.PREVIEW_ISLAND --ez enabled ${deviceIslandTestOn} >/dev/null 2>&1`);
  showToast(deviceIslandTestOn ? "Đã bật chế độ thử 3 dòng trên máy thật!" : "Đã tắt chế độ thử, trở về tự động");
}

function syncLandPreviewButtons() {
  const btn = document.getElementById("btnTestLandDevice");
  if (btn) {
    btn.textContent = deviceLandTestOn ? "⏹ Dừng thử" : "▶ Thử ngay";
    btn.classList.toggle("danger-btn", deviceLandTestOn);
    btn.classList.toggle("accent-btn", !deviceLandTestOn);
  }
  const btn2 = document.getElementById("btnPfLandPreviewDev");
  if (btn2) {
    btn2.textContent = deviceLandTestOn ? "⏹ Dừng" : "▶ Thử máy";
    btn2.classList.toggle("active", deviceLandTestOn);
  }
  const sub = document.getElementById("landTestSub");
  if (sub) {
    sub.textContent = deviceLandTestOn
      ? "Đang ép hiển thị bố cục Máy ngang trực tiếp trên thanh trạng thái thật!"
      : "Bật tạm chế độ Máy ngang trên thanh trạng thái thật để tinh chỉnh ngay cả khi đang cầm dọc";
  }
}

async function toggleDeviceLandscapePreview() {
  deviceLandTestOn = !deviceLandTestOn;
  if (deviceLandTestOn && deviceIslandTestOn) {
    deviceIslandTestOn = false;
    const b1 = document.getElementById("btnTestIslandDevice");
    if (b1) { b1.textContent = "▶ Thử ngay"; b1.classList.remove("danger-btn"); b1.classList.add("accent-btn"); }
    const b2 = document.getElementById("btnPf3PreviewDev");
    if (b2) { b2.textContent = "▶ Thử máy"; b2.classList.remove("active"); }
  }
  if (deviceLandTestOn && cfg.landscape && cfg.landscape.mode !== "custom") {
    cfg.landscape.mode = "custom";
    renderAll();
    await saveAndApply(true, false, false);
  }
  syncLandPreviewButtons();
  await ksuExec(`am broadcast -a com.hyperstatusbar.PREVIEW_LANDSCAPE --ez enabled ${deviceLandTestOn} >/dev/null 2>&1`);
  showToast(deviceLandTestOn ? "Đã bật xem thử giao diện Máy ngang trên máy thật!" : "Đã tắt xem thử Máy ngang");
}

function renderAll() {
  ensureProfile3();
  ensureLandscapeProfile();
  document.getElementById("masterEnabled").checked = !!cfg.enabled;
  const isLand = editingProfile === "landscape";
  const hDual = document.getElementById("homeDualRowToggle");
  if (hDual) hDual.checked = isLand ? !!cfg.landscape.dualRow : !!cfg.dualRow.enabled;
  const hDualTitle = document.getElementById("homeDualRowTitle");
  if (hDualTitle) hDualTitle.textContent = isLand ? "Thanh trạng thái 2 hàng (Máy ngang)" : "Thanh trạng thái 2 hàng";
  const hDualSub = document.getElementById("homeDualRowSub");
  if (hDualSub) hDualSub.textContent = isLand
    ? "Bật bố cục 2 dòng riêng cho màn hình ngang (Tắt = 1 hàng gọn)"
    : "Bật bố cục 2 dòng trên/dưới tuỳ biến hoàn toàn";
  const hAc = document.getElementById("homeAutoCollapseToggle");
  if (hAc) hAc.checked = isLand ? !!cfg.landscape.autoCollapseLeft : !!cfg.dualRow.autoCollapseLeft;
  const hAcTitle = document.getElementById("homeAutoCollapseTitle");
  if (hAcTitle) hAcTitle.textContent = isLand ? "Tự thu gọn 1 hàng Bên trái (Máy ngang)" : "Tự thu gọn 1 hàng bên trái khi trống";
  document.querySelectorAll("[data-path]").forEach((el) => {
    const v = getPath(cfg, effectivePath(el.dataset.path));
    if (el.type === "checkbox") el.checked = !!v;
    else if (v !== undefined) el.value = v;
  });
  document.querySelectorAll("[data-val]").forEach((el) => {
    const p = el.dataset.val;
    const v = getPath(cfg, effectivePath(p));
    if (v !== undefined) {
      el.textContent = (p === "dualRow.collapsedMargin" && Number(v) < 0) ? "Tự động" : v;
    }
  });
  document.querySelectorAll("[data-hex]").forEach((el) => {
    const v = getPath(cfg, effectivePath(el.dataset.hex)) || "#00000000";
    el.textContent = isAutoColor(v) ? "Tự động theo nền" : v;
  });
  document.querySelectorAll("[data-swatch]").forEach((el) => {
    const v = getPath(cfg, effectivePath(el.dataset.swatch)) || "#00000000";
    el.style.backgroundColor = argbToCss(v);
  });
  syncBoard3Mount();
  renderBoard();
  renderBoard3();
  renderLivePreview();
}

function setPvIslandState(on) {
  pvIslandOn = !!on;
  const btn = document.getElementById("btnPvIsland");
  if (btn) {
    btn.textContent = pvIslandOn ? "🏝 Đảo: Bật" : "🏝 Đảo: Tắt";
    btn.classList.toggle("active", pvIslandOn);
  }
  renderLivePreview();
}

function navigate(pageId) {
  if (pageId === "resize" && editingProfile === "3row") {
    pageId = "island";
    showToast("Đang mở kích thước, lề & bố cục riêng của 3 dòng");
  } else if (pageId === "resize" && editingProfile === "landscape") {
    pageId = "landscape";
    showToast("Đang mở kích thước, lề & bố cục riêng của Máy ngang");
  }
  currentPageId = pageId;
  document.querySelectorAll(".page").forEach((p) => p.classList.remove("active"));
  document.getElementById("page-" + pageId).classList.add("active");
  document.getElementById("btnBack").classList.toggle("hidden", pageId === "home");
  window.scrollTo(0, 0);
  syncBoard3Mount();
  if (pageId === "other") loadSystemStates();
  if (pageId === "weather") pollSyncedWeather();
  if (pageId === "presets") loadPersonalPresetsInfo();
  if (pageId === "island" && !pvIslandOn) setPvIslandState(true);
  if (pageId === "landscape" && editingProfile !== "landscape") setEditingProfile("landscape", true);
}

// ==================== BỘ CHỌN MÀU ARGB ====================
function openColorPicker(path, title) {
  activeColorPath = effectivePath(path);
  const tag = isProfile3Path(path)
    ? (editingProfile === "3row" ? " (3 dòng)" : (editingProfile === "landscape" ? " (Máy ngang)" : ""))
    : "";
  document.getElementById("colorModalTitle").textContent = (title || "Chọn màu") + tag;
  const { a, r, g, b } = parseArgb(getPath(cfg, activeColorPath) || "#00000000");
  setCpSliders(a, r, g, b);
  document.getElementById("colorModal").classList.remove("hidden");
}

function setCpSliders(a, r, g, b) {
  document.getElementById("cpA").value = a;
  document.getElementById("cpR").value = r;
  document.getElementById("cpG").value = g;
  document.getElementById("cpB").value = b;
  document.getElementById("cpAv").textContent = a;
  document.getElementById("cpRv").textContent = r;
  document.getElementById("cpGv").textContent = g;
  document.getElementById("cpBv").textContent = b;
  const hex = toArgbHex(a, r, g, b);
  document.getElementById("cpHex").value = hex;
  document.getElementById("cpPreview").style.backgroundColor = argbToCss(hex);
}

function initColorPicker() {
  const swGrid = document.getElementById("cpSwatches");
  SWATCH_COLORS.forEach((hex) => {
    const d = document.createElement("div");
    d.className = "cp-sw";
    d.style.backgroundColor = argbToCss(hex);
    d.onclick = () => {
      const { a, r, g, b } = parseArgb(hex);
      setCpSliders(a, r, g, b);
    };
    swGrid.appendChild(d);
  });

  ["cpA", "cpR", "cpG", "cpB"].forEach((id) => {
    document.getElementById(id).addEventListener("input", () => {
      setCpSliders(
        +document.getElementById("cpA").value,
        +document.getElementById("cpR").value,
        +document.getElementById("cpG").value,
        +document.getElementById("cpB").value
      );
    });
  });

  document.getElementById("cpHex").addEventListener("input", (e) => {
    const val = e.target.value.trim();
    if (/^#?[0-9a-fA-F]{6,8}$/.test(val)) {
      const { a, r, g, b } = parseArgb(val);
      setCpSliders(a, r, g, b);
    }
  });

  document.getElementById("btnColorClose").onclick = () => document.getElementById("colorModal").classList.add("hidden");
  document.getElementById("btnColorAuto").onclick = () => {
    if (activeColorPath) {
      setPath(cfg, activeColorPath, "#00000000");
      renderAll();
      scheduleLiveSync(true);
    }
    document.getElementById("colorModal").classList.add("hidden");
  };
  document.getElementById("btnColorApply").onclick = () => {
    if (activeColorPath) {
      const hex = toArgbHex(
        +document.getElementById("cpA").value,
        +document.getElementById("cpR").value,
        +document.getElementById("cpG").value,
        +document.getElementById("cpB").value
      );
      setPath(cfg, activeColorPath, hex);
      renderAll();
      scheduleLiveSync(true);
    }
    document.getElementById("colorModal").classList.add("hidden");
  };
}

// ==================== ĐỌC THÔNG SỐ THẬT CỦA MÁY CHO PREVIEW ====================
async function pollRealDeviceStats() {
  const res = await ksuExec(`cat /sys/class/power_supply/battery/uevent 2>/dev/null | grep -E 'CAPACITY|TEMP|CURRENT_NOW|VOLTAGE_NOW|STATUS'; echo CPU=$(cat /sys/class/thermal/thermal_zone48/temp 2>/dev/null || cat /sys/class/thermal/thermal_zone1/temp 2>/dev/null); grep -E 'MemTotal|MemAvailable' /proc/meminfo 2>/dev/null`);
  if (res.errno === 0 && res.stdout) {
    const lines = res.stdout.split("\n");
    let curr = 0, volt = 0, memTot = 0, memAv = 0;
    for (const l of lines) {
      if (l.startsWith("POWER_SUPPLY_CAPACITY=")) liveStats.batPct = parseInt(l.split("=")[1], 10) || liveStats.batPct;
      if (l.startsWith("POWER_SUPPLY_STATUS=")) liveStats.charging = l.includes("Charging") || l.includes("Full");
      if (l.startsWith("POWER_SUPPLY_TEMP=")) liveStats.batTemp = ((parseInt(l.split("=")[1], 10) || 350) / 10).toFixed(1) + "°C";
      if (l.startsWith("POWER_SUPPLY_CURRENT_NOW=")) {
        const raw = parseInt(l.split("=")[1], 10) || 0;
        curr = Math.abs(raw) > 20000 ? Math.round(raw / 1000) : Math.abs(raw);
        liveStats.currentMa = curr + "mA";
      }
      if (l.startsWith("POWER_SUPPLY_VOLTAGE_NOW=")) {
        const raw = parseInt(l.split("=")[1], 10) || 0;
        volt = raw > 100000 ? raw / 1000000 : raw / 1000;
      }
      if (l.startsWith("CPU=")) {
        let c = parseFloat(l.split("=")[1]) || 0;
        if (c > 1000) c /= 1000;
        if (c > 15 && c < 120) liveStats.cpuTemp = Math.round(c) + "°";
      }
      if (l.startsWith("MemTotal:")) memTot = parseInt(l.replace(/\D+/g, ""), 10) || 0;
      if (l.startsWith("MemAvailable:")) memAv = parseInt(l.replace(/\D+/g, ""), 10) || 0;
    }
    if (volt > 0 && curr > 0) liveStats.watt = ((curr * volt) / 1000).toFixed(1) + "W";
    if (memTot > 0 && memAv > 0) {
      liveStats.ramFreeGb = memAv / (1024 * 1024);
      liveStats.ramUsedGb = Math.max(0, memTot - memAv) / (1024 * 1024);
      liveStats.ramPct = Math.min(100, Math.round(((memTot - memAv) / memTot) * 100));
    }
    renderLivePreview();
  }
  await pollSyncedWeather();
}

function renderWeatherLiveCard() {
  const icEl = document.getElementById("wlIcon");
  const mainEl = document.getElementById("wlMain");
  const subEl = document.getElementById("wlSub");
  if (!icEl || !mainEl || !subEl) return;
  const w = liveStats.weather;
  if (w && w.valid) {
    icEl.textContent = w.iconEmoji || "🌤️";
    const unit = cfg.weather.unit ?? "°C";
    const tStr = unit === "°F" ? (Math.round(w.tempExactC * 9 / 5 + 32) + "°F") : (w.tempC + unit);
    const cityPart = w.city ? `${w.city} • ` : "";
    mainEl.textContent = `${cityPart}${tStr} • ${w.conditionTextVi || "Quang đãng"}`;
    const mins = w.updatedAtMs ? Math.max(0, Math.round((Date.now() - w.updatedAtMs) / 60000)) : 0;
    const ageStr = mins === 0 ? "vừa cập nhật" : `${mins} phút trước`;
    subEl.textContent = `Nguồn: ${w.sourceName || "Tự động"} • ${w.isNight ? "Ban đêm" : "Ban ngày"} • ${ageStr}`;
  } else {
    icEl.textContent = "🌤️";
    mainEl.textContent = "Chưa có dữ liệu đồng bộ";
    subEl.textContent = "Nhấn Đồng bộ để lấy thời tiết chuẩn vị trí thật";
  }
}

async function syncHyperOsCoordsIntoConfig() {
  const res = await ksuExec(`cat /data/user/0/com.miui.weather2/files/loc.json 2>/dev/null`);
  if (res.errno === 0 && res.stdout && res.stdout.includes("latitude")) {
    try {
      const loc = JSON.parse(res.stdout.trim());
      if (loc.latitude && loc.longitude) {
        cfg.weather.lat = Number(loc.latitude);
        cfg.weather.lon = Number(loc.longitude);
        return true;
      }
    } catch (_) {}
  }
  const xml = await ksuExec(`cat /data/user_de/0/com.miui.weather2/shared_prefs/com.miui.weather2_preferences.xml 2>/dev/null`);
  if (xml.errno === 0 && xml.stdout) {
    const latM = xml.stdout.match(/name="location_latitude">([^<]+)</);
    const lonM = xml.stdout.match(/name="location_longitude">([^<]+)</);
    if (latM && lonM) {
      const lat = parseFloat(latM[1]), lon = parseFloat(lonM[1]);
      if (!isNaN(lat) && !isNaN(lon) && Math.abs(lat) > 0.001) {
        cfg.weather.lat = lat;
        cfg.weather.lon = lon;
        return true;
      }
    }
  }
  return false;
}

async function pollSyncedWeather() {
  const res = await ksuExec(`cat /data/user_de/0/com.android.systemui/cache/hyperstatusbar_weather.json 2>/dev/null || cat /data/user/0/com.android.systemui/cache/hyperstatusbar_weather.json 2>/dev/null`);
  if (res.errno === 0 && res.stdout && res.stdout.trim().startsWith("{")) {
    try {
      const parsed = JSON.parse(res.stdout.trim());
      if (parsed && parsed.valid) {
        Object.assign(liveStats.weather, parsed);
        renderWeatherLiveCard();
        renderLivePreview();
        return true;
      }
    } catch (_) {}
  }
  renderWeatherLiveCard();
  return false;
}

async function loadSystemStates() {
  const taps = await ksuExec("settings get system show_touches");
  document.getElementById("sysShowTaps").checked = taps.stdout.trim() === "1";

  const dm = await ksuExec("wm size; wm density");
  const sizeM = dm.stdout.match(/(\d+)x(\d+)/);
  const denM = dm.stdout.match(/(?:Override|Physical) density:\s*(\d+)/g);
  if (sizeM && denM) {
    const w = Math.min(+sizeM[1], +sizeM[2]);
    const lastD = +denM[denM.length - 1].match(/(\d+)/)[1];
    const dp = Math.round(w * 160 / lastD);
    document.getElementById("dpCurrentVal").textContent = dp + " dp";
    document.getElementById("dpInput").value = dp;
  }
}

// ==================== GẮN SỰ KIỆN ====================
function bindAll() {
  document.getElementById("btnBack").onclick = () => navigate("home");
  document.getElementById("btnThemePv").onclick = () => {
    pvLightMode = !pvLightMode;
    renderLivePreview();
    showToast(pvLightMode ? "Nền xem trước: Sáng" : "Nền xem trước: Tối");
  };

  const btnPvIsland = document.getElementById("btnPvIsland");
  if (btnPvIsland) {
    btnPvIsland.onclick = () => {
      setPvIslandState(!pvIslandOn);
      showToast(pvIslandOn ? "Xem trước: Đang hiện Đảo linh động (3 dòng)" : "Xem trước: Đã tắt Đảo linh động");
    };
  }

  document.getElementById("pfTab2")?.addEventListener("click", () => setEditingProfile("2row"));
  document.getElementById("pfTab3")?.addEventListener("click", () => setEditingProfile("3row"));
  document.getElementById("pfTabLand")?.addEventListener("click", () => setEditingProfile("landscape"));
  document.getElementById("btnPf3PreviewDev")?.addEventListener("click", () => toggleDeviceIslandPreview());
  document.getElementById("btnPf3Copy2")?.addEventListener("click", () => {
    copy2RowTo3Row();
    renderAll();
    scheduleLiveSync(true, false, 0);
    showToast("Đã sao chép toàn bộ cài đặt 2 dòng sang hồ sơ 3 dòng!");
  });
  document.getElementById("btnPfLandPreviewDev")?.addEventListener("click", () => toggleDeviceLandscapePreview());
  document.getElementById("btnTestLandDevice")?.addEventListener("click", () => toggleDeviceLandscapePreview());
  document.getElementById("btnPfLandCopy2")?.addEventListener("click", () => {
    copy2RowToLandscape();
    renderAll();
    scheduleLiveSync(true, false, 0);
    showToast("Đã sao chép kiểu chữ & màu màn dọc sang Máy ngang!");
  });
  document.getElementById("btnCopy2ToLand")?.addEventListener("click", () => {
    copy2RowToLandscape();
    renderAll();
    scheduleLiveSync(true, false, 0);
    showToast("Đã sao chép kiểu chữ & màu màn dọc sang Máy ngang!");
  });
  document.getElementById("btnResetLandProfile")?.addEventListener("click", () => {
    resetLandscapeProfile();
    renderAll();
    scheduleLiveSync(true, false, 0);
    showToast("Đã khôi phục hồ sơ Máy ngang về mặc định!");
  });
  document.getElementById("btnOpenLandBoard")?.addEventListener("click", () => {
    setEditingProfile("landscape", true);
    navigate("home");
    showToast("Hãy kéo thả các ô ngay trên bảng bố cục Máy ngang!");
  });
  document.getElementById("btnLandPreset1Row")?.addEventListener("click", () => {
    ensureLandscapeProfile();
    cfg.landscape.mode = "custom";
    cfg.landscape.dualRow = false;
    cfg.landscape.layout = {
      topLeft: ["clock", "notifications", "sys_info"],
      bottomLeft: [],
      topRight: ["temp_info", "power_info", "netspeed", "wifi", "mobile", "battery"],
      bottomRight: [],
      center: []
    };
    renderAll();
    scheduleLiveSync(true, false, 0);
    showToast("Đã áp dụng bố cục Máy ngang 1 hàng Gaming gọn!");
  });
  document.getElementById("btnLandPreset2Row")?.addEventListener("click", () => {
    ensureLandscapeProfile();
    cfg.landscape.mode = "custom";
    cfg.landscape.dualRow = true;
    cfg.landscape.layout = {
      topLeft: ["clock", "date"],
      bottomLeft: ["notifications", "sys_info"],
      topRight: ["status_icons", "wifi", "mobile", "battery"],
      bottomRight: ["temp_info", "power_info", "netspeed"],
      center: []
    };
    renderAll();
    scheduleLiveSync(true, false, 0);
    showToast("Đã áp dụng bố cục Máy ngang 2 hàng đầy đủ thông số!");
  });
  document.getElementById("btnLandPresetFromPort")?.addEventListener("click", () => {
    ensureLandscapeProfile();
    cfg.landscape.mode = "custom";
    cfg.landscape.dualRow = !!cfg.dualRow.enabled;
    cfg.landscape.layout = structuredClone(cfg.layout);
    renderAll();
    scheduleLiveSync(true, false, 0);
    showToast("Đã sao chép bố cục từ màn hình dọc sang Máy ngang!");
  });
  document.getElementById("btnCopy2To3")?.addEventListener("click", () => {
    copy2RowTo3Row();
    renderAll();
    scheduleLiveSync(true, false, 0);
    showToast("Đã sao chép toàn bộ cài đặt 2 dòng sang hồ sơ 3 dòng!");
  });
  document.getElementById("btnReset3Profile")?.addEventListener("click", () => {
    reset3RowProfile();
    renderAll();
    scheduleLiveSync(true, false, 0);
    showToast("Đã đặt lại hồ sơ 3 dòng về mặc định!");
  });

  const btnTestIslandDevice = document.getElementById("btnTestIslandDevice");
  if (btnTestIslandDevice) {
    btnTestIslandDevice.onclick = () => toggleDeviceIslandPreview();
  }

  document.getElementById("btnTile3Close").onclick = () => document.getElementById("tileModal3").classList.add("hidden");
  document.querySelectorAll("[data-move3]").forEach((btn) => {
    btn.onclick = () => {
      if (activeTile3) {
        moveTile3To(activeTile3.id, btn.dataset.move3);
        scheduleLiveSync(true, false, 0);
      }
      document.getElementById("tileModal3").classList.add("hidden");
    };
  });
  document.getElementById("btnShift3Left").onclick = () => shiftTile3(-1);
  document.getElementById("btnShift3Right").onclick = () => shiftTile3(1);

  document.getElementById("btnIslandPresetDefault").onclick = () => {
    cfg.island.layout3 = structuredClone(DEFAULT_LAYOUT3);
    renderBoard3();
    scheduleLiveSync(true, false, 0);
    showToast("Đã đặt bố cục 3 dòng mặc định!");
  };
  document.getElementById("btnIslandPresetFrom2").onclick = () => {
    const lAll = [...(cfg.layout.topLeft || []), ...(cfg.layout.bottomLeft || [])];
    const rAll = [...(cfg.layout.topRight || []), ...(cfg.layout.bottomRight || [])];
    const split3 = (arr) => {
      const r1 = [], r2 = [], r3 = [];
      arr.forEach((id, i) => {
        if (i < Math.ceil(arr.length / 3)) r1.push(id);
        else if (i < Math.ceil((arr.length * 2) / 3)) r2.push(id);
        else r3.push(id);
      });
      return [r1, r2, r3];
    };
    const [l1, l2, l3] = split3(lAll);
    const [r1, r2, r3] = split3(rAll);
    cfg.island.layout3 = { row1Left: l1, row2Left: l2, row3Left: l3, row1Right: r1, row2Right: r2, row3Right: r3 };
    renderBoard3();
    scheduleLiveSync(true, false, 0);
    showToast("Đã chia tự động bố cục 2 dòng sang 3 dòng!");
  };
  document.getElementById("btnIslandPresetMinimal").onclick = () => {
    cfg.island.layout3 = {
      row1Left: ["clock"], row2Left: ["date"], row3Left: ["notifications"],
      row1Right: ["mobile", "battery"], row2Right: ["wifi", "status_icons"], row3Right: ["netspeed"]
    };
    renderBoard3();
    scheduleLiveSync(true, false, 0);
    showToast("Đã áp dụng bố cục 3 dòng siêu gọn!");
  };

  const btnPvNotif = document.getElementById("btnPvNotif");
  if (btnPvNotif) {
    btnPvNotif.onclick = () => {
      pvHasNotif = !pvHasNotif;
      btnPvNotif.textContent = pvHasNotif ? "🔔 Có TB" : "🔕 0 TB";
      btnPvNotif.classList.toggle("off", !pvHasNotif);
      renderLivePreview();
      showToast(pvHasNotif ? "Xem trước: Đang có thông báo (2 hàng)" : "Xem trước: Không có thông báo (thử thu gọn 1 hàng)");
    };
  }

  const btnPvWifi = document.getElementById("btnPvWifi");
  if (btnPvWifi) {
    btnPvWifi.onclick = () => {
      pvWifiOn = !pvWifiOn;
      btnPvWifi.textContent = pvWifiOn ? "📡 Wi-Fi: Bật" : "📡 Wi-Fi: Tắt";
      btnPvWifi.classList.toggle("accent-btn", !pvWifiOn);
      renderLivePreview();
      showToast(pvWifiOn ? "Xem trước: Giả lập đang kết nối Wi-Fi" : "Xem trước: Giả lập đã tắt Wi-Fi (dùng 5G/4G)");
    };
  }

  document.querySelectorAll("[data-nav]").forEach((btn) => {
    btn.onclick = () => navigate(btn.dataset.nav);
  });

  document.getElementById("masterEnabled").onchange = (e) => {
    cfg.enabled = e.target.checked;
    scheduleLiveSync(true, false, 0);
  };

  document.getElementById("boardHeadMid")?.addEventListener("click", () => {
    if (editingProfile !== "landscape") return;
    ensureLandscapeProfile();
    cfg.landscape.dualRow = !cfg.landscape.dualRow;
    renderAll();
    scheduleLiveSync(true, false, 0);
    showToast(cfg.landscape.dualRow ? "Máy ngang: Đã bật bố cục 2 hàng!" : "Máy ngang: Đã chuyển sang 1 hàng gọn!");
  });

  document.getElementById("homeDualRowToggle")?.addEventListener("change", (e) => {
    if (editingProfile === "landscape") {
      ensureLandscapeProfile();
      cfg.landscape.dualRow = e.target.checked;
    } else {
      cfg.dualRow.enabled = e.target.checked;
    }
    renderAll();
    scheduleLiveSync(true, false, 0);
  });

  document.getElementById("homeAutoCollapseToggle")?.addEventListener("change", (e) => {
    if (editingProfile === "landscape") {
      ensureLandscapeProfile();
      cfg.landscape.autoCollapseLeft = e.target.checked;
    } else {
      cfg.dualRow.autoCollapseLeft = e.target.checked;
    }
    renderAll();
    scheduleLiveSync(true, false, 0);
  });

  document.querySelectorAll("[data-path]").forEach((el) => {
    const p = el.dataset.path;
    const ev = (el.type === "range" || el.type === "text") ? "input" : "change";
    el.addEventListener(ev, () => {
      let val = el.type === "checkbox" ? el.checked : ((el.type === "range" || el.dataset.num === "1") ? Number(el.value) : el.value);
      const effP = effectivePath(p);
      setPath(cfg, effP, val);
      // Nếu đang chỉnh hồ sơ 3 dòng và tự đổi số dòng của Mạng / Nhiệt độ / mA-W / RAM -> tự tắt ép 1 dòng gọn để áp dụng đúng!
      if (editingProfile === "3row" && cfg.island && cfg.island.compactSingleLine
          && (p === "netspeed.style" || p === "tempInfo.twoRows" || p === "powerInfo.twoRows" || p === "sysInfo.twoRows")) {
        cfg.island.compactSingleLine = false;
        document.querySelectorAll('[data-path="island.compactSingleLine"]').forEach((cb) => { cb.checked = false; });
        showToast("Đã tự tắt 'Ép 1 dòng gọn' để dùng đúng số dòng bạn chọn cho 3 dòng!");
      }
      // Sync any duplicate controls sharing the same data-path (e.g. Home + Subpage quick toggle)
      document.querySelectorAll(`[data-path="${p}"]`).forEach((other) => {
        if (other === el) return;
        if (other.type === "checkbox") other.checked = !!val;
        else other.value = val;
      });
      document.querySelectorAll(`[data-val="${p}"]`).forEach((valEl) => {
        valEl.textContent = (p === "dualRow.collapsedMargin" && Number(val) < 0) ? "Tự động" : val;
      });
      const isSliderOrText = (el.type === "range" || el.type === "text");
      const demoClock = (p === "clock.digitsAnim");
      const refreshWeather = (p === "weather.source" || p === "weather.autoSync" || p === "weather.city");
      if (p === "weather.unit") renderWeatherLiveCard();
      if (p === "landscape.dualRow" || p === "landscape.autoCollapseLeft" || p === "dualRow.autoCollapseLeft") {
        renderAll();
      }
      if (p === "landscape.mode") {
        cfg.dualRow.landscapeMode = val;
      }
      if (p === "system.hideGesturePill" && val === true) {
        // Đảm bảo không bật "Ẩn chỉ báo" gốc của HyperOS để giữ nguyên 100% cảm ứng ấn giữ tìm kiếm!
        ksuExec("settings put global hide_gesture_line 0 >/dev/null 2>&1");
        showToast("Đã ẩn thanh cử chỉ (vẫn giữ nguyên ấn giữ tìm kiếm)!");
      }
      scheduleLiveSync(true, demoClock, isSliderOrText ? 90 : 0);
      if (refreshWeather) {
        clearTimeout(window._wpoll);
        window._wpoll = setTimeout(() => pollSyncedWeather(), 1600);
      }
    });
  });

  document.querySelectorAll("[data-pick]").forEach((row) => {
    row.onclick = () => {
      const title = row.querySelector("b")?.textContent || "Chọn màu";
      openColorPicker(row.dataset.pick, title);
    };
  });

  document.querySelectorAll("[data-datefmt]").forEach((btn) => {
    btn.onclick = () => {
      setPath(cfg, effectivePath("date.format"), btn.dataset.datefmt);
      renderAll();
      scheduleLiveSync(true, false, 0);
    };
  });

  document.querySelectorAll("[data-templbl]").forEach((btn) => {
    btn.onclick = () => {
      const [bLbl, cLbl] = btn.dataset.templbl.split("|");
      setPath(cfg, effectivePath("tempInfo.batteryLabel"), bLbl);
      setPath(cfg, effectivePath("tempInfo.cpuLabel"), cLbl);
      renderAll();
      scheduleLiveSync(true, false, 0);
    };
  });

  document.querySelectorAll("[data-ctext]").forEach((btn) => {
    btn.onclick = () => {
      setPath(cfg, effectivePath("customText.text"), btn.dataset.ctext);
      renderAll();
      scheduleLiveSync(true, false, 0);
    };
  });

  document.querySelectorAll("[data-clkgrad]").forEach((btn) => {
    btn.onclick = () => {
      const [c1, c2, ang] = btn.dataset.clkgrad.split("|");
      setPath(cfg, effectivePath("clock.gradient"), true);
      setPath(cfg, effectivePath("clock.color"), c1);
      setPath(cfg, effectivePath("clock.color2"), c2);
      setPath(cfg, effectivePath("clock.gradientAngle"), ang || "horiz");
      renderAll();
      scheduleLiveSync(true, false, 0);
      showToast("Đã áp dụng mẫu Đồng hồ Gradient!");
    };
  });

  document.querySelectorAll("[data-theme-preset]").forEach((btn) => {
    btn.onclick = () => applyBuiltInPreset(btn.dataset.themePreset);
  });
  document.querySelectorAll("[data-save-slot]").forEach((btn) => {
    btn.onclick = () => savePersonalSlot(btn.dataset.saveSlot);
  });
  document.querySelectorAll("[data-load-slot]").forEach((btn) => {
    btn.onclick = () => loadPersonalSlot(btn.dataset.loadSlot);
  });
  document.getElementById("btnExportBackup")?.addEventListener("click", exportBackupFile);
  document.getElementById("btnImportBackup")?.addEventListener("click", importBackupFile);

  document.getElementById("btnTileClose").onclick = () => document.getElementById("tileModal").classList.add("hidden");
  document.querySelectorAll("[data-move]").forEach((btn) => {
    btn.onclick = () => {
      if (activeTile) {
        moveTileTo(activeTile.id, btn.dataset.move);
        scheduleLiveSync(true);
      }
      document.getElementById("tileModal").classList.add("hidden");
    };
  });
  document.getElementById("btnShiftLeft").onclick = () => shiftTile(-1);
  document.getElementById("btnShiftRight").onclick = () => shiftTile(1);

  document.getElementById("btnApply").onclick = () => saveAndApply(false, false);
  document.getElementById("btnTestClockAnim").onclick = () => {
    saveAndApply(true, true);
    triggerPreviewClockAnim();
    showToast("Đã chạy thử hiệu ứng đổi số trên đồng hồ!");
  };
  document.getElementById("selClockAnim").addEventListener("change", () => {
    triggerPreviewClockAnim();
    setTimeout(() => saveAndApply(true, true), 180);
  });
  document.getElementById("btnRestartUI").onclick = async () => {
    await saveAndApply(true);
    await ksuExec("PID=$(pidof com.android.systemui); [ -n \"$PID\" ] && kill -9 $PID");
    showToast("Đang khởi động lại SystemUI...");
  };

  document.querySelectorAll("[data-wcity]").forEach((btn) => {
    btn.onclick = async () => {
      cfg.weather.city = btn.dataset.wcity;
      if (!cfg.weather.city) await syncHyperOsCoordsIntoConfig();
      renderAll();
      await saveAndApply(true, false, true);
      showToast(cfg.weather.city ? `Đang đồng bộ thời tiết ${cfg.weather.city}...` : "Đang đồng bộ theo vị trí tự động...");
      setTimeout(() => pollSyncedWeather(), 1600);
    };
  });

  document.getElementById("btnFetchWeather").onclick = async () => {
    showToast("Đang đồng bộ thời tiết thực tế...");
    await syncHyperOsCoordsIntoConfig();
    cfg.weather.autoSync = true;
    await saveAndApply(true, false, true);
    setTimeout(async () => {
      const ok = await pollSyncedWeather();
      if (ok && liveStats.weather.valid) {
        const w = liveStats.weather;
        cfg.weather.text = w.tempC + (cfg.weather.unit || "°C");
        renderAll();
        showToast(`Đã đồng bộ: ${w.iconEmoji} ${w.tempC}°C (${w.conditionTextVi}) — ${w.sourceName}`);
      } else {
        showToast("Đang chờ phản hồi mạng/HyperOS, thử lại sau vài giây");
      }
    }, 1800);
  };

  document.querySelectorAll("[data-hz]").forEach((btn) => {
    btn.onclick = async () => {
      const hz = btn.dataset.hz;
      if (hz === "auto") {
        await ksuExec("settings delete system min_refresh_rate; settings delete system peak_refresh_rate");
        showToast("Đã khôi phục tần số quét mặc định");
      } else {
        await ksuExec(`settings put system min_refresh_rate ${hz}.0; settings put system peak_refresh_rate ${hz}.0`);
        showToast(`Đã khoá tần số quét ${hz}Hz`);
      }
    };
  });

  document.getElementById("btnToggleJoyose").onclick = async () => {
    await ksuExec("pm disable-user --user 0 com.xiaomi.joyose 2>/dev/null || pm disable com.xiaomi.joyose 2>/dev/null");
    showToast("Đã tắt giới hạn FPS của Joyose!");
  };

  document.getElementById("btnHideVolteSys").onclick = async () => {
    await ksuExec("settings put secure icon_blacklist volte,vowifi,ims");
    showToast("Đã ẩn VoLTE / VoWiFi hệ thống!");
  };

  document.getElementById("sysShowTaps").onchange = async (e) => {
    await ksuExec(`settings put system show_touches ${e.target.checked ? 1 : 0}`);
    showToast("Hiển thị chạm: " + (e.target.checked ? "Bật" : "Tắt"));
  };

  document.getElementById("btnApplyDp").onclick = async () => {
    const dp = parseInt(document.getElementById("dpInput").value, 10);
    if (!dp || dp < 300 || dp > 650) { showToast("Giá trị DP hợp lệ từ 300 đến 650"); return; }
    const sz = await ksuExec("wm size");
    const m = sz.stdout.match(/(\d+)x(\d+)/);
    if (m) {
      const w = Math.min(+m[1], +m[2]);
      const density = Math.round(w * 160 / dp);
      await ksuExec(`wm density ${density}`);
      document.getElementById("dpCurrentVal").textContent = dp + " dp";
      showToast(`Đã đặt ${dp} dp (mật độ ${density})`);
    }
  };

  document.getElementById("btnResetDp").onclick = async () => {
    await ksuExec("wm density reset");
    loadSystemStates();
    showToast("Đã khôi phục DPI gốc của máy");
  };

  document.getElementById("btnPwrSysUI").onclick = () => ksuExec("PID=$(pidof com.android.systemui); [ -n \"$PID\" ] && kill -9 $PID");
  document.getElementById("btnPwrReboot").onclick = () => ksuExec("svc power reboot");
  document.getElementById("btnPwrRecovery").onclick = () => ksuExec("svc power reboot recovery");
  document.getElementById("btnPwrFastboot").onclick = () => ksuExec("svc power reboot bootloader");

  document.getElementById("btnResetAll").onclick = async () => {
    cfg = structuredClone(DEFAULT_CONFIG);
    renderAll();
    await saveAndApply(false);
  };
}

async function loadConfig() {
  const res = await ksuExec(`cat "${CFG_PATH}" 2>/dev/null || cat "${DEFAULT_PATH}" 2>/dev/null`);
  if (res.errno === 0 && res.stdout && res.stdout.trim().startsWith("{")) {
    try {
      const parsed = JSON.parse(res.stdout);
      // Tự động chuyển đổi cấu hình cũ device_info -> tách thành 2 cục temp_info & power_info
      if (parsed.layout) {
        ["topLeft", "topRight", "bottomLeft", "bottomRight", "center"].forEach((z) => {
          if (Array.isArray(parsed.layout[z]) && parsed.layout[z].includes("device_info")) {
            parsed.layout[z] = parsed.layout[z].flatMap((x) => x === "device_info" ? ["temp_info", "power_info"] : [x]);
          }
        });
      }
      if (parsed.deviceInfo && !parsed.tempInfo) {
        parsed.tempInfo = {
          show: !!parsed.deviceInfo.show,
          batteryTemp: parsed.deviceInfo.batteryTemp !== false,
          cpuTemp: !!parsed.deviceInfo.cpuTemp,
          twoRows: parsed.deviceInfo.twoRows !== false,
          showLabel: true,
          size: parsed.deviceInfo.size || 8,
          color: parsed.deviceInfo.color || "#00000000"
        };
      }
      if (parsed.deviceInfo && !parsed.powerInfo) {
        parsed.powerInfo = {
          show: !!parsed.deviceInfo.show,
          current: parsed.deviceInfo.current !== false,
          watt: !!parsed.deviceInfo.watt,
          chargingOnly: !!parsed.deviceInfo.chargingOnly,
          twoRows: parsed.deviceInfo.twoRows !== false,
          size: parsed.deviceInfo.size || 8,
          color: parsed.deviceInfo.color || "#00000000"
        };
      }
      if (!parsed.landscape && parsed.dualRow && parsed.dualRow.landscapeMode) {
        parsed.landscape = { mode: parsed.dualRow.landscapeMode };
      }
      cfg = deepMerge(structuredClone(DEFAULT_CONFIG), parsed);
    } catch (_) {}
  }
  ensureProfile3();
  ensureLandscapeProfile();
  await syncHyperOsCoordsIntoConfig();
  renderAll();
  pollRealDeviceStats();
}

function triggerPreviewClockAnim() {
  const pc = getPreviewCfg();
  const el = document.querySelector(".pv-clock-el");
  if (!el || !pc.clock.digitsAnim || pc.clock.digitsAnim === "none") return;
  el.classList.remove("anim-move_down", "anim-move_up", "anim-fade", "anim-scale");
  void el.offsetWidth;
  el.classList.add("anim-" + pc.clock.digitsAnim);
}

// Cập nhật đồng hồ & nhấp nháy dấu : mỗi giây trên khung xem trước
let lastPvClock = "";
setInterval(() => {
  pvColonOn = !pvColonOn;
  const nextStr = formatPreviewClock(getPreviewCfg());
  const changed = lastPvClock && nextStr.replace(/[: ]/g, "") !== lastPvClock.replace(/[: ]/g, "");
  lastPvClock = nextStr;
  renderLivePreview();
  if (changed) triggerPreviewClockAnim();
}, 1000);

// ==================== PRESET DỰNG SẴN, Ô CÁ NHÂN & SAO LƯU ====================
function applyBuiltInPreset(id) {
  const next = structuredClone(DEFAULT_CONFIG);
  if (id === "ios_clean") {
    next.layout = { topLeft: ["clock"], bottomLeft: ["notifications"], topRight: ["status_icons", "wifi", "mobile", "battery"], bottomRight: ["netspeed"], center: [] };
    next.clock.color = "#00000000"; next.clock.font = "bold"; next.clock.size = 13; next.clock.showSeconds = false;
    next.date.show = false;
    next.signal.style = "ios";
    next.tempInfo.show = false; next.powerInfo.show = false;
    next.netspeed.style = "one_line"; next.netspeed.showArrows = false; next.netspeed.color = "#00000000";
    next.battery.barEnabled = false;
    next.island.layout3 = { row1Left: ["clock"], row2Left: ["notifications"], row3Left: [], row1Right: ["mobile", "wifi", "battery"], row2Right: ["status_icons"], row3Right: ["netspeed"] };
  } else if (id === "gaming_pro") {
    next.layout = { topLeft: ["clock", "date"], bottomLeft: ["notifications", "sys_info"], topRight: ["status_icons", "wifi", "mobile", "battery"], bottomRight: ["temp_info", "power_info", "netspeed"], center: [] };
    next.clock.color = "#FF00E676"; next.clock.showSeconds = true;
    next.tempInfo.dynamicColor = true; next.powerInfo.dynamicColor = true;
    next.sysInfo.show = true; next.sysInfo.ram = true; next.sysInfo.hz = true; next.sysInfo.ramColor = "#FF29B6F6"; next.sysInfo.hzColor = "#FFFFD740";
    next.netspeed.unitStyle = "per_sec"; next.netspeed.upColor = "#FFFF80AB"; next.netspeed.downColor = "#FF00E676";
    next.style.textShadow = true; next.style.shadowStrength = 70;
    next.island.layout3 = { row1Left: ["clock"], row2Left: ["sys_info"], row3Left: ["notifications"], row1Right: ["mobile", "wifi", "battery"], row2Right: ["temp_info", "power_info"], row3Right: ["netspeed", "status_icons"] };
  } else if (id === "neon_cyber") {
    next.layout = { topLeft: ["clock", "custom_text"], bottomLeft: ["date", "notifications"], topRight: ["status_icons", "wifi", "mobile", "battery"], bottomRight: ["temp_info", "power_info", "netspeed"], center: [] };
    next.clock.color = "#FF00E5FF"; next.clock.font = "bold";
    next.customText.show = true; next.customText.text = "⚡ HYPER"; next.customText.gradient = true; next.customText.color = "#FF00E676"; next.customText.color2 = "#FFE040FB";
    next.tempInfo.dynamicColor = true; next.powerInfo.dynamicColor = true;
    next.netspeed.upColor = "#FFE040FB"; next.netspeed.downColor = "#FF00E5FF";
    next.iconBg.enabled = true; next.iconBg.color = "#660A1224"; next.iconBg.cornerRadius = 10;
    next.style.textShadow = true; next.style.shadowStrength = 75;
    next.battery.barEnabled = true; next.battery.barGradient = true;
    next.island.layout3 = { row1Left: ["clock"], row2Left: ["custom_text"], row3Left: ["notifications"], row1Right: ["mobile", "wifi", "battery"], row2Right: ["temp_info", "power_info"], row3Right: ["netspeed", "status_icons"] };
  } else if (id === "minimal_1row") {
    next.dualRow.enabled = false;
    next.layout = { topLeft: ["clock", "notifications"], bottomLeft: [], topRight: ["netspeed", "wifi", "mobile", "battery"], bottomRight: [], center: [] };
    next.clock.color = "#00000000"; next.clock.size = 14;
    next.netspeed.style = "one_line"; next.netspeed.showArrows = false;
    next.battery.barEnabled = false;
  }
  // Keep user's weather location coords & sync settings intact!
  next.weather.city = cfg.weather.city || "";
  next.weather.lat = cfg.weather.lat || 0;
  next.weather.lon = cfg.weather.lon || 0;
  cfg = next;
  copy2RowTo3Row();
  copy2RowToLandscape();
  renderAll();
  scheduleLiveSync(false, false, 0);
  const names = { hyper_pro: "HyperOS Pro", ios_clean: "iOS Tối giản", gaming_pro: "Gaming Telemetry", neon_cyber: "Neon Cyber Gradient", minimal_1row: "Siêu gọn 1 hàng" };
  showToast("Đã áp dụng bộ giao diện: " + (names[id] || id));
}

async function readPersonalPresetsObj() {
  const res = await ksuExec(`cat "${PRESETS_PATH}" 2>/dev/null`);
  if (res.errno === 0 && res.stdout && res.stdout.trim().startsWith("{")) {
    try { return JSON.parse(res.stdout.trim()); } catch (_) {}
  }
  return {};
}

async function loadPersonalPresetsInfo() {
  const data = await readPersonalPresetsObj();
  [1, 2, 3].forEach((n) => {
    const sub = document.getElementById("slotSub" + n);
    if (!sub) return;
    const item = data["slot" + n];
    sub.textContent = item && item.savedAt ? `Đã lưu lúc ${item.savedAt}` : "Chưa lưu";
  });
}

async function savePersonalSlot(n) {
  const data = await readPersonalPresetsObj();
  const now = new Date();
  const ts = `${String(now.getHours()).padStart(2,"0")}:${String(now.getMinutes()).padStart(2,"0")} ${now.getDate()}/${now.getMonth()+1}`;
  data["slot" + n] = { savedAt: ts, config: structuredClone(cfg) };
  const b64 = btoa(unescape(encodeURIComponent(JSON.stringify(data))));
  const res = await ksuExec(`mkdir -p /data/adb/hyperstatusbar && printf '%s' '${b64}' | base64 -d > "${PRESETS_PATH}" && chmod 0644 "${PRESETS_PATH}"`);
  if (res.errno === 0) {
    loadPersonalPresetsInfo();
    showToast(`Đã lưu toàn bộ cấu hình vào Ô cá nhân #${n}!`);
  } else {
    showToast("Lỗi lưu Ô cá nhân #" + n);
  }
}

async function loadPersonalSlot(n) {
  const data = await readPersonalPresetsObj();
  const item = data["slot" + n];
  if (!item || !item.config) {
    showToast(`Ô cá nhân #${n} đang trống!`);
    return;
  }
  cfg = deepMerge(structuredClone(DEFAULT_CONFIG), item.config);
  ensureProfile3();
  ensureLandscapeProfile();
  renderAll();
  await saveAndApply(true, false, false);
  showToast(`Đã nạp Ô cá nhân #${n} thành công!`);
}

async function exportBackupFile() {
  const b64 = btoa(unescape(encodeURIComponent(JSON.stringify(cfg, null, 2))));
  const res = await ksuExec(`mkdir -p /sdcard/Download && printf '%s' '${b64}' | base64 -d > "${BACKUP_PATH}"`);
  showToast(res.errno === 0 ? "Đã xuất sao lưu: Download/HyperStatusBar_backup.json" : "Lỗi xuất file sao lưu!");
}

async function importBackupFile() {
  const res = await ksuExec(`cat "${BACKUP_PATH}" 2>/dev/null`);
  if (res.errno !== 0 || !res.stdout || !res.stdout.trim().startsWith("{")) {
    showToast("Không tìm thấy file Download/HyperStatusBar_backup.json!");
    return;
  }
  try {
    const parsed = JSON.parse(res.stdout.trim());
    cfg = deepMerge(structuredClone(DEFAULT_CONFIG), parsed);
    ensureProfile3();
    ensureLandscapeProfile();
    renderAll();
    await saveAndApply(true, false, false);
    showToast("Đã khôi phục toàn bộ cấu hình 2 dòng + 3 dòng + Máy ngang!");
  } catch (_) {
    showToast("File sao lưu bị lỗi định dạng JSON!");
  }
}

initColorPicker();
bindAll();
loadConfig();
