package com.hyperstatusbar;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.View;

/**
 * Dual-SIM signal view calibrated to a unified 13.0dp optical height, with full WebUI controls
 * for 5G/4G text size, bold, color, gap, vertical offset, SIM1/SIM2 colors, scale, and dBm.
 */
public class DualSignalView extends View {
    private static final float VIEW_H_DP = 18.0f;
    private static final float OPTICAL_H_DP = 13.0f;
    private static final float[] IOS_BAR_FRACS = {0.46f, 0.64f, 0.82f, 1.00f};

    private final Paint sim1Paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sim2Paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sim1InactivePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sim2InactivePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Rect textBounds = new Rect();

    private int sim1Level = 4;
    private int sim2Level = 4;
    private boolean hasSim2 = false;
    private int sim1Dbm = 0;
    private int sim2Dbm = 0;
    private int dataSimIndex = 0; // 0 = SIM 1, 1 = SIM 2
    private String sim1NetType = "";
    private String sim2NetType = "";
    private boolean mobileDataEnabled = true;
    private boolean wifiConnected = false;
    private int tintColor = 0xFFFFFFFF;
    private Config cfg = new Config();

    public DualSignalView(Context context) {
        super(context);
        textPaint.setTextAlign(Paint.Align.LEFT);
    }

    public void applyConfig(Config config) {
        this.cfg = config;
        setTranslationY(dp(config.signalOffsetY * 0.5f));
        textPaint.setTypeface(config.mobileTypeBold
            ? Typeface.create("sans-serif-condensed", Typeface.BOLD)
            : Typeface.create("sans-serif-condensed", Typeface.NORMAL));
        requestLayout();
        invalidate();
    }

    public void setTintColor(int color) {
        if (this.tintColor == color) return;
        this.tintColor = color;
        invalidate();
    }

    public void setWifiConnected(boolean connected) {
        if (this.wifiConnected == connected) return;
        String before = resolveDisplayNetType();
        this.wifiConnected = connected;
        String after = resolveDisplayNetType();
        if (!before.equals(after)) {
            requestLayout();
            invalidate();
        }
    }

    public void updateSignal(
            int s1Level, int s2Level, boolean dualActive,
            int s1Dbm, int s2Dbm,
            String s1Type, String s2Type,
            int dataSimIdx, boolean dataOn) {
        int nl1 = Math.max(0, Math.min(5, s1Level));
        int nl2 = Math.max(0, Math.min(5, s2Level));
        String nt1 = s1Type == null ? "" : s1Type;
        String nt2 = s2Type == null ? "" : s2Type;
        if (nl1 == sim1Level && nl2 == sim2Level && dualActive == hasSim2
            && s1Dbm == sim1Dbm && s2Dbm == sim2Dbm && dataSimIdx == dataSimIndex
            && dataOn == mobileDataEnabled && nt1.equals(sim1NetType) && nt2.equals(sim2NetType)) {
            return;
        }
        String prevDisplayed = resolveDisplayNetType();
        boolean prevHas2 = this.hasSim2;
        this.sim1Level = nl1;
        this.sim2Level = nl2;
        this.hasSim2 = dualActive;
        this.sim1Dbm = s1Dbm;
        this.sim2Dbm = s2Dbm;
        this.dataSimIndex = dataSimIdx;
        this.mobileDataEnabled = dataOn;
        this.sim1NetType = nt1;
        this.sim2NetType = nt2;
        String nextDisplayed = resolveDisplayNetType();
        if (dualActive != prevHas2 || !nextDisplayed.equals(prevDisplayed)) {
            requestLayout();
        }
        invalidate();
    }

    private String resolveDisplayNetType() {
        if (cfg.hideMobileType) return "";
        if (cfg.hideNetTypeOnWifi && wifiConnected) return "";
        if (cfg.hideNetTypeWhenDataOff && !mobileDataEnabled) return "";

        String raw;
        if ("sim1".equals(cfg.mobileTypeSimSource)) {
            raw = sim1NetType;
        } else if ("sim2".equals(cfg.mobileTypeSimSource)) {
            raw = hasSim2 ? sim2NetType : sim1NetType;
        } else {
            raw = (hasSim2 && dataSimIndex == 1) ? sim2NetType : sim1NetType;
        }
        if (raw == null || raw.isEmpty()) return "";
        if ("lte".equals(cfg.mobileTypeLteLabel)) {
            if ("4G+".equals(raw)) return "LTE+";
            if ("4G".equals(raw)) return "LTE";
        }
        return raw;
    }

