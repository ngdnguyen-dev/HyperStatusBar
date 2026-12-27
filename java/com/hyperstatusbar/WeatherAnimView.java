package com.hyperstatusbar;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Handler;
import android.util.TypedValue;
import android.view.View;

import java.util.Calendar;
import java.util.Random;

/**
 * Realistic, atmospheric, zero-GC animated weather overlay for HyperStatusBar.
 * Automatically syncs with real live weather (day/night + condition) when weatherAnimStyle="auto",
 * or renders any chosen style: sun, clear_night, partly_cloudy, clouds, rain_clouds, thunder, snow, fog.
 * All shaders, bitmaps, paths, and particle pools are pre-allocated -> 0 allocations in onDraw().
 */
public class WeatherAnimView extends View {
    private static final int MAX_RAIN = 56;
    private static final int MAX_SNOW = 44;
    private static final int MAX_STARS = 34;
    private static final int MAX_MOTES = 18;
    private static final int MAX_SPLASHES = 14;
    private static final int CLOUD_COUNT = 7;

    private final Handler handler;
    private final Random rng = new Random();

    // Reusable Paints (0 per-frame allocation)
    private final Paint washPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint spritePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint boltGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint boltCorePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF dstRect = new RectF();
    private final Path rayPath = new Path();
    private final Path boltPath = new Path();
    private final Path branchPath = new Path();

    // Cached offscreen soft sprites (built once!)
    private Bitmap lightCloudBmp;
    private Bitmap lightBgCloudBmp;
    private Bitmap stormCloudBmp;
    private Bitmap glowDotBmp;

    // Cached view-size shaders
    private int cachedW = 0, cachedH = 0;
    private String cachedShaderStyle = "";
    private boolean cachedShaderNight = false;
    private boolean cachedShaderLightBg = false;
    private boolean lightBackground = false;
    private Shader topWashShader;
    private Shader sunHaloShader;
    private Shader sunCoreShader;
    private Shader moonHaloShader;
    private Shader fogBandShader;

    private Config cfg = new Config();
    private String liveCondition = "";
    private boolean liveIsNight = false;
    private boolean hasLiveWeather = false;

    private boolean running = false;
    private boolean screenOn = true;
    private boolean initialized = false;
    private Runnable onFrameCallback;
    private float animTime = 0f;

    // Cloud pool (2 depth layers)
    private final float[] clX = new float[CLOUD_COUNT];
    private final float[] clY = new float[CLOUD_COUNT];
    private final float[] clW = new float[CLOUD_COUNT];
    private final float[] clH = new float[CLOUD_COUNT];
    private final float[] clSpd = new float[CLOUD_COUNT];
    private final float[] clAlpha = new float[CLOUD_COUNT];
    private final float[] clPhase = new float[CLOUD_COUNT];

    // Rain particle pool (near + far depth)
    private final float[] rx = new float[MAX_RAIN];
    private final float[] ry = new float[MAX_RAIN];
    private final float[] rv = new float[MAX_RAIN];
    private final float[] rLen = new float[MAX_RAIN];
    private final float[] rDepth = new float[MAX_RAIN]; // 0.35..1.0

    // Rain bottom-edge splash pool
    private final float[] spX = new float[MAX_SPLASHES];
    private final float[] spAge = new float[MAX_SPLASHES]; // 0..1, >=1 means inactive
    private int splashCursor = 0;

    // Snow particle pool
    private final float[] sx = new float[MAX_SNOW];
    private final float[] sy = new float[MAX_SNOW];
    private final float[] sv = new float[MAX_SNOW];
    private final float[] sr = new float[MAX_SNOW];
    private final float[] sPhase = new float[MAX_SNOW];
    private final float[] sFreq = new float[MAX_SNOW];
    private final float[] sDepth = new float[MAX_SNOW];

    // Starfield + shooting star
    private final float[] stX = new float[MAX_STARS];
    private final float[] stY = new float[MAX_STARS];
    private final float[] stR = new float[MAX_STARS];
    private final float[] stPhase = new float[MAX_STARS];
    private final float[] stSpeed = new float[MAX_STARS];
    private final boolean[] stBright = new boolean[MAX_STARS];

    private boolean meteorActive = false;
    private float meteorX, meteorY, meteorVx, meteorVy, meteorLife, meteorMaxLife;
    private float nextMeteorCooldown = 3.5f;

    // Sun dust motes
    private final float[] mtX = new float[MAX_MOTES];
    private final float[] mtY = new float[MAX_MOTES];
    private final float[] mtVx = new float[MAX_MOTES];
    private final float[] mtR = new float[MAX_MOTES];
    private final float[] mtPhase = new float[MAX_MOTES];

    // Lightning state (thunderstorm)
    private float lightningCooldown = 2.4f;
    private float lightningElapsed = -1f; // <0 inactive
    private float lightningDuration = 0.42f;
    private float lightningOriginX = 0f;
    private float lightningIntensity = 0f;

    private final Runnable frameTask = new Runnable() {
        @Override
        public void run() {
            if (!running || !screenOn || !cfg.weatherAnimEnabled) return;
            stepAnimation(0.033f);
            invalidate();
            if (onFrameCallback != null) onFrameCallback.run();
            handler.postDelayed(this, 33L); // Smooth 30fps, ultra-low CPU
        }
    };

