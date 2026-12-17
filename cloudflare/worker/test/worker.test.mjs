// Test Worker bằng R2 giả, chạy: node --test cloudflare/worker/test/
import { test } from "node:test";
import assert from "node:assert/strict";
import { createHash } from "node:crypto";
import { deflateRawSync } from "node:zlib";
import worker, { inspectBackup } from "../src/index.js";

const sha = (b) => createHash("sha256").update(b).digest("hex");
const PROGRAM_KEY = "khoa-chuong-trinh-thu";
const APK_KEY = "khoa-apk-thu";

/** R2 giả: đủ các hàm Worker dùng (head, get, put có kiểm sha256, list có customMetadata, delete). */
class FakeBucket {
  constructor() { this.m = new Map(); }
  async head(k) { const o = this.m.get(k); return o ? { key: k, size: o.body.length, customMetadata: o.customMetadata } : null; }
  async get(k) { const o = this.m.get(k); return o ? { key: k, size: o.body.length, body: new Response(o.body).body } : null; }
  async put(k, body, opt = {}) {
    const b = body instanceof Uint8Array ? body : typeof body === "string" ? new TextEncoder().encode(body) : new Uint8Array(await new Response(body).arrayBuffer());
    if (opt.sha256 && sha(b) !== opt.sha256) throw new Error("checksum mismatch");
    this.m.set(k, { body: b, customMetadata: opt.customMetadata || {} });
    return { key: k, size: b.length };
  }
  async list({ prefix }) {
    return { objects: [...this.m.keys()].filter((k) => k.startsWith(prefix)).map((k) => ({ key: k, size: this.m.get(k).body.length, customMetadata: this.m.get(k).customMetadata })) };
  }
  async delete(k) { this.m.delete(k); }
}

const env = () => ({ BUCKET: new FakeBucket(), PROGRAM_KEY_SHA256: sha(PROGRAM_KEY), APK_KEY_SHA256: sha(APK_KEY).toUpperCase() });
const call = (e, method, path, { key, body, headers = {} } = {}) => {
  const h = new Headers(headers);
  if (key) h.set("authorization", "Bearer " + key);
  if (body != null) h.set("content-length", String(typeof body === "string" ? new TextEncoder().encode(body).length : body.length));
  return worker.fetch(new Request("https://api.test" + path, { method, headers: h, body }), e);
};

/** .zip giống ZipOutputStream của Java: nén deflate, cỡ ghi ở data descriptor (local header để 0). */
function zip(files) {
  const parts = [], central = [];
  let off = 0;
  for (const [name, content] of Object.entries(files)) {
    const raw = typeof content === "string" ? Buffer.from(content) : Buffer.from(content);
    const comp = deflateRawSync(raw);
    const nb = Buffer.from(name);
    const lh = Buffer.alloc(30); lh.writeUInt32LE(0x04034b50, 0); lh.writeUInt16LE(20, 4); lh.writeUInt16LE(8, 6); lh.writeUInt16LE(8, 8); lh.writeUInt16LE(nb.length, 26);
    const dd = Buffer.alloc(16); dd.writeUInt32LE(0x08074b50, 0); dd.writeUInt32LE(comp.length, 8); dd.writeUInt32LE(raw.length, 12);
    const ch = Buffer.alloc(46); ch.writeUInt32LE(0x02014b50, 0); ch.writeUInt16LE(20, 4); ch.writeUInt16LE(20, 6); ch.writeUInt16LE(8, 8); ch.writeUInt16LE(8, 10);
    ch.writeUInt32LE(comp.length, 20); ch.writeUInt32LE(raw.length, 24); ch.writeUInt16LE(nb.length, 28); ch.writeUInt32LE(off, 42);
    parts.push(lh, nb, comp, dd); central.push(ch, nb);
    off += 30 + nb.length + comp.length + 16;
  }
  const cd = Buffer.concat(central);
  const end = Buffer.alloc(22); end.writeUInt32LE(0x06054b50, 0); end.writeUInt16LE(central.length / 2, 8); end.writeUInt16LE(central.length / 2, 10);
  end.writeUInt32LE(cd.length, 12); end.writeUInt32LE(off, 16);
  return new Uint8Array(Buffer.concat([...parts, cd, end]));
}