    private float dp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    private float sc() {
        return cfg.signalScale / 100f;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        float s = sc();
        boolean isIos = "ios".equals(cfg.signalStyle);
        float barsW = dp((isIos ? 18.0f : 19.5f) * s);
        float totalW = barsW;
        if (!cfg.dualRowSignal && hasSim2) {
            totalW += barsW + dp(2.4f * s);
        }

        String dispNet = resolveDisplayNetType();
        if (!dispNet.isEmpty()) {
            textPaint.setTextSize(dp(cfg.mobileTypeSize * s));
            textPaint.getTextBounds(dispNet, 0, dispNet.length(), textBounds);
            totalW += textBounds.width() + dp(cfg.mobileTypeGap * s);
        }

        if (cfg.showDbm) {
            textPaint.setTextSize(dp(cfg.dbmFontSize));
            String sample = hasSim2 && cfg.dbmTwoRows ? "-99" : "-99dBm";
            totalW += textPaint.measureText(sample) + dp(2.0f);
        }

        int h = (int) Math.ceil(dp(VIEW_H_DP * s));
        setMeasuredDimension((int) Math.ceil(totalW + dp(0.5f)), h);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        // 100% truly independent colors: SIM 1, SIM 2, and 5G/4G never contaminate each other!
        int s1Color = cfg.networkColor != 0 ? cfg.networkColor : tintColor;
        int s2Color = cfg.sim2Color != 0 ? cfg.sim2Color : tintColor;
        int typeCol = cfg.mobileTypeColor != 0 ? cfg.mobileTypeColor : tintColor;
        sim1Paint.setColor(s1Color);
        sim2Paint.setColor(s2Color);
        sim1InactivePaint.setColor((s1Color & 0x00FFFFFF) | 0x45000000);
        sim2InactivePaint.setColor((s2Color & 0x00FFFFFF) | 0x45000000);

        boolean sim2OnTop = hasSim2 && ("sim2_top".equals(cfg.signalDualOrder)
            || ("data_top".equals(cfg.signalDualOrder) && dataSimIndex == 1));
        int topLevel = sim2OnTop ? sim2Level : sim1Level;
        int botLevel = sim2OnTop ? sim1Level : sim2Level;
        Paint topPaint = sim2OnTop ? sim2Paint : sim1Paint;
        Paint botPaint = sim2OnTop ? sim1Paint : sim2Paint;
        Paint topInactive = sim2OnTop ? sim2InactivePaint : sim1InactivePaint;
        Paint botInactive = sim2OnTop ? sim1InactivePaint : sim2InactivePaint;
        int topDbm = sim2OnTop ? sim2Dbm : sim1Dbm;
        int botDbm = sim2OnTop ? sim1Dbm : sim2Dbm;

        float s = sc();
        float x = 0f;
        float cy = getHeight() / 2f;

        boolean isIos = "ios".equals(cfg.signalStyle);
        float barsW = dp((isIos ? 18.0f : 19.5f) * s);
        float barsH = dp(OPTICAL_H_DP * s);
        float topY = cy - barsH / 2f;
        String dispNet = resolveDisplayNetType();
        boolean showType = !dispNet.isEmpty();
        boolean typeRight = "right".equals(cfg.mobileTypePosition);

        // 5G / 4G+ / 4G text on LEFT (default)
        if (showType && !typeRight) {
            textPaint.setColor(typeCol);
            textPaint.setTextSize(dp(cfg.mobileTypeSize * s));
            textPaint.getTextBounds(dispNet, 0, dispNet.length(), textBounds);
            float textY = cy - textBounds.exactCenterY() + dp(cfg.mobileTypeOffsetY * 0.5f);
            canvas.drawText(dispNet, x - textBounds.left, textY, textPaint);
            x += textBounds.width() + dp(cfg.mobileTypeGap * s);
        }

        if (cfg.dualRowSignal && hasSim2) {
            drawDualRowSignal(canvas, x, topY, barsW, barsH, topLevel, botLevel, topPaint, botPaint, topInactive, botInactive);
            x += barsW;
        } else if (!cfg.dualRowSignal && hasSim2) {
            drawSingleSim(canvas, x, topY, barsW, barsH, topLevel, topPaint, topInactive);
            x += barsW + dp(2.4f * s);
            drawSingleSim(canvas, x, topY, barsW, barsH, botLevel, botPaint, botInactive);
            x += barsW;
        } else {
            drawSingleSim(canvas, x, topY, barsW, barsH, sim1Level, sim1Paint, sim1InactivePaint);
            x += barsW;
        }

        // 5G / 4G+ / 4G text on RIGHT (optional)
        if (showType && typeRight) {
            x += dp(cfg.mobileTypeGap * s);
            textPaint.setColor(typeCol);
            textPaint.setTextSize(dp(cfg.mobileTypeSize * s));
            textPaint.getTextBounds(dispNet, 0, dispNet.length(), textBounds);
            float textY = cy - textBounds.exactCenterY() + dp(cfg.mobileTypeOffsetY * 0.5f);
            canvas.drawText(dispNet, x - textBounds.left, textY, textPaint);
            x += textBounds.width();
        }

        if (cfg.showDbm) {
            x += dp(2.0f);
            int dbmCol = cfg.dbmColor != 0 ? cfg.dbmColor : tintColor;
            textPaint.setColor(dbmCol);
            textPaint.setTextSize(dp(cfg.dbmFontSize));
            Paint.FontMetrics fm = textPaint.getFontMetrics();
            String s1 = topDbm < 0 ? (topDbm + "") : "--";
            String s2 = botDbm < 0 ? (botDbm + "") : "--";
            if (cfg.dbmTwoRows && hasSim2) {
                float lineH = (fm.descent - fm.ascent) * 0.80f;
                float startY = cy - lineH / 2f - fm.ascent * 0.42f;
                canvas.drawText(s1, x, startY, textPaint);
                canvas.drawText(s2, x, startY + lineH, textPaint);
            } else {
                String txt = s1 + "dBm";
                textPaint.getTextBounds(txt, 0, txt.length(), textBounds);
                canvas.drawText(txt, x, cy - textBounds.exactCenterY(), textPaint);
            }
        }
    }

