package com.hyperstatusbar;

import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.os.Build;
import android.os.Handler;
import android.provider.Settings;
import android.telephony.CellSignalStrength;
import android.telephony.NetworkRegistrationInfo;
import android.telephony.ServiceState;
import android.telephony.SignalStrength;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyCallback;
import android.telephony.TelephonyDisplayInfo;
import android.telephony.TelephonyManager;
import android.util.Log;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executor;

/**
 * Zero-main-thread-IPC Dual-SIM signal monitor with TRUE per-SIM TelephonyCallback isolation:
 * - Registers an independent TelephonyCallback (DisplayInfo + SignalStrengths + ServiceState +
 *   DataConnectionState) for EACH active subscription (SIM 1 & SIM 2) so switching mobile data
 *   between SIMs NEVER leaks stale 5G/4G override info from the previous SIM!
 * - Tracks active/default data SIM instantaneously via ActiveDataSubscriptionIdListener,
 *   ACTION_DEFAULT_DATA_SUBSCRIPTION_CHANGED, OnSubscriptionsChangedListener, and Settings
 *   ContentObserver (mobile_data / multi_sim_data_call / airplane_mode_on).
 * - Deduplicates unchanged values off-main-thread and freezes completely on Screen-Off.
 */
public class SignalMonitor {
    private static final String TAG = "HyperStatusBar";
    private static final long FALLBACK_POLL_MS = 4000L;
    private static final String ACTION_DDS_CHANGED = "android.intent.action.ACTION_DEFAULT_DATA_SUBSCRIPTION_CHANGED";

    public interface Listener {
        void onSignalChanged(
            int sim1Level, int sim2Level, boolean hasSim2,
            int sim1Dbm, int sim2Dbm,
            String sim1NetType, String sim2NetType,
            int dataSimIndex, boolean dataEnabled
        );
    }

    private static final class SubHolder {
        final int subId;
        final TelephonyManager tm;
        TelephonyCallback callback;
        volatile boolean hasDisplayInfo = false;
        volatile int overrideNetType = TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NONE;
        volatile int displayNetType = TelephonyManager.NETWORK_TYPE_UNKNOWN;
        volatile int dataConnNetType = TelephonyManager.NETWORK_TYPE_UNKNOWN;
        volatile boolean inService = true;

        SubHolder(int subId, TelephonyManager tm) {
            this.subId = subId;
            this.tm = tm;
        }
    }

    private final Context context;
    private final Handler mainHandler;
    private final Handler bgHandler;
    private final Listener listener;
    private volatile boolean running = false;
    private volatile boolean paused = false;

    private final Map<Integer, SubHolder> subHolders = new HashMap<>();
    private TelephonyManager defaultTm;
    private static java.lang.reflect.Method sGetAllowedBitmaskMethod;
    private static boolean sGetAllowedBitmaskChecked = false;
    private TelephonyCallback activeDataCallback;
    private SubscriptionManager.OnSubscriptionsChangedListener subsListener;
    private BroadcastReceiver telephonyReceiver;
    private ContentObserver settingsObserver;
    private volatile int callbackActiveDataSubId = SubscriptionManager.INVALID_SUBSCRIPTION_ID;

