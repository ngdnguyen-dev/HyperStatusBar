const CFG_PATH = "/data/adb/hyperstatusbar/config.json";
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
  { id: "power_info", icon: "⚡", short: "mA/W", color: "#FFC107" }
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
    enabled: true, showOnLockscreen: true, controlCenterBarMode: "smart",
    autoCollapseLeft: true, autoCollapseRight: false, autoCollapseMode: "auto",
    collapsedScale: 110, collapsedMargin: -1, autoCollapseAnim: true,
    heightPx: 0, marginTop: 0, marginHoriz: 0, marginCorners: 20,
    row1MarginLeft: 18, row1MarginRight: 18, row2MarginLeft: 6, row2MarginRight: 6, rowGap: 0, slotGap: 2,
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
    dualRowSignal: true, style: "ios", scale: 100, offsetY: 0, spacing: 0,
    hideMobileType: false, typeSize: 11, typeBold: true, typeColor: "#00000000", typeGap: 2, typeOffsetY: 0,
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
    show: true, size: 13, spacing: 2, color: "#FF2196F3", font: "bold",
    showSeconds: false, format24h: true, leadingZero: false, blinkingColon: false,
    digitsAnim: "move_down", offsetY: 0
  },
  date: {
    show: true, color: "#00000000", size: 10, spacing: 2, offsetY: 0, font: "default",
    customFormatEnabled: true, format: "EEE d MMM"
  },
  netspeed: {
    style: "two_lines", size: 8, spacing: 2, offsetY: 0, verticalHeight: 45,
    color: "#FF2196F3", upColor: "#00000000", downColor: "#00000000", intervalMs: 1000, hideZero: false, font: "default"
  },
  weather: {
    show: false, animEnabled: false, animStyle: "rain_clouds",
    color: "#FFF44336", size: 11, spacing: 2, offsetY: 0, text: "24°C", icon: "", font: "default"
  },
  tempInfo: {
    show: true, batteryTemp: true, cpuTemp: true, batteryLabel: "Pin ", cpuLabel: "CPU ",
    unit: "°C", batteryDecimal: true, twoRows: true, lineSpacing: 88, size: 8, bold: false,
    spacing: 2, offsetY: 0, color: "#00000000", batteryColor: "#00000000", cpuColor: "#00000000"
  },
  powerInfo: {
    show: true, current: true, watt: true, currentUnit: "mA", wattUnit: "W",
    showSign: false, wattDecimal: true, chargingOnly: false, twoRows: true, lineSpacing: 88,
    size: 8, bold: false, spacing: 2, offsetY: 0, color: "#00000000", currentColor: "#00000000", wattColor: "#00000000"
  },
  notifications: { reverseOrder: false, colored: true, color: "#00000000", size: 100, scale: 100, spacing: 0, offsetY: 0 },
  statusIcons: {
    color: "#00000000", size: 100, scale: 100, spacing: 0, offsetY: 0,
    hideAlarm: false, hideBluetooth: false, hideNfc: false, hideVpn: false,
    hideHeadset: false, hideMute: false, hidePrivacyDots: false
  },
  iconBg: { enabled: false, color: "#66000000", cornerRadius: 10 },
  island: { scale: 100, offsetY: 0 }
};

let cfg = structuredClone(DEFAULT_CONFIG);
let activeColorPath = null;
let activeTile = null;
let autoSaveTimer = null;
let pvLightMode = false;
let pvHasNotif = true;
let pvColonOn = true;
let pvWeatherRaf = null;
let pvParticles = [];