    private void drawDualRowSignal(
            Canvas canvas, float startX, float startY, float width, float height,
            int topLvl, int botLvl, Paint topP, Paint botP, Paint topInact, Paint botInact) {
        String st = cfg.signalStyle;
        float s = sc();

        if ("ios".equals(st)) {
            int count = 4;
            int lvl1 = to4Level(topLvl);
            int lvl2 = to4Level(botLvl);
            float gapX = dp(1.5f * s);
            float barW = (width - gapX * (count - 1)) / count;
            float r = barW / 2f;

            float gapY = dp(1.5f * s);
            float dotH = Math.max(dp(2.1f * s), height * 0.18f);
            float topH = height - dotH - gapY;
            float dotY = startY + topH + gapY;

            for (int i = 0; i < count; i++) {
                float bx = startX + i * (barW + gapX);
                float bh = Math.max(barW, topH * IOS_BAR_FRACS[i]);
                float by = startY + topH - bh;
                rect.set(bx, by, bx + barW, startY + topH);
                canvas.drawRoundRect(rect, r, r, (i < lvl1) ? topP : topInact);

                rect.set(bx, dotY, bx + barW, dotY + dotH);
                canvas.drawRoundRect(rect, dotH / 2f, dotH / 2f, (i < lvl2) ? botP : botInact);
            }
            return;
        }

        if ("dots".equals(st)) {
            int count = 5;
            float gapX = dp(1.3f * s);
            float d = Math.min((width - gapX * (count - 1)) / count, (height - dp(2.0f * s)) / 2f);
            float r = d / 2f;
            float row1Cy = startY + height * 0.26f;
            float row2Cy = startY + height * 0.74f;
            for (int i = 0; i < count; i++) {
                float cx = startX + i * (d + gapX) + r;
                canvas.drawCircle(cx, row1Cy, r, (i < topLvl) ? topP : topInact);
                canvas.drawCircle(cx, row2Cy, r, (i < botLvl) ? botP : botInact);
            }
            return;
        }

        if ("bars2".equals(st)) {
            int count = 5;
            float gapX = dp(1.2f * s);
            float barW = (width - gapX * (count - 1)) / count;
            float gapY = dp(1.5f * s);
            float rowH = (height - gapY) / 2f;
            float rad = dp(0.8f * s);
            for (int i = 0; i < count; i++) {
                float bx = startX + i * (barW + gapX);
                float frac = 0.40f + 0.60f * ((i + 1f) / count);
                float bh = Math.max(dp(1.6f * s), rowH * frac);
                rect.set(bx, startY + rowH - bh, bx + barW, startY + rowH);
                canvas.drawRoundRect(rect, rad, rad, (i < topLvl) ? topP : topInact);
                float r2Bottom = startY + height;
                rect.set(bx, r2Bottom - bh, bx + barW, r2Bottom);
                canvas.drawRoundRect(rect, rad, rad, (i < botLvl) ? botP : botInact);
            }
            return;
        }

        boolean thick = "thick".equals(st);
        int count = 5;
        float gapX = dp((thick ? 1.0f : 1.3f) * s);
        float barW = (width - gapX * (count - 1)) / count;
        float gapY = dp(1.5f * s);
        float dashH = Math.max(dp((thick ? 2.4f : 1.9f) * s), height * (thick ? 0.21f : 0.17f));
        float topH = height - dashH - gapY;
        float dashY = startY + topH + gapY;
        float rad = dp((thick ? 1.1f : 0.8f) * s);

        for (int i = 0; i < count; i++) {
            float bx = startX + i * (barW + gapX);
            float frac = 0.36f + 0.64f * ((i + 1f) / count);
            float bh = Math.max(dp(2.0f * s), topH * frac);
            rect.set(bx, startY + topH - bh, bx + barW, startY + topH);
            canvas.drawRoundRect(rect, rad, rad, (i < topLvl) ? topP : topInact);

            rect.set(bx, dashY, bx + barW, dashY + dashH);
            canvas.drawRoundRect(rect, dashH / 2f, dashH / 2f, (i < botLvl) ? botP : botInact);
        }
    }

