/**
 * Hướng dẫn khóa thiền (bản 1.6, ban-giao/KE-HOACH-v1.6.md mục 4.4). Mọi đường dưới /v1/khoa/. Phần giữ kín: người không
 * có quyền chỉ nhận state "none", không biết có khóa nào.
 *
 * App (App chuông hay Bell Remote) gửi "Authorization: Khoa <H>", H = SHA-256(ANDROID_ID + mã gói), 64 ký tự hex. H là khóa
 * riêng của lần cài đó trên máy đó, cài lại app vẫn ra H cũ nên không mất quyền; Worker chỉ giữ SHA-256 của H.
 * Bản 1.6b: Bell Remote gửi kèm "X-Device: <mã máy>.<khóa>" của điều khiển từ xa; đúng là máy đang giữ quyền chủ thì dùng được mọi
 * khóa đã có bài, không cần cấp. Một khóa có nhiều thời khóa biểu: cái đầu tiên (mã "0") vẫn là k_khoa.lich và k_lich nên app 1.6a
 * chạy như cũ; các cái thêm vào ở k_tkb, lịch riêng của từng app theo từng cái (và cái người dùng tự thêm) ở k_rieng.
 * App chủ (máy đang giữ quyền chủ của remote.js) dùng các đường /v1/khoa/chu/... bằng khóa Device như điều khiển từ xa.
 * Bản 1.6c: xóa app là xóa tạm (bảng k_xoa giữ các khóa đã cấp và trạng thái kích hoạt), lấy lại được trong 30 ngày rồi cron xóa hẳn.
 * App chuông chưa có mật khẩu vào thì tự đặt được (PUT vao); mật khẩu máy chủ đặt luôn thay mật khẩu tự đặt.
 */

import { EMULATOR, auth, body, clean, dropSql, err, fcmSend, hideSql, init as initRemote, json, masterId, now, randomHex, sameText, sha256Hex, wake } from "./remote.js";
import { stream } from "./kho.js";

export const K = {
  newPerHour: 200, // app lạ báo mã lần đầu, cả hệ thống
  fails: 5, // sai mã kích hoạt
  blockMin: 15,
  data: 128 * 1024,
  file: 95 * 1024 * 1024,
  goneDays: 30, // app đã xóa giữ bao lâu để lấy lại
  oldOpenMin: 10, // app cũ không nói vừa mở hay hỏi ngầm: xóa quá chừng này mới coi là mở app
  page: 500, // số máy một lần tải
  tkb: 20, // số thời khóa biểu của một khóa, và số cái một app tự thêm cho một khóa
};

const HOUR = 3600 * 1000;
const CODE_CHARS = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
const SUM = /^[0-9a-f]{64}$/;
const KID = /^[a-z0-9][a-z0-9-]{0,39}$/;
const BID = /^[0-9a-f]{16}$/;
const TID = /^t[0-9a-f]{8}$/; // thời khóa biểu máy chủ thêm
const RID = /^r[0-9a-f]{8}$/; // thời khóa biểu người dùng tự thêm
const FIRST = "0";
const FILE = /^[A-Za-z0-9][A-Za-z0-9 _().-]{0,119}\.(mp3|m4a|aac|ogg|opus|wav|flac)$/;

const SCHEMA = [
  "CREATE TABLE IF NOT EXISTS k_app(id TEXT PRIMARY KEY, code TEXT NOT NULL, kind TEXT NOT NULL, model TEXT, name TEXT, app TEXT, token TEXT, active INTEGER NOT NULL DEFAULT 0, seen INTEGER, created INTEGER NOT NULL)",
  "CREATE INDEX IF NOT EXISTS k_app_code ON k_app(code)",
  "CREATE TABLE IF NOT EXISTS k_quyen(app TEXT NOT NULL, khoa TEXT NOT NULL, at INTEGER NOT NULL, PRIMARY KEY(app, khoa))",
  "CREATE TABLE IF NOT EXISTS k_ma(app TEXT PRIMARY KEY, hash TEXT NOT NULL, used INTEGER, fails INTEGER NOT NULL DEFAULT 0, until INTEGER, at INTEGER NOT NULL)",
  "CREATE TABLE IF NOT EXISTS k_vao(app TEXT PRIMARY KEY, data TEXT NOT NULL, at INTEGER NOT NULL)",
  "CREATE TABLE IF NOT EXISTS k_khoa(id TEXT PRIMARY KEY, name TEXT NOT NULL, days INTEGER NOT NULL, lich TEXT NOT NULL, sort INTEGER NOT NULL DEFAULT 0, ver INTEGER NOT NULL DEFAULT 1, at INTEGER NOT NULL)",
  "CREATE TABLE IF NOT EXISTS k_bai(id TEXT PRIMARY KEY, khoa TEXT NOT NULL, file TEXT NOT NULL, title TEXT NOT NULL, ms INTEGER NOT NULL DEFAULT 0, size INTEGER NOT NULL DEFAULT 0, ver INTEGER NOT NULL DEFAULT 1, at INTEGER NOT NULL)",
  "CREATE UNIQUE INDEX IF NOT EXISTS k_bai_file ON k_bai(khoa, file)",
  "CREATE TABLE IF NOT EXISTS k_lich(app TEXT NOT NULL, khoa TEXT NOT NULL, data TEXT NOT NULL, at INTEGER NOT NULL, PRIMARY KEY(app, khoa))",
  "CREATE TABLE IF NOT EXISTS k_tkb(khoa TEXT NOT NULL, id TEXT NOT NULL, name TEXT NOT NULL, lich TEXT, sort INTEGER NOT NULL DEFAULT 0, ver INTEGER NOT NULL DEFAULT 1, at INTEGER NOT NULL, PRIMARY KEY(khoa, id))",
  "CREATE TABLE IF NOT EXISTS k_rieng(app TEXT NOT NULL, khoa TEXT NOT NULL, id TEXT NOT NULL, name TEXT NOT NULL DEFAULT '', data TEXT NOT NULL, at INTEGER NOT NULL, PRIMARY KEY(app, khoa, id))",
  "CREATE TABLE IF NOT EXISTS k_xoa(app TEXT PRIMARY KEY, at INTEGER NOT NULL, active INTEGER NOT NULL DEFAULT 0, khoa TEXT NOT NULL)",
  // Bản 1.6d: app này là máy nào ở phần điều khiển từ xa; app đã xóa mà mở lại thì hiện lại như máy mới (quyền cũ còn ở k_xoa để lấy lại).
  "CREATE TABLE IF NOT EXISTS k_noi(app TEXT PRIMARY KEY, device TEXT NOT NULL, at INTEGER NOT NULL)",
  "CREATE INDEX IF NOT EXISTS k_noi_device ON k_noi(device)",
  // Bản 2.0: khóa có tên ở đây là bản nháp, chưa app nào thấy. Khóa có từ trước là đang mở.
  "CREATE TABLE IF NOT EXISTS k_nhap(khoa TEXT PRIMARY KEY, at INTEGER NOT NULL)",
  "CREATE TABLE IF NOT EXISTS k_lai(app TEXT PRIMARY KEY, at INTEGER NOT NULL)",
  // Bản 1.6d bỏ mã kích hoạt 6 số: app đã được cấp mà còn chờ mã thì dùng được luôn.
  "UPDATE k_app SET active = 1 WHERE active = 0 AND id IN (SELECT app FROM k_quyen)",
];

