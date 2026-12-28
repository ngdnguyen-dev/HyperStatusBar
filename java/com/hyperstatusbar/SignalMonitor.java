package com.hyperstatusbar;

import android.content.Context;
import android.os.Build;
import android.os.Handler;
import android.telephony.CellSignalStrength;
import android.telephony.SignalStrength;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyCallback;
import android.telephony.TelephonyDisplayInfo;
import android.telephony.TelephonyManager;
import android.util.Log;

import java.util.List;
import java.util.concurrent.Executor;

/**
 * Zero-main-thread-IPC Dual-SIM signal monitor:
 * - All TelephonyManager / SubscriptionManager Binder calls run on the shared background HandlerThread.
 * - Event-driven via TelephonyCallback (DisplayInfo + SignalStrengths) on bgHandler, with a light
 *   4s background fallback poll that freezes completely on Screen-Off or Fullscreen Immersive mode.
 * - Deduplicates unchanged values off-main-thread so 0 UI posts happen when signal hasn't changed.
 */
public class SignalMonitor {
    private static final String TAG = "HyperStatusBar";
    private static final long FALLBACK_POLL_MS = 4000L;

    public interface Listener {
        void onSignalChanged(int sim1Level, int sim2Level, boolean hasSim2, int sim1Dbm, int sim2Dbm, String netType, int dataSimIndex);
    }

    private final Context context;
    private final Handler mainHandler;
    private final Handler bgHandler;
    private final Listener listener;
    private volatile boolean running = false;
    private volatile boolean paused = false;
    private volatile int overrideNetType = TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NONE;
    private TelephonyCallback telephonyCallback;
    private TelephonyManager registeredTm;

    // Cached last dispatched values (accessed on bgHandler)
    private int lastSim1Level = -1, lastSim2Level = -1;
    private boolean lastHasSim2 = false;
    private int lastSim1Dbm = 1, lastSim2Dbm = 1;
    private int lastDataSimIndex = -1;
    private String lastNetType = null;

    private final Runnable pollTask = new Runnable() {
        @Override
        public void run() {
            if (!running || paused) return;
            try {
                pollOffMainThread();
            } catch (Throwable t) {
                Log.w(TAG, "SignalMonitor poll error: " + t.getMessage());
            }
            if (running && !paused) {
                bgHandler.postDelayed(this, FALLBACK_POLL_MS);
            }
        }
    };

    private final Runnable debouncedEventPoll = new Runnable() {
        @Override
        public void run() {
            if (!running || paused) return;
            try {
                pollOffMainThread();
            } catch (Throwable ignored) {
            }
        }
    };

    public SignalMonitor(Context context, Handler mainHandler, Handler bgHandler, Listener listener) {
        this.context = context;
        this.mainHandler = mainHandler;
        this.bgHandler = bgHandler;
        this.listener = listener;
    }

    public void start() {
        if (running) return;
        running = true;
        paused = false;
        bgHandler.post(() -> {
            registerTelephonyCallback();
            bgHandler.post(pollTask);
        });
    }

    public void stop() {
        running = false;
        paused = true;
        bgHandler.removeCallbacks(pollTask);
        bgHandler.removeCallbacks(debouncedEventPoll);
        bgHandler.post(() -> {
            try {
                if (registeredTm != null && telephonyCallback != null && Build.VERSION.SDK_INT >= 31) {
                    registeredTm.unregisterTelephonyCallback(telephonyCallback);
                }
            } catch (Throwable ignored) {
            }
        });
    }

    public void pauseForScreenOff() {
        paused = true;
        bgHandler.removeCallbacks(pollTask);
        bgHandler.removeCallbacks(debouncedEventPoll);
    }

    public void resumeForScreenOn(long delayMs) {
        if (!running) return;
        paused = false;
        bgHandler.removeCallbacks(pollTask);
        bgHandler.removeCallbacks(debouncedEventPoll);
        bgHandler.postDelayed(pollTask, Math.max(0L, delayMs));
    }

    @SuppressWarnings("MissingPermission")
    private void registerTelephonyCallback() {
        if (Build.VERSION.SDK_INT < 31) return;
        try {
            TelephonyManager tm = (TelephonyManager) context.getSystemService(Context.TELEPHONY_SERVICE);
            if (tm == null) return;
            int dataSubId = SubscriptionManager.getDefaultDataSubscriptionId();
            if (SubscriptionManager.isValidSubscriptionId(dataSubId)) {
                tm = tm.createForSubscriptionId(dataSubId);
            }
            registeredTm = tm;
            Executor exec = bgHandler::post;
            SignalCb cb = new SignalCb();
            telephonyCallback = cb;
            tm.registerTelephonyCallback(exec, cb);
        } catch (Throwable ignored) {
        }
    }

    private class SignalCb extends TelephonyCallback
            implements TelephonyCallback.DisplayInfoListener, TelephonyCallback.SignalStrengthsListener {
        @Override
        public void onDisplayInfoChanged(TelephonyDisplayInfo info) {
            if (info != null) {
                overrideNetType = info.getOverrideNetworkType();
                if (running && !paused) {
                    bgHandler.removeCallbacks(debouncedEventPoll);
                    bgHandler.postDelayed(debouncedEventPoll, 120L);
                }
            }
        }

        @Override
        public void onSignalStrengthsChanged(SignalStrength signalStrength) {
            if (running && !paused) {
                bgHandler.removeCallbacks(debouncedEventPoll);
                bgHandler.postDelayed(debouncedEventPoll, 150L);
            }
        }
    }

