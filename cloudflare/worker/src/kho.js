/**
 * Bản 2.0: sửa kho âm thanh và lịch mẫu trên web quản trị; app đọc kết quả.
 *
 * Kho âm thanh: audio/list.json vẫn là danh sách duy nhất, app cũ đọc như trước. Trường thêm (app cũ bỏ qua): was = các đường dẫn cũ
 * của bài đã thay file, encrypted = bài nằm ở kho riêng (R2 KHOA, tiền tố _kho/), app 2.0 tải qua /v1/kho/... rồi mã hóa trên máy.
 * Không bao giờ ghi đè file: thay file là thêm file mới, file cũ vào Thùng rác. Quá 30 ngày cron mới xóa hẳn, trừ file mà mẫu nằm sẵn
 * trong app cũ hoặc lịch của một máy còn gọi tới.
 *
 * Lịch mẫu: bản nháp và bản đã phát hành của từng lịch ở D1 (w_mau), mỗi lần phát hành giữ lại bản trước (w_mau_cu). App đọc
 * presets/mau-2.json; presets/chuong_mau.json của app cũ để nguyên.
 */
import { EMULATOR, auth, body, clean, err, init as initRemote, json, now, randomHex, sha256Hex } from "./remote.js";

export const Q = {
  song: 95 * 1024 * 1024,
  goneDays: 30,
  groups: 40,
  perGroup: 400,
  templates: 60,
  days: 60,
  bells: 120,
  parts: 12,
  data: 700 * 1024,
};
export const LIST = "audio/list.json";
export const MAU = "presets/mau-2.json";
const OLD = "presets/chuong_mau.json";
const PRIVATE = "_kho/";
/** Bài "Mở đầu thiền chung": app tự biết bài này, không nằm trong list.json và không sửa được trên web. */
export const OPENING = "audio/group-sittings/00 GS Opening.enc";
const DAY = 24 * 3600 * 1000;
const SONG = /^[A-Za-z0-9][A-Za-z0-9 _().&,-]{0,119}\.(mp3|m4a)$/;
const GROUP = /^[a-z0-9][a-z0-9-]{0,39}$/;
const KEY = /^audio\/[a-z0-9][a-z0-9-]{0,39}\/[^\/\u0000-\u001f]{1,140}$/;
const BELL = /^raw:bell_[1369]$/;
const MID = /^[a-z0-9][a-z0-9-]{0,39}$/;
const TIME = /^([01]\d|2[0-3]):[0-5]\d$/;

const SCHEMA = [
  "CREATE TABLE IF NOT EXISTS w_rac(id TEXT PRIMARY KEY, kind TEXT NOT NULL, data TEXT NOT NULL, at INTEGER NOT NULL)",
  "CREATE TABLE IF NOT EXISTS w_mau(id TEXT PRIMARY KEY, name TEXT NOT NULL, sort INTEGER NOT NULL DEFAULT 0, data TEXT NOT NULL, pub TEXT, ver INTEGER NOT NULL DEFAULT 0, at INTEGER NOT NULL)",
  "CREATE TABLE IF NOT EXISTS w_mau_cu(id TEXT NOT NULL, ver INTEGER NOT NULL, data TEXT NOT NULL, at INTEGER NOT NULL, PRIMARY KEY(id, ver))",
];
const ready = new WeakSet();
async function init(db) {
  await initRemote(db);
  if (ready.has(db)) return;
  await db.batch(SCHEMA.map((s) => db.prepare(s)));
  ready.add(db);
}
const q = (env, sql, ...a) => env.DB.prepare(sql).bind(...a);
const rows = async (env, sql, ...a) => (await q(env, sql, ...a).all()).results || [];
const parse = (s, other) => { try { return JSON.parse(s); } catch (_) { return other; } };
const stop = (status, message) => Object.assign(new Error(message), { status });
const type = (key) => (/\.m4a$/i.test(key) ? "audio/mp4" : /\.enc$/i.test(key) ? "application/octet-stream" : "audio/mpeg");
const two = (n) => String(n).padStart(2, "0");
const length = (ms) => {
  const s = Math.round(Math.max(0, Number(ms) || 0) / 1000);
  return s ? (s >= 3600 ? Math.floor(s / 3600) + ":" + two(Math.floor(s / 60) % 60) : String(Math.floor(s / 60))) + ":" + two(s % 60) : null;
};

// ───────── Danh sách kho ─────────

