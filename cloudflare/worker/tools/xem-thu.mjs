// Xem thử web quản trị tại máy với dữ liệu giả, không đụng Worker thật.
// Chạy: node cloudflare/worker/tools/xem-thu.mjs  rồi mở http://localhost:8799/quan-tri
// Tên đăng nhập admin, mật khẩu là MASTER giả trong test/gia.mjs (chương trình in ra).
import http from "node:http";
import { gzipSync } from "node:zlib";
import worker from "../src/index.js";
import { call, MASTER, setup } from "../test/gia.mjs";

const s = await setup(), e = s.e;
e.NOW = () => Date.now();
e.KHOA = e.BUCKET;
const now = Date.now();
const data = {
  schema: 10, prefs: { defaultProgramId: 1 }, course_run: [],
  ringtone: [{ id: 1, name: "1", uri: "raw:bell_1", builtIn: 1 }, { id: 3, name: "3", uri: "raw:bell_3", builtIn: 1 }],
  program: [{ id: 1, name: "Ngày thường", isCourse: 0, dayCount: 1, dayLabels: "" }, { id: 2, name: "Khóa 10 ngày", isCourse: 1, dayCount: 3, startIndex: 1, dayLabels: "" }],
  bell: [[4, 0, "Thức dậy"], [4, 30, "Thiền buổi sáng"], [6, 30, "Ăn sáng"], [21, 0, "Đi ngủ"]].map((b, i) => ({ id: i + 1, hour: b[0], minute: b[1], name: b[2], ringtoneId: 3, enabled: 1, programId: 1, day: 0, parts: null })),
};
await call(e, "PUT", "bell/snapshot", { dev: s.bell, body: { rev: 1, data: gzipSync(JSON.stringify(data)).toString("base64"), hash: "h" } });
const status = (b, o) => e.DB.db.prepare("UPDATE device SET status = ?, seen = ? WHERE id = ?").run(JSON.stringify(o), now, b.id);
status(s.bell, { battery: 82, volume: 80, next: { at: now + 3600000, name: "Thiền buổi chiều" }, later: [{ at: now + 7200000, name: "Uống trà" }] });
status(s.bell2, { battery: 12, volume: 60 });
await e.BUCKET.put("audio/list.json", JSON.stringify({ groups: [{ id: "morning-chantings", name: "Morning Chantings", items: [{ order: 1, title: "D1 Atanatiya Sutta", key: "audio/morning-chantings/01.mp3", duration: "33:21", size_bytes: 32135646 }, { order: 2, title: "D2 Ratana Sutta", key: "audio/morning-chantings/02.mp3", duration: "30:02", size_bytes: 28935877, encrypted: true }] }, { id: "dohas", name: "Dohas", items: [] }] }));
await e.BUCKET.put("presets/chuong_mau.json", JSON.stringify({ phienBan: 8, loai: "chuong-trinh-chuong-mau", khoAmThanh: {}, danhSachDoiTheoNgay: {}, chuongTrinh: [{ id: "ngay-thuong", ten: "Ngày không có khóa thiền", dungChoKhoaThien: false, startIndex: 0, hienThanhThoiGian: false, dayGroups: "", ngay: [{ ten: "Ngày 1", nhan: "", chuong: [["04:00", "Thức dậy", "3"], ["04:30", "Thiền buổi sáng", "3"], ["11:00", "Ăn trưa", "3"]] }] }, { id: "khoa-10-ngay", ten: "Khóa 10 ngày", dungChoKhoaThien: true, startIndex: 1, hienThanhThoiGian: false, dayGroups: "2", ngay: [{ ten: "Ngày 0", nhan: "Nhập khóa", chuong: [["19:00", "Phổ biến nội quy", "3"]] }, { ten: "Ngày 1", nhan: "", chuong: [["04:00", "Thức chúng", "3"], ["06:30", "Ăn sáng", "3+DOHA"]] }] }] }));

http.createServer(async (q, r) => {
  const chunks = [];
  for await (const c of q) chunks.push(c);
  const res = await worker.fetch(new Request("http://localhost:8799" + q.url, { method: q.method, headers: new Headers(q.headers), body: chunks.length ? Buffer.concat(chunks) : undefined }), e, {});
  const out = Buffer.from(await res.arrayBuffer());
  r.writeHead(res.status, Object.fromEntries(res.headers));
  r.end(out);
}).listen(8799, () => console.log("http://localhost:8799/quan-tri  admin / " + MASTER));
