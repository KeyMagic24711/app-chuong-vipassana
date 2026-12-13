set -x
P=vn.chuongthien.app
adb root || true
sleep 3
adb shell cmd alarm set-timezone Asia/Ho_Chi_Minh || adb shell setprop persist.sys.timezone Asia/Ho_Chi_Minh
adb install -r -g app.apk
adb shell pm grant $P android.permission.POST_NOTIFICATIONS || true
adb shell appops set $P SYSTEM_ALERT_WINDOW allow || true
adb shell appops set $P USE_FULL_SCREEN_INTENT allow || true
adb shell appops set $P SCHEDULE_EXACT_ALARM allow || true
adb shell dumpsys deviceidle whitelist +$P || true
adb shell settings put system screen_off_timeout 1800000
adb shell svc power stayon true
adb shell input keyevent 82
sleep 40
adb shell cmd uimode night no
python3 tools/shots2.py sang || true
adb shell cmd uimode night yes
sleep 2
python3 tools/shots2.py toi || true
exit 0