const ready = new WeakSet();
async function init(db) {
  if (ready.has(db)) return;
  await db.batch(SCHEMA.map((s) => db.prepare(s)));
  ready.add(db);
}

/** Mã 4 ký tự ở cuối dòng Phiên bản: app tự tính y hệt từ H nên hiện được cả khi chưa có mạng. */
export function shortCode(h) {
  let s = "";
  for (let i = 0; i < 4; i++) s += CODE_CHARS[parseInt(h.slice(i * 4, i * 4 + 4), 16) % CODE_CHARS.length];
  return s;
}

const parse = (s, other) => {
  try {
    return JSON.parse(s);
  } catch (_) {
    return other;
  }
};
const rows = async (env, sql, ...a) => (await env.DB.prepare(sql).bind(...a).all()).results || [];
const run = (env, sql, ...a) => env.DB.prepare(sql).bind(...a).run();
const first = (env, sql, ...a) => env.DB.prepare(sql).bind(...a).first();

/** Lịch: mỗi ngày một danh sách bài {t: "09:00", b: mã bài}. Trả bản đã lọc, hoặc null nếu sai dạng. */
export function cleanLich(v, days) {
  if (!Array.isArray(v) || v.length > 60) return null;
  const out = [];
  for (const d of v) {
    if (!Array.isArray(d) || d.length > 60) return null;
    const l = [];
    for (const x of d) {
      if (!x || typeof x.t !== "string" || !/^([01]\d|2[0-3]):[0-5]\d$/.test(x.t) || typeof x.b !== "string" || !BID.test(x.b)) return null;
      l.push({ t: x.t, b: x.b });
    }
    l.sort((a, b) => (a.t < b.t ? -1 : a.t > b.t ? 1 : 0));
    out.push(l);
  }
  while (out.length < days) out.push([]);
  return out.slice(0, days);
}

async function baiOf(env, khoa) {
  return (await rows(env, "SELECT id, file, title, ms, size, ver FROM k_bai WHERE khoa = ? ORDER BY file", khoa));
}

/** Một khóa như app thấy. ten: tên thời khóa biểu đầu tiên (trống: app tự đặt theo giờ); tkb: các thời khóa biểu thêm vào. */
async function khoaView(env, k) {
  const l = await rows(env, "SELECT * FROM k_tkb WHERE khoa = ? ORDER BY sort, at, id", k.id);
  const z = l.find((x) => x.id === FIRST);
  return {
    id: k.id, name: k.name, days: k.days, ver: k.ver, sort: k.sort, lich: parse(k.lich, []), bai: await baiOf(env, k.id), ten: z ? z.name : "",
    tkb: l.filter((x) => x.id !== FIRST).map((x) => ({ id: x.id, name: x.name, ver: x.ver, lich: cleanLich(parse(x.lich, []), k.days) || [] })),
  };
}

/** Máy ở phần điều khiển từ xa của app đang gọi (header X-Device): xác thực khóa máy, không tin app tự báo. */
async function deviceOf(request, env) {
  const x = request.headers.get("x-device") || "";
  if (!x) return null;
  await initRemote(env.DB);
  return await auth(new Request("https://x/", { headers: { authorization: "Device " + x } }), env);
}

/** Gõ cửa app: có đổi quyền, mật khẩu vào hay lịch. App tự hỏi lại, tin không chở gì. */
async function wakeApp(env, ctx, ids) {
  const job = (async () => {
    for (const id of ids) {
      const a = await first(env, "SELECT token FROM k_app WHERE id = ?", id);
      if (!a || !a.token) continue;
      const s = await fcmSend(env, a.token, "khoa");
      if (s === 404 || s === 400) await run(env, "UPDATE k_app SET token = NULL WHERE id = ?", id);
    }
  })();
  if (ctx && ctx.waitUntil) ctx.waitUntil(job);
  else await job;
}

// ───────── App được cấp ─────────

async function stateOf(env, a, master) {
  const q = master
    ? await rows(env, "SELECT k.* FROM k_khoa k WHERE EXISTS(SELECT 1 FROM k_bai b WHERE b.khoa = k.id) AND k.id NOT IN (SELECT khoa FROM k_nhap) ORDER BY k.sort, k.at")
    : await rows(env, "SELECT k.* FROM k_quyen q JOIN k_khoa k ON k.id = q.khoa WHERE q.app = ? AND k.id NOT IN (SELECT khoa FROM k_nhap) ORDER BY k.sort, k.at", a.id);
  if (!q.length) return { state: "none" };
  if (!master && !a.active) return { state: "wait" };
  const khoa = [];
  for (const k of q) {
    const m = await first(env, "SELECT data FROM k_lich WHERE app = ? AND khoa = ?", a.id, k.id);
    const v = { ...(await khoaView(env, k)), mine: m ? parse(m.data, null) : null };
    const own = await rows(env, "SELECT * FROM k_rieng WHERE app = ? AND khoa = ? ORDER BY at, id", a.id, k.id);
    const mine = new Map(own.map((x) => [x.id, cleanLich(parse(x.data, []), k.days) || []]));
    for (const t of v.tkb) t.mine = mine.get(t.id) || null;
    v.rieng = own.filter((x) => RID.test(x.id)).map((x) => ({ id: x.id, name: x.name, lich: mine.get(x.id) }));
    khoa.push(v);
  }
  const v = a.kind === "bell" ? await first(env, "SELECT data FROM k_vao WHERE app = ?", a.id) : null;
  return { state: "on", khoa, vao: v ? parse(v.data, null) : null, ...(master ? { chu: true } : {}) };
}

async function appOf(request, env) {
  const m = /^Khoa ([0-9a-f]{64})$/.exec((request.headers.get("authorization") || "").trim());
  if (!m) return { err: err(401, "Thiếu khóa") };
  const d = await deviceOf(request, env);
  return { h: m[1], id: await sha256Hex(m[1]), device: d, master: !!d && d.kind === "remote" && (await masterId(env)) === d.id };
}

