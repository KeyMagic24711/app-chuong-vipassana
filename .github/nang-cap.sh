#!/bin/bash
# Nâng cấp thật trên máy ảo: cài bản cũ, ghi dữ liệu mẫu, cài đè bản mới, so từng dòng. Dùng trong kiem-thu.yml.
set -euo pipefail
apk=$1; mkdir -p nang-cap
adb root; adb wait-for-device; sleep 3
P=vn.chuongthien.app; D=/data/user_de/0/$P; DB=$D/databases/chuong.db
sql() { adb shell "sqlite3 $DB \"$1\"" | tr -d '\r'; }
stop() { adb shell am force-stop "$1"; sleep 2; }
own() { adb shell "u=\$(stat -c %u $D); chown -R \$u:\$u $D/databases $D/shared_prefs; restorecon -R $D"; }
run() { adb logcat -c; adb shell am start -W -n "$1"; sleep "$2"; adb shell pidof "${1%%/*}" > /dev/null || { echo "::error::$1 không chạy"; adb logcat -d -b crash | tail -60; exit 1; }
  if adb logcat -d -b crash | grep -q "Process: ${1%%/*}"; then echo "::error::$1 bị lỗi khi mở"; adb logcat -d -b crash | tail -60; exit 1; fi; }
dump() {
  sql "SELECT id,name,uri,durationMs,builtIn,remoteKey FROM ringtone ORDER BY id"
  sql "SELECT id,name,isCourse,dayCount,dayLabels,runOf,forDay,startIndex,protect,numbered FROM program ORDER BY id"
  sql "SELECT id,hour,minute,name,ringtoneId,enabled,programId,day,parts FROM bell ORDER BY id"
  sql "SELECT id,programId,name,startDay,dayCount,remind FROM course_run ORDER BY id"
  sql "SELECT id,bellName,status,detail FROM history WHERE id=9001"
}

adb install "$apk/cu-chuong.apk"; adb shell pm grant $P android.permission.POST_NOTIFICATIONS
run $P/.ui.MainActivity 20; stop $P
day=$(( $(date +%s) / 86400 + 40 ))
sql "INSERT INTO ringtone(id,name,uri,durationMs,builtIn,createdAt) VALUES(901,'Bài thử nâng cấp','file:thu.mp3',60000,0,0)"
sql "UPDATE bell SET name='Chuông sửa tay',hour=3,minute=21,enabled=0,ringtoneId=901 WHERE id=(SELECT min(id) FROM bell WHERE programId=1)"
sql "INSERT INTO course_run(id,programId,name,startDay,copyId,dayCount,remind,remindSent,endedAt,endNotified,createdAt) VALUES(77,2,'Khóa 10 ngày',$day,0,12,1,0,0,0,0)"
sql "INSERT INTO history(id,bellName,scheduledAt,status,output,detail,at) VALUES(9001,'Chuông cũ',$(date +%s)000,'ok','Loa ngoài','ghi trước khi nâng cấp',$(date +%s)000)"
# Đang để giao diện Tối, âm lượng 65%.
adb shell "f=$D/shared_prefs/chuong.xml; sed -i -e '/name=\"themeMode\"/d' -e '/name=\"volumePct\"/d' -e 's#</map>#<int name=\"themeMode\" value=\"2\" /><int name=\"volumePct\" value=\"65\" /></map>#' \$f"
own
run $P/.ui.MainActivity 12; stop $P
dump > nang-cap/truoc.txt; [ -s nang-cap/truoc.txt ]; own
adb install -r "$apk/moi-chuong.apk"
run $P/.ui.MainActivity 20
adb exec-out screencap -p > nang-cap/chuong.png
stop $P
dump > nang-cap/sau.txt
wc -l nang-cap/*.txt
# Không viết "diff && echo": set -e bỏ qua lỗi của vế đầu, dữ liệu lệch vẫn báo đạt.
if ! diff nang-cap/truoc.txt nang-cap/sau.txt > nang-cap/lech.txt; then
  cat nang-cap/lech.txt; echo "::error::Dữ liệu đổi sau khi nâng cấp: $(head -8 nang-cap/lech.txt | tr '\n' ' ')"; exit 1
fi
for x in 'Chuông sửa tay' 'Bài thử nâng cấp' 'Chuông cũ'; do grep -q "$x" nang-cap/sau.txt || { echo "::error::Thiếu dữ liệu mẫu: $x"; exit 1; }; done
v=$(sql 'PRAGMA user_version'); [ "$v" = 10 ] || { echo "::error::CSDL phiên bản $v, cần 10"; exit 1; }
adb shell cat $D/shared_prefs/chuong.xml > nang-cap/cai-dat.xml
grep -q 'name="themeMode" value="2"' nang-cap/cai-dat.xml
grep -q 'name="volumePct" value="65"' nang-cap/cai-dat.xml
if grep -q 'name="themeSet" value="1"' nang-cap/cai-dat.xml; then echo "::error::nâng cấp phải ra bộ màu Cổ điển"; exit 1; fi

R=vn.vipassanabell.remote; A=$R/vn.chuongthien.app.remote.RemoteActivity
adb install "$apk/cu-remote.apk"; run $A 10; stop $R
adb install -r "$apk/moi-remote.apk"; adb shell pm grant $R android.permission.POST_NOTIFICATIONS; run $A 12
adb exec-out screencap -p > nang-cap/bell-remote.png
echo "::notice::Nâng cấp giữ nguyên $(wc -l < nang-cap/sau.txt) dòng dữ liệu, CSDL phiên bản $v"
