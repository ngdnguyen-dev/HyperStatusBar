package com.hyperstatusbar;

import android.app.Application;
import android.app.KeyguardManager;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Icon;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Parcel;
import android.os.Parcelable;
import android.os.PowerManager;
import android.os.SystemClock;
import android.util.Log;
import android.util.TypedValue;
import android.view.Display;
import android.view.DisplayCutout;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Space;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Core controller running inside com.android.systemui.
 * Mounts cleanly inside FrameLayout id/status_bar_icons (full screen width, bypassing stock
 * cutout_space_view and stock paddings), renders crisp 2-row 4-quadrant layout with hard camera
 * cutout walls, mirrors filtered status icons with zero duplication, and supports instant live reload.
 */
public class StatusBarController {
    private static final String TAG = "HyperStatusBar";
    public static final String ACTION_RELOAD = "com.hyperstatusbar.RELOAD_CONFIG";
    public static final String ACTION_REFRESH_WEATHER = "com.hyperstatusbar.REFRESH_WEATHER";
    public static final String ACTION_PREVIEW_ISLAND = "com.hyperstatusbar.PREVIEW_ISLAND";
    public static final String ACTION_PREVIEW_LANDSCAPE = "com.hyperstatusbar.PREVIEW_LANDSCAPE";
    private static final String SHARED_CONFIG_FILE = "/data/local/tmp/hyperstatusbar_config.json";
    private static final String OVERLAY_TAG = "hyperstatusbar_root_overlay";
    private static final String BATBAR_TAG = "hyperstatusbar_battery_bar";
    private static final String WEATHER_ANIM_TAG = "hyperstatusbar_weather_anim";
    private static final String KEYGUARD_MIRROR_TAG = "hyperstatusbar_keyguard_mirror";

    private final Application app;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Handler bgHandler;
    private Config cfg;

    private ViewGroup statusBarRoot;
    private FrameLayout statusBarIconsFrame; // id/status_bar_icons (full width FrameLayout!)
    private ViewGroup statusBarContents;     // id/status_bar_contents (hidden cleanly when active)
    private ViewGroup keyguardStatusBar;     // MiuiKeyguardStatusBarView (Lockscreen + Notification Shade transition)
    private View keyguardStatusBarContent;   // id/keyguard_status_bar_content
    private TextView keyguardTintSource;     // carrier/clock TextView inside keyguard bar for accurate adaptive tint
    private View keyguardStockBattery;       // id/battery inside keyguard bar for lockscreen/shade battery tint
    private KeyguardMirrorView keyguardMirrorView;
    private View controlCenterFakeBar;       // ControlCenterFakeStatusIcons (id/normal_fake_control_center_status_bar)
    private View controlCenterStockBar;      // ControlCenterStatusBarIcon (id/normal_control_center_status_bar)
    private View navBarRoot;                 // NavigationBar0 root view (com.android.systemui)
    private final List<View> navBarHandles = new ArrayList<>(); // All id/home_handle (NavigationHandle) views (portrait + landscape)
    private boolean navBarPreDrawHooked = false;
    private boolean navBarLayoutHooked = false;
    private boolean navBarHandlesModified = false;
    private boolean navBarInsetsModified = false;
    private boolean navBarInsetSyncPosted = false;
    private Insets savedNavBarInsetSize = null;
    private boolean navBarReflectSearched = false;
    private Field lpProvidedInsetsField = null;
    private Field lpParamsForRotationField = null;
    private Method ifpGetTypeMethod = null;
    private Method ifpGetInsetsSizeMethod = null;
    private Method ifpSetInsetsSizeMethod = null;
    private Field ifpInsetsSizeField = null;
    private Parcelable.Creator<?> ifpCreator = null;
    private Method wmgUpdateViewLayoutMethod = null;
    private Object wmgInstance = null;
    private View ccStockStatusIcons;         // id/statusIcons inside normal_control_center_status_bar
    private View ccIosRotIcon;               // com.kashi.ios.IosRotIcon sibling (same row as status icons)
    private View ccIosSimLine1;              // upper com.kashi.ios.IosSimLine sibling (fades smoothly on open/close)
    private View ccIosSimLine2;              // lower com.kashi.ios.IosSimLine sibling (same row as status icons)
    private View ccIosBatteryView;           // com.kashi.ios.IosBatteryView sibling (fades smoothly on open/close)
    private boolean ccStockWasForcedHidden = false;
    private int lastCcHeaderChildCount = -1;
    private final int[] tmpAnchorLoc = new int[2];
    private final int[] tmpIconLoc = new int[2];
    private ViewTreeObserver.OnPreDrawListener ccStockPreDrawListener;
    private boolean ccStockListenerPromoted = false;
    private float lastSmartCcAnchorCenterY = Float.NaN;
    private long lastKeyguardMirrorInvalidateMs = 0L;
    private PowerManager powerManager;
    private boolean cachedInteractive = true;
    private float cachedDensity = 0f;
    private int watcherTickCount = 0;
    private boolean vtoReflectSearched = false;
    private Field vtoPreDrawField = null;
    private Field cowaDataField = null;
    private int lastWrappedIosListenerCount = 0;
    private boolean iosGuardScanPosted = false;
    private boolean occludedByControlCenter = false;
    private int[] origKeyguardPad = null;
    private int origKeyguardHeight = -1;
    private boolean statusBarPreDrawHooked = false;
    private boolean keyguardPreDrawHooked = false;
    private boolean ccFakePreDrawHooked = false;
    private boolean ccStockPreDrawHooked = false;

    private int originalStatusBarHeight = -1;
    private int[] origRootPad = null;
    private int[] origIconsPad = null;
    private int[] origParentPad = null;
    private boolean loggedBounds = false;
    private boolean screenOn = true;
    private boolean immersivePaused = false;
    private int hiddenTickCount = 0;

    // Reflection method caches (populated once per View class -> zero reflection overhead!)
    private final Map<Class<?>, Method> slotMethodCache = new HashMap<>();
    private final Map<Class<?>, Method> visStateMethodCache = new HashMap<>();
    private final Map<Class<?>, Method> setVisStateMethodCache = new HashMap<>();
    private final Map<Class<?>, Method> getStatusBarIconMethodCache = new HashMap<>();
    private Field statusBarIconVisibleField = null;
    private boolean statusBarIconVisibleFieldSearched = false;
    private final Set<String> activeSlotsBeforeIsland = new HashSet<>();
    private ViewGroup notifIconContainer = null;
    private boolean notifIslandReflectSearched = false;
    private Field notifInjectField = null;
    private Field notifInjectMonitorField = null;
    private Field notifMonitorShowingField = null;
    private Field notifMonitorWidthField = null;
    private Field notifActualLayoutWidthField = null;
    private Method notifResetStatesMethod = null;
    private Method notifCalcXMethod = null;
    private Method notifApplyStatesMethod = null;
    private String lastNotifStyleSig = "";

    private LinearLayout hyperRoot;
    private LinearLayout leftCol, rightCol;
    private LinearLayout topLeftBox, bottomLeftBox, centerBox, topRightBox, bottomRightBox;
    private LinearLayout filteredStatusIconsBox;
    private LinearLayout filteredNotifIconsBox;
    private volatile int btApiBatteryLevel = -1;
    private String lastLoggedBtBatSig = "";
    private Field statusBarIconIconField = null;
    private boolean statusBarIconIconFieldSearched = false;
    private Method btDevIsConnectedMethod = null;
    private Method btDevGetBatteryMethod = null;
    private boolean btReflectSearched = false;
    private View stockFullscreenNotifArea;
    private ViewGroup fullscreenNotifContainer;
    private String lastNotifIconsSignature = "";
    private boolean useColumnDualRow = false;
    private int leftCollapseState = -1;  // 0=both, 1=topOnly, 2=bottomOnly
    private int rightCollapseState = -1; // 0=both, 1=topOnly, 2=bottomOnly
    private boolean notifHierarchyHooked = false;
    private ViewTreeObserver.OnPreDrawListener pendingFlipListener = null;
    private ViewTreeObserver.OnPreDrawListener pendingLeftCollapseListener = null;
    private ViewTreeObserver.OnPreDrawListener pendingRightCollapseListener = null;
    private ViewTreeObserver.OnPreDrawListener pendingLeft3CollapseListener = null;
    private ViewTreeObserver.OnPreDrawListener pendingRight3CollapseListener = null;
    private long flipAnimEndUptimeMs = 0L;
    private long lastIslandSteadyCheckMs = 0L;
    private static final DecelerateInterpolator COLLAPSE_INTERP = new DecelerateInterpolator(1.8f);
    private static final PathInterpolator FLUID_SPRING = new PathInterpolator(0.22f, 1.0f, 0.36f, 1.0f);
    private static final PathInterpolator SOFT_EASE = new PathInterpolator(0.25f, 0.90f, 0.30f, 1.0f);

    // Dynamic Island live detection & 3-row compact mode
    private View dynamicIslandRoot;
    private boolean dynamicIslandHooked = false;
    private Field batIslandShowingField = null;
    private Field batStoreIslandShowingField = null;
    private boolean batIslandFieldSearched = false;
    private boolean stockBatteryIslandHooked = false;
    private boolean islandCurrentlyShowing = false;
    private boolean previewIslandForced = false;
    private boolean previewLandscapeForced = false;
    private boolean currentLayoutIsThreeRow = false;
    private boolean currentLayoutIsLandscapeCustom = false;
    private boolean currentLayoutIsLandscapeStock = false;
    private int lastDisplayRotation = -1;
    private int detectedIslandLeftPx = -1;
    private int detectedIslandRightPx = -1;
    private int lastAppliedIslandLeftPx = -1;
    private int lastAppliedIslandRightPx = -1;
    private boolean islandCheckPosted = false;
    private final int[] tmpIslandLoc = new int[2];
    private final int[] tmpIslandBounds = new int[2];
    private final FrameLayout[] left3Wraps = new FrameLayout[3];
    private final FrameLayout[] right3Wraps = new FrameLayout[3];
    private final LinearLayout[] left3Boxes = new LinearLayout[3];
    private final LinearLayout[] right3Boxes = new LinearLayout[3];
    private Space islandCenterSpacer;
    private boolean leftIs3RowActive = false;
    private boolean rightIs3RowActive = false;

    private final Runnable islandCheckTask = new Runnable() {
        @Override
        public void run() {
            islandCheckPosted = false;
            if (!screenOn || !cfg.enabled) return;
            checkDynamicIslandState(true);
        }
    };

    private final Runnable islandCloseDebounceTask = new Runnable() {
        @Override
        public void run() {
            if (!screenOn || !cfg.enabled) return;
            checkDynamicIslandState(false);
        }
    };

    private final Runnable islandIconsPostSyncTask = new Runnable() {
        @Override
        public void run() {
            if (!screenOn || !cfg.enabled || isLandscapeStockMode()) return;
            syncNotifIslandBehavior();
            syncBatteryIslandVisibility();
            syncFilteredNotifIcons();
            syncFilteredStatusIcons();
            syncAutoCollapse(true);
            invalidateKeyguardMirror();
        }
    };

    private StatusBarWidgets widgets;
    private DualSignalView dualSignalView;
    private CustomWifiView customWifiView;
    private CustomBatteryView customBatteryView;
    private StockBatteryMirrorView stockBatteryMirrorView;
    private BatteryBarView batteryBarView;
    private WeatherAnimView weatherAnimView;
    private WeatherSyncManager weatherSyncManager;
    private SignalMonitor signalMonitor;
    private StatusBarGestureHandler gestureHandler;
    private boolean isLandscape = false;
    private boolean statusBarOrientHooked = false;

    // Stock views inside MiuiPhoneStatusBarView
    private View stockClock;
    private View stockNotifArea;
    private ViewGroup stockStatusIcons;
    private View stockBattery;
    private View stockPrivacyArea;

    private final Map<View, ViewGroup> origParents = new HashMap<>();
    private final Map<View, Integer> origIndices = new HashMap<>();
    private final Map<View, ViewGroup.LayoutParams> origLps = new HashMap<>();

    private int lastDetectedTint = 0xFFFFFFFF;
    private int batteryLevel = 100;
    private boolean batteryCharging = false;
    private KeyguardManager keyguardManager;
    private String lastStatusIconsSignature = "";

    private final Runnable watcherTask = new Runnable() {
        @Override
        public void run() {
            if (!screenOn) return;
            cachedInteractive = pollDeviceInteractive();
            if (!cachedInteractive) {
                onScreenOff();
                return;
            }
            try {
                ensureAttached();
                syncGesturePillState();
                watcherTickCount++;
                syncControlCenterOcclusion();
                if (watcherTickCount % 3 == 0) {
                    scheduleIosPluginGuardScan();
                }
                if (cfg.enabled && statusBarRoot != null) {
                    if (isStatusBarHiddenForFullscreen()) {
                        hiddenTickCount++;
                        if (hiddenTickCount >= 2 && !immersivePaused) {
                            enterImmersivePause();
                        }
                        if (immersivePaused) {
                            mainHandler.postDelayed(this, 1500);
                            return;
                        }
                    } else {
                        hiddenTickCount = 0;
                        if (immersivePaused) {
                            exitImmersivePause();
                        }
                    }

                    if (isLandscapeStockMode()) {
                        enforceLandscapeStockBarVisible();
                    } else {
                        enforceZeroHostEdgePadding();
                        enforceStockContentsHidden();
                        syncKeyguardVisibility();
                        syncAdaptiveTint();
                        checkDynamicIslandState(true);
                        syncBatteryIslandVisibility();
                        if (stockBatteryMirrorView != null && "default".equals(activeCfg().batteryIconStyle)) {
                            syncStockBatterySource();
                            if (stockBatteryMirrorView.refreshIfChanged()) {
                                invalidateKeyguardMirror();
                            }
                        }
                        syncNotifIslandBehavior();
                        syncFilteredNotifIcons();
                        syncFilteredStatusIcons();
                        syncAutoCollapse(true);
                        ensureSlotsAtRestPositionIfIdle();
                    }
                }
            } catch (Throwable t) {
                Log.w(TAG, "Watcher error: " + t.getMessage());
            }
            if (screenOn) {
                mainHandler.postDelayed(this, 1000);
            }
        }
    };

    private final Runnable resumeVisualAnimTask = new Runnable() {
        @Override
        public void run() {
            if (!screenOn || immersivePaused || occludedByControlCenter) return;
            if (batteryBarView != null) batteryBarView.setScreenOn(true);
            if (weatherAnimView != null) weatherAnimView.setScreenOn(true);
            invalidateKeyguardMirror();
        }
    };

    public StatusBarController(Application app, String initialConfigJson) {
        this.app = app;
        this.cfg = Config.fromJson(initialConfigJson);
        this.keyguardManager = (KeyguardManager) app.getSystemService(Context.KEYGUARD_SERVICE);
        this.powerManager = (PowerManager) app.getSystemService(Context.POWER_SERVICE);
        this.cachedDensity = app.getResources().getDisplayMetrics().density;
        this.cachedInteractive = pollDeviceInteractive();
        this.screenOn = this.cachedInteractive;

        HandlerThread ht = new HandlerThread("HyperSB-IO", android.os.Process.THREAD_PRIORITY_BACKGROUND);
        ht.start();
        this.bgHandler = new Handler(ht.getLooper());
    }

    public void start() {
        registerReceivers();
        mainHandler.post(() -> {
            widgets = new StatusBarWidgets(app, mainHandler, bgHandler);
            widgets.setOnVisualUpdate(() -> {
                syncAutoCollapse(true);
                invalidateKeyguardMirror();
            });
            widgets.clockView.setOnFrameCallback(this::invalidateKeyguardMirrorThrottled);
            dualSignalView = new DualSignalView(app);
            customWifiView = new CustomWifiView(app);
            customWifiView.setOnVisualUpdate(() -> {
                if (dualSignalView != null) {
                    dualSignalView.setWifiConnected(customWifiView.isWifiConnected());
                }
                syncAutoCollapse(true);
                invalidateKeyguardMirror();
            });
            customBatteryView = new CustomBatteryView(app);
            stockBatteryMirrorView = new StockBatteryMirrorView(app);
            batteryBarView = new BatteryBarView(app);
            batteryBarView.setOnFrameCallback(this::invalidateKeyguardMirrorThrottled);
            weatherAnimView = new WeatherAnimView(app, mainHandler, bgHandler);
            weatherAnimView.setOnFrameCallback(this::invalidateKeyguardMirrorThrottled);
            weatherSyncManager = new WeatherSyncManager(app, mainHandler, bgHandler, data -> {
                if (widgets != null) widgets.setLiveWeather(data);
                if (weatherAnimView != null) weatherAnimView.setLiveWeather(data.conditionType, data.isNight);
                syncAutoCollapse(true);
                invalidateKeyguardMirror();
            });
            filteredStatusIconsBox = makeRowBox(Gravity.CENTER_VERTICAL);
            filteredStatusIconsBox.setClipChildren(false);
            filteredStatusIconsBox.setClipToPadding(false);
            filteredNotifIconsBox = makeRowBox(Gravity.CENTER_VERTICAL);
            filteredNotifIconsBox.setClipChildren(false);
            filteredNotifIconsBox.setClipToPadding(false);
            signalMonitor = new SignalMonitor(app, mainHandler, bgHandler,
                (s1, s2, has2, d1, d2, net1, net2, dataIdx, dataOn) -> {
                    dualSignalView.updateSignal(s1, s2, has2, d1, d2, net1, net2, dataIdx, dataOn);
                    invalidateKeyguardMirror();
                });
            gestureHandler = new StatusBarGestureHandler(app, mainHandler);
            gestureHandler.applyConfig(cfg);
            widgets.start();
            weatherSyncManager.applyConfig(cfg);
            weatherSyncManager.start();
            signalMonitor.start();
            customWifiView.startMonitoring(mainHandler, bgHandler);
            ensureAttached();
            if (!screenOn) {
                onScreenOff();
            } else {
                mainHandler.postDelayed(watcherTask, 1000);
            }
        });
    }

