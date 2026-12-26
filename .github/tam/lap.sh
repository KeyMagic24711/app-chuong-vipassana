#!/bin/bash
# TẠM: cài APK của biến thể rồi chạy 2 bài 6 lần, in từng lần.
d=$1; adb install -r -g "$d/app.apk"; adb install -r -g "$d/test.apk"
r=$(adb shell pm list instrumentation | grep chuongthien | sed 's/instrumentation://; s/ .*//' | tr -d '\r')
for i in 1 2 3 4 5 6; do
  o=$(timeout 120 adb shell am instrument -w -e class vn.chuongthien.app.UiFlowTest#switchLanguageBothWays,vn.chuongthien.app.UiFlowTest#skyThemeOnMainScreens "$r" 2>&1)
  if echo "$o" | grep -q "^OK (2 tests)"; then echo "KETQUA lần $i: ĐẠT"
  elif adb shell true 2>/dev/null; then echo "KETQUA lần $i: TRƯỢT, máy ảo còn chạy"; echo "$o" | head -20
  else echo "KETQUA lần $i: MÁY ẢO TẮT"; exit 0; fi
done