async function hello(request, env, me) {
  const o = await body(request, 2048);
  const t = now(env);
  const kind = o.kind === "bell" || o.kind === "remote" ? o.kind : null;
  if (!kind) return err(400, "Thiếu loại app");
  const model = clean(o.model, 60) || "", app = clean(o.app, 20) || "";
  const token = typeof o.token === "string" ? clean(o.token, 400) || null : null;
  const cur = await first(env, "SELECT * FROM k_app WHERE id = ?", me.id);
  if (!cur) {
    const n = await first(env, "SELECT COUNT(*) AS n FROM k_app WHERE created > ?", t - HOUR);
    if (Number(n.n) >= K.newPerHour) return err(429, "Thử lại sau");
    await run(env, "INSERT INTO k_app(id, code, kind, model, app, token, active, seen, created) VALUES(?, ?, ?, ?, ?, ?, 0, ?, ?)",
      me.id, shortCode(me.h), kind, model, app, token, t, t);
  } else {
    await run(env, "UPDATE k_app SET kind = ?, model = ?, app = ?, token = COALESCE(?, token), seen = ? WHERE id = ?", kind, model, app, token, t, me.id);
  }
  const dev = me.device && me.device.kind === kind ? me.device : null;
  if (dev) await link(env, me.id, dev, cur, model);
  await reappear(env, me.id, !cur, o.open, t);
  return json(await stateOf(env, await first(env, "SELECT * FROM k_app WHERE id = ?", me.id), me.master && kind === "remote"));
}

/** Nhớ app này là máy nào; lần đầu nối mà máy chủ mới đặt tên một bên thì bên kia theo tên đó. */
async function link(env, id, dev, cur, model) {
  const was = await first(env, "SELECT device FROM k_noi WHERE app = ?", id);
  if (was && was.device === dev.id) return;
  const p = (sql, ...a) => env.DB.prepare(sql).bind(...a);
  const l = [p("DELETE FROM k_noi WHERE device = ?", dev.id), p("INSERT OR REPLACE INTO k_noi(app, device, at) VALUES(?, ?, ?)", id, dev.id, now(env))];
  if (dev.kind === "bell" && cur && cur.name) {
    const name = oneName(cur.name, dev.name, model);
    l.push(p("UPDATE k_app SET name = ? WHERE id = ?", name, id), p("UPDATE device SET name = ? WHERE id = ?", name, dev.id));
  }
  await env.DB.batch(l);
}

/** Tên chủ đã đặt cho máy, tìm ở cả hai bên; trống là chưa đặt (tên bên điều khiển lúc đầu chính là tên điện thoại). */
const oneName = (app, dev, model) => (dev && dev !== model ? dev : app || "");

/**
 * Máy đã xóa mà mở app khi có mạng thì vào lại danh sách như máy mới: không sao, không quyền, còn tên. Hỏi ngầm (open = false) thì không.
 * Quyền cũ giữ ở k_xoa tới hết 30 ngày để chủ lấy lại.
 */
async function reappear(env, id, fresh, open, t) {
  const x = await first(env, "SELECT at FROM k_xoa WHERE app = ? AND app NOT IN (SELECT app FROM k_lai)", id);
  const opened = (at) => fresh || (typeof open === "boolean" ? open : at < t - K.oldOpenMin * 60000);
  const p = (sql, ...a) => env.DB.prepare(sql).bind(...a);
  const l = [];
  if (x && opened(x.at)) l.push(p("INSERT OR REPLACE INTO k_lai(app, at) VALUES(?, ?)", id, t));
  const dev = await bellOf(env, id);
  if (dev) {
    const g = await first(env, "SELECT at FROM gone WHERE bell = ? AND remote = ''", dev);
    if (g && opened(g.at)) l.push(p("DELETE FROM gone WHERE bell = ? AND remote = ''", dev), p("DELETE FROM sao WHERE bell = ?", dev));
  }
  if (l.length) await env.DB.batch(l);
}

/** Mã điều khiển từ xa của một app chuông: app 1.6d tự báo, app cũ hơn thì ghép theo token gõ cửa giống nhau. */
async function bellOf(env, id) {
  await initRemote(env.DB);
  const r = await first(env, "SELECT device AS id FROM k_noi WHERE app = ?1 AND device IN (SELECT id FROM device WHERE kind = 'bell') " +
    "UNION ALL SELECT d.id FROM k_app a JOIN device d ON d.token = a.token AND d.kind = 'bell' WHERE a.id = ?1 AND a.kind = 'bell' AND d.id NOT IN (SELECT device FROM k_noi) LIMIT 1", id);
  return r ? r.id : null;
}

async function activate(request, env, me) {
  const o = await body(request, 1024);
  const t = now(env);
  const a = await first(env, "SELECT * FROM k_app WHERE id = ?", me.id);
  const c = a && (await first(env, "SELECT * FROM k_ma WHERE app = ?", me.id));
  if (!a || !(await first(env, "SELECT 1 AS x FROM k_quyen WHERE app = ?", me.id))) return err(404, "Không có");
  if (a.active) return json(await stateOf(env, a));
  if (!c) return err(404, "Không có");
  if (c.until && c.until > t) return err(429, "Nhập sai nhiều lần", { minutes: Math.max(1, Math.ceil((c.until - t) / 60000)) });
  const ma = typeof o.ma === "string" ? o.ma.replace(/\D/g, "") : "";
  if (c.used || !sameText(await sha256Hex(me.id + ":" + ma), c.hash)) {
    // Đếm trong một câu lệnh để hai lần thử cùng lúc không lọt qua số lần cho phép.
    await run(env, "UPDATE k_ma SET fails = CASE WHEN fails + 1 >= ? THEN 0 ELSE fails + 1 END, until = CASE WHEN fails + 1 >= ? THEN ? ELSE NULL END WHERE app = ?",
      K.fails, K.fails, t + K.blockMin * 60000, me.id);
    const n = await first(env, "SELECT fails, until FROM k_ma WHERE app = ?", me.id);
    if (n.until) return err(429, "Nhập sai nhiều lần", { minutes: K.blockMin });
    return err(403, "Mã không đúng", { left: K.fails - Number(n.fails) });
  }
  const u = await run(env, "UPDATE k_ma SET used = ?, fails = 0, until = NULL WHERE app = ? AND used IS NULL", t, me.id);
  if (!u.meta || !u.meta.changes) return err(403, "Mã không đúng", { left: K.fails });
  await run(env, "UPDATE k_app SET active = 1 WHERE id = ?", me.id);
  return json(await stateOf(env, { ...a, active: 1 }));
}

/** App đang dùng được khóa này không (đã kích hoạt và còn quyền, hoặc là máy chủ). */
async function allowed(env, me, khoa) {
  if (me.master) return !!(await first(env, "SELECT 1 AS x FROM k_khoa WHERE id = ?", khoa));
  return !!(await first(env, "SELECT 1 AS x FROM k_app a JOIN k_quyen q ON q.app = a.id WHERE a.id = ? AND a.active = 1 AND q.khoa = ? AND q.khoa NOT IN (SELECT khoa FROM k_nhap)", me.id, khoa));
}

