package com.hyperstatusbar;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.View;
import android.view.animation.LinearInterpolator;

/**
 * Top/Bottom-edge Battery Energy Bar (matching Video 1 "Battery bar settings" & customiuizer BatteryIndicator).
 */
public class BatteryBarView extends View {
    private static final float[] GRAD_POSITIONS = {0f, 0.25f, 0.5f, 0.75f, 1f};
    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pulsePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Config cfg = new Config();
    private int level = 100;
    private boolean charging = false;
    private boolean screenOn = true;
    private float pulseFrac = 0f;
    private long lastPulseFrameMs = 0L;
    private ValueAnimator pulseAnim;
    private Runnable onFrameCallback;
    private LinearGradient cachedGrad;
    private int cachedGradW = -1;
    private int cachedGradShade, cachedGradEdge, cachedGradMid;

    public BatteryBarView(Context context) {
        super(context);
        barPaint.setStyle(Paint.Style.FILL);
        pulsePaint.setStyle(Paint.Style.FILL);
        pulsePaint.setColor(0x88FFFFFF);
        setClickable(false);
        setFocusable(false);
    }

    public void setOnFrameCallback(Runnable cb) {
        this.onFrameCallback = cb;
    }

    public void applyConfig(Config c) {
        this.cfg = c;
        setVisibility(c.enabled && c.batteryBarEnabled ? VISIBLE : GONE);
        updateAnimator();
        requestLayout();
        invalidate();
    }

    public void updateBattery(int pct, boolean isCharging) {
        this.level = Math.max(0, Math.min(100, pct));
        this.charging = isCharging;
        updateAnimator();
        invalidate();
    }

    public void setScreenOn(boolean on) {
        if (this.screenOn == on) return;
        this.screenOn = on;
        updateAnimator();
    }

    private void updateAnimator() {
        boolean shouldAnimate = screenOn && cfg.enabled && cfg.batteryBarEnabled && cfg.batteryBarAnimateCharging && charging;
        if (shouldAnimate) {
            if (pulseAnim == null) {
                pulseAnim = ValueAnimator.ofFloat(0f, 1f);
                pulseAnim.setDuration(1400);
                pulseAnim.setRepeatCount(ValueAnimator.INFINITE);
                pulseAnim.setInterpolator(new LinearInterpolator());
                pulseAnim.addUpdateListener(a -> {
                    long now = SystemClock.uptimeMillis();
                    if (now - lastPulseFrameMs < 33L) return; // Cap shimmer at 30fps (4x less GPU load on 120Hz!)
                    lastPulseFrameMs = now;
                    pulseFrac = (float) a.getAnimatedValue();
                    invalidate();
                    if (onFrameCallback != null) onFrameCallback.run();
                });
                pulseAnim.start();
            } else if (!pulseAnim.isRunning()) {
                pulseAnim.start();
            }
        } else if (pulseAnim != null && pulseAnim.isRunning()) {
            pulseAnim.cancel();
            pulseFrac = 0f;
        }
    }

    private float dp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int w = MeasureSpec.getSize(widthMeasureSpec);
        int h = (int) Math.ceil(dp(Math.max(1, cfg.batteryBarThickness)));
        setMeasuredDimension(w, h);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!cfg.enabled || !cfg.batteryBarEnabled) return;
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        float filledW = w * (level / 100f);
        int col = charging ? cfg.batteryBarChargingColor : (level <= 20 ? cfg.batteryBarLowColor : cfg.batteryBarColor);

        if (cfg.batteryBarGradient) {
            if (cachedGrad == null || cachedGradW != w
                    || cachedGradShade != cfg.batteryBarGradShade
                    || cachedGradEdge != cfg.batteryBarGradEdge
                    || cachedGradMid != cfg.batteryBarGradMiddle) {
                cachedGradW = w;
                cachedGradShade = cfg.batteryBarGradShade;
                cachedGradEdge = cfg.batteryBarGradEdge;
                cachedGradMid = cfg.batteryBarGradMiddle;
                cachedGrad = new LinearGradient(
                    0, 0, w, 0,
                    new int[]{cachedGradShade, cachedGradEdge, cachedGradMid, cachedGradEdge, cachedGradShade},
                    GRAD_POSITIONS,
                    Shader.TileMode.CLAMP
                );
            }
            barPaint.setShader(cachedGrad);
        } else {
            barPaint.setShader(null);
            barPaint.setColor(col);
        }

        if ("center".equals(cfg.batteryBarStyle)) {
            float half = filledW / 2f;
            float cx = w / 2f;
            canvas.drawRect(cx - half, 0, cx + half, h, barPaint);
        } else {
            canvas.drawRect(0, 0, filledW, h, barPaint);
            if (charging && cfg.batteryBarAnimateCharging && filledW > 4) {
                float px = pulseFrac * filledW;
                float pw = Math.min(dp(26f), filledW * 0.22f);
                canvas.drawRect(Math.max(0, px - pw), 0, Math.min(filledW, px), h, pulsePaint);
            }
        }
    }
}
