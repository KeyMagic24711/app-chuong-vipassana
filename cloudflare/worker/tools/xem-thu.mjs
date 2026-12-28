// Xem thử web quản trị tại máy với dữ liệu giả, không đụng Worker thật.
// Chạy: node cloudflare/worker/tools/xem-thu.mjs  rồi mở http://localhost:8799/quan-tri
// Tên đăng nhập admin, mật khẩu là MASTER giả trong test/gia.mjs (chương trình in ra). Máy chuông giả trả lời mọi lệnh sau một giây.
import http from "node:http";
import { readFileSync } from "node:fs";
import { gunzipSync, gzipSync } from "node:zlib";
import worker from "../src/index.js";
import { call, FakeBucket, MASTER, setup } from "../test/gia.mjs";

const s = await setup(), e = s.e;
e.NOW = () => Date.now();
e.KHOA = new FakeBucket();
const old = JSON.parse(readFileSync(new URL("../../../app/src/main/assets/chuong_mau.json", import.meta.url), "utf8"));
await e.BUCKET.put("presets/chuong_mau.json", JSON.stringify(old));
const wav = (sec) => { const n = 8000 * sec, b = Buffer.alloc(44 + n, 128); b.write("RIFF", 0); b.writeUInt32LE(36 + n, 4); b.write("WAVEfmt ", 8); b.writeUInt32LE(16, 16); b.writeUInt16LE(1, 20); b.writeUInt16LE(1, 22); b.writeUInt32LE(8000, 24); b.writeUInt32LE(8000, 28); b.writeUInt16LE(1, 32); b.writeUInt16LE(8, 34); b.write("data", 36); b.writeUInt32LE(n, 40); return new Uint8Array(b); };
const names = { "morning-chantings": "Morning Chantings", dohas: "Dohas", "special-chantings": "Special Chantings", "group-sittings": "Group Sittings" };
const groups = Object.entries(names).map(([id, name]) => ({ id, name, items: Object.values(old.khoAmThanh).filter((x) => x.group === id).map((x, i) => ({ order: i + 1, title: x.title, key: x.key, size_bytes: x.size, duration: x.duration })) }));
for (const x of groups.flatMap((g) => g.items)) await e.BUCKET.put(x.key, wav(20));
await e.BUCKET.put("audio/list.json", JSON.stringify({ version: 1, groups }));
await e.BUCKET.put("apk/latest.json", JSON.stringify({ versionName: "2.0" }));
await e.BUCKET.put("apk/remote/latest.json", JSON.stringify({ versionName: "2.0" }));

// Gói lịch của máy: khóa 10 ngày đang ở Ngày 5, có Dohas theo ngày.
const D = old.danhSachDoiTheoNgay.DOHA_K10, day0 = Math.floor(Date.now() / 864e5) - 5;
const k10 = old.chuongTrinh.find((x) => x.id === "khoa-10-ngay"), nt = old.chuongTrinh.find((x) => x.id === "ngay-thuong");
const ringtone = [1, 3, 6, 9].map((n, i) => ({ id: i + 1, name: String(n), uri: "raw:bell_" + n, durationMs: 30000, builtIn: 1, createdAt: 1, remoteKey: null }))
  .concat(D.map((k, i) => ({ id: 10 + i, name: old.khoAmThanh[k].title, uri: "file:kho_" + i, durationMs: 2800000, builtIn: 0, createdAt: 1, remoteKey: k })), { id: 40, name: "Nhạc riêng của máy", uri: "file:rieng.mp3", durationMs: 60000, builtIn: 0, createdAt: 1, remoteKey: null });
const tone = (c) => ({ 1: 1, 3: 2, 6: 3, 9: 4 })[c] || 2;
let id = 0;
const bells = (p, pid) => p.ngay.flatMap((d, day) => d.chuong.map((b) => ({ id: ++id, hour: +b[0].slice(0, 2), minute: +b[0].slice(3), name: b[1], ringtoneId: tone(b[2]), enabled: 1, programId: pid, day, originId: null,
  parts: b[2] === "3+DOHA" ? JSON.stringify({ mode: 1, parts: [{ items: [[2]], rotate: false, timing: 1, sec: 0, idx: 0, played: -1 }, { items: D.map((_, i) => [10 + i]), rotate: false, timing: 1, sec: 23640, idx: 0, played: -1, byDay: true }] }) : null })));