async function putLich(request, env, me, khoa) {
  if (!KID.test(khoa) || !(await allowed(env, me, khoa))) return err(404, "Không có");
  const k = await first(env, "SELECT days FROM k_khoa WHERE id = ?", khoa);
  const o = await body(request, K.data);
  const l = cleanLich(o.lich, k.days);
  if (!l) return err(400, "Lịch hỏng");
  await run(env, "INSERT OR REPLACE INTO k_lich(app, khoa, data, at) VALUES(?, ?, ?, ?)", me.id, khoa, JSON.stringify(l), now(env));
  return json({ lich: l });
}

/** Lịch riêng của một thời khóa biểu thêm vào, hoặc cả một thời khóa biểu người dùng tự thêm (có tên). */
async function putRieng(request, env, me, khoa, id) {
  if (!KID.test(khoa) || !(await allowed(env, me, khoa))) return err(404, "Không có");
  const own = RID.test(id);
  if (!own && !(TID.test(id) && (await first(env, "SELECT 1 AS x FROM k_tkb WHERE khoa = ? AND id = ?", khoa, id)))) return err(404, "Không có");
  const k = await first(env, "SELECT days FROM k_khoa WHERE id = ?", khoa);
  const o = await body(request, K.data);
  const l = cleanLich(o.lich, k.days), name = own ? clean(o.name, 60) : "";
  if (!l) return err(400, "Lịch hỏng");
  if (own && !name) return err(400, "Thiếu tên");
  const cur = await first(env, "SELECT at FROM k_rieng WHERE app = ? AND khoa = ? AND id = ?", me.id, khoa, id);
  if (own && !cur) {
    const n = (await rows(env, "SELECT id FROM k_rieng WHERE app = ? AND khoa = ?", me.id, khoa)).filter((x) => RID.test(x.id)).length;
    if (n >= K.tkb) return err(409, "Quá nhiều thời khóa biểu");
  }
  await run(env, "INSERT OR REPLACE INTO k_rieng(app, khoa, id, name, data, at) VALUES(?, ?, ?, ?, ?, ?)", me.id, khoa, id, name, JSON.stringify(l), cur ? cur.at : now(env));
  return json({ lich: l, name });
}

const vaoOk = (v) => !!v && typeof v.salt === "string" && typeof v.hash === "string" && Number.isInteger(v.iter) && v.iter >= 10000;

/** App chuông tự đặt mật khẩu vào (B14): chỉ khi máy chủ chưa đặt. Máy chủ đã đặt thì trả 409 kèm mật khẩu (đã băm) đang dùng. */
async function putVao(request, env, me) {
  const o = await body(request, 2048);
  if (!(await first(env, "SELECT 1 AS x FROM k_app a JOIN k_quyen q ON q.app = a.id WHERE a.id = ? AND a.active = 1 AND a.kind = 'bell'", me.id))) return err(404, "Không có");
  const v = o.vao;
  if (!vaoOk(v)) return err(400, "Mật khẩu hỏng");
  const data = JSON.stringify({ salt: v.salt, hash: v.hash, iter: v.iter, tu: 1 });
  // Một câu lệnh, để máy chủ đặt cùng lúc thì không bị ghi đè.
  await run(env, "INSERT INTO k_vao(app, data, at) VALUES(?, ?, ?) ON CONFLICT(app) DO UPDATE SET data = excluded.data, at = excluded.at WHERE json_extract(k_vao.data, '$.tu') = 1", me.id, data, now(env));
  const cur = await first(env, "SELECT data FROM k_vao WHERE app = ?", me.id);
  return cur.data === data ? json({ vao: parse(data, null) }) : err(409, "Đã có mật khẩu", { vao: parse(cur.data, null) });
}

async function getBai(request, env, me, id) {
  if (!env.KHOA) return err(503, "Chưa gắn kho");
  const b = BID.test(id) ? await first(env, "SELECT * FROM k_bai WHERE id = ?", id) : null;
  if (!b || !(await allowed(env, me, b.khoa))) return err(404, "Không có");
  const m = /^bytes=(\d+)-$/.exec(request.headers.get("range") || "");
  const from = m ? Number(m[1]) : 0;
  const o = from > 0 && from < b.size ? await env.KHOA.get(b.khoa + "/" + b.file, { range: { offset: from } }) : await env.KHOA.get(b.khoa + "/" + b.file);
  if (!o) return err(404, "Không có");
  const part = from > 0 && from < b.size;
  const h = { "content-type": "application/octet-stream", "content-length": String(part ? o.size - from : o.size), "cache-control": "no-store" };
  if (part) h["content-range"] = "bytes " + from + "-" + (o.size - 1) + "/" + o.size;
  return new Response(o.body, { status: part ? 206 : 200, headers: h });
}

// ───────── App chủ ─────────

async function newMa(env, app) {
  const n = crypto.getRandomValues(new Uint32Array(1))[0] % 1000000;
  const ma = String(n).padStart(6, "0");
  await run(env, "INSERT OR REPLACE INTO k_ma(app, hash, used, fails, until, at) VALUES(?, ?, NULL, 0, NULL, ?)", app, await sha256Hex(app + ":" + ma), now(env));
  return ma;
}

/** Một câu lấy đủ các app: đang được cấp trước, rồi mới nhất. */
const APPS = "SELECT a.*, (SELECT group_concat(q.khoa) FROM k_quyen q WHERE q.app = a.id) AS khoa, m.until AS until, v.data AS vao, " +
  "x.at AS xat, x.active AS xactive, x.khoa AS xkhoa, l.at AS lat, n.device AS device " +
  "FROM k_app a LEFT JOIN k_ma m ON m.app = a.id LEFT JOIN k_vao v ON v.app = a.id LEFT JOIN k_xoa x ON x.app = a.id LEFT JOIN k_lai l ON l.app = a.id LEFT JOIN k_noi n ON n.app = a.id " +
  "ORDER BY a.id NOT IN (SELECT app FROM k_quyen), a.created DESC, a.id";

function appView(env, a) {
  return {
    id: a.id, code: a.code, kind: a.kind, model: a.model || "", name: a.name || "", app: a.app || "", seen: a.seen || null, active: !!a.active,
    khoa: a.khoa ? a.khoa.split(",") : [], vao: !!a.vao, tu: !!(a.vao && (parse(a.vao, null) || {}).tu), blocked: !!(a.until && a.until > now(env)),
  };
}
const goneView = (a) => ({ id: a.id, code: a.code, kind: a.kind, model: a.model || "", name: a.name || "", app: a.app || "", seen: a.seen || null, at: a.xat, khoa: parse(a.xkhoa, []) });

/** Danh sách của app chủ 1.6a đến 1.6c. */
async function listApps(env) {
  const l = await rows(env, APPS + " LIMIT 1000");
  const del = (a) => a.xat != null && a.lat == null;
  return json({ items: l.filter((a) => !del(a)).map((a) => appView(env, a)), gone: l.filter(del).map(goneView).sort((p, q) => q.at - p.at), goneDays: K.goneDays });
}

