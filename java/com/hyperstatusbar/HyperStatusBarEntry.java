package com.hyperstatusbar;

import android.app.Application;
import android.util.Log;

public class HyperStatusBarEntry {
    private static final String TAG = "HyperStatusBar";
    private static volatile boolean initialized = false;
    private static StatusBarController controller;

    public static void init(Application app, String configJson) {
        if (initialized || app == null) return;
        initialized = true;
        try {
            Log.i(TAG, "Initializing HyperStatusBar inside " + app.getPackageName());
            controller = new StatusBarController(app, configJson);
            controller.start();
        } catch (Throwable t) {
            Log.e(TAG, "HyperStatusBar init failed", t);
        }
    }
}
