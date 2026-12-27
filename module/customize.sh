#!/system/bin/sh
ui_print "- Installing HyperStatusBar (No-LSPosed KernelSU Module)"
CFG_DIR="/data/adb/hyperstatusbar"
mkdir -p "$CFG_DIR"
if [ ! -f "$CFG_DIR/config.json" ]; then
    cp "$MODPATH/config.default.json" "$CFG_DIR/config.json"
fi
chmod 0644 "$CFG_DIR/config.json"
chmod 0755 "$MODPATH/service.sh" "$MODPATH/action.sh" "$MODPATH/uninstall.sh" 2>/dev/null
ui_print "- Done! Open WebUI in KernelSU Manager to customize."