// ───────── Máy đã cài app: một danh sách cho mọi màn của máy chủ (bản 1.6d) ─────────

/**
 * Gộp app (k_app, mã 4 ký tự) với máy chuông ở phần điều khiển từ xa (device). key: mã dùng để đổi tên, xóa, lấy lại; app không có
 * thì là mã device (app chuông cũ chưa báo mã). bell null: chưa nối được, cần cập nhật app. on: đang bật điều khiển từ xa.
 */
async function machines(env, d, from) {
  await initRemote(env.DB);
  const apps = await rows(env, APPS + " LIMIT ? OFFSET ?", K.page + 1, from);
  const bells = await rows(env, "SELECT d.id, d.name, d.token, d.seen, d.app, d.enabled, d.created, g.at AS gat, g.ignored AS ignored, s.at AS star, EXISTS(SELECT 1 FROM pair p WHERE p.bell = d.id AND p.remote = ?) AS mine " +
    "FROM device d LEFT JOIN gone g ON g.bell = d.id AND g.remote = '' LEFT JOIN sao s ON s.bell = d.id WHERE d.kind = 'bell' ORDER BY d.seen DESC", d.id);
  const linked = new Set((await rows(env, "SELECT device FROM k_noi")).map((x) => x.device));
  const byId = new Map(bells.map((b) => [b.id, b])), byToken = new Map();
  for (const b of bells) if (b.token && !linked.has(b.id) && !byToken.has(b.token)) byToken.set(b.token, b);
  // App nối theo token cũng tính là đã nối, kể cả khi app đó nằm ở trang khác.
  const tokens = new Set((await rows(env, "SELECT token FROM k_app WHERE kind = 'bell' AND token IS NOT NULL")).map((x) => x.token));
  const items = [], gone = [], old = now(env) - K.goneDays * 24 * HOUR;
  const put = (o, at) => (at == null ? items.push(o) : at >= old && gone.push({ ...o, at }));
  for (const a of apps.slice(0, K.page)) {
    if (a.device === d.id) continue; // chính máy chủ
    if (EMULATOR.test(a.model || "") && !a.khoa && !a.name) continue; // máy ảo của các lần thử
    const b = a.kind !== "bell" ? null : byId.get(a.device) || (a.token && byToken.get(a.token)) || null;
    const del = a.xat != null && a.lat == null;
    const o = {
      key: a.id, ...appView(env, a), name: b ? oneName(a.name, b.name, a.model) : a.name || "", since: Math.max(a.created, a.lat || 0),
      bell: b ? b.id : null, on: !!(b && b.enabled && b.gat == null), sao: !!(b && b.star), cu: a.xat != null && !a.khoa ? parse(a.xkhoa, []) : [],
    };
    // Xóa ở một bên từ bản cũ mà bên kia còn thì vẫn là máy đang có.
    if (del) { if (b && b.enabled && b.gat == null) put(o); else put({ ...o, khoa: o.cu }, a.xat); }
    else put(o);
  }
  if (from === 0) {
    for (const b of bells) {
      if (linked.has(b.id) || (b.token && tokens.has(b.token)) || !b.enabled || b.ignored) continue;
      if (EMULATOR.test(b.name || "") && !b.mine) continue;
      put({
        key: b.id, id: null, code: "", kind: "bell", model: "", name: b.name || "", app: b.app || "", seen: b.seen || null, active: false, khoa: [], vao: false, tu: false, blocked: false,
        since: b.created, bell: b.id, on: b.gat == null, sao: !!b.star, cu: [],
      }, b.gat);
    }
  }
  const n = Object.fromEntries((await rows(env, "SELECT kind, COUNT(*) AS n FROM k_app WHERE id NOT IN (SELECT app FROM k_xoa) OR id IN (SELECT app FROM k_lai) GROUP BY kind")).map((x) => [x.kind, Number(x.n)]));
  return json({
    items, gone: gone.sort((p, q) => q.at - p.at), goneDays: K.goneDays, now: now(env), total: { bell: n.bell || 0, remote: n.remote || 0 },
    next: apps.length > K.page ? from + K.page : null, coSao: !!(await first(env, "SELECT 1 AS x FROM sao WHERE bell = ''")),
  });
}

/** Đổi tên, xóa, lấy lại, xóa hẳn một máy: ghi cả hai bên trong một lần, để tên và trạng thái không lệch nhau. */
async function machine(request, env, ctx, d, key, act) {
  await initRemote(env.DB);
  const m = request.method;
  const a = SUM.test(key) ? await first(env, "SELECT * FROM k_app WHERE id = ?", key) : null;
  const bid = a ? (a.kind === "bell" ? await bellOf(env, a.id) : null) : BID.test(key) ? key : null;
  const b = bid ? await first(env, "SELECT * FROM device WHERE id = ? AND kind = 'bell'", bid) : null;
  if (!a && !b) return err(404, "Không có máy này");
  const p = (sql, ...v) => env.DB.prepare(sql).bind(...v);
  const x = a ? await first(env, "SELECT * FROM k_xoa WHERE app = ?", a.id) : null;
  const g = b ? await first(env, "SELECT * FROM gone WHERE bell = ? AND remote = ''", b.id) : null;
  if (m === "PATCH" && !act) {
    const name = clean((await body(request, 1024)).name, 60) || "";
    const l = [];
    if (a) l.push(p("UPDATE k_app SET name = ? WHERE id = ?", name, a.id));
    if (b) l.push(p("UPDATE device SET name = ? WHERE id = ?", name || (a && a.model) || "", b.id));
    await env.DB.batch(l);
    if (b) await wake(env, ctx, b.id, "name");
    return json({ name });
  }
  if (m === "DELETE" && !act) {
    const l = [];
    if (a) l.push(...hideSqlApp(env, a, (await rows(env, "SELECT khoa FROM k_quyen WHERE app = ?", a.id)).map((q) => q.khoa), x));
    if (b && !g) l.push(...hideSql(env, "", b.id));
    if (l.length) await env.DB.batch(l);
    if (a) await wakeApp(env, ctx, [a.id]);
    return json({ removed: key });
  }
  if (m === "POST" && act === "lai") {
    const l = a && x ? await restoreSql(env, a, x) : { sql: [], back: [] };
    if (b && g && !g.ignored) l.sql.push(p("DELETE FROM gone WHERE bell = ? AND remote = ''", b.id));
    if (l.sql.length) await env.DB.batch(l.sql);
    if (a && x) await wakeApp(env, ctx, [a.id]);
    return json({ khoa: l.back });
  }
  if (m === "DELETE" && act === "han") {
    if (!x && !g) return err(409, "Phải xóa khỏi danh sách trước");
    await env.DB.batch([...(a ? wipeSql(env, a.id) : []), ...(b ? dropSql(env, b.id) : [])]);
    return json({ removed: key });
  }
  return err(404, "Không có");
}