async function readList(env) {
  const o = await env.BUCKET.get(LIST);
  if (!o) return { list: { version: 1, groups: [] }, etag: null, text: null };
  const text = await new Response(o.body).text(), list = JSON.parse(text);
  if (!Array.isArray(list.groups)) list.groups = [];
  for (const g of list.groups) if (!Array.isArray(g.items)) g.items = [];
  return { list, etag: o.etag || null, text };
}

/** Sửa list.json: đọc, sửa, ghi. Có nơi khác vừa ghi thì đọc lại và làm lại, không đè. Giữ một bản trước khi sửa. */
async function edit(env, fn) {
  for (let i = 0; i < 4; i++) {
    const r = await readList(env);
    const out = await fn(r.list);
    r.list.updated = new Date(now(env)).toISOString().slice(0, 10);
    const opt = { httpMetadata: { contentType: "application/json", cacheControl: "no-cache" } };
    const done = await env.BUCKET.put(LIST, JSON.stringify(r.list, null, 2), r.etag ? { ...opt, onlyIf: { etagMatches: r.etag } } : opt);
    if (!done) continue;
    if (r.text) await env.BUCKET.put("audio/list.truoc.json", r.text, opt);
    return out;
  }
  throw stop(409, "Danh sách vừa được sửa ở nơi khác, thử lại");
}

const all = (list) => list.groups.flatMap((g) => g.items.map((i) => ({ g, i })));
const find = (list, key) => all(list).find((x) => x.i.key === key || (x.i.was || []).includes(key));
const must = (list, key) => { const x = find(list, key); if (!x) throw stop(404, "Không có bài này"); return x; };
const number = (g) => g.items.forEach((i, n) => { i.order = n + 1; });
const inOrder = (list) => list.groups.forEach((g) => g.items.sort((a, b) => (Number(a.order) || 0) - (Number(b.order) || 0)));
const take = (x) => { x.g.items = x.g.items.filter((i) => i !== x.i); number(x.g); };

/** Tên file chưa ai dùng: có rồi thì thêm số. */
async function freeKey(env, list, group, file) {
  const dot = file.lastIndexOf("."), base = file.slice(0, dot).slice(0, 110), ext = file.slice(dot);
  for (let n = 1; n < 100; n++) {
    const key = "audio/" + group + "/" + base + (n > 1 ? " v" + n : "") + ext;
    if (find(list, key) || (await env.BUCKET.head(key)) || (env.KHOA && (await env.KHOA.head(PRIVATE + key)))) continue;
    return key;
  }
  throw stop(409, "Tên file này đã có quá nhiều bản");
}

/** PUT kho/<nhóm>/<file>?title&ms[&enc=1][&thay=<đường dẫn cũ>]: thêm bài mới, hoặc thay file của một bài. */
async function putSong(request, env, url, group, file) {
  if (!GROUP.test(group) || !SONG.test(file)) return err(400, "Tên nhóm hoặc tên file lạ");
  const n = Number(request.headers.get("content-length"));
  if (!Number.isFinite(n) || n <= 0) return err(411, "Thiếu Content-Length");
  if (n > Q.song) return err(413, "File quá lớn");
  const { list } = await readList(env);
  const old = url.searchParams.get("thay"), cur = old ? must(list, old) : null;
  const g = cur ? cur.g : list.groups.find((x) => x.id === group);
  if (!g) return err(404, "Không có nhóm này");
  if (!cur && g.items.length >= Q.perGroup) return err(409, "Nhóm này đã đủ bài");
  const enc = cur ? !!cur.i.encrypted : url.searchParams.get("enc") === "1";
  if (enc && !env.KHOA) return err(503, "Chưa gắn kho riêng");
  let key = "audio/" + group + "/" + file;
  if (cur) key = await freeKey(env, list, group, file);
  else if (find(list, key) || (await env.BUCKET.head(key)) || (env.KHOA && (await env.KHOA.head(PRIVATE + key)))) return err(409, "Đã có file tên này, đổi tên file rồi tải lại");
  const o = await (enc ? env.KHOA : env.BUCKET).put(enc ? PRIVATE + key : key, request.body, { httpMetadata: { contentType: type(key) } });
  const duration = length(url.searchParams.get("ms"));
  let was = null;
  await edit(env, (l) => {
    if (cur) {
      const x = must(l, old);
      was = { key: x.i.key, title: x.i.title, size: x.i.size_bytes || 0, duration: x.i.duration || null, encrypted: !!x.i.encrypted, group: x.g.id };
      x.i.was = [...(x.i.was || []), x.i.key];
      Object.assign(x.i, { key, size_bytes: o.size, duration });
      return;
    }
    const to = l.groups.find((x) => x.id === group);
    if (!to) throw stop(404, "Không có nhóm này");
    const i = { order: to.items.reduce((m, x) => Math.max(m, Number(x.order) || 0), 0) + 1, title: clean(url.searchParams.get("title"), 120) || file.replace(/\.[^.]+$/, ""), key, size_bytes: o.size, duration };
    if (enc) i.encrypted = true;
    to.items.push(i);
  });
  if (was) await toTrash(env, "file", was);
  return json({ key });
}

