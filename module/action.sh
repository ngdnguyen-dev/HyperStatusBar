#!/system/bin/sh
# KernelSU Action button: trigger SELinux-safe live config & weather reload
CFG_FILE="/data/adb/hyperstatusbar/config.json"
if [ -f "$CFG_FILE" ]; then
    B64=$(base64 "$CFG_FILE" 2>/dev/null | tr -d '\n\r')
    MIUI_LOC=$(cat /data/user/0/com.miui.weather2/files/loc.json 2>/dev/null | tr -d '\n\r ')
    if [ -n "$MIUI_LOC" ]; then
        am broadcast -a com.hyperstatusbar.RELOAD_CONFIG --es config_b64 "$B64" --es miui_loc "$MIUI_LOC" --ez refresh_weather true >/dev/null 2>&1
    else
        am broadcast -a com.hyperstatusbar.RELOAD_CONFIG --es config_b64 "$B64" --ez refresh_weather true >/dev/null 2>&1
    fi
    echo "HyperStatusBar: Đã tải lại cấu hình & đồng bộ thời tiết!"
else
    echo "HyperStatusBar: Không tìm thấy file cấu hình."
fi
