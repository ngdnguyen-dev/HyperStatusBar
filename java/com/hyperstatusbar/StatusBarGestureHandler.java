package com.hyperstatusbar;

import android.content.Context;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.hardware.display.DisplayManager;
import android.media.AudioManager;
import android.os.Handler;
import android.os.PowerManager;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.Log;
import android.view.Display;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import java.lang.reflect.Method;

/**
 * Non-invasive Status Bar Gesture handler (Customiuizer-style):
 * - Horizontal slide on status bar -> smooth perceptual Display Brightness or Media Volume control
 *   (strictly ignores vertical pulls so Notification Shade & Control Center remain 100% untouched!).
 * - Double-tap -> instant Screen Lock, Flashlight toggle, or Quick Settings expand.
 * - Long-press -> Screen Lock, Flashlight toggle, or Quick Settings expand with crisp haptic feedback.
 */
public class StatusBarGestureHandler implements View.OnTouchListener {
    private static final String TAG = "HyperStatusBar";

    private final Context ctx;
    private final Handler mainHandler;
    private Config cfg = new Config();

    private final int touchSlop;
    private float downX, downY;
    private boolean isHorizontalSlide = false;
    private boolean longPressFired = false;
    private long lastTapUpMs = 0L;
    private float lastTapUpX = 0f, lastTapUpY = 0f;

    private float startPerceptualVal = 0.5f;
    private int startVolume = 0;
    private int maxVolume = 15;
    private int lastAppliedVolume = -1;

    private DisplayManager displayManager;
    private Method getBrightnessMethod;
    private Method setBrightnessMethod;
    private boolean dmReflectDone = false;

    private CameraManager cameraManager;
    private String backFlashCamId = null;
    private boolean torchActive = false;
    private boolean torchCallbackReg = false;

    private View attachedView;

    private final Runnable longPressTask = new Runnable() {
        @Override
        public void run() {
            if (!isHorizontalSlide && hasLongPress()) {
                longPressFired = true;
                if (attachedView != null) {
                    attachedView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                }
                executeAction(cfg.gestureLongPress);
            }
        }
    };

    public StatusBarGestureHandler(Context ctx, Handler mainHandler) {
        this.ctx = ctx;
        this.mainHandler = mainHandler;
        this.touchSlop = Math.max(18, ViewConfiguration.get(ctx).getScaledTouchSlop());
        initTorchTracking();
    }

    public void applyConfig(Config c) {
        this.cfg = c;
    }

    public boolean isAnyGestureEnabled() {
        return cfg != null && cfg.enabled && (hasSlide() || hasDoubleTap() || hasLongPress());
    }

    private boolean hasSlide() {
        return cfg.gestureSlideAction != null && !"none".equals(cfg.gestureSlideAction);
    }

    private boolean hasDoubleTap() {
        return cfg.gestureDoubleTap != null && !"none".equals(cfg.gestureDoubleTap);
    }

    private boolean hasLongPress() {
        return cfg.gestureLongPress != null && !"none".equals(cfg.gestureLongPress);
    }