    public WeatherAnimView(Context context, Handler handler) {
        super(context);
        this.handler = handler;
        setClickable(false);
        setFocusable(false);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        fillPaint.setStyle(Paint.Style.FILL);
        boltGlowPaint.setStyle(Paint.Style.STROKE);
        boltGlowPaint.setStrokeCap(Paint.Cap.ROUND);
        boltGlowPaint.setStrokeJoin(Paint.Join.ROUND);
        boltCorePaint.setStyle(Paint.Style.STROKE);
        boltCorePaint.setStrokeCap(Paint.Cap.ROUND);
        boltCorePaint.setStrokeJoin(Paint.Join.ROUND);
        for (int i = 0; i < MAX_SPLASHES; i++) spAge[i] = 1f;
    }

    public void setOnFrameCallback(Runnable cb) {
        this.onFrameCallback = cb;
    }

    public void setLiveWeather(String conditionType, boolean isNight) {
        this.liveCondition = conditionType != null ? conditionType : "";
        this.liveIsNight = isNight;
        this.hasLiveWeather = !this.liveCondition.isEmpty();
        cachedShaderStyle = ""; // force shader refresh on next draw
        invalidate();
    }

    public void setLightBackground(boolean lightBg) {
        if (this.lightBackground == lightBg) return;
        this.lightBackground = lightBg;
        cachedShaderStyle = "";
        invalidate();
    }

    public void setScreenOn(boolean on) {
        this.screenOn = on;
        if (!on) {
            running = false;
            handler.removeCallbacks(frameTask);
        } else if (cfg.enabled && cfg.weatherAnimEnabled && getVisibility() != GONE && !running) {
            running = true;
            handler.postDelayed(frameTask, 120L);
        }
    }