const toTrash = (env, kind, data) => q(env, "INSERT INTO w_rac(id, kind, data, at) VALUES(?, ?, ?, ?)", randomHex(8), kind, JSON.stringify(data), now(env)).run();

/** Chuyển file giữa kho công khai và kho riêng: chép xong, đúng cỡ, sửa danh sách rồi mới bỏ file ở chỗ cũ. */
async function encrypt(env, key, on) {
  if (!env.KHOA) throw stop(503, "Chưa gắn kho riêng");
  const { list } = await readList(env), i = must(list, key).i;
  if (!!i.encrypted === on) return;
  const from = on ? env.BUCKET : env.KHOA, to = on ? env.KHOA : env.BUCKET, a = on ? i.key : PRIVATE + i.key, b = on ? PRIVATE + i.key : i.key;
  const o = await from.get(a);
  if (!o) throw stop(404, "Không thấy file của bài này");
  const n = await to.put(b, o.body, { httpMetadata: { contentType: type(i.key) } });
  if (!n || n.size !== o.size) throw stop(500, "Chép file chưa đủ, thử lại");
  await edit(env, (l) => { const x = must(l, key).i; if (on) x.encrypted = true; else delete x.encrypted; });
  await from.delete(a);
}

async function patchSongs(request, env) {
  const o = await body(request, 64 * 1024), keys = Array.isArray(o.keys) ? o.keys.slice(0, Q.perGroup) : [];
  if (!keys.length) return err(400, "Chưa chọn bài");
  if (typeof o.encrypted === "boolean") {
    if (keys.length > 1) return err(400, "Mỗi lần một bài");
    await encrypt(env, keys[0], o.encrypted);
    return json({ ok: true });
  }
  const title = o.title === undefined ? null : clean(o.title, 120);
  if (o.title !== undefined && !title) return err(400, "Thiếu tên bài");
  await edit(env, (l) => {
    inOrder(l);
    const to = o.group === undefined ? null : l.groups.find((g) => g.id === o.group);
    if (o.group !== undefined && !to) throw stop(404, "Không có nhóm này");
    for (const k of keys) {
      const x = must(l, k);
      if (title) x.i.title = title;
      if (to && to !== x.g) { take(x); to.items.push(x.i); number(to); }
    }
  });
  return json({ ok: true });
}

/** Xếp lại các bài của một nhóm, hoặc các nhóm. Mã thiếu thì giữ nguyên thứ tự cũ ở cuối. */
async function sortKeys(request, env) {
  const o = await body(request, 128 * 1024);
  if (!Array.isArray(o.ids)) return err(400, "Thiếu thứ tự");
  const at = new Map(o.ids.map((x, n) => [x, n])), rank = (x, n) => (at.has(x) ? at.get(x) : 1e6 + n);
  const sorted = (l, id) => l.map((x, n) => [rank(id(x), n), x]).sort((a, b) => a[0] - b[0]).map((x) => x[1]);
  await edit(env, (l) => {
    inOrder(l);
    if (o.group === undefined) { l.groups = sorted(l.groups, (g) => g.id); return; }
    const g = l.groups.find((x) => x.id === o.group);
    if (!g) throw stop(404, "Không có nhóm này");
    g.items = sorted(g.items, (i) => i.key);
    number(g);
  });
  return json({ ok: true });
}

const slug = (name) => name.replace(/[đĐ]/g, "d").normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLowerCase().replace(/[^a-z0-9]+/g, "-").replace(/^-+|-+$/g, "").slice(0, 30);