/** Xóa tạm: mất quyền ngay, giữ tên, mật khẩu vào, lịch riêng và mã kích hoạt để lấy lại nguyên như cũ. */
async function hideApp(env, ctx, a) {
  const q = (await rows(env, "SELECT khoa FROM k_quyen WHERE app = ?", a.id)).map((x) => x.khoa);
  await env.DB.batch(hideSqlApp(env, a, q, await first(env, "SELECT * FROM k_xoa WHERE app = ?", a.id)));
  await wakeApp(env, ctx, [a.id]);
  return json({ removed: a.id });
}

/** Máy đã hiện lại mà chưa được cấp gì mới thì xóa lần nữa vẫn nhớ quyền cũ (was). */
function hideSqlApp(env, a, q, was) {
  const p = (sql, ...v) => env.DB.prepare(sql).bind(...v);
  const keep = was && !q.length ? was : { active: a.active ? 1 : 0, khoa: JSON.stringify(q) };
  return [
    p("INSERT OR REPLACE INTO k_xoa(app, at, active, khoa) VALUES(?, ?, ?, ?)", a.id, now(env), keep.active, keep.khoa),
    p("DELETE FROM k_lai WHERE app = ?", a.id),
    p("DELETE FROM k_quyen WHERE app = ?", a.id),
    p("UPDATE k_app SET active = 0 WHERE id = ?", a.id),
  ];
}

async function restoreApp(env, ctx, a, x) {
  const l = await restoreSql(env, a, x);
  await env.DB.batch(l.sql);
  await wakeApp(env, ctx, [a.id]);
  return json({ khoa: l.back });
}

async function restoreSql(env, a, x) {
  const have = new Set((await rows(env, "SELECT id FROM k_khoa")).map((k) => k.id));
  const back = parse(x.khoa, []).filter((k) => have.has(k)), t = now(env);
  const p = (sql, ...v) => env.DB.prepare(sql).bind(...v);
  const sql = [p("DELETE FROM k_xoa WHERE app = ?", a.id), p("DELETE FROM k_lai WHERE app = ?", a.id), p("DELETE FROM k_quyen WHERE app = ?", a.id)]
    .concat(back.map((k) => p("INSERT INTO k_quyen(app, khoa, at) VALUES(?, ?, ?)", a.id, k, t)))
    .concat(p("UPDATE k_app SET active = ? WHERE id = ?", back.length ? 1 : 0, a.id));
  return { sql, back };
}

/** Xóa hẳn. App còn cài thì lần sau liên lạc hiện lại như máy mới, không có quyền. */
const wipeSql = (env, id) => ["k_quyen", "k_ma", "k_vao", "k_lich", "k_rieng", "k_xoa", "k_lai", "k_noi"].map((t) => env.DB.prepare("DELETE FROM " + t + " WHERE app = ?").bind(id))
  .concat(env.DB.prepare("DELETE FROM k_app WHERE id = ?").bind(id));
const wipeApp = (env, id) => env.DB.batch(wipeSql(env, id));

/** Cron: app đã xóa quá 30 ngày thì xóa hẳn. App đã hiện lại thì chỉ bỏ quyền cũ còn nhớ. */
export async function khoaTick(env) {
  if (!env.DB) return { wiped: 0 };
  await init(env.DB);
  const old = now(env) - K.goneDays * 24 * HOUR;
  await env.DB.batch(["k_vao", "k_xoa"].map((t) => env.DB.prepare("DELETE FROM " + t + " WHERE app IN (SELECT x.app FROM k_xoa x JOIN k_lai l ON l.app = x.app WHERE x.at < ?)").bind(old))
    .concat(env.DB.prepare("DELETE FROM k_lai WHERE app NOT IN (SELECT app FROM k_xoa)")));
  const l = await rows(env, "SELECT app FROM k_xoa WHERE at < ?", old);
  for (const x of l) await wipeApp(env, x.app);
  return { wiped: l.length };
}

async function setQuyen(request, env, ctx, a) {
  const o = await body(request, 4096);
  if (!Array.isArray(o.khoa) || o.khoa.some((x) => typeof x !== "string" || !KID.test(x))) return err(400, "Khóa lạ");
  const have = new Set((await rows(env, "SELECT id FROM k_khoa")).map((x) => x.id));
  const want = [...new Set(o.khoa)].filter((x) => have.has(x));
  const t = now(env);
  const list = [env.DB.prepare("DELETE FROM k_quyen WHERE app = ?").bind(a.id)];
  for (const k of want) list.push(env.DB.prepare("INSERT INTO k_quyen(app, khoa, at) VALUES(?, ?, ?)").bind(a.id, k, t));
  // Bản 1.6d: cấp là dùng được ngay, không còn mã kích hoạt. Thu hồi thì lịch riêng giữ lại, cấp lại là có như cũ.
  list.push(env.DB.prepare("UPDATE k_app SET active = ? WHERE id = ?").bind(want.length ? 1 : 0, a.id));
  list.push(env.DB.prepare("DELETE FROM k_ma WHERE app = ?").bind(a.id));
  if (want.length) for (const x of ["k_xoa", "k_lai"]) list.push(env.DB.prepare("DELETE FROM " + x + " WHERE app = ?").bind(a.id));
  await env.DB.batch(list);
  await wakeApp(env, ctx, [a.id]);
  return json({ khoa: want, ma: null });
}

async function putBai(request, env, url, khoa, file) {
  if (!env.KHOA) return err(503, "Chưa gắn kho");
  if (!FILE.test(file)) return err(400, "Tên file lạ");
  if (!(await first(env, "SELECT 1 AS x FROM k_khoa WHERE id = ?", khoa))) return err(404, "Không có khóa");
  const n = Number(request.headers.get("content-length"));
  if (!Number.isFinite(n) || n <= 0) return err(411, "Thiếu Content-Length");
  if (n > K.file) return err(413, "File quá lớn");
  const title = clean(url.searchParams.get("title"), 120) || file.replace(/\.[^.]+$/, "");
  const ms = Math.max(0, Math.round(Number(url.searchParams.get("ms")) || 0));
  const o = await env.KHOA.put(khoa + "/" + file, request.body);
  const t = now(env);
  const cur = await first(env, "SELECT id, ver FROM k_bai WHERE khoa = ? AND file = ?", khoa, file);
  const id = cur ? cur.id : randomHex(8);
  if (cur) await run(env, "UPDATE k_bai SET title = ?, ms = ?, size = ?, ver = ver + 1, at = ? WHERE id = ?", title, ms, o.size, t, id);
  else await run(env, "INSERT INTO k_bai(id, khoa, file, title, ms, size, ver, at) VALUES(?, ?, ?, ?, ?, ?, 1, ?)", id, khoa, file, title, ms, o.size, t);
  return json(await first(env, "SELECT id, file, title, ms, size, ver FROM k_bai WHERE id = ?", id));
}