    public void applyConfig(Config c) {
        String prevStyle = resolveEffectiveStyle();
        this.cfg = c;
        cachedShaderStyle = "";
        String nextStyle = resolveEffectiveStyle();
        if (!nextStyle.equals(prevStyle)) {
            if ("thunder".equals(nextStyle)) lightningCooldown = 0.65f;
            if ("clear_night".equals(nextStyle)) nextMeteorCooldown = 1.4f;
        }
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

    private boolean isCurrentlyNight() {
        if (hasLiveWeather) return liveIsNight;
        int hr = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        return hr < 6 || hr >= 18;
    }

    private String resolveEffectiveStyle() {
        String s = cfg.weatherAnimStyle;
        if (s == null || s.isEmpty() || "auto".equals(s)) {
            if (hasLiveWeather) return liveCondition;
            return isCurrentlyNight() ? "clear_night" : "sun";
        }
        return s;
    }

    private void ensureSprites() {
        if (lightCloudBmp == null) {
            lightCloudBmp = createSoftCloudBitmap(160, 72, 0);
        }
        if (lightBgCloudBmp == null) {
            lightBgCloudBmp = createSoftCloudBitmap(160, 72, 1);
        }
        if (stormCloudBmp == null) {
            stormCloudBmp = createSoftCloudBitmap(180, 76, 2);
        }
        if (glowDotBmp == null) {
            glowDotBmp = createGlowDotBitmap(36);
        }
    }

    /** Generates an organic multi-lobe volumetric cloud sprite with smooth feathered edges (built once).
     *  mode: 0 = light cloud on dark bg, 1 = soft slate-blue cloud on light bg, 2 = storm cloud. */
    private Bitmap createSoftCloudBitmap(int w, int h, int mode) {
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        // 5 overlapping radial puffs forming a natural fluffy cloud silhouette
        float[][] puffs = {
            {w * 0.24f, h * 0.56f, h * 0.42f},
            {w * 0.40f, h * 0.42f, h * 0.54f},
            {w * 0.56f, h * 0.38f, h * 0.58f},
            {w * 0.72f, h * 0.48f, h * 0.48f},
            {w * 0.84f, h * 0.58f, h * 0.36f}
        };

        int topCol, midCol, edgeCol;
        if (mode == 2) {
            topCol = Color.argb(190, 124, 146, 174);
            midCol = Color.argb(135, 76, 94, 120);
            edgeCol = Color.argb(0, 56, 72, 96);
        } else if (mode == 1) {
            topCol = Color.argb(165, 132, 158, 190);
            midCol = Color.argb(102, 154, 178, 206);
            edgeCol = Color.argb(0, 168, 190, 214);
        } else {
            topCol = Color.argb(195, 244, 249, 255);
            midCol = Color.argb(120, 212, 226, 242);
            edgeCol = Color.argb(0, 200, 220, 242);
        }

        for (float[] pf : puffs) {
            p.setShader(new RadialGradient(
                pf[0], pf[1] - pf[2] * 0.14f, pf[2],
                new int[]{topCol, midCol, edgeCol},
                new float[]{0f, 0.52f, 1f},
                Shader.TileMode.CLAMP
            ));
            c.drawCircle(pf[0], pf[1], pf[2], p);
        }

        // Subtle brighter upper highlight rim on sunlit/moonlit top edge
        int rimCol = mode == 2 ? Color.argb(75, 195, 215, 238) : Color.argb(mode == 1 ? 65 : 115, 255, 255, 255);
        int rimZero = Color.argb(0, 255, 255, 255);
        p.setShader(new RadialGradient(
            w * 0.52f, h * 0.26f, h * 0.44f,
            new int[]{rimCol, rimZero},
            new float[]{0f, 1f},
            Shader.TileMode.CLAMP
        ));
        c.drawCircle(w * 0.52f, h * 0.28f, h * 0.44f, p);
        return bmp;
    }

    private Bitmap createGlowDotBitmap(int size) {
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float half = size * 0.5f;
        p.setShader(new RadialGradient(
            half, half, half,
            new int[]{0xFFFFFFFF, 0xAAFFFFFF, 0x22FFFFFF, 0x00FFFFFF},
            new float[]{0f, 0.28f, 0.68f, 1f},
            Shader.TileMode.CLAMP
        ));
        c.drawCircle(half, half, half, p);
        return bmp;
    }

    private void ensureShaders(int w, int h, String style, boolean night) {
        if (w == cachedW && h == cachedH && style.equals(cachedShaderStyle)
                && night == cachedShaderNight && lightBackground == cachedShaderLightBg) {
            return;
        }
        cachedW = w;
        cachedH = h;
        cachedShaderStyle = style;
        cachedShaderNight = night;
        cachedShaderLightBg = lightBackground;

        int washTop, washMid;
        switch (style) {
            case "sun":
                washTop = Color.argb(86, 255, 196, 72);
                washMid = Color.argb(28, 255, 224, 130);
                break;
            case "clear_night":
                washTop = Color.argb(118, 18, 32, 74);
                washMid = Color.argb(46, 30, 52, 108);
                break;
            case "partly_cloudy":
                washTop = night ? Color.argb(95, 24, 42, 82) : Color.argb(72, 118, 182, 242);
                washMid = night ? Color.argb(34, 38, 60, 104) : Color.argb(24, 180, 218, 250);
                break;
            case "clouds":
                washTop = night ? Color.argb(102, 34, 44, 64) : Color.argb(82, 128, 152, 182);
                washMid = night ? Color.argb(38, 44, 56, 78) : Color.argb(28, 156, 178, 204);
                break;
            case "rain_clouds":
                washTop = Color.argb(118, 28, 44, 70);
                washMid = Color.argb(46, 46, 70, 104);
                break;
            case "thunder":
                washTop = Color.argb(136, 20, 28, 52);
                washMid = Color.argb(56, 36, 48, 82);
                break;
            case "snow":
                washTop = Color.argb(96, 128, 176, 224);
                washMid = Color.argb(34, 174, 212, 245);
                break;
            case "fog":
                washTop = Color.argb(92, 186, 204, 220);
                washMid = Color.argb(42, 204, 218, 232);
                break;
            default:
                washTop = Color.argb(70, 120, 170, 220);
                washMid = Color.argb(20, 120, 170, 220);
                break;
        }
        topWashShader = new LinearGradient(
            0f, 0f, 0f, h,
            new int[]{washTop, washMid, 0x00000000},
            new float[]{0f, 0.56f, 1f},
            Shader.TileMode.CLAMP
        );

        float sunX = w * 0.64f;
        float sunY = -h * 0.14f;
        sunHaloShader = new RadialGradient(
            sunX, sunY, Math.max(h * 2.5f, w * 0.34f),
            new int[]{Color.argb(138, 255, 216, 102), Color.argb(66, 255, 190, 74), Color.argb(16, 255, 210, 120), 0x00FFD54F},
            new float[]{0f, 0.32f, 0.68f, 1f},
            Shader.TileMode.CLAMP
        );
        sunCoreShader = new RadialGradient(
            sunX, sunY, h * 0.92f,
            new int[]{Color.argb(195, 255, 250, 220), Color.argb(110, 255, 218, 108), 0x00FFD54F},
            new float[]{0f, 0.45f, 1f},
            Shader.TileMode.CLAMP
        );

        float moonX = w * 0.36f;
        float moonY = h * 0.20f;
        moonHaloShader = new RadialGradient(
            moonX, moonY, h * 1.85f,
            new int[]{Color.argb(125, 218, 236, 255), Color.argb(44, 130, 178, 245), 0x006495ED},
            new float[]{0f, 0.44f, 1f},
            Shader.TileMode.CLAMP
        );

        fogBandShader = new LinearGradient(
            0f, 0f, w * 0.55f, 0f,
            lightBackground
                ? new int[]{0x008DA4BC, 0x558EA6BE, 0x709BB2C8, 0x488DA4BC, 0x008DA4BC}
                : new int[]{0x00DCE8F2, 0x66E4EFF8, 0x80F2F8FC, 0x55DCE8F2, 0x00DCE8F2},
            new float[]{0f, 0.25f, 0.52f, 0.78f, 1f},
            Shader.TileMode.MIRROR
        );
    }

    private void initPools(int w, int h) {
        if (w <= 0 || h <= 0) return;

        // Volumetric clouds distributed seamlessly across width
        for (int i = 0; i < CLOUD_COUNT; i++) {
            boolean near = (i >= CLOUD_COUNT / 2);
            clW[i] = h * (near ? (2.6f + rng.nextFloat() * 1.4f) : (2.0f + rng.nextFloat() * 1.1f));
            clH[i] = clW[i] * 0.43f;
            clX[i] = (w / (float) CLOUD_COUNT) * i + rng.nextFloat() * dp(24f);
            clY[i] = near ? (-clH[i] * 0.22f + rng.nextFloat() * h * 0.14f) : (-clH[i] * 0.34f + rng.nextFloat() * h * 0.10f);
            clSpd[i] = dp(near ? (6.5f + rng.nextFloat() * 4.5f) : (3.2f + rng.nextFloat() * 2.4f));
            clAlpha[i] = near ? (0.68f + rng.nextFloat() * 0.24f) : (0.42f + rng.nextFloat() * 0.22f);
            clPhase[i] = rng.nextFloat() * 6.283f;
        }

        // Raindrops
        for (int i = 0; i < MAX_RAIN; i++) {
            float depth = 0.35f + rng.nextFloat() * 0.65f;
            rDepth[i] = depth;
            rx[i] = rng.nextFloat() * w;
            ry[i] = rng.nextFloat() * h;
            rv[i] = dp(55f + depth * 95f); // px/sec
            rLen[i] = dp(4.0f + depth * 6.2f);
        }

        // Snowflakes
        for (int i = 0; i < MAX_SNOW; i++) {
            float depth = 0.35f + rng.nextFloat() * 0.65f;
            sDepth[i] = depth;
            sx[i] = rng.nextFloat() * w;
            sy[i] = rng.nextFloat() * h;
            sv[i] = dp(9f + depth * 18f);
            sr[i] = dp(1.0f + depth * 1.85f);
            sPhase[i] = rng.nextFloat() * 6.283f;
            sFreq[i] = 1.4f + rng.nextFloat() * 2.2f;
        }

        // Starfield
        for (int i = 0; i < MAX_STARS; i++) {
            stX[i] = (i + 0.2f + rng.nextFloat() * 0.6f) * (w / (float) MAX_STARS);
            stY[i] = dp(2.5f) + rng.nextFloat() * (h * 0.78f);
            boolean bright = (i % 5 == 0);
            stBright[i] = bright;
            stR[i] = dp(bright ? (1.15f + rng.nextFloat() * 0.55f) : (0.55f + rng.nextFloat() * 0.55f));
            stPhase[i] = rng.nextFloat() * 6.283f;
            stSpeed[i] = 1.3f + rng.nextFloat() * 2.4f;
        }

        // Sunlit motes
        for (int i = 0; i < MAX_MOTES; i++) {
            mtX[i] = rng.nextFloat() * w;
            mtY[i] = rng.nextFloat() * h;
            mtVx[i] = dp(3.5f + rng.nextFloat() * 6.5f);
            mtR[i] = dp(1.3f + rng.nextFloat() * 2.0f);
            mtPhase[i] = rng.nextFloat() * 6.283f;
        }

        initialized = true;
    }

    private void stepAnimation(float dt) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;
        if (!initialized) initPools(w, h);

        animTime += dt;
        String style = resolveEffectiveStyle();
        float intensity = Math.max(0.4f, Math.min(1.5f, cfg.weatherAnimIntensity / 100f));

        // Drift clouds for cloudy / rain / thunder / snow / partly_cloudy
        if ("partly_cloudy".equals(style) || "clouds".equals(style)
                || "rain_clouds".equals(style) || "thunder".equals(style) || "snow".equals(style)) {
            float spdMul = ("thunder".equals(style) ? 1.45f : ("rain_clouds".equals(style) ? 1.2f : 0.85f));
            for (int i = 0; i < CLOUD_COUNT; i++) {
                clX[i] += clSpd[i] * spdMul * dt;
                if (clX[i] - clW[i] * 0.2f > w) {
                    clX[i] = -clW[i] * 1.05f;
                }
            }
        }

        // Rain & Thunder drops + bottom-edge micro-splashes
        if ("rain_clouds".equals(style) || "thunder".equals(style)) {
            boolean heavy = "thunder".equals(style);
            int activeCount = Math.min(MAX_RAIN, Math.round((heavy ? 44 : 34) * intensity));
            float windAngle = heavy ? 0.26f : 0.19f;
            float speedMul = heavy ? 1.25f : 1.0f;
            for (int i = 0; i < activeCount; i++) {
                float dy = rv[i] * speedMul * dt;
                ry[i] += dy;
                rx[i] += dy * windAngle;
                if (ry[i] > h) {
                    // Spawn subtle splash on foreground raindrops
                    if (rDepth[i] > 0.72f && rng.nextFloat() < 0.42f) {
                        spX[splashCursor] = rx[i];
                        spAge[splashCursor] = 0f;
                        splashCursor = (splashCursor + 1) % MAX_SPLASHES;
                    }
                    ry[i] = -rLen[i] - rng.nextFloat() * h * 0.25f;
                    rx[i] = rng.nextFloat() * (w + dp(24f)) - dp(18f);
                }
                if (rx[i] > w + dp(10f)) rx[i] -= (w + dp(18f));
            }
            for (int i = 0; i < MAX_SPLASHES; i++) {
                if (spAge[i] < 1f) {
                    spAge[i] += dt * 4.2f; // 240ms splash ripple
                }
            }
        }

        // Lightning strike timing (double-flicker realism!)
        if ("thunder".equals(style)) {
            if (lightningElapsed >= 0f) {
                lightningElapsed += dt;
                float p = lightningElapsed / lightningDuration;
                if (p >= 1f) {
                    lightningElapsed = -1f;
                    lightningIntensity = 0f;
                    lightningCooldown = 4.2f + rng.nextFloat() * 5.2f;
                } else if (p < 0.16f) {
                    lightningIntensity = p / 0.16f * 0.72f;
                } else if (p < 0.30f) {
                    lightningIntensity = 0.24f;
                } else if (p < 0.48f) {
                    lightningIntensity = 1.0f;
                } else {
                    float fade = 1f - (p - 0.48f) / 0.52f;
                    lightningIntensity = fade * fade;
                }
            } else {
                lightningCooldown -= dt;
                if (lightningCooldown <= 0f) {
                    triggerLightning(w, h);
                }
            }
        } else {
            lightningElapsed = -1f;
            lightningIntensity = 0f;
        }

        // Snowflakes
        if ("snow".equals(style)) {
            int activeCount = Math.min(MAX_SNOW, Math.round(30 * intensity));
            for (int i = 0; i < activeCount; i++) {
                sy[i] += sv[i] * dt;
                sx[i] += (float) Math.sin(animTime * sFreq[i] + sPhase[i]) * dp(11f) * sDepth[i] * dt;
                if (sy[i] > h + sr[i]) {
                    sy[i] = -sr[i] * 2f;
                    sx[i] = rng.nextFloat() * w;
                }
                if (sx[i] > w + sr[i]) sx[i] -= (w + sr[i] * 2f);
                if (sx[i] < -sr[i]) sx[i] += (w + sr[i] * 2f);
            }
        }

        // Shooting star on clear night
        if ("clear_night".equals(style)) {
            if (meteorActive) {
                meteorLife += dt;
                meteorX += meteorVx * dt;
                meteorY += meteorVy * dt;
                if (meteorLife >= meteorMaxLife || meteorX > w + dp(30f) || meteorY > h + dp(12f)) {
                    meteorActive = false;
                    nextMeteorCooldown = 5.0f + rng.nextFloat() * 6.5f;
                }
            } else {
                nextMeteorCooldown -= dt;
                if (nextMeteorCooldown <= 0f) {
                    meteorActive = true;
                    meteorLife = 0f;
                    meteorMaxLife = 0.55f + rng.nextFloat() * 0.28f;
                    meteorX = w * (0.14f + rng.nextFloat() * 0.52f);
                    meteorY = h * (0.06f + rng.nextFloat() * 0.20f);
                    meteorVx = dp(170f + rng.nextFloat() * 90f);
                    meteorVy = dp(42f + rng.nextFloat() * 28f);
                }
            }
        } else {
            meteorActive = false;
        }

        // Sunlit floating bokeh motes
        if ("sun".equals(style)) {
            for (int i = 0; i < MAX_MOTES; i++) {
                mtX[i] += mtVx[i] * dt;
                mtY[i] += (float) Math.sin(animTime * 1.1f + mtPhase[i]) * dp(2.4f) * dt;
                if (mtX[i] > w + mtR[i] * 2f) {
                    mtX[i] = -mtR[i] * 2f;
                    mtY[i] = dp(3f) + rng.nextFloat() * (h - dp(6f));
                }
            }
        }
    }

