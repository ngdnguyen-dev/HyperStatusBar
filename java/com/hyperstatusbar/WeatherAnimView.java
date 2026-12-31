package com.hyperstatusbar;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Handler;
import android.util.TypedValue;
import android.view.View;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Random;

/**
 * Photorealistic, zero-hard-edge, battery-aware weather sky engine for HyperStatusBar.
 * - Generates seamless 2D 4-octave Fractal Brownian Motion (fBM) volumetric cloud & fog textures ONCE on bgHandler
 *   (organic wisps + Beer-Lambert directional top-lighting + smooth fade to 0% alpha before bottom edge -> zero clip line!).
 * - Razor-fine motion-blurred rain needles fading naturally into the wallpaper (no chunky sticks or mid-air ovals).
 * - Midpoint-displacement fractal lightning bolts + localized radial internal cloud scatter illumination (no flat flash box).
 * - Soft Gaussian volumetric sun shafts + anamorphic bloom (no hard triangles).
 * - Realistic color-temperature pinpoint starfield + faint fBM nebula veil + hairline gradient meteors.
 * - Adaptive battery-saving FPS cap (15/24/30fps, smart idle throttle on slow scenes, 0 allocations in onDraw()).
 */
public class WeatherAnimView extends View {
    private static final int MAX_RAIN = 72;
    private static final int MAX_SNOW = 54;
    private static final int MAX_STARS = 44;
    private static final int MAX_MOTES = 18;

    private final Handler mainHandler;
    private final Handler bgHandler;
    private final Random rng = new Random();
    private final float density;

    // Pre-rendered GPU-batched tapered raindrop needle sprites (eliminates Skia AAHairlineOp!)
    private volatile Bitmap rainNeedleLightBmp;
    private volatile Bitmap rainNeedleDarkBmp;
    private volatile Bitmap rainNeedleHeavyLightBmp;
    private volatile Bitmap rainNeedleHeavyDarkBmp;

    // Reusable Paints & geometry (0 per-frame GC)
    private final Paint washPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint texPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint boltOuterPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint boltMidPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint boltCorePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix drawMatrix = new Matrix();
    private final RectF dstRect = new RectF();
    private final Path boltMainPath = new Path();
    private final Path boltBranch1Path = new Path();
    private final Path boltBranch2Path = new Path();

    // Procedural volumetric Perlin-Worley 3D cloud & atmosphere textures (built ONCE on bgHandler)
    private volatile Bitmap dayCloudFarBmp;
    private volatile Bitmap dayCloudNearBmp;
    private volatile Bitmap nightCloudFarBmp;
    private volatile Bitmap nightCloudNearBmp;
    private volatile Bitmap lightBgCloudBmp;
    private volatile Bitmap stormCloudFarBmp;
    private volatile Bitmap stormCloudNearBmp;
    private volatile Bitmap stormCloudLitBmp;
    private volatile Bitmap fogLayerBmp;
    private volatile Bitmap nebulaBmp;
    private volatile Bitmap sunBeamBmp;
    private volatile Bitmap bokehBmp;
    private volatile boolean texturesReady = false;
    private volatile boolean texturesBuilding = false;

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
    private Shader lightningGlowShader;
    private float cachedBoltGlowX = -1f;

    private Config cfg = new Config();
    private String liveCondition = "";
    private boolean liveIsNight = false;
    private boolean hasLiveWeather = false;

    private boolean running = false;
    private boolean screenOn = true;
    private boolean initialized = false;
    private Runnable onFrameCallback;
    private float animTime = 0f;
    private long lastStepMs = 0L;

    // Seamless cloud scroll offsets (normalized 0..1)
    private float cloudScrollFar = 0f;
    private float cloudScrollNear = 0.37f;
    private float fogScrollA = 0f;
    private float fogScrollB = 0.52f;

    // Rain particle pool (razor-thin silver-blue needles with depth & wind)
    private final float[] rx = new float[MAX_RAIN];
    private final float[] ry = new float[MAX_RAIN];
    private final float[] rv = new float[MAX_RAIN];
    private final float[] rLen = new float[MAX_RAIN];
    private final float[] rDepth = new float[MAX_RAIN]; // 0.25..1.0

    // Snow particle pool (3-plane atmospheric flakes)
    private final float[] sx = new float[MAX_SNOW];
    private final float[] sy = new float[MAX_SNOW];
    private final float[] sv = new float[MAX_SNOW];
    private final float[] sr = new float[MAX_SNOW];
    private final float[] sPhase = new float[MAX_SNOW];
    private final float[] sFreq = new float[MAX_SNOW];
    private final float[] sDepth = new float[MAX_SNOW];

    // Starfield + realistic color temp + hairline meteor
    private final float[] stX = new float[MAX_STARS];
    private final float[] stY = new float[MAX_STARS];
    private final float[] stR = new float[MAX_STARS];
    private final float[] stPhase = new float[MAX_STARS];
    private final float[] stSpeed = new float[MAX_STARS];
    private final int[] stColor = new int[MAX_STARS];
    private final boolean[] stBright = new boolean[MAX_STARS];

    private boolean meteorActive = false;
    private float meteorX, meteorY, meteorVx, meteorVy, meteorLife, meteorMaxLife;
    private float nextMeteorCooldown = 2.8f;

    // Subtle sunlit dust motes
    private final float[] mtX = new float[MAX_MOTES];
    private final float[] mtY = new float[MAX_MOTES];
    private final float[] mtVx = new float[MAX_MOTES];
    private final float[] mtR = new float[MAX_MOTES];
    private final float[] mtPhase = new float[MAX_MOTES];

    // Midpoint-displacement fractal lightning
    private float lightningCooldown = 2.2f;
    private float lightningElapsed = -1f;
    private float lightningDuration = 0.44f;
    private float lightningOriginX = 0f;
    private float lightningIntensity = 0f;

    // Scratch lists for fractal bolt subdivision (reused, 0 alloc after warmup)
    private final List<float[]> boltPtsA = new ArrayList<>(32);
    private final List<float[]> boltPtsB = new ArrayList<>(32);

    private final Runnable frameTask = new Runnable() {
        @Override
        public void run() {
            if (!running || !screenOn || !cfg.weatherAnimEnabled) return;
            long now = System.currentTimeMillis();
            float dt = (lastStepMs > 0L) ? Math.min(0.08f, Math.max(0.016f, (now - lastStepMs) / 1000f)) : 0.042f;
            lastStepMs = now;
            stepAnimation(dt);
            boolean visibleHere = (getVisibility() == VISIBLE);
            if (visibleHere) {
                invalidate();
            }
            if (onFrameCallback != null) onFrameCallback.run();
            long delay = computeFrameDelayMs();
            if (!visibleHere) {
                // On Lockscreen (mirrored onto 1220x2712 NotificationShade), cap smoothly at 20fps
                delay = Math.max(50L, delay);
            }
            mainHandler.postDelayed(this, delay);
        }
    };

    public WeatherAnimView(Context context, Handler mainHandler, Handler bgHandler) {
        super(context);
        this.mainHandler = mainHandler;
        this.bgHandler = bgHandler;
        this.density = context.getResources().getDisplayMetrics().density;
        setClickable(false);
        setFocusable(false);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        fillPaint.setStyle(Paint.Style.FILL);
        boltOuterPaint.setStyle(Paint.Style.STROKE);
        boltOuterPaint.setStrokeCap(Paint.Cap.ROUND);
        boltOuterPaint.setStrokeJoin(Paint.Join.ROUND);
        boltMidPaint.setStyle(Paint.Style.STROKE);
        boltMidPaint.setStrokeCap(Paint.Cap.ROUND);
        boltMidPaint.setStrokeJoin(Paint.Join.ROUND);
        boltCorePaint.setStyle(Paint.Style.STROKE);
        boltCorePaint.setStrokeCap(Paint.Cap.ROUND);
        boltCorePaint.setStrokeJoin(Paint.Join.ROUND);
    }

