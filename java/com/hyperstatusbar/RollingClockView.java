package com.hyperstatusbar;

import android.content.Context;
import android.graphics.Typeface;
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
 * smoothly inside individually clipped digit slots, just like HyperOS / EliteTools.
 */
public class RollingClockView extends LinearLayout {
    private static final DecelerateInterpolator DECEL = new DecelerateInterpolator(1.6f);
    private static final OvershootInterpolator OVERSHOOT = new OvershootInterpolator(1.4f);

    private String currentText = "";
    private float textSizeDp = 13f;
    private int textColor = 0xFFFFFFFF;
    private Typeface typeface = Typeface.DEFAULT_BOLD;
    private String animStyle = "move_down"; // move_down, move_up, fade, scale, none
    private float shadowRadius = 0f;
    private float shadowDy = 0f;
    private int shadowColor = 0;
    private Runnable onFrameCallback;

    public RollingClockView(Context context) {
        super(context);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setClipChildren(true);
        setClipToPadding(false);
    }

    public void setOnFrameCallback(Runnable cb) {
        this.onFrameCallback = cb;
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
        if (this.textColor == color) return;
        this.textColor = color;
        applyColorToChildren();
    }

    public void setShadowCompat(float radius, float dy, int color) {
        if (Math.abs(this.shadowRadius - radius) < 0.05f && Math.abs(this.shadowDy - dy) < 0.05f && this.shadowColor == color) {
            return;
        }
        this.shadowRadius = radius;
        this.shadowDy = dy;
        this.shadowColor = color;
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            if (child instanceof DigitSlot) {
                ((DigitSlot) child).setShadow(radius, dy, color);
            }
        }
    }

    public void playDemoRoll() {
        if ("none".equals(animStyle) || currentText.isEmpty()) return;
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            if (child instanceof DigitSlot) {
                char c = currentText.charAt(i);
                if (Character.isDigit(c)) {
                    ((DigitSlot) child).animateTransition(String.valueOf(c), animStyle, true);
                }
            }
        }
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
                    }
                }
            }
        }
    }

    private void rebuildSlots(String text, boolean animate) {
        removeAllViews();
        if (text == null || text.isEmpty()) return;
        for (int i = 0; i < text.length(); i++) {
            DigitSlot slot = new DigitSlot(getContext());
            slot.applyStyle(textSizeDp, typeface, textColor);
            if (shadowRadius > 0f && shadowColor != 0) slot.setShadow(shadowRadius, shadowDy, shadowColor);
            slot.setImmediate(String.valueOf(text.charAt(i)));
            addView(slot, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ));
            if (animate && Character.isDigit(text.charAt(i))) {
                slot.animateTransition(String.valueOf(text.charAt(i)), animStyle, true);
            }
        }
    }

    private void applyColorToChildren() {
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            if (child instanceof DigitSlot) {
                ((DigitSlot) child).setColor(textColor);
            }
        }
    }

    private float dp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    private class DigitSlot extends FrameLayout {
        private final TextView currTv;
        private final TextView prevTv;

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

        void setImmediate(String ch) {
            currTv.animate().cancel();
            prevTv.animate().cancel();
            currTv.setTranslationY(0f);
            currTv.setAlpha(1f);
            currTv.setScaleX(1f);
            currTv.setScaleY(1f);
            currTv.setText(ch);
            prevTv.setVisibility(INVISIBLE);
        }

        void animateTransition(String newChar, String style, boolean isDemo) {
            String oldChar = isDemo ? newChar : (currTv.getText() != null ? currTv.getText().toString() : "");
            currTv.animate().cancel();
            prevTv.animate().cancel();

            float dist = Math.max(dp(textSizeDp * 1.15f), getHeight() > 0 ? getHeight() : dp(14f));
            long dur = 320L;

            prevTv.setText(oldChar);
            prevTv.setVisibility(VISIBLE);
            prevTv.setTranslationY(0f);
            prevTv.setAlpha(1f);
            prevTv.setScaleX(1f);
            prevTv.setScaleY(1f);

            currTv.setText(newChar);

            if ("move_down".equals(style)) {
                currTv.setTranslationY(-dist);
                currTv.setAlpha(0.15f);
                currTv.setScaleX(1f);
                currTv.setScaleY(1f);
                prevTv.animate().translationY(dist).alpha(0f).setDuration(dur).setInterpolator(DECEL)
                    .withEndAction(() -> {
                        prevTv.setVisibility(INVISIBLE);
                        if (onFrameCallback != null) onFrameCallback.run();
                    }).start();
                currTv.animate().translationY(0f).alpha(1f).setDuration(dur).setInterpolator(DECEL)
                    .setUpdateListener(a -> { if (onFrameCallback != null) onFrameCallback.run(); }).start();
            } else if ("move_up".equals(style)) {
                currTv.setTranslationY(dist);
                currTv.setAlpha(0.15f);
                currTv.setScaleX(1f);
                currTv.setScaleY(1f);
                prevTv.animate().translationY(-dist).alpha(0f).setDuration(dur).setInterpolator(DECEL)
                    .withEndAction(() -> {
                        prevTv.setVisibility(INVISIBLE);
                        if (onFrameCallback != null) onFrameCallback.run();
                    }).start();
                currTv.animate().translationY(0f).alpha(1f).setDuration(dur).setInterpolator(DECEL)
                    .setUpdateListener(a -> { if (onFrameCallback != null) onFrameCallback.run(); }).start();
            } else if ("scale".equals(style)) {
                currTv.setTranslationY(0f);
                currTv.setAlpha(0f);
                currTv.setScaleX(0.45f);
                currTv.setScaleY(0.45f);
                prevTv.animate().alpha(0f).scaleX(1.35f).scaleY(1.35f).setDuration(260L).setInterpolator(DECEL)
                    .withEndAction(() -> {
                        prevTv.setVisibility(INVISIBLE);
                        if (onFrameCallback != null) onFrameCallback.run();
                    }).start();
                currTv.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(320L).setInterpolator(OVERSHOOT)
                    .setUpdateListener(a -> { if (onFrameCallback != null) onFrameCallback.run(); }).start();
            } else if ("fade".equals(style)) {
                currTv.setTranslationY(0f);
                currTv.setAlpha(0f);
                currTv.setScaleX(1f);
                currTv.setScaleY(1f);
                prevTv.animate().alpha(0f).setDuration(260L).setInterpolator(DECEL)
                    .withEndAction(() -> {
                        prevTv.setVisibility(INVISIBLE);
                        if (onFrameCallback != null) onFrameCallback.run();
                    }).start();
                currTv.animate().alpha(1f).setDuration(300L).setInterpolator(DECEL)
                    .setUpdateListener(a -> { if (onFrameCallback != null) onFrameCallback.run(); }).start();
            } else {
                setImmediate(newChar);
            }
        }
    }
}
