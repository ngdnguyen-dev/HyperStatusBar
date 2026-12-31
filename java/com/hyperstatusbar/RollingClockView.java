package com.hyperstatusbar;

import android.content.Context;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Per-digit animated clock view: only characters that actually change roll/fade/scale
 * smoothly inside individually clipped tabular-width digit slots, with seamless whole-clock
 * 2-color Gradient rendered via per-slot aligned LinearGradient shaders (ZERO saveLayer FBO
 * switches, ZERO offscreen Bitmap allocations!) and a single shared 30fps animation driver
 * instead of 120Hz ViewPropertyAnimators (4x fewer StatusBar/Compose redraws on 120Hz screens).
 */
public class RollingClockView extends LinearLayout {
    private static final DecelerateInterpolator DECEL = new DecelerateInterpolator(1.6f);
    private static final OvershootInterpolator OVERSHOOT = new OvershootInterpolator(1.4f);
    private static final long ANIM_STEP_MS = 32L; // Crisp ~31fps digit roll (4x less CPU/GPU than 120Hz VPA!)

    private final Handler animHandler = new Handler(Looper.getMainLooper());
    private final float density;

    private String currentText = "";
    private float textSizeDp = 13f;
    private int textColor = 0xFFFFFFFF;
    private boolean gradientEnabled = false;
    private int gradientColor2 = 0xFF64FFDA;
    private String gradientAngle = "horiz"; // horiz, diag, vert, aurora
    private String lastGradientSig = "";
    private Typeface typeface = Typeface.DEFAULT_BOLD;
    private String animStyle = "move_down"; // move_down, move_up, fade, scale, none
    private float shadowRadius = 0f;
    private float shadowDy = 0f;
    private int shadowColor = 0;
    private Runnable onFrameCallback;
    private boolean animTickScheduled = false;

    private final Runnable animTickRunnable = new Runnable() {
        @Override
        public void run() {
            animTickScheduled = false;
            long now = SystemClock.uptimeMillis();
            boolean anyActive = false;
            for (int i = 0; i < getChildCount(); i++) {
                View child = getChildAt(i);
                if (child instanceof DigitSlot) {
                    if (((DigitSlot) child).stepAnimation(now)) {
                        anyActive = true;
                    }
                }
            }
            if (onFrameCallback != null) {
                onFrameCallback.run();
            }
            if (anyActive) {
                animTickScheduled = true;
                animHandler.postDelayed(this, ANIM_STEP_MS);
            }
        }
    };

    public RollingClockView(Context context) {
        super(context);
        this.density = context.getResources().getDisplayMetrics().density;
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setClipChildren(true);
        setClipToPadding(false);
    }

    public void setOnFrameCallback(Runnable cb) {
        this.onFrameCallback = cb;
    }

    private void ensureAnimTickRunning() {
        if (!animTickScheduled) {
            animTickScheduled = true;
            animHandler.postDelayed(animTickRunnable, ANIM_STEP_MS);
        }
    }

