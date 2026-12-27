package com.hyperstatusbar;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.View;

/**
 * Rock-steady Battery View with zero flicker/jumping:
 * - "default": 1:1 Native HyperOS 4.0 pill battery (smooth 3.5dp radius, exact HyperOS green charging / red low / adaptive white-dark fill, crisp centered % using getTextBounds, clean terminal nub & lightning bolt)
 * - "rect": Custom Android Rectangle with full per-level custom colors
 * - "oval": Full rounded pill style
 * - "circle": Circular ring gauge
 * - percentMode: inside, outside, icon_only, text_only
 * Calibrated to exact 12.0dp optical height inside a 16.0dp view box to align seamlessly with 5G, Signal, Wi-Fi & Status icons!
 */
public class CustomBatteryView extends View {
    private static final float VIEW_H_DP = 18.0f;
    private static final float OPTICAL_H_DP = 13.0f;

    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint boltPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Rect textBounds = new Rect();
    private final Path boltPath = new Path();

    private Config cfg = new Config();
    private int level = 100;
    private boolean charging = false;
    private int tintColor = 0xFFFFFFFF;

    public CustomBatteryView(Context context) {
        super(context);
        strokePaint.setStyle(Paint.Style.STROKE);
        fillPaint.setStyle(Paint.Style.FILL);
        boltPaint.setStyle(Paint.Style.FILL);
        textPaint.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        textPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void applyConfig(Config c) {
        this.cfg = c;
        setVisibility(c.batteryShowIcon ? VISIBLE : GONE);
        setTranslationY(dp(c.batteryOffsetY * 0.5f));
        requestLayout();
        invalidate();
    }

    public void setTintColor(int color) {
        if (this.tintColor == color) return;
        this.tintColor = color;
        invalidate();
    }

    public void updateBattery(int pct, boolean isCharging) {
        int clamped = Math.max(0, Math.min(100, pct));
        boolean widthMayChange = (isCharging != this.charging) || (String.valueOf(clamped).length() != String.valueOf(this.level).length());
        if (clamped == this.level && isCharging == this.charging) return;
        this.level = clamped;
        this.charging = isCharging;
        if (widthMayChange) requestLayout();
        invalidate();
    }

    private float dp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    private int dpInt(float v) {
        return Math.round(dp(v));
    }

    private float sc() {
        return (cfg.batteryIconSize / 100f) * (cfg.batteryIconScale / 100f);
    }

    private boolean isLightTint(int color) {
        int r = Color.red(color), g = Color.green(color), b = Color.blue(color);
        return (r * 299 + g * 587 + b * 114) / 1000 > 140;
    }

    private int resolveCustomLevelColor(int fallback) {
        if (level <= 20 && cfg.batteryColor20 != 0) return cfg.batteryColor20;
        if (level <= 40 && cfg.batteryColor40 != 0) return cfg.batteryColor40;
        if (level <= 60 && cfg.batteryColor60 != 0) return cfg.batteryColor60;
        if (level <= 80 && cfg.batteryColor80 != 0) return cfg.batteryColor80;
        if (cfg.batteryColor100 != 0) return cfg.batteryColor100;
        return fallback;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        if (!cfg.batteryShowIcon) {
            setMeasuredDimension(0, 0);
            return;
        }
        float s = sc();
        String mode = cfg.batteryPercentMode;
        String style = cfg.batteryIconStyle;
        boolean isDefault = "default".equals(style);

        String pctStr = isDefault ? String.valueOf(level) : (level + (cfg.batteryHidePercentSign ? "" : "%"));
        textPaint.setTextSize(dp(isDefault ? 9.6f * s : cfg.batteryPercentSize));
        float pctW = textPaint.measureText(pctStr);
        float boltW = charging ? dp(8.5f * (cfg.batteryChargeIconSize / 100f) * s) : 0f;

        float w;
        if (!isDefault && "text_only".equals(mode)) {
            w = pctW + boltW + dp(2f);
        } else if (!isDefault && "circle".equals(style)) {
            float d = dp(OPTICAL_H_DP * s);
            w = d + ("outside".equals(mode) ? (dp(2.5f) + pctW) : 0f) + boltW + dp(1.5f);
        } else if (isDefault) {
            float bodyW = dp(24.5f * s);
            float nubW = dp(2.6f * s);
            w = bodyW + nubW + boltW + dp(1.0f);
        } else {
            float bodyW = "inside".equals(mode) ? Math.max(dp(24.5f * s), pctW + dp(6f)) : dp(21.5f * s);
            float nubW = "oval".equals(style) ? 0f : dp(2.6f * s);
            w = bodyW + nubW + ("outside".equals(mode) ? (dp(2.5f) + pctW) : 0f) + boltW + dp(1.0f);
        }

        int h = (int) Math.ceil(dp(VIEW_H_DP * s));
        setMeasuredDimension((int) Math.ceil(w) + getPaddingLeft() + getPaddingRight(), h);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!cfg.batteryShowIcon) return;

        float s = sc();
        float cy = getHeight() / 2f;
        float x = getPaddingLeft();
        String style = cfg.batteryIconStyle;
        String mode = cfg.batteryPercentMode;

        // 1:1 Native HyperOS 4.0 Pill Battery (zero flicker, zero jumping!)
        if ("default".equals(style)) {
            float bw = dp(24.5f * s);
            float bh = dp(OPTICAL_H_DP * s);
            float top = cy - bh / 2f;
            float rad = dp(3.4f * s);

            // Track background (translucent HyperOS pill)
            fillPaint.setColor((tintColor & 0x00FFFFFF) | 0x55000000);
            rect.set(x, top, x + bw, top + bh);
            canvas.drawRoundRect(rect, rad, rad, fillPaint);

            // Fill level (HyperOS emerald green when charging, red when <=20%, adaptive white/dark normally)
            int fillCol = charging ? 0xFF34C759 : (level <= 20 ? 0xFFFF3B30 : tintColor);
            float fw = Math.max(rad, bw * (level / 100f));
            fillPaint.setColor(fillCol);
            canvas.save();
            canvas.clipRect(x, top, x + fw, top + bh);
            canvas.drawRoundRect(rect, rad, rad, fillPaint);
            canvas.restore();

            // Subtle right terminal nub
            fillPaint.setColor((tintColor & 0x00FFFFFF) | 0x99000000);
            float nubW = dp(1.6f * s);
            float nubH = bh * 0.38f;
            canvas.drawRoundRect(x + bw + dp(0.9f * s), cy - nubH / 2f, x + bw + dp(0.9f * s) + nubW, cy + nubH / 2f, dp(0.8f * s), dp(0.8f * s), fillPaint);

            // Crisp centered percentage text (auto high-contrast inside pill)
            String txt = String.valueOf(level);
            int txtCol;
            if (charging || level <= 20) {
                txtCol = 0xFFFFFFFF;
            } else {
                txtCol = isLightTint(tintColor) ? 0xFF0A0D12 : 0xFFFFFFFF;
            }
            textPaint.setColor(txtCol);
            textPaint.setTextSize(dp(9.6f * s));
            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.getTextBounds(txt, 0, txt.length(), textBounds);
            canvas.drawText(txt, x + bw / 2f, cy - textBounds.exactCenterY(), textPaint);

            if (charging) {
                drawBolt(canvas, x + bw + nubW + dp(2.6f * s), cy, tintColor, s);
            }
            return;
        }

        int baseCol = cfg.batteryPercentColor != 0 ? cfg.batteryPercentColor : tintColor;
        int fillCol = resolveCustomLevelColor(baseCol);
        String pctStr = level + (cfg.batteryHidePercentSign ? "" : "%");

        if ("text_only".equals(mode)) {
            textPaint.setColor(fillCol);
            textPaint.setTextSize(dp(cfg.batteryPercentSize));
            textPaint.setTextAlign(Paint.Align.LEFT);
            textPaint.getTextBounds(pctStr, 0, pctStr.length(), textBounds);
            canvas.drawText(pctStr, x, cy - textBounds.exactCenterY(), textPaint);
            x += textPaint.measureText(pctStr) + dp(2f);
            if (charging) drawBolt(canvas, x, cy, baseCol, s);
            return;
        }

        if ("circle".equals(style)) {
            float r = dp((OPTICAL_H_DP / 2f - 0.8f) * s);
            float cx = x + r + dp(0.8f * s);
            strokePaint.setStrokeWidth(dp(1.6f * s));
            strokePaint.setColor((baseCol & 0x00FFFFFF) | 0x44000000);
            canvas.drawCircle(cx, cy, r, strokePaint);
            strokePaint.setColor(fillCol);
            rect.set(cx - r, cy - r, cx + r, cy + r);
            canvas.drawArc(rect, -90f, 360f * (level / 100f), false, strokePaint);

            if ("inside".equals(mode)) {
                String txt = String.valueOf(level);
                textPaint.setColor(baseCol);
                textPaint.setTextSize(dp(Math.min(cfg.batteryPercentSize, 7.2f * s)));
                textPaint.setTextAlign(Paint.Align.CENTER);
                textPaint.getTextBounds(txt, 0, txt.length(), textBounds);
                canvas.drawText(txt, cx, cy - textBounds.exactCenterY(), textPaint);
            }
            x = cx + r + dp(2.2f);
            if ("outside".equals(mode)) {
                textPaint.setColor(baseCol);
                textPaint.setTextSize(dp(cfg.batteryPercentSize));
                textPaint.setTextAlign(Paint.Align.LEFT);
                textPaint.getTextBounds(pctStr, 0, pctStr.length(), textBounds);
                canvas.drawText(pctStr, x, cy - textBounds.exactCenterY(), textPaint);
                x += textPaint.measureText(pctStr) + dp(2f);
            }
            if (charging) drawBolt(canvas, x, cy, baseCol, s);
            return;
        }

        boolean oval = "oval".equals(style);
        textPaint.setTextSize(dp(cfg.batteryPercentSize));
        float pctW = textPaint.measureText(pctStr);
        float bw = "inside".equals(mode) ? Math.max(dp(24.5f * s), pctW + dp(6f)) : dp(21.5f * s);
        float bh = dp(OPTICAL_H_DP * s);
        float top = cy - bh / 2f;
        float rad = oval ? bh / 2f : dp(3.0f * s);

        if ("inside".equals(mode)) {
            fillPaint.setColor((baseCol & 0x00FFFFFF) | 0x4D000000);
            rect.set(x, top, x + bw, top + bh);
            canvas.drawRoundRect(rect, rad, rad, fillPaint);

            fillPaint.setColor(fillCol);
            float fw = Math.max(rad, bw * (level / 100f));
            canvas.save();
            canvas.clipRect(x, top, x + fw, top + bh);
            canvas.drawRoundRect(rect, rad, rad, fillPaint);
            canvas.restore();

            int insideCol = cfg.batteryInsideTextColor != 0 ? cfg.batteryInsideTextColor : 0xFF000000;
            textPaint.setColor(insideCol);
            textPaint.setTextSize(dp(Math.min(cfg.batteryPercentSize, 9.5f * s)));
            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.getTextBounds(pctStr, 0, pctStr.length(), textBounds);
            canvas.drawText(pctStr, x + bw / 2f, cy - textBounds.exactCenterY(), textPaint);
        } else {
            strokePaint.setStrokeWidth(dp(1.2f * s));
            strokePaint.setColor(baseCol);
            rect.set(x, top, x + bw, top + bh);
            canvas.drawRoundRect(rect, rad, rad, strokePaint);
            float pad = dp(1.8f * s);
            float innerW = (bw - pad * 2) * (level / 100f);
            fillPaint.setColor(fillCol);
            canvas.drawRoundRect(x + pad, top + pad, x + pad + innerW, top + bh - pad, dp(1.2f), dp(1.2f), fillPaint);
        }

        x += bw;
        if (!oval) {
            fillPaint.setColor(baseCol);
            float nubW = dp(1.6f * s);
            float nubH = bh * 0.40f;
            canvas.drawRoundRect(x + dp(0.8f * s), cy - nubH / 2f, x + dp(0.8f * s) + nubW, cy + nubH / 2f, dp(0.8f), dp(0.8f), fillPaint);
            x += nubW + dp(1.6f * s);
        } else {
            x += dp(1.6f * s);
        }

        if ("outside".equals(mode)) {
            textPaint.setColor(baseCol);
            textPaint.setTextSize(dp(cfg.batteryPercentSize));
            textPaint.setTextAlign(Paint.Align.LEFT);
            textPaint.getTextBounds(pctStr, 0, pctStr.length(), textBounds);
            canvas.drawText(pctStr, x + dp(0.8f), cy - textBounds.exactCenterY(), textPaint);
            x += textPaint.measureText(pctStr) + dp(2.2f);
        }

        if (charging) {
            drawBolt(canvas, x + dp(0.8f * s), cy, baseCol, s);
        }
    }

    private void drawBolt(Canvas canvas, float startX, float cy, int fallback, float s) {
        float bs = (cfg.batteryChargeIconSize / 100f) * s;
        float bh = dp(10.5f * bs);
        float bw = dp(6.0f * bs);
        float top = cy - bh / 2f;
        boltPath.reset();
        boltPath.moveTo(startX + bw * 0.62f, top);
        boltPath.lineTo(startX, top + bh * 0.56f);
        boltPath.lineTo(startX + bw * 0.44f, top + bh * 0.56f);
        boltPath.lineTo(startX + bw * 0.32f, top + bh);
        boltPath.lineTo(startX + bw, top + bh * 0.42f);
        boltPath.lineTo(startX + bw * 0.56f, top + bh * 0.42f);
        boltPath.close();
        boltPaint.setColor(cfg.batteryChargeIconColor != 0 ? cfg.batteryChargeIconColor : fallback);
        canvas.drawPath(boltPath, boltPaint);
    }
}