    @SuppressWarnings("MissingPermission")
    private void pollOffMainThread() {
        TelephonyManager tm = (TelephonyManager) context.getSystemService(Context.TELEPHONY_SERVICE);
        SubscriptionManager sm = (SubscriptionManager) context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE);
        if (tm == null) return;

        int sim1Level = 0, sim2Level = 0;
        int sim1Dbm = 0, sim2Dbm = 0;
        boolean hasSim2 = false;
        int dataSimIndex = 0;
        String netType = "";

        try {
            List<SubscriptionInfo> subs = sm != null ? sm.getActiveSubscriptionInfoList() : null;
            if (subs != null && !subs.isEmpty()) {
                int dataSubId = SubscriptionManager.getDefaultDataSubscriptionId();
                // Always map physical SIM slot 0 -> SIM 1, slot 1 -> SIM 2 so user order is 100% deterministic!
                SubscriptionInfo slot0 = null;
                SubscriptionInfo slot1 = null;
                for (SubscriptionInfo si : subs) {
                    if (si == null) continue;
                    int idx = si.getSimSlotIndex();
                    if (idx == 0 && slot0 == null) slot0 = si;
                    else if (idx == 1 && slot1 == null) slot1 = si;
                    else if (slot0 == null) slot0 = si;
                    else if (slot1 == null) slot1 = si;
                }
                SubscriptionInfo s1Info = slot0 != null ? slot0 : subs.get(0);
                SubscriptionInfo s2Info = slot1;

                TelephonyManager tm1 = tm.createForSubscriptionId(s1Info.getSubscriptionId());
                int[] r1 = readSignal(tm1);
                sim1Level = r1[0];
                sim1Dbm = r1[1];

                TelephonyManager tmData = tm1;
                if (s2Info != null) {
                    hasSim2 = true;
                    TelephonyManager tm2 = tm.createForSubscriptionId(s2Info.getSubscriptionId());
                    int[] r2 = readSignal(tm2);
                    sim2Level = r2[0];
                    sim2Dbm = r2[1];
                    if (s2Info.getSubscriptionId() == dataSubId) {
                        dataSimIndex = 1;
                        tmData = tm2;
                    }
                }
                netType = readNetType(tmData);
            } else {
                int[] r1 = readSignal(tm);
                sim1Level = r1[0];
                sim1Dbm = r1[1];
                netType = readNetType(tm);
            }
        } catch (Throwable t) {
            int[] r1 = readSignal(tm);
            sim1Level = r1[0];
            sim1Dbm = r1[1];
        }

        if (sim1Level == lastSim1Level && sim2Level == lastSim2Level && hasSim2 == lastHasSim2
                && sim1Dbm == lastSim1Dbm && sim2Dbm == lastSim2Dbm
                && dataSimIndex == lastDataSimIndex && netType.equals(lastNetType)) {
            return; // Unchanged -> zero main-thread wakeup!
        }
        lastSim1Level = sim1Level;
        lastSim2Level = sim2Level;
        lastHasSim2 = hasSim2;
        lastSim1Dbm = sim1Dbm;
        lastSim2Dbm = sim2Dbm;
        lastDataSimIndex = dataSimIndex;
        lastNetType = netType;

        final int f1 = sim1Level, f2 = sim2Level, fd1 = sim1Dbm, fd2 = sim2Dbm, fDataIdx = dataSimIndex;
        final boolean fHas2 = hasSim2;
        final String fNet = netType;
        mainHandler.post(() -> {
            if (!running) return;
            listener.onSignalChanged(f1, f2, fHas2, fd1, fd2, fNet, fDataIdx);
        });
    }

    private int[] readSignal(TelephonyManager tm) {
        int level = 0;
        int dbm = 0;
        try {
            SignalStrength ss = tm.getSignalStrength();
            if (ss != null) {
                int rawLevel = ss.getLevel(); // 0..4
                level = rawLevel == 0 ? 0 : Math.min(5, rawLevel + 1);
                List<CellSignalStrength> list = ss.getCellSignalStrengths();
                if (list != null && !list.isEmpty()) {
                    for (CellSignalStrength cs : list) {
                        int d = cs.getDbm();
                        if (d < 0 && d > -150) {
                            dbm = d;
                            break;
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return new int[]{level, dbm};
    }

    @SuppressWarnings("MissingPermission")
    private String readNetType(TelephonyManager tm) {
        try {
            if (overrideNetType == TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_NSA
                || overrideNetType == TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_ADVANCED) {
                return "5G";
            }
            if (overrideNetType == TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_LTE_CA
                || overrideNetType == TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_LTE_ADVANCED_PRO) {
                return "4G+";
            }
            int nt = tm.getDataNetworkType();
            switch (nt) {
                case TelephonyManager.NETWORK_TYPE_NR:
                    return "5G";
                case TelephonyManager.NETWORK_TYPE_LTE:
                case 19:
                    return "4G";
                case TelephonyManager.NETWORK_TYPE_HSPAP:
                case TelephonyManager.NETWORK_TYPE_HSPA:
                case TelephonyManager.NETWORK_TYPE_HSDPA:
                case TelephonyManager.NETWORK_TYPE_HSUPA:
                case TelephonyManager.NETWORK_TYPE_UMTS:
                    return "3G";
                case TelephonyManager.NETWORK_TYPE_EDGE:
                case TelephonyManager.NETWORK_TYPE_GPRS:
                case TelephonyManager.NETWORK_TYPE_GSM:
                    return "2G";
                default:
                    return "";
            }
        } catch (Throwable ignored) {
            return "";
        }
    }
}