    // Cached last dispatched values (accessed on bgHandler)
    private int lastSim1Level = -1, lastSim2Level = -1;
    private boolean lastHasSim2 = false;
    private int lastSim1Dbm = 1, lastSim2Dbm = 1;
    private int lastDataSimIndex = -1;
    private boolean lastDataEnabled = true;
    private String lastSim1Net = null, lastSim2Net = null;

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
            registerGlobalListeners();
            bgHandler.post(pollTask);
        });
    }

    public void stop() {
        running = false;
        paused = true;
        bgHandler.removeCallbacks(pollTask);
        bgHandler.removeCallbacks(debouncedEventPoll);
        bgHandler.post(this::unregisterAllListeners);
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

    private void scheduleDebouncedPoll(long delayMs) {
        if (!running || paused) return;
        bgHandler.removeCallbacks(debouncedEventPoll);
        bgHandler.postDelayed(debouncedEventPoll, delayMs);
    }

    @SuppressWarnings("MissingPermission")
    private void registerGlobalListeners() {
        try {
            TelephonyManager tm = (TelephonyManager) context.getSystemService(Context.TELEPHONY_SERVICE);
            defaultTm = tm;
            if (tm != null && Build.VERSION.SDK_INT >= 31) {
                Executor exec = bgHandler::post;
                ActiveDataCb cb = new ActiveDataCb();
                activeDataCallback = cb;
                tm.registerTelephonyCallback(exec, cb);
            }
        } catch (Throwable ignored) {
        }

        try {
            SubscriptionManager sm = (SubscriptionManager) context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE);
            if (sm != null) {
                subsListener = new SubscriptionManager.OnSubscriptionsChangedListener() {
                    @Override
                    public void onSubscriptionsChanged() {
                        scheduleDebouncedPoll(120L);
                    }
                };
                if (Build.VERSION.SDK_INT >= 30) {
                    sm.addOnSubscriptionsChangedListener(bgHandler::post, subsListener);
                } else {
                    sm.addOnSubscriptionsChangedListener(subsListener);
                }
            }
        } catch (Throwable ignored) {
        }

        try {
            IntentFilter filter = new IntentFilter();
            filter.addAction(ACTION_DDS_CHANGED);
            filter.addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED);
            telephonyReceiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context c, Intent intent) {
                    if (intent != null && ACTION_DDS_CHANGED.equals(intent.getAction())) {
                        int sub = intent.getIntExtra("subscription", SubscriptionManager.INVALID_SUBSCRIPTION_ID);
                        if (SubscriptionManager.isValidSubscriptionId(sub)) {
                            callbackActiveDataSubId = sub;
                        }
                    }
                    scheduleDebouncedPoll(80L);
                }
            };
            if (Build.VERSION.SDK_INT >= 33) {
                context.registerReceiver(telephonyReceiver, filter, Context.RECEIVER_EXPORTED);
            } else {
                context.registerReceiver(telephonyReceiver, filter);
            }
        } catch (Throwable ignored) {
        }

        try {
            ContentResolver cr = context.getContentResolver();
            settingsObserver = new ContentObserver(bgHandler) {
                @Override
                public void onChange(boolean selfChange) {
                    scheduleDebouncedPoll(60L);
                }
            };
            String[] keys = {
                "mobile_data", "mobile_data0", "mobile_data1", "multi_sim_data_call",
                "airplane_mode_on", "preferred_network_mode", "preferred_network_mode1",
                "preferred_network_mode2", "fiveg_user_enable"
            };
            for (String key : keys) {
                cr.registerContentObserver(Settings.Global.getUriFor(key), false, settingsObserver);
            }
        } catch (Throwable ignored) {
        }
    }

    private void unregisterAllListeners() {
        try {
            if (Build.VERSION.SDK_INT >= 31) {
                for (SubHolder h : subHolders.values()) {
                    try {
                        if (h.callback != null) h.tm.unregisterTelephonyCallback(h.callback);
                    } catch (Throwable ignored) {
                    }
                }
                subHolders.clear();
                if (defaultTm != null && activeDataCallback != null) {
                    defaultTm.unregisterTelephonyCallback(activeDataCallback);
                }
            }
        } catch (Throwable ignored) {
        }
        try {
            SubscriptionManager sm = (SubscriptionManager) context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE);
            if (sm != null && subsListener != null) {
                sm.removeOnSubscriptionsChangedListener(subsListener);
            }
        } catch (Throwable ignored) {
        }
        try {
            if (telephonyReceiver != null) context.unregisterReceiver(telephonyReceiver);
        } catch (Throwable ignored) {
        }
        try {
            if (settingsObserver != null) context.getContentResolver().unregisterContentObserver(settingsObserver);
        } catch (Throwable ignored) {
        }
    }

    @SuppressWarnings("MissingPermission")
    private void syncPerSubCallbacks(TelephonyManager baseTm, List<SubscriptionInfo> subs) {
        if (Build.VERSION.SDK_INT < 31 || baseTm == null) return;
        Set<Integer> activeIds = new HashSet<>();
        if (subs != null) {
            for (SubscriptionInfo si : subs) {
                if (si != null && SubscriptionManager.isValidSubscriptionId(si.getSubscriptionId())) {
                    activeIds.add(si.getSubscriptionId());
                }
            }
        }

        // Remove stale SIM callbacks
        Set<Integer> toRemove = new HashSet<>();
        for (Integer existingId : subHolders.keySet()) {
            if (!activeIds.contains(existingId)) {
                toRemove.add(existingId);
            }
        }
        for (Integer id : toRemove) {
            SubHolder h = subHolders.remove(id);
            if (h != null && h.callback != null) {
                try {
                    h.tm.unregisterTelephonyCallback(h.callback);
                } catch (Throwable ignored) {
                }
            }
        }

        // Register independent callback for each active SIM
        Executor exec = bgHandler::post;
        for (Integer subId : activeIds) {
            if (subHolders.containsKey(subId)) continue;
            try {
                TelephonyManager tmSub = baseTm.createForSubscriptionId(subId);
                SubHolder holder = new SubHolder(subId, tmSub);
                SubCb cb = new SubCb(holder);
                holder.callback = cb;
                tmSub.registerTelephonyCallback(exec, cb);
                subHolders.put(subId, holder);
            } catch (Throwable t) {
                Log.w(TAG, "SignalMonitor register subId=" + subId + " err: " + t.getMessage());
            }
        }
    }

    private class ActiveDataCb extends TelephonyCallback
            implements TelephonyCallback.ActiveDataSubscriptionIdListener {
        @Override
        public void onActiveDataSubscriptionIdChanged(int subId) {
            callbackActiveDataSubId = subId;
            scheduleDebouncedPoll(60L);
        }
    }

    private class SubCb extends TelephonyCallback
            implements TelephonyCallback.DisplayInfoListener,
                       TelephonyCallback.SignalStrengthsListener,
                       TelephonyCallback.ServiceStateListener,
                       TelephonyCallback.DataConnectionStateListener {
        private final SubHolder holder;

        SubCb(SubHolder holder) {
            this.holder = holder;
        }

        @Override
        public void onDisplayInfoChanged(TelephonyDisplayInfo info) {
            if (info != null) {
                holder.hasDisplayInfo = true;
                holder.overrideNetType = info.getOverrideNetworkType();
                holder.displayNetType = info.getNetworkType();
                scheduleDebouncedPoll(80L);
            }
        }

        @Override
        public void onSignalStrengthsChanged(SignalStrength signalStrength) {
            scheduleDebouncedPoll(140L);
        }

        @Override
        public void onServiceStateChanged(ServiceState ss) {
            if (ss != null) {
                boolean voiceIn = ss.getState() == ServiceState.STATE_IN_SERVICE;
                boolean dataIn = false;
                if (!voiceIn && Build.VERSION.SDK_INT >= 30) {
                    try {
                        List<NetworkRegistrationInfo> infos = ss.getNetworkRegistrationInfoList();
                        if (infos != null) {
                            for (NetworkRegistrationInfo nri : infos) {
                                if (nri != null && nri.getDomain() == NetworkRegistrationInfo.DOMAIN_PS && nri.isRegistered()) {
                                    dataIn = true;
                                    break;
                                }
                            }
                        }
                    } catch (Throwable ignored) {
                    }
                }
                holder.inService = voiceIn || dataIn;
                scheduleDebouncedPoll(100L);
            }
        }

        @Override
        public void onDataConnectionStateChanged(int state, int networkType) {
            holder.dataConnNetType = networkType;
            scheduleDebouncedPoll(100L);
        }
    }

    private int resolveActiveDataSubId(int sub1Id, int sub2Id) {
        if (Build.VERSION.SDK_INT >= 30) {
            int active = SubscriptionManager.getActiveDataSubscriptionId();
            if (SubscriptionManager.isValidSubscriptionId(active) && (active == sub1Id || active == sub2Id)) {
                return active;
            }
        }
        int defSub = SubscriptionManager.getDefaultDataSubscriptionId();
        if (SubscriptionManager.isValidSubscriptionId(defSub) && (defSub == sub1Id || defSub == sub2Id)) {
            return defSub;
        }
        int cbSub = callbackActiveDataSubId;
        if (SubscriptionManager.isValidSubscriptionId(cbSub) && (cbSub == sub1Id || cbSub == sub2Id)) {
            return cbSub;
        }
        try {
            int gSub = Settings.Global.getInt(context.getContentResolver(), "multi_sim_data_call", -1);
            if (gSub == sub1Id || gSub == sub2Id) return gSub;
        } catch (Throwable ignored) {
        }
        return sub1Id;
    }

    @SuppressWarnings("MissingPermission")
    private void pollOffMainThread() {
        TelephonyManager tm = (TelephonyManager) context.getSystemService(Context.TELEPHONY_SERVICE);
        SubscriptionManager sm = (SubscriptionManager) context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE);
        if (tm == null) return;

        boolean airplaneOn = false;
        try {
            airplaneOn = Settings.Global.getInt(context.getContentResolver(), Settings.Global.AIRPLANE_MODE_ON, 0) != 0;
        } catch (Throwable ignored) {
        }

        int sim1Level = 0, sim2Level = 0;
        int sim1Dbm = 0, sim2Dbm = 0;
        boolean hasSim2 = false;
        int dataSimIndex = 0;
        boolean dataEnabled = false;
        String sim1Net = "";
        String sim2Net = "";

        try {
            List<SubscriptionInfo> subs = sm != null ? sm.getActiveSubscriptionInfoList() : null;
            syncPerSubCallbacks(tm, subs);

            if (subs != null && !subs.isEmpty()) {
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

                int sub1Id = s1Info.getSubscriptionId();
                int sub2Id = s2Info != null ? s2Info.getSubscriptionId() : SubscriptionManager.INVALID_SUBSCRIPTION_ID;
                int activeDataSubId = resolveActiveDataSubId(sub1Id, sub2Id);

                SubHolder h1 = subHolders.get(sub1Id);
                TelephonyManager tm1 = h1 != null ? h1.tm : tm.createForSubscriptionId(sub1Id);
                if (!airplaneOn && (h1 == null || h1.inService)) {
                    int[] r1 = readSignal(tm1);
                    sim1Level = r1[0];
                    sim1Dbm = r1[1];
                    sim1Net = readNetTypeForSub(tm1, h1);
                }

                TelephonyManager tmData = tm1;
                if (s2Info != null) {
                    hasSim2 = true;
                    SubHolder h2 = subHolders.get(sub2Id);
                    TelephonyManager tm2 = h2 != null ? h2.tm : tm.createForSubscriptionId(sub2Id);
                    if (!airplaneOn && (h2 == null || h2.inService)) {
                        int[] r2 = readSignal(tm2);
                        sim2Level = r2[0];
                        sim2Dbm = r2[1];
                        sim2Net = readNetTypeForSub(tm2, h2);
                    }
                    if (sub2Id == activeDataSubId) {
                        dataSimIndex = 1;
                        tmData = tm2;
                    }
                }
                dataEnabled = !airplaneOn && isMobileDataEnabled(tmData);
            } else if (!airplaneOn) {
                int[] r1 = readSignal(tm);
                sim1Level = r1[0];
                sim1Dbm = r1[1];
                sim1Net = readNetTypeForSub(tm, null);
                dataEnabled = isMobileDataEnabled(tm);
            }
        } catch (Throwable t) {
            if (!airplaneOn) {
                int[] r1 = readSignal(tm);
                sim1Level = r1[0];
                sim1Dbm = r1[1];
                dataEnabled = isMobileDataEnabled(tm);
            }
        }

        if (sim1Level == lastSim1Level && sim2Level == lastSim2Level && hasSim2 == lastHasSim2
                && sim1Dbm == lastSim1Dbm && sim2Dbm == lastSim2Dbm
                && dataSimIndex == lastDataSimIndex && dataEnabled == lastDataEnabled
                && sim1Net.equals(lastSim1Net) && sim2Net.equals(lastSim2Net)) {
            return; // Unchanged -> zero main-thread wakeup!
        }

        boolean importantChange = (dataSimIndex != lastDataSimIndex) || (dataEnabled != lastDataEnabled)
                || !sim1Net.equals(lastSim1Net) || !sim2Net.equals(lastSim2Net);
        lastSim1Level = sim1Level;
        lastSim2Level = sim2Level;
        lastHasSim2 = hasSim2;
        lastSim1Dbm = sim1Dbm;
        lastSim2Dbm = sim2Dbm;
        lastDataSimIndex = dataSimIndex;
        lastDataEnabled = dataEnabled;
        lastSim1Net = sim1Net;
        lastSim2Net = sim2Net;

        if (importantChange) {
            Log.i(TAG, "Signal: sim1=" + sim1Level + "(" + sim1Net + ") sim2=" + sim2Level
                + "(" + sim2Net + ") dataSim=SIM" + (dataSimIndex + 1) + " dataOn=" + dataEnabled);
        }

        final int f1 = sim1Level, f2 = sim2Level, fd1 = sim1Dbm, fd2 = sim2Dbm, fDataIdx = dataSimIndex;
        final boolean fHas2 = hasSim2, fDataOn = dataEnabled;
        final String fNet1 = sim1Net, fNet2 = sim2Net;
        mainHandler.post(() -> {
            if (!running) return;
            listener.onSignalChanged(f1, f2, fHas2, fd1, fd2, fNet1, fNet2, fDataIdx, fDataOn);
        });
    }

    @SuppressWarnings("MissingPermission")
    private boolean isMobileDataEnabled(TelephonyManager tmData) {
        try {
            if (Settings.Global.getInt(context.getContentResolver(), "mobile_data", 1) == 0) {
                return false;
            }
        } catch (Throwable ignored) {
        }
        try {
            if (tmData != null && Build.VERSION.SDK_INT >= 26) {
                return tmData.isDataEnabled();
            }
        } catch (Throwable ignored) {
        }
        return true;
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
    private String readNetTypeForSub(TelephonyManager tm, SubHolder holder) {
        try {
            if (holder != null && !holder.inService) {
                return "";
            }
            if (holder != null && holder.hasDisplayInfo) {
                int ov = holder.overrideNetType;
                boolean nrAllowed = isNrAllowedOnSub(tm);
                if (nrAllowed && ov == TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_ADVANCED) {
                    return "5G+";
                }
                if (nrAllowed && (ov == TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_NSA
                        || ov == TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_NSA_MMWAVE)) {
                    return "5G";
                }
                if (ov == TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_LTE_CA
                        || ov == TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_LTE_ADVANCED_PRO) {
                    return "4G+";
                }
                String mapped = mapNetworkType(holder.displayNetType, nrAllowed);
                if (!mapped.isEmpty()) return mapped;
            }
            if (holder != null && holder.dataConnNetType != TelephonyManager.NETWORK_TYPE_UNKNOWN) {
                String mapped = mapNetworkType(holder.dataConnNetType, isNrAllowedOnSub(tm));
                if (!mapped.isEmpty()) return mapped;
            }
            return mapNetworkType(tm.getDataNetworkType(), isNrAllowedOnSub(tm));
        } catch (Throwable ignored) {
            return "";
        }
    }

    @SuppressWarnings("MissingPermission")
    private boolean isNrAllowedOnSub(TelephonyManager tm) {
        if (tm == null || Build.VERSION.SDK_INT < 30) return true;
        try {
            if (!sGetAllowedBitmaskChecked) {
                sGetAllowedBitmaskChecked = true;
                try {
                    sGetAllowedBitmaskMethod = TelephonyManager.class.getMethod("getAllowedNetworkTypesBitmask");
                } catch (Throwable ignored) {
                    sGetAllowedBitmaskMethod = null;
                }
            }
            if (sGetAllowedBitmaskMethod != null) {
                Object res = sGetAllowedBitmaskMethod.invoke(tm);
                if (res instanceof Long) {
                    long mask = (Long) res;
                    if (mask > 0L) {
                        return (mask & TelephonyManager.NETWORK_TYPE_BITMASK_NR) != 0L;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return true;
    }

    private String mapNetworkType(int nt, boolean nrAllowed) {
        switch (nt) {
            case TelephonyManager.NETWORK_TYPE_NR:
                return nrAllowed ? "5G" : "4G";
            case 19: // NETWORK_TYPE_LTE_CA
                return "4G+";
            case TelephonyManager.NETWORK_TYPE_LTE:
                return "4G";
            case TelephonyManager.NETWORK_TYPE_HSPAP:
                return "H+";
            case TelephonyManager.NETWORK_TYPE_HSPA:
            case TelephonyManager.NETWORK_TYPE_HSDPA:
            case TelephonyManager.NETWORK_TYPE_HSUPA:
            case TelephonyManager.NETWORK_TYPE_UMTS:
            case TelephonyManager.NETWORK_TYPE_TD_SCDMA:
            case TelephonyManager.NETWORK_TYPE_EVDO_0:
            case TelephonyManager.NETWORK_TYPE_EVDO_A:
            case TelephonyManager.NETWORK_TYPE_EVDO_B:
                return "3G";
            case TelephonyManager.NETWORK_TYPE_EDGE:
                return "E";
            case TelephonyManager.NETWORK_TYPE_GPRS:
            case TelephonyManager.NETWORK_TYPE_GSM:
            case TelephonyManager.NETWORK_TYPE_CDMA:
            case TelephonyManager.NETWORK_TYPE_1xRTT:
                return "2G";
            default:
                return "";
        }
    }
}
