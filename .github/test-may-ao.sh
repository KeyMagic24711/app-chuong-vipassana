#!/bin/bash
# Chạy test giao diện trên máy ảo, kéo ảnh chụp về, giữ mã lỗi của test.
# Trượt thì in ra log: lỗi của test, nhật ký cuối của máy ảo và của máy chạy (máy ảo tự tắt thì adb không lấy lại được nữa nên phải ghi từ đầu).
out=app/build/reports/androidTests; mkdir -p "$out" app/build/emulator-shots
adb logcat -v time > "$out/logcat.txt" 2>&1 &
log=$!
gradle --no-daemon connectedChuongDebugAndroidTest; s=$?
adb pull /sdcard/Download/vip-shots/. app/build/emulator-shots/ || true
kill "$log" 2>/dev/null || true
if [ "$s" != 0 ]; then
  echo "=== Lỗi của test"
  find app/build/outputs/androidTest-results -name '*.xml' -exec grep -hA12 '<failure' {} + | cut -c1-400 | head -60
  echo "=== Lỗi trong nhật ký máy ảo"
  grep -E ' [EF]/|FATAL|AndroidRuntime|lowmemorykiller|ANR in|TestRunner' "$out/logcat.txt" | tail -120 | cut -c1-300
  echo "=== 60 dòng cuối của nhật ký máy ảo"
  tail -60 "$out/logcat.txt" | cut -c1-300
  echo "=== Máy chạy: bộ nhớ, tiến trình máy ảo, lỗi hệ thống"
  free -m; pgrep -af qemu-system | cut -c1-120 || echo "Máy ảo không còn chạy"
  sudo dmesg | grep -iE 'oom|killed|segfault|trap|qemu|swiftshader' | tail -20
fi
exit $s
