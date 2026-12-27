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

# Re-sync config via SELinux-safe Base64 broadcast in case SystemUI started early
B64=$(base64 "$CFG_FILE" 2>/dev/null | tr -d '\n\r')
MIUI_LOC=$(cat /data/user/0/com.miui.weather2/files/loc.json 2>/dev/null | tr -d '\n\r ')
if [ -n "$B64" ]; then
    if [ -n "$MIUI_LOC" ]; then
        am broadcast -a com.hyperstatusbar.RELOAD_CONFIG --es config_b64 "$B64" --es miui_loc "$MIUI_LOC" >/dev/null 2>&1
    else
        am broadcast -a com.hyperstatusbar.RELOAD_CONFIG --es config_b64 "$B64" >/dev/null 2>&1
    fi
fi