    private void triggerLightning(int w, int h) {
        lightningElapsed = 0f;
        lightningDuration = 0.34f + rng.nextFloat() * 0.16f;
        // Strike naturally in left or right sky away from center camera cutout
        boolean rightSide = rng.nextBoolean();
        lightningOriginX = rightSide
            ? w * (0.60f + rng.nextFloat() * 0.28f)
            : w * (0.12f + rng.nextFloat() * 0.28f);

        boltPath.reset();
        branchPath.reset();
        float x = lightningOriginX;
        float y = 0f;
        boltPath.moveTo(x, y);
        int segs = 5;
        boolean branched = false;
        for (int i = 1; i <= segs; i++) {
            float ny = (h * 0.94f) * (i / (float) segs);
            float nx = x + (rng.nextFloat() - 0.45f) * dp(11f);
            boltPath.lineTo(nx, ny);
            if (!branched && i == 2) {
                branched = true;
                branchPath.moveTo(nx, ny);
                float bx1 = nx + (rng.nextBoolean() ? dp(6.5f) : -dp(6.5f));
                float by1 = ny + h * 0.20f;
                float bx2 = bx1 + (bx1 > nx ? dp(4.5f) : -dp(4.5f));
                float by2 = by1 + h * 0.18f;
                branchPath.lineTo(bx1, by1);
                branchPath.lineTo(bx2, by2);
            }
            x = nx;
            y = ny;
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        initialized = false;
        cachedW = 0;
        cachedH = 0;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!cfg.weatherAnimEnabled) return;
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        ensureSprites();
        if (!initialized) initPools(w, h);

        String style = resolveEffectiveStyle();
        boolean night = "clear_night".equals(style) || (isCurrentlyNight() && !"sun".equals(style));
        ensureShaders(w, h, style, night);

        float opacity = Math.max(0.20f, Math.min(1.0f, cfg.weatherAnimOpacity / 100f));
        float intensity = Math.max(0.4f, Math.min(1.5f, cfg.weatherAnimIntensity / 100f));

        // 1) Subtle atmospheric sky wash feathered toward the bottom edge
        washPaint.setShader(topWashShader);
        washPaint.setAlpha(Math.round(255 * opacity));
        canvas.drawRect(0f, 0f, w, h, washPaint);
        washPaint.setShader(null);

        switch (style) {
            case "sun":
                drawSunScene(canvas, w, h, opacity, intensity);
                break;
            case "clear_night":
                drawClearNightScene(canvas, w, h, opacity, intensity);
                break;
            case "partly_cloudy":
                drawPartlyCloudyScene(canvas, w, h, night, opacity, intensity);
                break;
            case "clouds":
                drawCloudsLayer(canvas, w, h, false, opacity * 0.92f, 1.0f);
                break;
            case "rain_clouds":
                drawCloudsLayer(canvas, w, h, true, opacity * 0.95f, 0.92f);
                drawRainLayer(canvas, w, h, false, opacity, intensity);
                break;
            case "thunder":
                drawThunderScene(canvas, w, h, opacity, intensity);
                break;
            case "snow":
                drawCloudsLayer(canvas, w, h, false, opacity * 0.62f, 0.75f);
                drawSnowLayer(canvas, w, h, opacity, intensity);
                break;
            case "fog":
                drawFogScene(canvas, w, h, opacity, intensity);
                break;
            default:
                drawSunScene(canvas, w, h, opacity, intensity);
                break;
        }
    }