const song = new Uint8Array(5000).map((_, i) => i % 7);
const songName = sha(song) + ".mp3";
const data = (extra = {}) => JSON.stringify({
  schema: 7, app: "1.3-thu2", createdAt: 1,
  program: [{ id: 1, name: "Ngày thường", runOf: null, forDay: null }, { id: 2, name: "bản chạy", runOf: 1, forDay: null }],
  bell: [{ id: 1 }, { id: 2 }, { id: 3 }], course_run: [],
  ringtone: [{ id: 1, builtIn: 1, remoteKey: null }, { id: 9, builtIn: 0, remoteKey: "audio/own/" + songName }],
  prefs: {}, ...extra,
});

test("ping công khai, khóa đúng thì biết vai trò, sai thì 401", async () => {
  const e = env();
  assert.equal((await call(e, "GET", "/v1/ping")).status, 200);
  assert.deepEqual(await (await call(e, "GET", "/v1/auth", { key: PROGRAM_KEY })).json(), { role: "program" });
  assert.deepEqual(await (await call(e, "GET", "/v1/auth", { key: APK_KEY })).json(), { role: "apk" });
  assert.equal((await call(e, "GET", "/v1/auth", { key: "sai" })).status, 401);
  assert.equal((await call(e, "GET", "/v1/auth")).status, 401);
  assert.equal((await call(e, "GET", "/khac")).status, 404);
});

test("đẩy nhạc tự thêm: đúng mã băm thì lưu, đẩy lại thì không ghi lại, sai mã băm hoặc sai khóa thì từ chối", async () => {
  const e = env();
  assert.equal((await call(e, "GET", "/v1/own/" + songName)).status, 404);
  assert.equal((await call(e, "PUT", "/v1/own/" + songName, { key: APK_KEY, body: song })).status, 401);
  const r = await call(e, "PUT", "/v1/own/" + songName, { key: PROGRAM_KEY, body: song });
  assert.equal(r.status, 200);
  assert.deepEqual(await r.json(), { key: "audio/own/" + songName, size: 5000, existed: false });
  assert.equal((await (await call(e, "PUT", "/v1/own/" + songName, { key: PROGRAM_KEY, body: song })).json()).existed, true);
  assert.deepEqual(await (await call(e, "GET", "/v1/own/" + songName)).json(), { exists: true, size: 5000 });
  const wrong = sha(new Uint8Array([1, 2, 3])) + ".mp3";
  assert.equal((await call(e, "PUT", "/v1/own/" + wrong, { key: PROGRAM_KEY, body: song })).status, 400);
  assert.equal((await call(e, "PUT", "/v1/own/abc.mp3", { key: PROGRAM_KEY, body: song })).status, 400);
  assert.equal((await call(e, "PUT", "/v1/own/" + sha(song) + ".exe", { key: PROGRAM_KEY, body: song })).status, 400);
});

test("bài quá 95 MB bị từ chối ngay từ Content-Length", async () => {
  const e = env();
  const req = new Request("https://api.test/v1/own/" + songName, { method: "PUT", headers: { authorization: "Bearer " + PROGRAM_KEY, "content-length": String(96 * 1024 * 1024) }, body: song });
  assert.equal((await worker.fetch(req, e)).status, 413);
});

test("đọc file sao lưu: tóm tắt đúng, từ chối file kèm nhạc, thiếu data.json, bản cũ", async () => {
  const i = await inspectBackup(zip({ "data.json": data() }));
  assert.deepEqual(i, { app: "1.3-thu2", programs: 1, bells: 3, runs: 0, own: ["audio/own/" + songName] });
  await assert.rejects(inspectBackup(zip({ "data.json": data(), "nhac/1_a.mp3": "x" })), /không được kèm nhạc/);
  await assert.rejects(inspectBackup(zip({ "khac.txt": "x" })), /thiếu data.json/);
  await assert.rejects(inspectBackup(zip({ "data.json": data({ schema: 6 }) })), /bản app cũ/);
  await assert.rejects(inspectBackup(new TextEncoder().encode("không phải zip")), /Không phải file sao lưu/);
});

