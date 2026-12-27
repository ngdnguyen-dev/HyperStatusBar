#!/system/bin/sh
MODDIR="${0%/*}"
CFG_DIR="/data/adb/hyperstatusbar"
CFG_FILE="$CFG_DIR/config.json"
TMP_CFG="/data/local/tmp/hyperstatusbar_config.json"

mkdir -p "$CFG_DIR"
if [ ! -f "$CFG_FILE" ]; then
    cp "$MODDIR/config.default.json" "$CFG_FILE"
fi

# Mirror config to world-readable tmp path for live hot-reload from WebUI
cp "$CFG_FILE" "$TMP_CFG" 2>/dev/null
chmod 0644 "$TMP_CFG" 2>/dev/null

# Wait for boot complete
while [ "$(getprop sys.boot_completed)" != "1" ]; do
    sleep 2
done
sleep 3

# Re-sync config in case SystemUI started early
cp "$CFG_FILE" "$TMP_CFG" 2>/dev/null
chmod 0644 "$TMP_CFG" 2>/dev/null
am broadcast -a com.hyperstatusbar.RELOAD_CONFIG --es config_path "$TMP_CFG" >/dev/null 2>&1