async function groups(request, env, id) {
  const m = request.method;
  if (m === "DELETE" && id) {
    await edit(env, (l) => {
      const g = l.groups.find((x) => x.id === id);
      if (!g) throw stop(404, "Không có nhóm này");
      if (g.items.length) throw stop(409, "Nhóm còn bài, chuyển hoặc bỏ bài trước");
      l.groups = l.groups.filter((x) => x !== g);
    });
    return json({ removed: id });
  }
  const name = clean((await body(request, 1024)).name, 60);
  if (!name) return err(400, "Thiếu tên nhóm");
  if (m === "POST" && !id) {
    return json(await edit(env, (l) => {
      if (l.groups.length >= Q.groups) throw stop(409, "Quá nhiều nhóm");
      if (l.groups.some((g) => (g.name || "").toLowerCase() === name.toLowerCase())) throw stop(409, "Đã có nhóm tên này");
      const base = slug(name) || "nhom";
      let gid = base;
      // Chuông và Tự thêm là tên nhóm app giữ riêng.
      for (let n = 2; ["bells", "own", "test"].includes(gid) || l.groups.some((g) => g.id === gid); n++) gid = base + "-" + n;
      l.groups.push({ id: gid, name, items: [] });
      return { id: gid };
    }));
  }
  if (m === "PATCH" && id) {
    await edit(env, (l) => { const g = l.groups.find((x) => x.id === id); if (!g) throw stop(404, "Không có nhóm này"); g.name = name; });
    return json({ id, name });
  }
  return err(404, "Không có");
}

async function trashSongs(request, env) {
  const o = await body(request, 64 * 1024), keys = Array.isArray(o.keys) ? o.keys.slice(0, Q.perGroup) : [];
  if (!keys.length) return err(400, "Chưa chọn bài");
  const gone = await edit(env, (l) => { inOrder(l); return keys.map((k) => { const x = must(l, k); take(x); return { ...x.i, group: x.g.id }; }); });
  for (const i of gone) await toTrash(env, "bai", i);
  return json({ removed: gone.length });
}

/** Lấy lại từ Thùng rác: bài về nhóm cũ (nhóm mất rồi thì nhóm đầu); bản file cũ thì đổi chỗ với file đang dùng. */
async function restore(request, env) {
  const id = clean((await body(request, 1024)).id, 40);
  const r = await q(env, "SELECT * FROM w_rac WHERE id = ?", id || "").first();
  const d = r ? parse(r.data, null) : null;
  if (!d) return err(404, "Không có trong Thùng rác");
  if (r.kind === "mau") {
    const n = await q(env, "SELECT 1 AS x FROM w_mau WHERE id = ?", d.id).first();
    if (n) return err(409, "Đã có lịch này");
    await env.DB.batch([q(env, "INSERT INTO w_mau(id, name, sort, data, pub, ver, at) VALUES(?, ?, ?, ?, NULL, ?, ?)", d.id, d.name, d.sort, d.data, d.ver, now(env)), q(env, "DELETE FROM w_rac WHERE id = ?", id)]);
    return json({ id: d.id });
  }
  let swap = null;
  await edit(env, (l) => {
    inOrder(l);
    if (r.kind === "file") {
      const x = must(l, d.key).i;
      if (!!x.encrypted !== !!d.encrypted) throw stop(409, "Bài đã đổi cách tải, để giống lúc trước rồi lấy lại");
      swap = { key: x.key, title: x.title, size: x.size_bytes || 0, duration: x.duration || null, encrypted: !!x.encrypted, group: d.group };
      x.was = [...(x.was || []).filter((k) => k !== d.key), x.key];
      Object.assign(x, { key: d.key, size_bytes: d.size, duration: d.duration });
      return;
    }
    const { group, ...i } = d, g = l.groups.find((x) => x.id === group) || l.groups[0];
    if (!g) throw stop(409, "Tạo một nhóm trước rồi lấy lại");
    if (find(l, i.key)) throw stop(409, "Bài này đang có trong kho");
    g.items.splice(Math.max(0, (Number(i.order) || g.items.length + 1) - 1), 0, i);
    number(g);
  });
  await q(env, "DELETE FROM w_rac WHERE id = ?", id).run();
  if (swap) await toTrash(env, "file", swap);
  return json({ ok: true });
}

// ───────── Bài đang dùng ở đâu ─────────

async function unpack(data) {
  const bytes = Uint8Array.from(atob(data), (c) => c.charCodeAt(0));
  return JSON.parse(await new Response(new Blob([bytes]).stream().pipeThrough(new DecompressionStream("gzip"))).text());
}