    private void drawSingleSim(Canvas canvas, float startX, float startY, float width, float height, int level, Paint activeP, Paint inactiveP) {
        boolean isIos = "ios".equals(cfg.signalStyle);
        boolean dots = "dots".equals(cfg.signalStyle);
        float s = sc();
        int count = isIos ? 4 : 5;
        int lvl = isIos ? to4Level(level) : level;

        if (dots) {
            float gapX = dp(1.3f * s);
            float d = (width - gapX * (count - 1)) / count;
            float cy = startY + height / 2f;
            for (int i = 0; i < count; i++) {
                canvas.drawCircle(startX + i * (d + gapX) + d / 2f, cy, d / 2f, (i < lvl) ? activeP : inactiveP);
            }
            return;
        }

        float gapX = dp((isIos ? 1.5f : 1.3f) * s);
        float barW = (width - gapX * (count - 1)) / count;
        float rad = isIos ? barW / 2f : dp(0.9f * s);
        for (int i = 0; i < count; i++) {
            float bx = startX + i * (barW + gapX);
            float bh = height * (0.34f + 0.66f * ((i + 1f) / count));
            rect.set(bx, startY + height - bh, bx + barW, startY + height);
            canvas.drawRoundRect(rect, rad, rad, (i < lvl) ? activeP : inactiveP);
        }
    }

    private int to4Level(int lvl5) {
        if (lvl5 <= 0) return 0;
        if (lvl5 >= 5) return 4;
        return Math.max(1, Math.min(4, Math.round(lvl5 * 4f / 5f)));
    }
}
