package com.hyperstatusbar;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;

/**
 * Pixel-perfect live mirror of HyperOS's native MiuiBatteryMeterView (id/battery).
 * Keeps the stock MiuiBatteryMeterView untouched in its original container so HyperOS never
 * detaches or breaks it, while drawing its exact live children (pill, native HyperOS font digits,
 * single/double/turbo charging icon, MIUI Theme skins) rock-steady with ZERO jumping or flickering!
 */
public class StockBatteryMirrorView extends View {
    private ViewGroup sourceBattery;
    private Config cfg = new Config();
    private boolean hiddenByIsland = false;
    private int lastMeasuredW = 0;
    private long lastSourceSig = 0L;
    private final Paint tintLayerPaint = new Paint();
    private int cachedTintColor = 0;
    private PorterDuffColorFilter cachedTintFilter;

    public StockBatteryMirrorView(Context context) {
        super(context);
        setWillNotDraw(false);
    }

    public void setSource(View batteryView) {
        if (batteryView instanceof ViewGroup) {
            if (this.sourceBattery == batteryView) return;
            this.sourceBattery = (ViewGroup) batteryView;
            requestLayout();
            invalidate();
        }
    }

    public boolean hasValidSource() {
        return sourceBattery != null && computeContentWidth() > 0 && sourceBattery.getHeight() > 0;
    }

    public void applyConfig(Config c) {
        this.cfg = c;
        updateVisibilityState();
        setTranslationY(dp(c.batteryOffsetY * 0.5f));
        if (c.batteryPercentColor != cachedTintColor) {
            cachedTintColor = c.batteryPercentColor;
            cachedTintFilter = cachedTintColor != 0
                ? new PorterDuffColorFilter(cachedTintColor, PorterDuff.Mode.SRC_ATOP)
                : null;
            tintLayerPaint.setColorFilter(cachedTintFilter);
        }
        lastSourceSig = 0L;
        requestLayout();
        invalidate();
    }

    /** When user turns OFF islandKeepIcons, mirrors HyperOS hiding battery during Charging Island. */
    public boolean setHiddenByIsland(boolean hidden) {
        if (this.hiddenByIsland == hidden) return false;
        this.hiddenByIsland = hidden;
        updateVisibilityState();
        lastSourceSig = 0L;
        requestLayout();
        invalidate();
        return true;
    }

    private void updateVisibilityState() {
        int want = (cfg.batteryShowIcon && !hiddenByIsland) ? VISIBLE : GONE;
        if (getVisibility() != want) {
            setVisibility(want);
        }
    }

    public void refresh() {
        if (sourceBattery == null) return;
        int w = computeScaledWidth();
        lastSourceSig = computeSourceSig(w);
        if (w != lastMeasuredW) {
            requestLayout();
        }
        invalidate();
    }

    /** Zero-redraw check for periodic watcher: only invalidates if dimensions or visible children actually changed. */
    public boolean refreshIfChanged() {
        if (sourceBattery == null) return false;
        int w = computeScaledWidth();
        long sig = computeSourceSig(w);
        if (sig == lastSourceSig) return false;
        lastSourceSig = sig;
        if (w != lastMeasuredW) {
            requestLayout();
        }
        invalidate();
        return true;
    }

    private long computeSourceSig(int scaledW) {
        long h = scaledW * 31L + sourceBattery.getHeight();
        int n = sourceBattery.getChildCount();
        for (int i = 0; i < n; i++) {
            View ch = sourceBattery.getChildAt(i);
            if (ch == null) continue;
            h = h * 31L + (ch.getVisibility() == VISIBLE ? 1 : 0);
            h = h * 31L + ch.getWidth();
        }
        return h;
    }

    private float sc() {
        // Exact 1.0x native HyperOS battery scale (no shrink!)
        return (cfg.batteryIconSize / 100f) * (cfg.batteryIconScale / 100f);
    }

    private int computeContentWidth() {
        if (sourceBattery == null) return 0;
        int maxRight = 0;
        int minLeft = Integer.MAX_VALUE;
        for (int i = 0; i < sourceBattery.getChildCount(); i++) {
            View ch = sourceBattery.getChildAt(i);
            if (ch != null && ch.getVisibility() == VISIBLE && ch.getWidth() > 0) {
                if (ch.getLeft() < minLeft) minLeft = ch.getLeft();
                if (ch.getRight() > maxRight) maxRight = ch.getRight();
            }
        }
        if (maxRight > minLeft && minLeft < Integer.MAX_VALUE) {
            return maxRight - minLeft;
        }
        return sourceBattery.getWidth();
    }

    private int computeContentMinLeft() {
        if (sourceBattery == null) return 0;
        int minLeft = Integer.MAX_VALUE;
        for (int i = 0; i < sourceBattery.getChildCount(); i++) {
            View ch = sourceBattery.getChildAt(i);
            if (ch != null && ch.getVisibility() == VISIBLE && ch.getWidth() > 0) {
                if (ch.getLeft() < minLeft) minLeft = ch.getLeft();
            }
        }
        return minLeft < Integer.MAX_VALUE ? minLeft : 0;
    }

    private int computeScaledWidth() {
        int cw = computeContentWidth();
        if (cw <= 0) return dpInt(34f * sc());
        return (int) Math.ceil(cw * sc());
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        if (!cfg.batteryShowIcon || hiddenByIsland) {
            setMeasuredDimension(0, 0);
            return;
        }
        int w = computeScaledWidth();
        lastMeasuredW = w;
        int h = (int) Math.ceil(dp(19.0f * sc()));
        setMeasuredDimension(w, h);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!cfg.batteryShowIcon || hiddenByIsland || sourceBattery == null) return;
        int srcH = sourceBattery.getHeight();
        int cw = computeContentWidth();
        if (srcH <= 0 || cw <= 0) return;

        float s = sc();
        int minLeft = computeContentMinLeft();
        float srcCenterY = srcH / 2f;
        float dstCenterY = getHeight() / 2f;

        canvas.save();
        int layerId = -1;
        if (cachedTintFilter != null) {
            layerId = canvas.saveLayer(0f, 0f, getWidth(), getHeight(), tintLayerPaint);
        }
        canvas.translate(0f, dstCenterY);
        canvas.scale(s, s);
        canvas.translate(-minLeft, -srcCenterY);

        for (int i = 0; i < sourceBattery.getChildCount(); i++) {
            View ch = sourceBattery.getChildAt(i);
            if (ch == null || ch.getVisibility() != VISIBLE || ch.getWidth() <= 0 || ch.getHeight() <= 0) {
                continue;
            }
            canvas.save();
            canvas.translate(ch.getLeft(), ch.getTop());
            ch.draw(canvas);
            canvas.restore();
        }
        if (layerId >= 0) {
            canvas.restoreToCount(layerId);
        }
        canvas.restore();
    }

    private float dp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    private int dpInt(float v) {
        return Math.round(dp(v));
    }
}