test("đẩy bản sao lưu: cần bài nhạc có trước, lưu kèm tóm tắt, giữ 7 bản mới nhất, tải về được", async () => {
  const e = env();
  const z = zip({ "data.json": data() });
  const dev = { "x-device": encodeURIComponent("Máy Chánh điện") };
  assert.equal((await call(e, "PUT", "/v1/backups", { key: APK_KEY, body: z, headers: dev })).status, 401);
  const miss = await call(e, "PUT", "/v1/backups", { key: PROGRAM_KEY, body: z, headers: dev });
  assert.equal(miss.status, 409);
  await call(e, "PUT", "/v1/own/" + songName, { key: PROGRAM_KEY, body: song });
  const ids = [];
  for (let n = 0; n < 9; n++) {
    const r = await call(e, "PUT", "/v1/backups", { key: PROGRAM_KEY, body: z, headers: dev });
    assert.equal(r.status, 200);
    const o = await r.json();
    assert.equal(o.item.device, "Máy Chánh điện");
    assert.equal(o.item.programs, 1);
    assert.equal(o.item.own, 1);
    ids.push(o.item.id);
    await new Promise((res) => setTimeout(res, 1100)); // id theo giây
  }
  const list = (await (await call(e, "GET", "/v1/backups")).json()).items;
  assert.equal(list.length, 7);
  assert.deepEqual(list.map((x) => x.id), ids.slice(2).reverse());
  const got = await call(e, "GET", "/v1/backups/" + list[0].id);
  assert.equal(got.status, 200);
  assert.deepEqual(new Uint8Array(await got.arrayBuffer()), z);
  assert.equal((await call(e, "GET", "/v1/backups/" + ids[0])).status, 404);
  assert.equal((await call(e, "GET", "/v1/backups/../audio")).status, 404);
});

test("bản sao lưu quá 5 MB bị từ chối", async () => {
  const e = env();
  const big = new Uint8Array(5 * 1024 * 1024 + 1);
  assert.equal((await call(e, "PUT", "/v1/backups", { key: PROGRAM_KEY, body: big })).status, 413);
});

test("APK: chỉ khóa APK đẩy được; latest.json phải đúng dạng và trỏ tới APK đã có; kênh thử vào apk/test/", async () => {
  const e = env();
  const apk = new Uint8Array([0x50, 0x4b, 3, 4, 9, 9]);
  assert.equal((await call(e, "PUT", "/v1/apk/test/VipassanaBell-1.3-thu2.apk", { key: PROGRAM_KEY, body: apk })).status, 401);
  assert.equal((await call(e, "PUT", "/v1/apk/test/VipassanaBell-1.3-thu2.apk", { key: APK_KEY, body: apk })).status, 200);
  assert.ok(await e.BUCKET.head("apk/test/VipassanaBell-1.3-thu2.apk"));
  const latest = { versionCode: 134, versionName: "1.3-thu2", file: "VipassanaBell-1.3-thu2.apk", sha256: sha(apk), size: apk.length, notes: "thử" };
  assert.equal((await call(e, "PUT", "/v1/apk/test/latest.json", { key: APK_KEY, body: JSON.stringify(latest) })).status, 200);
  assert.ok(await e.BUCKET.head("apk/test/latest.json"));
  assert.equal(await e.BUCKET.head("apk/latest.json"), null);
  assert.equal((await call(e, "PUT", "/v1/apk/release/latest.json", { key: APK_KEY, body: JSON.stringify(latest) })).status, 409);
  assert.equal((await call(e, "PUT", "/v1/apk/test/latest.json", { key: APK_KEY, body: JSON.stringify({ ...latest, sha256: "x" }) })).status, 400);
  assert.equal((await call(e, "PUT", "/v1/apk/khac/latest.json", { key: APK_KEY, body: "{}" })).status, 404);
  assert.equal((await call(e, "PUT", "/v1/apk/test/../x.apk", { key: APK_KEY, body: apk })).status, 404);
  assert.equal((await call(e, "PUT", "/v1/apk/test/virus.exe", { key: APK_KEY, body: apk })).status, 400);
});