/** Đường dẫn các bài mà chuông của mỗi máy còn gọi tới, đọc từ gói lịch máy gửi lên. */
async function usedByDevices(env) {
  const out = [];
  for (const s of await rows(env, "SELECT s.bell AS id, s.data AS data, d.name AS name FROM snapshot s JOIN device d ON d.id = s.bell WHERE d.enabled = 1 AND d.id NOT IN (SELECT bell FROM gone WHERE remote = '')")) {
    if (EMULATOR.test(s.name || "")) continue;
    let o;
    try { o = await unpack(s.data); } catch (_) { out.push({ id: s.id, name: s.name || "", keys: [], hong: true }); continue; }
    const key = new Map((o.ringtone || []).filter((r) => r.remoteKey).map((r) => [r.id, r.remoteKey])), keys = new Set();
    for (const b of o.bell || []) {
      const ext = b.parts ? parse(b.parts, null) : null;
      const ids = ext && Array.isArray(ext.parts) && ext.parts.length ? ext.parts.flatMap((p) => (p.items || []).flat()) : [b.ringtoneId];
      for (const i of ids) if (key.has(i)) keys.add(key.get(i));
    }
    out.push({ id: s.id, name: s.name || "", keys: [...keys] });
  }
  return out;
}

async function overview(env) {
  const { list } = await readList(env);
  inOrder(list);
  const bin = (await rows(env, "SELECT * FROM w_rac ORDER BY at DESC")).map((r) => {
    const d = parse(r.data, {});
    return { id: r.id, kind: r.kind, at: r.at, title: d.title || d.name || "", group: d.group || "", size: d.size_bytes || d.size || 0, duration: d.duration || null, key: d.key || "" };
  });
  return json({ groups: list.groups, rac: bin, may: await usedByDevices(env), goneDays: Q.goneDays });
}

/** Phát một file trong R2, có tua (Range). */
export async function stream(bucket, key, request, name) {
  const h = await bucket.head(key);
  if (!h) return err(404, "Không có file này");
  const m = /^bytes=(\d+)-(\d*)$/.exec(request.headers.get("range") || "");
  const from = m ? Number(m[1]) : 0, to = m && m[2] ? Math.min(Number(m[2]), h.size - 1) : h.size - 1;
  const part = !!m && from < h.size && to >= from;
  const o = await bucket.get(key, part ? { range: { offset: from, length: to - from + 1 } } : {});
  if (!o) return err(404, "Không có file này");
  const head = { "content-type": type(name || key), "content-length": String(part ? to - from + 1 : h.size), "accept-ranges": "bytes", "cache-control": "no-store", "x-content-type-options": "nosniff" };
  if (part) head["content-range"] = "bytes " + from + "-" + to + "/" + h.size;
  return new Response(o.body, { status: part ? 206 : 200, headers: head });
}

async function listen(request, env, url) {
  const key = url.searchParams.get("key") || "";
  if (!KEY.test(key)) return err(400, "Đường dẫn lạ");
  const { list } = await readList(env), x = find(list, key);
  const old = x ? null : (await rows(env, "SELECT data FROM w_rac WHERE kind <> 'mau'")).map((r) => parse(r.data, {})).find((d) => d.key === key);
  if (!x && !old) return err(404, "Không có bài này");
  const real = x ? x.i.key : key, enc = x ? x.i.encrypted : old.encrypted;
  if (enc && !env.KHOA) return err(503, "Chưa gắn kho riêng");
  return await stream(enc ? env.KHOA : env.BUCKET, enc ? PRIVATE + real : real, request, real);
}

// ───────── Lịch mẫu ─────────

const bell = (n) => ({ items: [["raw:bell_" + n]], when: "seq" });

/** Đổi mã nhạc của file mẫu cũ (bản 7) sang các phần. Trả [giờ, các phần]. */
function fromOld(o, time, code) {
  const l = o.danhSachDoiTheoNgay || {}, one = (k) => (l[k] || []).map((x) => [x]);
  if (code === "3+DOHA") return [time, [bell(3), { items: one("DOHA_K10"), byDay: true, when: "at", at: "06:34" }]];
  if (code === "CHANTING_SANG_END") return ["05:30", [{ items: [[OPENING]], when: "seq" }, { items: one("CHANTING_SANG"), rotate: true, when: "end", at: "06:35" }]];
  if (l[code]) return [time, [{ items: one(code), rotate: true, when: "seq" }]];
  return [time, [bell(/^[1369]$/.test(code) ? code : 3)]];
}