    private void drawSunScene(Canvas canvas, int w, int h, float opacity, float intensity) {
        float pulse = 0.90f + 0.10f * (float) Math.sin(animTime * 1.15f);
        float sunX = w * 0.64f;
        float sunY = -h * 0.14f;

        // Warm outer corona
        washPaint.setShader(sunHaloShader);
        washPaint.setAlpha(Math.round(235 * opacity * pulse));
        canvas.drawRect(0f, 0f, w, h, washPaint);

        // Volumetric sunbeams fanning slowly across the bar
        washPaint.setShader(null);
        int rayCount = 5;
        for (int i = 0; i < rayCount; i++) {
            float baseDeg = 112f + i * 16f + (float) Math.sin(animTime * 0.42f + i * 1.3f) * 4.5f;
            float spread = 4.2f + (i % 2) * 1.8f;
            double rad1 = Math.toRadians(baseDeg - spread);
            double rad2 = Math.toRadians(baseDeg + spread);
            float len = h * 2.4f;
            rayPath.reset();
            rayPath.moveTo(sunX, sunY);
            rayPath.lineTo(sunX + (float) Math.cos(rad1) * len, sunY + (float) Math.sin(rad1) * len);
            rayPath.lineTo(sunX + (float) Math.cos(rad2) * len, sunY + (float) Math.sin(rad2) * len);
            rayPath.close();

            float rayWave = 0.55f + 0.45f * (float) Math.sin(animTime * 0.9f + i * 1.6f);
            if (lightBackground) {
                fillPaint.setColor(Color.argb(Math.round(46 * opacity * rayWave * Math.min(1.25f, intensity)), 245, 174, 32));
            } else {
                fillPaint.setColor(Color.argb(Math.round(32 * opacity * rayWave * Math.min(1.25f, intensity)), 255, 232, 148));
            }
            canvas.drawPath(rayPath, fillPaint);
        }

        // Bright golden core peek at top edge
        washPaint.setShader(sunCoreShader);
        washPaint.setAlpha(Math.round(220 * opacity * pulse));
        canvas.drawRect(0f, 0f, w, h, washPaint);
        washPaint.setShader(null);

        // Soft drifting golden bokeh motes
        int moteCount = Math.min(MAX_MOTES, Math.round(11 * intensity));
        for (int i = 0; i < moteCount; i++) {
            float shimmer = 0.45f + 0.55f * (float) Math.sin(animTime * 1.7f + mtPhase[i]);
            float r = mtR[i];
            if (lightBackground) {
                fillPaint.setColor(Color.argb(Math.round(95 * opacity * shimmer), 245, 176, 40));
                canvas.drawCircle(mtX[i], mtY[i], r * 1.15f, fillPaint);
            } else {
                spritePaint.setAlpha(Math.round(105 * opacity * shimmer));
                dstRect.set(mtX[i] - r * 2.2f, mtY[i] - r * 2.2f, mtX[i] + r * 2.2f, mtY[i] + r * 2.2f);
                canvas.drawBitmap(glowDotBmp, null, dstRect, spritePaint);
            }
        }
    }