const data = {
  schema: 10, prefs: { defaultProgramId: 1 }, ringtone,
  course_run: [{ id: 1, programId: 2, name: "Khóa 10 ngày", startDay: day0, dayCount: 13, copyId: 3 }],
  program: [{ id: 1, name: nt.ten, isCourse: 0, dayCount: 1, dayLabels: "", startIndex: 0, numbered: 1, runOf: null, forDay: null }, { id: 2, name: "Khóa 10 ngày", isCourse: 1, dayCount: 13, startIndex: 1, numbered: 1, dayLabels: k10.ngay.map((x) => x.nhan).join("\n"), runOf: null, forDay: null }, { id: 3, name: "Khóa 10 ngày", isCourse: 1, dayCount: 13, startIndex: 1, numbered: 1, dayLabels: k10.ngay.map((x) => x.nhan).join("\n"), runOf: 2, forDay: null }],
  bell: [...bells(nt, 1), ...bells(k10, 2), ...bells(k10, 3)],
};
const push = (dev, rev, d) => call(e, "PUT", "bell/snapshot", { dev, body: { rev, data: gzipSync(JSON.stringify(d)).toString("base64"), hash: "h" + rev } });
await push(s.bell, 1, data);
await push(s.bell2, 1, data);
const now = Date.now(), at = (m) => now + m * 60000;
const state = { [s.bell.id]: { battery: 82, charging: true, volume: 80, askPassword: true, pin: true, output: "Loa điện thoại", next: { at: at(42), name: "Thiền buổi chiều", sound: "3 tiếng chuông" }, later: [{ at: at(120), name: "Uống trà" }, { at: at(200), name: "Pháp thoại" }], missed: [{ id: 5, at: at(-118), name: "Ngồi thiền 8:30" }] }, [s.bell2.id]: { battery: 12, volume: 60, next: { at: at(42), name: "Thiền buổi chiều" } } };
const save = (b, seen = Date.now()) => e.DB.db.prepare("UPDATE device SET status = ?, seen = ?, app = '1.6d' WHERE id = ?").run(JSON.stringify(state[b.id]), seen, b.id);
save(s.bell); save(s.bell2, now - 3 * 36e5);

// Các máy ở Hướng dẫn thiền
const app = async (h, body, dev) => { const b = JSON.stringify(body); await worker.fetch(new Request("http://x/v1/khoa/hello", { method: "POST", headers: { authorization: "Khoa " + h.repeat(64), "content-length": String(b.length), ...(dev ? { "x-device": dev.id + "." + dev.key } : {}) }, body: b }), e, {}); };
await app("a", { kind: "bell", model: "Galaxy A15", app: "2.0", open: true }, s.bell);
await app("b", { kind: "bell", model: "Redmi Note 13", app: "1.6d", open: true }, s.bell2);
await app("c", { kind: "remote", model: "Pixel 8", app: "2.0", open: true });
await app("d", { kind: "remote", model: "robolectric robolectric", app: "1.0" });

// Máy chuông giả: nhận lệnh, làm, trả lời.
let rev = 1;
setInterval(async () => {
  const l = (await call(e, "GET", "bell/commands", { dev: s.bell })).j.items || [], v = state[s.bell.id];
  for (const c of l) {
    const b = c.body || {}, r = {};
    let ok = true;
    if (c.type === "volume") v.volume = b.pct;
    if (c.type === "pause") { v.pauseUntil = b.until; r.undo = c.id; }
    if (c.type === "resume") delete v.pauseUntil;
    if (c.type === "shift") { v.next.at += b.delta * 60000; r.undo = c.id; }
    if (c.type === "skip") { v.next = v.later.shift(); r.undo = c.id; }
    if (c.type === "missed") v.missed = [];
    if (c.type === "pin") v.askPassword = b.on;
    if (c.type === "stop") r.was = true;
    if (c.type === "apply") {
      if (c.baseRev !== rev) { ok = false; r.conflict = true; } else { const d = JSON.parse(gunzipSync(Buffer.from(b.data, "base64"))); await push(s.bell, ++rev, d); console.log("máy nhận lịch, " + d.bell.length + " chuông, " + d.ringtone.length + " nhạc"); globalThis.last = d; }
    }
    r.status = v;
    await call(e, "POST", "bell/commands/" + c.id, { dev: s.bell, body: { ok, result: r } });
  }
  save(s.bell);
}, 1000).unref();

const srv = http.createServer(async (q, r) => {
  const chunks = [];
  for await (const c of q) chunks.push(c);
  const h = new Headers();
  for (const [k, v] of Object.entries(q.headers)) if (typeof v === "string") h.set(k, v);
  const res = await worker.fetch(new Request("http://localhost:8799" + q.url, { method: q.method, headers: h, body: chunks.length ? Buffer.concat(chunks) : undefined }), e, {});
  const out = Buffer.from(await res.arrayBuffer());
  const head = Object.fromEntries(res.headers);
  if (head["set-cookie"]) head["set-cookie"] = head["set-cookie"].replace("; Secure", ""); // xem thử chạy bằng http
  r.writeHead(res.status, head);
  r.end(out);
});
srv.listen(8799, () => console.log("http://localhost:8799/quan-tri  admin / " + MASTER));