// Dữ liệu thực tế từ máy cho khung xem trước (cập nhật định kỳ khi chạy trong KSU)
const liveStats = {
  batPct: 72,
  charging: true,
  batTemp: "38.2°C",
  cpuTemp: "54°",
  currentMa: "516mA",
  watt: "2.0W"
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

async function saveAndApply(silent = false, demoClock = false) {
  const jsonStr = JSON.stringify(cfg, null, 2);
  const b64 = btoa(unescape(encodeURIComponent(jsonStr)));
  const extraDemo = demoClock ? " --ez demo_clock true" : "";
  const cmd = [
    `mkdir -p /data/adb/hyperstatusbar`,
    `printf '%s' '${b64}' | base64 -d > "${CFG_PATH}"`,
    `chmod 0644 "${CFG_PATH}"`,
    `am broadcast -a com.hyperstatusbar.RELOAD_CONFIG --es config_b64 "${b64}"${extraDemo} >/dev/null 2>&1`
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

function formatPreviewClock() {
  const now = new Date();
  let h = now.getHours();
  if (!cfg.clock.format24h) h = h % 12 || 12;
  const hStr = cfg.clock.leadingZero ? String(h).padStart(2, "0") : String(h);
  const mStr = String(now.getMinutes()).padStart(2, "0");
  const sStr = String(now.getSeconds()).padStart(2, "0");
  const sep = (cfg.clock.blinkingColon && !pvColonOn) ? " " : ":";
  return hStr + sep + mStr + (cfg.clock.showSeconds ? sep + sStr : "");
}

function formatPreviewDate() {
  const now = new Date();
  const daysShort = ["CN", "Th 2", "Th 3", "Th 4", "Th 5", "Th 6", "Th 7"];
  const daysFull = ["Chủ nhật", "Thứ 2", "Thứ 3", "Thứ 4", "Thứ 5", "Thứ 6", "Thứ 7"];
  const d = now.getDate();
  const m = now.getMonth() + 1;
  const y = String(now.getFullYear()).slice(-2);
  const fmt = (cfg.date.customFormatEnabled && cfg.date.format) ? cfg.date.format : "EEE d MMM";
  if (fmt.includes("EEEE")) return `${daysFull[now.getDay()]} ${d} Thg ${m}`;
  if (fmt.includes("EEE")) return `${daysShort[now.getDay()]} ${d} Thg ${m}`;
  if (fmt.includes("yy")) return `${String(d).padStart(2,"0")}/${String(m).padStart(2,"0")}/${y}`;
  return `${String(d).padStart(2,"0")}/${String(m).padStart(2,"0")}`;
}

function buildSignalSvg(baseTint) {
  const sc = (cfg.signal.scale || 100) / 100;
  const s1Col = argbToCss(cfg.signal.color, baseTint);
  const s2Col = argbToCss(cfg.signal.sim2Color, s1Col);
  const typeCol = argbToCss(cfg.signal.typeColor, s1Col);
  const dimCol = pvLightMode ? "rgba(0,0,0,0.22)" : "rgba(255,255,255,0.28)";
  const st = cfg.signal.style || "ios";
  const dual = !!cfg.signal.dualRowSignal;
  const w = (st === "ios" ? 18.0 : 19.5) * sc;
  const h = 13.0 * sc;

  let shapes = "";
  if (dual) {
    if (st === "ios") {
      const gap = 1.5 * sc, bw = (w - gap * 3) / 4, r = bw / 2;
      const dotH = Math.max(2.1 * sc, h * 0.18), gapY = 1.5 * sc, topH = h - dotH - gapY;
      const fracs = [0.46, 0.64, 0.82, 1.0];
      for (let i = 0; i < 4; i++) {
        const x = i * (bw + gap);
        const bh = Math.max(bw, topH * fracs[i]);
        shapes += `<rect x="${x.toFixed(1)}" y="${(topH - bh).toFixed(1)}" width="${bw.toFixed(1)}" height="${bh.toFixed(1)}" rx="${r.toFixed(1)}" fill="${i < 4 ? s1Col : dimCol}"/>`;
        shapes += `<rect x="${x.toFixed(1)}" y="${(topH + gapY).toFixed(1)}" width="${bw.toFixed(1)}" height="${dotH.toFixed(1)}" rx="${(dotH/2).toFixed(1)}" fill="${i < 3 ? s2Col : dimCol}"/>`;
      }
    } else if (st === "dots") {
      const gap = 1.3 * sc, d = Math.min((w - gap * 4) / 5, (h - 2.0 * sc) / 2), r = d / 2;
      for (let i = 0; i < 5; i++) {
        const cx = i * (d + gap) + r;
        shapes += `<circle cx="${cx.toFixed(1)}" cy="${(h*0.26).toFixed(1)}" r="${r.toFixed(1)}" fill="${i < 5 ? s1Col : dimCol}"/>`;
        shapes += `<circle cx="${cx.toFixed(1)}" cy="${(h*0.74).toFixed(1)}" r="${r.toFixed(1)}" fill="${i < 4 ? s2Col : dimCol}"/>`;
      }
    } else if (st === "bars2") {
      const gap = 1.2 * sc, bw = (w - gap * 4) / 5, gapY = 1.5 * sc, rowH = (h - gapY) / 2;
      for (let i = 0; i < 5; i++) {
        const x = i * (bw + gap), bh = Math.max(1.6 * sc, rowH * (0.40 + 0.60 * ((i + 1) / 5)));
        shapes += `<rect x="${x.toFixed(1)}" y="${(rowH - bh).toFixed(1)}" width="${bw.toFixed(1)}" height="${bh.toFixed(1)}" rx="0.8" fill="${i < 5 ? s1Col : dimCol}"/>`;
        shapes += `<rect x="${x.toFixed(1)}" y="${(h - bh).toFixed(1)}" width="${bw.toFixed(1)}" height="${bh.toFixed(1)}" rx="0.8" fill="${i < 4 ? s2Col : dimCol}"/>`;
      }
    } else {
      const thick = st === "thick";
      const gap = (thick ? 1.0 : 1.3) * sc, bw = (w - gap * 4) / 5;
      const dashH = Math.max((thick ? 2.4 : 1.9) * sc, h * (thick ? 0.21 : 0.17));
      const gapY = 1.5 * sc, topH = h - dashH - gapY;
      for (let i = 0; i < 5; i++) {
        const x = i * (bw + gap), bh = Math.max(2.0 * sc, topH * (0.36 + 0.64 * ((i + 1) / 5)));
        shapes += `<rect x="${x.toFixed(1)}" y="${(topH - bh).toFixed(1)}" width="${bw.toFixed(1)}" height="${bh.toFixed(1)}" rx="0.9" fill="${i < 5 ? s1Col : dimCol}"/>`;
        shapes += `<rect x="${x.toFixed(1)}" y="${(topH + gapY).toFixed(1)}" width="${bw.toFixed(1)}" height="${dashH.toFixed(1)}" rx="${(dashH/2).toFixed(1)}" fill="${i < 4 ? s2Col : dimCol}"/>`;
      }
    }
  } else {
    const cnt = st === "ios" ? 4 : 5;
    const gap = 1.5 * sc, bw = (w - gap * (cnt - 1)) / cnt;
    for (let i = 0; i < cnt; i++) {
      const x = i * (bw + gap), bh = h * (0.34 + 0.66 * ((i + 1) / cnt));
      shapes += `<rect x="${x.toFixed(1)}" y="${(h - bh).toFixed(1)}" width="${bw.toFixed(1)}" height="${bh.toFixed(1)}" rx="${st==='ios'?bw/2:0.9}" fill="${i < cnt-1 ? s1Col : dimCol}"/>`;
    }
  }

  const tSz = (cfg.signal.typeSize || 11) * sc;
  const tGap = (cfg.signal.typeGap ?? 2) * sc;
  const tDy = (cfg.signal.typeOffsetY || 0) * 0.5;
  const tWeight = cfg.signal.typeBold === false ? 500 : 800;
  const netHtml = !cfg.signal.hideMobileType
    ? `<span style="font-size:${tSz.toFixed(1)}px;font-weight:${tWeight};color:${typeCol};margin-right:${tGap.toFixed(1)}px;line-height:1;letter-spacing:-0.4px;transform:translateY(${tDy}px);">5G</span>`
    : "";
  let dbmHtml = "";
  if (cfg.signal.showDbm) {
    const dc = argbToCss(cfg.signal.dbmColor, s1Col);
    const fs = cfg.signal.dbmFontSize || 9;
    dbmHtml = cfg.signal.dbmTwoRows
      ? `<span class="pv-two-line" style="font-size:${fs}px;color:${dc};margin-left:2px;"><span>-85</span><span>-91</span></span>`
      : `<span style="font-size:${fs}px;color:${dc};margin-left:2px;">-85dBm</span>`;
  }
  const dy = (cfg.signal.offsetY || 0) * 0.5;
  return `<span class="pv-item" style="transform:translateY(${dy}px)">${netHtml}<svg width="${w.toFixed(1)}" height="${h.toFixed(1)}" viewBox="0 0 ${w.toFixed(1)} ${h.toFixed(1)}">${shapes}</svg>${dbmHtml}</span>`;
}

function buildWifiSvg(baseTint) {
  const sc = (cfg.signal.wifiScale || 100) / 100;
  const col = argbToCss(cfg.signal.wifiColor, argbToCss(cfg.signal.color, baseTint));
  const w = 17.0 * sc, h = 13.5 * sc;
  const dy = (cfg.signal.wifiOffsetY || 0) * 0.5;
  return `<span class="pv-item" style="transform:translateY(${dy}px)"><svg width="${w.toFixed(1)}" height="${h.toFixed(1)}" viewBox="0 0 24 20" fill="none">
    <path d="M2 7.5C7.6 2.5 16.4 2.5 22 7.5" stroke="${col}" stroke-width="2.4" stroke-linecap="round"/>
    <path d="M5.5 11.2C9.2 7.8 14.8 7.8 18.5 11.2" stroke="${col}" stroke-width="2.4" stroke-linecap="round"/>
    <path d="M9 14.8C10.7 13.2 13.3 13.2 15 14.8" stroke="${col}" stroke-width="2.4" stroke-linecap="round"/>
    <circle cx="12" cy="18" r="1.8" fill="${col}"/>
  </svg></span>`;
}

function buildStatusIconsHtml(baseTint) {
  const sc = ((cfg.statusIcons.size || 100) / 100) * ((cfg.statusIcons.scale || 100) / 100);
  const col = argbToCss(cfg.statusIcons.color, baseTint);
  const dim = Math.round(14.5 * sc);
  const gap = Math.max(-2, Math.round(2 + (cfg.statusIcons.spacing || 0)));
  const dy = (cfg.statusIcons.offsetY || 0) * 0.5;
  const icons = [];
  if (!cfg.statusIcons.hideBluetooth) {
    icons.push(`<svg width="${dim}" height="${dim}" viewBox="0 0 24 24" fill="none"><path d="M6.5 6.5l11 11L12 23V1l5.5 5.5-11 11" stroke="${col}" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"/></svg>`);
  }
  if (!cfg.statusIcons.hideMute) {
    icons.push(`<svg width="${dim}" height="${dim}" viewBox="0 0 24 24" fill="none"><path d="M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9" stroke="${col}" stroke-width="2"/><path d="M2 2l20 20" stroke="${col}" stroke-width="2.2" stroke-linecap="round"/></svg>`);
  }
  if (!cfg.statusIcons.hideAlarm) {
    icons.push(`<svg width="${dim}" height="${dim}" viewBox="0 0 24 24" fill="none"><circle cx="12" cy="13" r="8" stroke="${col}" stroke-width="2"/><path d="M12 9v4l2.5 2" stroke="${col}" stroke-width="2" stroke-linecap="round"/></svg>`);
  }
  if (icons.length === 0) return "";
  return `<span class="pv-item" style="gap:${gap}px;transform:translateY(${dy}px)">${icons.join("")}</span>`;
}

function buildBatteryHtml(baseTint) {
  if (!cfg.battery.showIcon) return "";
  const pct = liveStats.batPct;
  const s = ((cfg.battery.iconSize || 100) / 100) * ((cfg.battery.iconScale || 100) / 100);
  const baseCol = argbToCss(cfg.battery.percentColor, baseTint);
  let fillCol = baseCol;
  if (pct <= 20 && !isAutoColor(cfg.battery.color20)) fillCol = argbToCss(cfg.battery.color20);
  else if (pct <= 40 && !isAutoColor(cfg.battery.color40)) fillCol = argbToCss(cfg.battery.color40);
  else if (pct <= 60 && !isAutoColor(cfg.battery.color60)) fillCol = argbToCss(cfg.battery.color60);
  else if (pct <= 80 && !isAutoColor(cfg.battery.color80)) fillCol = argbToCss(cfg.battery.color80);
  else if (!isAutoColor(cfg.battery.color100)) fillCol = argbToCss(cfg.battery.color100);

  const mode = cfg.battery.percentMode || "inside";
  const style = cfg.battery.iconStyle || "rect";
  const pctStr = pct + (cfg.battery.hidePercentSign ? "" : "%");
  const boltCol = argbToCss(cfg.battery.chargeIconColor, baseCol);
  const boltSz = 10 * ((cfg.battery.chargeIconSize || 100) / 100);
  const boltSvg = liveStats.charging
    ? `<svg width="${(boltSz*0.75).toFixed(1)}" height="${boltSz.toFixed(1)}" viewBox="0 0 10 14" style="margin-left:2px;"><path d="M6.2 0L0 7.8h4.4L3.2 14 10 5.8H5.6z" fill="${boltCol}"/></svg>`
    : "";

  if (mode === "text_only") {
    return `<span class="pv-item" style="font-size:${cfg.battery.percentSize}px;font-weight:700;color:${fillCol}">${pctStr}${boltSvg}</span>`;
  }

  if (style === "circle") {
    const d = 14 * s, r = 5.5, circ = 2 * Math.PI * r, dash = circ * (pct / 100);
    const outTxt = mode === "outside" ? `<span style="font-size:${cfg.battery.percentSize}px;font-weight:700;color:${baseCol};margin-left:2px">${pctStr}</span>` : "";
    return `<span class="pv-item"><svg width="${d.toFixed(1)}" height="${d.toFixed(1)}" viewBox="0 0 15 15">
      <circle cx="7.5" cy="7.5" r="${r}" fill="none" stroke="rgba(140,140,140,0.35)" stroke-width="1.8"/>
      <circle cx="7.5" cy="7.5" r="${r}" fill="none" stroke="${fillCol}" stroke-width="1.8" stroke-dasharray="${dash.toFixed(1)} ${circ.toFixed(1)}" transform="rotate(-90 7.5 7.5)"/>
      ${mode === "inside" ? `<text x="7.5" y="10" text-anchor="middle" font-size="6.2" font-weight="800" fill="${baseCol}">${pct}</text>` : ""}
    </svg>${outTxt}${boltSvg}</span>`;
  }

  const batDy = (cfg.battery.offsetY || 0) * 0.5;
  if (style === "default") {
    const bw = 24.5 * s, bh = 13.0 * s;
    const fillColDef = !isAutoColor(cfg.battery.percentColor) ? argbToCss(cfg.battery.percentColor) : (liveStats.charging ? "#34C759" : baseTint);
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
  const insideCol = argbToCss(cfg.battery.insideTextColor, "#000000");
  const nub = oval ? "" : `<rect x="${(bw + 0.8).toFixed(1)}" y="${(bh*0.28).toFixed(1)}" width="1.8" height="${(bh*0.44).toFixed(1)}" rx="0.9" fill="${baseCol}"/>`;
  const svgW = bw + (oval ? 1 : 3.2);

  let body = "";
  if (mode === "inside") {
    body = `<rect x="0" y="0" width="${bw.toFixed(1)}" height="${bh.toFixed(1)}" rx="${rx.toFixed(1)}" fill="rgba(140,140,140,0.38)"/>
      <rect x="0" y="0" width="${fw.toFixed(1)}" height="${bh.toFixed(1)}" rx="${rx.toFixed(1)}" fill="${fillCol}"/>
      <text x="${(bw/2).toFixed(1)}" y="${(bh*0.76).toFixed(1)}" text-anchor="middle" font-size="${Math.min(cfg.battery.percentSize, 9.8*s).toFixed(1)}" font-weight="800" fill="${insideCol}">${pctStr}</text>`;
  } else {
    body = `<rect x="0.8" y="0.8" width="${(bw-1.6).toFixed(1)}" height="${(bh-1.6).toFixed(1)}" rx="${rx.toFixed(1)}" fill="none" stroke="${baseCol}" stroke-width="1.3"/>
      <rect x="2.2" y="2.2" width="${Math.max(1, (bw-4.4)*(pct/100)).toFixed(1)}" height="${(bh-4.4).toFixed(1)}" rx="1.2" fill="${fillCol}"/>`;
  }

  const outTxt = mode === "outside" ? `<span style="font-size:${cfg.battery.percentSize}px;font-weight:700;color:${baseCol};margin-left:3px">${pctStr}</span>` : "";
  return `<span class="pv-item"><svg width="${svgW.toFixed(1)}" height="${bh.toFixed(1)}" viewBox="0 0 ${svgW.toFixed(1)} ${bh.toFixed(1)}">${body}${nub}</svg>${outTxt}${boltSvg}</span>`;
}

function buildTempInfoHtml(baseTint) {
  if (!cfg.tempInfo || !cfg.tempInfo.show) return "";
  const baseCol = argbToCss(cfg.tempInfo.color, baseTint);
  const batCol = argbToCss(cfg.tempInfo.batteryColor, baseCol);
  const cpuCol = argbToCss(cfg.tempInfo.cpuColor, baseCol);
  const fs = (cfg.tempInfo.twoRows && cfg.dualRow.enabled) ? Math.min(cfg.tempInfo.size || 8, 9.0) : (cfg.tempInfo.size || 8);
  const unit = cfg.tempInfo.unit ?? "°C";
  const fw = cfg.tempInfo.bold ? 700 : 500;
  const lh = ((cfg.tempInfo.lineSpacing || 88) / 100 + 0.1).toFixed(2);
  const dy = (cfg.tempInfo.offsetY || 0) * 0.5;
  const parts = [];
  if (cfg.tempInfo.batteryTemp) {
    const num = parseFloat(liveStats.batTemp) || 38.5;
    const val = cfg.tempInfo.batteryDecimal === false ? Math.round(num) : num.toFixed(1);
    parts.push(`<span style="color:${batCol}">${cfg.tempInfo.batteryLabel ?? "Pin "}${val}${unit}</span>`);
  }
  if (cfg.tempInfo.cpuTemp) {
    const num = parseFloat(liveStats.cpuTemp) || 51;
    parts.push(`<span style="color:${cpuCol}">${cfg.tempInfo.cpuLabel ?? "CPU "}${Math.round(num)}${unit}</span>`);
  }
  if (parts.length === 0) return "";
  if (!cfg.tempInfo.twoRows || parts.length === 1) {
    return `<span class="pv-item" style="font-size:${fs}px;font-weight:${fw};gap:3px;transform:translateY(${dy}px)">${parts.join("")}</span>`;
  }
  return `<span class="pv-two-line" style="font-size:${fs}px;font-weight:${fw};line-height:${lh};transform:translateY(${dy}px)">${parts.join("")}</span>`;
}

function buildPowerInfoHtml(baseTint) {
  if (!cfg.powerInfo || !cfg.powerInfo.show) return "";
  const baseCol = argbToCss(cfg.powerInfo.color, baseTint);
  const currCol = argbToCss(cfg.powerInfo.currentColor, baseCol);
  const wattCol = argbToCss(cfg.powerInfo.wattColor, baseCol);
  const fs = (cfg.powerInfo.twoRows && cfg.dualRow.enabled) ? Math.min(cfg.powerInfo.size || 8, 9.0) : (cfg.powerInfo.size || 8);
  const fw = cfg.powerInfo.bold ? 700 : 500;
  const lh = ((cfg.powerInfo.lineSpacing || 88) / 100 + 0.1).toFixed(2);
  const dy = (cfg.powerInfo.offsetY || 0) * 0.5;
  const sign = cfg.powerInfo.showSign ? (liveStats.charging ? "+" : "-") : "";
  const parts = [];
  if (cfg.powerInfo.current) {
    const ma = parseInt(liveStats.currentMa, 10) || 463;
    const cu = cfg.powerInfo.currentUnit ?? "mA";
    const cStr = cu === "A" ? `${sign}${(ma/1000).toFixed(2)}A` : `${sign}${ma}${cu}`;
    parts.push(`<span style="color:${currCol}">${cStr}</span>`);
  }
  if (cfg.powerInfo.watt) {
    const w = parseFloat(liveStats.watt) || 1.8;
    const wu = cfg.powerInfo.wattUnit ?? "W";
    const wStr = (cfg.powerInfo.wattDecimal === false ? Math.round(w) : w.toFixed(1)) + wu;
    parts.push(`<span style="color:${wattCol}">${wStr}</span>`);
  }
  if (parts.length === 0) return "";
  if (!cfg.powerInfo.twoRows || parts.length === 1) {
    return `<span class="pv-item" style="font-size:${fs}px;font-weight:${fw};gap:3px;transform:translateY(${dy}px)">${parts.join("")}</span>`;
  }
  return `<span class="pv-two-line" style="font-size:${fs}px;font-weight:${fw};line-height:${lh};transform:translateY(${dy}px)">${parts.join("")}</span>`;
}

function renderSlotPreview(slot, baseTint) {
  switch (slot) {
    case "clock": {
      if (!cfg.clock.show) return "";
      const col = argbToCss(cfg.clock.color, baseTint);
      const dy = (cfg.clock.offsetY || 0) * 0.5;
      const pad = (cfg.clock.spacing || 0) * 0.25;
      return `<span class="pv-item pv-clock-el" style="font-size:${cfg.clock.size}px;color:${col};${fontStyleCss(cfg.clock.font)}transform:translateY(${dy}px);padding:0 ${pad}px;">${formatPreviewClock()}</span>`;
    }
    case "date": {
      if (!cfg.date.show) return "";
      const col = argbToCss(cfg.date.color, baseTint);
      const pad = (cfg.date.spacing || 0) * 0.25;
      return `<span class="pv-item" style="font-size:${cfg.date.size}px;color:${col};${fontStyleCss(cfg.date.font)}padding:0 ${pad}px;">${formatPreviewDate()}</span>`;
    }
    case "weather": {
      if (!cfg.weather.show) return "";
      const col = argbToCss(cfg.weather.color, baseTint);
      const txt = ((cfg.weather.icon || "") + " " + (cfg.weather.text || "24°C")).trim();
      return `<span class="pv-item" style="font-size:${cfg.weather.size}px;color:${col};font-weight:700;">${txt}</span>`;
    }
    case "notifications": {
      if (!pvHasNotif) return "";
      const sc = ((cfg.notifications.size || 100) / 100) * ((cfg.notifications.scale || 100) / 100);
      const sz = Math.round(13 * sc);
      const colored = cfg.notifications.colored !== false;
      const monoCol = argbToCss(cfg.notifications.color, baseTint);
      const list = [
        { bg: "#2196F3", ch: "Z" },
        { bg: "#00C853", ch: "M" },
        { bg: "#FF5722", ch: "S" }
      ];
      if (cfg.notifications.reverseOrder) list.reverse();
      return `<span class="pv-notif-group">${list.map(n =>
        `<span class="pv-notif-dot" style="width:${sz}px;height:${sz}px;background:${colored ? n.bg : monoCol};color:${colored ? '#fff' : (pvLightMode ? '#fff' : '#000')}">${n.ch}</span>`
      ).join("")}</span>`;
    }
    case "status_icons":
      return buildStatusIconsHtml(baseTint);
    case "wifi":
      return buildWifiSvg(baseTint);
    case "mobile":
      return buildSignalSvg(baseTint);
    case "netspeed": {
      if (cfg.netspeed.style === "none") return "";
      const col = argbToCss(cfg.netspeed.color, baseTint);
      const upCol = argbToCss(cfg.netspeed.upColor, col);
      const dnCol = argbToCss(cfg.netspeed.downColor, col);
      const fs = (cfg.netspeed.style === "two_lines" && cfg.dualRow.enabled) ? Math.min(cfg.netspeed.size, 8.8) : cfg.netspeed.size;
      const lh = (0.85 + (cfg.netspeed.verticalHeight / 100) * 0.35).toFixed(2);
      const dy = (cfg.netspeed.offsetY || 0) * 0.5;
      if (cfg.netspeed.style === "two_lines") {
        return `<span class="pv-two-line" style="font-size:${fs}px;line-height:${lh};${fontStyleCss(cfg.netspeed.font)}transform:translateY(${dy}px)"><span style="color:${upCol}">14.4K▲</span><span style="color:${dnCol}">15.6K▼</span></span>`;
      }
      return `<span class="pv-item" style="font-size:${fs}px;color:${col};${fontStyleCss(cfg.netspeed.font)}transform:translateY(${dy}px)">24.5K</span>`;
    }
    case "temp_info":
      return buildTempInfoHtml(baseTint);
    case "power_info":
      return buildPowerInfoHtml(baseTint);
    case "battery":
      return buildBatteryHtml(baseTint);
    default:
      return "";
  }
}

function renderLivePreview() {
  const shell = document.getElementById("liveSbShell");
  const content = document.getElementById("pvContent");
  const batBar = document.getElementById("pvBatBar");
  const subInfo = document.getElementById("pvSubInfo");

  shell.className = "live-sb-shell " + (pvLightMode ? "light" : "dark");
  const baseTint = pvLightMode ? "#1b1f26" : "#ffffff";

  // Chiều cao tương đối theo heightPx
  const hPx = cfg.dualRow.heightPx > 0 ? Math.max(30, Math.round(cfg.dualRow.heightPx * 0.38)) : 44;
  shell.style.height = hPx + "px";

  subInfo.textContent = `${cfg.dualRow.enabled ? "2 hàng" : "1 hàng"} • ${SIGNAL_STYLE_NAMES[cfg.signal.style] || "Sóng kép"}`;

  // Thanh pin trên/dưới
  if (cfg.enabled && cfg.battery.barEnabled) {
    batBar.style.display = "block";
    batBar.style.height = Math.max(1, cfg.battery.barThickness) + "px";
    batBar.style.top = cfg.battery.barStyle === "bottom" ? "auto" : "0";
    batBar.style.bottom = cfg.battery.barStyle === "bottom" ? "0" : "auto";
    const pct = liveStats.batPct;
    const bg = cfg.battery.barGradient
      ? `linear-gradient(90deg, ${argbToCss(cfg.battery.barGradShade)}, ${argbToCss(cfg.battery.barGradEdge)}, ${argbToCss(cfg.battery.barGradMiddle)}, ${argbToCss(cfg.battery.barGradEdge)}, ${argbToCss(cfg.battery.barGradShade)})`
      : argbToCss(liveStats.charging ? cfg.battery.barChargingColor : (pct <= 20 ? cfg.battery.barLowColor : cfg.battery.barColor));
    batBar.style.background = bg;
    if (cfg.battery.barStyle === "center") {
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

  // Lề riêng cho từng dòng (Hàng 1 & Hàng 2) + khoảng cách giữa 2 dòng
  const baseH = Math.round((cfg.dualRow.marginHoriz || 0) * 0.4);
  const padTop = Math.round((cfg.dualRow.marginTop || 0) * 0.35) + (cfg.battery.barEnabled && cfg.battery.barStyle !== "bottom" ? cfg.battery.barThickness + 1 : 0);
  content.style.padding = `${padTop}px ${baseH}px 1px ${baseH}px`;

  const r1L = Math.round((cfg.dualRow.row1MarginLeft ?? 18) * 0.45);
  const r1R = Math.round((cfg.dualRow.row1MarginRight ?? 18) * 0.45);
  const r2L = Math.round((cfg.dualRow.row2MarginLeft ?? 10) * 0.45);
  const r2R = Math.round((cfg.dualRow.row2MarginRight ?? 10) * 0.45);
  const rGap = Math.round((cfg.dualRow.rowGap || 0) * 0.45);
  const padH = r1L;

  const leftW = cfg.dualRow.leftRatio || 50;
  const rightW = 100 - leftW;
  const camW = (cfg.dualRow.cameraLocation === "none" || cfg.dualRow.cameraWidth <= 0) ? 0 : Math.round(cfg.dualRow.cameraWidth * 0.34);
  const pillStyle = cfg.iconBg.enabled
    ? `background:${argbToCss(cfg.iconBg.color)};border-radius:${cfg.iconBg.cornerRadius}px;padding:1px 5px;`
    : "";

  const slotGap = cfg.dualRow.slotGap ?? 2;
  const getExtraGap = (s) => ({
    mobile: cfg.signal.spacing || 0,
    wifi: cfg.signal.wifiSpacing || 0,
    battery: cfg.battery.iconSpacing || 0,
    temp_info: cfg.tempInfo.spacing || 0,
    power_info: cfg.powerInfo.spacing || 0,
    netspeed: cfg.netspeed.spacing || 0,
    clock: cfg.clock.spacing || 0,
    date: cfg.date.spacing || 0,
    weather: cfg.weather.spacing || 0,
    notifications: cfg.notifications.spacing || 0
  }[s] || 0);

  const makeZone = (list, align) => {
    const items = (list || [])
      .filter(s => !(cfg.dualRow.enabled && cfg.dualRow.clockSpan2Rows && s === "clock"))
      .map((s) => ({ s, html: renderSlotPreview(s, baseTint) }))
      .filter(x => !!x.html);
    const html = items.map((x, idx) => {
      const ml = idx === 0 ? Math.max(0, getExtraGap(x.s)) : (slotGap + getExtraGap(x.s));
      return `<span style="display:inline-flex;align-items:center;margin-left:${ml}px">${x.html}</span>`;
    }).join("");
    const st = html && pillStyle ? pillStyle : "";
    return `<div class="pv-side ${align}" style="flex:${align==='left'?leftW:rightW};"><span style="display:inline-flex;align-items:center;${st}">${html}</span></div>`;
  };

  const makeRow = (lList, rList, showCamSpacer, includeCenter, pL, pR, extraStyle = "") => {
    const camSpacer = showCamSpacer && camW > 0
      ? `<div class="pv-cam-hole" style="width:${camW}px"></div>`
      : "";
    const centerHtml = includeCenter && cfg.layout.center.length && cfg.dualRow.showCenterWhenIsland
      ? `<div class="pv-side center">${cfg.layout.center.map(s => renderSlotPreview(s, baseTint)).join("")}</div>`
      : "";

    let mid = "";
    if (cfg.dualRow.cameraLocation === "left") {
      mid = camSpacer + makeZone(lList, "left") + centerHtml + makeZone(rList, "right");
    } else if (cfg.dualRow.cameraLocation === "right") {
      mid = makeZone(lList, "left") + centerHtml + makeZone(rList, "right") + camSpacer;
    } else {
      mid = makeZone(lList, "left") + (centerHtml || camSpacer) + makeZone(rList, "right");
    }
    return `<div class="pv-row" style="padding-left:${pL}px;padding-right:${pR}px;${extraStyle}">${mid}</div>`;
  };

  // Vẽ đúng 1 nốt ruồi camera duy nhất tại vị trí thật
  let singleCamDot = "";
  if (cfg.dualRow.cameraLocation !== "none" && camW > 0) {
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

  if (cfg.dualRow.enabled) {
    const camTop = cfg.dualRow.cameraPosition === "top" || cfg.dualRow.cameraPosition === "both";
    const camBot = cfg.dualRow.cameraPosition === "bottom" || cfg.dualRow.cameraPosition === "both";
    const acMode = cfg.dualRow.autoCollapseMode || "auto";
    const colScale = (cfg.dualRow.collapsedScale || 100) / 100;
    const customColM = (cfg.dualRow.collapsedMargin ?? -1) >= 0 ? Math.round((cfg.dualRow.collapsedMargin || 0) * 0.45) : -1;

    const renderZoneInner = (list) => {
      const items = (list || [])
        .filter(s => !(cfg.dualRow.enabled && cfg.dualRow.clockSpan2Rows && s === "clock"))
        .map((s) => ({ s, html: renderSlotPreview(s, baseTint) }))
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
        return `<div class="pv-col" style="flex:${sideFlex};"><div class="pv-col-row ${side}" style="${mProp}:${colM}px;transform:scale(${colScale});">${topR.wrapped}</div></div>`;
      }
      if (topEmpty && !botEmpty) {
        return `<div class="pv-col" style="flex:${sideFlex};"><div class="pv-col-row ${side}" style="${mProp}:${colM}px;transform:scale(${colScale});">${botR.wrapped}</div></div>`;
      }
      return `<div class="pv-col" style="flex:${sideFlex};">
        <div class="pv-col-row ${side}" style="${mProp}:${m1}px;">${topR.wrapped}</div>
        <div class="pv-col-row ${side}" style="${mProp}:${m2}px;margin-top:${rGap}px;">${botR.wrapped}</div>
      </div>`;
    };

    const legacyAsymCam = !cfg.dualRow.autoCollapseLeft && !cfg.dualRow.autoCollapseRight
      && (cfg.dualRow.cameraPosition === "top" || cfg.dualRow.cameraPosition === "bottom");

    if (cfg.dualRow.clockSpan2Rows && cfg.clock.show) {
      const leftColHtml = buildColHtml("left", cfg.layout.topLeft, cfg.layout.bottomLeft, !!cfg.dualRow.autoCollapseLeft, 0, 0);
      const rightColHtml = buildColHtml("right", cfg.layout.topRight, cfg.layout.bottomRight, !!cfg.dualRow.autoCollapseRight, 0, 0);
      const camSpacer = camW > 0 ? `<div class="pv-cam-hole" style="width:${camW}px"></div>` : "";
      const centerHtml = cfg.layout.center.length && cfg.dualRow.showCenterWhenIsland
        ? `<div class="pv-side center">${cfg.layout.center.map(s => renderSlotPreview(s, baseTint)).join("")}</div>` : "";
      content.innerHTML = singleCamDot + `<div class="pv-cols-wrap" style="gap:4px;padding:0 ${r1R}px 0 ${r1L}px;">
        ${renderSlotPreview("clock", baseTint)}
        ${leftColHtml}${centerHtml || camSpacer}${rightColHtml}
      </div>`;
    } else if (!legacyAsymCam) {
      const leftColHtml = buildColHtml("left", cfg.layout.topLeft, cfg.layout.bottomLeft, !!cfg.dualRow.autoCollapseLeft, r1L, r2L);
      const rightColHtml = buildColHtml("right", cfg.layout.topRight, cfg.layout.bottomRight, !!cfg.dualRow.autoCollapseRight, r1R, r2R);
      const camSpacer = camW > 0 ? `<div class="pv-cam-hole" style="width:${camW}px"></div>` : "";
      const centerHtml = cfg.layout.center.length && cfg.dualRow.showCenterWhenIsland
        ? `<div class="pv-side center">${cfg.layout.center.map(s => renderSlotPreview(s, baseTint)).join("")}</div>` : "";
      let mid = "";
      if (cfg.dualRow.cameraLocation === "left") mid = camSpacer + leftColHtml + centerHtml + rightColHtml;
      else if (cfg.dualRow.cameraLocation === "right") mid = leftColHtml + centerHtml + rightColHtml + camSpacer;
      else mid = leftColHtml + (centerHtml || camSpacer) + rightColHtml;
      content.innerHTML = singleCamDot + `<div class="pv-cols-wrap">${mid}</div>`;
    } else {
      content.innerHTML = singleCamDot
        + makeRow(cfg.layout.topLeft, cfg.layout.topRight, camTop, true, r1L, r1R)
        + makeRow(cfg.layout.bottomLeft, cfg.layout.bottomRight, camBot, false, r2L, r2R, `margin-top:${rGap}px;`);
    }
  } else {
    content.innerHTML = singleCamDot + makeRow(cfg.layout.topLeft, cfg.layout.topRight, true, true, r1L, r1R);
  }

  // Hiệu ứng thời tiết ngay trong khung xem trước
  if (cfg.weather.animEnabled) startPreviewWeatherAnim();
  else stopPreviewWeatherAnim();
}

function startPreviewWeatherAnim() {
  const cvs = document.getElementById("pvWeatherCanvas");
  const ctx = cvs.getContext("2d");
  if (pvParticles.length === 0) {
    for (let i = 0; i < 20; i++) {
      pvParticles.push({ x: Math.random() * 360, y: Math.random() * 44, v: 0.7 + Math.random() * 1.4, r: 1 + Math.random() * 1.3 });
    }
  }
  if (pvWeatherRaf) return;
  let shift = 0;
  const tick = () => {
    if (!cfg.enabled || !cfg.weather.animEnabled) { stopPreviewWeatherAnim(); return; }
    const w = cvs.width = cvs.offsetWidth || 360;
    const h = cvs.height = cvs.offsetHeight || 44;
    ctx.clearRect(0, 0, w, h);
    shift = (shift + 0.3) % w;
    const st = cfg.weather.animStyle || "rain_clouds";
    if (st === "sun") {
      const g = ctx.createRadialGradient(w * 0.5, 0, 2, w * 0.5, 0, h * 2.2);
      g.addColorStop(0, "rgba(255,213,79,0.45)");
      g.addColorStop(1, "rgba(255,213,79,0)");
      ctx.fillStyle = g;
      ctx.fillRect(0, 0, w, h);
    } else {
      ctx.fillStyle = "rgba(220,235,250,0.32)";
      [0.25, 0.44, 0.55, 0.68].forEach((f, idx) => {
        ctx.beginPath();
        ctx.arc(((w * f + shift * 0.2) % w), h * 0.15, h * (0.42 + (idx % 2) * 0.15), 0, Math.PI * 2);
        ctx.fill();
      });
      if (st !== "clouds") {
        pvParticles.forEach(p => {
          p.y += st === "snow" ? p.v * 0.45 : p.v;
          if (p.y > h) { p.y = -2; p.x = Math.random() * w; }
          if (st === "snow") {
            ctx.fillStyle = "rgba(255,255,255,0.85)";
            ctx.beginPath(); ctx.arc(p.x, p.y, p.r, 0, Math.PI * 2); ctx.fill();
          } else {
            ctx.strokeStyle = "rgba(179,229,252,0.75)";
            ctx.lineWidth = 1;
            ctx.beginPath(); ctx.moveTo(p.x, p.y); ctx.lineTo(p.x + 1.5, p.y + 5); ctx.stroke();
          }
        });
      }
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

// ==================== BẢNG KÉO THẢ 4 GÓC ====================
function renderBoard() {
  const zones = ["topLeft", "topRight", "bottomLeft", "bottomRight", "center"];
  const used = new Set();
  zones.forEach((z) => {
    const el = document.getElementById("zone_" + z);
    el.innerHTML = "";
    (cfg.layout[z] || []).forEach((id) => {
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
  ["topLeft", "topRight", "bottomLeft", "bottomRight", "center"].forEach((z) => {
    cfg.layout[z] = (cfg.layout[z] || []).filter((x) => x !== id);
  });
  if (targetZone !== "hidden") cfg.layout[targetZone].push(id);
  renderBoard();
}

function shiftTile(dir) {
  if (!activeTile || activeTile.zone === "hidden") return;
  const list = cfg.layout[activeTile.zone];
  const idx = list.indexOf(activeTile.id);
  const nxt = idx + dir;
  if (idx < 0 || nxt < 0 || nxt >= list.length) return;
  [list[idx], list[nxt]] = [list[nxt], list[idx]];
  renderBoard();
  scheduleLiveSync(true);
}

// ==================== HIỂN THỊ TOÀN BỘ GIAO DIỆN ====================
function renderAll() {
  document.getElementById("masterEnabled").checked = !!cfg.enabled;
  document.querySelectorAll("[data-path]").forEach((el) => {
    const v = getPath(cfg, el.dataset.path);
    if (el.type === "checkbox") el.checked = !!v;
    else if (v !== undefined) el.value = v;
  });
  document.querySelectorAll("[data-val]").forEach((el) => {
    const v = getPath(cfg, el.dataset.val);
    if (v !== undefined) {
      el.textContent = (el.dataset.val === "dualRow.collapsedMargin" && Number(v) < 0) ? "Tự động" : v;
    }
  });
  document.querySelectorAll("[data-hex]").forEach((el) => {
    const v = getPath(cfg, el.dataset.hex) || "#00000000";
    el.textContent = isAutoColor(v) ? "Tự động theo nền" : v;
  });
  document.querySelectorAll("[data-swatch]").forEach((el) => {
    const v = getPath(cfg, el.dataset.swatch) || "#00000000";
    el.style.backgroundColor = argbToCss(v);
  });
  renderBoard();
  renderLivePreview();
}

function navigate(pageId) {
  document.querySelectorAll(".page").forEach((p) => p.classList.remove("active"));
  document.getElementById("page-" + pageId).classList.add("active");
  document.getElementById("btnBack").classList.toggle("hidden", pageId === "home");
  window.scrollTo(0, 0);
  if (pageId === "other") loadSystemStates();
}

// ==================== BỘ CHỌN MÀU ARGB ====================
function openColorPicker(path, title) {
  activeColorPath = path;
  document.getElementById("colorModalTitle").textContent = title || "Chọn màu";
  const { a, r, g, b } = parseArgb(getPath(cfg, path) || "#00000000");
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
  const res = await ksuExec(`cat /sys/class/power_supply/battery/uevent 2>/dev/null | grep -E 'CAPACITY|TEMP|CURRENT_NOW|VOLTAGE_NOW|STATUS'; echo CPU=$(cat /sys/class/thermal/thermal_zone48/temp 2>/dev/null || cat /sys/class/thermal/thermal_zone1/temp 2>/dev/null)`);
  if (res.errno === 0 && res.stdout) {
    const lines = res.stdout.split("\n");
    let curr = 0, volt = 0;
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
    }
    if (volt > 0 && curr > 0) liveStats.watt = ((curr * volt) / 1000).toFixed(1) + "W";
    renderLivePreview();
  }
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

  document.querySelectorAll("[data-nav]").forEach((btn) => {
    btn.onclick = () => navigate(btn.dataset.nav);
  });

  document.getElementById("masterEnabled").onchange = (e) => {
    cfg.enabled = e.target.checked;
    scheduleLiveSync(true, false, 0);
  };

  document.querySelectorAll("[data-path]").forEach((el) => {
    const p = el.dataset.path;
    const ev = (el.type === "range" || el.type === "text") ? "input" : "change";
    el.addEventListener(ev, () => {
      let val = el.type === "checkbox" ? el.checked : (el.type === "range" ? Number(el.value) : el.value);
      setPath(cfg, p, val);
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
      scheduleLiveSync(true, demoClock, isSliderOrText ? 90 : 0);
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
      cfg.date.format = btn.dataset.datefmt;
      renderAll();
      scheduleLiveSync(true);
    };
  });

  document.querySelectorAll("[data-templbl]").forEach((btn) => {
    btn.onclick = () => {
      const [bLbl, cLbl] = btn.dataset.templbl.split("|");
      cfg.tempInfo.batteryLabel = bLbl;
      cfg.tempInfo.cpuLabel = cLbl;
      renderAll();
      scheduleLiveSync(true);
    };
  });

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

  document.getElementById("btnFetchWeather").onclick = async () => {
    showToast("Đang lấy nhiệt độ thời tiết...");
    const res = await ksuExec("curl -s --max-time 5 'https://wttr.in/?format=%t' 2>/dev/null");
    const txt = (res.stdout || "").trim().replace("+", "");
    if (txt && txt.includes("°")) {
      cfg.weather.text = txt;
      renderAll();
      scheduleLiveSync(false);
    } else {
      showToast("Không lấy được nhiệt độ (kiểm tra kết nối mạng)");
    }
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
      cfg = deepMerge(structuredClone(DEFAULT_CONFIG), parsed);
    } catch (_) {}
  }
  renderAll();
  pollRealDeviceStats();
}

function triggerPreviewClockAnim() {
  const el = document.querySelector(".pv-clock-el");
  if (!el || !cfg.clock.digitsAnim || cfg.clock.digitsAnim === "none") return;
  el.classList.remove("anim-move_down", "anim-move_up", "anim-fade", "anim-scale");
  void el.offsetWidth;
  el.classList.add("anim-" + cfg.clock.digitsAnim);
}

// Cập nhật đồng hồ & nhấp nháy dấu : mỗi giây trên khung xem trước
let lastPvClock = "";
setInterval(() => {
  pvColonOn = !pvColonOn;
  const nextStr = formatPreviewClock();
  const changed = lastPvClock && nextStr.replace(/[: ]/g, "") !== lastPvClock.replace(/[: ]/g, "");
  lastPvClock = nextStr;
  renderLivePreview();
  if (changed) triggerPreviewClockAnim();
}, 1000);

initColorPicker();
bindAll();
loadConfig();