export function convertOld(o) {
  return (o.chuongTrinh || []).map((c) => {
    let n = 0;
    const meta = { ...(c.meta || {}), presetId: c.id };
    return {
      id: c.id, name: c.ten,
      data: {
        course: !!c.dungChoKhoaThien, startIndex: c.startIndex || 0, seek: !!c.hienThanhThoiGian, dayGroups: c.dayGroups || "", meta,
        days: (c.ngay || []).map((d) => ({
          name: d.ten || "", label: d.nhan || "",
          bells: (d.chuong || []).map((b) => { const [t, p] = fromOld(o, b[0], String(b[2])); return { id: "b" + ++n, t, n: b[1], on: true, p }; }),
        })),
      },
    };
  });
}

/** Lọc và kiểm một lịch mẫu web gửi lên; sai thì báo rõ chỗ sai. */
export function cleanTemplate(v, known) {
  if (!v || !Array.isArray(v.days) || !v.days.length || v.days.length > Q.days) throw stop(400, "Lịch cần từ 1 đến " + Q.days + " ngày");
  const startIndex = Number.isInteger(v.startIndex) ? Math.min(Math.max(v.startIndex, 0), v.days.length - 1) : 0;
  const days = v.days.map((d, n) => {
    const name = clean(d && d.name, 40) || "", at = name || "ngày thứ " + (n + 1);
    if (!d || !Array.isArray(d.bells) || d.bells.length > Q.bells) throw stop(400, "Chuông của " + at + " hỏng");
    const bells = d.bells.map((b) => {
      const t = b && b.t, who = " (" + at + ", " + t + ")";
      if (!TIME.test(t || "")) throw stop(400, "Giờ chưa đúng" + who);
      const title = clean(b.n, 60);
      if (!title) throw stop(400, "Chuông chưa có tên" + who);
      if (!Array.isArray(b.p) || !b.p.length || b.p.length > Q.parts) throw stop(400, "Âm thanh hỏng" + who);
      const p = b.p.map((x, i) => {
        const items = x && Array.isArray(x.items) ? x.items : [];
        if (!items.length || items.length > Q.perGroup || items.some((l) => !Array.isArray(l) || !l.length || l.length > 20)) throw stop(400, "Có phần chưa chọn bài" + who);
        for (const r of items.flat()) if (typeof r !== "string" || !(BELL.test(r) || r === OPENING || (KEY.test(r) && known(r)))) throw stop(400, "Có bài không còn trong kho" + who);
        const when = ["seq", "at", "end"].includes(x.when) && !(i === 0 && x.when === "at") ? x.when : "seq";
        const out = { items, when };
        if (x.rotate) out.rotate = true;
        else if (x.byDay) out.byDay = true;
        if (when === "at" || (when === "end" && i > 0)) { if (!TIME.test(x.at || "")) throw stop(400, "Phần " + (i + 1) + " chưa có giờ" + who); out.at = x.at; }
        return out;
      });
      return { id: typeof b.id === "string" && /^[a-z0-9]{1,16}$/.test(b.id) ? b.id : randomHex(4), t, n: title, on: b.on !== false, p };
    });
    bells.sort((a, b) => (a.t < b.t ? -1 : a.t > b.t ? 1 : 0));
    return { name, label: clean(d.label, 60) || "", bells };
  });
  const meta = v.meta && typeof v.meta === "object" && !Array.isArray(v.meta) ? v.meta : {};
  return { course: !!v.course, startIndex, seek: !!v.seek, dayGroups: /^[\d,+ ]{0,200}$/.test(v.dayGroups || "") ? v.dayGroups || "" : "", meta, days };
}

/** Lần đầu: lấy 8 lịch đang nằm sẵn trong app làm bản đã phát hành số 7. */
async function seed(env) {
  if (await q(env, "SELECT 1 AS x FROM w_mau LIMIT 1").first()) return;
  if (await q(env, "SELECT 1 AS x FROM w_rac WHERE kind = 'mau' LIMIT 1").first()) return;
  const o = await env.BUCKET.get(OLD);
  if (!o) return;
  const old = JSON.parse(await new Response(o.body).text()), t = now(env);
  await env.DB.batch(convertOld(old).map((m, n) => {
    const d = JSON.stringify(m.data);
    return q(env, "INSERT OR IGNORE INTO w_mau(id, name, sort, data, pub, ver, at) VALUES(?, ?, ?, ?, ?, ?, ?)", m.id, m.name, n + 1, d, JSON.stringify({ name: m.name, ...m.data }), old.phienBan || 7, t);
  }));
}