    private void drawClearNightScene(Canvas canvas, int w, int h, float opacity, float intensity) {
        // Subtle moonlight halo near left-center
        washPaint.setShader(moonHaloShader);
        washPaint.setAlpha(Math.round(175 * opacity));
        canvas.drawRect(0f, 0f, w, h, washPaint);
        washPaint.setShader(null);

        // Multi-layer twinkling stars
        int starCount = Math.min(MAX_STARS, Math.round(26 * intensity));
        for (int i = 0; i < starCount; i++) {
            float tw = 0.30f + 0.70f * (0.5f + 0.5f * (float) Math.sin(animTime * stSpeed[i] + stPhase[i]));
            int alpha = Math.round((stBright[i] ? 235 : 165) * opacity * tw);
            if (stBright[i]) {
                // Soft bokeh halo + tiny 4-point star flare
                float gr = stR[i] * 3.0f;
                spritePaint.setAlpha(Math.round(alpha * 0.60f));
                dstRect.set(stX[i] - gr, stY[i] - gr, stX[i] + gr, stY[i] + gr);
                canvas.drawBitmap(glowDotBmp, null, dstRect, spritePaint);

                strokePaint.setStrokeWidth(dp(0.65f));
                strokePaint.setColor(Color.argb(Math.round(alpha * 0.78f), 224, 240, 255));
                float arm = stR[i] * 2.3f * (0.7f + 0.3f * tw);
                canvas.drawLine(stX[i] - arm, stY[i], stX[i] + arm, stY[i], strokePaint);
                canvas.drawLine(stX[i], stY[i] - arm, stX[i], stY[i] + arm, strokePaint);
            }
            fillPaint.setColor(Color.argb(alpha, 238, 246, 255));
            canvas.drawCircle(stX[i], stY[i], stR[i], fillPaint);
        }

        // Graceful shooting star streak
        if (meteorActive) {
            float prog = meteorLife / meteorMaxLife;
            float env = prog < 0.25f ? (prog / 0.25f) : (1f - (prog - 0.25f) / 0.75f);
            float tailLen = dp(26f);
            float norm = (float) Math.hypot(meteorVx, meteorVy);
            float dx = (norm > 1f) ? (meteorVx / norm) * tailLen : tailLen;
            float dy = (norm > 1f) ? (meteorVy / norm) * tailLen : 0f;

            strokePaint.setStrokeWidth(dp(1.35f));
            strokePaint.setColor(Color.argb(Math.round(210 * opacity * env), 208, 238, 255));
            canvas.drawLine(meteorX, meteorY, meteorX - dx, meteorY - dy, strokePaint);

            strokePaint.setStrokeWidth(dp(0.7f));
            strokePaint.setColor(Color.argb(Math.round(95 * opacity * env), 160, 212, 255));
            canvas.drawLine(meteorX - dx * 0.4f, meteorY - dy * 0.4f, meteorX - dx * 1.45f, meteorY - dy * 1.45f, strokePaint);

            float hr = dp(3.0f);
            spritePaint.setAlpha(Math.round(235 * opacity * env));
            dstRect.set(meteorX - hr, meteorY - hr, meteorX + hr, meteorY + hr);
            canvas.drawBitmap(glowDotBmp, null, dstRect, spritePaint);
        }
    }

