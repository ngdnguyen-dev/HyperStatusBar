#!/system/bin/sh
# KernelSU Action button: trigger SELinux-safe live config reload
CFG_FILE="/data/adb/hyperstatusbar/config.json"
if [ -f "$CFG_FILE" ]; then
    B64=$(base64 "$CFG_FILE" 2>/dev/null | tr -d '\n\r')
    am broadcast -a com.hyperstatusbar.RELOAD_CONFIG --es config_b64 "$B64" >/dev/null 2>&1
    echo "HyperStatusBar: Đã tải lại cấu hình!"
else
    echo "HyperStatusBar: Không tìm thấy file cấu hình."
fi