/** Máy chủ thêm, sửa, xóa thời khóa biểu. Xóa cái đầu tiên thì cái kế tiếp lên thay, để app 1.6a vẫn có lịch. */
async function tkb(request, env, ctx, k, id) {
  const m = request.method, t = now(env);
  const list = (await rows(env, "SELECT * FROM k_tkb WHERE khoa = ? ORDER BY sort, at, id", k.id)).filter((x) => x.id !== FIRST);
  const done = async () => {
    await wakeApp(env, ctx, await users(env, k.id));
    return json(await khoaView(env, await first(env, "SELECT * FROM k_khoa WHERE id = ?", k.id)));
  };
  if (m === "POST" && id === undefined) {
    const o = await body(request, K.data);
    const name = clean(o.name, 60), l = cleanLich(o.lich, k.days);
    if (!name || !l) return err(400, name ? "Lịch hỏng" : "Thiếu tên");
    if (list.length + 1 >= K.tkb) return err(409, "Quá nhiều thời khóa biểu");
    const nid = "t" + randomHex(4);
    await run(env, "INSERT INTO k_tkb(khoa, id, name, lich, sort, ver, at) VALUES(?, ?, ?, ?, ?, 1, ?)", k.id, nid, name, JSON.stringify(l), (list.length ? list[list.length - 1].sort : 0) + 1, t);
    return await done();
  }
  const cur = id === FIRST ? null : list.find((x) => x.id === id);
  if (id !== FIRST && !cur) return err(404, "Không có");
  if (m === "PUT") {
    const o = await body(request, K.data);
    const name = o.name === undefined ? null : clean(o.name, 60) || "";
    const l = o.lich === undefined ? null : cleanLich(o.lich, k.days);
    if (o.lich !== undefined && !l) return err(400, "Lịch hỏng");
    if (cur) {
      await run(env, "UPDATE k_tkb SET name = ?, lich = ?, ver = ver + ?, at = ? WHERE khoa = ? AND id = ?", name || cur.name, l ? JSON.stringify(l) : cur.lich, l ? 1 : 0, cur.at, k.id, id);
    } else {
      if (name !== null) await run(env, "INSERT OR REPLACE INTO k_tkb(khoa, id, name, lich, sort, ver, at) VALUES(?, ?, ?, NULL, 0, 1, ?)", k.id, FIRST, name, t);
      if (l) await run(env, "UPDATE k_khoa SET lich = ?, ver = ver + 1, at = ? WHERE id = ?", JSON.stringify(l), t, k.id);
    }
    return await done();
  }
  if (m === "DELETE") {
    if (!list.length) return err(409, "Phải còn ít nhất một thời khóa biểu");
    const q = (sql, ...a) => env.DB.prepare(sql).bind(...a);
    if (cur) {
      await env.DB.batch([q("DELETE FROM k_tkb WHERE khoa = ? AND id = ?", k.id, id), q("DELETE FROM k_rieng WHERE khoa = ? AND id = ?", k.id, id)]);
    } else {
      const n = list[0];
      await env.DB.batch([
        q("UPDATE k_khoa SET lich = ?, ver = ver + 1, at = ? WHERE id = ?", n.lich, t, k.id),
        q("INSERT OR REPLACE INTO k_tkb(khoa, id, name, lich, sort, ver, at) VALUES(?, ?, ?, NULL, 0, 1, ?)", k.id, FIRST, n.name, t),
        q("DELETE FROM k_tkb WHERE khoa = ? AND id = ?", k.id, n.id),
        q("DELETE FROM k_lich WHERE khoa = ?", k.id),
        q("INSERT INTO k_lich(app, khoa, data, at) SELECT app, khoa, data, at FROM k_rieng WHERE khoa = ? AND id = ?", k.id, n.id),
        q("DELETE FROM k_rieng WHERE khoa = ? AND id = ?", k.id, n.id),
      ]);
    }
    return await done();
  }
  return err(404, "Không có");
}

const users = async (env, khoa) => (await rows(env, "SELECT q.app AS id FROM k_quyen q JOIN k_app a ON a.id = q.app WHERE q.khoa = ? AND a.active = 1", khoa)).map((x) => x.id);