    @Override
    public boolean onTouch(View v, MotionEvent ev) {
        if (!isAnyGestureEnabled()) return false;
        attachedView = v;

        int action = ev.getActionMasked();
        float x = ev.getRawX();
        float y = ev.getRawY();

        switch (action) {
            case MotionEvent.ACTION_DOWN:
                downX = x;
                downY = y;
                isHorizontalSlide = false;
                longPressFired = false;
                mainHandler.removeCallbacks(longPressTask);
                if (hasLongPress()) {
                    mainHandler.postDelayed(longPressTask, 520L);
                }
                if (hasSlide()) {
                    captureSlideStartState();
                }
                return false; // NEVER block normal pull-down!

            case MotionEvent.ACTION_MOVE: {
                float dx = x - downX;
                float dy = y - downY;
                if (!isHorizontalSlide) {
                    if (Math.abs(dy) > touchSlop) {
                        // User is pulling down Notification Shade / Control Center -> immediately step aside!
                        mainHandler.removeCallbacks(longPressTask);
                        return false;
                    }
                    if (Math.abs(dx) > touchSlop * 1.15f) {
                        mainHandler.removeCallbacks(longPressTask);
                        if (hasSlide() && Math.abs(dx) > Math.abs(dy) * 1.45f) {
                            isHorizontalSlide = true;
                            if (v.getParent() != null) {
                                v.getParent().requestDisallowInterceptTouchEvent(true);
                            }
                            applySlideDelta(dx, v.getWidth());
                            return true;
                        }
                    }
                } else {
                    applySlideDelta(dx, v.getWidth());
                    return true;
                }
                return false;
            }

            case MotionEvent.ACTION_UP:
                mainHandler.removeCallbacks(longPressTask);
                if (isHorizontalSlide) {
                    isHorizontalSlide = false;
                    return true;
                }
                if (longPressFired) {
                    longPressFired = false;
                    return true;
                }
                if (hasDoubleTap() && Math.hypot(x - downX, y - downY) <= touchSlop * 1.5f) {
                    long now = SystemClock.uptimeMillis();
                    if (now - lastTapUpMs <= 320L && Math.hypot(x - lastTapUpX, y - lastTapUpY) <= touchSlop * 3.5f) {
                        lastTapUpMs = 0L;
                        v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                        executeAction(cfg.gestureDoubleTap);
                        return true;
                    } else {
                        lastTapUpMs = now;
                        lastTapUpX = x;
                        lastTapUpY = y;
                    }
                }
                return false;

            case MotionEvent.ACTION_CANCEL:
                mainHandler.removeCallbacks(longPressTask);
                isHorizontalSlide = false;
                longPressFired = false;
                return false;
        }
        return false;
    }

    private void ensureDisplayBrightnessReflect() {
        if (dmReflectDone) return;
        dmReflectDone = true;
        try {
            displayManager = (DisplayManager) ctx.getSystemService(Context.DISPLAY_SERVICE);
            if (displayManager != null) {
                getBrightnessMethod = displayManager.getClass().getMethod("getBrightness", int.class);
                setBrightnessMethod = displayManager.getClass().getMethod("setBrightness", int.class, float.class);
            }
        } catch (Throwable ignored) {
        }
    }

