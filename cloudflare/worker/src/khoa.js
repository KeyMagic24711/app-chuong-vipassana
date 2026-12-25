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

import { auth, body, clean, err, fcmSend, init as initRemote, json, masterId, now, randomHex, sameText, sha256Hex } from "./remote.js";

export const K = {
  newPerHour: 200, // app lạ báo mã lần đầu, cả hệ thống
  fails: 5, // sai mã kích hoạt
  blockMin: 15,
  data: 128 * 1024,
  file: 95 * 1024 * 1024,
  goneDays: 30, // app đã xóa giữ bao lâu để lấy lại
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

/** Bell Remote này có đúng là máy đang giữ quyền chủ không: xác thực khóa máy, không tin app tự báo. */
async function isMaster(request, env) {
  const x = request.headers.get("x-device") || "";
  if (!x) return false;
  await initRemote(env.DB);
  const d = await auth(new Request("https://x/", { headers: { authorization: "Device " + x } }), env);
  return !!d && d.kind === "remote" && (await masterId(env)) === d.id;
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
    ? await rows(env, "SELECT k.* FROM k_khoa k WHERE EXISTS(SELECT 1 FROM k_bai b WHERE b.khoa = k.id) ORDER BY k.sort, k.at")
    : await rows(env, "SELECT k.* FROM k_quyen q JOIN k_khoa k ON k.id = q.khoa WHERE q.app = ? ORDER BY k.sort, k.at", a.id);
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
  return { h: m[1], id: await sha256Hex(m[1]), master: await isMaster(request, env) };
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
  return json(await stateOf(env, await first(env, "SELECT * FROM k_app WHERE id = ?", me.id), me.master && kind === "remote"));
}

async function activate(request, env, me) {
  const o = await body(request, 1024);
  const t = now(env);
  const a = await first(env, "SELECT * FROM k_app WHERE id = ?", me.id);
  const c = a && (await first(env, "SELECT * FROM k_ma WHERE app = ?", me.id));
  if (!a || !c || !(await first(env, "SELECT 1 AS x FROM k_quyen WHERE app = ?", me.id))) return err(404, "Không có");
  if (a.active) return json(await stateOf(env, a));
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
  return !!(await first(env, "SELECT 1 AS x FROM k_app a JOIN k_quyen q ON q.app = a.id WHERE a.id = ? AND a.active = 1 AND q.khoa = ?", me.id, khoa));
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

async function listApps(env) {
  const out = [], gone = [];
  const del = new Map((await rows(env, "SELECT * FROM k_xoa")).map((x) => [x.app, x]));
  for (const a of await rows(env, "SELECT * FROM k_app ORDER BY created DESC LIMIT 1000")) {
    const x = del.get(a.id);
    if (x) {
      gone.push({ id: a.id, code: a.code, kind: a.kind, model: a.model || "", name: a.name || "", app: a.app || "", seen: a.seen || null, at: x.at, khoa: parse(x.khoa, []) });
      continue;
    }
    const q = await rows(env, "SELECT khoa FROM k_quyen WHERE app = ?", a.id);
    const m = await first(env, "SELECT used, until FROM k_ma WHERE app = ?", a.id);
    const v = await first(env, "SELECT data FROM k_vao WHERE app = ?", a.id);
    out.push({
      id: a.id, code: a.code, kind: a.kind, model: a.model || "", name: a.name || "", app: a.app || "", seen: a.seen || null, active: !!a.active,
      khoa: q.map((x) => x.khoa), vao: !!v, tu: !!(v && (parse(v.data, null) || {}).tu), blocked: !!(m && m.until && m.until > now(env)),
    });
  }
  return json({ items: out, gone: gone.sort((p, q) => q.at - p.at), goneDays: K.goneDays });
}

/** Xóa tạm: mất quyền ngay, giữ tên, mật khẩu vào, lịch riêng và mã kích hoạt để lấy lại nguyên như cũ. */
async function hideApp(env, ctx, a) {
  const q = (await rows(env, "SELECT khoa FROM k_quyen WHERE app = ?", a.id)).map((x) => x.khoa);
  const p = (sql, ...v) => env.DB.prepare(sql).bind(...v);
  await env.DB.batch([
    p("INSERT OR REPLACE INTO k_xoa(app, at, active, khoa) VALUES(?, ?, ?, ?)", a.id, now(env), a.active ? 1 : 0, JSON.stringify(q)),
    p("DELETE FROM k_quyen WHERE app = ?", a.id),
    p("UPDATE k_app SET active = 0 WHERE id = ?", a.id),
  ]);
  await wakeApp(env, ctx, [a.id]);
  return json({ removed: a.id });
}

async function restoreApp(env, ctx, a, x) {
  const have = new Set((await rows(env, "SELECT id FROM k_khoa")).map((k) => k.id));
  const back = parse(x.khoa, []).filter((k) => have.has(k)), t = now(env);
  const p = (sql, ...v) => env.DB.prepare(sql).bind(...v);
  await env.DB.batch([p("DELETE FROM k_xoa WHERE app = ?", a.id), p("DELETE FROM k_quyen WHERE app = ?", a.id)]
    .concat(back.map((k) => p("INSERT INTO k_quyen(app, khoa, at) VALUES(?, ?, ?)", a.id, k, t)))
    .concat(p("UPDATE k_app SET active = ? WHERE id = ?", back.length && x.active ? 1 : 0, a.id)));
  await wakeApp(env, ctx, [a.id]);
  return json({ khoa: back });
}

/** Xóa hẳn. App còn cài thì lần sau liên lạc hiện lại như máy mới, không có quyền. */
const wipeApp = (env, id) => env.DB.batch(["k_quyen", "k_ma", "k_vao", "k_lich", "k_rieng", "k_xoa"].map((t) => env.DB.prepare("DELETE FROM " + t + " WHERE app = ?").bind(id))
  .concat(env.DB.prepare("DELETE FROM k_app WHERE id = ?").bind(id)));

/** Cron: app đã xóa quá 30 ngày thì xóa hẳn. */
export async function khoaTick(env) {
  if (!env.DB) return { wiped: 0 };
  await init(env.DB);
  const l = await rows(env, "SELECT app FROM k_xoa WHERE at < ?", now(env) - K.goneDays * 24 * HOUR);
  for (const x of l) await wipeApp(env, x.app);
  return { wiped: l.length };
}

async function setQuyen(request, env, ctx, a) {
  const o = await body(request, 4096);
  if (!Array.isArray(o.khoa) || o.khoa.some((x) => typeof x !== "string" || !KID.test(x))) return err(400, "Khóa lạ");
  const have = new Set((await rows(env, "SELECT id FROM k_khoa")).map((x) => x.id));
  const want = [...new Set(o.khoa)].filter((x) => have.has(x));
  const before = await rows(env, "SELECT khoa FROM k_quyen WHERE app = ?", a.id);
  const t = now(env);
  const list = [env.DB.prepare("DELETE FROM k_quyen WHERE app = ?").bind(a.id)];
  for (const k of want) list.push(env.DB.prepare("INSERT INTO k_quyen(app, khoa, at) VALUES(?, ?, ?)").bind(a.id, k, t));
  let ma = null;
  if (!want.length) {
    // Thu hồi: cấp lại thì phải kích hoạt lại bằng mã mới. Lịch riêng giữ lại, cấp lại là có như cũ.
    list.push(env.DB.prepare("UPDATE k_app SET active = 0 WHERE id = ?").bind(a.id));
    list.push(env.DB.prepare("DELETE FROM k_ma WHERE app = ?").bind(a.id));
  }
  await env.DB.batch(list);
  if (want.length && !before.length && !a.active) ma = await newMa(env, a.id);
  await wakeApp(env, ctx, [a.id]);
  return json({ khoa: want, ma });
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
    if (del) return err(404, "Không có app này");
    if (m === "PATCH" && p.length === 2) {
      const o = await body(request, 1024);
      const name = clean(o.name, 60) || "";
      await run(env, "UPDATE k_app SET name = ? WHERE id = ?", name, x.id);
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
      for (const k of await rows(env, "SELECT * FROM k_khoa ORDER BY sort, at")) out.push(await khoaView(env, k));
      return json({ items: out });
    }
    if (m === "POST" && p.length === 1) {
      const o = await body(request, 4096);
      const name = clean(o.name, 60), days = Number.isInteger(o.days) ? Math.min(60, Math.max(1, o.days)) : 1;
      if (!name) return err(400, "Thiếu tên");
      const id = "k" + randomHex(4);
      const s = await first(env, "SELECT COALESCE(MAX(sort), 0) + 1 AS n FROM k_khoa");
      await run(env, "INSERT INTO k_khoa(id, name, days, lich, sort, ver, at) VALUES(?, ?, ?, ?, ?, 1, ?)", id, name, days, JSON.stringify(cleanLich([], days)), s.n, now(env));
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
      await env.DB.batch(["k_bai", "k_quyen", "k_lich", "k_tkb", "k_rieng"].map((t) => env.DB.prepare("DELETE FROM " + t + " WHERE khoa = ?").bind(k.id))
        .concat(env.DB.prepare("DELETE FROM k_khoa WHERE id = ?").bind(k.id)));
      await wakeApp(env, ctx, u);
      return json({ removed: k.id });
    }
    if (c === "tkb" && p.length <= 4) return await tkb(request, env, ctx, k, e);
    if (m === "PUT" && c === "bai" && p.length === 4) return await putBai(request, env, url, k.id, decodeURIComponent(e));
  }
  if (a === "bai" && p.length === 2 && BID.test(b || "")) {
    const x = await first(env, "SELECT * FROM k_bai WHERE id = ?", b);
    if (!x) return err(404, "Không có bài này");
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