    private void registerReceivers() {
        IntentFilter reloadFilter = new IntentFilter(ACTION_RELOAD);
        reloadFilter.addAction(ACTION_REFRESH_WEATHER);
        reloadFilter.addAction(ACTION_PREVIEW_ISLAND);
        reloadFilter.addAction(ACTION_PREVIEW_LANDSCAPE);
        BroadcastReceiver reloadReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (intent != null && ACTION_REFRESH_WEATHER.equals(intent.getAction())) {
                    if (weatherSyncManager != null) weatherSyncManager.forceRefreshNow();
                    return;
                }
                if (intent != null && ACTION_PREVIEW_ISLAND.equals(intent.getAction())) {
                    boolean force = intent.getBooleanExtra("enabled", !previewIslandForced);
                    mainHandler.post(() -> {
                        previewIslandForced = force;
                        if (force) previewLandscapeForced = false;
                        Log.i(TAG, "Dynamic Island 3-row preview forced=" + previewIslandForced);
                        transitionToCurrentLayoutAnimated(cfg.islandAnimEnabled);
                    });
                    return;
                }
                if (intent != null && ACTION_PREVIEW_LANDSCAPE.equals(intent.getAction())) {
                    boolean force = intent.getBooleanExtra("enabled", !previewLandscapeForced);
                    mainHandler.post(() -> {
                        previewLandscapeForced = force;
                        if (force) previewIslandForced = false;
                        Log.i(TAG, "Landscape custom preview forced=" + previewLandscapeForced);
                        applyAll();
                    });
                    return;
                }
                String json = null;
                String b64 = intent.getStringExtra("config_b64");
                if (b64 != null && !b64.isEmpty()) {
                    try {
                        byte[] raw = android.util.Base64.decode(b64, android.util.Base64.DEFAULT);
                        json = new String(raw, java.nio.charset.StandardCharsets.UTF_8);
                    } catch (Throwable ignored) {
                    }
                }
                if (json == null || json.isEmpty()) {
                    json = intent.getStringExtra("config_json");
                }
                if (json == null || json.isEmpty()) {
                    String path = intent.getStringExtra("config_path");
                    json = readFileText(path != null && !path.isEmpty() ? path : SHARED_CONFIG_FILE);
                }
                String miuiLoc = intent.getStringExtra("miui_loc");
                if (miuiLoc != null && !miuiLoc.isEmpty() && weatherSyncManager != null) {
                    weatherSyncManager.setBootFallbackLocationJson(miuiLoc);
                }
                if (intent.hasExtra("preview_island")) {
                    previewIslandForced = intent.getBooleanExtra("preview_island", false);
                }
                if (json != null && !json.isEmpty()) {
                    Log.i(TAG, "Live config reload (" + json.length() + " bytes)");
                    cfg = Config.fromJson(json);
                    boolean demoClock = intent.getBooleanExtra("demo_clock", false);
                    boolean refreshWeather = intent.getBooleanExtra("refresh_weather", false);
                    mainHandler.post(() -> {
                        applyAll();
                        if (demoClock && widgets != null) {
                            widgets.triggerClockDemoAnim();
                        }
                        if (refreshWeather && weatherSyncManager != null) {
                            weatherSyncManager.forceRefreshNow();
                        }
                    });
                }
            }
        };
        try {
            app.registerReceiver(reloadReceiver, reloadFilter, Context.RECEIVER_EXPORTED);
        } catch (Throwable t) {
            app.registerReceiver(reloadReceiver, reloadFilter);
        }

        IntentFilter batFilter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        BroadcastReceiver batReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                int lv = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                int sc = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                int st = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
                int temp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0);
                int volt = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0);
                if (lv >= 0 && sc > 0) batteryLevel = (lv * 100) / sc;
                batteryCharging = (st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL);
                if (widgets != null) widgets.setBatteryTelemetry(batteryCharging, temp, volt);
                if (customBatteryView != null) customBatteryView.updateBattery(batteryLevel, batteryCharging);
                if (batteryBarView != null) batteryBarView.updateBattery(batteryLevel, batteryCharging);
                if (screenOn) {
                    if (stockBatteryMirrorView != null) {
                        mainHandler.postDelayed(() -> {
                            if (!screenOn) return;
                            stockBatteryMirrorView.refresh();
                            invalidateKeyguardMirror();
                        }, 120);
                    }
                    invalidateKeyguardMirror();
                }
            }
        };
        Intent sticky = app.registerReceiver(batReceiver, batFilter);
        if (sticky != null) batReceiver.onReceive(app, sticky);

        // Zero-drain Screen-Off pause + Zero-lag staggered Screen-On resume + instant lock/unlock sync
        IntentFilter kgFilter = new IntentFilter();
        kgFilter.addAction(Intent.ACTION_USER_PRESENT);
        kgFilter.addAction(Intent.ACTION_SCREEN_ON);
        kgFilter.addAction(Intent.ACTION_SCREEN_OFF);
        app.registerReceiver(new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                String act = intent != null ? intent.getAction() : null;
                if (Intent.ACTION_SCREEN_OFF.equals(act)) {
                    mainHandler.post(() -> onScreenOff());
                } else if (Intent.ACTION_SCREEN_ON.equals(act)) {
                    mainHandler.post(() -> onScreenOn());
                } else if (Intent.ACTION_USER_PRESENT.equals(act)) {
                    mainHandler.post(() -> {
                        syncKeyguardVisibility();
                        syncAdaptiveTint();
                        syncStockBatterySource();
                        invalidateKeyguardMirror();
                    });
                }
            }
        }, kgFilter);

        // Event-driven Bluetooth device battery listener (0% background polling!)
        try {
            IntentFilter btFilter = new IntentFilter();
            btFilter.addAction("android.bluetooth.device.action.BATTERY_LEVEL_CHANGED");
            btFilter.addAction(BluetoothDevice.ACTION_ACL_CONNECTED);
            btFilter.addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED);
            btFilter.addAction(BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED);
            btFilter.addAction(BluetoothAdapter.ACTION_STATE_CHANGED);
            btFilter.addAction("android.bluetooth.headset.profile.action.CONNECTION_STATE_CHANGED");
            BroadcastReceiver btReceiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    if (intent == null) return;
                    String act = intent.getAction();
                    if ("android.bluetooth.device.action.BATTERY_LEVEL_CHANGED".equals(act)) {
                        int lvl = intent.getIntExtra("android.bluetooth.device.extra.BATTERY_LEVEL", -1);
                        if (lvl >= 0 && lvl <= 100 && lvl != btApiBatteryLevel) {
                            btApiBatteryLevel = lvl;
                            mainHandler.post(() -> syncFilteredStatusIcons());
                        }
                    }
                    pollBtBatteryAsync(180L);
                }
            };
            if (Build.VERSION.SDK_INT >= 33) {
                app.registerReceiver(btReceiver, btFilter, Context.RECEIVER_EXPORTED);
            } else {
                app.registerReceiver(btReceiver, btFilter);
            }
            pollBtBatteryAsync(400L);
        } catch (Throwable ignored) {
        }
    }

    private final Runnable btBatteryPollTask = this::pollBtBatteryOffMainThread;

    private void pollBtBatteryAsync(long delayMs) {
        if (bgHandler == null) return;
        bgHandler.removeCallbacks(btBatteryPollTask);
        bgHandler.postDelayed(btBatteryPollTask, Math.max(0L, delayMs));
    }

    @SuppressWarnings({"MissingPermission", "deprecation"})
    private void pollBtBatteryOffMainThread() {
        int foundLevel = -1;
        try {
            BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
            if (adapter != null && adapter.isEnabled()) {
                if (!btReflectSearched) {
                    btReflectSearched = true;
                    try { btDevIsConnectedMethod = BluetoothDevice.class.getMethod("isConnected"); } catch (Throwable ignored) {}
                    try { btDevGetBatteryMethod = BluetoothDevice.class.getMethod("getBatteryLevel"); } catch (Throwable ignored) {}
                }
                java.util.Set<BluetoothDevice> bonded = adapter.getBondedDevices();
                if (bonded != null && btDevIsConnectedMethod != null && btDevGetBatteryMethod != null) {
                    for (BluetoothDevice dev : bonded) {
                        if (dev == null) continue;
                        try {
                            Object conn = btDevIsConnectedMethod.invoke(dev);
                            if (!(conn instanceof Boolean) || !((Boolean) conn)) continue;
                            Object lvlObj = btDevGetBatteryMethod.invoke(dev);
                            if (lvlObj instanceof Integer) {
                                int lvl = (Integer) lvlObj;
                                if (lvl >= 0 && lvl <= 100) {
                                    foundLevel = lvl;
                                    break;
                                }
                            }
                        } catch (Throwable ignored) {
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        if (foundLevel != btApiBatteryLevel) {
            btApiBatteryLevel = foundLevel;
            mainHandler.post(() -> syncFilteredStatusIcons());
        }
    }

    private boolean isStatusBarHiddenForFullscreen() {
        if (statusBarRoot == null) return false;
        boolean sbHidden = !statusBarRoot.isShown()
            || statusBarRoot.getWindowVisibility() != View.VISIBLE
            || statusBarRoot.getVisibility() != View.VISIBLE;
        if (!sbHidden) return false;
        if (isKeyguardBarVisible()) return false;
        if (controlCenterStockBar != null && controlCenterStockBar.getParent() instanceof View
                && ((View) controlCenterStockBar.getParent()).getVisibility() == View.VISIBLE) {
            return false;
        }
        return true;
    }

    private void enterImmersivePause() {
        if (immersivePaused) return;
        immersivePaused = true;
        mainHandler.removeCallbacks(resumeVisualAnimTask);
        if (widgets != null) {
            widgets.pauseForScreenOff();
            if (widgets.clockView != null) widgets.clockView.cancelRunningAnimations();
        }
        if (weatherSyncManager != null) weatherSyncManager.pauseForScreenOff();
        if (signalMonitor != null) signalMonitor.pauseForScreenOff();
        if (weatherAnimView != null) weatherAnimView.setScreenOn(false);
        if (batteryBarView != null) batteryBarView.setScreenOn(false);
    }

    private void exitImmersivePause() {
        if (!immersivePaused) return;
        immersivePaused = false;
        hiddenTickCount = 0;
        if (!screenOn) return;
        if (widgets != null) widgets.resumeForScreenOn();
        if (weatherSyncManager != null) weatherSyncManager.resumeForScreenOn();
        if (stockBatteryMirrorView != null) stockBatteryMirrorView.refresh();
        mainHandler.postDelayed(resumeVisualAnimTask, 120L);
        if (signalMonitor != null) signalMonitor.resumeForScreenOn(200L);
        if (customWifiView != null) customWifiView.pollWifiAsync();
    }

    private void onScreenOff() {
        screenOn = false;
        cachedInteractive = false;
        immersivePaused = false;
        occludedByControlCenter = false;
        hiddenTickCount = 0;
        mainHandler.removeCallbacks(watcherTask);
        mainHandler.removeCallbacks(resumeVisualAnimTask);
        mainHandler.removeCallbacks(islandCheckTask);
        mainHandler.removeCallbacks(islandCloseDebounceTask);
        mainHandler.removeCallbacks(islandIconsPostSyncTask);
        islandCheckPosted = false;
        if (widgets != null) {
            widgets.pauseForScreenOff();
            if (widgets.clockView != null) widgets.clockView.cancelRunningAnimations();
        }
        if (weatherSyncManager != null) weatherSyncManager.pauseForScreenOff();
        if (signalMonitor != null) signalMonitor.pauseForScreenOff();
        if (weatherAnimView != null) weatherAnimView.setScreenOn(false);
        if (batteryBarView != null) batteryBarView.setScreenOn(false);
        if (!cfg.showOnLockscreen) {
            restoreKeyguardStockContent();
        }
    }

    private void onScreenOn() {
        screenOn = true;
        cachedInteractive = true;
        immersivePaused = false;
        hiddenTickCount = 0;
        mainHandler.removeCallbacks(watcherTask);
        mainHandler.removeCallbacks(resumeVisualAnimTask);
        mainHandler.removeCallbacks(islandCheckTask);
        mainHandler.removeCallbacks(islandCloseDebounceTask);
        mainHandler.removeCallbacks(islandIconsPostSyncTask);
        islandCheckPosted = false;

        // Step 1 (T+0ms, <0.3ms): instant lockscreen bar sync & clock refresh so wake frame is crisp with 0 jank
        syncKeyguardVisibility();
        syncAdaptiveTint();
        syncStockBatterySource();
        if (stockBatteryMirrorView != null) stockBatteryMirrorView.refresh();
        if (widgets != null) widgets.resumeForScreenOn();
        invalidateKeyguardMirror();

        // Step 2 (T+140ms): resume charging pulse / weather animations past initial 120Hz wake frames
        mainHandler.postDelayed(resumeVisualAnimTask, 140L);

        // Step 3 (T+260ms): resume off-main-thread telephony, wifi & weather sync past unlock burst
        if (signalMonitor != null) signalMonitor.resumeForScreenOn(260L);
        if (weatherSyncManager != null) weatherSyncManager.resumeForScreenOn();
        if (customWifiView != null) {
            mainHandler.postDelayed(() -> {
                if (screenOn && !immersivePaused) customWifiView.pollWifiAsync();
            }, 260L);
        }

        // Step 4 (T+400ms): resume lightweight 1s watcher
        mainHandler.postDelayed(watcherTask, 400L);
    }

    private boolean isOnLockscreen() {
        boolean kmLocked = keyguardManager != null && keyguardManager.isKeyguardLocked();
        return kmLocked || isKeyguardBarVisible();
    }

    private boolean shouldMirrorKeyguard() {
        return cfg.enabled && cfg.showOnLockscreen;
    }

    private boolean isKeyguardBarVisible() {
        return keyguardStatusBar != null
            && keyguardStatusBar.isAttachedToWindow()
            && keyguardStatusBar.getVisibility() == View.VISIBLE
            && keyguardStatusBar.getAlpha() > 0.01f;
    }

    private boolean pollDeviceInteractive() {
        try {
            return powerManager == null || powerManager.isInteractive();
        } catch (Throwable ignored) {
            return true;
        }
    }

    /** Zero-IPC cached check safe to call from high-frequency onPreDraw() listeners! */
    private boolean isDeviceInteractive() {
        return cachedInteractive;
    }

    private void invalidateKeyguardMirror() {
        if (keyguardMirrorView != null && shouldMirrorKeyguard() && isKeyguardBarVisible()) {
            lastKeyguardMirrorInvalidateMs = SystemClock.uptimeMillis();
            keyguardMirrorView.invalidate();
        }
    }

    /** Caps continuous lockscreen mirror repaints (weather / charging / rolling clock) to 20fps on 1220x2712 NotificationShade. */
    private void invalidateKeyguardMirrorThrottled() {
        if (keyguardMirrorView == null || !shouldMirrorKeyguard() || !isKeyguardBarVisible()) return;
        long now = SystemClock.uptimeMillis();
        if (now - lastKeyguardMirrorInvalidateMs < 50L) return;
        lastKeyguardMirrorInvalidateMs = now;
        keyguardMirrorView.invalidate();
    }

    private void enforceStockContentsHidden() {
        if (!cfg.enabled) return;
        if (statusBarContents != null) {
            if (statusBarContents.getVisibility() != View.INVISIBLE) {
                statusBarContents.setVisibility(View.INVISIBLE);
            }
            if (statusBarContents.getAlpha() != 0f) {
                statusBarContents.setAlpha(0f);
            }
        }
        if (shouldMirrorKeyguard() && keyguardStatusBar != null) {
            for (int i = 0; i < keyguardStatusBar.getChildCount(); i++) {
                View ch = keyguardStatusBar.getChildAt(i);
                if (ch == null || ch == keyguardMirrorView) continue;
                if (ch.getVisibility() != View.INVISIBLE) {
                    ch.setVisibility(View.INVISIBLE);
                }
                if (ch.getAlpha() != 0f) {
                    ch.setAlpha(0f);
                }
            }
        }
        enforceControlCenterFakeHidden();
    }

    private void enforceControlCenterFakeHidden() {
        String mode = cfg.controlCenterBarMode != null ? cfg.controlCenterBarMode : "smart";
        boolean hideFake = cfg.enabled && !"off".equals(mode);
        applyViewHiddenState(controlCenterFakeBar, hideFake);

        if (controlCenterStockBar != null) {
            if (!cfg.enabled || "off".equals(mode) || "hide_fake".equals(mode)) {
                ccStockWasForcedHidden = false;
                restoreTargetView(controlCenterStockBar);
                restoreSmartCcChildren(controlCenterStockBar);
            } else if ("hide_all".equals(mode)) {
                ccStockWasForcedHidden = true;
                applyViewHiddenState(controlCenterStockBar, true);
            } else {
                // "smart": NEVER force visibility/alpha back to 1 when HyperOS is closing Control Center!
                // Only restore once if switching away from "hide_all", then follow iOS header fade & Y anchor.
                if (ccStockWasForcedHidden) {
                    ccStockWasForcedHidden = false;
                    restoreTargetView(controlCenterStockBar);
                }
                updateSmartCcBarState();
            }
        }
    }

    private void discoverCcIosAnchors(View ccStock) {
        ccIosRotIcon = null;
        ccIosSimLine1 = null;
        ccIosSimLine2 = null;
        ccIosBatteryView = null;
        if (ccStock == null || !(ccStock.getParent() instanceof ViewGroup)) return;
        ViewGroup header = (ViewGroup) ccStock.getParent();
        lastCcHeaderChildCount = header.getChildCount();
        View sim1 = null;
        View sim2 = null;
        for (int i = 0; i < header.getChildCount(); i++) {
            View ch = header.getChildAt(i);
            if (ch == null) continue;
            String cls = ch.getClass().getName();
            if (cls.contains("IosRotIcon")) {
                ccIosRotIcon = ch;
            } else if (cls.contains("IosBatteryView")) {
                ccIosBatteryView = ch;
            } else if (cls.contains("IosSimLine")) {
                if (sim1 == null) sim1 = ch;
                else sim2 = ch;
            }
        }
        if (sim1 != null && sim2 != null) {
            if (sim2.getY() >= sim1.getY()) {
                ccIosSimLine1 = sim1;
                ccIosSimLine2 = sim2;
            } else {
                ccIosSimLine1 = sim2;
                ccIosSimLine2 = sim1;
            }
        } else {
            ccIosSimLine1 = sim1;
            ccIosSimLine2 = sim1;
        }
    }

    private float getEffectiveViewAlpha(View v) {
        if (v == null || !v.isAttachedToWindow() || v.getVisibility() != View.VISIBLE) return 0f;
        float a = v.getAlpha();
        try {
            a *= v.getTransitionAlpha();
        } catch (Throwable ignored) {
        }
        return a;
    }

    /** Computes exact fade alpha matching iOS Control Center open/close (SimLine & Battery fade immediately on swipe-up!). */
    private float computeCcSmartAlpha() {
        float minAlpha = 1f;
        boolean foundRef = false;
        View[] refs = {ccIosBatteryView, ccIosSimLine2, ccIosSimLine1, ccIosRotIcon};
        for (View ref : refs) {
            if (ref == null || !ref.isAttachedToWindow()) continue;
            foundRef = true;
            float a = getEffectiveViewAlpha(ref);
            if (a < minAlpha) minAlpha = a;
        }
        if (!foundRef) return -1f; // No iOS plugin refs -> let HyperOS handle alpha natively
        return minAlpha;
    }

    private View pickCcSyncAnchor() {
        if (ccIosRotIcon != null && ccIosRotIcon.isAttachedToWindow()
                && ccIosRotIcon.getVisibility() == View.VISIBLE && ccIosRotIcon.getHeight() > 0) {
            return ccIosRotIcon;
        }
        if (ccIosSimLine2 != null && ccIosSimLine2.isAttachedToWindow()
                && ccIosSimLine2.getVisibility() == View.VISIBLE && ccIosSimLine2.getHeight() > 0) {
            return ccIosSimLine2;
        }
        if (ccIosBatteryView != null && ccIosBatteryView.isAttachedToWindow()
                && ccIosBatteryView.getVisibility() == View.VISIBLE && ccIosBatteryView.getHeight() > 0) {
            return ccIosBatteryView;
        }
        return null;
    }

    private View findVisibleCcSampleIcon() {
        if (ccStockStatusIcons instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) ccStockStatusIcons;
            for (int i = 0; i < vg.getChildCount(); i++) {
                View ch = vg.getChildAt(i);
                if (ch == null || ch.getVisibility() != View.VISIBLE || ch.getAlpha() <= 0.05f) continue;
                if (ch.getWidth() <= 0 || ch.getHeight() <= 0) continue;
                String cls = ch.getClass().getName();
                if (cls.contains("BatteryMeterView") || cls.contains("ModernStatusBarMobileView")
                    || cls.contains("StatusBarMobileView") || cls.contains("StackedMobile")) continue;
                if (cls.contains("StatusBarIconView") && !isStatusIconActive(ch)) continue;
                return ch;
            }
        }
        return ccStockStatusIcons != null ? ccStockStatusIcons : controlCenterStockBar;
    }

    private void syncControlCenterOcclusion() {
        boolean covered = false;
        if (screenOn && !immersivePaused && controlCenterStockBar != null && controlCenterStockBar.getParent() instanceof View) {
            View header = (View) controlCenterStockBar.getParent();
            covered = header.getVisibility() == View.VISIBLE && header.isShown() && header.getAlpha() > 0.75f;
        }
        if (covered == occludedByControlCenter) return;
        occludedByControlCenter = covered;
        if (covered) {
            if (weatherAnimView != null) weatherAnimView.setScreenOn(false);
            if (batteryBarView != null) batteryBarView.setScreenOn(false);
        } else if (screenOn && !immersivePaused) {
            if (weatherAnimView != null) weatherAnimView.setScreenOn(true);
            if (batteryBarView != null) batteryBarView.setScreenOn(true);
        }
    }

    private void updateSmartCcBarState() {
        if (controlCenterStockBar == null) return;
        if (!screenOn || !isDeviceInteractive()) return;
        syncControlCenterOcclusion();
        // Fast early-exit when Control Center header is closed/invisible (saves CPU on Home/Apps/Lockscreen!)
        if (controlCenterStockBar.getParent() instanceof View) {
            View header = (View) controlCenterStockBar.getParent();
            if (header.getVisibility() != View.VISIBLE || !header.isShown() || header.getAlpha() <= 0.005f) {
                lastSmartCcAnchorCenterY = Float.NaN;
                return;
            }
        }
        muteSmartCcDuplicateChildren(controlCenterStockBar);

        if (controlCenterStockBar.getParent() instanceof ViewGroup) {
            int cnt = ((ViewGroup) controlCenterStockBar.getParent()).getChildCount();
            if (cnt != lastCcHeaderChildCount) {
                discoverCcIosAnchors(controlCenterStockBar);
                scheduleIosPluginGuardScan();
                if (!ccStockListenerPromoted && (ccIosRotIcon != null || ccIosSimLine2 != null || ccIosBatteryView != null)) {
                    promoteCcStockPreDrawListener();
                }
            }
        }

        float smartAlpha = computeCcSmartAlpha();
        if (smartAlpha >= 0f) {
            if (Math.abs(controlCenterStockBar.getAlpha() - smartAlpha) > 0.01f) {
                controlCenterStockBar.setAlpha(smartAlpha);
            }
            if (smartAlpha <= 0.01f) {
                lastSmartCcAnchorCenterY = Float.NaN;
                return; // Closed or faded out -> stay completely invisible, zero hang!
            }
        }

        View anchor = pickCcSyncAnchor();
        if (anchor != null) {
            if (controlCenterStockBar.getScaleX() != 1f) controlCenterStockBar.setScaleX(1f);
            if (controlCenterStockBar.getScaleY() != 1f) controlCenterStockBar.setScaleY(1f);

            anchor.getLocationOnScreen(tmpAnchorLoc);
            float anchorCenterY = tmpAnchorLoc[1] + anchor.getHeight() * 0.5f;
            if (anchor == ccIosBatteryView) {
                anchorCenterY += anchor.getHeight() * 0.95f;
            }
            View sampleIcon = findVisibleCcSampleIcon();
            if (sampleIcon != null && sampleIcon.getHeight() > 0) {
                sampleIcon.getLocationOnScreen(tmpIconLoc);
                float iconCenterY = tmpIconLoc[1] + sampleIcon.getHeight() * 0.5f;
                float deltaY = anchorCenterY - iconCenterY;
                boolean anchorMoved = Float.isNaN(lastSmartCcAnchorCenterY)
                    || Math.abs(anchorCenterY - lastSmartCcAnchorCenterY) > 1.2f;
                // 1.5px deadzone prevents subpixel ping-pong loop against ios_plugin_mod!
                if (Math.abs(deltaY) > 1.5f && (anchorMoved || Math.abs(deltaY) > 3.0f)) {
                    lastSmartCcAnchorCenterY = anchorCenterY;
                    controlCenterStockBar.setTranslationY(controlCenterStockBar.getTranslationY() + deltaY);
                }
            }
        } else if (controlCenterStockBar.getTranslationY() < -0.5f) {
            lastSmartCcAnchorCenterY = Float.NaN;
            controlCenterStockBar.setTranslationY(0f);
        }
    }

    /** Re-registers our PreDraw listener after iOS Control Center plugin views appear so we always run LAST. */
    private void promoteCcStockPreDrawListener() {
        if (controlCenterStockBar == null || ccStockPreDrawListener == null) return;
        ccStockListenerPromoted = true;
        mainHandler.post(() -> {
            if (controlCenterStockBar == null || !controlCenterStockBar.isAttachedToWindow()) return;
            ViewTreeObserver vto = controlCenterStockBar.getViewTreeObserver();
            if (vto.isAlive()) {
                vto.removeOnPreDrawListener(ccStockPreDrawListener);
                vto.addOnPreDrawListener(ccStockPreDrawListener);
            }
        });
    }

    private void muteSmartCcDuplicateChildren(View root) {
        if (!(root instanceof ViewGroup)) return;
        ViewGroup vg = (ViewGroup) root;
        for (int i = 0; i < vg.getChildCount(); i++) {
            View ch = vg.getChildAt(i);
            if (ch == null) continue;
            String cls = ch.getClass().getName();
            if (cls.contains("BatteryMeterView") || cls.contains("ModernStatusBarMobileView")
                || cls.contains("StatusBarMobileView") || cls.contains("StackedMobile")) {
                // Skip if ios_plugin_mod already hid it via transitionAlpha=0 so we never ping-pong!
                float ta = 1f;
                try { ta = ch.getTransitionAlpha(); } catch (Throwable ignored) {}
                if (ta > 0.01f && ch.getAlpha() > 0.01f) ch.setAlpha(0f);
                continue;
            }
            if (ch instanceof ViewGroup) {
                muteSmartCcDuplicateChildren(ch);
            } else if (ch.getVisibility() == View.VISIBLE && ch.getAlpha() > 0.01f && cls.contains("StatusBarIconView")) {
                float ta = 1f;
                try { ta = ch.getTransitionAlpha(); } catch (Throwable ignored) {}
                if (ta <= 0.01f) continue;
                String slot = getSlotName(ch);
                if (slot != null && (slot.equals("mobile") || slot.equals("stacked_mobile")
                    || slot.equals("battery") || slot.contains("volte") || slot.contains("vowifi"))) {
                    ch.setAlpha(0f);
                }
            }
        }
    }

    private void restoreSmartCcChildren(View root) {
        if (!(root instanceof ViewGroup)) return;
        ViewGroup vg = (ViewGroup) root;
        for (int i = 0; i < vg.getChildCount(); i++) {
            View ch = vg.getChildAt(i);
            if (ch == null) continue;
            String cls = ch.getClass().getName();
            if (cls.contains("BatteryMeterView") || cls.contains("ModernStatusBarMobileView")
                || cls.contains("StatusBarMobileView") || cls.contains("StackedMobile")) {
                if (ch.getAlpha() != 1f) ch.setAlpha(1f);
                continue;
            }
            if (ch instanceof ViewGroup) {
                restoreSmartCcChildren(ch);
            } else if (ch.getAlpha() == 0f && cls.contains("StatusBarIconView")) {
                ch.setAlpha(1f);
            }
        }
    }

    private void applyViewHiddenState(View target, boolean hide) {
        if (target == null) return;
        if (hide) {
            if (target.getVisibility() != View.INVISIBLE) {
                target.setVisibility(View.INVISIBLE);
            }
            if (target.getAlpha() != 0f) {
                target.setAlpha(0f);
            }
            if (target instanceof ViewGroup) {
                ViewGroup vg = (ViewGroup) target;
                for (int i = 0; i < vg.getChildCount(); i++) {
                    View ch = vg.getChildAt(i);
                    if (ch != null) {
                        if (ch.getVisibility() != View.INVISIBLE) ch.setVisibility(View.INVISIBLE);
                        if (ch.getAlpha() != 0f) ch.setAlpha(0f);
                    }
                }
            }
        } else {
            restoreTargetView(target);
        }
    }

    private void restoreTargetView(View target) {
        if (target == null) return;
        if (target.getVisibility() != View.VISIBLE) target.setVisibility(View.VISIBLE);
        if (target.getAlpha() != 1f) target.setAlpha(1f);
        if (target instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) target;
            for (int i = 0; i < vg.getChildCount(); i++) {
                View ch = vg.getChildAt(i);
                if (ch != null) {
                    if (ch.getVisibility() != View.VISIBLE) ch.setVisibility(View.VISIBLE);
                    if (ch.getAlpha() != 1f) ch.setAlpha(1f);
                }
            }
        }
    }

    private void restoreControlCenterFakeBar() {
        restoreTargetView(controlCenterFakeBar);
        restoreTargetView(controlCenterStockBar);
        if (controlCenterStockBar != null) {
            controlCenterStockBar.setTranslationY(0f);
            controlCenterStockBar.setScaleX(1f);
            controlCenterStockBar.setScaleY(1f);
            restoreSmartCcChildren(controlCenterStockBar);
        }
    }

    private void syncStockBatterySource() {
        if (stockBatteryMirrorView == null) return;
        View desired = stockBattery;
        if (shouldMirrorKeyguard() && isKeyguardBarVisible() && keyguardStockBattery != null
                && keyguardStockBattery.getWidth() > 0 && keyguardStockBattery.getHeight() > 0) {
            desired = keyguardStockBattery;
        }
        if (desired != null) {
            stockBatteryMirrorView.setSource(desired);
        }
    }

    private void syncKeyguardVisibility() {
        if (!cfg.enabled) return;
        boolean locked = isOnLockscreen();
        boolean wantMirror = shouldMirrorKeyguard();
        boolean mirrorActive = wantMirror && keyguardStatusBar != null
            && keyguardMirrorView != null && keyguardMirrorView.isAttachedToWindow();

        if (keyguardStatusBar != null) {
            if (wantMirror) {
                if (origKeyguardPad == null) {
                    origKeyguardPad = new int[]{
                        keyguardStatusBar.getPaddingLeft(), keyguardStatusBar.getPaddingTop(),
                        keyguardStatusBar.getPaddingRight(), keyguardStatusBar.getPaddingBottom()
                    };
                }
                if (keyguardStatusBar.getPaddingLeft() != 0 || keyguardStatusBar.getPaddingRight() != 0) {
                    keyguardStatusBar.setPadding(0, keyguardStatusBar.getPaddingTop(), 0, keyguardStatusBar.getPaddingBottom());
                }
                keyguardStatusBar.setClipChildren(false);
                keyguardStatusBar.setClipToPadding(false);
                enforceStockContentsHidden();
                if (keyguardMirrorView != null) {
                    if (keyguardMirrorView.getVisibility() != View.VISIBLE) {
                        keyguardMirrorView.setVisibility(View.VISIBLE);
                    }
                    keyguardMirrorView.bringToFront();
                }
            } else {
                restoreKeyguardStockContent();
            }
        }

        enforceControlCenterFakeHidden();

        if (hyperRoot != null) {
            // Keep INVISIBLE (not GONE) when locked & mirroring so hyperRoot stays laid out at 1220x124
            // for KeyguardMirrorView to draw without double-drawing on Window{StatusBar}!
            int targetVis = locked ? (mirrorActive ? View.INVISIBLE : View.GONE) : View.VISIBLE;
            if (hyperRoot.getVisibility() != targetVis) {
                hyperRoot.setVisibility(targetVis);
            }
        }
        Config ac = activeCfg();
        if (weatherAnimView != null) {
            int targetVis;
            if (!ac.weatherAnimEnabled) {
                targetVis = View.GONE;
            } else if (locked) {
                targetVis = mirrorActive ? View.INVISIBLE : View.GONE;
            } else {
                targetVis = View.VISIBLE;
            }
            if (weatherAnimView.getVisibility() != targetVis) {
                weatherAnimView.setVisibility(targetVis);
            }
        }
        if (batteryBarView != null) {
            boolean showBar = ac.batteryBarEnabled && (!locked || ac.batteryBarLockscreen);
            int targetVis;
            if (!showBar) {
                targetVis = View.GONE;
            } else if (locked && mirrorActive) {
                targetVis = View.INVISIBLE; // Drawn on top of Lockscreen via KeyguardMirrorView
            } else {
                targetVis = View.VISIBLE;
            }
            if (batteryBarView.getVisibility() != targetVis) {
                batteryBarView.setVisibility(targetVis);
            }
        }
    }

    private void restoreKeyguardStockContent() {
        if (keyguardMirrorView != null && keyguardMirrorView.getVisibility() != View.GONE) {
            keyguardMirrorView.setVisibility(View.GONE);
        }
        if (keyguardStatusBar != null) {
            if (origKeyguardPad != null) {
                keyguardStatusBar.setPadding(origKeyguardPad[0], origKeyguardPad[1], origKeyguardPad[2], origKeyguardPad[3]);
            }
            if (origKeyguardHeight > 0 && keyguardStatusBar.getLayoutParams() != null
                    && keyguardStatusBar.getLayoutParams().height != origKeyguardHeight) {
                keyguardStatusBar.getLayoutParams().height = origKeyguardHeight;
                keyguardStatusBar.requestLayout();
            }
            for (int i = 0; i < keyguardStatusBar.getChildCount(); i++) {
                View ch = keyguardStatusBar.getChildAt(i);
                if (ch == null || ch == keyguardMirrorView) continue;
                ch.setVisibility(View.VISIBLE);
                ch.setAlpha(1f);
            }
        }
    }

    private void ensureAttached() {
        boolean needApply = false;
        if (statusBarRoot == null || !statusBarRoot.isAttachedToWindow()) {
            ViewGroup found = findMiuiStatusBarView();
            if (found != null) {
                Log.i(TAG, "Attached to " + found.getClass().getName());
                statusBarRoot = found;
                statusBarPreDrawHooked = false;
                statusBarOrientHooked = false;
                if (originalStatusBarHeight <= 0 && found.getLayoutParams() != null) {
                    originalStatusBarHeight = found.getLayoutParams().height;
                }
                discoverStockViews(found);
                installStatusBarPreDrawGuard();
                installLandscapeOrientationGuard(found);
                needApply = true;
            }
        }
        if (keyguardStatusBar == null || !keyguardStatusBar.isAttachedToWindow()) {
            ViewGroup kgFound = findKeyguardStatusBarView();
            if (kgFound != null) {
                keyguardStatusBar = kgFound;
                keyguardPreDrawHooked = false;
                if (origKeyguardHeight <= 0 && kgFound.getLayoutParams() != null) {
                    origKeyguardHeight = kgFound.getLayoutParams().height;
                }
                discoverKeyguardViews(kgFound);
                installKeyguardPreDrawGuard();
                Log.i(TAG, "Attached keyguard bar: " + kgFound.getClass().getName()
                    + " content=" + (keyguardStatusBarContent != null)
                    + " tint=" + (keyguardTintSource != null)
                    + " bat=" + (keyguardStockBattery != null));
                needApply = true;
            }
        }
        if (controlCenterFakeBar == null || !controlCenterFakeBar.isAttachedToWindow()) {
            View ccFake = findViewByClassOrId("ControlCenterFakeStatusIcons", "normal_fake_control_center_status_bar");
            if (ccFake != null) {
                controlCenterFakeBar = ccFake;
                ccFakePreDrawHooked = false;
                installControlCenterGuard(ccFake, true);
                Log.i(TAG, "Attached ControlCenter fake bar: " + ccFake.getClass().getName());
                needApply = true;
            }
        }
        if (controlCenterStockBar == null || !controlCenterStockBar.isAttachedToWindow()) {
            View ccStock = findViewByClassOrId("ControlCenterStatusBarIcon", "normal_control_center_status_bar");
            if (ccStock != null) {
                controlCenterStockBar = ccStock;
                ccStockStatusIcons = findByIdName(ccStock, "statusIcons");
                discoverCcIosAnchors(ccStock);
                ccStockPreDrawHooked = false;
                ccStockListenerPromoted = false;
                installControlCenterGuard(ccStock, false);
                scheduleIosPluginGuardScan();
                Log.i(TAG, "Attached ControlCenter stock bar: " + ccStock.getClass().getName()
                    + " icons=" + (ccStockStatusIcons != null)
                    + " rot=" + (ccIosRotIcon != null)
                    + " sim2=" + (ccIosSimLine2 != null)
                    + " bat=" + (ccIosBatteryView != null));
                needApply = true;
            }
        } else if (ccIosRotIcon == null && ccIosSimLine2 == null && ccIosBatteryView == null) {
            discoverCcIosAnchors(controlCenterStockBar);
        }
        if (dynamicIslandRoot == null || !dynamicIslandRoot.isAttachedToWindow()) {
            View diRoot = findDynamicIslandWindowView();
            if (diRoot != null) {
                dynamicIslandRoot = diRoot;
                dynamicIslandHooked = false;
                installDynamicIslandGuard(diRoot);
                Log.i(TAG, "Attached DynamicIslandWindow: " + diRoot.getClass().getName());
            }
        }
        if (navBarRoot == null || !navBarRoot.isAttachedToWindow()) {
            View nb = findNavigationBarWindowView();
            if (nb != null) {
                navBarRoot = nb;
                navBarPreDrawHooked = false;
                navBarLayoutHooked = false;
                refreshNavBarHandles(nb);
                installNavBarPreDrawGuard(nb);
                installNavBarLayoutGuard(nb);
                syncGesturePillState();
                Log.i(TAG, "Attached NavigationBar: " + nb.getClass().getName() + " handles=" + navBarHandles.size());
            }
        } else if (navBarHandles.isEmpty()) {
            refreshNavBarHandles(navBarRoot);
        }
        if (stockBattery != null && !stockBatteryIslandHooked) {
            stockBatteryIslandHooked = true;
            stockBattery.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
                if (screenOn && cfg.enabled && needsIslandMonitoring()) {
                    scheduleIslandCheck();
                }
            });
        }
        if (needApply && statusBarRoot != null) {
            applyAll();
        }
    }

    @SuppressWarnings("unchecked")
    private View findNavigationBarWindowView() {
        try {
            Class<?> wmgCls = Class.forName("android.view.WindowManagerGlobal");
            Method getInst = wmgCls.getDeclaredMethod("getInstance");
            Object wmg = getInst.invoke(null);
            Field viewsField = wmgCls.getDeclaredField("mViews");
            viewsField.setAccessible(true);
            List<View> views = (List<View>) viewsField.get(wmg);
            if (views == null) return null;

            List<android.view.WindowManager.LayoutParams> params = null;
            try {
                Field paramsField = wmgCls.getDeclaredField("mParams");
                paramsField.setAccessible(true);
                params = (List<android.view.WindowManager.LayoutParams>) paramsField.get(wmg);
            } catch (Throwable ignored) {
            }

            int n = views.size();
            for (int i = 0; i < n; i++) {
                View v = views.get(i);
                if (v == null) continue;
                String cls = v.getClass().getName();
                if (cls.contains("NavigationBarFrame") || cls.contains("NavigationBarView")) {
                    return v;
                }
                if (params != null && i < params.size()) {
                    android.view.WindowManager.LayoutParams lp = params.get(i);
                    if (lp != null && lp.getTitle() != null && lp.getTitle().toString().contains("NavigationBar")) {
                        return v;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private void refreshNavBarHandles(View root) {
        navBarHandles.clear();
        if (root == null) return;
        int handleId = app.getResources().getIdentifier("home_handle", "id", "com.android.systemui");
        collectNavBarHandles(root, handleId);
    }

    private void collectNavBarHandles(View v, int handleId) {
        if (v == null) return;
        String cls = v.getClass().getName();
        if ((handleId != 0 && v.getId() == handleId) || cls.contains("NavigationHandle")) {
            navBarHandles.add(v);
            return;
        }
        if (v instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) v;
            for (int i = 0; i < vg.getChildCount(); i++) {
                collectNavBarHandles(vg.getChildAt(i), handleId);
            }
        }
    }

    private void installNavBarPreDrawGuard(final View nbRoot) {
        if (nbRoot == null || navBarPreDrawHooked) return;
        navBarPreDrawHooked = true;
        nbRoot.getViewTreeObserver().addOnPreDrawListener(() -> {
            if (cfg.systemHideGesturePill) {
                applyGesturePillAlpha(Math.max(0f, Math.min(1f, cfg.systemGesturePillAlpha / 100f)));
                if (cfg.systemReclaimGestureSpace) {
                    suppressNavBarScrim(nbRoot, true);
                }
            }
            return true;
        });
    }

    private void installNavBarLayoutGuard(final View nbRoot) {
        if (nbRoot == null || navBarLayoutHooked) return;
        navBarLayoutHooked = true;
        nbRoot.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (!cfg.systemHideGesturePill || !cfg.systemReclaimGestureSpace) return;
            if (navBarInsetSyncPosted) return;
            navBarInsetSyncPosted = true;
            mainHandler.post(() -> {
                navBarInsetSyncPosted = false;
                syncNavBarInsets(cfg.systemHideGesturePill && cfg.systemReclaimGestureSpace);
            });
        });
    }

    /**
     * Makes the bottom gesture pill (home_handle / NavigationHandle) visually invisible via alpha ONLY,
     * AND optionally zeroes WindowManager's navigationBars inset (60px -> 0px) while keeping
     * NavigationBar0 window frame + mandatorySystemGestures (96px) + View.VISIBLE + touch/long-press
     * (Circle to Search / Mi AI) 100% intact!
     */
    private void syncGesturePillState() {
        if (navBarRoot == null || !navBarRoot.isAttachedToWindow()) return;
        boolean needRefresh = navBarHandles.isEmpty();
        if (!needRefresh) {
            for (int i = 0; i < navBarHandles.size(); i++) {
                View h = navBarHandles.get(i);
                if (h == null || !h.isAttachedToWindow()) {
                    needRefresh = true;
                    break;
                }
            }
        }
        if (needRefresh) refreshNavBarHandles(navBarRoot);
        boolean wantZeroInset = cfg.systemHideGesturePill && cfg.systemReclaimGestureSpace;
        if (cfg.systemHideGesturePill) {
            float targetA = Math.max(0f, Math.min(1f, cfg.systemGesturePillAlpha / 100f));
            applyGesturePillAlpha(targetA);
            navBarHandlesModified = true;
        } else if (navBarHandlesModified) {
            navBarHandlesModified = false;
            applyGesturePillAlpha(1f);
        }
        if (wantZeroInset) {
            suppressNavBarScrim(navBarRoot, true);
            syncNavBarInsets(true);
            navBarInsetsModified = true;
        } else if (navBarInsetsModified) {
            navBarInsetsModified = false;
            suppressNavBarScrim(navBarRoot, false);
            syncNavBarInsets(false);
        }
    }

    private void suppressNavBarScrim(View nbRoot, boolean mute) {
        if (nbRoot == null) return;
        int alpha = mute ? 0 : 255;
        Drawable bg = nbRoot.getBackground();
        if (bg != null && bg.getAlpha() != alpha) {
            bg.setAlpha(alpha);
        }
        if (nbRoot instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) nbRoot;
            for (int i = 0; i < vg.getChildCount(); i++) {
                View ch = vg.getChildAt(i);
                if (ch == null) continue;
                Drawable cbg = ch.getBackground();
                if (cbg != null && cbg.getAlpha() != alpha) {
                    cbg.setAlpha(alpha);
                }
            }
        }
    }

    private void initNavBarInsetReflection() {
        if (navBarReflectSearched) return;
        navBarReflectSearched = true;
        try {
            Class<?> lpCls = WindowManager.LayoutParams.class;
            lpProvidedInsetsField = lpCls.getField("providedInsets");
            lpProvidedInsetsField.setAccessible(true);
            try {
                lpParamsForRotationField = lpCls.getField("paramsForRotation");
                lpParamsForRotationField.setAccessible(true);
            } catch (Throwable ignored) {
            }
            Class<?> ifpCls = Class.forName("android.view.InsetsFrameProvider");
            ifpGetTypeMethod = ifpCls.getMethod("getType");
            ifpGetInsetsSizeMethod = ifpCls.getMethod("getInsetsSize");
            try {
                ifpSetInsetsSizeMethod = ifpCls.getMethod("setInsetsSize", Insets.class);
            } catch (Throwable ignored) {
            }
            try {
                ifpInsetsSizeField = ifpCls.getDeclaredField("mInsetsSize");
                ifpInsetsSizeField.setAccessible(true);
            } catch (Throwable ignored) {
            }
            Field creatorF = ifpCls.getField("CREATOR");
            ifpCreator = (Parcelable.Creator<?>) creatorF.get(null);

            Class<?> wmgCls = Class.forName("android.view.WindowManagerGlobal");
            wmgInstance = wmgCls.getDeclaredMethod("getInstance").invoke(null);
            wmgUpdateViewLayoutMethod = wmgCls.getMethod("updateViewLayout", View.class, ViewGroup.LayoutParams.class);
        } catch (Throwable t) {
            Log.w(TAG, "NavBar inset reflection init failed: " + t.getMessage());
        }
    }

    private Object cloneInsetsProviderWithSize(Object origProvider, Insets newSize) {
        if (origProvider == null || !(origProvider instanceof Parcelable) || ifpCreator == null) return null;
        Parcel p = Parcel.obtain();
        try {
            ((Parcelable) origProvider).writeToParcel(p, 0);
            p.setDataPosition(0);
            Object copy = ifpCreator.createFromParcel(p);
            if (ifpSetInsetsSizeMethod != null) {
                ifpSetInsetsSizeMethod.invoke(copy, newSize);
            } else if (ifpInsetsSizeField != null) {
                ifpInsetsSizeField.set(copy, newSize);
            }
            return copy;
        } catch (Throwable t) {
            Log.w(TAG, "cloneInsetsProviderWithSize failed: " + t.getMessage());
            return null;
        } finally {
            p.recycle();
        }
    }

    private boolean patchProvidedInsetsOnLp(WindowManager.LayoutParams targetLp, boolean zeroSpace) {
        if (targetLp == null || lpProvidedInsetsField == null) return false;
        try {
            Object rawArr = lpProvidedInsetsField.get(targetLp);
            if (rawArr == null || !rawArr.getClass().isArray()) return false;
            int len = java.lang.reflect.Array.getLength(rawArr);
            if (len == 0) return false;
            int navType = WindowInsets.Type.navigationBars();
            boolean changed = false;
            Object newArr = java.lang.reflect.Array.newInstance(rawArr.getClass().getComponentType(), len);
            for (int i = 0; i < len; i++) {
                Object prov = java.lang.reflect.Array.get(rawArr, i);
                Object outProv = prov;
                if (prov != null) {
                    int type = (Integer) ifpGetTypeMethod.invoke(prov);
                    if (type == navType) {
                        Insets cur = (Insets) ifpGetInsetsSizeMethod.invoke(prov);
                        if (zeroSpace) {
                            boolean isNonZero = cur == null
                                || cur.left != 0 || cur.top != 0 || cur.right != 0 || cur.bottom != 0;
                            if (isNonZero) {
                                if (savedNavBarInsetSize == null && cur != null
                                        && (cur.left != 0 || cur.top != 0 || cur.right != 0 || cur.bottom != 0)) {
                                    savedNavBarInsetSize = cur;
                                }
                                Object cloned = cloneInsetsProviderWithSize(prov, Insets.NONE);
                                if (cloned != null) {
                                    outProv = cloned;
                                    changed = true;
                                }
                            }
                        } else {
                            Insets restore = (savedNavBarInsetSize != null)
                                ? savedNavBarInsetSize : Insets.of(0, 0, 0, dpInt(20f));
                            if (cur == null || !restore.equals(cur)) {
                                Object cloned = cloneInsetsProviderWithSize(prov, restore);
                                if (cloned != null) {
                                    outProv = cloned;
                                    changed = true;
                                }
                            }
                        }
                    }
                }
                java.lang.reflect.Array.set(newArr, i, outProv);
            }
            if (changed) {
                lpProvidedInsetsField.set(targetLp, newArr);
            }
            return changed;
        } catch (Throwable t) {
            Log.w(TAG, "patchProvidedInsetsOnLp failed: " + t.getMessage());
            return false;
        }
    }

    /**
     * Zeroes (or restores) NavigationBar0's navigationBars InsetsFrameProvider across all 4 rotations
     * using fresh deep-cloned LayoutParams so ViewRootImpl.copyFrom() always detects PROVIDED_INSETS_CHANGED
     * and relayouts immediately — reclaiming the full 60px bottom space while keeping mandatorySystemGestures
     * (96px) and NavigationBar0 long-press (Circle to Search / Mi AI) 100% functional!
     */
    private void syncNavBarInsets(boolean zeroSpace) {
        if (navBarRoot == null || !navBarRoot.isAttachedToWindow()) return;
        ViewGroup.LayoutParams rawLp = navBarRoot.getLayoutParams();
        if (!(rawLp instanceof WindowManager.LayoutParams)) return;
        initNavBarInsetReflection();
        if (lpProvidedInsetsField == null || wmgInstance == null || wmgUpdateViewLayoutMethod == null) return;
        try {
            WindowManager.LayoutParams curLp = (WindowManager.LayoutParams) rawLp;
            WindowManager.LayoutParams newLp = new WindowManager.LayoutParams();
            newLp.copyFrom(curLp);
            boolean changed = patchProvidedInsetsOnLp(newLp, zeroSpace);
            if (lpParamsForRotationField != null) {
                WindowManager.LayoutParams[] curRots = (WindowManager.LayoutParams[]) lpParamsForRotationField.get(curLp);
                if (curRots != null && curRots.length > 0) {
                    WindowManager.LayoutParams[] newRots = new WindowManager.LayoutParams[curRots.length];
                    boolean rotChanged = false;
                    for (int i = 0; i < curRots.length; i++) {
                        if (curRots[i] != null) {
                            WindowManager.LayoutParams rc = new WindowManager.LayoutParams();
                            rc.copyFrom(curRots[i]);
                            if (patchProvidedInsetsOnLp(rc, zeroSpace)) {
                                rotChanged = true;
                            }
                            newRots[i] = rc;
                        }
                    }
                    if (rotChanged) {
                        lpParamsForRotationField.set(newLp, newRots);
                        changed = true;
                    }
                }
            }
            if (changed) {
                wmgUpdateViewLayoutMethod.invoke(wmgInstance, navBarRoot, newLp);
                Log.i(TAG, "Updated NavigationBar0 navigationBars inset -> "
                    + (zeroSpace ? "NONE (0px full-screen)" : String.valueOf(savedNavBarInsetSize)));
            }
        } catch (Throwable t) {
            Log.w(TAG, "syncNavBarInsets failed: " + t.getMessage());
        }
    }

    private void applyGesturePillAlpha(float alpha) {
        for (int i = 0; i < navBarHandles.size(); i++) {
            View h = navBarHandles.get(i);
            if (h == null) continue;
            if (Math.abs(h.getAlpha() - alpha) > 0.002f) {
                h.setAlpha(alpha);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private View findDynamicIslandWindowView() {
        try {
            Class<?> wmgCls = Class.forName("android.view.WindowManagerGlobal");
            Method getInst = wmgCls.getDeclaredMethod("getInstance");
            Object wmg = getInst.invoke(null);
            Field viewsField = wmgCls.getDeclaredField("mViews");
            viewsField.setAccessible(true);
            List<View> views = (List<View>) viewsField.get(wmg);
            if (views == null) return null;

            List<android.view.WindowManager.LayoutParams> params = null;
            try {
                Field paramsField = wmgCls.getDeclaredField("mParams");
                paramsField.setAccessible(true);
                params = (List<android.view.WindowManager.LayoutParams>) paramsField.get(wmg);
            } catch (Throwable ignored) {
            }

            int n = views.size();
            for (int i = 0; i < n; i++) {
                View v = views.get(i);
                if (v == null) continue;
                String cls = v.getClass().getName();
                if (cls.contains("DynamicIslandWindow")) {
                    return v;
                }
                if (params != null && i < params.size()) {
                    android.view.WindowManager.LayoutParams lp = params.get(i);
                    if (lp != null && lp.getTitle() != null && lp.getTitle().toString().contains("DynamicIslandWindow")) {
                        return v;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private boolean needsIslandMonitoring() {
        return !"off".equals(cfg.islandMode) || cfg.islandKeepIcons;
    }

    private void installDynamicIslandGuard(final View diRoot) {
        if (diRoot == null || dynamicIslandHooked) return;
        dynamicIslandHooked = true;
        diRoot.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (!screenOn || !cfg.enabled || !needsIslandMonitoring()) return;
            boolean vis = diRoot.getVisibility() == View.VISIBLE && diRoot.getHeight() > 0 && diRoot.getAlpha() > 0.05f;
            if (vis != islandCurrentlyShowing) {
                scheduleIslandCheck();
            } else if (vis) {
                long now = SystemClock.uptimeMillis();
                if (now - lastIslandSteadyCheckMs >= 200L) {
                    lastIslandSteadyCheckMs = now;
                    scheduleIslandCheck();
                }
            }
        });
        diRoot.getViewTreeObserver().addOnPreDrawListener(() -> {
            if (screenOn && cfg.enabled && needsIslandMonitoring()) {
                boolean vis = diRoot.getVisibility() == View.VISIBLE && diRoot.getHeight() > 0 && diRoot.getAlpha() > 0.05f;
                if (vis != islandCurrentlyShowing) {
                    scheduleIslandCheck();
                } else if (vis) {
                    long now = SystemClock.uptimeMillis();
                    if (now - lastIslandSteadyCheckMs >= 220L) {
                        lastIslandSteadyCheckMs = now;
                        scheduleIslandCheck();
                    }
                }
            }
            return true;
        });
    }

    private void scheduleIslandCheck() {
        if (islandCheckPosted) return;
        islandCheckPosted = true;
        mainHandler.post(islandCheckTask);
    }

    private boolean readBatteryIslandShowingFlag() {
        if (stockBattery == null) return false;
        if (!batIslandFieldSearched) {
            batIslandFieldSearched = true;
            batIslandShowingField = findFieldRecursive(stockBattery.getClass(), "mIsIslandShowing");
            if (batIslandShowingField != null) batIslandShowingField.setAccessible(true);
            batStoreIslandShowingField = findFieldRecursive(stockBattery.getClass(), "mStoreIsIslandShowing");
            if (batStoreIslandShowingField != null) batStoreIslandShowingField.setAccessible(true);
        }
        try {
            if (batIslandShowingField != null && batIslandShowingField.getBoolean(stockBattery)) return true;
            if (batStoreIslandShowingField != null && batStoreIslandShowingField.getBoolean(stockBattery)) return true;
        } catch (Throwable ignored) {
        }
        return false;
    }

    /** Detects live HyperOS Dynamic Island state and measures exact horizontal pill bounds [leftPx, rightPx]. */
    private boolean measureDynamicIslandBounds(int screenW, int[] outLR) {
        outLR[0] = -1;
        outLR[1] = -1;

        boolean winVis = dynamicIslandRoot != null
            && dynamicIslandRoot.isAttachedToWindow()
            && dynamicIslandRoot.getVisibility() == View.VISIBLE
            && dynamicIslandRoot.getHeight() > 0
            && dynamicIslandRoot.getAlpha() > 0.05f;
        boolean batFlag = readBatteryIslandShowingFlag();

        if (!winVis && !batFlag) {
            return false;
        }

        if (winVis) {
            int[] unionNamed = {Integer.MAX_VALUE, Integer.MIN_VALUE};
            int[] unionFallback = {Integer.MAX_VALUE, Integer.MIN_VALUE};
            scanIslandPillChildren(dynamicIslandRoot, screenW, 0, unionNamed, unionFallback);
            int l = unionNamed[0] < unionNamed[1] ? unionNamed[0] : unionFallback[0];
            int r = unionNamed[0] < unionNamed[1] ? unionNamed[1] : unionFallback[1];
            if (l < r && (r - l) >= dpInt(34f)) {
                int minFlank = dpInt(52f);
                if (l < minFlank || (screenW - r) < minFlank) {
                    int span = Math.min(screenW - minFlank * 2, Math.round(screenW * (cfg.islandWidthPct / 100f)));
                    l = (screenW - span) / 2;
                    r = l + span;
                }
                outLR[0] = l;
                outLR[1] = r;
                return true;
            }
        }

        // Fallback centered bounds when mIsIslandShowing is true or pill is mid-animation
        int span = Math.round(screenW * (cfg.islandWidthPct / 100f));
        outLR[0] = (screenW - span) / 2;
        outLR[1] = outLR[0] + span;
        return true;
    }

    private void scanIslandPillChildren(View v, int screenW, int depth, int[] namedLR, int[] fallbackLR) {
        if (v == null || depth > 6) return;
        if (v.getVisibility() != View.VISIBLE || v.getAlpha() <= 0.05f) return;

        int vw = v.getWidth();
        int vh = v.getHeight();
        if (vw > 0 && vh > 0) {
            String cls = v.getClass().getName();
            boolean isNamedPill = cls.contains("BigIslandView") || cls.contains("SmallIslandView");
            if (isNamedPill && vw >= dpInt(24f) && vw < screenW * 0.88f && vh >= dpInt(16f) && vh <= dpInt(96f)) {
                v.getLocationOnScreen(tmpIslandLoc);
                int left = tmpIslandLoc[0];
                int top = tmpIslandLoc[1];
                int right = left + Math.round(vw * v.getScaleX());
                if (top < dpInt(72f) && right > left) {
                    if (left < namedLR[0]) namedLR[0] = left;
                    if (right > namedLR[1]) namedLR[1] = right;
                }
                return; // Don't descend inside a matched pill
            }
            if (depth > 0 && vw >= dpInt(46f) && vw < screenW * 0.84f && vh >= dpInt(18f) && vh <= dpInt(76f)
                    && (v.getBackground() != null || cls.contains("Island"))) {
                v.getLocationOnScreen(tmpIslandLoc);
                int left = tmpIslandLoc[0];
                int top = tmpIslandLoc[1];
                int right = left + Math.round(vw * v.getScaleX());
                if (top >= -dpInt(6f) && top < dpInt(64f) && right > left) {
                    if (left < fallbackLR[0]) fallbackLR[0] = left;
                    if (right > fallbackLR[1]) fallbackLR[1] = right;
                }
            }
        }

        if (v instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) v;
            for (int i = 0; i < vg.getChildCount(); i++) {
                scanIslandPillChildren(vg.getChildAt(i), screenW, depth + 1, namedLR, fallbackLR);
            }
        }
    }

    /** Returns the active widget profile: independent Landscape -> independent 3-row -> 2-row base config. */
    private Config activeCfg() {
        if (currentLayoutIsLandscapeCustom && !currentLayoutIsThreeRow
                && cfg.landscapeIndependentConfig && cfg.landscapeConfig != null) {
            return cfg.landscapeConfig;
        }
        if (currentLayoutIsThreeRow && cfg.islandIndependentConfig && cfg.threeRowConfig != null) {
            return cfg.threeRowConfig;
        }
        return cfg;
    }

    private boolean isLandscapeActive() {
        return cfg.enabled && (isLandscape || previewLandscapeForced);
    }

    private boolean isLandscapeStockMode() {
        return cfg.enabled && isLandscape && !previewLandscapeForced && "stock".equals(cfg.landscapeMode);
    }

    private boolean isLandscapeCustomActive() {
        return isLandscapeActive() && "custom".equals(cfg.landscapeMode);
    }

    private int readCurrentDisplayRotation() {
        try {
            if (statusBarRoot != null && statusBarRoot.getDisplay() != null) {
                return statusBarRoot.getDisplay().getRotation();
            }
        } catch (Throwable ignored) {
        }
        return -1;
    }

    private void readLandscapeCutoutInsets(int[] outLR) {
        outLR[0] = 0;
        outLR[1] = 0;
        if (!isLandscape || previewLandscapeForced || !cfg.landscapeCutoutAvoid || statusBarRoot == null) return;
        try {
            WindowInsets wi = statusBarRoot.getRootWindowInsets();
            DisplayCutout dc = wi != null ? wi.getDisplayCutout() : null;
            if (dc != null) {
                outLR[0] = Math.max(0, dc.getSafeInsetLeft());
                outLR[1] = Math.max(0, dc.getSafeInsetRight());
            }
        } catch (Throwable ignored) {
        }
    }

    private void enforceLandscapeStockBarVisible() {
        currentLayoutIsLandscapeStock = true;
        if (hyperRoot != null && hyperRoot.getVisibility() != View.GONE) hyperRoot.setVisibility(View.GONE);
        if (weatherAnimView != null && weatherAnimView.getVisibility() != View.GONE) weatherAnimView.setVisibility(View.GONE);
        if (batteryBarView != null && batteryBarView.getVisibility() != View.GONE) batteryBarView.setVisibility(View.GONE);
        if (statusBarContents != null) {
            if (statusBarContents.getVisibility() != View.VISIBLE) statusBarContents.setVisibility(View.VISIBLE);
            if (statusBarContents.getAlpha() != 1f) statusBarContents.setAlpha(1f);
        }
        if (statusBarRoot != null && origRootPad != null) {
            if (statusBarRoot.getPaddingLeft() != origRootPad[0] || statusBarRoot.getPaddingRight() != origRootPad[2]) {
                statusBarRoot.setPadding(origRootPad[0], origRootPad[1], origRootPad[2], origRootPad[3]);
            }
        }
        if (statusBarRoot != null && originalStatusBarHeight > 0 && statusBarRoot.getLayoutParams() != null
                && statusBarRoot.getLayoutParams().height != originalStatusBarHeight) {
            statusBarRoot.getLayoutParams().height = originalStatusBarHeight;
            statusBarRoot.setLayoutParams(statusBarRoot.getLayoutParams());
        }
    }

    private void applyActiveProfileToWidgets(Config ac) {
        if (stockPrivacyArea != null) {
            stockPrivacyArea.setVisibility(ac.hidePrivacyDots ? View.GONE : View.VISIBLE);
        }
        if (widgets != null) {
            widgets.applyConfig(ac);
            widgets.setThreeRowCompact(currentLayoutIsThreeRow && cfg.islandCompactSingleLine);
        }
        if (dualSignalView != null) {
            if (customWifiView != null) dualSignalView.setWifiConnected(customWifiView.isWifiConnected());
            dualSignalView.applyConfig(ac);
        }
        if (customWifiView != null) customWifiView.applyConfig(ac);
        if (customBatteryView != null) {
            customBatteryView.applyConfig(ac);
            customBatteryView.updateBattery(batteryLevel, batteryCharging);
        }
        if (stockBatteryMirrorView != null) {
            syncStockBatterySource();
            stockBatteryMirrorView.applyConfig(ac);
        }
    }

    private boolean detectLandscape() {
        android.util.DisplayMetrics dm = app.getResources().getDisplayMetrics();
        if (statusBarRoot != null && statusBarRoot.getWidth() > 0) {
            return statusBarRoot.getWidth() > Math.min(dm.widthPixels, dm.heightPixels) + 120;
        }
        return dm.widthPixels > dm.heightPixels;
    }

    private void installLandscapeOrientationGuard(final ViewGroup root) {
        if (root == null || statusBarOrientHooked) return;
        statusBarOrientHooked = true;
        isLandscape = detectLandscape();
        lastDisplayRotation = readCurrentDisplayRotation();
        root.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (!cfg.enabled) return;
            boolean widthChanged = (r - l) != (or - ol);
            boolean nowLand = detectLandscape();
            int nowRot = readCurrentDisplayRotation();
            if (nowLand != isLandscape || (nowLand && nowRot != lastDisplayRotation && nowRot != -1) || (widthChanged && nowLand)) {
                isLandscape = nowLand;
                lastDisplayRotation = nowRot;
                mainHandler.post(() -> {
                    if (screenOn && cfg.enabled && statusBarRoot != null) {
                        applyAll();
                    }
                });
            }
        });
    }

    private boolean shouldUseThreeRowLayout() {
        if (!cfg.enabled) return false;
        if (isLandscapeStockMode()) return false;
        if (previewLandscapeForced) return false;
        if (isLandscape) {
            if ("auto_single".equals(cfg.landscapeMode)) return false;
            if ("custom".equals(cfg.landscapeMode) && !cfg.landscapeAllowIsland3Row) return false;
        }
        if (previewIslandForced) return true;
        String mode = cfg.islandMode != null ? cfg.islandMode : "auto_3row";
        if ("always_3row".equals(mode)) return true;
        if ("auto_3row".equals(mode)) return islandCurrentlyShowing;
        return false;
    }

    private View[] getManagedSlotViews() {
        return new View[] {
            widgets != null ? widgets.clockView : null,
            widgets != null ? widgets.dateView : null,
            widgets != null ? widgets.weatherView : null,
            widgets != null ? widgets.netSpeedView : null,
            widgets != null ? widgets.tempInfoView : null,
            widgets != null ? widgets.powerInfoView : null,
            widgets != null ? widgets.sysInfoView : null,
            widgets != null ? widgets.customTextView : null,
            dualSignalView,
            customWifiView,
            customBatteryView,
            stockBatteryMirrorView,
            filteredNotifIconsBox,
            filteredStatusIconsBox
        };
    }

    private void computeParentAccumulatedScale(View v, float[] outXY) {
        float sx = 1f, sy = 1f;
        View cur = (v != null && v.getParent() instanceof View) ? (View) v.getParent() : null;
        while (cur != null && cur != hyperRoot) {
            sx *= cur.getScaleX();
            sy *= cur.getScaleY();
            cur = cur.getParent() instanceof View ? (View) cur.getParent() : null;
        }
        outXY[0] = Math.max(0.25f, sx);
        outXY[1] = Math.max(0.25f, sy);
    }

    private Map<View, float[]> snapshotSlotVisualRects() {
        Map<View, float[]> out = new HashMap<>();
        if (hyperRoot == null || !hyperRoot.isAttachedToWindow()) return out;
        int[] loc = new int[2];
        float[] pScale = new float[2];
        for (View v : getManagedSlotViews()) {
            if (v == null || !v.isAttachedToWindow() || v.getVisibility() != View.VISIBLE) continue;
            int w = v.getWidth(), h = v.getHeight();
            if (w <= 0 || h <= 0) continue;
            computeParentAccumulatedScale(v, pScale);
            v.getLocationOnScreen(loc);
            float visW = w * v.getScaleX() * pScale[0];
            float visH = h * v.getScaleY() * pScale[1];
            out.put(v, new float[] { loc[0] + visW * 0.5f, loc[1] + visH * 0.5f, visW, visH });
        }
        return out;
    }

    /** Deterministic configured resting translationY for any managed slot view — prevents FLIP drift! */
    private float getConfiguredSlotOffsetY(View v) {
        if (v == null) return 0f;
        Config ac = activeCfg();
        if (widgets != null) {
            if (v == widgets.clockView) return dp(ac.clockOffsetY * 0.5f);
            if (v == widgets.dateView) return dp(ac.dateOffsetY * 0.5f);
            if (v == widgets.weatherView) return dp(ac.weatherOffsetY * 0.5f);
            if (v == widgets.netSpeedView) return dp(ac.netspeedOffsetY * 0.5f);
            if (v == widgets.tempInfoView) return dp(ac.tempInfoOffsetY * 0.5f);
            if (v == widgets.powerInfoView) return dp(ac.powerInfoOffsetY * 0.5f);
            if (v == widgets.sysInfoView) return dp(ac.sysInfoOffsetY * 0.5f);
            if (v == widgets.customTextView) return dp(ac.customTextOffsetY * 0.5f);
        }
        if (v == dualSignalView) return dp(ac.signalOffsetY * 0.5f);
        if (v == customWifiView) return dp(ac.wifiOffsetY * 0.5f);
        if (v == customBatteryView || v == stockBatteryMirrorView) return dp(ac.batteryOffsetY * 0.5f);
        if (v == filteredNotifIconsBox) return dp(ac.notifOffsetY * 0.5f);
        if (v == filteredStatusIconsBox) return dp(ac.statusIconsOffsetY * 0.5f);
        return 0f;
    }

    private void ensureSlotsAtRestPositionIfIdle() {
        if (SystemClock.uptimeMillis() < flipAnimEndUptimeMs) return;
        for (View v : getManagedSlotViews()) {
            if (v == null || !v.isAttachedToWindow()) continue;
            float wantTy = getConfiguredSlotOffsetY(v);
            if (Math.abs(v.getTranslationX()) > 0.4f) v.setTranslationX(0f);
            if (Math.abs(v.getTranslationY() - wantTy) > 0.4f) v.setTranslationY(wantTy);
            if (Math.abs(v.getScaleX() - 1f) > 0.005f) v.setScaleX(1f);
            if (Math.abs(v.getScaleY() - 1f) > 0.005f) v.setScaleY(1f);
            if (v.getAlpha() < 0.99f) v.setAlpha(1f);
        }
    }

    private void cancelAllSlotAnimations() {
        mainHandler.removeCallbacks(restoreFlipClipTask);
        flipAnimEndUptimeMs = 0L;
        if (pendingFlipListener != null && hyperRoot != null) {
            ViewTreeObserver vto = hyperRoot.getViewTreeObserver();
            if (vto.isAlive()) vto.removeOnPreDrawListener(pendingFlipListener);
            pendingFlipListener = null;
        }
        for (View v : getManagedSlotViews()) {
            if (v == null) continue;
            v.animate().cancel();
            v.setTranslationX(0f);
            v.setTranslationY(getConfiguredSlotOffsetY(v));
            v.setScaleX(1f);
            v.setScaleY(1f);
            v.setAlpha(1f);
        }
    }

    private void setFlipContainersClipped(boolean clip) {
        if (leftCol != null) { leftCol.setClipChildren(clip); leftCol.setClipToPadding(clip); }
        if (rightCol != null) { rightCol.setClipChildren(clip); rightCol.setClipToPadding(clip); }
        if (topLeftBox != null) { topLeftBox.setClipChildren(clip); topLeftBox.setClipToPadding(clip); }
        if (bottomLeftBox != null) { bottomLeftBox.setClipChildren(clip); bottomLeftBox.setClipToPadding(clip); }
        if (topRightBox != null) { topRightBox.setClipChildren(clip); topRightBox.setClipToPadding(clip); }
        if (bottomRightBox != null) { bottomRightBox.setClipChildren(clip); bottomRightBox.setClipToPadding(clip); }
        for (int i = 0; i < 3; i++) {
            if (left3Wraps[i] != null) { left3Wraps[i].setClipChildren(clip); left3Wraps[i].setClipToPadding(clip); }
            if (right3Wraps[i] != null) { right3Wraps[i].setClipChildren(clip); right3Wraps[i].setClipToPadding(clip); }
            if (left3Boxes[i] != null) { left3Boxes[i].setClipChildren(clip); left3Boxes[i].setClipToPadding(clip); }
            if (right3Boxes[i] != null) { right3Boxes[i].setClipChildren(clip); right3Boxes[i].setClipToPadding(clip); }
        }
    }

    private final Runnable restoreFlipClipTask = new Runnable() {
        @Override
        public void run() {
            if (currentLayoutIsThreeRow) {
                if (leftCol != null) { leftCol.setClipChildren(true); leftCol.setClipToPadding(true); }
                if (rightCol != null) { rightCol.setClipChildren(true); rightCol.setClipToPadding(true); }
            }
            if (topLeftBox != null) { topLeftBox.setClipChildren(true); topLeftBox.setClipToPadding(true); }
            if (bottomLeftBox != null) { bottomLeftBox.setClipChildren(true); bottomLeftBox.setClipToPadding(true); }
            if (topRightBox != null) { topRightBox.setClipChildren(true); topRightBox.setClipToPadding(true); }
            if (bottomRightBox != null) { bottomRightBox.setClipChildren(true); bottomRightBox.setClipToPadding(true); }
        }
    };

    /**
     * Silky FLIP (First-Last-Invert-Play) choreography: smoothly glides every widget from its exact
     * previous screen coordinates & visual scale into its new 2-row / 3-row position with zero blink!
     */
    private void animateFlipSlotsFrom(final Map<View, float[]> beforeRects, final long durationMs) {
        if (hyperRoot == null || !hyperRoot.isAttachedToWindow() || beforeRects == null || beforeRects.isEmpty()) {
            return;
        }
        final ViewTreeObserver vto = hyperRoot.getViewTreeObserver();
        if (!vto.isAlive()) return;
        if (pendingFlipListener != null) {
            vto.removeOnPreDrawListener(pendingFlipListener);
            pendingFlipListener = null;
        }
        mainHandler.removeCallbacks(restoreFlipClipTask);
        setFlipContainersClipped(false);
        final ViewTreeObserver.OnPreDrawListener listener = new ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                ViewTreeObserver curVto = hyperRoot.getViewTreeObserver();
                if (curVto.isAlive()) curVto.removeOnPreDrawListener(this);
                if (pendingFlipListener == this) pendingFlipListener = null;
                mainHandler.removeCallbacks(restoreFlipClipTask);
                mainHandler.postDelayed(restoreFlipClipTask, durationMs + 85L);
                flipAnimEndUptimeMs = SystemClock.uptimeMillis() + durationMs + 85L;

                int[] rootLoc = new int[2];
                hyperRoot.getLocationOnScreen(rootLoc);
                int rootW = Math.max(1, hyperRoot.getWidth());
                int rootH = Math.max(1, hyperRoot.getHeight());
                int[] loc = new int[2];
                float[] pScale = new float[2];

                for (final View v : getManagedSlotViews()) {
                    if (v == null || !v.isAttachedToWindow() || v.getVisibility() != View.VISIBLE) continue;
                    int w = v.getWidth(), h = v.getHeight();
                    if (w <= 0 || h <= 0) continue;

                    // Always read deterministic configured resting offsetY (NEVER trust stale v.getTranslationY()!)
                    final float endTy = getConfiguredSlotOffsetY(v);
                    v.setTranslationX(0f);
                    v.setTranslationY(endTy);
                    v.setScaleX(1f);
                    v.setScaleY(1f);
                    v.setAlpha(1f);

                    computeParentAccumulatedScale(v, pScale);
                    v.getLocationOnScreen(loc);
                    float newVisW = w * pScale[0];
                    float newVisH = h * pScale[1];
                    float newCx = loc[0] + newVisW * 0.5f;
                    float newCy = loc[1] + newVisH * 0.5f;

                    float normY = Math.max(0f, Math.min(1f, (newCy - rootLoc[1]) / rootH));
                    long stagger = Math.round(normY * 28f);

                    v.setPivotX(w * 0.5f);
                    v.setPivotY(h * 0.5f);

                    float[] old = beforeRects.get(v);
                    if (old != null) {
                        float dx = (old[0] - newCx) / pScale[0];
                        float dy = (old[1] - newCy) / pScale[1];
                        float maxDx = rootW * 0.85f;
                        float maxDy = rootH * 1.5f;
                        dx = Math.max(-maxDx, Math.min(maxDx, dx));
                        dy = Math.max(-maxDy, Math.min(maxDy, dy));
                        float sx = Math.max(0.75f, Math.min(1.35f, old[2] / Math.max(1f, newVisW)));
                        float sy = Math.max(0.75f, Math.min(1.35f, old[3] / Math.max(1f, newVisH)));

                        if (Math.abs(dx) < 0.7f && Math.abs(dy) < 0.7f
                                && Math.abs(sx - 1f) < 0.02f && Math.abs(sy - 1f) < 0.02f) {
                            continue;
                        }
                        v.setTranslationX(dx);
                        v.setTranslationY(endTy + dy);
                        v.setScaleX(sx);
                        v.setScaleY(sy);
                        v.animate()
                            .translationX(0f)
                            .translationY(endTy)
                            .scaleX(1f)
                            .scaleY(1f)
                            .alpha(1f)
                            .setStartDelay(stagger)
                            .setDuration(durationMs)
                            .setInterpolator(FLUID_SPRING)
                            .setUpdateListener(a -> invalidateKeyguardMirror())
                            .withEndAction(() -> {
                                v.setTranslationX(0f);
                                v.setTranslationY(getConfiguredSlotOffsetY(v));
                                v.setScaleX(1f);
                                v.setScaleY(1f);
                                v.setAlpha(1f);
                                invalidateKeyguardMirror();
                            })
                            .start();
                    } else {
                        v.setAlpha(0f);
                        v.setScaleX(0.86f);
                        v.setScaleY(0.86f);
                        v.setTranslationY(endTy + dp(3.5f));
                        v.animate()
                            .alpha(1f)
                            .scaleX(1f)
                            .scaleY(1f)
                            .translationY(endTy)
                            .setStartDelay(stagger + 24L)
                            .setDuration(Math.max(150L, Math.round(durationMs * 0.80f)))
                            .setInterpolator(SOFT_EASE)
                            .setUpdateListener(a -> invalidateKeyguardMirror())
                            .withEndAction(() -> {
                                v.setTranslationX(0f);
                                v.setTranslationY(getConfiguredSlotOffsetY(v));
                                v.setScaleX(1f);
                                v.setScaleY(1f);
                                v.setAlpha(1f);
                                invalidateKeyguardMirror();
                            })
                            .start();
                    }
                }
                return true;
            }
        };
        pendingFlipListener = listener;
        vto.addOnPreDrawListener(listener);
    }

    private void transitionToCurrentLayoutAnimated(boolean allowFlipAnim) {
        if (statusBarRoot == null || !cfg.enabled) return;
        ViewGroup host = statusBarIconsFrame != null ? statusBarIconsFrame : statusBarRoot;
        if (host == null) return;
        Map<View, float[]> before = allowFlipAnim ? snapshotSlotVisualRects() : null;
        cancelAllSlotAnimations();

        currentLayoutIsThreeRow = shouldUseThreeRowLayout();
        currentLayoutIsLandscapeCustom = isLandscapeCustomActive() && !currentLayoutIsThreeRow;
        Config ac = activeCfg();
        applyActiveProfileToWidgets(ac);
        attachWeatherAnim(host);
        buildOrUpdateOverlay(host);
        attachBatteryBar(host);
        syncStatusBarHeight();
        lastStatusIconsSignature = "";
        lastNotifIconsSignature = "";
        syncNotifIslandBehavior();
        syncBatteryIslandVisibility();
        syncFilteredNotifIcons();
        syncFilteredStatusIcons();
        syncAutoCollapse(false);
        syncKeyguardVisibility();
        if (allowFlipAnim && before != null && !before.isEmpty()) {
            animateFlipSlotsFrom(before, cfg.animDuration);
        }
        invalidateKeyguardMirror();
    }

    private void checkDynamicIslandState(boolean allowDebounceClose) {
        if (statusBarRoot == null || !cfg.enabled || isLandscapeStockMode()) return;
        int screenW = statusBarRoot.getWidth() > 0
            ? statusBarRoot.getWidth()
            : app.getResources().getDisplayMetrics().widthPixels;

        boolean rawShowing = measureDynamicIslandBounds(screenW, tmpIslandBounds);
        if (rawShowing) {
            mainHandler.removeCallbacks(islandCloseDebounceTask);
        } else if (islandCurrentlyShowing && allowDebounceClose) {
            // Brief 180ms hysteresis avoids flicker when switching between two Dynamic Island items
            mainHandler.removeCallbacks(islandCloseDebounceTask);
            mainHandler.postDelayed(islandCloseDebounceTask, 180L);
            return;
        }

        boolean showingChanged = (rawShowing != islandCurrentlyShowing);
        islandCurrentlyShowing = rawShowing;
        if (rawShowing) {
            detectedIslandLeftPx = tmpIslandBounds[0];
            detectedIslandRightPx = tmpIslandBounds[1];
        } else {
            detectedIslandLeftPx = -1;
            detectedIslandRightPx = -1;
        }

        boolean want3Row = shouldUseThreeRowLayout();
        boolean modeChanged = (want3Row != currentLayoutIsThreeRow);
        boolean boundsChanged = rawShowing && want3Row && cfg.islandAutoDetectWidth
            && (Math.abs(detectedIslandLeftPx - lastAppliedIslandLeftPx) >= 24
                || Math.abs(detectedIslandRightPx - lastAppliedIslandRightPx) >= 24);

        if (modeChanged) {
            Log.i(TAG, "Island state transition -> showing=" + islandCurrentlyShowing
                + " threeRow=" + want3Row + " indep3=" + cfg.islandIndependentConfig
                + " keepIcons=" + cfg.islandKeepIcons
                + " bounds=[" + detectedIslandLeftPx + "," + detectedIslandRightPx + "]");
            transitionToCurrentLayoutAnimated(cfg.islandAnimEnabled);
        } else if (boundsChanged || (showingChanged && want3Row)) {
            // Update column clip walls silently — NEVER interrupt in-flight widget FLIP or jerk the whole bar!
            updateThreeRowHorizontalGeometry();
            invalidateKeyguardMirror();
        }

        if (showingChanged) {
            if (!modeChanged) {
                syncNotifIslandBehavior();
                syncBatteryIslandVisibility();
                syncFilteredNotifIcons();
                syncFilteredStatusIcons();
                syncAutoCollapse(true);
                invalidateKeyguardMirror();
            }
            // Follow-up syncs catch HyperOS IslandMonitor updates (zero churn if icons unchanged!)
            mainHandler.removeCallbacks(islandIconsPostSyncTask);
            mainHandler.postDelayed(islandIconsPostSyncTask, 220L);
            mainHandler.postDelayed(islandIconsPostSyncTask, 480L);
        }
    }

    private void installControlCenterGuard(final View target, final boolean isFake) {
        if (target == null) return;
        if (isFake) {
            if (ccFakePreDrawHooked) return;
            ccFakePreDrawHooked = true;
        } else {
            if (ccStockPreDrawHooked) return;
            ccStockPreDrawHooked = true;
        }
        ViewTreeObserver.OnPreDrawListener listener = new ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                if (!cfg.enabled || !screenOn || !isDeviceInteractive()) return true;
                if (!isFake) syncControlCenterOcclusion();
                if (target.getParent() instanceof View) {
                    View parent = (View) target.getParent();
                    if (parent.getVisibility() != View.VISIBLE || !parent.isShown()) return true;
                }
                String mode = cfg.controlCenterBarMode != null ? cfg.controlCenterBarMode : "smart";
                if (isFake) {
                    if (!"off".equals(mode)) {
                        applyViewHiddenState(target, true);
                    }
                } else {
                    if ("hide_all".equals(mode)) {
                        applyViewHiddenState(target, true);
                    } else if ("smart".equals(mode)) {
                        updateSmartCcBarState();
                    }
                }
                return true;
            }
        };
        if (!isFake) {
            ccStockPreDrawListener = listener;
        }
        target.getViewTreeObserver().addOnPreDrawListener(listener);
    }

    /**
     * Prevents ios_plugin_mod (MiuiSystemUIPlugin / com.kashi.ios) OnPreDrawListeners attached to
     * NotificationShade's shared ViewTreeObserver from running un-cached Resources.getIdentifier()
     * scans & Settings.System IPCs at 120Hz when Control Center is closed, stationary, or screen off!
     * Runs strictly outside dispatchOnPreDraw() on mainHandler using public VTO remove/add APIs.
     */
    private void scheduleIosPluginGuardScan() {
        if (iosGuardScanPosted) return;
        if (controlCenterStockBar == null && keyguardStatusBar == null) return;
        iosGuardScanPosted = true;
        mainHandler.post(() -> {
            iosGuardScanPosted = false;
            wrapIosPluginPreDrawListeners();
        });
    }

    @SuppressWarnings("unchecked")
    private void wrapIosPluginPreDrawListeners() {
        View hostView = (controlCenterStockBar != null && controlCenterStockBar.isAttachedToWindow())
            ? controlCenterStockBar
            : ((keyguardStatusBar != null && keyguardStatusBar.isAttachedToWindow()) ? keyguardStatusBar : null);
        if (hostView == null) return;
        ViewTreeObserver vto = hostView.getViewTreeObserver();
        if (vto == null || !vto.isAlive()) return;

        try {
            if (!vtoReflectSearched) {
                vtoReflectSearched = true;
                vtoPreDrawField = findFieldRecursive(vto.getClass(), "mOnPreDrawListeners");
                if (vtoPreDrawField != null) vtoPreDrawField.setAccessible(true);
            }
            if (vtoPreDrawField == null) return;
            Object cowa = vtoPreDrawField.get(vto);
            if (cowa == null) return;
            if (cowaDataField == null) {
                cowaDataField = findFieldRecursive(cowa.getClass(), "mData");
                if (cowaDataField != null) cowaDataField.setAccessible(true);
            }
            if (cowaDataField == null) return;
            Object rawList = cowaDataField.get(cowa);
            if (!(rawList instanceof List)) return;

            List<ViewTreeObserver.OnPreDrawListener> snapshot = new ArrayList<>((List<ViewTreeObserver.OnPreDrawListener>) rawList);
            View defaultTarget = (controlCenterStockBar != null && controlCenterStockBar.getParent() instanceof View)
                ? (View) controlCenterStockBar.getParent()
                : controlCenterStockBar;

            int newlyWrapped = 0;
            int totalWrapped = 0;
            for (ViewTreeObserver.OnPreDrawListener l : snapshot) {
                if (l == null) continue;
                if (l instanceof IosPluginGatedPreDrawListener) {
                    totalWrapped++;
                    continue;
                }
                if (!isIosPluginPreDrawListener(l)) continue;
                View target = extractListenerTargetView(l, defaultTarget);
                vto.removeOnPreDrawListener(l);
                vto.addOnPreDrawListener(new IosPluginGatedPreDrawListener(l, target, vto));
                newlyWrapped++;
                totalWrapped++;
            }
            if (newlyWrapped > 0) {
                // Keep our smart CC alignment listener AFTER ios_plugin_mod's wrapped listeners!
                if (ccStockPreDrawListener != null) {
                    vto.removeOnPreDrawListener(ccStockPreDrawListener);
                    vto.addOnPreDrawListener(ccStockPreDrawListener);
                }
                if (totalWrapped != lastWrappedIosListenerCount) {
                    lastWrappedIosListenerCount = totalWrapped;
                    Log.i(TAG, "Coexistence guard wrapped " + newlyWrapped + " ios_plugin_mod OnPreDrawListener(s) (total=" + totalWrapped + ")");
                }
            }
        } catch (Throwable t) {
            Log.w(TAG, "wrapIosPluginPreDrawListeners: " + t.getMessage());
        }
    }

    private static boolean isIosPluginPreDrawListener(ViewTreeObserver.OnPreDrawListener l) {
        String name = l.getClass().getName();
        if (name.startsWith("com.hyperstatusbar.") || name.startsWith("android.")
                || name.startsWith("androidx.") || name.startsWith("com.android.systemui.")
                || name.startsWith("com.miui.") || name.startsWith("miui.")) {
            return false;
        }
        if (name.contains("kashi")) return true;
        // Unique signature of ios_plugin_mod's obfuscator: combining diacritical marks (U+0300..U+036F)
        for (int i = 0; i < name.length(); i++) {
            char ch = name.charAt(i);
            if (ch >= '\u0300' && ch <= '\u036F') return true;
        }
        return false;
    }

    private View extractListenerTargetView(Object listener, View fallback) {
        Class<?> cls = listener.getClass();
        while (cls != null && cls != Object.class) {
            try {
                for (Field f : cls.getDeclaredFields()) {
                    f.setAccessible(true);
                    Object val = f.get(listener);
                    if (val instanceof View) {
                        return (View) val;
                    }
                    if (val instanceof java.lang.ref.Reference) {
                        Object ref = ((java.lang.ref.Reference<?>) val).get();
                        if (ref instanceof View) return (View) ref;
                    }
                }
            } catch (Throwable ignored) {
            }
            cls = cls.getSuperclass();
        }
        return fallback;
    }

    private boolean isViewVisiblyShown(View v) {
        if (v == null || !v.isAttachedToWindow() || !v.isShown()) return false;
        View cur = v;
        for (int depth = 0; depth < 12 && cur != null; depth++) {
            if (cur.getVisibility() != View.VISIBLE) return false;
            if (cur.getAlpha() <= 0.005f) return false;
            Object p = cur.getParent();
            cur = (p instanceof View) ? (View) p : null;
        }
        return true;
    }

    /**
     * Lightweight gating wrapper around ios_plugin_mod's OnPreDrawListeners:
     * - 0% CPU when screen is off / Dozing or when Control Center / target view is hidden (allows 1 close frame).
     * - Smooth 60fps updates while Control Center is actively opening/closing/scrolling.
     * - Gentle 400ms idle refresh when Control Center is open & stationary (breaks 120Hz self-redraw loop!).
     */
    private final class IosPluginGatedPreDrawListener implements ViewTreeObserver.OnPreDrawListener {
        private final ViewTreeObserver.OnPreDrawListener delegate;
        private final java.lang.ref.WeakReference<View> targetRef;
        private final ViewTreeObserver vto;
        private boolean wasVisible = false;
        private long lastRunMs = 0L;
        private long lastMotionMs = 0L;
        private int lastMotionSig = 0;
        private final int[] locTmp = new int[2];

        IosPluginGatedPreDrawListener(ViewTreeObserver.OnPreDrawListener delegate, View target, ViewTreeObserver vto) {
            this.delegate = delegate;
            this.targetRef = new java.lang.ref.WeakReference<>(target);
            this.vto = vto;
        }

        private int computeMotionSignature(View target) {
            int h = target.getWidth() * 31 + target.getHeight();
            h = h * 31 + Math.round(target.getAlpha() * 200f);
            h = h * 31 + Math.round(target.getTranslationY() * 2f);
            h = h * 31 + Math.round(target.getScaleY() * 200f);
            target.getLocationOnScreen(locTmp);
            h = h * 31 + (locTmp[1] >> 1);
            if (controlCenterStockBar != null && controlCenterStockBar.getParent() instanceof View) {
                View hdr = (View) controlCenterStockBar.getParent();
                h = h * 31 + hdr.getVisibility();
                h = h * 31 + Math.round(hdr.getAlpha() * 200f);
                h = h * 31 + Math.round(hdr.getTranslationY() * 2f);
            }
            if (ccIosBatteryView != null && ccIosBatteryView.isAttachedToWindow()) {
                h = h * 31 + Math.round(ccIosBatteryView.getAlpha() * 200f);
            }
            if (ccIosSimLine1 != null && ccIosSimLine1.isAttachedToWindow()) {
                h = h * 31 + Math.round(ccIosSimLine1.getAlpha() * 200f);
            }
            return h;
        }

        @Override
        public boolean onPreDraw() {
            View target = targetRef.get();
            if (target == null || !target.isAttachedToWindow()) {
                try {
                    if (vto.isAlive()) vto.removeOnPreDrawListener(this);
                } catch (Throwable ignored) {
                }
                return true;
            }
            if (!screenOn || !isDeviceInteractive()) {
                wasVisible = false;
                return true;
            }
            boolean visible = isViewVisiblyShown(target);
            if (!visible) {
                if (wasVisible) {
                    // Run exactly 1 cleanup pass when Control Center finishes closing
                    wasVisible = false;
                    lastRunMs = SystemClock.uptimeMillis();
                    return delegate.onPreDraw();
                }
                return true; // Control Center is closed -> 0ms CPU!
            }
            long now = SystemClock.uptimeMillis();
            int sig = computeMotionSignature(target);
            if (!wasVisible || sig != lastMotionSig) {
                wasVisible = true;
                lastMotionSig = sig;
                lastMotionMs = now;
                if (now - lastRunMs >= 16L) { // Smooth 60fps during swipe/open/close
                    lastRunMs = now;
                    return delegate.onPreDraw();
                }
                return true;
            }
            // Open & stationary: keep battery/SIM/rot live at 2.5Hz while breaking 120Hz self-redraw loop!
            long minInterval = (now - lastMotionMs < 350L) ? 24L : 400L;
            if (now - lastRunMs >= minInterval) {
                lastRunMs = now;
                return delegate.onPreDraw();
            }
            return true;
        }
    }

    @SuppressWarnings("unchecked")
    private View findViewByClassOrId(String classPart, String idName) {
        try {
            Class<?> wmgCls = Class.forName("android.view.WindowManagerGlobal");
            Method getInst = wmgCls.getDeclaredMethod("getInstance");
            Object wmg = getInst.invoke(null);
            Field viewsField = wmgCls.getDeclaredField("mViews");
            viewsField.setAccessible(true);
            List<View> views = (List<View>) viewsField.get(wmg);
            if (views == null) return null;
            int targetId = app.getResources().getIdentifier(idName, "id", "com.android.systemui");
            for (View root : new ArrayList<>(views)) {
                View match = findViewRecursive(root, classPart, targetId);
                if (match != null) return match;
            }
        } catch (Throwable t) {
            Log.e(TAG, "findViewByClassOrId(" + idName + ") failed: " + t.getMessage());
        }
        return null;
    }

    private View findViewRecursive(View v, String classPart, int targetId) {
        if (v == null) return null;
        String clsName = v.getClass().getName();
        if (clsName.contains(classPart) || (targetId != 0 && v.getId() == targetId)) {
            return v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) v;
            for (int i = 0; i < vg.getChildCount(); i++) {
                View r = findViewRecursive(vg.getChildAt(i), classPart, targetId);
                if (r != null) return r;
            }
        }
        return null;
    }

    private void installStatusBarPreDrawGuard() {
        if (statusBarRoot == null || statusBarPreDrawHooked) return;
        statusBarPreDrawHooked = true;
        statusBarRoot.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                if (!screenOn || !isDeviceInteractive()) return true;
                if (cfg.enabled) {
                    // Instant wake (0ms lag) when returning from a fullscreen game or swiping top bar in-game
                    if (immersivePaused && screenOn && statusBarRoot.isShown()) {
                        exitImmersivePause();
                    }
                    if (isLandscapeStockMode()) {
                        enforceLandscapeStockBarVisible();
                        return true;
                    }
                    // Frame-exact anti-twitch guard: prevent HyperOS BurnIn / padding updates from shifting the whole bar
                    if (statusBarRoot.getPaddingLeft() != 0 || statusBarRoot.getPaddingRight() != 0) {
                        statusBarRoot.setPadding(0, statusBarRoot.getPaddingTop(), 0, statusBarRoot.getPaddingBottom());
                    }
                    if (statusBarIconsFrame != null) {
                        if (statusBarIconsFrame.getPaddingLeft() != 0 || statusBarIconsFrame.getPaddingRight() != 0) {
                            statusBarIconsFrame.setPadding(0, 0, 0, 0);
                        }
                        if (Math.abs(statusBarIconsFrame.getTranslationX()) > 0.01f) {
                            statusBarIconsFrame.setTranslationX(0f);
                        }
                        if (Math.abs(statusBarIconsFrame.getTranslationY()) > 0.01f) {
                            statusBarIconsFrame.setTranslationY(0f);
                        }
                    }
                    if (statusBarContents != null) {
                        if (statusBarContents.getVisibility() != View.INVISIBLE) {
                            statusBarContents.setVisibility(View.INVISIBLE);
                        }
                        if (statusBarContents.getAlpha() != 0f) {
                            statusBarContents.setAlpha(0f);
                        }
                    }
                    // Sync alpha of Compose-bypassed overlays (WeatherAnimView / BatteryBarView) with statusBarRoot
                    float sbAlpha = statusBarRoot.getAlpha();
                    if (weatherAnimView != null && weatherAnimView.getParent() != statusBarIconsFrame) {
                        if (Math.abs(weatherAnimView.getAlpha() - sbAlpha) > 0.01f) {
                            weatherAnimView.setAlpha(sbAlpha);
                        }
                    }
                    if (batteryBarView != null && batteryBarView.getParent() != statusBarIconsFrame) {
                        if (Math.abs(batteryBarView.getAlpha() - sbAlpha) > 0.01f) {
                            batteryBarView.setAlpha(sbAlpha);
                        }
                    }
                    // When user chooses stock lockscreen bar (showOnLockscreen=false), prevent hyperRoot from ever overlapping it
                    if (!cfg.showOnLockscreen && hyperRoot != null) {
                        int want = isOnLockscreen() ? View.GONE : View.VISIBLE;
                        if (hyperRoot.getVisibility() != want) {
                            hyperRoot.setVisibility(want);
                        }
                    }
                }
                return true;
            }
        });
    }

    private void installKeyguardPreDrawGuard() {
        if (keyguardStatusBar == null || keyguardPreDrawHooked) return;
        keyguardPreDrawHooked = true;
        keyguardStatusBar.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                if (!screenOn || !isDeviceInteractive()) return true;
                if (shouldMirrorKeyguard() && keyguardStatusBar != null && isKeyguardBarVisible()) {
                    for (int i = 0; i < keyguardStatusBar.getChildCount(); i++) {
                        View ch = keyguardStatusBar.getChildAt(i);
                        if (ch == null || ch == keyguardMirrorView) continue;
                        if (ch.getVisibility() != View.INVISIBLE) {
                            ch.setVisibility(View.INVISIBLE);
                        }
                        if (ch.getAlpha() != 0f) {
                            ch.setAlpha(0f);
                        }
                    }
                    if (keyguardStatusBar.getPaddingLeft() != 0 || keyguardStatusBar.getPaddingRight() != 0) {
                        keyguardStatusBar.setPadding(0, keyguardStatusBar.getPaddingTop(), 0, keyguardStatusBar.getPaddingBottom());
                    }
                }
                return true;
            }
        });
    }

    @SuppressWarnings("unchecked")
    private ViewGroup findKeyguardStatusBarView() {
        try {
            Class<?> wmgCls = Class.forName("android.view.WindowManagerGlobal");
            Method getInst = wmgCls.getDeclaredMethod("getInstance");
            Object wmg = getInst.invoke(null);
            Field viewsField = wmgCls.getDeclaredField("mViews");
            viewsField.setAccessible(true);
            List<View> views = (List<View>) viewsField.get(wmg);
            if (views == null) return null;
            int kgId = app.getResources().getIdentifier("keyguard_status_bar", "id", "com.android.systemui");
            for (View root : new ArrayList<>(views)) {
                View match = findKeyguardBarRecursive(root, kgId);
                if (match instanceof ViewGroup) return (ViewGroup) match;
            }
        } catch (Throwable t) {
            Log.e(TAG, "findKeyguardStatusBarView failed: " + t.getMessage());
        }
        return null;
    }

    private View findKeyguardBarRecursive(View v, int kgId) {
        if (v == null) return null;
        String clsName = v.getClass().getName();
        if (clsName.contains("KeyguardStatusBarView")
            || (kgId != 0 && v.getId() == kgId && v instanceof ViewGroup)) {
            return v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) v;
            for (int i = 0; i < vg.getChildCount(); i++) {
                View r = findKeyguardBarRecursive(vg.getChildAt(i), kgId);
                if (r != null) return r;
            }
        }
        return null;
    }

    private void discoverKeyguardViews(ViewGroup kgRoot) {
        keyguardStatusBarContent = findByIdName(kgRoot, "keyguard_status_bar_content");
        if (keyguardStatusBarContent == null && kgRoot.getChildCount() > 0) {
            View c0 = kgRoot.getChildAt(0);
            if (c0 != keyguardMirrorView) keyguardStatusBarContent = c0;
        }
        keyguardStockBattery = findByIdName(kgRoot, "battery");
        if (keyguardStockBattery == null) keyguardStockBattery = findByIdName(kgRoot, "battery_meter_view");

        View carrier = findByIdName(kgRoot, "keyguard_carrier_text");
        if (carrier == null) carrier = findByIdName(kgRoot, "carrier_text");
        if (carrier instanceof TextView) {
            keyguardTintSource = (TextView) carrier;
        } else {
            keyguardTintSource = findFirstTextView(kgRoot);
        }
    }

    private TextView findFirstTextView(View v) {
        if (v == null || v == keyguardMirrorView) return null;
        if (v instanceof TextView) return (TextView) v;
        if (v instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) v;
            for (int i = 0; i < vg.getChildCount(); i++) {
                TextView tv = findFirstTextView(vg.getChildAt(i));
                if (tv != null) return tv;
            }
        }
        return null;
    }

    private void attachKeyguardMirror() {
        if (keyguardStatusBar == null) return;
        if (keyguardMirrorView == null) {
            keyguardMirrorView = new KeyguardMirrorView(app);
            keyguardMirrorView.setTag(KEYGUARD_MIRROR_TAG);
        }
        if (keyguardMirrorView.getParent() != keyguardStatusBar) {
            detachFromParent(keyguardMirrorView);
            ViewGroup.LayoutParams lp = new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            );
            keyguardStatusBar.addView(keyguardMirrorView, lp);
        }
        // Mirror height override onto keyguard bar only when mirroring is active
        syncStatusBarHeight();
    }

    private void syncStatusBarHeight() {
        if (isLandscapeStockMode()) return;
        int baseH = cfg.statusBarHeightPx > 0 ? cfg.statusBarHeightPx : originalStatusBarHeight;
        int targetH;
        if (currentLayoutIsLandscapeCustom && !currentLayoutIsThreeRow) {
            targetH = cfg.landscapeHeightPx > 0 ? cfg.landscapeHeightPx : originalStatusBarHeight;
        } else if (currentLayoutIsThreeRow && cfg.islandHeightPx > 0) {
            targetH = cfg.islandHeightPx;
        } else {
            targetH = baseH;
        }
        if (statusBarRoot != null && statusBarRoot.getLayoutParams() != null && targetH > 0) {
            if (statusBarRoot.getLayoutParams().height != targetH) {
                statusBarRoot.getLayoutParams().height = targetH;
                statusBarRoot.setLayoutParams(statusBarRoot.getLayoutParams());
            }
        }
        if (keyguardStatusBar != null && keyguardStatusBar.getLayoutParams() != null && shouldMirrorKeyguard()) {
            int kgBase = cfg.statusBarHeightPx > 0 ? cfg.statusBarHeightPx : origKeyguardHeight;
            int kgTarget = (currentLayoutIsThreeRow && cfg.islandHeightPx > 0) ? cfg.islandHeightPx : kgBase;
            if (kgTarget > 0 && keyguardStatusBar.getLayoutParams().height != kgTarget) {
                keyguardStatusBar.getLayoutParams().height = kgTarget;
                keyguardStatusBar.setLayoutParams(keyguardStatusBar.getLayoutParams());
            }
        }
    }

    private class KeyguardMirrorView extends View {
        KeyguardMirrorView(Context ctx) {
            super(ctx);
            setClickable(false);
            setFocusable(false);
            setWillNotDraw(false);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            if (!shouldMirrorKeyguard()) return;
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;

            // Layer 1: Weather animation background (if enabled)
            Config ac = activeCfg();
            if (weatherAnimView != null && ac.weatherAnimEnabled) {
                if (weatherAnimView.getWidth() != w || weatherAnimView.getHeight() != h) {
                    weatherAnimView.measure(
                        MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY)
                    );
                    weatherAnimView.layout(0, 0, w, h);
                }
                if (weatherAnimView.getWidth() > 0 && weatherAnimView.getHeight() > 0) {
                    canvas.save();
                    weatherAnimView.draw(canvas);
                    canvas.restore();
                }
            }

            // Layer 2: Exact 2-row / 3-row HyperStatusBar layout
            if (hyperRoot != null) {
                if (hyperRoot.getWidth() != w || hyperRoot.getHeight() != h || hyperRoot.isLayoutRequested()) {
                    hyperRoot.measure(
                        MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY)
                    );
                    hyperRoot.layout(0, 0, w, h);
                }
                if (hyperRoot.getWidth() > 0 && hyperRoot.getHeight() > 0) {
                    canvas.save();
                    hyperRoot.draw(canvas);
                    canvas.restore();
                }
            }

            // Layer 3: Battery energy bar (respects batteryBarLockscreen setting)
            if (batteryBarView != null && ac.batteryBarEnabled && ac.batteryBarLockscreen) {
                if (batteryBarView.getWidth() != w || batteryBarView.getHeight() <= 0) {
                    batteryBarView.measure(
                        MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(h, MeasureSpec.AT_MOST)
                    );
                    batteryBarView.layout(0, 0, w, batteryBarView.getMeasuredHeight());
                }
                if (batteryBarView.getWidth() > 0 && batteryBarView.getHeight() > 0) {
                    canvas.save();
                    if ("bottom".equals(ac.batteryBarStyle)) {
                        canvas.translate(0f, h - batteryBarView.getHeight());
                    }
                    batteryBarView.draw(canvas);
                    canvas.restore();
                }
            }
        }
    }

    @SuppressWarnings("unchecked")
    private ViewGroup findMiuiStatusBarView() {
        try {
            Class<?> wmgCls = Class.forName("android.view.WindowManagerGlobal");
            Method getInst = wmgCls.getDeclaredMethod("getInstance");
            Object wmg = getInst.invoke(null);
            Field viewsField = wmgCls.getDeclaredField("mViews");
            viewsField.setAccessible(true);
            List<View> views = (List<View>) viewsField.get(wmg);
            if (views == null) return null;
            int sbId = app.getResources().getIdentifier("status_bar", "id", "com.android.systemui");
            for (View root : new ArrayList<>(views)) {
                View match = findStatusBarRecursive(root, sbId);
                if (match instanceof ViewGroup) return (ViewGroup) match;
            }
        } catch (Throwable t) {
            Log.e(TAG, "findMiuiStatusBarView failed: " + t.getMessage());
        }
        return null;
    }

    private View findStatusBarRecursive(View v, int sbId) {
        if (v == null) return null;
        if (v.getClass().getName().contains("MiuiPhoneStatusBarView")
            || (sbId != 0 && v.getId() == sbId && v instanceof ViewGroup)) {
            return v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) v;
            for (int i = 0; i < vg.getChildCount(); i++) {
                View r = findStatusBarRecursive(vg.getChildAt(i), sbId);
                if (r != null) return r;
            }
        }
        return null;
    }

    private void discoverStockViews(ViewGroup root) {
        View iconsV = findByIdName(root, "status_bar_icons");
        statusBarIconsFrame = (iconsV instanceof FrameLayout) ? (FrameLayout) iconsV : null;
        statusBarContents = findByIdName(root, "status_bar_contents");
        stockClock = findByIdName(root, "clock");

        // Keep stock notification_icon_area untouched in statusBarContents; we mirror its icons into filteredNotifIconsBox
        // so HyperOS NotificationContainerIslandMonitor & Folme can NEVER hide or shrink notification icons!
        stockNotifArea = findByIdName(root, "notification_icon_area");
        stockFullscreenNotifArea = findByIdName(root, "fullscreen_notification_icon_area");
        if (stockNotifArea == null) {
            stockNotifArea = stockFullscreenNotifArea;
        }
        notifIconContainer = findNotificationIconContainer(stockNotifArea);
        fullscreenNotifContainer = findNotificationIconContainer(stockFullscreenNotifArea);
        notifIslandReflectSearched = false;
        notifHierarchyHooked = false;

        View si = findByIdName(root, "statusIcons");
        stockStatusIcons = (si instanceof ViewGroup) ? (ViewGroup) si : null;
        stockBattery = findByIdName(root, "battery");
        if (stockBattery == null) stockBattery = findByIdName(root, "battery_meter_view");
        if (stockBatteryMirrorView != null && stockBattery != null) {
            stockBatteryMirrorView.setSource(stockBattery);
        }
        stockPrivacyArea = findByIdName(root, "privacy_area");
    }

    private void rememberOriginal(View v) {
        if (v != null && !origParents.containsKey(v) && v.getParent() instanceof ViewGroup) {
            ViewGroup p = (ViewGroup) v.getParent();
            origParents.put(v, p);
            origIndices.put(v, p.indexOfChild(v));
            origLps.put(v, v.getLayoutParams());
        }
    }

    @SuppressWarnings("unchecked")
    private <T extends View> T findByIdName(View root, String name) {
        int id = app.getResources().getIdentifier(name, "id", "com.android.systemui");
        if (id == 0) return null;
        return (T) root.findViewById(id);
    }

    public void applyAll() {
        syncGesturePillState();
        if (statusBarRoot == null) return;
        ViewGroup host = statusBarIconsFrame != null ? statusBarIconsFrame : statusBarRoot;

        // Disabled -> cleanly restore stock
        if (!cfg.enabled) {
            if (stockPrivacyArea != null) stockPrivacyArea.setVisibility(View.VISIBLE);
            restoreStockLayout();
            return;
        }

        isLandscape = detectLandscape();
        lastDisplayRotation = readCurrentDisplayRotation();

        // Stock status bar when rotated to Landscape ("stock" mode)
        if (isLandscapeStockMode()) {
            enforceLandscapeStockBarVisible();
            return;
        }
        currentLayoutIsLandscapeStock = false;

        // Remove hidden HyperOS rounded-corner / cutout horizontal paddings so 0 truly means flush 0px!
        enforceZeroHostEdgePadding();

        // Refresh live Dynamic Island detection before selecting active 2-row vs 3-row vs Landscape profile
        int screenW = statusBarRoot.getWidth() > 0
            ? statusBarRoot.getWidth()
            : app.getResources().getDisplayMetrics().widthPixels;
        islandCurrentlyShowing = measureDynamicIslandBounds(screenW, tmpIslandBounds);
        if (islandCurrentlyShowing) {
            detectedIslandLeftPx = tmpIslandBounds[0];
            detectedIslandRightPx = tmpIslandBounds[1];
        } else {
            detectedIslandLeftPx = -1;
            detectedIslandRightPx = -1;
        }
        currentLayoutIsThreeRow = shouldUseThreeRowLayout();
        currentLayoutIsLandscapeCustom = isLandscapeCustomActive() && !currentLayoutIsThreeRow;
        Config ac = activeCfg();

        // Hide stock status_bar_contents INVISIBLE + alpha=0 (keeps HyperOS controllers happy with zero ghost flash!)
        enforceStockContentsHidden();

        // Apply active profile (Landscape custom, 3-row independent, or 2-row base) to all widgets
        cancelAllSlotAnimations();
        applyActiveProfileToWidgets(ac);
        if (gestureHandler != null) {
            gestureHandler.applyConfig(cfg);
            statusBarRoot.setOnTouchListener(gestureHandler.isAnyGestureEnabled() ? gestureHandler : null);
        }
        if (weatherSyncManager != null) weatherSyncManager.applyConfig(cfg);
        customWifiView.pollWifiAsync();

        // Layer 1: Animated weather background overlay
        attachWeatherAnim(host);

        // Layer 2: Structured 2-row / 3-row / Landscape layout filling full width of status_bar_icons
        buildOrUpdateOverlay(host);

        // Layer 3: Battery energy bar on top or bottom edge
        attachBatteryBar(host);

        // Layer 4: Mirror onto MiuiKeyguardStatusBarView (Lockscreen + Notification Shade transition)
        attachKeyguardMirror();

        // Force status & notification icons re-sync on explicit config reload
        lastStatusIconsSignature = "";
        lastNotifIconsSignature = "";
        syncNotifIslandBehavior();
        syncBatteryIslandVisibility();
        syncFilteredNotifIcons();
        syncFilteredStatusIcons();
        syncAutoCollapse(false);
        syncAdaptiveTint();
        syncKeyguardVisibility();
        invalidateKeyguardMirror();
    }

    /**
     * On Android 17 / HyperOS 4, MiuiPhoneStatusBarView sits inside Jetpack Compose's
     * AndroidViewHolder -> AndroidComposeView -> ComposeView -> FrameLayout window root.
     * Hosting continuous overlays (WeatherAnimView, BatteryBarView) on the FrameLayout outside
     * AndroidComposeView avoids triggering SnapshotStateObserver + full Compose GraphicsLayer
     * re-recording on every ambient animation frame (~15% CPU savings)!
     */
    private ViewGroup resolveComposeBypassHost(ViewGroup fallback) {
        if (fallback == null) return null;
        boolean sawCompose = false;
        View cur = fallback;
        ViewGroup outsideFrame = null;
        for (int depth = 0; depth < 14 && cur != null; depth++) {
            String cls = cur.getClass().getName();
            if (cls.contains("AndroidComposeView") || cls.contains("ComposeView") || cls.contains("AndroidViewHolder")) {
                sawCompose = true;
            } else if (sawCompose && (cur instanceof FrameLayout || cur instanceof android.widget.RelativeLayout)) {
                outsideFrame = (ViewGroup) cur;
                break;
            }
            cur = (cur.getParent() instanceof View) ? (View) cur.getParent() : null;
        }
        return (sawCompose && outsideFrame != null) ? outsideFrame : fallback;
    }

    private void attachWeatherAnim(ViewGroup host) {
        ViewGroup targetHost = resolveComposeBypassHost(host);
        if (weatherAnimView.getParent() != targetHost) {
            detachFromParent(weatherAnimView);
            weatherAnimView.setTag(WEATHER_ANIM_TAG);
            ViewGroup.LayoutParams lp = (targetHost instanceof android.widget.RelativeLayout)
                ? new android.widget.RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                : new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            targetHost.addView(weatherAnimView, 0, lp);
            if (targetHost != host) {
                Log.w(TAG, "WeatherAnimView mounted on Compose-bypass host: " + targetHost.getClass().getName());
            }
        }
        weatherAnimView.applyConfig(activeCfg());
    }

    private void attachBatteryBar(ViewGroup host) {
        Config ac = activeCfg();
        ViewGroup targetHost = resolveComposeBypassHost(host);
        ViewGroup.LayoutParams lp;
        if (targetHost instanceof android.widget.RelativeLayout) {
            android.widget.RelativeLayout.LayoutParams rlp = new android.widget.RelativeLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            );
            rlp.addRule("bottom".equals(ac.batteryBarStyle)
                ? android.widget.RelativeLayout.ALIGN_PARENT_BOTTOM
                : android.widget.RelativeLayout.ALIGN_PARENT_TOP);
            lp = rlp;
        } else {
            FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            );
            flp.gravity = "bottom".equals(ac.batteryBarStyle) ? Gravity.BOTTOM : Gravity.TOP;
            lp = flp;
        }
        if (batteryBarView.getParent() != targetHost) {
            detachFromParent(batteryBarView);
            batteryBarView.setTag(BATBAR_TAG);
            targetHost.addView(batteryBarView, lp);
        } else {
            batteryBarView.setLayoutParams(lp);
        }
        batteryBarView.applyConfig(ac);
        batteryBarView.updateBattery(batteryLevel, batteryCharging);
        batteryBarView.bringToFront();
    }

    private void buildOrUpdateOverlay(ViewGroup host) {
        if (hyperRoot == null) {
            hyperRoot = new LinearLayout(app);
            hyperRoot.setTag(OVERLAY_TAG);
            hyperRoot.setClipChildren(true);
            hyperRoot.setClipToPadding(true);
        }
        if (hyperRoot.getParent() != host) {
            detachFromParent(hyperRoot);
            host.addView(hyperRoot, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            ));
        }

        // Base outer vertical padding (top & bottom independently adjustable!)
        boolean want3Row = shouldUseThreeRowLayout();
        currentLayoutIsThreeRow = want3Row;
        currentLayoutIsLandscapeCustom = isLandscapeCustomActive() && !want3Row;
        boolean landC = currentLayoutIsLandscapeCustom;
        leftIs3RowActive = false;
        rightIs3RowActive = false;
        islandCenterSpacer = null;
        for (int i = 0; i < 3; i++) {
            left3Wraps[i] = null; right3Wraps[i] = null;
            left3Boxes[i] = null; right3Boxes[i] = null;
        }

        Config ac = activeCfg();
        int topM = want3Row ? cfg.islandMarginTop : (landC ? cfg.landscapeMarginTop : cfg.marginTop);
        int botM = want3Row ? cfg.islandMarginBottom : (landC ? cfg.landscapeMarginBottom : cfg.marginBottom);
        int padTop = dpInt(topM * 0.5f) + (ac.batteryBarEnabled && !"bottom".equals(ac.batteryBarStyle) ? dpInt(ac.batteryBarThickness + 0.5f) : 0);
        int padBot = dpInt(botM * 0.5f) + (ac.batteryBarEnabled && "bottom".equals(ac.batteryBarStyle) ? dpInt(ac.batteryBarThickness + 0.5f) : 0);
        int baseH = dpInt((want3Row ? cfg.islandMarginHoriz : (landC ? cfg.landscapeMarginHoriz : cfg.marginHoriz)) * 0.5f);
        int[] landCut = new int[2];
        if (landC || (isLandscape && cfg.landscapeCutoutAvoid)) {
            readLandscapeCutoutInsets(landCut);
        }
        hyperRoot.setPadding(baseH + landCut[0], padTop, baseH + landCut[1], padBot);
        hyperRoot.removeAllViews();

        if (want3Row) {
            buildThreeRowOverlay(baseH);
            syncStatusBarHeight();
            hookNotifHierarchyListener();
            return;
        }

        lastAppliedIslandLeftPx = -1;
        lastAppliedIslandRightPx = -1;
        syncStatusBarHeight();

        topLeftBox = makeRowBox(Gravity.START | Gravity.CENTER_VERTICAL);
        bottomLeftBox = makeRowBox(Gravity.START | Gravity.CENTER_VERTICAL);
        topRightBox = makeRowBox(Gravity.END | Gravity.CENTER_VERTICAL);
        bottomRightBox = makeRowBox(Gravity.END | Gravity.CENTER_VERTICAL);
        centerBox = makeRowBox(Gravity.CENTER);
        float baseScale = landC ? (cfg.landscapeScale / 100f) : 1f;
        float r1Dy = dp((landC ? cfg.landscapeRow1OffsetY : cfg.row1OffsetY) * 0.5f);
        float r2Dy = dp((landC ? cfg.landscapeRow2OffsetY : cfg.row2OffsetY) * 0.5f);
        topLeftBox.setTranslationY(r1Dy);
        topRightBox.setTranslationY(r1Dy);
        bottomLeftBox.setTranslationY(r2Dy);
        bottomRightBox.setTranslationY(r2Dy);
        topLeftBox.setScaleX(baseScale); topLeftBox.setScaleY(baseScale);
        bottomLeftBox.setScaleX(baseScale); bottomLeftBox.setScaleY(baseScale);
        topRightBox.setScaleX(baseScale); topRightBox.setScaleY(baseScale);
        bottomRightBox.setScaleX(baseScale); bottomRightBox.setScaleY(baseScale);
        centerBox.setScaleX(baseScale); centerBox.setScaleY(baseScale);
        attachScalePivotGuard(topLeftBox, true);
        attachScalePivotGuard(bottomLeftBox, true);
        attachScalePivotGuard(topRightBox, false);
        attachScalePivotGuard(bottomRightBox, false);
        leftCol = null;
        rightCol = null;
        leftCollapseState = -1;
        rightCollapseState = -1;

        int camW = landC ? 0 : computeCameraWidthPx();
        float leftW = landC ? cfg.landscapeLeftRatio : cfg.leftRatio;
        float rightW = 100f - leftW;

        int r1L = dpInt((landC ? cfg.landscapeRow1MarginLeft : cfg.row1MarginLeft) * 0.5f);
        int r1R = dpInt((landC ? cfg.landscapeRow1MarginRight : cfg.row1MarginRight) * 0.5f);
        int r2L = dpInt((landC ? cfg.landscapeRow2MarginLeft : cfg.row2MarginLeft) * 0.5f);
        int r2R = dpInt((landC ? cfg.landscapeRow2MarginRight : cfg.row2MarginRight) * 0.5f);
        int rGap = dpInt((landC ? cfg.landscapeRowGap : cfg.rowGap) * 0.5f);
        int sGap = landC ? cfg.landscapeSlotGap : cfg.slotGap;

        List<String> slTL = landC ? cfg.landscapeTopLeft : cfg.topLeft;
        List<String> slBL = landC ? cfg.landscapeBottomLeft : cfg.bottomLeft;
        List<String> slTR = landC ? cfg.landscapeTopRight : cfg.topRight;
        List<String> slBR = landC ? cfg.landscapeBottomRight : cfg.bottomRight;
        List<String> slC = landC ? cfg.landscapeCenter : cfg.center;

        boolean effectiveDual = landC
            ? cfg.landscapeDualRow
            : (cfg.dualRowEnabled && !(isLandscape && "auto_single".equals(cfg.landscapeMode)));
        boolean effClockSpan = !landC && cfg.clockSpan2Rows;
        boolean legacyAsymCam = !landC && !cfg.autoCollapseLeft && !cfg.autoCollapseRight
            && ("top".equals(cfg.cameraPosition) || "bottom".equals(cfg.cameraPosition));
        useColumnDualRow = effectiveDual && !effClockSpan && !legacyAsymCam;

        if (useColumnDualRow) {
            // Independent Left & Right 2-row columns so either side can seamlessly auto-collapse to 1 centered row!
            hyperRoot.setOrientation(LinearLayout.HORIZONTAL);
            hyperRoot.setGravity(Gravity.CENTER_VERTICAL);

            leftCol = new LinearLayout(app);
            leftCol.setOrientation(LinearLayout.VERTICAL);
            leftCol.setGravity(Gravity.CENTER_VERTICAL);
            leftCol.setClipChildren(false);
            leftCol.setClipToPadding(false);

            LinearLayout.LayoutParams tlLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
            tlLp.setMarginStart(r1L);
            LinearLayout.LayoutParams blLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
            blLp.setMarginStart(r2L);
            blLp.topMargin = rGap;
            leftCol.addView(topLeftBox, tlLp);
            leftCol.addView(bottomLeftBox, blLp);

            rightCol = new LinearLayout(app);
            rightCol.setOrientation(LinearLayout.VERTICAL);
            rightCol.setGravity(Gravity.CENTER_VERTICAL);
            rightCol.setClipChildren(false);
            rightCol.setClipToPadding(false);

            LinearLayout.LayoutParams trLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
            trLp.setMarginEnd(r1R);
            LinearLayout.LayoutParams brLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
            brLp.setMarginEnd(r2R);
            brLp.topMargin = rGap;
            rightCol.addView(topRightBox, trLp);
            rightCol.addView(bottomRightBox, brLp);

            assembleRowWithCamera(hyperRoot, leftCol, rightCol, camW, leftW, rightW, true, slC);
        } else if (effectiveDual && !effClockSpan) {
            // Legacy asymmetric cameraPosition (top/bottom only) when auto-collapse is disabled
            hyperRoot.setOrientation(LinearLayout.VERTICAL);

            LinearLayout row1 = buildHorizontalRow(topLeftBox, topRightBox,
                ("top".equals(cfg.cameraPosition) || "both".equals(cfg.cameraPosition)) ? camW : 0,
                leftW, rightW, true, slC);
            row1.setPaddingRelative(r1L, 0, r1R, 0);

            LinearLayout row2 = buildHorizontalRow(bottomLeftBox, bottomRightBox,
                ("bottom".equals(cfg.cameraPosition) || "both".equals(cfg.cameraPosition)) ? camW : 0,
                leftW, rightW, false, slC);
            row2.setPaddingRelative(r2L, 0, r2R, 0);

            LinearLayout.LayoutParams r1Lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
            LinearLayout.LayoutParams r2Lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
            r2Lp.topMargin = rGap;
            hyperRoot.addView(row1, r1Lp);
            hyperRoot.addView(row2, r2Lp);
        } else if (effectiveDual) {
            // clockSpan2Rows == true
            hyperRoot.setOrientation(LinearLayout.HORIZONTAL);
            hyperRoot.setGravity(Gravity.CENTER_VERTICAL);
            hyperRoot.setPadding(baseH + landCut[0] + r1L, padTop, baseH + landCut[1] + r1R, padBot);

            LinearLayout leftSide = new LinearLayout(app);
            leftSide.setOrientation(LinearLayout.HORIZONTAL);
            leftSide.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            leftSide.setClipChildren(false);
            if (ac.clockShow) {
                detachFromParent(widgets.clockView);
                leftSide.addView(widgets.clockView, wrapLp());
            }
            LinearLayout leftRows = new LinearLayout(app);
            leftRows.setOrientation(LinearLayout.VERTICAL);
            leftRows.setGravity(Gravity.CENTER_VERTICAL);
            leftRows.setClipChildren(false);
            leftRows.addView(topLeftBox, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            leftRows.addView(bottomLeftBox, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            leftSide.addView(leftRows, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));

            LinearLayout rightSide = new LinearLayout(app);
            rightSide.setOrientation(LinearLayout.VERTICAL);
            rightSide.setGravity(Gravity.CENTER_VERTICAL);
            rightSide.setClipChildren(false);
            rightSide.addView(topRightBox, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            rightSide.addView(bottomRightBox, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

            assembleRowWithCamera(hyperRoot, leftSide, rightSide, camW, leftW, rightW, true, slC);
        } else {
            // Single-row mode uses Row 1 margins
            hyperRoot.setOrientation(LinearLayout.HORIZONTAL);
            hyperRoot.setGravity(Gravity.CENTER_VERTICAL);
            hyperRoot.setPadding(baseH + landCut[0] + r1L, padTop, baseH + landCut[1] + r1R, padBot);
            assembleRowWithCamera(hyperRoot, topLeftBox, topRightBox, camW, leftW, rightW, true, slC);
        }

        // Populate all slots into their configured quadrants
        populateBoxWithGap(topLeftBox, slTL, sGap);
        if (effectiveDual) populateBoxWithGap(bottomLeftBox, slBL, sGap);
        populateBoxWithGap(topRightBox, slTR, sGap);
        if (effectiveDual) populateBoxWithGap(bottomRightBox, slBR, sGap);
        populateBoxWithGap(centerBox, slC, sGap);

        applyIconBackground(topLeftBox);
        applyIconBackground(bottomLeftBox);
        applyIconBackground(topRightBox);
        applyIconBackground(bottomRightBox);
        applyIconBackground(centerBox);

        hookNotifHierarchyListener();
    }

    /** Builds the dedicated 3-row compact layout flanking Dynamic Island with zero overlap and full per-row customization. */
    private void buildThreeRowOverlay(int baseH) {
        hyperRoot.setOrientation(LinearLayout.HORIZONTAL);
        hyperRoot.setGravity(Gravity.CENTER_VERTICAL);

        String sides = cfg.islandApplySides != null ? cfg.islandApplySides : "both";
        leftIs3RowActive = "both".equals(sides) || "left".equals(sides);
        rightIs3RowActive = "both".equals(sides) || "right".equals(sides);
        useColumnDualRow = true;
        leftCollapseState = -1;
        rightCollapseState = -1;

        leftCol = new LinearLayout(app);
        leftCol.setOrientation(LinearLayout.VERTICAL);
        leftCol.setGravity(Gravity.CENTER_VERTICAL);
        leftCol.setClipChildren(true);
        leftCol.setClipToPadding(true);

        rightCol = new LinearLayout(app);
        rightCol.setOrientation(LinearLayout.VERTICAL);
        rightCol.setGravity(Gravity.CENTER_VERTICAL);
        rightCol.setClipChildren(true);
        rightCol.setClipToPadding(true);

        if (leftIs3RowActive) {
            List<List<String>> lSlots = new ArrayList<>(3);
            lSlots.add(cfg.islandRow1Left);
            lSlots.add(cfg.islandRow2Left);
            lSlots.add(cfg.islandRow3Left);
            int[] lMargins = {cfg.islandRow1MarginLeft, cfg.islandRow2MarginLeft, cfg.islandRow3MarginLeft};
            int[] lOffsets = {cfg.islandRow1OffsetY, cfg.islandRow2OffsetY, cfg.islandRow3OffsetY};
            populateThreeRowColumn(leftCol, true, lSlots, lMargins, lOffsets, left3Wraps, left3Boxes);
            topLeftBox = null;
            bottomLeftBox = null;
        } else {
            topLeftBox = makeRowBox(Gravity.START | Gravity.CENTER_VERTICAL);
            bottomLeftBox = makeRowBox(Gravity.START | Gravity.CENTER_VERTICAL);
            attachScalePivotGuard(topLeftBox, true);
            attachScalePivotGuard(bottomLeftBox, true);
            LinearLayout.LayoutParams tlLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
            tlLp.setMarginStart(dpInt(cfg.row1MarginLeft * 0.5f));
            LinearLayout.LayoutParams blLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
            blLp.setMarginStart(dpInt(cfg.row2MarginLeft * 0.5f));
            blLp.topMargin = dpInt(cfg.rowGap * 0.5f);
            leftCol.addView(topLeftBox, tlLp);
            leftCol.addView(bottomLeftBox, blLp);
            populateBoxWithGap(topLeftBox, cfg.topLeft, cfg.slotGap);
            populateBoxWithGap(bottomLeftBox, cfg.bottomLeft, cfg.slotGap);
            applyIconBackground(topLeftBox);
            applyIconBackground(bottomLeftBox);
        }

        if (rightIs3RowActive) {
            List<List<String>> rSlots = new ArrayList<>(3);
            rSlots.add(cfg.islandRow1Right);
            rSlots.add(cfg.islandRow2Right);
            rSlots.add(cfg.islandRow3Right);
            int[] rMargins = {cfg.islandRow1MarginRight, cfg.islandRow2MarginRight, cfg.islandRow3MarginRight};
            int[] rOffsets = {cfg.islandRow1OffsetY, cfg.islandRow2OffsetY, cfg.islandRow3OffsetY};
            populateThreeRowColumn(rightCol, false, rSlots, rMargins, rOffsets, right3Wraps, right3Boxes);
            topRightBox = null;
            bottomRightBox = null;
        } else {
            topRightBox = makeRowBox(Gravity.END | Gravity.CENTER_VERTICAL);
            bottomRightBox = makeRowBox(Gravity.END | Gravity.CENTER_VERTICAL);
            attachScalePivotGuard(topRightBox, false);
            attachScalePivotGuard(bottomRightBox, false);
            LinearLayout.LayoutParams trLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
            trLp.setMarginEnd(dpInt(cfg.row1MarginRight * 0.5f));
            LinearLayout.LayoutParams brLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
            brLp.setMarginEnd(dpInt(cfg.row2MarginRight * 0.5f));
            brLp.topMargin = dpInt(cfg.rowGap * 0.5f);
            rightCol.addView(topRightBox, trLp);
            rightCol.addView(bottomRightBox, brLp);
            populateBoxWithGap(topRightBox, cfg.topRight, cfg.slotGap);
            populateBoxWithGap(bottomRightBox, cfg.bottomRight, cfg.slotGap);
            applyIconBackground(topRightBox);
            applyIconBackground(bottomRightBox);
        }

        islandCenterSpacer = new Space(app);
        hyperRoot.addView(leftCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        hyperRoot.addView(islandCenterSpacer, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT));
        hyperRoot.addView(rightCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));

        updateThreeRowHorizontalGeometry();
    }

    private void populateThreeRowColumn(
            LinearLayout col, boolean isLeft,
            List<List<String>> rowSlots, int[] margins, int[] offsets,
            FrameLayout[] outWraps, LinearLayout[] outBoxes) {
        final float sc = cfg.islandRow3Scale / 100f;
        int rGap = dpInt(cfg.islandRowGap * 0.5f);

        for (int i = 0; i < 3; i++) {
            ScaledRowFrame wrap = new ScaledRowFrame(app, sc);
            wrap.setClipChildren(false);
            wrap.setClipToPadding(false);

            LinearLayout box = makeRowBox((isLeft ? Gravity.START : Gravity.END) | Gravity.CENTER_VERTICAL);
            box.setClipChildren(false);
            box.setClipToPadding(false);
            box.setScaleX(sc);
            box.setScaleY(sc);
            box.setTranslationY(dp(offsets[i] * 0.5f));
            attachScalePivotGuard(box, isLeft);

            populateBoxWithGap(box, rowSlots.get(i), cfg.islandSlotGap);
            applyIconBackground(box);

            FrameLayout.LayoutParams boxLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                (isLeft ? Gravity.START : Gravity.END) | Gravity.CENTER_VERTICAL
            );
            wrap.addView(box, boxLp);

            LinearLayout.LayoutParams wLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
            int mPx = dpInt(margins[i] * 0.5f);
            if (isLeft) wLp.setMarginStart(mPx);
            else wLp.setMarginEnd(mPx);
            if (i > 0) wLp.topMargin = rGap;
            col.addView(wrap, wLp);

            outWraps[i] = wrap;
            outBoxes[i] = box;
        }
    }

    /**
     * Gives scaled 3-row children a pre-scale width budget of (parentWidth / scale) so widgets
     * aren't prematurely truncated BEFORE scaleX shrinks them to fit beside Dynamic Island!
     */
    private static class ScaledRowFrame extends FrameLayout {
        private final float rowScale;

        ScaledRowFrame(Context ctx, float rowScale) {
            super(ctx);
            this.rowScale = Math.max(0.5f, Math.min(1.2f, rowScale));
        }

        @Override
        protected void measureChildWithMargins(View child, int parentWidthMeasureSpec, int widthUsed,
                                               int parentHeightMeasureSpec, int heightUsed) {
            int pwMode = MeasureSpec.getMode(parentWidthMeasureSpec);
            int pwSize = MeasureSpec.getSize(parentWidthMeasureSpec);
            int adjWSpec = (pwMode != MeasureSpec.UNSPECIFIED && pwSize > 0 && rowScale < 0.99f)
                ? MeasureSpec.makeMeasureSpec(Math.round(pwSize / rowScale), MeasureSpec.AT_MOST)
                : parentWidthMeasureSpec;
            int adjHSpec = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
            super.measureChildWithMargins(child, adjWSpec, widthUsed, adjHSpec, 0);
        }
    }

    private void updateThreeRowHorizontalGeometry() {
        if (!currentLayoutIsThreeRow || leftCol == null || rightCol == null || islandCenterSpacer == null) return;
        int screenW = statusBarRoot != null && statusBarRoot.getWidth() > 0
            ? statusBarRoot.getWidth()
            : app.getResources().getDisplayMetrics().widthPixels;
        int baseH = dpInt(cfg.islandMarginHoriz * 0.5f);
        int availW = Math.max(dpInt(120f), screenW - baseH * 2);

        int midPx;
        float leftWeight = cfg.islandLeftRatio;
        float rightWeight = 100f - cfg.islandLeftRatio;
        boolean useExactPx = false;
        int exactLeftPx = 0;
        int exactRightPx = 0;

        if (islandCurrentlyShowing && cfg.islandAutoDetectWidth
                && detectedIslandLeftPx >= 0 && detectedIslandRightPx > detectedIslandLeftPx) {
            int gapPx = dpInt(cfg.islandExtraGap);
            int minSide = dpInt(48f);
            exactLeftPx = Math.max(minSide, detectedIslandLeftPx - baseH - gapPx);
            exactRightPx = Math.max(minSide, (screenW - detectedIslandRightPx) - baseH - gapPx);
            midPx = Math.max(computeCameraWidthPx(), availW - exactLeftPx - exactRightPx);
            if (exactLeftPx + midPx + exactRightPx > availW) {
                int over = exactLeftPx + midPx + exactRightPx - availW;
                midPx = Math.max(computeCameraWidthPx(), midPx - over);
            }
            useExactPx = true;
            lastAppliedIslandLeftPx = detectedIslandLeftPx;
            lastAppliedIslandRightPx = detectedIslandRightPx;
        } else if (islandCurrentlyShowing || previewIslandForced) {
            int rawSpan = Math.round(screenW * (cfg.islandWidthPct / 100f)) + dpInt(cfg.islandExtraGap * 2);
            midPx = Math.max(computeCameraWidthPx(), Math.min(availW - dpInt(96f), rawSpan));
            lastAppliedIslandLeftPx = (screenW - midPx) / 2;
            lastAppliedIslandRightPx = lastAppliedIslandLeftPx + midPx;
        } else {
            // always_3row with no active island -> hug camera cutout tightly so rows get maximum width!
            midPx = computeCameraWidthPx();
            lastAppliedIslandLeftPx = -1;
            lastAppliedIslandRightPx = -1;
        }

        LinearLayout.LayoutParams lLp = (LinearLayout.LayoutParams) leftCol.getLayoutParams();
        LinearLayout.LayoutParams mLp = (LinearLayout.LayoutParams) islandCenterSpacer.getLayoutParams();
        LinearLayout.LayoutParams rLp = (LinearLayout.LayoutParams) rightCol.getLayoutParams();

        if (useExactPx) {
            lLp.width = exactLeftPx; lLp.weight = 0f;
            mLp.width = midPx; mLp.weight = 0f;
            rLp.width = exactRightPx; rLp.weight = 0f;
        } else {
            lLp.width = 0; lLp.weight = leftWeight;
            mLp.width = midPx; mLp.weight = 0f;
            rLp.width = 0; rLp.weight = rightWeight;
        }
        leftCol.setLayoutParams(lLp);
        islandCenterSpacer.setLayoutParams(mLp);
        rightCol.setLayoutParams(rLp);
    }

    private void attachScalePivotGuard(final View v, final boolean anchorStart) {
        if (v instanceof AnchoredRowLayout) {
            ((AnchoredRowLayout) v).setAnchorStart(anchorStart);
            return;
        }
        if (v == null) return;
        v.addOnLayoutChangeListener((view, l, t, r, b, ol, ot, or, ob) -> {
            view.setPivotX(anchorStart ? 0f : (r - l));
            view.setPivotY((b - t) * 0.5f);
        });
    }

    private void hookNotifHierarchyListener() {
        if (notifHierarchyHooked) return;
        ViewGroup container = notifIconContainer;
        if (container == null && stockNotifArea instanceof ViewGroup) {
            container = (ViewGroup) stockNotifArea;
            if (container.getChildCount() > 0 && container.getChildAt(0) instanceof ViewGroup) {
                container = (ViewGroup) container.getChildAt(0);
            }
        }
        if (container == null) return;
        notifHierarchyHooked = true;
        container.setOnHierarchyChangeListener(new ViewGroup.OnHierarchyChangeListener() {
            @Override
            public void onChildViewAdded(View parent, View child) {
                mainHandler.post(() -> {
                    if (screenOn && cfg.enabled && !isLandscapeStockMode()) {
                        lastNotifIconsSignature = "";
                        syncFilteredNotifIcons();
                        syncAutoCollapse(true);
                    }
                });
            }

            @Override
            public void onChildViewRemoved(View parent, View child) {
                mainHandler.post(() -> {
                    if (screenOn && cfg.enabled && !isLandscapeStockMode()) {
                        lastNotifIconsSignature = "";
                        syncFilteredNotifIcons();
                        syncAutoCollapse(true);
                    }
                });
            }
        });
    }

    private boolean hasActiveNotifications() {
        return filteredNotifIconsBox != null
            && filteredNotifIconsBox.getVisibility() == View.VISIBLE
            && filteredNotifIconsBox.getChildCount() > 0;
    }

    private int getIconVisibleStateRaw(View v) {
        Class<?> cls = v.getClass();
        Method m;
        if (visStateMethodCache.containsKey(cls)) {
            m = visStateMethodCache.get(cls);
        } else {
            try {
                m = cls.getMethod("getVisibleState");
            } catch (Throwable ignored) {
                m = null;
            }
            visStateMethodCache.put(cls, m);
        }
        if (m == null) return 0;
        try {
            Object st = m.invoke(v);
            if (st instanceof Integer) return (Integer) st;
        } catch (Throwable ignored) {
        }
        return 0;
    }

    private boolean isBlankText(TextView tv) {
        if (tv == null) return true;
        CharSequence t = tv.getText();
        return t == null || t.length() == 0;
    }

    private boolean isSlotVisuallyActive(String slot) {
        if (slot == null) return false;
        Config ac = activeCfg();
        switch (slot) {
            case "notifications":
                return hasActiveNotifications();
            case "status_icons":
                return filteredStatusIconsBox != null
                    && filteredStatusIconsBox.getVisibility() == View.VISIBLE
                    && filteredStatusIconsBox.getChildCount() > 0;
            case "wifi":
                return customWifiView != null && customWifiView.getVisibility() == View.VISIBLE;
            case "netspeed":
                return widgets != null
                    && !"none".equals(ac.netspeedStyle) && !"default".equals(ac.netspeedStyle)
                    && widgets.netSpeedView.getVisibility() == View.VISIBLE
                    && !isBlankText(widgets.netSpeedView);
            case "temp_info":
            case "device_info":
                return ac.tempInfoShow && widgets != null
                    && widgets.tempInfoView.getVisibility() == View.VISIBLE
                    && !isBlankText(widgets.tempInfoView);
            case "power_info":
                return ac.powerInfoShow && widgets != null
                    && widgets.powerInfoView.getVisibility() == View.VISIBLE
                    && !isBlankText(widgets.powerInfoView);
            case "sys_info":
                return ac.sysInfoShow && widgets != null
                    && widgets.sysInfoView.getVisibility() == View.VISIBLE
                    && !isBlankText(widgets.sysInfoView);
            case "custom_text":
                return ac.customTextShow && widgets != null
                    && widgets.customTextView.getVisibility() == View.VISIBLE
                    && !isBlankText(widgets.customTextView);
            case "weather":
                return ac.weatherShow && widgets != null
                    && widgets.weatherView.getVisibility() == View.VISIBLE
                    && !isBlankText(widgets.weatherView);
            case "clock":
                return ac.clockShow && (currentLayoutIsThreeRow || currentLayoutIsLandscapeCustom || !(cfg.dualRowEnabled && cfg.clockSpan2Rows));
            case "date":
                return ac.dateShow;
            case "mobile":
                return true;
            case "battery":
                return ac.batteryShowIcon && !isBatteryHiddenByIsland();
            default:
                return false;
        }
    }

    private boolean isQuadrantEmptyForCollapse(List<String> slots) {
        boolean notifOnly = "notif_only".equals(cfg.autoCollapseMode);
        if (slots == null || slots.isEmpty()) {
            return !notifOnly; // In "auto" mode empty quadrant collapses; in "notif_only" keep 2 rows unless notifications slot is here
        }
        boolean containsNotif = false;
        for (String s : slots) {
            if ("notifications".equals(s)) containsNotif = true;
            if (isSlotVisuallyActive(s)) return false;
        }
        return !notifOnly || containsNotif;
    }

    private void syncAutoCollapse(boolean animate) {
        if (!cfg.enabled || isLandscapeStockMode()) return;
        if (currentLayoutIsThreeRow) {
            syncThreeRowAutoCollapse(animate);
            // If one side remained 2-row, still run normal 2-row auto-collapse on that side
            boolean changed2 = false;
            if (!leftIs3RowActive && topLeftBox != null && bottomLeftBox != null) {
                int nextLeft = computeSideCollapseState(cfg.autoCollapseLeft, cfg.topLeft, cfg.bottomLeft);
                if (nextLeft != leftCollapseState) {
                    int prev = leftCollapseState;
                    leftCollapseState = nextLeft;
                    applySideCollapseVisuals(topLeftBox, bottomLeftBox, true, prev, nextLeft, animate);
                    changed2 = true;
                }
            }
            if (!rightIs3RowActive && topRightBox != null && bottomRightBox != null) {
                int nextRight = computeSideCollapseState(cfg.autoCollapseRight, cfg.topRight, cfg.bottomRight);
                if (nextRight != rightCollapseState) {
                    int prev = rightCollapseState;
                    rightCollapseState = nextRight;
                    applySideCollapseVisuals(topRightBox, bottomRightBox, false, prev, nextRight, animate);
                    changed2 = true;
                }
            }
            if (changed2) invalidateKeyguardMirror();
            return;
        }
        boolean landC = currentLayoutIsLandscapeCustom;
        boolean effDual = landC ? cfg.landscapeDualRow : cfg.dualRowEnabled;
        if (!effDual) return;
        if (!useColumnDualRow && (landC || !cfg.clockSpan2Rows)) return;

        boolean acLeft = landC ? cfg.landscapeAutoCollapseLeft : cfg.autoCollapseLeft;
        boolean acRight = landC ? cfg.landscapeAutoCollapseRight : cfg.autoCollapseRight;
        List<String> slTL = landC ? cfg.landscapeTopLeft : cfg.topLeft;
        List<String> slBL = landC ? cfg.landscapeBottomLeft : cfg.bottomLeft;
        List<String> slTR = landC ? cfg.landscapeTopRight : cfg.topRight;
        List<String> slBR = landC ? cfg.landscapeBottomRight : cfg.bottomRight;

        int nextLeft = computeSideCollapseState(acLeft, slTL, slBL);
        int nextRight = computeSideCollapseState(acRight, slTR, slBR);

        boolean changed = false;
        if (nextLeft != leftCollapseState) {
            int prev = leftCollapseState;
            leftCollapseState = nextLeft;
            applySideCollapseVisuals(topLeftBox, bottomLeftBox, true, prev, nextLeft, animate);
            changed = true;
        }
        if (nextRight != rightCollapseState) {
            int prev = rightCollapseState;
            rightCollapseState = nextRight;
            applySideCollapseVisuals(topRightBox, bottomRightBox, false, prev, nextRight, animate);
            changed = true;
        }
        if (changed) {
            invalidateKeyguardMirror();
        }
    }

    private void syncThreeRowAutoCollapse(boolean animate) {
        boolean anyChanged = false;
        if (leftIs3RowActive) {
            anyChanged |= applyThreeRowSideCollapse(leftCol, left3Wraps,
                cfg.islandRow1Left, cfg.islandRow2Left, cfg.islandRow3Left, animate);
        }
        if (rightIs3RowActive) {
            anyChanged |= applyThreeRowSideCollapse(rightCol, right3Wraps,
                cfg.islandRow1Right, cfg.islandRow2Right, cfg.islandRow3Right, animate);
        }
        if (anyChanged) invalidateKeyguardMirror();
    }

    private boolean applyThreeRowSideCollapse(
            final LinearLayout col, final FrameLayout[] wraps,
            List<String> r1, List<String> r2, List<String> r3, boolean allowAnim) {
        List<List<String>> all = new ArrayList<>(3);
        all.add(r1); all.add(r2); all.add(r3);
        boolean[] show = new boolean[3];
        int visibleCount = 0;
        for (int i = 0; i < 3; i++) {
            if (!cfg.islandAutoCollapseEmpty) {
                show[i] = true;
            } else {
                boolean active = false;
                List<String> slots = all.get(i);
                if (slots != null) {
                    for (String s : slots) {
                        if (isSlotVisuallyActive(s)) { active = true; break; }
                    }
                }
                show[i] = active;
            }
            if (show[i]) visibleCount++;
        }
        if (visibleCount == 0) show[0] = true; // Never hide entire side

        // Capture old screen centers for smooth vertical FLIP breathing when rows appear/hide inside 3-row mode
        final float[] oldCy = new float[3];
        final boolean[] wasVis = new boolean[3];
        int[] tmpLoc = new int[2];
        for (int i = 0; i < 3; i++) {
            FrameLayout w = wraps[i];
            if (w != null && w.getVisibility() == View.VISIBLE && w.getHeight() > 0) {
                w.getLocationOnScreen(tmpLoc);
                oldCy[i] = tmpLoc[1] + w.getHeight() * 0.5f;
                wasVis[i] = true;
            }
        }

        int rGap = dpInt(cfg.islandRowGap * 0.5f);
        boolean changed = false;
        boolean firstShown = true;
        for (int i = 0; i < 3; i++) {
            FrameLayout w = wraps[i];
            if (w == null) continue;
            int targetVis = show[i] ? View.VISIBLE : View.GONE;
            if (w.getVisibility() != targetVis) {
                w.setVisibility(targetVis);
                changed = true;
            }
            if (show[i] && w.getLayoutParams() instanceof LinearLayout.LayoutParams) {
                LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) w.getLayoutParams();
                int wantTop = firstShown ? 0 : rGap;
                if (lp.topMargin != wantTop) {
                    lp.topMargin = wantTop;
                    w.setLayoutParams(lp);
                    changed = true;
                }
                firstShown = false;
            }
        }

        if (changed && allowAnim && cfg.autoCollapseAnim && col != null && col.isAttachedToWindow()) {
            final boolean isLeftCol = (col == leftCol);
            final long dur = Math.max(160L, Math.round(cfg.animDuration * 0.85f));
            final ViewTreeObserver vto = col.getViewTreeObserver();
            if (vto.isAlive()) {
                ViewTreeObserver.OnPreDrawListener prevL = isLeftCol ? pendingLeft3CollapseListener : pendingRight3CollapseListener;
                if (prevL != null) vto.removeOnPreDrawListener(prevL);
                ViewTreeObserver.OnPreDrawListener nextL = new ViewTreeObserver.OnPreDrawListener() {
                    @Override
                    public boolean onPreDraw() {
                        ViewTreeObserver cv = col.getViewTreeObserver();
                        if (cv.isAlive()) cv.removeOnPreDrawListener(this);
                        if (isLeftCol && pendingLeft3CollapseListener == this) pendingLeft3CollapseListener = null;
                        if (!isLeftCol && pendingRight3CollapseListener == this) pendingRight3CollapseListener = null;
                        int[] loc = new int[2];
                        for (int i = 0; i < 3; i++) {
                            final FrameLayout w = wraps[i];
                            if (w == null || w.getVisibility() != View.VISIBLE || w.getHeight() <= 0) continue;
                            w.animate().cancel();
                            w.setTranslationY(0f);
                            if (wasVis[i]) {
                                w.getLocationOnScreen(loc);
                                float newCy = loc[1] + w.getHeight() * 0.5f;
                                float dy = oldCy[i] - newCy;
                                if (Math.abs(dy) >= 0.8f) {
                                    w.setTranslationY(dy);
                                    w.setAlpha(1f);
                                    w.animate().translationY(0f).alpha(1f)
                                        .setDuration(dur).setInterpolator(FLUID_SPRING)
                                        .setUpdateListener(a -> invalidateKeyguardMirror())
                                        .withEndAction(() -> { w.setTranslationY(0f); w.setAlpha(1f); invalidateKeyguardMirror(); })
                                        .start();
                                }
                            } else {
                                w.setAlpha(0f);
                                w.setTranslationY(dp(4f));
                                w.animate().alpha(1f).translationY(0f)
                                    .setStartDelay(25L).setDuration(dur).setInterpolator(SOFT_EASE)
                                    .setUpdateListener(a -> invalidateKeyguardMirror())
                                    .withEndAction(() -> { w.setTranslationY(0f); w.setAlpha(1f); invalidateKeyguardMirror(); })
                                    .start();
                            }
                        }
                        return true;
                    }
                };
                if (isLeftCol) pendingLeft3CollapseListener = nextL;
                else pendingRight3CollapseListener = nextL;
                vto.addOnPreDrawListener(nextL);
            }
        }
        return changed;
    }

    private int computeSideCollapseState(boolean enabled, List<String> topSlots, List<String> botSlots) {
        if (!enabled) return 0;
        boolean topEmpty = isQuadrantEmptyForCollapse(topSlots);
        boolean botEmpty = isQuadrantEmptyForCollapse(botSlots);
        if (botEmpty && !topEmpty) return 1; // Top fills 100% centered
        if (topEmpty && !botEmpty) return 2; // Bottom fills 100% centered
        return 0; // Both visible (or both empty) -> normal 2-row
    }

    private void applySideCollapseVisuals(
            final LinearLayout topBox, final LinearLayout botBox,
            final boolean isLeft, final int prevState, final int newState, boolean allowAnim) {
        if (topBox == null || botBox == null) return;

        final boolean landC = currentLayoutIsLandscapeCustom;
        final boolean doAnim = allowAnim && cfg.autoCollapseAnim && prevState != -1 && prevState != newState;
        final float baseScale = landC ? (cfg.landscapeScale / 100f) : 1f;
        final float sc = baseScale * (cfg.collapsedScale / 100f);
        int r1M = dpInt((isLeft
            ? (landC ? cfg.landscapeRow1MarginLeft : cfg.row1MarginLeft)
            : (landC ? cfg.landscapeRow1MarginRight : cfg.row1MarginRight)) * 0.5f);
        int r2M = dpInt((isLeft
            ? (landC ? cfg.landscapeRow2MarginLeft : cfg.row2MarginLeft)
            : (landC ? cfg.landscapeRow2MarginRight : cfg.row2MarginRight)) * 0.5f);
        int colM = (!landC && cfg.collapsedMargin >= 0) ? dpInt(cfg.collapsedMargin * 0.5f) : r1M;
        int rGap = dpInt((landC ? cfg.landscapeRowGap : cfg.rowGap) * 0.5f);
        final float r1Dy = dp((landC ? cfg.landscapeRow1OffsetY : cfg.row1OffsetY) * 0.5f);
        final float r2Dy = dp((landC ? cfg.landscapeRow2OffsetY : cfg.row2OffsetY) * 0.5f);
        final float colDy = landC ? r1Dy : dp(cfg.collapsedOffsetY * 0.5f);

        // Snapshot exact current visual anchors & scales BEFORE changing visibility / margins (true FLIP!)
        int[] loc = new int[2];
        final boolean topHadRect = doAnim && topBox.getVisibility() == View.VISIBLE && topBox.getWidth() > 0 && topBox.getHeight() > 0;
        final float oldTopAnchorX, oldTopCy, oldTopSx, oldTopSy;
        if (topHadRect) {
            topBox.getLocationOnScreen(loc);
            oldTopAnchorX = isLeft ? loc[0] : (loc[0] + topBox.getWidth() * topBox.getScaleX());
            oldTopCy = loc[1] + topBox.getHeight() * topBox.getScaleY() * 0.5f;
            oldTopSx = topBox.getScaleX();
            oldTopSy = topBox.getScaleY();
        } else {
            oldTopAnchorX = 0f; oldTopCy = 0f; oldTopSx = baseScale; oldTopSy = baseScale;
        }

        final boolean botHadRect = doAnim && botBox.getVisibility() == View.VISIBLE && botBox.getWidth() > 0 && botBox.getHeight() > 0;
        final float oldBotAnchorX, oldBotCy, oldBotSx, oldBotSy;
        if (botHadRect) {
            botBox.getLocationOnScreen(loc);
            oldBotAnchorX = isLeft ? loc[0] : (loc[0] + botBox.getWidth() * botBox.getScaleX());
            oldBotCy = loc[1] + botBox.getHeight() * botBox.getScaleY() * 0.5f;
            oldBotSx = botBox.getScaleX();
            oldBotSy = botBox.getScaleY();
        } else {
            oldBotAnchorX = 0f; oldBotCy = 0f; oldBotSx = baseScale; oldBotSy = baseScale;
        }

        topBox.animate().cancel();
        botBox.animate().cancel();
        topBox.setTranslationX(0f);
        botBox.setTranslationX(0f);

        if (newState == 1) {
            // Collapse to single centered Top row
            botBox.setVisibility(View.GONE);
            topBox.setVisibility(View.VISIBLE);
            topBox.setAlpha(1f);
            updateRowBoxMargins(topBox, isLeft, useColumnDualRow ? colM : 0, 0);
            if (!doAnim) {
                topBox.setPivotX(isLeft ? 0f : topBox.getWidth());
                topBox.setPivotY(topBox.getHeight() * 0.5f);
                topBox.setTranslationY(colDy);
                topBox.setScaleX(sc);
                topBox.setScaleY(sc);
            }
        } else if (newState == 2) {
            // Collapse to single centered Bottom row
            topBox.setVisibility(View.GONE);
            botBox.setVisibility(View.VISIBLE);
            botBox.setAlpha(1f);
            updateRowBoxMargins(botBox, isLeft, useColumnDualRow ? colM : 0, 0);
            if (!doAnim) {
                botBox.setPivotX(isLeft ? 0f : botBox.getWidth());
                botBox.setPivotY(botBox.getHeight() * 0.5f);
                botBox.setTranslationY(colDy);
                botBox.setScaleX(sc);
                botBox.setScaleY(sc);
            }
        } else {
            // Normal 2 rows
            topBox.setVisibility(View.VISIBLE);
            botBox.setVisibility(View.VISIBLE);
            updateRowBoxMargins(topBox, isLeft, useColumnDualRow ? r1M : 0, 0);
            updateRowBoxMargins(botBox, isLeft, useColumnDualRow ? r2M : 0, useColumnDualRow ? rGap : 0);
            if (!doAnim) {
                topBox.setAlpha(1f);
                topBox.setTranslationY(r1Dy);
                topBox.setScaleX(baseScale);
                topBox.setScaleY(baseScale);
                botBox.setAlpha(1f);
                botBox.setTranslationY(r2Dy);
                botBox.setScaleX(baseScale);
                botBox.setScaleY(baseScale);
            }
        }

        if (!doAnim) return;

        final View anchorParent = topBox.getParent() instanceof View ? (View) topBox.getParent() : topBox;
        final ViewTreeObserver vto = anchorParent.getViewTreeObserver();
        if (!vto.isAlive()) return;
        ViewTreeObserver.OnPreDrawListener prevColL = isLeft ? pendingLeftCollapseListener : pendingRightCollapseListener;
        if (prevColL != null) vto.removeOnPreDrawListener(prevColL);
        final long dur = cfg.animDuration;
        final long fadeDur = Math.max(150L, Math.round(dur * 0.84f));

        ViewTreeObserver.OnPreDrawListener nextColL = new ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                ViewTreeObserver cv = anchorParent.getViewTreeObserver();
                if (cv.isAlive()) cv.removeOnPreDrawListener(this);
                if (isLeft && pendingLeftCollapseListener == this) pendingLeftCollapseListener = null;
                if (!isLeft && pendingRightCollapseListener == this) pendingRightCollapseListener = null;
                int[] curLoc = new int[2];

                if (newState == 1) {
                    topBox.setPivotX(isLeft ? 0f : topBox.getWidth());
                    topBox.setPivotY(topBox.getHeight() * 0.5f);
                    topBox.setTranslationX(0f);
                    topBox.setTranslationY(colDy);
                    topBox.setScaleX(baseScale);
                    topBox.setScaleY(baseScale);
                    float dx = 0f, dy = -dp(7f);
                    if (topHadRect && topBox.getHeight() > 0) {
                        topBox.getLocationOnScreen(curLoc);
                        float newAnchorX = isLeft ? curLoc[0] : (curLoc[0] + topBox.getWidth() * baseScale);
                        float newCy = curLoc[1] + topBox.getHeight() * baseScale * 0.5f;
                        dx = oldTopAnchorX - newAnchorX;
                        dy = oldTopCy - newCy;
                    }
                    topBox.setTranslationX(dx);
                    topBox.setTranslationY(colDy + dy);
                    topBox.setScaleX(oldTopSx);
                    topBox.setScaleY(oldTopSy);
                    topBox.animate()
                        .translationX(0f).translationY(colDy).scaleX(sc).scaleY(sc).alpha(1f)
                        .setDuration(dur).setInterpolator(FLUID_SPRING)
                        .setUpdateListener(a -> invalidateKeyguardMirror()).start();
                } else if (newState == 2) {
                    botBox.setPivotX(isLeft ? 0f : botBox.getWidth());
                    botBox.setPivotY(botBox.getHeight() * 0.5f);
                    botBox.setTranslationX(0f);
                    botBox.setTranslationY(colDy);
                    botBox.setScaleX(baseScale);
                    botBox.setScaleY(baseScale);
                    float dx = 0f, dy = dp(7f);
                    if (botHadRect && botBox.getHeight() > 0) {
                        botBox.getLocationOnScreen(curLoc);
                        float newAnchorX = isLeft ? curLoc[0] : (curLoc[0] + botBox.getWidth() * baseScale);
                        float newCy = curLoc[1] + botBox.getHeight() * baseScale * 0.5f;
                        dx = oldBotAnchorX - newAnchorX;
                        dy = oldBotCy - newCy;
                    }
                    botBox.setTranslationX(dx);
                    botBox.setTranslationY(colDy + dy);
                    botBox.setScaleX(oldBotSx);
                    botBox.setScaleY(oldBotSy);
                    botBox.animate()
                        .translationX(0f).translationY(colDy).scaleX(sc).scaleY(sc).alpha(1f)
                        .setDuration(dur).setInterpolator(FLUID_SPRING)
                        .setUpdateListener(a -> invalidateKeyguardMirror()).start();
                } else {
                    topBox.setPivotX(isLeft ? 0f : topBox.getWidth());
                    topBox.setPivotY(topBox.getHeight() * 0.5f);
                    botBox.setPivotX(isLeft ? 0f : botBox.getWidth());
                    botBox.setPivotY(botBox.getHeight() * 0.5f);
                    if (prevState == 1) {
                        topBox.setTranslationX(0f);
                        topBox.setTranslationY(r1Dy);
                        topBox.setScaleX(baseScale);
                        topBox.setScaleY(baseScale);
                        float dx = 0f, dy = dp(7f);
                        if (topHadRect && topBox.getHeight() > 0) {
                            topBox.getLocationOnScreen(curLoc);
                            float newAnchorX = isLeft ? curLoc[0] : (curLoc[0] + topBox.getWidth() * baseScale);
                            float newCy = curLoc[1] + topBox.getHeight() * baseScale * 0.5f;
                            dx = oldTopAnchorX - newAnchorX;
                            dy = oldTopCy - newCy;
                        }
                        topBox.setTranslationX(dx);
                        topBox.setTranslationY(r1Dy + dy);
                        topBox.setScaleX(oldTopSx);
                        topBox.setScaleY(oldTopSy);
                        topBox.animate()
                            .translationX(0f).translationY(r1Dy).scaleX(baseScale).scaleY(baseScale).alpha(1f)
                            .setDuration(dur).setInterpolator(FLUID_SPRING)
                            .setUpdateListener(a -> invalidateKeyguardMirror()).start();

                        botBox.setAlpha(0f);
                        botBox.setScaleX(baseScale * 0.88f);
                        botBox.setScaleY(baseScale * 0.88f);
                        botBox.setTranslationY(r2Dy + dp(5f));
                        botBox.animate()
                            .alpha(1f).scaleX(baseScale).scaleY(baseScale).translationY(r2Dy)
                            .setStartDelay(30L).setDuration(fadeDur).setInterpolator(SOFT_EASE)
                            .setUpdateListener(a -> invalidateKeyguardMirror()).start();
                    } else if (prevState == 2) {
                        botBox.setTranslationX(0f);
                        botBox.setTranslationY(r2Dy);
                        botBox.setScaleX(baseScale);
                        botBox.setScaleY(baseScale);
                        float dx = 0f, dy = -dp(7f);
                        if (botHadRect && botBox.getHeight() > 0) {
                            botBox.getLocationOnScreen(curLoc);
                            float newAnchorX = isLeft ? curLoc[0] : (curLoc[0] + botBox.getWidth() * baseScale);
                            float newCy = curLoc[1] + botBox.getHeight() * baseScale * 0.5f;
                            dx = oldBotAnchorX - newAnchorX;
                            dy = oldBotCy - newCy;
                        }
                        botBox.setTranslationX(dx);
                        botBox.setTranslationY(r2Dy + dy);
                        botBox.setScaleX(oldBotSx);
                        botBox.setScaleY(oldBotSy);
                        botBox.animate()
                            .translationX(0f).translationY(r2Dy).scaleX(baseScale).scaleY(baseScale).alpha(1f)
                            .setDuration(dur).setInterpolator(FLUID_SPRING)
                            .setUpdateListener(a -> invalidateKeyguardMirror()).start();

                        topBox.setAlpha(0f);
                        topBox.setScaleX(baseScale * 0.88f);
                        topBox.setScaleY(baseScale * 0.88f);
                        topBox.setTranslationY(r1Dy - dp(5f));
                        topBox.animate()
                            .alpha(1f).scaleX(baseScale).scaleY(baseScale).translationY(r1Dy)
                            .setStartDelay(30L).setDuration(fadeDur).setInterpolator(SOFT_EASE)
                            .setUpdateListener(a -> invalidateKeyguardMirror()).start();
                    }
                }
                return true;
            }
        };
        if (isLeft) pendingLeftCollapseListener = nextColL;
        else pendingRightCollapseListener = nextColL;
        vto.addOnPreDrawListener(nextColL);
    }

    private void updateRowBoxMargins(LinearLayout box, boolean isLeft, int horizMargin, int topMargin) {
        if (!(box.getLayoutParams() instanceof LinearLayout.LayoutParams)) return;
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) box.getLayoutParams();
        boolean changed = false;
        if (isLeft) {
            if (lp.getMarginStart() != horizMargin) { lp.setMarginStart(horizMargin); changed = true; }
        } else {
            if (lp.getMarginEnd() != horizMargin) { lp.setMarginEnd(horizMargin); changed = true; }
        }
        if (lp.topMargin != topMargin) { lp.topMargin = topMargin; changed = true; }
        if (changed) box.setLayoutParams(lp);
    }

    private LinearLayout buildHorizontalRow(View leftBox, View rightBox, int camW, float leftW, float rightW, boolean includeCenter, List<String> centerSlots) {
        LinearLayout row = new LinearLayout(app);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setClipChildren(true);
        row.setClipToPadding(true);
        assembleRowWithCamera(row, leftBox, rightBox, camW, leftW, rightW, includeCenter, centerSlots);
        return row;
    }

    private void assembleRowWithCamera(LinearLayout row, View leftView, View rightView, int camW, float leftW, float rightW, boolean includeCenter, List<String> centerSlots) {
        boolean hasCenter = includeCenter && centerSlots != null && !centerSlots.isEmpty();
        if ("left".equals(cfg.cameraLocation) && camW > 0) {
            row.addView(new Space(app), new LinearLayout.LayoutParams(camW, ViewGroup.LayoutParams.MATCH_PARENT));
        }

        row.addView(leftView, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, leftW));

        if ("center".equals(cfg.cameraLocation) && camW > 0) {
            if (hasCenter && cfg.showCenterWhenIsland) {
                detachFromParent(centerBox);
                row.addView(centerBox, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT));
            } else {
                row.addView(new Space(app), new LinearLayout.LayoutParams(camW, ViewGroup.LayoutParams.MATCH_PARENT));
            }
        } else if (hasCenter) {
            detachFromParent(centerBox);
            row.addView(centerBox, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }

        row.addView(rightView, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, rightW));

        if ("right".equals(cfg.cameraLocation) && camW > 0) {
            row.addView(new Space(app), new LinearLayout.LayoutParams(camW, ViewGroup.LayoutParams.MATCH_PARENT));
        }
    }

    private int computeCameraWidthPx() {
        if ("none".equals(cfg.cameraLocation) || cfg.cameraWidth <= 0) return 0;
        if (isLandscape && ("custom".equals(cfg.landscapeMode) || "auto_single".equals(cfg.landscapeMode) || "no_cam_gap".equals(cfg.landscapeMode))) {
            return 0;
        }
        // cameraWidth=80 -> ~34dp (~102px on 480dpi, comfortably framing the 66px physical hole!)
        return dpInt(cfg.cameraWidth * 0.42f);
    }

    private void populateBox(LinearLayout box, List<String> slots) {
        populateBoxWithGap(box, slots, cfg.slotGap);
    }

    private void populateBoxWithGap(LinearLayout box, List<String> slots, int baseGapDp) {
        if (box == null || slots == null) return;
        int baseGap = dpInt(baseGapDp);
        boolean firstAdded = true;
        for (String slot : slots) {
            if (!currentLayoutIsThreeRow && !currentLayoutIsLandscapeCustom && cfg.dualRowEnabled && cfg.clockSpan2Rows && "clock".equals(slot)) continue;
            View v = resolveSlotView(slot);
            if (v != null) {
                detachFromParent(v);
                v.setVisibility(View.VISIBLE);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                );
                lp.gravity = Gravity.CENTER_VERTICAL;
                int extraStart = getExtraSlotStartDp(slot);
                if (!firstAdded) {
                    lp.setMarginStart(baseGap + dpInt(extraStart));
                } else if (extraStart > 0) {
                    lp.setMarginStart(dpInt(extraStart));
                }
                firstAdded = false;
                box.addView(v, lp);
            }
        }
    }

    private int getExtraSlotStartDp(String slot) {
        Config ac = activeCfg();
        switch (slot) {
            case "mobile": return ac.signalSpacing;
            case "wifi": return ac.wifiSpacing;
            case "battery": return ac.batteryIconSpacing;
            case "temp_info":
            case "device_info": return ac.tempInfoSpacing;
            case "power_info": return ac.powerInfoSpacing;
            case "sys_info": return ac.sysInfoSpacing;
            case "custom_text": return ac.customTextSpacing;
            case "netspeed": return ac.netspeedSpacing;
            case "clock": return ac.clockSpacing;
            case "date": return ac.dateSpacing;
            case "weather": return ac.weatherSpacing;
            case "notifications": return ac.notifSpacing;
            default: return 0;
        }
    }

    private View resolveSlotView(String slot) {
        Config ac = activeCfg();
        switch (slot) {
            case "clock":
                return ac.clockShow ? widgets.clockView : null;
            case "date":
                return ac.dateShow ? widgets.dateView : null;
            case "weather":
                return ac.weatherShow ? widgets.weatherView : null;
            case "netspeed":
                return ("none".equals(ac.netspeedStyle) || "default".equals(ac.netspeedStyle)) ? null : widgets.netSpeedView;
            case "temp_info":
            case "device_info":
                return ac.tempInfoShow ? widgets.tempInfoView : null;
            case "power_info":
                return ac.powerInfoShow ? widgets.powerInfoView : null;
            case "sys_info":
                return ac.sysInfoShow ? widgets.sysInfoView : null;
            case "custom_text":
                return (ac.customTextShow && ac.customTextValue != null && !ac.customTextValue.trim().isEmpty())
                    ? widgets.customTextView : null;
            case "mobile":
                return dualSignalView;
            case "wifi":
                return customWifiView;
            case "battery":
                if (!ac.batteryShowIcon) return null;
                if ("default".equals(ac.batteryIconStyle) && stockBatteryMirrorView != null && stockBattery != null) {
                    return stockBatteryMirrorView;
                }
                return customBatteryView;
            case "notifications":
                return filteredNotifIconsBox;
            case "status_icons":
                return filteredStatusIconsBox;
            default:
                return null;
        }
    }

    private Field findFieldRecursive(Class<?> cls, String name) {
        while (cls != null && cls != Object.class) {
            try {
                return cls.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
                cls = cls.getSuperclass();
            }
        }
        return null;
    }

    /**
     * Mirrors ONLY active non-mobile/non-wifi/non-netspeed/non-volte StatusBarIconView drawables.
     * Caches signature so ZERO layout passes happen when icons haven't changed (prevents any flicker/jump!).
     * Uses adjustViewBounds + fixed height so wide icons (hotspot) & square icons (mute/BT) have uniform height!
     */
    private void syncFilteredStatusIcons() {
        if (filteredStatusIconsBox == null || stockStatusIcons == null) return;
        Config ac = activeCfg();

        float sc = (ac.statusIconsSize / 100f) * (ac.statusIconsScale / 100f);
        // Stock MIUI vector drawables have ~22% internal transparent margin -> 18.0dp box gives 13.0dp glyph!
        int iconH = dpInt(18.0f * sc);
        int maxW = dpInt(22.5f * sc);
        int gap = dpInt(ac.statusIconsSpacing);
        int tint = ac.statusIconsColor != 0 ? ac.statusIconsColor : lastDetectedTint;
        filteredStatusIconsBox.setTranslationY(dp(ac.statusIconsOffsetY * 0.5f));

        List<Object> renderItems = new ArrayList<>(); // ImageView (stock icon) or Integer (custom BtBatteryView level)
        List<String> renderSlots = new ArrayList<>();
        StringBuilder sig = new StringBuilder();
        sig.append(iconH).append('|').append(gap).append('|').append(tint).append('|')
           .append(ac.showBtBattery ? 1 : 0).append('|').append(ac.btBatteryStyle).append('|')
           .append(ac.btBatteryDynamicColor ? 1 : 0).append('|').append(ac.btBatteryColor).append('|');
        boolean recordBaseline = !islandCurrentlyShowing;
        if (recordBaseline) {
            activeSlotsBeforeIsland.clear();
        }

        boolean btBatteryAdded = false;
        int btSlotIndex = -1;
        boolean osIslandHiding = islandCurrentlyShowing && !cfg.islandKeepIcons;

        for (int i = 0; i < stockStatusIcons.getChildCount(); i++) {
            View child = stockStatusIcons.getChildAt(i);
            if (!(child instanceof ImageView)) continue;

            String slot = getSlotName(child);
            if (slot == null || slot.isEmpty()) continue;

            if (slot.equals("mobile") || slot.equals("stacked_mobile") || slot.equals("wifi")
                || slot.equals("network_speed") || slot.equals("battery")) continue;

            if (ac.hideVolte && (slot.contains("volte") || slot.contains("hd") || slot.contains("ims"))) continue;
            if (ac.hideVowifi && slot.contains("vowifi")) continue;
            if (ac.hideAlarm && slot.contains("alarm")) continue;
            if (ac.hideNfc && slot.contains("nfc")) continue;
            if (ac.hideVpn && slot.contains("vpn")) continue;
            if (ac.hideHeadset && (slot.contains("headset") || slot.contains("earphone"))) continue;
            if (ac.hideMute && (slot.equals("mute") || slot.equals("volume") || slot.equals("zen"))) continue;

            // Dedicated handling for HyperOS bluetooth_handsfree_battery slot (often hidden on PhoneStatusBarView!)
            if (slot.equals("bluetooth_handsfree_battery")) {
                if (!ac.showBtBattery) continue;
                if (osIslandHiding && !isStatusIconActiveForStatusBar(child, slot)) continue;
                Boolean modelVis = readStatusBarIconModelVisible(child);
                if (modelVis == null || !modelVis) continue;

                int slotPct = readBtBatteryLevelFromSlot(child);
                int effPct = (btApiBatteryLevel >= 0 && btApiBatteryLevel <= 100) ? btApiBatteryLevel : slotPct;
                String logSig = slotPct + "|" + btApiBatteryLevel;
                if (!logSig.equals(lastLoggedBtBatSig)) {
                    lastLoggedBtBatSig = logSig;
                    Log.i(TAG, "BT battery active: slotPct=" + slotPct + "% apiPct=" + btApiBatteryLevel + "% eff=" + effPct + "%");
                }
                if ("stock".equals(ac.btBatteryStyle) || effPct < 0) {
                    Drawable d = ((ImageView) child).getDrawable();
                    if (d == null) continue;
                    renderItems.add((ImageView) child);
                    renderSlots.add(slot);
                    sig.append("btbat_stock:").append(System.identityHashCode(d.getConstantState())).append(':').append(effPct).append(',');
                } else {
                    renderItems.add(Integer.valueOf(effPct));
                    renderSlots.add(slot);
                    sig.append("btbat:").append(effPct).append(',');
                }
                btBatteryAdded = true;
                if (renderItems.size() >= 8) break;
                continue;
            }

            if (ac.hideBluetooth && slot.equals("bluetooth")) continue;

            if (!isStatusIconActiveForStatusBar(child, slot)) continue;

            Drawable d = ((ImageView) child).getDrawable();
            if (d == null) continue;

            if (recordBaseline) {
                activeSlotsBeforeIsland.add(slot);
            }
            if (slot.equals("bluetooth")) {
                btSlotIndex = renderItems.size();
            }
            renderItems.add((ImageView) child);
            renderSlots.add(slot);
            sig.append(slot).append(':').append(System.identityHashCode(d.getConstantState())).append(',');
            if (renderItems.size() >= 8) break;
        }

        // Fallback for BLE/GATT devices that report battery via Android Bluetooth API without HyperOS slot
        if (ac.showBtBattery && !btBatteryAdded && !osIslandHiding
                && btApiBatteryLevel >= 0 && btApiBatteryLevel <= 100
                && !"stock".equals(ac.btBatteryStyle) && renderItems.size() < 8) {
            int insertAt = (btSlotIndex >= 0 && btSlotIndex < renderItems.size()) ? (btSlotIndex + 1) : renderItems.size();
            renderItems.add(insertAt, Integer.valueOf(btApiBatteryLevel));
            renderSlots.add(insertAt, "bluetooth_handsfree_battery");
            sig.append("btbat_api:").append(btApiBatteryLevel).append('@').append(insertAt).append(',');
        }

        String newSig = sig.toString();
        if (newSig.equals(lastStatusIconsSignature)) {
            return; // Unchanged -> DO NOTHING! Zero layout thrashing!
        }
        lastStatusIconsSignature = newSig;

        filteredStatusIconsBox.removeAllViews();
        for (int idx = 0; idx < renderItems.size(); idx++) {
            Object item = renderItems.get(idx);
            String slot = renderSlots.get(idx);
            String prevSlot = idx > 0 ? renderSlots.get(idx - 1) : "";
            int marginStart = 0;
            if (idx > 0) {
                if ("bluetooth_handsfree_battery".equals(slot) && "bluetooth".equals(prevSlot)) {
                    // Compensate stock Bluetooth icon's built-in right whitespace so the vertical bar hugs snugly beside BT
                    boolean isStraightStrip = "strip".equals(ac.btBatteryStyle) || "strip_pct".equals(ac.btBatteryStyle);
                    marginStart = isStraightStrip ? -dpInt(1.8f * sc) : Math.max(-dpInt(0.6f * sc), Math.min(dpInt(2.0f * sc), gap));
                } else {
                    marginStart = gap;
                }
            }

            if (item instanceof Integer) {
                int pct = (Integer) item;
                BtBatteryView bv = new BtBatteryView(app);
                bv.configure(pct, sc, ac.btBatteryStyle, tint, ac.btBatteryColor, ac.btBatteryDynamicColor);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    iconH
                );
                lp.gravity = Gravity.CENTER_VERTICAL;
                if (marginStart != 0) lp.setMarginStart(marginStart);
                filteredStatusIconsBox.addView(bv, lp);
                continue;
            }

            Drawable d = ((ImageView) item).getDrawable();
            if (d == null) continue;
            Drawable copy = d.getConstantState() != null ? d.getConstantState().newDrawable(app.getResources()).mutate() : d;

            ImageView iv = new ImageView(app);
            iv.setImageDrawable(copy);
            iv.setAdjustViewBounds(true);
            iv.setMaxWidth(maxW);
            iv.setMaxHeight(iconH);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            int itemTint = tint;
            if ("bluetooth_handsfree_battery".equals(slot)) {
                int effPct = (btApiBatteryLevel >= 0 && btApiBatteryLevel <= 100) ? btApiBatteryLevel : readBtBatteryLevelFromSlot((ImageView) item);
                if (ac.btBatteryDynamicColor && effPct >= 0) {
                    itemTint = effPct <= 20 ? 0xFFFF453A : (effPct <= 40 ? 0xFFFFAB40 : 0xFF34D399);
                } else if (ac.btBatteryColor != 0) {
                    itemTint = ac.btBatteryColor;
                }
            }
            iv.setColorFilter(itemTint, PorterDuff.Mode.SRC_IN);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                iconH
            );
            lp.gravity = Gravity.CENTER_VERTICAL;
            if (marginStart != 0) lp.setMarginStart(marginStart);
            filteredStatusIconsBox.addView(iv, lp);
        }
        filteredStatusIconsBox.setVisibility(renderItems.isEmpty() ? View.GONE : View.VISIBLE);
        syncAutoCollapse(true);
        invalidateKeyguardMirror();
    }

    /** Parses HyperOS bluetooth_handsfree_battery StatusBarIcon resource name (e.g. stat_sys_bt_battery_6 -> 60%). */
    private int readBtBatteryLevelFromSlot(View v) {
        try {
            Class<?> cls = v.getClass();
            Method m = getStatusBarIconMethodCache.get(cls);
            if (m == null && !getStatusBarIconMethodCache.containsKey(cls)) {
                try { m = cls.getMethod("getStatusBarIcon"); } catch (Throwable ignored) {}
                getStatusBarIconMethodCache.put(cls, m);
            }
            if (m == null) return -1;
            Object sbi = m.invoke(v);
            if (sbi == null) return -1;
            if (!statusBarIconIconFieldSearched) {
                statusBarIconIconFieldSearched = true;
                statusBarIconIconField = findFieldRecursive(sbi.getClass(), "icon");
                if (statusBarIconIconField != null) statusBarIconIconField.setAccessible(true);
            }
            Object iconObj = statusBarIconIconField != null ? statusBarIconIconField.get(sbi) : null;
            if (iconObj instanceof Icon) {
                Icon ic = (Icon) iconObj;
                if (ic.getType() == Icon.TYPE_RESOURCE) {
                    int resId = ic.getResId();
                    if (resId != 0) {
                        String name = app.getResources().getResourceEntryName(resId);
                        if (name != null) {
                            String low = name.toLowerCase();
                            int end = low.length() - 1;
                            while (end >= 0 && !Character.isDigit(low.charAt(end))) end--;
                            if (end >= 0) {
                                int start = end;
                                while (start > 0 && Character.isDigit(low.charAt(start - 1))) start--;
                                int val = Integer.parseInt(low.substring(start, end + 1));
                                if (val >= 0 && val <= 10) return val * 10;
                                if (val > 10 && val <= 100) return val;
                            }
                            if (low.contains("full")) return 100;
                            if (low.contains("low") || low.contains("empty")) return 10;
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return -1;
    }

    private String getSlotName(View v) {
        Class<?> cls = v.getClass();
        Method m;
        if (slotMethodCache.containsKey(cls)) {
            m = slotMethodCache.get(cls);
        } else {
            try {
                m = cls.getMethod("getSlot");
            } catch (Throwable ignored) {
                m = null;
            }
            slotMethodCache.put(cls, m);
        }
        if (m == null) return null;
        try {
            Object res = m.invoke(v);
            return res != null ? res.toString() : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private boolean isStatusIconActive(View v) {
        if (v.getVisibility() != View.VISIBLE) return false;
        return getIconVisibleStateRaw(v) == 0; // 0 == STATE_ICON, 2 == STATE_HIDDEN
    }

    /**
     * Evaluates whether a stock status icon should appear on HyperStatusBar.
     * When Dynamic Island is showing:
     * - islandKeepIcons == true: reads the real StatusBarIcon.visible model flag so HyperOS's
     *   RealContainerIslandMonitor (which sets visibleState=HIDDEN & alpha=0) cannot hide active icons,
     *   while inactive system slots (StatusBarIcon.visible == false) stay cleanly excluded!
     * - islandKeepIcons == false: follows HyperOS's stock auto-hiding (visibleState == 0 & alpha > 0.05).
     */
    private boolean isStatusIconActiveForStatusBar(View v, String slot) {
        if (islandCurrentlyShowing && !cfg.islandKeepIcons) {
            if (v.getVisibility() != View.VISIBLE) return false;
            if (v.getAlpha() <= 0.05f) return false;
            return getIconVisibleStateRaw(v) == 0;
        }
        Boolean modelVis = readStatusBarIconModelVisible(v);
        if (modelVis != null) {
            if (!modelVis) return false;
            return v.getVisibility() != View.GONE || activeSlotsBeforeIsland.contains(slot);
        }
        if (v.getVisibility() != View.VISIBLE) return false;
        if (v.getAlpha() <= 0.05f) return false;
        return getIconVisibleStateRaw(v) == 0;
    }

    /** Reads StatusBarIconView.getStatusBarIcon().visible (cached once per class). */
    private Boolean readStatusBarIconModelVisible(View v) {
        Class<?> cls = v.getClass();
        Method m;
        if (getStatusBarIconMethodCache.containsKey(cls)) {
            m = getStatusBarIconMethodCache.get(cls);
        } else {
            try {
                m = cls.getMethod("getStatusBarIcon");
            } catch (Throwable ignored) {
                m = null;
            }
            getStatusBarIconMethodCache.put(cls, m);
        }
        if (m == null) return null;
        try {
            Object icon = m.invoke(v);
            if (icon == null) return Boolean.FALSE;
            if (!statusBarIconVisibleFieldSearched) {
                statusBarIconVisibleFieldSearched = true;
                statusBarIconVisibleField = findFieldRecursive(icon.getClass(), "visible");
                if (statusBarIconVisibleField != null) statusBarIconVisibleField.setAccessible(true);
            }
            if (statusBarIconVisibleField != null) {
                return statusBarIconVisibleField.getBoolean(icon);
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private void setIconVisibleStateRaw(View v, int state) {
        Class<?> cls = v.getClass();
        Method m;
        if (setVisStateMethodCache.containsKey(cls)) {
            m = setVisStateMethodCache.get(cls);
        } else {
            try {
                m = cls.getMethod("setVisibleState", int.class, boolean.class);
            } catch (Throwable ignored) {
                m = null;
            }
            setVisStateMethodCache.put(cls, m);
        }
        if (m == null) return;
        try {
            m.invoke(v, state, false);
        } catch (Throwable ignored) {
        }
    }

    private ViewGroup findNotificationIconContainer(View root) {
        if (root == null) return null;
        if (root instanceof ViewGroup && root.getClass().getName().contains("NotificationIconContainer")) {
            return (ViewGroup) root;
        }
        if (root instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) root;
            for (int i = 0; i < vg.getChildCount(); i++) {
                ViewGroup found = findNotificationIconContainer(vg.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }

    private void ensureNotifIslandReflection() {
        if (notifIslandReflectSearched || notifIconContainer == null) return;
        notifIslandReflectSearched = true;
        Class<?> nicCls = notifIconContainer.getClass();
        notifInjectField = findFieldRecursive(nicCls, "mInject");
        if (notifInjectField != null) notifInjectField.setAccessible(true);
        notifActualLayoutWidthField = findFieldRecursive(nicCls, "mActualLayoutWidth");
        if (notifActualLayoutWidthField != null) notifActualLayoutWidthField.setAccessible(true);
        try { notifResetStatesMethod = nicCls.getMethod("resetViewStates"); } catch (Throwable ignored) {}
        try { notifCalcXMethod = nicCls.getMethod("calculateIconXTranslations"); } catch (Throwable ignored) {}
        try { notifApplyStatesMethod = nicCls.getMethod("applyIconStates"); } catch (Throwable ignored) {}
    }

    /**
     * Mirrors active notification StatusBarIconView drawables into our own lightweight filteredNotifIconsBox.
     * Completely immune to HyperOS NotificationContainerIslandMonitor, Folme scale/alpha hiding,
     * HeadsUpAppearanceController fades, and narrow 3-row calculateIconXTranslations() clipping!
     */
    private void syncFilteredNotifIcons() {
        if (filteredNotifIconsBox == null) return;
        if (notifIconContainer == null && stockNotifArea != null) {
            notifIconContainer = findNotificationIconContainer(stockNotifArea);
        }
        if (fullscreenNotifContainer == null && stockFullscreenNotifArea != null) {
            fullscreenNotifContainer = findNotificationIconContainer(stockFullscreenNotifArea);
        }
        Config ac = activeCfg();

        float sc = (ac.notifSize / 100f) * (ac.notifScale / 100f);
        int iconH = dpInt(16.0f * sc);
        int maxW = dpInt(18.5f * sc);
        int gap = dpInt(2.2f * sc);
        boolean colored = ac.notifColored;
        int monoTint = ac.notifColor != 0 ? ac.notifColor : lastDetectedTint;
        filteredNotifIconsBox.setTranslationY(dp(ac.notifOffsetY * 0.5f));

        boolean respectOsIslandHide = islandCurrentlyShowing && !cfg.islandKeepIcons;
        boolean osHidContainer = respectOsIslandHide && (
            (stockNotifArea != null && (stockNotifArea.getVisibility() != View.VISIBLE || stockNotifArea.getAlpha() <= 0.05f || stockNotifArea.getScaleX() <= 0.05f))
            || (notifIconContainer != null && (notifIconContainer.getVisibility() != View.VISIBLE || notifIconContainer.getAlpha() <= 0.05f || notifIconContainer.getScaleX() <= 0.05f))
        );

        List<ImageView> activeSources = new ArrayList<>();
        if (!osHidContainer) {
            ViewGroup srcContainer = notifIconContainer;
            if ((srcContainer == null || srcContainer.getChildCount() == 0) && fullscreenNotifContainer != null && fullscreenNotifContainer.getChildCount() > 0) {
                srcContainer = fullscreenNotifContainer;
            }
            if (srcContainer == null && stockNotifArea instanceof ViewGroup) {
                srcContainer = (ViewGroup) stockNotifArea;
            }
            if (srcContainer != null) {
                int count = srcContainer.getChildCount();
                for (int idx = 0; idx < count && activeSources.size() < 6; idx++) {
                    int i = ac.notifReverseOrder ? (count - 1 - idx) : idx;
                    View ch = srcContainer.getChildAt(i);
                    if (!(ch instanceof ImageView)) continue;
                    String cls = ch.getClass().getSimpleName();
                    if (cls.contains("Overflow")) continue;
                    String slot = getSlotName(ch);
                    if ("overflow".equalsIgnoreCase(slot)) continue;

                    Drawable d = ((ImageView) ch).getDrawable();
                    if (d == null) continue;

                    // When islandKeepIcons is enabled, rely ONLY on model visibility so Folme / IslandMonitor /
                    // visibleState=HIDDEN / alpha=0 / scale=0 / offscreen translationX can NEVER hide real icons!
                    Boolean modelVis = readStatusBarIconModelVisible(ch);
                    if (modelVis != null && !modelVis) continue;

                    if (respectOsIslandHide) {
                        if (ch.getVisibility() != View.VISIBLE || ch.getAlpha() <= 0.05f || ch.getScaleX() <= 0.05f) continue;
                        if (getIconVisibleStateRaw(ch) == 2) continue;
                    }
                    activeSources.add((ImageView) ch);
                }
            }
        }

        StringBuilder sig = new StringBuilder();
        sig.append(iconH).append('|').append(gap).append('|').append(colored ? 1 : 0)
           .append('|').append(colored ? 0 : monoTint).append('|').append(ac.notifReverseOrder ? 1 : 0).append('|');
        for (int i = 0; i < activeSources.size(); i++) {
            ImageView src = activeSources.get(i);
            Drawable d = src.getDrawable();
            if (d != null) {
                Object key = d.getConstantState() != null ? d.getConstantState() : d;
                int tintKey = (colored && src.getImageTintList() != null) ? src.getImageTintList().getDefaultColor() : 0;
                sig.append(System.identityHashCode(key)).append(':').append(tintKey).append(',');
            }
        }
        String newSig = sig.toString();
        if (newSig.equals(lastNotifIconsSignature)) {
            return; // Unchanged -> 0 allocations!
        }
        lastNotifIconsSignature = newSig;

        filteredNotifIconsBox.removeAllViews();
        for (int idx = 0; idx < activeSources.size(); idx++) {
            ImageView src = activeSources.get(idx);
            Drawable d = src.getDrawable();
            if (d == null) continue;
            Drawable copy = d.getConstantState() != null ? d.getConstantState().newDrawable(app.getResources()).mutate() : d;

            ImageView iv = new ImageView(app);
            iv.setImageDrawable(copy);
            iv.setAdjustViewBounds(true);
            iv.setMaxWidth(maxW);
            iv.setMaxHeight(iconH);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            if (!colored) {
                iv.setImageTintList(null);
                iv.setColorFilter(monoTint, PorterDuff.Mode.SRC_IN);
            } else {
                iv.clearColorFilter();
                iv.setImageTintList(src.getImageTintList());
            }

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                iconH
            );
            lp.gravity = Gravity.CENTER_VERTICAL;
            if (idx > 0) lp.setMarginStart(gap);
            filteredNotifIconsBox.addView(iv, lp);
        }
        filteredNotifIconsBox.setVisibility(activeSources.isEmpty() ? View.GONE : View.VISIBLE);
        syncAutoCollapse(true);
        invalidateKeyguardMirror();
    }

    /**
     * Keeps HyperOS NotificationContainerIslandMonitor from suppressing newly arriving notification icons
     * inside notifIconContainer when Dynamic Island is active and islandKeepIcons is enabled.
     */
    private void syncNotifIslandBehavior() {
        if (!cfg.islandKeepIcons) return;
        if (notifIconContainer == null && stockNotifArea != null) {
            notifIconContainer = findNotificationIconContainer(stockNotifArea);
        }
        if (notifIconContainer == null) return;
        ensureNotifIslandReflection();
        try {
            if (notifInjectField != null) {
                Object inject = notifInjectField.get(notifIconContainer);
                if (inject != null) {
                    if (notifInjectMonitorField == null) {
                        notifInjectMonitorField = findFieldRecursive(inject.getClass(), "_islandMonitor");
                        if (notifInjectMonitorField != null) notifInjectMonitorField.setAccessible(true);
                    }
                    Object monitor = notifInjectMonitorField != null ? notifInjectMonitorField.get(inject) : null;
                    if (monitor != null) {
                        if (notifMonitorShowingField == null) {
                            notifMonitorShowingField = findFieldRecursive(monitor.getClass(), "islandShowing");
                            if (notifMonitorShowingField != null) notifMonitorShowingField.setAccessible(true);
                            notifMonitorWidthField = findFieldRecursive(monitor.getClass(), "islandWidth");
                            if (notifMonitorWidthField != null) notifMonitorWidthField.setAccessible(true);
                        }
                        if (notifMonitorShowingField != null && notifMonitorShowingField.getBoolean(monitor)) {
                            notifMonitorShowingField.setBoolean(monitor, false);
                        }
                        if (notifMonitorWidthField != null && notifMonitorWidthField.getInt(monitor) > 0) {
                            notifMonitorWidthField.setInt(monitor, 0);
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private boolean isBatteryHiddenByIsland() {
        if (!islandCurrentlyShowing || cfg.islandKeepIcons) return false;
        if (stockBattery == null) return false;
        return stockBattery.getVisibility() != View.VISIBLE || stockBattery.getAlpha() < 0.05f;
    }

    private void syncBatteryIslandVisibility() {
        Config ac = activeCfg();
        boolean hideBat = isBatteryHiddenByIsland();
        boolean changed = false;
        if (stockBatteryMirrorView != null) {
            changed |= stockBatteryMirrorView.setHiddenByIsland(hideBat);
        }
        if (customBatteryView != null) {
            int want = (ac.batteryShowIcon && !hideBat) ? View.VISIBLE : View.GONE;
            if (customBatteryView.getVisibility() != want) {
                customBatteryView.setVisibility(want);
                changed = true;
            }
        }
        if (changed) {
            invalidateKeyguardMirror();
        }
    }

    private void styleNotifArea() {
        if (stockNotifArea == null) return;
        Config ac = activeCfg();
        int childCount = (stockNotifArea instanceof ViewGroup) ? ((ViewGroup) stockNotifArea).getChildCount() : 0;
        if (stockNotifArea instanceof ViewGroup && childCount > 0) {
            View inner = ((ViewGroup) stockNotifArea).getChildAt(0);
            if (inner instanceof ViewGroup) childCount = ((ViewGroup) inner).getChildCount();
        }
        String sig = ac.notifSize + "|" + ac.notifScale + "|" + ac.notifOffsetY
            + "|" + ac.notifColored + "|" + ac.notifColor + "|" + ac.notifReverseOrder + "|" + childCount;
        if (sig.equals(lastNotifStyleSig)) return;
        lastNotifStyleSig = sig;

        float sc = (ac.notifSize / 100f) * (ac.notifScale / 100f);
        stockNotifArea.setScaleX(sc);
        stockNotifArea.setScaleY(sc);
        stockNotifArea.setPivotX(0f);
        stockNotifArea.setTranslationY(dp(ac.notifOffsetY * 0.5f));
        stockNotifArea.setLayoutDirection(ac.notifReverseOrder ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        if (ac.notifColor != 0 && !ac.notifColored) {
            tintRecursive(stockNotifArea, ac.notifColor);
        } else {
            clearTintRecursive(stockNotifArea);
        }
    }

    private void clearTintRecursive(View v) {
        if (v instanceof ImageView) {
            ((ImageView) v).clearColorFilter();
        } else if (v instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) v;
            for (int i = 0; i < vg.getChildCount(); i++) {
                clearTintRecursive(vg.getChildAt(i));
            }
        }
    }

    private void tintRecursive(View v, int color) {
        if (v instanceof ImageView) {
            ((ImageView) v).setColorFilter(color, PorterDuff.Mode.SRC_IN);
        } else if (v instanceof TextView) {
            ((TextView) v).setTextColor(color);
        } else if (v instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) v;
            for (int i = 0; i < vg.getChildCount(); i++) {
                tintRecursive(vg.getChildAt(i), color);
            }
        }
    }

    private void applyIconBackground(LinearLayout box) {
        if (box == null) return;
        Config ac = activeCfg();
        if (ac.iconBgEnabled && box.getChildCount() > 0) {
            GradientDrawable gd = new GradientDrawable();
            gd.setColor(ac.iconBgColor);
            gd.setCornerRadius(dp(ac.iconBgCornerRadius));
            box.setBackground(gd);
            box.setPaddingRelative(dpInt(4), dpInt(1), dpInt(4), dpInt(1));
        } else {
            box.setBackground(null);
            box.setPaddingRelative(0, 0, 0, 0);
        }
    }

    private void enforceZeroHostEdgePadding() {
        if (statusBarRoot == null) return;
        if (origRootPad == null) {
            origRootPad = new int[]{
                statusBarRoot.getPaddingLeft(), statusBarRoot.getPaddingTop(),
                statusBarRoot.getPaddingRight(), statusBarRoot.getPaddingBottom()
            };
        }
        if (statusBarRoot.getPaddingLeft() != 0 || statusBarRoot.getPaddingRight() != 0) {
            statusBarRoot.setPadding(0, statusBarRoot.getPaddingTop(), 0, statusBarRoot.getPaddingBottom());
        }
        if (statusBarIconsFrame != null) {
            if (origIconsPad == null) {
                origIconsPad = new int[]{
                    statusBarIconsFrame.getPaddingLeft(), statusBarIconsFrame.getPaddingTop(),
                    statusBarIconsFrame.getPaddingRight(), statusBarIconsFrame.getPaddingBottom()
                };
            }
            if (statusBarIconsFrame.getPaddingLeft() != 0 || statusBarIconsFrame.getPaddingRight() != 0) {
                statusBarIconsFrame.setPadding(0, 0, 0, 0);
            }
        }
        // Walk up 3 ancestor containers (e.g. PhoneStatusBarWindowView / FrameLayout) to zero any HyperOS rounded-corner edge padding!
        View curParent = statusBarRoot.getParent() instanceof View ? (View) statusBarRoot.getParent() : null;
        for (int level = 0; level < 3 && curParent instanceof ViewGroup; level++) {
            ViewGroup vg = (ViewGroup) curParent;
            if (level == 0 && origParentPad == null) {
                origParentPad = new int[]{
                    vg.getPaddingLeft(), vg.getPaddingTop(),
                    vg.getPaddingRight(), vg.getPaddingBottom()
                };
            }
            if (vg.getPaddingLeft() != 0 || vg.getPaddingRight() != 0) {
                vg.setPadding(0, vg.getPaddingTop(), 0, vg.getPaddingBottom());
            }
            if (vg.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams pmlp = (ViewGroup.MarginLayoutParams) vg.getLayoutParams();
                if (pmlp.leftMargin != 0 || pmlp.rightMargin != 0) {
                    pmlp.leftMargin = 0;
                    pmlp.rightMargin = 0;
                    vg.setLayoutParams(pmlp);
                }
            }
            curParent = vg.getParent() instanceof View ? (View) vg.getParent() : null;
        }
        if (statusBarRoot.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) statusBarRoot.getLayoutParams();
            if (mlp.leftMargin != 0 || mlp.rightMargin != 0) {
                mlp.leftMargin = 0;
                mlp.rightMargin = 0;
                statusBarRoot.setLayoutParams(mlp);
            }
        }
        // Also clear stock padding on NotificationIconArea and its inner NotificationIconContainer
        if (stockNotifArea != null) {
            if (stockNotifArea.getPaddingLeft() != 0 || stockNotifArea.getPaddingRight() != 0) {
                stockNotifArea.setPadding(0, stockNotifArea.getPaddingTop(), 0, stockNotifArea.getPaddingBottom());
            }
            if (stockNotifArea instanceof ViewGroup && ((ViewGroup) stockNotifArea).getChildCount() > 0) {
                View inner = ((ViewGroup) stockNotifArea).getChildAt(0);
                if (inner != null && (inner.getPaddingLeft() != 0 || inner.getPaddingRight() != 0)) {
                    inner.setPadding(0, inner.getPaddingTop(), 0, inner.getPaddingBottom());
                }
            }
        }
        if (!loggedBounds && hyperRoot != null && hyperRoot.getWidth() > 0) {
            loggedBounds = true;
            StringBuilder sb = new StringBuilder("Ancestors:");
            View cur = hyperRoot;
            for (int depth = 0; depth < 6 && cur != null; depth++) {
                sb.append(" [").append(cur.getClass().getSimpleName())
                  .append(" x=").append(cur.getLeft()).append("..").append(cur.getRight())
                  .append(" p=").append(cur.getPaddingLeft()).append(",").append(cur.getPaddingRight()).append("]");
                if (cur.getParent() instanceof View) cur = (View) cur.getParent();
                else break;
            }
            Log.i(TAG, sb.toString());
        }
    }

    private void restoreStockLayout() {
        if (statusBarRoot != null) {
            statusBarRoot.setOnTouchListener(null);
        }
        if (statusBarRoot != null && origRootPad != null) {
            statusBarRoot.setPadding(origRootPad[0], origRootPad[1], origRootPad[2], origRootPad[3]);
        }
        if (statusBarIconsFrame != null && origIconsPad != null) {
            statusBarIconsFrame.setPadding(origIconsPad[0], origIconsPad[1], origIconsPad[2], origIconsPad[3]);
        }
        if (statusBarRoot != null && statusBarRoot.getParent() instanceof ViewGroup && origParentPad != null) {
            ((ViewGroup) statusBarRoot.getParent()).setPadding(origParentPad[0], origParentPad[1], origParentPad[2], origParentPad[3]);
        }
        if (weatherAnimView != null) {
            weatherAnimView.stop();
            detachFromParent(weatherAnimView);
        }
        if (weatherSyncManager != null) {
            weatherSyncManager.pauseForScreenOff();
        }
        currentLayoutIsThreeRow = false;
        currentLayoutIsLandscapeCustom = false;
        currentLayoutIsLandscapeStock = false;
        previewIslandForced = false;
        previewLandscapeForced = false;
        cancelAllSlotAnimations();
        if (widgets != null) widgets.setThreeRowCompact(false);
        if (batteryBarView != null) {
            detachFromParent(batteryBarView);
        }
        if (hyperRoot != null) {
            hyperRoot.removeAllViews();
            detachFromParent(hyperRoot);
        }
        for (Map.Entry<View, ViewGroup> entry : origParents.entrySet()) {
            View v = entry.getKey();
            ViewGroup origParent = entry.getValue();
            if (v != null && origParent != null && v.getParent() != origParent) {
                detachFromParent(v);
                Integer idx = origIndices.get(v);
                int safeIdx = (idx != null && idx >= 0 && idx <= origParent.getChildCount()) ? idx : origParent.getChildCount();
                ViewGroup.LayoutParams lp = origLps.get(v);
                if (lp != null) origParent.addView(v, safeIdx, lp);
                else origParent.addView(v, safeIdx);
                v.setScaleX(1f);
                v.setScaleY(1f);
                v.setTranslationY(0f);
                v.setLayoutDirection(View.LAYOUT_DIRECTION_INHERIT);
                clearTintRecursive(v);
            }
        }
        if (statusBarContents != null) {
            statusBarContents.setVisibility(View.VISIBLE);
            statusBarContents.setAlpha(1f);
        }
        restoreKeyguardStockContent();
        restoreControlCenterFakeBar();
        if (keyguardMirrorView != null) {
            detachFromParent(keyguardMirrorView);
        }
        if (statusBarRoot != null && originalStatusBarHeight > 0 && statusBarRoot.getLayoutParams() != null) {
            statusBarRoot.getLayoutParams().height = originalStatusBarHeight;
            statusBarRoot.requestLayout();
        }
    }

    private void syncAdaptiveTint() {
        int detected = lastDetectedTint;
        if (shouldMirrorKeyguard() && isKeyguardBarVisible() && keyguardTintSource != null) {
            int c = keyguardTintSource.getCurrentTextColor();
            if (Color.alpha(c) > 60) detected = c;
        } else if (stockClock instanceof TextView) {
            int c = ((TextView) stockClock).getCurrentTextColor();
            if (Color.alpha(c) > 60) detected = c;
        }
        if (detected != lastDetectedTint) {
            lastDetectedTint = detected;
            boolean lightBg = Color.luminance(detected) < 0.45f;
            if (widgets != null) widgets.setTintColor(detected);
            if (dualSignalView != null) dualSignalView.setTintColor(detected);
            if (customWifiView != null) customWifiView.setTintColor(detected);
            if (customBatteryView != null) customBatteryView.setTintColor(detected);
            if (weatherAnimView != null) weatherAnimView.setLightBackground(lightBg);
            if (stockBatteryMirrorView != null) stockBatteryMirrorView.refresh();
            syncFilteredNotifIcons();
            syncFilteredStatusIcons();
            invalidateKeyguardMirror();
        }
    }

    /** LinearLayout that keeps pivotX/Y synchronously anchored inside onSizeChanged (0-frame lag for scaled rows). */
    private static class AnchoredRowLayout extends LinearLayout {
        private Boolean anchorStart = null;

        AnchoredRowLayout(Context ctx) {
            super(ctx);
        }

        void setAnchorStart(boolean start) {
            this.anchorStart = start;
            if (getWidth() > 0 || getHeight() > 0) {
                setPivotX(start ? 0f : getWidth());
                setPivotY(getHeight() * 0.5f);
            }
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            if (anchorStart != null) {
                setPivotX(anchorStart ? 0f : w);
                setPivotY(h * 0.5f);
            }
        }
    }

    private LinearLayout makeRowBox(int gravity) {
        AnchoredRowLayout ll = new AnchoredRowLayout(app);
        ll.setOrientation(LinearLayout.HORIZONTAL);
        ll.setGravity(gravity);
        ll.setClipChildren(true);
        ll.setClipToPadding(true);
        return ll;
    }

    private LinearLayout.LayoutParams wrapLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lp.gravity = Gravity.CENTER_VERTICAL;
        return lp;
    }

    private void detachFromParent(View v) {
        if (v != null && v.getParent() instanceof ViewGroup) {
            ((ViewGroup) v.getParent()).removeView(v);
        }
    }

    private String readFileText(String path) {
        try {
            File f = new File(path);
            if (!f.canRead()) return null;
            StringBuilder sb = new StringBuilder();
            try (BufferedReader br = new BufferedReader(new FileReader(f))) {
                String line;
                while ((line = br.readLine()) != null) sb.append(line).append('\n');
            }
            return sb.toString();
        } catch (Throwable ignored) {
            return null;
        }
    }

    private float dp(float v) {
        if (cachedDensity <= 0f) {
            cachedDensity = app.getResources().getDisplayMetrics().density;
        }
        return v * cachedDensity;
    }

    private int dpInt(float v) {
        return Math.round(dp(v));
    }
}