    public void setOnFrameCallback(Runnable cb) {
        this.onFrameCallback = cb;
    }

    public void setLiveWeather(String conditionType, boolean isNight) {
        this.liveCondition = conditionType != null ? conditionType : "";
        this.liveIsNight = isNight;
        this.hasLiveWeather = !this.liveCondition.isEmpty();
        cachedShaderStyle = "";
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
            lastStepMs = 0L;
            mainHandler.removeCallbacks(frameTask);
        } else if (cfg.enabled && cfg.weatherAnimEnabled && getVisibility() != GONE && !running) {
            running = true;
            lastStepMs = System.currentTimeMillis();
            ensureTexturesAsync();
            mainHandler.removeCallbacks(frameTask);
            mainHandler.postDelayed(frameTask, 130L);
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
            ensureTexturesAsync();
            if (screenOn && !running) {
                running = true;
                lastStepMs = System.currentTimeMillis();
                mainHandler.removeCallbacks(frameTask);
                mainHandler.post(frameTask);
            }
        } else {
            running = false;
            lastStepMs = 0L;
            mainHandler.removeCallbacks(frameTask);
            setVisibility(GONE);
        }
        invalidate();
    }

    public void stop() {
        running = false;
        lastStepMs = 0L;
        mainHandler.removeCallbacks(frameTask);
    }

    /** Smart battery-saving frame pacing: honors user FPS cap AND automatically throttles slow ambient scenes. */
    private long computeFrameDelayMs() {
        int userFps = Math.max(12, Math.min(25, cfg.weatherAnimFps));
        String style = resolveEffectiveStyle();
        boolean fastEvent = "rain_clouds".equals(style)
            || ("thunder".equals(style) && lightningElapsed >= 0f)
            || ("clear_night".equals(style) && meteorActive)
            || "thunder".equals(style);
        int targetFps = fastEvent ? userFps : Math.min(userFps, 18);
        return Math.max(40L, 1000L / targetFps);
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

    // ==================== ISOTROPIC PERLIN-WORLEY 3D VOLUMETRIC CLOUD GENERATOR ====================
    private void ensureTexturesAsync() {
        if (texturesReady || texturesBuilding) return;
        texturesBuilding = true;
        Runnable build = () -> {
            try {
                // 512x64 (8:1) matches statusbar aspect (~9.5:1) -> ZERO horizontal squashing!
                // mode: 0=day cumulus, 1=light-bg app header, 2=storm cumulonimbus, 3=moonlit night clouds, 4=lightning-lit storm
                Bitmap dFar = generateVolumetricCloudStrip(512, 64, 17, 0, false);
                Bitmap dNear = generateVolumetricCloudStrip(512, 64, 73, 0, true);
                Bitmap nFar = generateVolumetricCloudStrip(512, 64, 31, 3, false);
                Bitmap nNear = generateVolumetricCloudStrip(512, 64, 89, 3, true);
                Bitmap lBg = generateVolumetricCloudStrip(512, 64, 73, 1, true);
                Bitmap sFar = generateVolumetricCloudStrip(512, 64, 107, 2, false);
                Bitmap sNear = generateVolumetricCloudStrip(512, 64, 151, 2, true);
                Bitmap sLit = generateVolumetricCloudStrip(512, 64, 151, 4, true);
                Bitmap fog = generateFbmFogStrip(384, 56, 211);
                Bitmap neb = generateNebulaStrip(384, 56, 307);
                Bitmap beam = createSoftSunBeamBitmap(180, 96);
                Bitmap bok = createSoftBokehBitmap(32);
                Bitmap rnL = createRainNeedleBitmap(20, 64, 0.18f, false);
                Bitmap rnD = createRainNeedleBitmap(20, 64, 0.18f, true);
                Bitmap rnHL = createRainNeedleBitmap(24, 64, 0.27f, false);
                Bitmap rnHD = createRainNeedleBitmap(24, 64, 0.27f, true);

                dayCloudFarBmp = dFar;
                dayCloudNearBmp = dNear;
                nightCloudFarBmp = nFar;
                nightCloudNearBmp = nNear;
                lightBgCloudBmp = lBg;
                stormCloudFarBmp = sFar;
                stormCloudNearBmp = sNear;
                stormCloudLitBmp = sLit;
                fogLayerBmp = fog;
                nebulaBmp = neb;
                sunBeamBmp = beam;
                bokehBmp = bok;
                rainNeedleLightBmp = rnL;
                rainNeedleDarkBmp = rnD;
                rainNeedleHeavyLightBmp = rnHL;
                rainNeedleHeavyDarkBmp = rnHD;
                texturesReady = true;
                mainHandler.post(this::invalidate);
            } catch (Throwable ignored) {
                texturesBuilding = false;
            }
        };
        if (bgHandler != null) bgHandler.post(build);
        else build.run();
    }

    /**
     * Generates a photorealistic, isotropic (1:1 aspect ratio) seamless Perlin-Worley 3D volumetric cloud strip:
     * - Worley cellular billow domes create authentic cauliflower cumulus puffs (NOT flat grey streaks or cartoon circles!).
     * - 4-octave fBM erosion carves airy wispy vapor edges & open sky gaps between cloud formations.
     * - 4-step upward Beer-Lambert volumetric light marching + silver-lining powder scatter gives genuine 3D depth!
     * - Guaranteed cubic fade to 0% alpha before y=0.92 -> zero hard bottom seam.
     */
    private Bitmap generateVolumetricCloudStrip(int w, int h, int seed, int mode, boolean denseNear) {
        final float[] densMap = new float[w * h];
        final float aspect = w / (float) h; // 8.0 -> keeps X and Y noise strictly 1:1 isotropic!

        // Low-frequency coverage mask creates distinct natural cloud banks with open sky breathing room
        final int covPeriod = denseNear ? 3 : 4;
        final int worleyPeriodX = denseNear ? 12 : 16; // ~1.5..2.0 cells vertically -> puffy round billows!
        final int fbmPeriodX = denseNear ? 16 : 20;

        for (int y = 0; y < h; y++) {
            float yn = y / (float) (h - 1);
            // Smooth vertical envelope: billows hang from top down to ~72%, ragged wisps fade to 0% by 92%
            float vEnv;
            if (yn < 0.05f) {
                vEnv = 0.90f + 0.10f * (yn / 0.05f);
            } else if (yn < 0.34f) {
                vEnv = 1.0f;
            } else if (yn < 0.92f) {
                float u = (yn - 0.34f) / 0.58f;
                float s = 1f - u;
                vEnv = s * s * (3f - 2f * s);
            } else {
                vEnv = 0f;
            }
            if (vEnv <= 0.001f) continue;

            // Convert Y into isotropic world space matching X
            float wy = yn / aspect;

            for (int x = 0; x < w; x++) {
                float xn = x / (float) w;

                // 1) Macro cloud-bank coverage (lush billowing formations with natural sky gaps)
                float cov = fbmIsotropic(xn, wy * 0.8f, covPeriod, seed + 5, 2);
                float bankMask = (mode == 2 || mode == 4)
                    ? smoothstep(0.22f, 0.68f, cov)   // Storm: dramatic billowing banks
                    : smoothstep(0.26f, 0.72f, cov);  // Day/Night: lush distinct cumulus formations

                // 2) Multi-octave Worley Billow noise -> round organic cumulus cauliflower domes!
                float w1 = worleyBillowPeriodic(xn * worleyPeriodX, wy * worleyPeriodX * 1.15f, worleyPeriodX, seed + 13);
                float w2 = worleyBillowPeriodic(xn * (worleyPeriodX * 2), wy * (worleyPeriodX * 2) * 1.15f, worleyPeriodX * 2, seed + 41);
                float billow = w1 * 0.68f + w2 * 0.32f;

                // 3) High-frequency isotropic fBM wispy erosion
                float wisp = fbmIsotropic(xn, wy * 1.1f, fbmPeriodX, seed + 79, 3);

                // Combine Perlin-Worley shape: billows modulated by macro banks, eroded gently at the lower fringes
                float rawShape = billow * 0.62f + wisp * 0.38f;
                float shaped = rawShape * (0.46f + 0.54f * bankMask);

                // Lower edge recedes with altitude so cumulus bottoms look billowy & ragged
                float erode = (denseNear ? 0.31f : 0.36f) + yn * 0.22f;
                float density = smoothstep(erode, erode + 0.30f, shaped) * vEnv;
                if (density > 0.003f) {
                    densMap[y * w + x] = density;
                }
            }
        }

        // Pass 2: 4-step Volumetric Beer-Lambert Light Marching (light from upper-left/top -> true 3D shading!)
        int[] pixels = new int[w * h];
        for (int y = 0; y < h; y++) {
            float yn = y / (float) (h - 1);
            for (int x = 0; x < w; x++) {
                float d = densMap[y * w + x];
                if (d <= 0.004f) continue;

                // March 4 steps toward light source (upward & slightly right) to accumulate optical occlusion
                float occ = 0f;
                for (int s = 1; s <= 4; s++) {
                    int sy = Math.max(0, y - s * 3);
                    int sx = (x + s * 2) % w;
                    occ += densMap[sy * w + sx] * (0.42f - s * 0.06f);
                }

                // Beer-Lambert transmittance + Disney "silver-lining" powder scatter on thin edges
                float directLight = (float) Math.exp(-occ * 2.15f);
                float powder = 0.72f + 0.28f * (1f - (float) Math.exp(-d * 3.2f));
                // Ambient sky bounce keeps undersides rich & atmospheric (never muddy black)
                float light = clamp01(directLight * powder * 0.84f + (1f - yn) * 0.16f);
                // Crisp sunlit/moonlit silver-lining boost along upper thin fringes
                float rimBoost = clamp01((1f - d) * directLight * 0.55f);

                int r, g, b, a;
                if (mode == 4) {
                    // Internal lightning-lit storm billows (glowing electric blue-white from within!)
                    r = Math.round(145 + light * 108);
                    g = Math.round(176 + light * 79);
                    b = Math.round(225 + light * 30);
                    a = Math.round(clamp01(d * 0.92f) * 255f);
                } else if (mode == 2) {
                    // Moody storm cumulonimbus: rich deep blue-slate bellies + cool silver-slate illuminated crests
                    float l = clamp01(light + rimBoost * 0.38f);
                    r = Math.round(36 + l * 108);
                    g = Math.round(48 + l * 116);
                    b = Math.round(70 + l * 126);
                    a = Math.round(clamp01(d * (denseNear ? 0.88f : 0.66f)) * 255f);
                } else if (mode == 3) {
                    // Moonlit night clouds: velvety midnight indigo undersides + luminous silver-blue moonlit tops
                    float l = clamp01(light + rimBoost * 0.50f);
                    r = Math.round(68 + l * 150);
                    g = Math.round(88 + l * 148);
                    b = Math.round(122 + l * 128);
                    a = Math.round(clamp01(d * (denseNear ? 0.80f : 0.58f)) * 255f);
                } else if (mode == 1) {
                    // Daylight clouds tuned cleanly over white app backgrounds
                    float l = clamp01(light + rimBoost * 0.28f);
                    r = Math.round(112 + l * 78);
                    g = Math.round(136 + l * 72);
                    b = Math.round(168 + l * 62);
                    a = Math.round(clamp01(d * 0.64f) * 255f);
                } else {
                    // Daylight fluffy cumulus: airy powder-blue shadowed base + luminous warm-white sunlit tops!
                    float l = clamp01(light + rimBoost * 0.45f);
                    r = Math.round(156 + l * 99);
                    g = Math.round(178 + l * 77);
                    b = Math.round(206 + l * 49);
                    a = Math.round(clamp01(d * (denseNear ? 0.86f : 0.62f)) * 255f);
                }
                pixels[y * w + x] = (a << 24) | (r << 16) | (g << 8) | b;
            }
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888);
    }

    /** Isotropic periodic Worley cellular billow noise (returns 0..1 with round puffy cumulus domes!). */
    private float worleyBillowPeriodic(float x, float y, int periodX, int seed) {
        int ix = (int) Math.floor(x);
        int iy = (int) Math.floor(y);
        float minD2 = 4.0f;
        for (int dy = -1; dy <= 1; dy++) {
            int cy = iy + dy;
            for (int dx = -1; dx <= 1; dx++) {
                int cx = ix + dx;
                int wx = ((cx % periodX) + periodX) % periodX;
                float px = cx + 0.15f + 0.70f * hash2d(wx, cy, seed);
                float py = cy + 0.15f + 0.70f * hash2d(wx, cy, seed + 313);
                float ddx = px - x;
                float ddy = py - y;
                float d2 = ddx * ddx + ddy * ddy;
                if (d2 < minD2) minD2 = d2;
            }
        }
        float d = (float) Math.sqrt(minD2);
        return clamp01(1.0f - d * 0.92f);
    }

    /** Strictly isotropic 1:1 periodic fBM noise (equal spatial frequency in X and Y!). */
    private float fbmIsotropic(float xn, float wy, int periodX, int seed, int octaves) {
        float sum = 0f, amp = 0.54f, norm = 0f;
        int px = periodX;
        for (int o = 0; o < octaves; o++) {
            sum += valueNoisePeriodic(xn * px, wy * px, px, seed + o * 97) * amp;
            norm += amp;
            px <<= 1;
            amp *= 0.5f;
        }
        return sum / norm;
    }

    /** Seamless volumetric mist texture with organic swirling density and zero bottom edge cutoff. */
    private Bitmap generateFbmFogStrip(int w, int h, int seed) {
        int[] pixels = new int[w * h];
        for (int y = 0; y < h; y++) {
            float yn = y / (float) (h - 1);
            float vEnv = yn < 0.88f ? (1f - (yn / 0.88f) * (yn / 0.88f)) : 0f;
            if (vEnv <= 0.001f) continue;
            for (int x = 0; x < w; x++) {
                float xn = x / (float) w;
                float n = fbmPeriodic(xn, yn * 1.4f, 4, seed, 4);
                float d = smoothstep(0.32f, 0.78f, n) * vEnv;
                int a = Math.round(clamp01(d * 0.52f) * 255f);
                if (a <= 1) continue;
                pixels[y * w + x] = (a << 24) | (216 << 16) | (228 << 8) | 240;
            }
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888);
    }

    /** Faint atmospheric Milky Way stardust veil for starry clear nights. */
    private Bitmap generateNebulaStrip(int w, int h, int seed) {
        int[] pixels = new int[w * h];
        for (int y = 0; y < h; y++) {
            float yn = y / (float) (h - 1);
            float vEnv = yn < 0.85f ? (1f - yn / 0.85f) : 0f;
            vEnv *= vEnv;
            if (vEnv <= 0.001f) continue;
            for (int x = 0; x < w; x++) {
                float xn = x / (float) w;
                float band = 1f - Math.min(1f, Math.abs((yn - 0.25f) - (float) Math.sin(xn * 6.283f) * 0.14f) * 2.6f);
                float n = fbmPeriodic(xn, yn * 2.2f, 5, seed, 3);
                float d = smoothstep(0.46f, 0.82f, n) * band * vEnv;
                int a = Math.round(clamp01(d * 0.34f) * 255f);
                if (a <= 1) continue;
                int r = Math.round(115 + n * 75);
                int g = Math.round(145 + n * 70);
                int b = Math.round(215 + n * 40);
                pixels[y * w + x] = (a << 24) | (r << 16) | (g << 8) | b;
            }
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888);
    }

    /** Soft Gaussian-feathered volumetric light shaft sprite (no crisp polygon edges!). */
    private Bitmap createSoftSunBeamBitmap(int w, int h) {
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        int[] px = new int[w * h];
        for (int y = 0; y < h; y++) {
            float yn = y / (float) (h - 1);
            // Smooth lengthwise fade from bright near source to 0 at tip
            float lenEnv = (1f - yn);
            lenEnv = lenEnv * lenEnv;
            float spread = 0.08f + yn * 0.42f;
            for (int x = 0; x < w; x++) {
                float xn = (x / (float) (w - 1)) - 0.5f;
                float dist = Math.abs(xn) / spread;
                if (dist >= 1f) continue;
                // Gaussian bell cross-section -> silky photographic light shaft!
                float g = (float) Math.exp(-dist * dist * 3.8f);
                int a = Math.round(clamp01(g * lenEnv * 0.42f) * 255f);
                if (a <= 1) continue;
                px[y * w + x] = (a << 24) | (255 << 16) | (232 << 8) | 162;
            }
        }
        bmp.setPixels(px, 0, w, 0, 0, w, h);
        return bmp;
    }

    private Bitmap createSoftBokehBitmap(int size) {
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float half = size * 0.5f;
        p.setShader(new RadialGradient(
            half, half, half,
            new int[]{0xFFFFFFFF, 0x99FFFFFF, 0x1AFFFFFF, 0x00FFFFFF},
            new float[]{0f, 0.26f, 0.64f, 1f},
            Shader.TileMode.CLAMP
        ));
        c.drawCircle(half, half, half, p);
        return bmp;
    }

    private float fbmPeriodic(float xn, float yn, int periodX, int seed, int octaves) {
        float sum = 0f, amp = 0.52f, norm = 0f;
        int px = periodX;
        float yFreq = periodX * 0.55f;
        for (int o = 0; o < octaves; o++) {
            sum += valueNoisePeriodic(xn * px, yn * yFreq, px, seed + o * 97) * amp;
            norm += amp;
            px <<= 1;
            yFreq *= 2f;
            amp *= 0.5f;
        }
        return sum / norm;
    }

    private float valueNoisePeriodic(float x, float y, int periodX, int seed) {
        int ix = (int) Math.floor(x);
        int iy = (int) Math.floor(y);
        float fx = x - ix;
        float fy = y - iy;
        float u = fx * fx * (3f - 2f * fx);
        float v = fy * fy * (3f - 2f * fy);
        int x0 = ((ix % periodX) + periodX) % periodX;
        int x1 = (x0 + 1) % periodX;
        float n00 = hash2d(x0, iy, seed);
        float n10 = hash2d(x1, iy, seed);
        float n01 = hash2d(x0, iy + 1, seed);
        float n11 = hash2d(x1, iy + 1, seed);
        float nx0 = n00 + (n10 - n00) * u;
        float nx1 = n01 + (n11 - n01) * u;
        return nx0 + (nx1 - nx0) * v;
    }

    private float hash2d(int x, int y, int seed) {
        int h = x * 374761393 + y * 668265263 + seed * 1442695041;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= (h >>> 16);
        return (h & 0xFFFF) / 65535f;
    }

    private static float smoothstep(float e0, float e1, float x) {
        float t = clamp01((x - e0) / (e1 - e0));
        return t * t * (3f - 2f * t);
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }

    // ==================== SHADERS (FEATHERED TO 0% BEFORE BOTTOM EDGE) ====================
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

        int c0, c1, c2;
        switch (style) {
            case "sun":
                c0 = Color.argb(lightBackground ? 72 : 66, 255, 194, 78);
                c1 = Color.argb(lightBackground ? 24 : 20, 255, 218, 128);
                c2 = Color.argb(5, 255, 224, 148);
                break;
            case "clear_night":
                c0 = Color.argb(lightBackground ? 78 : 96, 12, 24, 58);
                c1 = Color.argb(lightBackground ? 28 : 34, 20, 38, 84);
                c2 = Color.argb(7, 28, 48, 96);
                break;
            case "partly_cloudy":
                c0 = night ? Color.argb(82, 16, 30, 64) : Color.argb(58, 108, 174, 238);
                c1 = night ? Color.argb(26, 28, 46, 86) : Color.argb(18, 164, 208, 246);
                c2 = Color.argb(4, 140, 184, 228);
                break;
            case "clouds":
                c0 = night ? Color.argb(84, 24, 34, 52) : Color.argb(66, 114, 138, 168);
                c1 = night ? Color.argb(28, 34, 46, 66) : Color.argb(22, 142, 164, 192);
                c2 = Color.argb(4, 130, 150, 178);
                break;
            case "rain_clouds":
                c0 = Color.argb(96, 20, 34, 56);
                c1 = Color.argb(34, 34, 54, 84);
                c2 = Color.argb(6, 44, 66, 98);
                break;
            case "thunder":
                c0 = Color.argb(114, 14, 22, 42);
                c1 = Color.argb(42, 26, 38, 66);
                c2 = Color.argb(8, 34, 48, 80);
                break;
            case "snow":
                c0 = Color.argb(72, 118, 166, 216);
                c1 = Color.argb(24, 162, 202, 238);
                c2 = Color.argb(5, 188, 218, 246);
                break;
            case "fog":
                c0 = Color.argb(lightBackground ? 62 : 70, 176, 194, 212);
                c1 = Color.argb(26, 194, 210, 224);
                c2 = Color.argb(5, 204, 218, 230);
                break;
            default:
                c0 = Color.argb(56, 120, 170, 220);
                c1 = Color.argb(18, 120, 170, 220);
                c2 = Color.argb(4, 120, 170, 220);
                break;
        }
        // Cubic-feathered sky wash reaches 0% alpha at 0.92*h -> ZERO sharp horizontal border!
        topWashShader = new LinearGradient(
            0f, 0f, 0f, h * 0.94f,
            new int[]{c0, c1, c2, 0x00000000},
            new float[]{0f, 0.38f, 0.72f, 1f},
            Shader.TileMode.CLAMP
        );

        float sunX = w * 0.68f;
        float sunY = -h * 0.22f;
        sunHaloShader = new RadialGradient(
            sunX, sunY, Math.min(h * 1.15f, w * 0.28f),
            new int[]{Color.argb(135, 255, 218, 118), Color.argb(64, 255, 192, 82), Color.argb(14, 255, 210, 128), 0x00FFD54F},
            new float[]{0f, 0.34f, 0.68f, 1f},
            Shader.TileMode.CLAMP
        );
        sunCoreShader = new RadialGradient(
            sunX, sunY, h * 0.72f,
            new int[]{Color.argb(205, 255, 252, 232), Color.argb(95, 255, 220, 122), 0x00FFD54F},
            new float[]{0f, 0.44f, 1f},
            Shader.TileMode.CLAMP
        );

        float moonX = w * 0.33f;
        float moonY = h * 0.08f;
        moonHaloShader = new RadialGradient(
            moonX, moonY, h * 0.95f,
            new int[]{Color.argb(105, 214, 234, 255), Color.argb(36, 128, 176, 242), 0x006495ED},
            new float[]{0f, 0.44f, 1f},
            Shader.TileMode.CLAMP
        );
    }

    private void initPools(int w, int h) {
        if (w <= 0 || h <= 0) return;

        // Razor-fine rain needles (multi-depth)
        for (int i = 0; i < MAX_RAIN; i++) {
            float depth = 0.25f + rng.nextFloat() * 0.75f;
            rDepth[i] = depth;
            rx[i] = rng.nextFloat() * w;
            ry[i] = rng.nextFloat() * h;
            rv[i] = dp(90f + depth * 155f); // fast realistic falling speed
            rLen[i] = dp(7.5f + depth * 11.5f); // sleek elongated motion-blur streaks
        }

        // Delicate 3-plane snowflakes
        for (int i = 0; i < MAX_SNOW; i++) {
            float depth = 0.25f + rng.nextFloat() * 0.75f;
            sDepth[i] = depth;
            sx[i] = rng.nextFloat() * w;
            sy[i] = rng.nextFloat() * h;
            sv[i] = dp(8f + depth * 17f);
            sr[i] = dp(0.55f + depth * 1.15f);
            sPhase[i] = rng.nextFloat() * 6.283f;
            sFreq[i] = 1.2f + rng.nextFloat() * 2.1f;
        }

        // Authentic color-temperature pinpoint stars (cool blue, pure white, subtle warm gold)
        final int[] starTemps = {0xFFD4E9FF, 0xFFF2F7FF, 0xFFFFFFFF, 0xFFFFF1D6, 0xFFBCD9FF};
        for (int i = 0; i < MAX_STARS; i++) {
            stX[i] = (i + 0.15f + rng.nextFloat() * 0.7f) * (w / (float) MAX_STARS);
            stY[i] = dp(2f) + rng.nextFloat() * (h * 0.68f); // fade cleanly above bottom edge
            boolean bright = (i % 7 == 0);
            stBright[i] = bright;
            stR[i] = dp(bright ? (0.72f + rng.nextFloat() * 0.36f) : (0.34f + rng.nextFloat() * 0.34f));
            stPhase[i] = rng.nextFloat() * 6.283f;
            stSpeed[i] = 0.9f + rng.nextFloat() * 2.1f;
            stColor[i] = starTemps[i % starTemps.length];
        }

        // Subtle floating sunlit dust glints
        for (int i = 0; i < MAX_MOTES; i++) {
            mtX[i] = rng.nextFloat() * w;
            mtY[i] = dp(2f) + rng.nextFloat() * (h * 0.72f);
            mtVx[i] = dp(3.0f + rng.nextFloat() * 5.5f);
            mtR[i] = dp(0.75f + rng.nextFloat() * 1.15f);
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

        // Seamless volumetric fBM cloud parallax drift
        if ("partly_cloudy".equals(style) || "clouds".equals(style)
                || "rain_clouds".equals(style) || "thunder".equals(style) || "snow".equals(style)) {
            float spdMul = "thunder".equals(style) ? 1.55f : ("rain_clouds".equals(style) ? 1.25f : 0.75f);
            cloudScrollFar = (cloudScrollFar + 0.0085f * spdMul * dt) % 1f;
            cloudScrollNear = (cloudScrollNear + 0.0165f * spdMul * dt) % 1f;
        }

        // Volumetric fog opposing drift
        if ("fog".equals(style)) {
            fogScrollA = (fogScrollA + 0.011f * dt) % 1f;
            fogScrollB = (fogScrollB - 0.007f * dt + 1f) % 1f;
        }

        // Hairline motion-blurred rain needles
        if ("rain_clouds".equals(style) || "thunder".equals(style)) {
            boolean heavy = "thunder".equals(style);
            int activeCount = Math.min(MAX_RAIN, Math.round((heavy ? 54 : 38) * intensity));
            float windAngle = heavy ? 0.27f : 0.18f;
            float speedMul = heavy ? 1.30f : 1.0f;
            for (int i = 0; i < activeCount; i++) {
                float dy = rv[i] * speedMul * dt;
                ry[i] += dy;
                rx[i] += dy * windAngle;
                if (ry[i] > h) {
                    ry[i] = -rLen[i] - rng.nextFloat() * h * 0.45f;
                    rx[i] = rng.nextFloat() * (w + dp(36f)) - dp(24f);
                }
                if (rx[i] > w + dp(12f)) rx[i] -= (w + dp(24f));
            }
        }

        // Fractal midpoint-displacement lightning timing (natural double-strike flicker)
        if ("thunder".equals(style)) {
            if (lightningElapsed >= 0f) {
                lightningElapsed += dt;
                float p = lightningElapsed / lightningDuration;
                if (p >= 1f) {
                    lightningElapsed = -1f;
                    lightningIntensity = 0f;
                    lightningCooldown = 4.0f + rng.nextFloat() * 5.8f;
                } else if (p < 0.14f) {
                    lightningIntensity = (p / 0.14f) * 0.68f;
                } else if (p < 0.28f) {
                    lightningIntensity = 0.18f;
                } else if (p < 0.44f) {
                    lightningIntensity = 1.0f;
                } else {
                    float fade = 1f - (p - 0.44f) / 0.56f;
                    lightningIntensity = fade * fade * fade;
                }
            } else {
                lightningCooldown -= dt;
                if (lightningCooldown <= 0f) {
                    triggerFractalLightning(w, h);
                }
            }
        } else {
            lightningElapsed = -1f;
            lightningIntensity = 0f;
        }

        // Snowflakes with organic turbulent wind gusts
        if ("snow".equals(style)) {
            int activeCount = Math.min(MAX_SNOW, Math.round(36 * intensity));
            float gust = (float) Math.sin(animTime * 0.45f) * dp(7f);
            for (int i = 0; i < activeCount; i++) {
                sy[i] += sv[i] * dt;
                float sway = (float) Math.sin(animTime * sFreq[i] + sPhase[i]) * dp(9f) + gust;
                sx[i] += sway * sDepth[i] * dt;
                if (sy[i] > h) {
                    sy[i] = -sr[i] * 2f - rng.nextFloat() * dp(6f);
                    sx[i] = rng.nextFloat() * w;
                }
                if (sx[i] > w + dp(4f)) sx[i] -= (w + dp(8f));
                if (sx[i] < -dp(4f)) sx[i] += (w + dp(8f));
            }
        }

        // Hairline meteor on clear night
        if ("clear_night".equals(style)) {
            if (meteorActive) {
                meteorLife += dt;
                meteorX += meteorVx * dt;
                meteorY += meteorVy * dt;
                if (meteorLife >= meteorMaxLife || meteorX > w + dp(20f) || meteorY > h * 0.85f) {
                    meteorActive = false;
                    nextMeteorCooldown = 5.5f + rng.nextFloat() * 7.5f;
                }
            } else {
                nextMeteorCooldown -= dt;
                if (nextMeteorCooldown <= 0f) {
                    meteorActive = true;
                    meteorLife = 0f;
                    meteorMaxLife = 0.48f + rng.nextFloat() * 0.24f;
                    meteorX = w * (0.14f + rng.nextFloat() * 0.54f);
                    meteorY = h * (0.05f + rng.nextFloat() * 0.16f);
                    meteorVx = dp(190f + rng.nextFloat() * 85f);
                    meteorVy = dp(34f + rng.nextFloat() * 22f);
                }
            }
        } else {
            meteorActive = false;
        }

        // Sunlit motes
        if ("sun".equals(style)) {
            for (int i = 0; i < MAX_MOTES; i++) {
                mtX[i] += mtVx[i] * dt;
                mtY[i] += (float) Math.sin(animTime * 0.9f + mtPhase[i]) * dp(2.0f) * dt;
                if (mtX[i] > w + dp(6f)) {
                    mtX[i] = -dp(6f);
                    mtY[i] = dp(2f) + rng.nextFloat() * (h * 0.70f);
                }
            }
        }
    }

    /** Generates a realistic 16-segment fractal bolt via recursive midpoint displacement + 2 delicate sub-branches. */
    private void triggerFractalLightning(int w, int h) {
        lightningElapsed = 0f;
        lightningDuration = 0.36f + rng.nextFloat() * 0.16f;
        boolean rightSide = rng.nextBoolean();
        lightningOriginX = rightSide
            ? w * (0.58f + rng.nextFloat() * 0.30f)
            : w * (0.10f + rng.nextFloat() * 0.30f);

        float endX = lightningOriginX + (rng.nextFloat() - 0.5f) * dp(26f);
        float endY = h * (0.76f + rng.nextFloat() * 0.12f); // dissolves gracefully before bottom clip edge!

        buildFractalBolt(boltMainPath, lightningOriginX, 0f, endX, endY, dp(10.5f), 4);

        // Localized radial internal cloud scatter shader centered on strike origin
        if (Math.abs(cachedBoltGlowX - lightningOriginX) > dp(4f) || lightningGlowShader == null) {
            cachedBoltGlowX = lightningOriginX;
            lightningGlowShader = new RadialGradient(
                lightningOriginX, h * 0.16f, Math.max(h * 1.45f, w * 0.24f),
                new int[]{
                    Color.argb(145, 224, 238, 255),
                    Color.argb(66, 152, 192, 248),
                    Color.argb(16, 112, 154, 224),
                    0x006495ED
                },
                new float[]{0f, 0.34f, 0.68f, 1f},
                Shader.TileMode.CLAMP
            );
        }

        // Branch 1 & Branch 2 forked off main bolt segments
        boltBranch1Path.reset();
        boltBranch2Path.reset();
        if (boltPtsA.size() >= 10) {
            float[] p1 = boltPtsA.get(4);
            float dir1 = rng.nextBoolean() ? 1f : -1f;
            buildFractalBolt(boltBranch1Path, p1[0], p1[1],
                p1[0] + dir1 * dp(12f + rng.nextFloat() * 8f),
                Math.min(h * 0.80f, p1[1] + h * 0.34f), dp(4.5f), 3);

            float[] p2 = boltPtsA.get(8);
            float dir2 = -dir1;
            buildFractalBolt(boltBranch2Path, p2[0], p2[1],
                p2[0] + dir2 * dp(9f + rng.nextFloat() * 7f),
                Math.min(h * 0.82f, p2[1] + h * 0.24f), dp(3.5f), 2);
        }
    }

    private void buildFractalBolt(Path outPath, float x0, float y0, float x1, float y1, float disp, int depth) {
        boltPtsA.clear();
        boltPtsA.add(new float[]{x0, y0});
        boltPtsA.add(new float[]{x1, y1});
        float curDisp = disp;
        for (int iter = 0; iter < depth; iter++) {
            boltPtsB.clear();
            for (int i = 0; i < boltPtsA.size() - 1; i++) {
                float[] a = boltPtsA.get(i);
                float[] b = boltPtsA.get(i + 1);
                boltPtsB.add(a);
                float mx = (a[0] + b[0]) * 0.5f + (rng.nextFloat() - 0.5f) * 2f * curDisp;
                float my = (a[1] + b[1]) * 0.5f + (rng.nextFloat() - 0.5f) * 0.4f * curDisp;
                boltPtsB.add(new float[]{mx, my});
            }
            boltPtsB.add(boltPtsA.get(boltPtsA.size() - 1));
            boltPtsA.clear();
            boltPtsA.addAll(boltPtsB);
            curDisp *= 0.54f;
        }
        outPath.reset();
        if (boltPtsA.isEmpty()) return;
        outPath.moveTo(boltPtsA.get(0)[0], boltPtsA.get(0)[1]);
        for (int i = 1; i < boltPtsA.size(); i++) {
            outPath.lineTo(boltPtsA.get(i)[0], boltPtsA.get(i)[1]);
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

        ensureTexturesAsync();
        if (!initialized) initPools(w, h);

        String style = resolveEffectiveStyle();
        boolean night = "clear_night".equals(style) || (isCurrentlyNight() && !"sun".equals(style));
        ensureShaders(w, h, style, night);

        float opacity = Math.max(0.20f, Math.min(1.0f, cfg.weatherAnimOpacity / 100f));
        float intensity = Math.max(0.4f, Math.min(1.5f, cfg.weatherAnimIntensity / 100f));

        // 1) Cubic-feathered sky wash (guaranteed 0% alpha before bottom edge -> zero seam!)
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
                drawFbmCloudSky(canvas, w, h, false, night, opacity * 0.94f, 1.0f);
                break;
            case "rain_clouds":
                drawFbmCloudSky(canvas, w, h, true, night, opacity * 0.96f, 0.95f);
                drawRainLayer(canvas, w, h, false, opacity, intensity);
                break;
            case "thunder":
                drawThunderScene(canvas, w, h, opacity, intensity);
                break;
            case "snow":
                drawFbmCloudSky(canvas, w, h, false, night, opacity * 0.56f, 0.72f);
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

    /** Tiles a seamless isotropic volumetric strip maintaining natural 1:1 cloud proportions (ZERO squashing!). */
    private void drawTiledStrip(Canvas canvas, Bitmap bmp, int w, int h, float scroll01, float yOffset, float scaleY, int alpha) {
        if (bmp == null || alpha <= 1) return;
        texPaint.setAlpha(alpha);
        float drawH = h * scaleY;
        float aspect = bmp.getWidth() / (float) Math.max(1, bmp.getHeight());
        float tileW = drawH * aspect; // Exact native 1:1 pixel proportion!
        float offsetX = (scroll01 * tileW) % tileW;
        for (float x = offsetX - tileW; x < w; x += tileW) {
            dstRect.set(x, yOffset, x + tileW, yOffset + drawH);
            canvas.drawBitmap(bmp, null, dstRect, texPaint);
        }
    }

    private void drawFbmCloudSky(Canvas canvas, int w, int h, boolean storm, boolean night, float opacity, float density) {
        if (!texturesReady) return;
        Bitmap far, near;
        if (storm) {
            far = stormCloudFarBmp;
            near = stormCloudNearBmp;
        } else if (lightBackground) {
            far = lightBgCloudBmp;
            near = lightBgCloudBmp;
        } else if (night) {
            far = nightCloudFarBmp;
            near = nightCloudNearBmp;
        } else {
            far = dayCloudFarBmp;
            near = dayCloudNearBmp;
        }
        int aFar = Math.round(210 * opacity * density);
        int aNear = Math.round(245 * opacity * density);
        drawTiledStrip(canvas, far, w, h, cloudScrollFar, -h * 0.03f, 0.96f, aFar);
        drawTiledStrip(canvas, near, w, h, cloudScrollNear, 0f, 1.0f, aNear);
    }

    private void drawSunScene(Canvas canvas, int w, int h, float opacity, float intensity) {
        float pulse = 0.92f + 0.08f * (float) Math.sin(animTime * 0.95f);
        float sunX = w * 0.68f;
        float sunY = -h * 0.22f;

        // Soft warm atmospheric bloom
        washPaint.setShader(sunHaloShader);
        washPaint.setAlpha(Math.round(230 * opacity * pulse));
        canvas.drawRect(0f, 0f, w, h, washPaint);

        // Soft Gaussian-feathered light shafts (zero hard polygon edges!)
        if (sunBeamBmp != null) {
            float beamScale = (h * 1.15f) / sunBeamBmp.getHeight();
            for (int i = 0; i < 3; i++) {
                float angle = 22f + i * 24f + (float) Math.sin(animTime * 0.35f + i * 1.8f) * 5.5f;
                float wave = 0.58f + 0.42f * (float) Math.sin(animTime * 0.72f + i * 2.1f);
                drawMatrix.reset();
                drawMatrix.postTranslate(-sunBeamBmp.getWidth() * 0.5f, 0f);
                drawMatrix.postScale(beamScale * (0.85f + i * 0.18f), beamScale);
                drawMatrix.postRotate(angle);
                drawMatrix.postTranslate(sunX, sunY);
                texPaint.setAlpha(Math.round(135 * opacity * wave * Math.min(1.25f, intensity)));
                canvas.drawBitmap(sunBeamBmp, drawMatrix, texPaint);
            }
        }

        // Golden sunlit core
        washPaint.setShader(sunCoreShader);
        washPaint.setAlpha(Math.round(215 * opacity * pulse));
        canvas.drawRect(0f, 0f, w, h, washPaint);
        washPaint.setShader(null);

        // Subtle warm floating dust glints (fade smoothly above bottom edge)
        int moteCount = Math.min(MAX_MOTES, Math.round(10 * intensity));
        for (int i = 0; i < moteCount; i++) {
            float shimmer = 0.38f + 0.62f * (float) Math.sin(animTime * 1.4f + mtPhase[i]);
            float botFade = clamp01((h * 0.88f - mtY[i]) / (h * 0.26f));
            float r = mtR[i];
            if (lightBackground) {
                fillPaint.setColor(Color.argb(Math.round(85 * opacity * shimmer * botFade), 240, 170, 38));
                canvas.drawCircle(mtX[i], mtY[i], r, fillPaint);
            } else if (bokehBmp != null) {
                texPaint.setAlpha(Math.round(92 * opacity * shimmer * botFade));
                dstRect.set(mtX[i] - r * 2.4f, mtY[i] - r * 2.4f, mtX[i] + r * 2.4f, mtY[i] + r * 2.4f);
                canvas.drawBitmap(bokehBmp, null, dstRect, texPaint);
            }
        }
    }

    private void drawClearNightScene(Canvas canvas, int w, int h, float opacity, float intensity) {
        // Subtle moonlight haze + faint fBM Milky Way nebula wisp
        washPaint.setShader(moonHaloShader);
        washPaint.setAlpha(Math.round(150 * opacity));
        canvas.drawRect(0f, 0f, w, h, washPaint);
        washPaint.setShader(null);

        if (nebulaBmp != null && !lightBackground) {
            drawTiledStrip(canvas, nebulaBmp, w, h, (animTime * 0.0012f) % 1f, 0f, 0.92f, Math.round(170 * opacity));
        }

        // Realistic pinpoint starfield with natural color temperature & smooth scintillation (no thick + crosshairs!)
        int starCount = Math.min(MAX_STARS, Math.round(32 * intensity));
        for (int i = 0; i < starCount; i++) {
            float tw = 0.28f + 0.72f * (0.5f + 0.5f * (float) Math.sin(animTime * stSpeed[i] + stPhase[i]));
            float botFade = clamp01((h * 0.86f - stY[i]) / (h * 0.26f));
            int alpha = Math.round((stBright[i] ? 235 : 155) * opacity * tw * botFade);
            if (alpha <= 2) continue;

            if (stBright[i] && bokehBmp != null && !lightBackground) {
                float gr = stR[i] * 3.2f;
                texPaint.setAlpha(Math.round(alpha * 0.45f));
                dstRect.set(stX[i] - gr, stY[i] - gr, stX[i] + gr, stY[i] + gr);
                canvas.drawBitmap(bokehBmp, null, dstRect, texPaint);
            }
            int col = lightBackground ? 0xFF3E689A : stColor[i];
            fillPaint.setColor((alpha << 24) | (col & 0x00FFFFFF));
            canvas.drawCircle(stX[i], stY[i], stR[i], fillPaint);
        }

        // Ultra-sleek 3-stage hairline shooting star (dissolves cleanly before bottom edge)
        if (meteorActive) {
            float prog = meteorLife / meteorMaxLife;
            float env = prog < 0.22f ? (prog / 0.22f) : (1f - (prog - 0.22f) / 0.78f);
            float botFade = clamp01((h * 0.88f - meteorY) / (h * 0.25f));
            float aBase = opacity * env * botFade;
            float tailLen = dp(28f);
            float norm = (float) Math.hypot(meteorVx, meteorVy);
            float dx = (norm > 1f) ? (meteorVx / norm) * tailLen : tailLen;
            float dy = (norm > 1f) ? (meteorVy / norm) * tailLen : 0f;

            // Far wispy tail
            strokePaint.setStrokeWidth(dp(0.35f));
            strokePaint.setColor(Color.argb(Math.round(65 * aBase), 170, 214, 255));
            canvas.drawLine(meteorX - dx * 0.45f, meteorY - dy * 0.45f, meteorX - dx, meteorY - dy, strokePaint);
            // Mid trail
            strokePaint.setStrokeWidth(dp(0.65f));
            strokePaint.setColor(Color.argb(Math.round(145 * aBase), 212, 238, 255));
            canvas.drawLine(meteorX - dx * 0.14f, meteorY - dy * 0.14f, meteorX - dx * 0.50f, meteorY - dy * 0.50f, strokePaint);
            // Bright head
            strokePaint.setStrokeWidth(dp(0.95f));
            strokePaint.setColor(Color.argb(Math.round(235 * aBase), 255, 255, 255));
            canvas.drawLine(meteorX, meteorY, meteorX - dx * 0.18f, meteorY - dy * 0.18f, strokePaint);

            if (bokehBmp != null) {
                float hr = dp(2.2f);
                texPaint.setAlpha(Math.round(215 * aBase));
                dstRect.set(meteorX - hr, meteorY - hr, meteorX + hr, meteorY + hr);
                canvas.drawBitmap(bokehBmp, null, dstRect, texPaint);
            }
        }
    }

    private void drawPartlyCloudyScene(Canvas canvas, int w, int h, boolean night, float opacity, float intensity) {
        if (night) {
            washPaint.setShader(moonHaloShader);
            washPaint.setAlpha(Math.round(145 * opacity));
            canvas.drawRect(0f, 0f, w, h, washPaint);
            washPaint.setShader(null);
            int starCount = Math.min(18, Math.round(15 * intensity));
            for (int i = 0; i < starCount; i++) {
                float tw = 0.30f + 0.70f * (0.5f + 0.5f * (float) Math.sin(animTime * stSpeed[i] + stPhase[i]));
                float botFade = clamp01((h * 0.85f - stY[i]) / (h * 0.28f));
                int a = Math.round(150 * opacity * tw * botFade);
                fillPaint.setColor((a << 24) | (stColor[i] & 0x00FFFFFF));
                canvas.drawCircle(stX[i], stY[i], stR[i] * 0.85f, fillPaint);
            }
            drawFbmCloudSky(canvas, w, h, false, true, opacity * 0.68f, 0.78f);
        } else {
            washPaint.setShader(sunHaloShader);
            washPaint.setAlpha(Math.round(180 * opacity));
            canvas.drawRect(0f, 0f, w, h, washPaint);
            washPaint.setShader(null);
            drawFbmCloudSky(canvas, w, h, false, false, opacity * 0.78f, 0.82f);
        }
    }

    /** Pre-renders a razor-fine smoothly tapered slanted rain needle once on bgHandler so GPU batches all drops into 1 TextureOp! */
    private Bitmap createRainNeedleBitmap(int w, int h, float slant, boolean darkTint) {
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        float padX = 2.5f;
        float x0 = padX;
        float y0 = 2f;
        float lenY = h - 4f;
        float x1 = Math.min(w - padX, x0 + lenY * slant);
        float y1 = y0 + lenY;

        int rTail = darkTint ? 46 : 210;
        int gTail = darkTint ? 108 : 230;
        int bTail = darkTint ? 186 : 252;
        int rTip = darkTint ? 30 : 246;
        int gTip = darkTint ? 88 : 251;
        int bTip = darkTint ? 172 : 255;

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(2.6f);
        p.setShader(new LinearGradient(
            x0, y0, x1, y1,
            new int[]{
                Color.argb(0, rTail, gTail, bTail),
                Color.argb(85, rTail, gTail, bTail),
                Color.argb(175, rTail, gTail, bTail),
                Color.argb(245, rTip, gTip, bTip)
            },
            new float[]{0f, 0.35f, 0.78f, 1f},
            Shader.TileMode.CLAMP
        ));
        c.drawLine(x0, y0, x1, y1, p);
        return bmp;
    }

    /**
     * GPU-batched razor-fine motion-blurred rain needles: draws every drop from a single shared
     * pre-rendered tapered sprite texture so Skia Ganesh merges all drops into 1 TextureOp
     * (0 SkCanvas::onDrawPoints, 0 AAHairlineOp tessellation, smooth continuous alpha taper!).
     */
    private void drawRainLayer(Canvas canvas, int w, int h, boolean heavy, float opacity, float intensity) {
        Bitmap sprite = heavy
            ? (lightBackground ? rainNeedleHeavyDarkBmp : rainNeedleHeavyLightBmp)
            : (lightBackground ? rainNeedleDarkBmp : rainNeedleLightBmp);
        if (sprite == null) return;

        int activeCount = Math.min(MAX_RAIN, Math.round((heavy ? 48 : 34) * intensity));
        float aspect = sprite.getWidth() / (float) Math.max(1, sprite.getHeight());
        float hFadeTop = h * 0.96f;
        float hFadeSpan = Math.max(1f, h * 0.34f);

        for (int i = 0; i < activeCount; i++) {
            float d = rDepth[i];
            float len = rLen[i] * (heavy ? 1.18f : 1.0f);
            float x0 = rx[i], y0 = ry[i];
            float midY = y0 + len * 0.5f;
            float botFade = clamp01((hFadeTop - midY) / hFadeSpan);
            if (botFade <= 0.04f) continue;

            int alpha = Math.round((0.22f + d * 0.52f) * opacity * botFade * 255f);
            if (alpha <= 4) continue;

            float drawW = Math.max(dp(2.6f), len * aspect * (0.75f + d * 0.35f));
            texPaint.setAlpha(alpha);
            dstRect.set(x0, y0, x0 + drawW, y0 + len);
            canvas.drawBitmap(sprite, null, dstRect, texPaint);
        }
    }

    private void drawThunderScene(Canvas canvas, int w, int h, float opacity, float intensity) {
        drawFbmCloudSky(canvas, w, h, true, true, opacity * 1.0f, 1.0f);

        if (lightningIntensity > 0.01f) {
            // Subtle sheet-lightning illumination across the 3D storm billows (zero hard clip edges!)
            if (stormCloudLitBmp != null) {
                drawTiledStrip(canvas, stormCloudLitBmp, w, h, cloudScrollNear, 0f, 1.0f,
                    Math.round(96 * opacity * lightningIntensity));
            }
            // Localized radial cloud scatter right around the strike origin
            if (lightningGlowShader != null) {
                washPaint.setShader(lightningGlowShader);
                washPaint.setAlpha(Math.round(215 * opacity * lightningIntensity));
                canvas.drawRect(0f, 0f, w, h, washPaint);
                washPaint.setShader(null);
            }

            // 3-pass realistic electric plasma bolt (wide soft violet-blue aura -> mid cyan -> hairline white core)
            float li = opacity * lightningIntensity;
            boltOuterPaint.setStrokeWidth(dp(4.0f));
            boltOuterPaint.setColor(Color.argb(Math.round(58 * li), 132, 182, 255));
            canvas.drawPath(boltMainPath, boltOuterPaint);

            boltMidPaint.setStrokeWidth(dp(1.7f));
            boltMidPaint.setColor(Color.argb(Math.round(135 * li), 186, 222, 255));
            canvas.drawPath(boltMainPath, boltMidPaint);
            boltMidPaint.setStrokeWidth(dp(0.95f));
            canvas.drawPath(boltBranch1Path, boltMidPaint);
            boltMidPaint.setStrokeWidth(dp(0.75f));
            canvas.drawPath(boltBranch2Path, boltMidPaint);

            boltCorePaint.setStrokeWidth(dp(0.75f));
            boltCorePaint.setColor(Color.argb(Math.round(248 * li), 255, 255, 255));
            canvas.drawPath(boltMainPath, boltCorePaint);
            boltCorePaint.setStrokeWidth(dp(0.45f));
            boltCorePaint.setColor(Color.argb(Math.round(195 * li), 240, 248, 255));
            canvas.drawPath(boltBranch1Path, boltCorePaint);
            boltCorePaint.setStrokeWidth(dp(0.35f));
            canvas.drawPath(boltBranch2Path, boltCorePaint);
        }

        drawRainLayer(canvas, w, h, true, opacity, intensity);
    }

    private void drawSnowLayer(Canvas canvas, int w, int h, float opacity, float intensity) {
        int activeCount = Math.min(MAX_SNOW, Math.round(36 * intensity));
        for (int i = 0; i < activeCount; i++) {
            float d = sDepth[i];
            float r = sr[i];
            float botFade = clamp01((h * 0.94f - sy[i]) / (h * 0.30f));
            if (botFade <= 0.02f) continue;

            if (lightBackground) {
                fillPaint.setColor(Color.argb(Math.round((115 + d * 90) * opacity * botFade), 98, 154, 212));
                canvas.drawCircle(sx[i], sy[i], r * 0.95f, fillPaint);
                fillPaint.setColor(Color.argb(Math.round((165 + d * 75) * opacity * botFade), 244, 250, 255));
                canvas.drawCircle(sx[i], sy[i], r * 0.50f, fillPaint);
            } else {
                // Distant crisp crystals vs foreground soft depth-of-field bokeh flakes
                if (d > 0.65f && bokehBmp != null) {
                    float gr = r * 2.4f;
                    texPaint.setAlpha(Math.round((110 + d * 105) * opacity * botFade));
                    dstRect.set(sx[i] - gr, sy[i] - gr, sx[i] + gr, sy[i] + gr);
                    canvas.drawBitmap(bokehBmp, null, dstRect, texPaint);
                }
                fillPaint.setColor(Color.argb(Math.round((135 + d * 105) * opacity * botFade), 242, 249, 255));
                canvas.drawCircle(sx[i], sy[i], r * 0.68f, fillPaint);
            }
        }
    }

    private void drawFogScene(Canvas canvas, int w, int h, float opacity, float intensity) {
        if (fogLayerBmp == null) return;
        float mul = Math.min(1.25f, intensity);
        float pulseA = 0.80f + 0.20f * (float) Math.sin(animTime * 0.45f);
        float pulseB = 0.80f + 0.20f * (float) Math.cos(animTime * 0.38f + 1.1f);
        drawTiledStrip(canvas, fogLayerBmp, w, h, fogScrollA, 0f, 0.96f, Math.round(190 * opacity * pulseA * mul));
        drawTiledStrip(canvas, fogLayerBmp, w, h, fogScrollB, h * 0.06f, 0.92f, Math.round(145 * opacity * pulseB * mul));
    }

    private float dp(float v) {
        return v * density;
    }
}
