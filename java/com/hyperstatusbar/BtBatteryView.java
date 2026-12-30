package com.hyperstatusbar;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.View;

/**
 * Crisp custom Bluetooth device battery indicator calibrated to 12.4dp optical height inside an
 * 18.0dp view box so it aligns 1:1 next to the Bluetooth status icon.
 * Supports:
 * - "strip":     sleek straight vertical pill bar right beside the Bluetooth icon (HyperOS / iOS style)
 * - "strip_pct": straight vertical pill bar + percentage text
 * - "bar":       mini vertical battery capsule with top nub
 * - "bar_pct":   mini vertical battery capsule + percentage text
 * - "pct":       compact percentage text only
 */
public class BtBatteryView extends View {
    private static final int COL_LOW = 0xFFFF453A;
    private static final int COL_MED = 0xFFFFAB40;
    private static final int COL_HIGH = 0xFF34D399;

    private final Paint outlinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final RectF fillRect = new RectF();
    private final Path clipPath = new Path();
    private final Rect textBounds = new Rect();

    private int level = 60; // 0..100
    private float scale = 1.0f;
    private String style = "strip"; // strip, strip_pct, bar, bar_pct, pct
    private int frameColor = 0xFFFFFFFF;
    private int customColor = 0;
    private boolean dynamicColor = true;

    public BtBatteryView(Context context) {
        super(context);
        outlinePaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStyle(Paint.Style.FILL);
        fillPaint.setStyle(Paint.Style.FILL);
        textPaint.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        textPaint.setTextAlign(Paint.Align.LEFT);
    }

    public void configure(int batteryPct, float sc, String st, int baseTint, int customCol, boolean dynamicCol) {
        int clamped = Math.max(0, Math.min(100, batteryPct));
        String normStyle = (st != null && !st.isEmpty()) ? st : "strip";
        this.level = clamped;
        this.scale = Math.max(0.5f, Math.min(2.0f, sc));
        this.style = normStyle;
        this.frameColor = baseTint;
        this.customColor = customCol;
        this.dynamicColor = dynamicCol;
        requestLayout();
        invalidate();
    }

    private float dp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    private int resolveFillColor() {
        if (dynamicColor) {
            if (level <= 20) return COL_LOW;
            if (level <= 40) return COL_MED;
            return COL_HIGH;
        }
        return customColor != 0 ? customColor : frameColor;
    }

    private int resolveOutlineColor() {
        if (dynamicColor && level <= 20) {
            return COL_LOW;
        }
        return (!dynamicColor && customColor != 0) ? customColor : frameColor;
    }

    private boolean isStripStyle() {
        return "strip".equals(style) || "strip_pct".equals(style);
    }

    private boolean isCapsuleStyle() {
        return "bar".equals(style) || "bar_pct".equals(style);
    }