    private void drawPartlyCloudyScene(Canvas canvas, int w, int h, boolean night, float opacity, float intensity) {
        if (night) {
            washPaint.setShader(moonHaloShader);
            washPaint.setAlpha(Math.round(165 * opacity));
            canvas.drawRect(0f, 0f, w, h, washPaint);
            washPaint.setShader(null);

            int starCount = Math.min(16, Math.round(13 * intensity));
            for (int i = 0; i < starCount; i++) {
                float tw = 0.35f + 0.65f * (0.5f + 0.5f * (float) Math.sin(animTime * stSpeed[i] + stPhase[i]));
                fillPaint.setColor(Color.argb(Math.round(160 * opacity * tw), 225, 240, 255));
                canvas.drawCircle(stX[i], stY[i], stR[i] * 0.9f, fillPaint);
            }
            drawCloudsLayer(canvas, w, h, false, opacity * 0.68f, 0.72f);
        } else {
            washPaint.setShader(sunHaloShader);
            washPaint.setAlpha(Math.round(190 * opacity));
            canvas.drawRect(0f, 0f, w, h, washPaint);
            washPaint.setShader(null);
            drawCloudsLayer(canvas, w, h, false, opacity * 0.80f, 0.80f);
        }
    }

    private void drawCloudsLayer(Canvas canvas, int w, int h, boolean storm, float opacity, float density) {
        Bitmap bmp = storm ? stormCloudBmp : (lightBackground ? lightBgCloudBmp : lightCloudBmp);
        int count = Math.max(3, Math.min(CLOUD_COUNT, Math.round(CLOUD_COUNT * density)));
        for (int i = 0; i < count; i++) {
            float bob = (float) Math.sin(animTime * 0.55f + clPhase[i]) * dp(1.4f);
            float left = clX[i];
            float top = clY[i] + bob;
            dstRect.set(left, top, left + clW[i], top + clH[i]);
            spritePaint.setAlpha(Math.round(255 * clAlpha[i] * opacity));
            canvas.drawBitmap(bmp, null, dstRect, spritePaint);
        }
    }