const view = (r) => {
  const pub = r.pub ? parse(r.pub, null) : null;
  return { id: r.id, name: r.name, ver: r.ver, at: r.at, data: parse(r.data, null), pub };
};

/** Ghi lại file app đọc từ các bản đã phát hành. */
async function publishFile(env) {
  const l = await rows(env, "SELECT * FROM w_mau WHERE pub IS NOT NULL ORDER BY sort, id");
  const out = { v: 2, at: now(env), templates: l.map((r) => ({ id: r.id, ver: r.ver, ...parse(r.pub, {}) })) };
  await env.BUCKET.put(MAU, JSON.stringify(out), { httpMetadata: { contentType: "application/json", cacheControl: "no-cache" } });
}

async function templates(request, env, id, act) {
  const m = request.method, t = now(env);
  await seed(env);
  if (m === "GET" && !id) return json({ items: (await rows(env, "SELECT * FROM w_mau ORDER BY sort, id")).map(view) });
  // Bản nháp được giữ bài đã bỏ vào Thùng rác; lúc phát hành thì mọi bài phải còn trong kho.
  const known = async (draft) => { if (draft) return () => true; const { list } = await readList(env); return (k) => !!find(list, k); };
  const one = async (x) => view(await q(env, "SELECT * FROM w_mau WHERE id = ?", x).first());
  if (m === "POST" && !id) {
    const o = await body(request, Q.data), name = clean(o.name, 60);
    if (!name) return err(400, "Thiếu tên lịch");
    const n = await q(env, "SELECT COUNT(*) AS n, COALESCE(MAX(sort), 0) + 1 AS s FROM w_mau").first();
    if (Number(n.n) >= Q.templates) return err(409, "Quá nhiều lịch mẫu");
    const d = cleanTemplate(o.data, await known(true)), nid = "m" + randomHex(5);
    d.meta = { ...d.meta, presetId: nid };
    await q(env, "INSERT INTO w_mau(id, name, sort, data, pub, ver, at) VALUES(?, ?, ?, ?, NULL, 0, ?)", nid, name, n.s, JSON.stringify(d), t).run();
    return json(await one(nid));
  }
  const cur = MID.test(id || "") ? await q(env, "SELECT * FROM w_mau WHERE id = ?", id).first() : null;
  if (!cur) return err(404, "Không có lịch này");
  if (m === "PUT" && !act) {
    const o = await body(request, Q.data);
    if (o.at !== undefined && o.at !== cur.at) return err(409, "Lịch vừa được sửa ở nơi khác. Tải lại trang rồi sửa tiếp.");
    const name = clean(o.name, 60) || cur.name, d = cleanTemplate(o.data, await known(true));
    d.meta = { ...d.meta, presetId: id };
    await q(env, "UPDATE w_mau SET name = ?, data = ?, at = ? WHERE id = ?", name, JSON.stringify(d), Math.max(t, cur.at + 1), id).run();
    return json(await one(id));
  }
  if (m === "POST" && act === "phat-hanh") {
    const d = cleanTemplate(parse(cur.data, null), await known());
    const pub = JSON.stringify({ name: cur.name, ...d }), ver = Math.max(7, cur.ver) + 1;
    const l = [q(env, "UPDATE w_mau SET pub = ?, ver = ?, at = ? WHERE id = ?", pub, ver, Math.max(t, cur.at + 1), id)];
    if (cur.pub) l.push(q(env, "INSERT OR REPLACE INTO w_mau_cu(id, ver, data, at) VALUES(?, ?, ?, ?)", id, cur.ver, cur.pub, t));
    await env.DB.batch(l);
    await publishFile(env);
    return json(await one(id));
  }
  if (m === "POST" && act === "thu-hoi") {
    if (cur.pub) await env.DB.batch([q(env, "INSERT OR REPLACE INTO w_mau_cu(id, ver, data, at) VALUES(?, ?, ?, ?)", id, cur.ver, cur.pub, t), q(env, "UPDATE w_mau SET pub = NULL, at = ? WHERE id = ?", Math.max(t, cur.at + 1), id)]);
    await publishFile(env);
    return json(await one(id));
  }
  if (m === "DELETE" && !act) {
    if (cur.pub) return err(409, "Thu hồi về nháp trước rồi mới xóa");
    const rid = randomHex(8);
    await env.DB.batch([
      q(env, "INSERT INTO w_rac(id, kind, data, at) VALUES(?, 'mau', ?, ?)", rid, JSON.stringify({ id, name: cur.name, sort: cur.sort, data: cur.data, ver: cur.ver }), t),
      q(env, "DELETE FROM w_mau WHERE id = ?", id),
    ]);
    return json({ removed: id, rac: rid });
  }
  return err(404, "Không có");
}

