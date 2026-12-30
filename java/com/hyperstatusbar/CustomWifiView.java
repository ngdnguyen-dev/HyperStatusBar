package com.hyperstatusbar;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Handler;
import android.util.TypedValue;
import android.view.View;

/**
 * Event-driven standalone Wi-Fi signal icon view:
 * - Uses ConnectivityManager.NetworkCallback on the shared background Handler (0ms Main-Thread IPC,
 *   zero 1-second polling overhead!).
 * - Zero heap allocations in onDraw().
 */
public class CustomWifiView extends View {
    private final Paint activePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint inactivePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arcRect = new RectF();

    private Config cfg = new Config();
    private int tintColor = 0xFFFFFFFF;
    private boolean connected = false;
    private int level = 0; // 0..4
    private Runnable onVisualUpdate;
    private ConnectivityManager.NetworkCallback networkCallback;
    private Handler mainHandler;
    private Handler bgHandler;

    public CustomWifiView(Context context) {
        super(context);
        activePaint.setStyle(Paint.Style.STROKE);
        activePaint.setStrokeCap(Paint.Cap.ROUND);
        inactivePaint.setStyle(Paint.Style.STROKE);
        inactivePaint.setStrokeCap(Paint.Cap.ROUND);
        dotPaint.setStyle(Paint.Style.FILL);
        setVisibility(GONE);
    }

    public void setOnVisualUpdate(Runnable cb) {
        this.onVisualUpdate = cb;
    }

    public boolean isWifiConnected() {
        return connected;
    }

    @SuppressWarnings("MissingPermission")
    public void startMonitoring(Handler mainH, Handler bgH) {
        this.mainHandler = mainH;
        this.bgHandler = bgH;
        if (networkCallback == null) {
            try {
                ConnectivityManager cm = (ConnectivityManager) getContext().getSystemService(Context.CONNECTIVITY_SERVICE);
                if (cm != null) {
                    networkCallback = new ConnectivityManager.NetworkCallback() {
                        @Override
                        public void onAvailable(Network network) {
                            pollWifiOffMainThread();
                        }

                        @Override
                        public void onLost(Network network) {
                            pollWifiOffMainThread();
                        }

                        @Override
                        public void onCapabilitiesChanged(Network network, NetworkCapabilities caps) {
                            applyCapsOffMainThread(caps);
                        }
                    };
                    cm.registerDefaultNetworkCallback(networkCallback, bgH);
                }
            } catch (Throwable ignored) {
            }
        }
        pollWifiAsync();
    }

    public void pollWifiAsync() {
        if (bgHandler != null) {
            bgHandler.post(this::pollWifiOffMainThread);
        }
    }

    public void applyConfig(Config c) {
        this.cfg = c;
        setTranslationY(dp(c.wifiOffsetY * 0.5f));
        requestLayout();
        invalidate();
    }

    public void setTintColor(int color) {
        if (this.tintColor == color) return;
        this.tintColor = color;
        invalidate();
    }

    @SuppressWarnings({"MissingPermission", "deprecation"})
    private void applyCapsOffMainThread(NetworkCapabilities caps) {
        boolean isWifi = false;
        int lvl = 0;
        try {
            if (caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                isWifi = true;
                int rssi = caps.getSignalStrength();
                if (rssi == Integer.MIN_VALUE || rssi == 0) {
                    WifiManager wm = (WifiManager) getContext().getApplicationContext().getSystemService(Context.WIFI_SERVICE);
                    if (wm != null) {
                        WifiInfo info = wm.getConnectionInfo();
                        if (info != null) rssi = info.getRssi();
                    }
                }
                lvl = WifiManager.calculateSignalLevel(rssi, 5);
            }
        } catch (Throwable ignored) {
        }
        dispatchState(isWifi, Math.max(0, Math.min(4, lvl)));
    }

    @SuppressWarnings("MissingPermission")
    private void pollWifiOffMainThread() {
        NetworkCapabilities caps = null;
        try {
            ConnectivityManager cm = (ConnectivityManager) getContext().getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm != null) {
                Network active = cm.getActiveNetwork();
                if (active != null) {
                    caps = cm.getNetworkCapabilities(active);
                }
            }
        } catch (Throwable ignored) {
        }
        applyCapsOffMainThread(caps);
    }

    private void dispatchState(final boolean isWifi, final int lvl) {
        if (mainHandler == null) return;
        mainHandler.post(() -> {
            if (isWifi != connected || lvl != level) {
                connected = isWifi;
                level = lvl;
                setVisibility(connected ? VISIBLE : GONE);
                requestLayout();
                invalidate();
                if (onVisualUpdate != null) onVisualUpdate.run();
            }
        });
    }

    private float dp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        if (!connected) {
            setMeasuredDimension(0, 0);
            return;
        }
        float sc = cfg.wifiScale / 100f;
        int w = (int) Math.ceil(dp(17.5f * sc));
        int h = (int) Math.ceil(dp(18.0f * sc));
        setMeasuredDimension(w, h);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!connected) return;
        int col = cfg.wifiColor != 0 ? cfg.wifiColor : tintColor;
        int dimCol = (col & 0x00FFFFFF) | 0x45000000;
        float sc = cfg.wifiScale / 100f;
        float sw = dp(1.80f * sc);
        activePaint.setColor(col);
        activePaint.setStrokeWidth(sw);
        inactivePaint.setColor(dimCol);
        inactivePaint.setStrokeWidth(sw);
        dotPaint.setColor(level >= 1 ? col : dimCol);

        // Optical height 13.0dp centered on cy = getHeight() / 2 (zero heap allocation!)
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float baseY = cy + dp(5.0f * sc);

        canvas.drawCircle(cx, baseY, dp(1.45f * sc), dotPaint);

        float r0 = dp(4.3f * sc);
        arcRect.set(cx - r0, baseY - r0, cx + r0, baseY + r0);
        canvas.drawArc(arcRect, -135f, 90f, false, (level >= 2) ? activePaint : inactivePaint);

        float r1 = dp(7.4f * sc);
        arcRect.set(cx - r1, baseY - r1, cx + r1, baseY + r1);
        canvas.drawArc(arcRect, -135f, 90f, false, (level >= 3) ? activePaint : inactivePaint);

        float r2 = dp(10.6f * sc);
        arcRect.set(cx - r2, baseY - r2, cx + r2, baseY + r2);
        canvas.drawArc(arcRect, -135f, 90f, false, (level >= 4) ? activePaint : inactivePaint);
    }
}