    private void drawRainLayer(Canvas canvas, int w, int h, boolean heavy, float opacity, float intensity) {
        int activeCount = Math.min(MAX_RAIN, Math.round((heavy ? 44 : 34) * intensity));
        float slant = heavy ? 0.26f : 0.19f;

        int tailR = lightBackground ? 58 : 165, tailG = lightBackground ? 126 : 216, tailB = lightBackground ? 202 : 250;
        int tipR = lightBackground ? 30 : 224, tipG = lightBackground ? 98 : 244, tipB = lightBackground ? 182 : 255;

        for (int i = 0; i < activeCount; i++) {
            float d = rDepth[i];
            float len = rLen[i] * (heavy ? 1.15f : 1.0f);
            float dx = len * slant;

            // Dim upper tail + brighter leading droplet tip (realistic motion streak!)
            int tailA = Math.round((75 + d * 80) * opacity);
            int tipA = Math.round((125 + d * 115) * opacity);
            strokePaint.setStrokeWidth(dp(0.55f + d * 0.70f));

            float midX = rx[i] + dx * 0.55f;
            float midY = ry[i] + len * 0.55f;
            float endX = rx[i] + dx;
            float endY = ry[i] + len;

            strokePaint.setColor(Color.argb(tailA, tailR, tailG, tailB));
            canvas.drawLine(rx[i], ry[i], midX, midY, strokePaint);
            strokePaint.setColor(Color.argb(tipA, tipR, tipG, tipB));
            canvas.drawLine(midX, midY, endX, endY, strokePaint);
        }

        // Bottom-edge micro water splashes
        strokePaint.setStrokeWidth(dp(0.8f));
        for (int i = 0; i < MAX_SPLASHES; i++) {
            if (spAge[i] < 1f) {
                float p = spAge[i];
                float env = 1f - p;
                float rxRad = dp(1.5f + p * 5.2f);
                float ryRad = dp(0.7f + p * 1.4f);
                strokePaint.setColor(Color.argb(Math.round(135 * opacity * env), tipR, tipG, tipB));
                dstRect.set(spX[i] - rxRad, h - dp(1.5f) - ryRad, spX[i] + rxRad, h - dp(0.5f) + ryRad);
                canvas.drawOval(dstRect, strokePaint);
            }
        }
    }

    private void drawThunderScene(Canvas canvas, int w, int h, float opacity, float intensity) {
        drawCloudsLayer(canvas, w, h, true, opacity * 1.0f, 1.0f);

        // Ambient cloud illumination flash during lightning strike
        if (lightningIntensity > 0.01f) {
            int flashA = Math.round(92 * opacity * lightningIntensity);
            fillPaint.setColor(Color.argb(flashA, 212, 228, 255));
            canvas.drawRect(0f, 0f, w, h, fillPaint);

            // Outer electric-cyan glow of lightning bolt
            boltGlowPaint.setStrokeWidth(dp(4.2f));
            boltGlowPaint.setColor(Color.argb(Math.round(135 * opacity * lightningIntensity), 130, 195, 255));
            canvas.drawPath(boltPath, boltGlowPaint);
            boltGlowPaint.setStrokeWidth(dp(2.6f));
            canvas.drawPath(branchPath, boltGlowPaint);

            // Razor-bright white core
            boltCorePaint.setStrokeWidth(dp(1.45f));
            boltCorePaint.setColor(Color.argb(Math.round(245 * opacity * lightningIntensity), 255, 255, 255));
            canvas.drawPath(boltPath, boltCorePaint);
            boltCorePaint.setStrokeWidth(dp(0.95f));
            canvas.drawPath(branchPath, boltCorePaint);
        }

        drawRainLayer(canvas, w, h, true, opacity, intensity);
    }

    private void drawSnowLayer(Canvas canvas, int w, int h, float opacity, float intensity) {
        int activeCount = Math.min(MAX_SNOW, Math.round(30 * intensity));
        for (int i = 0; i < activeCount; i++) {
            float d = sDepth[i];
            float r = sr[i];
            if (lightBackground) {
                fillPaint.setColor(Color.argb(Math.round((130 + d * 95) * opacity), 102, 162, 222));
                canvas.drawCircle(sx[i], sy[i], r * 0.85f, fillPaint);
                fillPaint.setColor(Color.argb(Math.round((180 + d * 70) * opacity), 240, 248, 255));
                canvas.drawCircle(sx[i], sy[i], r * 0.45f, fillPaint);
            } else {
                // Soft winter bokeh glow + bright icy core
                float gr = r * 2.15f;
                spritePaint.setAlpha(Math.round((120 + d * 110) * opacity));
                dstRect.set(sx[i] - gr, sy[i] - gr, sx[i] + gr, sy[i] + gr);
                canvas.drawBitmap(glowDotBmp, null, dstRect, spritePaint);

                fillPaint.setColor(Color.argb(Math.round((150 + d * 100) * opacity), 245, 251, 255));
                canvas.drawCircle(sx[i], sy[i], r * 0.62f, fillPaint);
            }
        }
    }

    private void drawFogScene(Canvas canvas, int w, int h, float opacity, float intensity) {
        // 3 rolling translucent mist bands at staggered speeds
        washPaint.setShader(fogBandShader);
        for (int i = 0; i < 3; i++) {
            float shift = (animTime * dp(7f + i * 4.5f) * (i % 2 == 0 ? 1f : -0.75f)) % (w * 1.1f);
            float pulse = 0.72f + 0.28f * (float) Math.sin(animTime * 0.65f + i * 2.1f);
            float bandTop = h * (0.04f + i * 0.24f);
            float bandBot = Math.min(h, bandTop + h * 0.56f);

            canvas.save();
            canvas.translate(shift, 0f);
            washPaint.setAlpha(Math.round((115 - i * 18) * opacity * pulse * Math.min(1.3f, intensity)));
            canvas.drawRect(-w, bandTop, w * 2f, bandBot, washPaint);
            canvas.restore();
        }
        washPaint.setShader(null);
    }

    private float dp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }
}
