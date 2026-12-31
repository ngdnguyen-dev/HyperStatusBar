package com.hyperstatusbar;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

/**
 * Pixel-perfect live mirror of HyperOS's native MiuiBatteryMeterView (id/battery).
 * Keeps the stock MiuiBatteryMeterView untouched in its original container and renders its
 * children into a tiny reusable offscreen Bitmap cache ONLY when battery state actually changes,
 * so ambient weather/clock frames cost a single GPU texture blit (~0.01ms) instead of walking
 * HyperOS's ViewGroup tree at 24–60 FPS.
 */
public class StockBatteryMirrorView extends View {
    private ViewGroup sourceBattery;
    private Config cfg = new Config();
    private boolean hiddenByIsland = false;
    private int lastMeasuredW = 0;
    private long lastSourceSig = 0L;
    private final Paint tintLayerPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private int cachedTintColor = 0;
    private PorterDuffColorFilter cachedTintFilter;

    private Bitmap cachedBmp;
    private Canvas cachedCanvas;
    private boolean cacheDirty = true;

    public StockBatteryMirrorView(Context context) {
        super(context);
        setWillNotDraw(false);
    }

    public void setSource(View batteryView) {
        if (batteryView instanceof ViewGroup) {
            if (this.sourceBattery == batteryView) return;
            this.sourceBattery = (ViewGroup) batteryView;
            this.cacheDirty = true;
            this.lastSourceSig = 0L;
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
        cacheDirty = true;
        requestLayout();
        invalidate();
    }

    /** When user turns OFF islandKeepIcons, mirrors HyperOS hiding battery during Charging Island. */
    public boolean setHiddenByIsland(boolean hidden) {
        if (this.hiddenByIsland == hidden) return false;
        this.hiddenByIsland = hidden;
        updateVisibilityState();
        lastSourceSig = 0L;
        cacheDirty = true;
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
        cacheDirty = true;
        if (w != lastMeasuredW) {
            requestLayout();
        }
        invalidate();
    }

    /** Zero-redraw check for periodic watcher: only invalidates if dimensions, text, or icons actually changed. */
    public boolean refreshIfChanged() {
        if (sourceBattery == null) return false;
        int w = computeScaledWidth();
        long sig = computeSourceSig(w);
        if (sig == lastSourceSig && !cacheDirty) return false;
        lastSourceSig = sig;
        cacheDirty = true;
        if (w != lastMeasuredW) {
            requestLayout();
        }
        invalidate();
        return true;
    }

    private long computeSourceSig(int scaledW) {
        long h = scaledW * 31L + sourceBattery.getHeight();
        return hashViewTree(sourceBattery, h, 0);
    }

    private long hashViewTree(View v, long h, int depth) {
        if (v == null || depth > 3) return h;
        h = h * 31L + (v.getVisibility() == VISIBLE ? 1 : 0);
        h = h * 31L + v.getWidth();
        if (v instanceof TextView) {
            CharSequence cs = ((TextView) v).getText();
            h = h * 31L + (cs != null ? cs.toString().hashCode() : 0);
            h = h * 31L + ((TextView) v).getCurrentTextColor();
        } else if (v instanceof ImageView) {
            Drawable d = ((ImageView) v).getDrawable();
            if (d != null) {
                h = h * 31L + d.getLevel();
                Object cs = d.getConstantState();
                h = h * 31L + System.identityHashCode(cs != null ? cs : d);
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) v;
            int n = vg.getChildCount();
            for (int i = 0; i < n; i++) {
                h = hashViewTree(vg.getChildAt(i), h, depth + 1);
            }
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

    private void rebuildBitmapCache(int w, int h) {
        if (cachedBmp == null || cachedBmp.getWidth() != w || cachedBmp.getHeight() != h) {
            if (cachedBmp != null) cachedBmp.recycle();
            cachedBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            cachedCanvas = new Canvas(cachedBmp);
        }
        cachedBmp.eraseColor(Color.TRANSPARENT);

        int srcH = sourceBattery.getHeight();
        int cw = computeContentWidth();
        if (srcH <= 0 || cw <= 0) {
            cacheDirty = false;
            return;
        }

        float s = sc();
        int minLeft = computeContentMinLeft();
        float srcCenterY = srcH / 2f;
        float dstCenterY = h / 2f;

        cachedCanvas.save();
        cachedCanvas.translate(0f, dstCenterY);
        cachedCanvas.scale(s, s);
        cachedCanvas.translate(-minLeft, -srcCenterY);

        for (int i = 0; i < sourceBattery.getChildCount(); i++) {
            View ch = sourceBattery.getChildAt(i);
            if (ch == null || ch.getVisibility() != VISIBLE || ch.getWidth() <= 0 || ch.getHeight() <= 0) {
                continue;
            }
            cachedCanvas.save();
            cachedCanvas.translate(ch.getLeft(), ch.getTop());
            ch.draw(cachedCanvas);
            cachedCanvas.restore();
        }
        cachedCanvas.restore();
        cacheDirty = false;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!cfg.batteryShowIcon || hiddenByIsland || sourceBattery == null) return;
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        if (cacheDirty || cachedBmp == null || cachedBmp.getWidth() != w || cachedBmp.getHeight() != h) {
            rebuildBitmapCache(w, h);
        }
        if (cachedBmp != null) {
            canvas.drawBitmap(cachedBmp, 0f, 0f, cachedTintFilter != null ? tintLayerPaint : null);
        }
    }

    private float dp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    private int dpInt(float v) {
        return Math.round(dp(v));
    }
}