    public void cancelRunningAnimations() {
        animHandler.removeCallbacks(animTickRunnable);
        animTickScheduled = false;
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            if (child instanceof DigitSlot) {
                ((DigitSlot) child).cancelAnim();
            }
        }
    }

    public void setStyle(float sizeDp, Typeface tf, int color, String anim) {
        boolean changedSizeOrFont = (Math.abs(this.textSizeDp - sizeDp) > 0.05f) || (this.typeface != tf);
        boolean changedAnim = anim != null && !anim.equals(this.animStyle);
        this.textSizeDp = sizeDp;
        this.typeface = tf != null ? tf : Typeface.DEFAULT_BOLD;
        this.textColor = color;
        this.animStyle = anim != null ? anim : "none";

        if (changedSizeOrFont) {
            rebuildSlots(currentText, false);
        } else {
            applyColorToChildren();
            if (changedAnim && !"none".equals(this.animStyle) && !currentText.isEmpty()) {
                playDemoRoll();
            }
        }
    }

    public void setTextColorCompat(int color) {
        if (this.textColor == color && !this.gradientEnabled) return;
        this.textColor = color;
        this.lastGradientSig = "";
        applyColorToChildren();
    }

    public void setGradientStyle(boolean enabled, int color1, int color2, String angle) {
        String normAngle = (angle != null && !angle.isEmpty()) ? angle : "horiz";
        boolean changed = (this.gradientEnabled != enabled)
            || (this.textColor != color1)
            || (this.gradientColor2 != color2)
            || !normAngle.equals(this.gradientAngle);
        this.gradientEnabled = enabled;
        this.textColor = color1;
        this.gradientColor2 = color2;
        this.gradientAngle = normAngle;
        if (changed) {
            this.lastGradientSig = "";
            applyColorToChildren();
            syncSlotGradientShaders(true);
            invalidate();
        }
    }

    public void setShadowCompat(float radius, float dy, int color) {
        if (Math.abs(this.shadowRadius - radius) < 0.05f && Math.abs(this.shadowDy - dy) < 0.05f && this.shadowColor == color) {
            return;
        }
        this.shadowRadius = radius;
        this.shadowDy = dy;
        this.shadowColor = color;
        applyShadowToChildren();
        invalidate();
    }

    private void applyShadowToChildren() {
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            if (child instanceof DigitSlot) {
                ((DigitSlot) child).setShadow(shadowRadius, shadowDy, shadowColor);
            }
        }
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        if (gradientEnabled) {
            syncSlotGradientShaders(changed);
        }
    }

    private void syncSlotGradientShaders(boolean force) {
        int w = getWidth();
        int h = getHeight();
        if (!gradientEnabled) {
            if (!lastGradientSig.isEmpty()) {
                lastGradientSig = "";
                for (int i = 0; i < getChildCount(); i++) {
                    View child = getChildAt(i);
                    if (child instanceof DigitSlot) {
                        ((DigitSlot) child).clearGradientShader();
                    }
                }
            }
            return;
        }
        if (w <= 0 || h <= 0) return;

        String sig = w + "x" + h + "|" + textColor + "|" + gradientColor2 + "|" + gradientAngle + "|" + getChildCount();
        if (!force && sig.equals(lastGradientSig)) return;
        lastGradientSig = sig;

        float x0 = 0f, y0 = 0f, x1 = w, y1 = 0f;
        int[] cols;
        float[] pos = null;
        if ("diag".equals(gradientAngle)) {
            x0 = w * 0.06f;
            y0 = h * 0.08f;
            x1 = w * 0.94f;
            y1 = h * 0.92f;
            cols = new int[] { textColor, gradientColor2 };
        } else if ("vert".equals(gradientAngle)) {
            x0 = 0f;
            y0 = h * 0.14f;
            x1 = 0f;
            y1 = h * 0.86f;
            cols = new int[] { textColor, gradientColor2 };
        } else if ("aurora".equals(gradientAngle)) {
            x0 = 0f;
            y0 = 0f;
            x1 = w;
            y1 = h * 0.35f;
            cols = new int[] { textColor, gradientColor2, textColor };
            pos = new float[] { 0f, 0.50f, 1f };
        } else {
            cols = new int[] { textColor, gradientColor2 };
        }

        boolean needsVerticalMatrixSync = "vert".equals(gradientAngle) || "diag".equals(gradientAngle);
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            if (child instanceof DigitSlot) {
                DigitSlot slot = (DigitSlot) child;
                // Align every DigitSlot's LinearGradient directly in whole-clock coordinates -> 0 saveLayer FBOs!
                slot.applyWholeClockGradient(x0, y0, x1, y1, cols, pos, slot.getLeft(), slot.getTop(), needsVerticalMatrixSync);
            }
        }
    }

    public void playDemoRoll() {
        if ("none".equals(animStyle) || currentText.isEmpty()) return;
        boolean started = false;
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            if (child instanceof DigitSlot) {
                char c = currentText.charAt(i);
                if (Character.isDigit(c)) {
                    ((DigitSlot) child).animateTransition(String.valueOf(c), animStyle, true);
                    started = true;
                }
            }
        }
        if (started) ensureAnimTickRunning();
    }

    public void setTimeText(String nextText, boolean animate) {
        if (nextText == null) nextText = "";
        if (nextText.equals(currentText)) return;

        if (!animate || "none".equals(animStyle) || currentText.length() != nextText.length() || getChildCount() != nextText.length()) {
            currentText = nextText;
            rebuildSlots(nextText, false);
            return;
        }

        String oldText = currentText;
        currentText = nextText;
        boolean started = false;
        for (int i = 0; i < nextText.length(); i++) {
            char oldCh = oldText.charAt(i);
            char newCh = nextText.charAt(i);
            if (oldCh != newCh) {
                View child = getChildAt(i);
                if (child instanceof DigitSlot) {
                    boolean isColon = (oldCh == ':' || newCh == ':' || oldCh == ' ' || newCh == ' ');
                    if (isColon) {
                        ((DigitSlot) child).setImmediate(String.valueOf(newCh));
                    } else {
                        ((DigitSlot) child).animateTransition(String.valueOf(newCh), animStyle, false);
                        started = true;
                    }
                }
            }
        }
        if (started) ensureAnimTickRunning();
    }

    private int computeFixedDigitWidthPx() {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTextSize(dp(textSizeDp));
        p.setTypeface(typeface);
        try { p.setFontFeatureSettings("tnum"); } catch (Throwable ignored) {}
        float maxW = 0f;
        for (char d = '0'; d <= '9'; d++) {
            float w = p.measureText(String.valueOf(d));
            if (w > maxW) maxW = w;
        }
        return (int) Math.ceil(maxW);
    }

    private void rebuildSlots(String text, boolean animate) {
        cancelRunningAnimations();
        removeAllViews();
        lastGradientSig = "";
        if (text == null || text.isEmpty()) return;
        int slotCol = gradientEnabled ? 0xFFFFFFFF : textColor;
        int digitW = computeFixedDigitWidthPx();
        boolean started = false;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            DigitSlot slot = new DigitSlot(getContext());
            slot.applyStyle(textSizeDp, typeface, slotCol);
            if (shadowRadius > 0f && shadowColor != 0) slot.setShadow(shadowRadius, shadowDy, shadowColor);
            slot.setImmediate(String.valueOf(ch));
            int slotW = (Character.isDigit(ch) && digitW > 0) ? digitW : ViewGroup.LayoutParams.WRAP_CONTENT;
            addView(slot, new LinearLayout.LayoutParams(
                slotW,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ));
            if (animate && Character.isDigit(ch)) {
                slot.animateTransition(String.valueOf(ch), animStyle, true);
                started = true;
            }
        }
        if (started) ensureAnimTickRunning();
    }

    private void applyColorToChildren() {
        int slotCol = gradientEnabled ? 0xFFFFFFFF : textColor;
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            if (child instanceof DigitSlot) {
                ((DigitSlot) child).setColor(slotCol);
            }
        }
        applyShadowToChildren();
        syncSlotGradientShaders(true);
        invalidate();
    }

    private float dp(float v) {
        return v * density;
    }

    private class DigitSlot extends FrameLayout {
        private final TextView currTv;
        private final TextView prevTv;
        private LinearGradient currGrad;
        private LinearGradient prevGrad;
        private final Matrix currGradMat = new Matrix();
        private final Matrix prevGradMat = new Matrix();
        private float gradBaseOffsetX = 0f;
        private float gradBaseOffsetY = 0f;
        private boolean needsVertGradSync = false;

        private boolean animating = false;
        private String activeStyle = "none";
        private long animStartMs = 0L;
        private long animDurMs = 260L;
        private float animDist = 0f;

        DigitSlot(Context ctx) {
            super(ctx);
            setClipChildren(true);
            setClipToPadding(true);

            currTv = makeTv(ctx);
            prevTv = makeTv(ctx);
            prevTv.setVisibility(INVISIBLE);

            addView(prevTv, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER));
            addView(currTv, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        }

        private TextView makeTv(Context ctx) {
            TextView tv = new TextView(ctx);
            tv.setIncludeFontPadding(false);
            tv.setSingleLine(true);
            tv.setGravity(Gravity.CENTER);
            try { tv.setFontFeatureSettings("tnum"); } catch (Throwable ignored) {}
            return tv;
        }

        void applyStyle(float sizeDp, Typeface tf, int color) {
            currTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, sizeDp);
            currTv.setTypeface(tf);
            currTv.setTextColor(color);
            prevTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, sizeDp);
            prevTv.setTypeface(tf);
            prevTv.setTextColor(color);
        }

        void setColor(int color) {
            currTv.setTextColor(color);
            prevTv.setTextColor(color);
        }

        void setShadow(float radius, float dy, int color) {
            currTv.setShadowLayer(radius, 0f, dy, color);
            prevTv.setShadowLayer(radius, 0f, dy, color);
        }

        void applyWholeClockGradient(float x0, float y0, float x1, float y1, int[] cols, float[] pos,
                                     int slotLeft, int slotTop, boolean syncVert) {
            this.needsVertGradSync = syncVert;
            this.gradBaseOffsetX = -(slotLeft + currTv.getLeft());
            this.gradBaseOffsetY = -(slotTop + currTv.getTop());
            currGrad = new LinearGradient(x0, y0, x1, y1, cols, pos, Shader.TileMode.CLAMP);
            prevGrad = new LinearGradient(x0, y0, x1, y1, cols, pos, Shader.TileMode.CLAMP);
            updateGradMatrices(currTv.getTranslationY(), prevTv.getTranslationY());
            currTv.getPaint().setShader(currGrad);
            prevTv.getPaint().setShader(prevGrad);
            currTv.invalidate();
            if (prevTv.getVisibility() == VISIBLE) prevTv.invalidate();
        }

        void clearGradientShader() {
            currGrad = null;
            prevGrad = null;
            currTv.getPaint().setShader(null);
            prevTv.getPaint().setShader(null);
            currTv.invalidate();
            prevTv.invalidate();
        }

        private void updateGradMatrices(float currTy, float prevTy) {
            if (currGrad != null) {
                currGradMat.setTranslate(gradBaseOffsetX, needsVertGradSync ? (gradBaseOffsetY - currTy) : gradBaseOffsetY);
                currGrad.setLocalMatrix(currGradMat);
            }
            if (prevGrad != null) {
                prevGradMat.setTranslate(gradBaseOffsetX, needsVertGradSync ? (gradBaseOffsetY - prevTy) : gradBaseOffsetY);
                prevGrad.setLocalMatrix(prevGradMat);
            }
        }

        void cancelAnim() {
            animating = false;
            currTv.setTranslationY(0f);
            currTv.setAlpha(1f);
            currTv.setScaleX(1f);
            currTv.setScaleY(1f);
            prevTv.setTranslationY(0f);
            prevTv.setAlpha(1f);
            prevTv.setScaleX(1f);
            prevTv.setScaleY(1f);
            prevTv.setVisibility(INVISIBLE);
            if (needsVertGradSync) updateGradMatrices(0f, 0f);
        }

        void setImmediate(String ch) {
            cancelAnim();
            currTv.setText(ch);
        }

        void animateTransition(String newChar, String style, boolean isDemo) {
            String oldChar = isDemo ? newChar : (currTv.getText() != null ? currTv.getText().toString() : "");
            cancelAnim();

            if ("none".equals(style)) {
                currTv.setText(newChar);
                return;
            }

            animDist = Math.max(dp(textSizeDp * 1.15f), getHeight() > 0 ? getHeight() : dp(14f));
            activeStyle = style;
            animDurMs = "fade".equals(style) ? 240L : 260L;
            animStartMs = SystemClock.uptimeMillis();
            animating = true;

            prevTv.setText(oldChar);
            prevTv.setVisibility(VISIBLE);
            prevTv.setTranslationY(0f);
            prevTv.setAlpha(1f);
            prevTv.setScaleX(1f);
            prevTv.setScaleY(1f);

            currTv.setText(newChar);
            applyProgress(0f);
        }

        boolean stepAnimation(long nowMs) {
            if (!animating) return false;
            float raw = (nowMs - animStartMs) / (float) Math.max(1L, animDurMs);
            if (raw >= 1f) {
                cancelAnim();
                return false;
            }
            applyProgress(Math.max(0f, Math.min(1f, raw)));
            return true;
        }

        private void applyProgress(float raw) {
            float p = DECEL.getInterpolation(raw);
            if ("move_down".equals(activeStyle)) {
                float pTy = animDist * p;
                float cTy = -animDist * (1f - p);
                prevTv.setTranslationY(pTy);
                prevTv.setAlpha(1f - p);
                currTv.setTranslationY(cTy);
                currTv.setAlpha(0.15f + 0.85f * p);
                if (needsVertGradSync) {
                    updateGradMatrices(cTy, pTy);
                    currTv.invalidate();
                    prevTv.invalidate();
                }
            } else if ("move_up".equals(activeStyle)) {
                float pTy = -animDist * p;
                float cTy = animDist * (1f - p);
                prevTv.setTranslationY(pTy);
                prevTv.setAlpha(1f - p);
                currTv.setTranslationY(cTy);
                currTv.setAlpha(0.15f + 0.85f * p);
                if (needsVertGradSync) {
                    updateGradMatrices(cTy, pTy);
                    currTv.invalidate();
                    prevTv.invalidate();
                }
            } else if ("scale".equals(activeStyle)) {
                float ps = 1f + 0.35f * p;
                float cs = 0.45f + 0.55f * OVERSHOOT.getInterpolation(raw);
                prevTv.setAlpha(1f - p);
                prevTv.setScaleX(ps);
                prevTv.setScaleY(ps);
                currTv.setAlpha(p);
                currTv.setScaleX(cs);
                currTv.setScaleY(cs);
            } else if ("fade".equals(activeStyle)) {
                prevTv.setAlpha(1f - p);
                currTv.setAlpha(p);
            }
        }
    }
}
