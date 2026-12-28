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
await e.BUCKET.put("audio/list.json", JSON.stringify({ groups: [{ id: "bells", name: "Tiếng chuông", items: [{ order: 1, title: "Chuông lớn", key: "audio/bells/a.mp3", duration: "0:12" }] }, { id: "dohas", name: "Dohas", items: [] }] }));

http.createServer(async (q, r) => {
  const chunks = [];
  for await (const c of q) chunks.push(c);
  const res = await worker.fetch(new Request("http://localhost:8799" + q.url, { method: q.method, headers: new Headers(q.headers), body: chunks.length ? Buffer.concat(chunks) : undefined }), e, {});
  const out = Buffer.from(await res.arrayBuffer());
  r.writeHead(res.status, Object.fromEntries(res.headers));
  r.end(out);
}).listen(8799, () => console.log("http://localhost:8799/quan-tri  admin / " + MASTER));