    private boolean hasPctText() {
        return "strip_pct".equals(style) || "bar_pct".equals(style) || "pct".equals(style);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        float s = scale;
        int h = (int) Math.ceil(dp(18.0f * s));
        boolean strip = isStripStyle();
        boolean capsule = isCapsuleStyle();
        boolean showPct = hasPctText();

        float totalW = 0f;
        if (strip) {
            totalW += dp(3.1f * s);
        } else if (capsule) {
            totalW += dp(7.6f * s);
        }
        if (showPct) {
            if (strip || capsule) totalW += dp(2.0f * s);
            String txt = level + "%";
            textPaint.setTextSize(dp(9.6f * s));
            textPaint.getTextBounds(txt, 0, txt.length(), textBounds);
            totalW += textBounds.width() + dp(0.8f * s);
        }
        setMeasuredDimension(Math.max(1, (int) Math.ceil(totalW + dp(0.6f))), h);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float s = scale;
        float cy = getHeight() / 2f;
        float x = dp(0.3f);

        int outlineCol = resolveOutlineColor();
        int fillCol = resolveFillColor();

        boolean strip = isStripStyle();
        boolean capsule = isCapsuleStyle();
        boolean showPct = hasPctText();

        if (strip) {
            // Sleek straight vertical pill bar right next to Bluetooth icon (HyperOS / iOS style)
            float barW = dp(2.55f * s);
            float optH = dp(12.2f * s);
            float topY = cy - optH / 2f;
            float rad = barW / 2f;

            trackPaint.setColor((outlineCol & 0x00FFFFFF) | 0x48000000);
            rect.set(x, topY, x + barW, topY + optH);
            canvas.drawRoundRect(rect, rad, rad, trackPaint);

            if (level > 0) {
                float fillH = Math.max(barW, optH * (level / 100f));
                fillH = Math.min(optH, fillH);
                int save = canvas.save();
                clipPath.reset();
                clipPath.addRoundRect(rect, rad, rad, Path.Direction.CW);
                canvas.clipPath(clipPath);
                fillPaint.setColor(fillCol);
                fillRect.set(x, topY + optH - fillH, x + barW, topY + optH);
                canvas.drawRoundRect(fillRect, rad, rad, fillPaint);
                canvas.restoreToCount(save);
            }

            x += barW + dp(0.5f * s);
        } else if (capsule) {
            // Mini vertical battery capsule with top nub
            float barW = dp(7.0f * s);
            float optH = dp(12.4f * s);
            float topY = cy - optH / 2f;
            float nubW = dp(3.0f * s);
            float nubH = dp(1.25f * s);
            float strokeW = dp(1.12f * s);

            fillPaint.setColor(outlineCol);
            float nubX = x + (barW - nubW) / 2f;
            rect.set(nubX, topY, nubX + nubW, topY + nubH + dp(0.3f));
            canvas.drawRoundRect(rect, dp(0.75f * s), dp(0.75f * s), fillPaint);

            float bodyTop = topY + nubH + dp(0.25f * s);
            float bodyBot = topY + optH;
            float halfSt = strokeW / 2f;
            float bodyRad = dp(1.65f * s);

            trackPaint.setColor((outlineCol & 0x00FFFFFF) | 0x2E000000);
            rect.set(x + halfSt, bodyTop + halfSt, x + barW - halfSt, bodyBot - halfSt);
            canvas.drawRoundRect(rect, bodyRad, bodyRad, trackPaint);

            float pad = strokeW + dp(0.55f * s);
            float innerL = x + pad;
            float innerR = x + barW - pad;
            float innerT = bodyTop + pad;
            float innerB = bodyBot - pad;
            float innerH = Math.max(0f, innerB - innerT);
            if (level > 0 && innerH > 0f && innerR > innerL) {
                float fillH = Math.max(dp(1.2f * s), innerH * (level / 100f));
                fillH = Math.min(innerH, fillH);
                fillPaint.setColor(fillCol);
                rect.set(innerL, innerB - fillH, innerR, innerB);
                canvas.drawRoundRect(rect, dp(0.65f * s), dp(0.65f * s), fillPaint);
            }

            outlinePaint.setColor(outlineCol);
            outlinePaint.setStrokeWidth(strokeW);
            rect.set(x + halfSt, bodyTop + halfSt, x + barW - halfSt, bodyBot - halfSt);
            canvas.drawRoundRect(rect, bodyRad, bodyRad, outlinePaint);

            x += barW + dp(0.6f * s);
        }

        if (showPct) {
            if (strip || capsule) x += dp(1.5f * s);
            String txt = level + "%";
            textPaint.setTextSize(dp(9.6f * s));
            textPaint.setColor(dynamicColor ? fillCol : outlineCol);
            textPaint.getTextBounds(txt, 0, txt.length(), textBounds);
            float textY = cy - textBounds.exactCenterY();
            canvas.drawText(txt, x - textBounds.left, textY, textPaint);
        }
    }
}