// ───────── Đường gọi ─────────

/** Phần của web quản trị (đã đăng nhập): p là phần sau "api". */
export async function khoWeb(request, env, url, p) {
  await init(env.DB);
  const m = request.method, [a, b, c] = p;
  if (a === "nghe" && m === "GET" && p.length === 1) return await listen(request, env, url);
  if (a === "mau" && p.length <= 3) return await templates(request, env, b, c);
  if (a !== "kho") return err(404, "Không có");
  if (m === "GET" && p.length === 1) return await overview(env);
  if (m === "PUT" && p.length === 3) return await putSong(request, env, url, b, c);
  if (b === "bai" && m === "PATCH" && p.length === 2) return await patchSongs(request, env);
  if (b === "thu-tu" && m === "POST" && p.length === 2) return await sortKeys(request, env);
  if (b === "nhom" && p.length <= 3) return await groups(request, env, c);
  if (b === "rac" && m === "POST" && p.length === 2) return await trashSongs(request, env);
  if (b === "lai" && m === "POST" && p.length === 2) return await restore(request, env);
  return err(404, "Không có");
}

/** App tải một bài mã hóa: GET /v1/kho/<đường dẫn bài>. Cần app đã báo mã (Khoa) hoặc máy đã đăng ký (Device). */
export async function khoApp(request, env, p) {
  if (request.method !== "GET" || !env.DB || !env.KHOA) return err(404, "Không có");
  await init(env.DB);
  const m = /^Khoa ([0-9a-f]{64})$/.exec((request.headers.get("authorization") || "").trim());
  let ok = false;
  if (m) { try { ok = !!(await q(env, "SELECT 1 AS x FROM k_app WHERE id = ?", await sha256Hex(m[1])).first()); } catch (_) {} } else ok = !!(await auth(request, env));
  if (!ok) return err(401, "Thiếu khóa");
  const key = p.join("/");
  if (!KEY.test(key)) return err(404, "Không có");
  // Bài đã đổi file hay đã bỏ vào Thùng rác vẫn tải được chừng nào file còn, để máy đang có lịch không thiếu bài.
  return await stream(env.KHOA, PRIVATE + key, request, key);
}

/** Cron: quá 30 ngày thì xóa hẳn, trừ file mà app cũ hoặc lịch của một máy còn gọi tới. */
export async function khoTick(env) {
  if (!env.DB) return { wiped: 0 };
  await init(env.DB);
  const l = await rows(env, "SELECT * FROM w_rac WHERE at < ? ORDER BY at LIMIT 200", now(env) - Q.goneDays * DAY);
  if (!l.length) return { wiped: 0 };
  const songs = l.filter((r) => r.kind !== "mau");
  const keep = new Set();
  if (songs.length) {
    const o = await env.BUCKET.get(OLD), old = o ? JSON.parse(await new Response(o.body).text()) : {};
    Object.keys(old.khoAmThanh || {}).forEach((k) => keep.add(k));
    Object.values(old.khoAmThanh || {}).forEach((x) => keep.add(x.key));
    for (const d of await usedByDevices(env)) { if (d.hong) return { wiped: 0 }; d.keys.forEach((k) => keep.add(k)); }
    for (const x of all((await readList(env)).list)) keep.add(x.i.key);
    for (const r of await rows(env, "SELECT pub FROM w_mau WHERE pub IS NOT NULL")) for (const d of (parse(r.pub, {}).days || [])) for (const b of d.bells) for (const x of b.p) x.items.flat().forEach((k) => keep.add(k));
  }
  let wiped = 0;
  for (const r of l) {
    const d = parse(r.data, {});
    if (r.kind !== "mau") {
      if (!KEY.test(d.key || "") || keep.has(d.key)) continue;
      if (d.encrypted && !env.KHOA) continue;
      await (d.encrypted ? env.KHOA : env.BUCKET).delete(d.encrypted ? PRIVATE + d.key : d.key);
    }
    await q(env, "DELETE FROM w_rac WHERE id = ?", r.id).run();
    wiped++;
  }
  return { wiped };
}
