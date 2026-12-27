#!/system/bin/sh
# KernelSU Action button: trigger live reload & restart SystemUI if needed
CFG_FILE="/data/adb/hyperstatusbar/config.json"
TMP_CFG="/data/local/tmp/hyperstatusbar_config.json"
if [ -f "$CFG_FILE" ]; then
    cp "$CFG_FILE" "$TMP_CFG"
    chmod 0644 "$TMP_CFG"
    am broadcast -a com.hyperstatusbar.RELOAD_CONFIG --es config_path "$TMP_CFG" >/dev/null 2>&1
    echo "HyperStatusBar: Config reloaded!"
else
    echo "HyperStatusBar: Config not found."
fi