    private void captureSlideStartState() {
        if ("brightness".equals(cfg.gestureSlideAction)) {
            ensureDisplayBrightnessReflect();
            float lin = 0.25f;
            boolean ok = false;
            if (displayManager != null && getBrightnessMethod != null) {
                try {
                    Object res = getBrightnessMethod.invoke(displayManager, Display.DEFAULT_DISPLAY);
                    if (res instanceof Float) {
                        float f = (Float) res;
                        if (!Float.isNaN(f) && f >= 0f) {
                            lin = Math.max(0.002f, Math.min(1f, f));
                            ok = true;
                        }
                    }
                } catch (Throwable ignored) {
                }
            }
            if (!ok) {
                try {
                    int b = Settings.System.getInt(ctx.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, 100);
                    lin = Math.max(0.004f, Math.min(1f, b / 255f));
                } catch (Throwable ignored) {
                }
            }
            // Convert linear backlight to perceptual slider [0..1] (gamma ~ 2.2)
            startPerceptualVal = (float) Math.pow(lin, 1.0 / 2.2);
        } else if ("volume".equals(cfg.gestureSlideAction)) {
            try {
                AudioManager am = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
                if (am != null) {
                    maxVolume = Math.max(1, am.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
                    startVolume = am.getStreamVolume(AudioManager.STREAM_MUSIC);
                    lastAppliedVolume = startVolume;
                }
            } catch (Throwable ignored) {
            }
        }
    }

    private void applySlideDelta(float dx, int barWidth) {
        float span = Math.max(280f, barWidth * 0.78f);
        float fracDelta = dx / span;

        if ("brightness".equals(cfg.gestureSlideAction)) {
            float p = Math.max(0.02f, Math.min(1.0f, startPerceptualVal + fracDelta));
            float linear = (float) Math.max(0.002, Math.min(1.0, Math.pow(p, 2.2)));
            ensureDisplayBrightnessReflect();
            boolean done = false;
            if (displayManager != null && setBrightnessMethod != null) {
                try {
                    setBrightnessMethod.invoke(displayManager, Display.DEFAULT_DISPLAY, linear);
                    done = true;
                } catch (Throwable ignored) {
                }
            }
            if (!done) {
                try {
                    Settings.System.putInt(ctx.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE,
                        Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
                    Settings.System.putInt(ctx.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS,
                        Math.max(2, Math.min(255, Math.round(linear * 255f))));
                } catch (Throwable ignored) {
                }
            }
        } else if ("volume".equals(cfg.gestureSlideAction)) {
            try {
                AudioManager am = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
                if (am != null) {
                    int target = Math.max(0, Math.min(maxVolume, Math.round(startVolume + fracDelta * maxVolume)));
                    if (target != lastAppliedVolume) {
                        lastAppliedVolume = target;
                        am.setStreamVolume(AudioManager.STREAM_MUSIC, target, AudioManager.FLAG_SHOW_UI);
                    }
                }
            } catch (Throwable ignored) {
            }
        }
    }

    private void initTorchTracking() {
        try {
            cameraManager = (CameraManager) ctx.getSystemService(Context.CAMERA_SERVICE);
            if (cameraManager == null) return;
            for (String id : cameraManager.getCameraIdList()) {
                CameraCharacteristics cc = cameraManager.getCameraCharacteristics(id);
                Boolean hasFlash = cc.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                Integer facing = cc.get(CameraCharacteristics.LENS_FACING);
                if (Boolean.TRUE.equals(hasFlash) && facing != null && facing == CameraCharacteristics.LENS_FACING_BACK) {
                    backFlashCamId = id;
                    break;
                }
            }
            if (backFlashCamId != null && !torchCallbackReg) {
                torchCallbackReg = true;
                cameraManager.registerTorchCallback(new CameraManager.TorchCallback() {
                    @Override
                    public void onTorchModeChanged(String cameraId, boolean enabled) {
                        if (backFlashCamId.equals(cameraId)) {
                            torchActive = enabled;
                        }
                    }
                }, mainHandler);
            }
        } catch (Throwable ignored) {
        }
    }

    private void executeAction(String action) {
        if (action == null || "none".equals(action)) return;
        try {
            switch (action) {
                case "lock": {
                    PowerManager pm = (PowerManager) ctx.getSystemService(Context.POWER_SERVICE);
                    if (pm != null) {
                        Method goToSleep = pm.getClass().getMethod("goToSleep", long.class);
                        goToSleep.invoke(pm, SystemClock.uptimeMillis());
                    }
                    break;
                }
                case "flashlight": {
                    if (cameraManager == null || backFlashCamId == null) initTorchTracking();
                    if (cameraManager != null && backFlashCamId != null) {
                        cameraManager.setTorchMode(backFlashCamId, !torchActive);
                    }
                    break;
                }
                case "expand_qs": {
                    Object sbm = ctx.getSystemService("statusbar");
                    if (sbm != null) {
                        try {
                            Method m = sbm.getClass().getMethod("expandSettingsPanel");
                            m.invoke(sbm);
                        } catch (Throwable ignored) {
                            Method m2 = sbm.getClass().getMethod("expandNotificationsPanel");
                            m2.invoke(sbm);
                        }
                    }
                    break;
                }
            }
        } catch (Throwable t) {
            Log.w(TAG, "Gesture action (" + action + ") failed: " + t.getMessage());
        }
    }
}
