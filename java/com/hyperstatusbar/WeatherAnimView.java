package com.hyperstatusbar;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.os.Handler;
import android.util.TypedValue;
import android.view.View;

import java.util.Random;

/**
 * Lightweight animated weather background overlay in the status bar (matching Video 1:
 * "Weather animation in statusbar" — drifting clouds + falling rain/snow/sun rays).
 */
public class WeatherAnimView extends View {
    private final Paint cloudPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint particlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random rng = new Random();
    private final Handler handler;

    private Config cfg = new Config();
    private boolean running = false;
    private boolean screenOn = true;
    private Runnable onFrameCallback;

    private static final int PARTICLE_COUNT = 26;
    private final float[] px = new float[PARTICLE_COUNT];
    private final float[] py = new float[PARTICLE_COUNT];
    private final float[] pv = new float[PARTICLE_COUNT];
    private final float[] ps = new float[PARTICLE_COUNT];
    private float cloudShift = 0f;
    private boolean initialized = false;

    private final Runnable frameTask = new Runnable() {
        @Override
        public void run() {
            if (!running || !screenOn || !cfg.weatherAnimEnabled) return;
            stepAnimation();
            invalidate();
            if (onFrameCallback != null) onFrameCallback.run();
            handler.postDelayed(this, 45); // ~22fps ultra-light CPU
        }
    };

    public WeatherAnimView(Context context, Handler handler) {
        super(context);
        this.handler = handler;
        setClickable(false);
        setFocusable(false);
    }

    public void setOnFrameCallback(Runnable cb) {
        this.onFrameCallback = cb;
    }

    public void setScreenOn(boolean on) {
        this.screenOn = on;
        if (!on) {
            running = false;
            handler.removeCallbacks(frameTask);
        } else if (cfg.enabled && cfg.weatherAnimEnabled && getVisibility() != GONE && !running) {
            running = true;
            handler.postDelayed(frameTask, 140);
        }
    }

    public void applyConfig(Config c) {
        this.cfg = c;
        if (c.enabled && c.weatherAnimEnabled) {
            setVisibility(VISIBLE);
            if (screenOn && !running) {
                running = true;
                handler.post(frameTask);
            }
        } else {
            running = false;
            handler.removeCallbacks(frameTask);
            setVisibility(GONE);
        }
        invalidate();
    }

    public void stop() {
        running = false;
        handler.removeCallbacks(frameTask);
    }

    private void initParticles(int w, int h) {
        if (w <= 0 || h <= 0) return;
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            px[i] = rng.nextFloat() * w;
            py[i] = rng.nextFloat() * h;
            pv[i] = dp(1.2f) + rng.nextFloat() * dp(2.2f);
            ps[i] = dp(1.0f) + rng.nextFloat() * dp(1.6f);
        }
        initialized = true;
    }

    private void stepAnimation() {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;
        if (!initialized) initParticles(w, h);

        cloudShift = (cloudShift + dp(0.35f)) % w;
        boolean snow = "snow".equals(cfg.weatherAnimStyle);
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            py[i] += snow ? pv[i] * 0.45f : pv[i];
            px[i] += snow ? (float) Math.sin(py[i] * 0.08f) * dp(0.4f) : dp(0.4f);
            if (py[i] > h) {
                py[i] = -dp(2f);
                px[i] = rng.nextFloat() * w;
            }
            if (px[i] > w) px[i] -= w;
            if (px[i] < 0) px[i] += w;
        }
    }

    private float dp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!cfg.weatherAnimEnabled) return;
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;
        if (!initialized) initParticles(w, h);

        String style = cfg.weatherAnimStyle;
        if ("sun".equals(style)) {
            float cx = w * 0.5f;
            float cy = 0f;
            cloudPaint.setShader(new RadialGradient(cx, cy, h * 2.2f, 0x55FFD54F, 0x00FFD54F, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, cloudPaint);
            cloudPaint.setShader(null);
            return;
        }

        // Soft drifting cloud puffs across the top center
        cloudPaint.setShader(null);
        float[] baseX = {w * 0.25f, w * 0.42f, w * 0.52f, w * 0.62f, w * 0.78f};
        float[] radii = {h * 0.45f, h * 0.62f, h * 0.55f, h * 0.60f, h * 0.42f};
        cloudPaint.setColor(0x55DCE7F5);
        for (int i = 0; i < baseX.length; i++) {
            float cx = (baseX[i] + cloudShift * 0.2f) % w;
            canvas.drawCircle(cx, h * 0.18f, radii[i], cloudPaint);
        }
        cloudPaint.setColor(0x38FFFFFF);
        for (int i = 0; i < baseX.length; i++) {
            float cx = (baseX[i] - cloudShift * 0.12f + w) % w;
            canvas.drawCircle(cx, h * 0.08f, radii[i] * 0.75f, cloudPaint);
        }

        if ("clouds".equals(style)) return;

        // Raindrops or snowflakes
        if ("snow".equals(style)) {
            particlePaint.setColor(0xCCFFFFFF);
            particlePaint.setStyle(Paint.Style.FILL);
            for (int i = 0; i < PARTICLE_COUNT; i++) {
                canvas.drawCircle(px[i], py[i], ps[i], particlePaint);
            }
        } else {
            particlePaint.setColor(0x99B3E5FC);
            particlePaint.setStyle(Paint.Style.STROKE);
            particlePaint.setStrokeWidth(dp(1.0f));
            for (int i = 0; i < PARTICLE_COUNT; i++) {
                canvas.drawLine(px[i], py[i], px[i] + dp(1.2f), py[i] + dp(4.5f), particlePaint);
            }
        }
    }
}