async function chu(request, env, ctx, p) {
  await initRemote(env.DB);
  const d = await auth(request, env);
  // Không phải máy chủ thì trả như không có đường này.
  if (!d || d.kind !== "remote" || (await masterId(env)) !== d.id) return err(404, "Không có");
  const m = request.method, url = new URL(request.url);
  const [a, b, c, e] = p;
  if (a === "may") {
    if (m === "GET" && p.length === 1) return await machines(env, d, Math.max(0, Math.floor(Number(url.searchParams.get("from"))) || 0));
    if (p.length === 2 || p.length === 3) return await machine(request, env, ctx, d, b, c);
  }
  if (a === "app") {
    if (m === "GET" && p.length === 1) return await listApps(env);
    const x = SUM.test(b || "") ? await first(env, "SELECT * FROM k_app WHERE id = ?", b) : null;
    if (!x) return err(404, "Không có app này");
    const del = await first(env, "SELECT * FROM k_xoa WHERE app = ?", x.id);
    if (m === "POST" && c === "lai" && p.length === 3) return del ? await restoreApp(env, ctx, x, del) : json({ khoa: (await rows(env, "SELECT khoa FROM k_quyen WHERE app = ?", x.id)).map((k) => k.khoa) });
    if (m === "DELETE" && c === "han" && p.length === 3) {
      if (!del) return err(409, "Phải xóa khỏi danh sách trước");
      await wipeApp(env, x.id);
      return json({ removed: x.id });
    }
    if (del && !(await first(env, "SELECT 1 AS x FROM k_lai WHERE app = ?", x.id))) return err(404, "Không có app này");
    if (m === "PATCH" && p.length === 2) {
      const o = await body(request, 1024);
      const name = clean(o.name, 60) || "";
      await run(env, "UPDATE k_app SET name = ? WHERE id = ?", name, x.id);
      const bell = x.kind === "bell" ? await bellOf(env, x.id) : null;
      if (bell) await run(env, "UPDATE device SET name = ? WHERE id = ?", name || x.model || "", bell);
      return json({ name });
    }
    if (m === "DELETE" && p.length === 2) {
      return await hideApp(env, ctx, x);
    }
    if (m === "PUT" && c === "quyen" && p.length === 3) return await setQuyen(request, env, ctx, x);
    if (m === "POST" && c === "ma" && p.length === 3) {
      if (!(await first(env, "SELECT 1 AS x FROM k_quyen WHERE app = ?", x.id))) return err(409, "App chưa được cấp");
      if (x.active) return err(409, "App đã kích hoạt");
      return json({ ma: await newMa(env, x.id) });
    }
    if (m === "PUT" && c === "vao" && p.length === 3) {
      const o = await body(request, 2048);
      const v = o.vao;
      if (v === null) await run(env, "DELETE FROM k_vao WHERE app = ?", x.id);
      else {
        if (!vaoOk(v)) return err(400, "Mật khẩu hỏng");
        await run(env, "INSERT OR REPLACE INTO k_vao(app, data, at) VALUES(?, ?, ?)", x.id, JSON.stringify({ salt: v.salt, hash: v.hash, iter: v.iter }), now(env));
      }
      await wakeApp(env, ctx, [x.id]);
      return json({ vao: v !== null });
    }
  }
  if (a === "khoa") {
    if (m === "GET" && p.length === 1) {
      const out = [];
      const nhap = new Set((await rows(env, "SELECT khoa FROM k_nhap")).map((x) => x.khoa));
      for (const k of await rows(env, "SELECT * FROM k_khoa ORDER BY sort, at")) out.push({ ...(await khoaView(env, k)), nhap: nhap.has(k.id) });
      return json({ items: out });
    }
    if (m === "POST" && p.length === 1) {
      const o = await body(request, 4096);
      const name = clean(o.name, 60), days = Number.isInteger(o.days) ? Math.min(60, Math.max(1, o.days)) : 1;
      if (!name) return err(400, "Thiếu tên");
      const id = "k" + randomHex(4);
      const s = await first(env, "SELECT COALESCE(MAX(sort), 0) + 1 AS n FROM k_khoa");
      await run(env, "INSERT INTO k_khoa(id, name, days, lich, sort, ver, at) VALUES(?, ?, ?, ?, ?, 1, ?)", id, name, days, JSON.stringify(cleanLich([], days)), s.n, now(env));
      if (o.nhap === true) await run(env, "INSERT OR REPLACE INTO k_nhap(khoa, at) VALUES(?, ?)", id, now(env));
      return json(await khoaView(env, await first(env, "SELECT * FROM k_khoa WHERE id = ?", id)));
    }
    const k = KID.test(b || "") ? await first(env, "SELECT * FROM k_khoa WHERE id = ?", b) : null;
    if (!k) return err(404, "Không có khóa này");
    if (m === "PUT" && p.length === 2) {
      const o = await body(request, K.data);
      const name = clean(o.name, 60) || k.name, days = Number.isInteger(o.days) ? Math.min(60, Math.max(1, o.days)) : k.days;
      const l = cleanLich(o.lich === undefined ? parse(k.lich, []) : o.lich, days);
      if (!l) return err(400, "Lịch hỏng");
      await run(env, "UPDATE k_khoa SET name = ?, days = ?, lich = ?, ver = ver + 1, at = ? WHERE id = ?", name, days, JSON.stringify(l), now(env), k.id);
      await wakeApp(env, ctx, await users(env, k.id));
      return json(await khoaView(env, await first(env, "SELECT * FROM k_khoa WHERE id = ?", k.id)));
    }
    if (m === "DELETE" && p.length === 2) {
      const l = await baiOf(env, k.id);
      const u = await users(env, k.id);
      if (env.KHOA) for (const x of l) await env.KHOA.delete(k.id + "/" + x.file);
      await env.DB.batch(["k_bai", "k_quyen", "k_lich", "k_tkb", "k_rieng", "k_nhap"].map((t) => env.DB.prepare("DELETE FROM " + t + " WHERE khoa = ?").bind(k.id))
        .concat(env.DB.prepare("DELETE FROM k_khoa WHERE id = ?").bind(k.id)));
      await wakeApp(env, ctx, u);
      return json({ removed: k.id });
    }
    if (m === "PUT" && c === "nhap" && p.length === 3) {
      const o = await body(request, 256);
      if (o.nhap === true) await run(env, "INSERT OR REPLACE INTO k_nhap(khoa, at) VALUES(?, ?)", k.id, now(env));
      else await run(env, "DELETE FROM k_nhap WHERE khoa = ?", k.id);
      await wakeApp(env, ctx, await users(env, k.id));
      return json({ nhap: o.nhap === true });
    }
    if (c === "tkb" && p.length <= 4) return await tkb(request, env, ctx, k, e);
    if (m === "PUT" && c === "bai" && p.length === 4) return await putBai(request, env, url, k.id, decodeURIComponent(e));
  }
  if (a === "bai" && p.length === 2 && BID.test(b || "")) {
    const x = await first(env, "SELECT * FROM k_bai WHERE id = ?", b);
    if (!x) return err(404, "Không có bài này");
    if (m === "GET") return env.KHOA ? await stream(env.KHOA, x.khoa + "/" + x.file, request, x.file) : err(503, "Chưa gắn kho");
    if (m === "PATCH") {
      const o = await body(request, 1024);
      await run(env, "UPDATE k_bai SET title = ? WHERE id = ?", clean(o.title, 120) || x.title, x.id);
      return json({ id: x.id });
    }
    if (m === "DELETE") {
      if (env.KHOA) await env.KHOA.delete(x.khoa + "/" + x.file);
      await run(env, "DELETE FROM k_bai WHERE id = ?", x.id);
      return json({ removed: x.id });
    }
  }
  return err(404, "Không có");
}

/** Đường /v1/khoa/...; p là phần sau "khoa". */
export async function khoa(request, env, ctx, p) {
  if (!env.DB) return err(503, "Chưa gắn cơ sở dữ liệu");
  try {
    await init(env.DB);
    const m = request.method;
    const [a, b] = p;
    if (a === "chu") return await chu(request, env, ctx, p.slice(1));
    const me = await appOf(request, env);
    if (me.err) return me.err;
    if (a === "hello" && m === "POST" && p.length === 1) return await hello(request, env, me);
    if (a === "activate" && m === "POST" && p.length === 1) return await activate(request, env, me);
    if (a === "vao" && m === "PUT" && p.length === 1) return await putVao(request, env, me);
    if (a === "lich" && p.length === 2) {
      if (m === "PUT") return await putLich(request, env, me, b);
      if (m === "DELETE") {
        await run(env, "DELETE FROM k_lich WHERE app = ? AND khoa = ?", me.id, b);
        return json({ mine: null });
      }
    }
    if (a === "lich" && p.length === 3) {
      if (p[2] !== FIRST && m === "PUT") return await putRieng(request, env, me, b, p[2]);
      if (m === "DELETE") {
        await run(env, "DELETE FROM k_rieng WHERE app = ? AND khoa = ? AND id = ?", me.id, b, p[2]);
        return json({ mine: null });
      }
    }
    if (a === "bai" && m === "GET" && p.length === 2) return await getBai(request, env, me, b);
    return err(404, "Không có");
  } catch (x) {
    return err(x.status || 500, x.status ? x.message : "Lỗi máy chủ");
  }
}
