/**
 * Điều khiển từ xa (bản 1.4, ban-giao/KE-HOACH-v1.4.md mục 4.4). Mọi đường dưới /v1/remote/.
 * Dữ liệu ở D1 (binding DB). Tin FCM chỉ để "gõ cửa": máy nhận tin thì tự hỏi Worker.
 *
 * Danh tính: mỗi lần cài (app chuông "bell" hay Bell Remote "remote") gọi register lấy id + khóa riêng;
 * Worker chỉ giữ SHA-256 của khóa. Các lần sau gửi "Authorization: Device <id>.<khóa>".
 * Quyền: máy chủ (một máy Bell Remote, kích hoạt bằng mã chủ) thấy và điều khiển mọi máy chuông không cần ghép; máy phụ chỉ thấy
 * máy chuông đã ghép (máy chuông bấm xác nhận khi ghép). Máy chuông tắt "Cho phép điều khiển từ xa" (mặc định bật, phương án B
 * chủ dự án chọn 19/12/2026) thì biến khỏi mọi danh sách và không nhận lệnh nào.
 *
 * Bản 1.6: hạn lệnh do app gửi kèm (lấy số nhỏ hơn), Dừng hủy lệnh đánh chuông còn chờ, máy chuông báo sự kiện (events) để
 * Worker gõ cửa các Bell Remote, máy đặt "luôn có mạng" mà im quá 60 phút thì báo một lần (cron, hàm tick).
 *
 * Bản 1.6c: xóa máy khỏi danh sách là xóa tạm (bảng gone), lấy lại được. Máy chủ xóa (remote = "") thì ẩn ở mọi Bell Remote;
 * máy phụ xóa thì chỉ ẩn ghép của nó. Máy chủ xóa hẳn: xóa dữ liệu, ghép, tên, nhưng giữ dòng device kèm dấu ignored để máy
 * chuông không bị 401 rồi tự đăng ký thành máy mới. Ghép lại ở máy chuông thì bỏ dấu.
 */

export const PROTO = 1;

export const R = {
  masterFails: 5, // sai mã chủ bao nhiêu lần thì chặn máy đó
  masterBlockMin: 15,
  masterGlobalFails: 20, // cả hệ thống sai bao nhiêu lần trong 1 giờ thì chặn mọi lần thử
  pairFails: 10, // một máy Bell Remote nhập sai mã ghép bao nhiêu lần trong 1 giờ thì chặn
  registersPerHour: 60,
  pairTtl: 10 * 60 * 1000,
  snapshot: 512 * 1024, // gói dữ liệu (gzip + base64)
  status: 8 * 1024,
  sound: 95 * 1024 * 1024,
  soundKeepDays: 7,
  events: 20, // mỗi lần máy chuông báo
  eventKeepDays: 14,
  commandKeepDays: 30,
  lostMin: 60, // máy "luôn có mạng" im bao lâu thì báo
};

/** Hạn dùng của từng loại lệnh (ms); null = giữ đến khi máy nhận. */
export const TTL = {
  apply: null,
  stop: 2 * 60 * 1000,
  test_bell: 2 * 60 * 1000,
  pause: 10 * 60 * 1000,
  resume: 10 * 60 * 1000,
  volume: 10 * 60 * 1000,
  admin: null,
  backup_now: 60 * 60 * 1000,
  update: 60 * 60 * 1000,
  status: 10 * 60 * 1000,
  sound: null,
  // Bản 1.6b: thiền chung chiều Ngày 1, Doha buổi sáng của khóa đang chạy
  course_opt: 10 * 60 * 1000,
  // Bản 1.6
  ring: 15 * 1000,
  ping: 15 * 1000,
  shift: 60 * 1000,
  skip: 60 * 1000,
  undo: 60 * 1000,
  pin: null,
  missed: 60 * 1000,
  // Bản 1.6c: xem mã PIN đang dùng; mã trả về đã mã hóa cho đúng máy hỏi
  pin_get: 60 * 1000,
  sounds_get: 10 * 60 * 1000,
};

/** Lệnh làm máy chuông kêu: lệnh Dừng tới thì các lệnh này còn chờ bị hủy. */
const RINGS = ["ring", "test_bell", "missed"];

/** Sự kiện máy chuông báo: chuông không kêu, pin yếu, sắp kêu, vừa kêu xong. */
const EVENTS = ["missed", "battery", "soon", "rang"];

/** Máy ảo của kiểm thử tự đăng ký: không hiện ở app chủ. */
export const EMULATOR = /sdk_gphone|android sdk built for|sdk_phone|robolectric|emulator/i;

const HOUR = 3600 * 1000;
const CODE_CHARS = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
const ID = /^[0-9a-f]{16}$/;
const SOUND_NAME = /^[0-9a-f]{32}\.(mp3|m4a|aac|ogg|oga|opus|wav|flac|amr|3gp|mp4|wma|webm|mid|midi)$/;

const SCHEMA = [
  "CREATE TABLE IF NOT EXISTS device(id TEXT PRIMARY KEY, kind TEXT NOT NULL, key_hash TEXT NOT NULL, token TEXT, name TEXT, enabled INTEGER NOT NULL DEFAULT 1, status TEXT, seen INTEGER, app TEXT, proto INTEGER, created INTEGER NOT NULL)",
  "CREATE TABLE IF NOT EXISTS master(k INTEGER PRIMARY KEY, remote TEXT NOT NULL, at INTEGER NOT NULL)",
  "CREATE TABLE IF NOT EXISTS pair(bell TEXT NOT NULL, remote TEXT NOT NULL, at INTEGER NOT NULL, PRIMARY KEY(bell, remote))",
  "CREATE TABLE IF NOT EXISTS pair_code(code TEXT PRIMARY KEY, bell TEXT NOT NULL, expires INTEGER NOT NULL, remote TEXT, state TEXT NOT NULL)",
  "CREATE TABLE IF NOT EXISTS snapshot(bell TEXT PRIMARY KEY, rev INTEGER NOT NULL, data TEXT NOT NULL, at INTEGER NOT NULL)",
  "CREATE TABLE IF NOT EXISTS command(id TEXT PRIMARY KEY, bell TEXT NOT NULL, sender TEXT NOT NULL, type TEXT NOT NULL, body TEXT, base_rev INTEGER, created INTEGER NOT NULL, expires INTEGER, state TEXT NOT NULL, result TEXT, done INTEGER)",
  "CREATE INDEX IF NOT EXISTS command_bell ON command(bell, state)",
  "CREATE TABLE IF NOT EXISTS fail(who TEXT NOT NULL, at INTEGER NOT NULL)",
  // Bản 1.6: bảng mới, không đổi bảng cũ.
  "CREATE TABLE IF NOT EXISTS event(id INTEGER PRIMARY KEY AUTOINCREMENT, bell TEXT NOT NULL, type TEXT NOT NULL, at INTEGER NOT NULL, data TEXT, created INTEGER NOT NULL)",
  "CREATE INDEX IF NOT EXISTS event_bell ON event(bell, id)",
  "CREATE TABLE IF NOT EXISTS bell_opt(bell TEXT PRIMARY KEY, online INTEGER NOT NULL DEFAULT 0, alerted INTEGER NOT NULL DEFAULT 0)",
  "CREATE TABLE IF NOT EXISTS remote_opt(remote TEXT PRIMARY KEY, soon INTEGER NOT NULL DEFAULT 0, rang INTEGER NOT NULL DEFAULT 0)",
  "CREATE TABLE IF NOT EXISTS gone(bell TEXT NOT NULL, remote TEXT NOT NULL, at INTEGER NOT NULL, ignored INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(bell, remote))",
  // Bản 1.6d: máy chuông hay dùng của máy chủ. Dòng bell = '' là dấu đã dùng sao; chưa có dấu (app chủ bản cũ) thì máy chủ nhận tin từ mọi máy.
  "CREATE TABLE IF NOT EXISTS sao(bell TEXT PRIMARY KEY, at INTEGER NOT NULL)",
  // Web quản trị: mật khẩu đổi trên web (một mật khẩu cho web và cho Bell Remote). Chưa đổi thì dùng MASTER_KEY_SHA256.
  "CREATE TABLE IF NOT EXISTS web_mk(k INTEGER PRIMARY KEY, salt TEXT NOT NULL, hash TEXT NOT NULL, at INTEGER NOT NULL)",
];

const ready = new WeakSet();
export async function init(db) {
  if (ready.has(db)) return;
  await db.batch(SCHEMA.map((s) => db.prepare(s)));
  ready.add(db);
}

export const json = (o, status = 200) =>
  new Response(JSON.stringify(o), { status, headers: { "content-type": "application/json; charset=utf-8", "cache-control": "no-store" } });
export const err = (status, message, extra = {}) => json({ error: message, ...extra }, status);

const hex = (buf) => [...new Uint8Array(buf)].map((b) => b.toString(16).padStart(2, "0")).join("");
export const sha256Hex = async (text) => hex(await crypto.subtle.digest("SHA-256", new TextEncoder().encode(text)));
export const randomHex = (n) => hex(crypto.getRandomValues(new Uint8Array(n)));
const b64url = (bytes) => btoa(String.fromCharCode(...bytes)).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
export function sameText(a, b) {
  if (typeof a !== "string" || typeof b !== "string" || a.length !== b.length) return false;
  let d = 0;
  for (let i = 0; i < a.length; i++) d |= a.charCodeAt(i) ^ b.charCodeAt(i);
  return d === 0;
}
export const clean = (s, max) => (typeof s === "string" ? s.replace(/[\u0000-\u001f\u007f]/g, "").trim().slice(0, max) : null);
export const now = (env) => (env.NOW ? env.NOW() : Date.now());

export async function body(request, max) {
  const n = Number(request.headers.get("content-length"));
  if (Number.isFinite(n) && n > max) throw Object.assign(new Error("Dữ liệu quá lớn"), { status: 413 });
  const text = await request.text();
  if (text.length > max) throw Object.assign(new Error("Dữ liệu quá lớn"), { status: 413 });
  try {
    return text ? JSON.parse(text) : {};
  } catch (_) {
    throw Object.assign(new Error("Dữ liệu hỏng"), { status: 400 });
  }
}

// ───────── FCM HTTP v1 ─────────

const http = (env) => env.FCM_FETCH || fetch;
let tokenCache = null; // { sa, token, exp }

function pemBytes(pem) {
  const b = atob(pem.replace(/-----[^-]+-----/g, "").replace(/\s+/g, ""));
  return Uint8Array.from(b, (c) => c.charCodeAt(0));
}

function serviceAccount(env) {
  try {
    const sa = JSON.parse(env.FCM_SERVICE_ACCOUNT || "");
    return sa.client_email && sa.private_key && sa.project_id ? sa : null;
  } catch (_) {
    return null;
  }
}

async function accessToken(env, sa) {
  const t = now(env);
  if (tokenCache && tokenCache.sa === sa.client_email && tokenCache.exp > t + 60000) return tokenCache.token;
  const enc = (o) => b64url(new TextEncoder().encode(JSON.stringify(o)));
  const iat = Math.floor(t / 1000);
  const unsigned = enc({ alg: "RS256", typ: "JWT" }) + "." +
    enc({ iss: sa.client_email, scope: "https://www.googleapis.com/auth/firebase.messaging", aud: "https://oauth2.googleapis.com/token", iat, exp: iat + 3600 });
  const key = await crypto.subtle.importKey("pkcs8", pemBytes(sa.private_key), { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }, false, ["sign"]);
  const sig = new Uint8Array(await crypto.subtle.sign("RSASSA-PKCS1-v1_5", key, new TextEncoder().encode(unsigned)));
  const r = await http(env)("https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "content-type": "application/x-www-form-urlencoded" },
    body: "grant_type=" + encodeURIComponent("urn:ietf:params:oauth:grant-type:jwt-bearer") + "&assertion=" + unsigned + "." + b64url(sig),
  });
  if (!r.ok) throw new Error("token " + r.status);
  const o = await r.json();
  tokenCache = { sa: sa.client_email, token: o.access_token, exp: t + (o.expires_in || 3600) * 1000 };
  return o.access_token;
}

/** Gửi tin dữ liệu {t: loại}. Trả mã HTTP của FCM (0 = chưa cấu hình / lỗi mạng). */
export async function fcmSend(env, token, type, validateOnly = false) {
  const sa = serviceAccount(env);
  if (!sa || !token) return 0;
  try {
    const at = await accessToken(env, sa);
    const r = await http(env)("https://fcm.googleapis.com/v1/projects/" + sa.project_id + "/messages:send", {
      method: "POST",
      headers: { authorization: "Bearer " + at, "content-type": "application/json" },
      body: JSON.stringify({ validate_only: validateOnly, message: { token, data: { t: type }, android: { priority: "HIGH", ttl: "600s" } } }),
    });
    if (!validateOnly && (r.status === 404 || r.status === 400)) {
      await env.DB.prepare("UPDATE device SET token = NULL WHERE token = ?").bind(token).run();
    }
    return r.status;
  } catch (_) {
    return 0;
  }
}

export async function wake(env, ctx, id, type) {
  const d = await env.DB.prepare("SELECT token FROM device WHERE id = ?").bind(id).first();
  if (!d || !d.token) return;
  const p = fcmSend(env, d.token, type);
  if (ctx && ctx.waitUntil) ctx.waitUntil(p);
  else await p;
}

// ───────── Danh tính và quyền ─────────

export async function auth(request, env) {
  // ACTOR chỉ do web.js đặt sau khi đã kiểm phiên đăng nhập; yêu cầu từ ngoài không đặt được.
  if (env.ACTOR) return { id: env.ACTOR, kind: "remote" };
  const h = request.headers.get("authorization") || "";
  const m = /^Device ([0-9a-f]{16})\.([A-Za-z0-9_-]{20,100})$/.exec(h.trim());
  if (!m) return null;
  const d = await env.DB.prepare("SELECT * FROM device WHERE id = ?").bind(m[1]).first();
  if (!d || !sameText(await sha256Hex(m[2]), d.key_hash)) return null;
  await env.DB.prepare("UPDATE device SET seen = ? WHERE id = ?").bind(now(env), d.id).run();
  return d;
}

export async function masterId(env) {
  if (env.ACTOR) return env.ACTOR;
  const r = await env.DB.prepare("SELECT remote FROM master WHERE k = 1").first();
  return r ? r.remote : null;
}

/** Dấu máy chủ đã xóa máy chuông này (tạm hay hẳn), hoặc null. */
const goneOf = (env, bellId, remote = "") => env.DB.prepare("SELECT * FROM gone WHERE bell = ? AND remote = ?").bind(bellId, remote).first();

/** Máy chủ có nhận tin của máy chuông này không (điều kiện SQL, cần bind một mã máy chuông). */
const STARRED = "(EXISTS(SELECT 1 FROM sao WHERE bell = ?) OR NOT EXISTS(SELECT 1 FROM sao WHERE bell = ''))";

/** Máy Bell Remote "me" có điều khiển được máy chuông "bellId" không. */
async function canControl(env, me, bellId) {
  if (me.kind !== "remote" || !ID.test(bellId || "")) return null;
  const bell = await env.DB.prepare("SELECT * FROM device WHERE id = ? AND kind = 'bell'").bind(bellId).first();
  if (!bell || !bell.enabled || (await goneOf(env, bellId))) return null;
  if ((await masterId(env)) === me.id) return bell;
  if (await goneOf(env, bellId, me.id)) return null;
  const p = await env.DB.prepare("SELECT 1 AS x FROM pair WHERE bell = ? AND remote = ?").bind(bellId, me.id).first();
  return p ? bell : null;
}

async function fails(env, who, since) {
  const r = await env.DB.prepare("SELECT COUNT(*) AS n, MIN(at) AS first FROM fail WHERE who = ? AND at > ?").bind(who, since).first();
  return { n: r ? Number(r.n) : 0, first: r ? r.first : null };
}
const noteFail = (env, who) => env.DB.prepare("INSERT INTO fail(who, at) VALUES(?, ?)").bind(who, now(env)).run();

function parseStatus(s) {
  try {
    return s ? JSON.parse(s) : null;
  } catch (_) {
    return null;
  }
}

function deviceView(d, extra = {}) {
  return { id: d.id, name: d.name || "", seen: d.seen || null, app: d.app || "", proto: d.proto || 0, status: parseStatus(d.status), ...extra };
}

// ───────── Các đường ─────────

async function register(request, env) {
  const o = await body(request, 4096);
  if (o.kind !== "bell" && o.kind !== "remote") return err(400, "kind phải là bell hoặc remote");
  const t = now(env);
  if ((await fails(env, "register", t - HOUR)).n >= R.registersPerHour) return err(429, "Quá nhiều máy đăng ký, thử lại sau");
  await noteFail(env, "register");
  const id = randomHex(8);
  const key = b64url(crypto.getRandomValues(new Uint8Array(32)));
  await env.DB.prepare("INSERT INTO device(id, kind, key_hash, name, app, proto, seen, created) VALUES(?, ?, ?, ?, ?, ?, ?, ?)")
    .bind(id, o.kind, await sha256Hex(key), clean(o.name, 60) || "", clean(o.app, 20) || "", Number.isInteger(o.proto) ? o.proto : 0, t, t).run();
  return json({ id, key });
}

/** Máy tự báo: token FCM, tên, phiên bản, công tắc và trạng thái (máy chuông). */
async function me(request, env, d) {
  const o = await body(request, R.status + 2048);
  const sets = [], args = [];
  if (typeof o.token === "string" || o.token === null) { sets.push("token = ?"); args.push(clean(o.token, 400) || null); }
  if (typeof o.app === "string") { sets.push("app = ?"); args.push(clean(o.app, 20)); }
  if (Number.isInteger(o.proto)) { sets.push("proto = ?"); args.push(o.proto); }
  const g = d.kind === "bell" ? await goneOf(env, d.id) : null;
  const off = !!(g && g.ignored);
  if (typeof o.name === "string" && !d.name) { sets.push("name = ?"); args.push(clean(o.name, 60)); }
  if (d.kind === "bell") {
    if (typeof o.enabled === "boolean") { sets.push("enabled = ?"); args.push(o.enabled ? 1 : 0); }
    if (o.enabled === false) {
      await env.DB.prepare("UPDATE command SET state = 'cancelled', done = ? WHERE bell = ? AND state = 'pending'").bind(now(env), d.id).run();
      await env.DB.prepare("DELETE FROM pair_code WHERE bell = ?").bind(d.id).run();
    }
    if (o.status && typeof o.status === "object" && !off) {
      const s = JSON.stringify(o.status);
      if (s.length > R.status) return err(413, "Trạng thái quá lớn");
      sets.push("status = ?"); args.push(s);
    }
  }
  if (sets.length) await env.DB.prepare("UPDATE device SET " + sets.join(", ") + " WHERE id = ?").bind(...args, d.id).run();
  const cur = await env.DB.prepare("SELECT * FROM device WHERE id = ?").bind(d.id).first();
  if (d.kind === "remote") {
    if (o.want && typeof o.want === "object") {
      await env.DB.prepare("INSERT OR REPLACE INTO remote_opt(remote, soon, rang) VALUES(?, ?, ?)").bind(d.id, o.want.soon ? 1 : 0, o.want.rang ? 1 : 0).run();
    }
    return json({ id: d.id, kind: "remote", master: (await masterId(env)) === d.id, proto: PROTO });
  }
  await env.DB.prepare("UPDATE bell_opt SET alerted = 0 WHERE bell = ? AND alerted = 1").bind(d.id).run();
  return json({ id: d.id, kind: "bell", name: cur.name || "", enabled: !!cur.enabled, proto: PROTO, want: g ? { soon: false, rang: false } : await wanted(env, d.id), ...(await lacks(env, d.id, off)) });
}

/** Máy chủ đã xóa hẳn rồi máy chuông được ghép lại: bảo máy gửi lại gói dữ liệu (máy tưởng đã gửi rồi). */
async function lacks(env, bellId, off) {
  if (off || (await env.DB.prepare("SELECT 1 AS x FROM snapshot WHERE bell = ?").bind(bellId).first())) return {};
  return { need: true };
}

/** Có Bell Remote nào của máy này muốn được báo "sắp kêu", "vừa kêu xong" không (máy chuông chỉ gửi khi có người cần). */
async function wanted(env, bellId) {
  const r = await env.DB.prepare("SELECT COALESCE(MAX(o.soon), 0) AS soon, COALESCE(MAX(o.rang), 0) AS rang FROM remote_opt o WHERE (o.remote IN (SELECT remote FROM pair WHERE bell = ?) AND o.remote NOT IN (SELECT remote FROM master)) OR (o.remote IN (SELECT remote FROM master) AND " + STARRED + ")")
    .bind(bellId, bellId).first();
  return { soon: !!(r && r.soon), rang: !!(r && r.rang) };
}

/** Gõ cửa mọi Bell Remote điều khiển được máy này: các máy đã ghép, và máy chủ nếu máy này là máy hay dùng. */
async function wakeRemotes(env, ctx, bellId, type) {
  const r = await env.DB.prepare("SELECT remote AS id FROM pair WHERE bell = ? AND remote NOT IN (SELECT remote FROM gone WHERE bell = ?) AND remote NOT IN (SELECT remote FROM master) UNION SELECT remote AS id FROM master WHERE " + STARRED).bind(bellId, bellId, bellId).all();
  for (const x of r.results || []) await wake(env, ctx, x.id, type);
}

async function bellEvents(request, env, ctx, d) {
  if (d.kind !== "bell") return err(403, "Chỉ máy chuông");
  const o = await body(request, 32 * 1024);
  if (!Array.isArray(o.items) || o.items.length > R.events) return err(400, "Sự kiện hỏng");
  const t = now(env);
  const list = [];
  for (const x of o.items) {
    if (!x || !EVENTS.includes(x.type)) continue;
    const data = x.data && typeof x.data === "object" ? JSON.stringify(x.data) : null;
    if (data && data.length > 1024) continue;
    list.push(env.DB.prepare("INSERT INTO event(bell, type, at, data, created) VALUES(?, ?, ?, ?, ?)").bind(d.id, x.type, Number.isFinite(x.at) ? Math.round(x.at) : t, data, t));
  }
  const on = d.enabled && !(await goneOf(env, d.id));
  if (list.length && on) {
    await env.DB.batch(list);
    await wakeRemotes(env, ctx, d.id, "event");
  }
  return json({ saved: on ? list.length : 0 });
}

/** Sự kiện của các máy mà Bell Remote này điều khiển được, sau số [after]. Lần đầu (after = -1) chỉ trả số mới nhất. */
async function remoteEvents(url, env, d) {
  if (d.kind !== "remote") return err(403, "Chỉ Bell Remote");
  const after = Number(url.searchParams.get("after"));
  const top = await env.DB.prepare("SELECT COALESCE(MAX(id), 0) AS n FROM event").first();
  if (!Number.isInteger(after) || after < 0) return json({ last: Number(top.n), items: [] });
  const isMaster = (await masterId(env)) === d.id;
  const sql = "SELECT e.*, d.name AS name FROM event e JOIN device d ON d.id = e.bell WHERE e.id > ? AND d.enabled = 1 AND e.bell NOT IN (SELECT bell FROM gone WHERE remote = '')" +
    (isMaster ? " AND (e.bell IN (SELECT bell FROM sao) OR NOT EXISTS(SELECT 1 FROM sao WHERE bell = ''))" : " AND e.bell IN (SELECT p.bell FROM pair p WHERE p.remote = ? AND p.bell NOT IN (SELECT g.bell FROM gone g WHERE g.remote = p.remote))") + " ORDER BY e.id LIMIT 100";
  const r = await (isMaster ? env.DB.prepare(sql).bind(after) : env.DB.prepare(sql).bind(after, d.id)).all();
  const l = r.results || [];
  const t = now(env);
  return json({
    last: l.length === 100 ? l[99].id : Math.max(Number(top.n), after),
    items: l.map((e) => ({ id: e.id, bell: e.bell, name: e.name || "", type: e.type, at: e.at, age: t - e.created, data: parseStatus(e.data) })),
  });
}

/** Việc định kỳ (Cron Trigger mỗi 15 phút): máy "luôn có mạng" im quá lâu thì báo một lần; dọn dữ liệu cũ. */
export async function tick(env, ctx) {
  if (!env.DB) return { lost: 0 };
  await init(env.DB);
  const t = now(env);
  const r = await env.DB.prepare("SELECT d.id AS id, d.seen AS seen FROM bell_opt o JOIN device d ON d.id = o.bell WHERE o.online = 1 AND o.alerted = 0 AND d.enabled = 1 AND d.seen < ? AND d.id NOT IN (SELECT bell FROM gone WHERE remote = '')")
    .bind(t - R.lostMin * 60000).all();
  let lost = 0;
  for (const x of r.results || []) {
    const u = await env.DB.prepare("UPDATE bell_opt SET alerted = 1 WHERE bell = ? AND alerted = 0").bind(x.id).run();
    if (!u.meta || !u.meta.changes) continue;
    lost++;
    await env.DB.prepare("INSERT INTO event(bell, type, at, data, created) VALUES(?, 'lost', ?, NULL, ?)").bind(x.id, x.seen, t).run();
    await wakeRemotes(env, ctx, x.id, "event");
  }
  await env.DB.batch([
    env.DB.prepare("DELETE FROM event WHERE created < ?").bind(t - R.eventKeepDays * 86400000),
    env.DB.prepare("DELETE FROM command WHERE state <> 'pending' AND created < ?").bind(t - R.commandKeepDays * 86400000),
    env.DB.prepare("DELETE FROM fail WHERE at < ?").bind(t - 86400000),
  ]);
  return { lost };
}

/** Mật khẩu chủ: đã đổi trên web thì theo bảng web_mk, chưa thì theo secret. null: chưa đặt. */
export async function checkMaster(env, code) {
  const r = await env.DB.prepare("SELECT salt, hash FROM web_mk WHERE k = 1").first();
  if (r) return !!code && sameText(await sha256Hex(r.salt + code), r.hash);
  if (!env.MASTER_KEY_SHA256) return null;
  return !!code && sameText(await sha256Hex(code), env.MASTER_KEY_SHA256.trim().toLowerCase());
}

async function masterActivate(request, env, d) {
  if (d.kind !== "remote") return err(403, "Chỉ Bell Remote");
  const o = await body(request, 1024);
  const t = now(env);
  const mine = await fails(env, "master:" + d.id, t - R.masterBlockMin * 60000);
  if (mine.n >= R.masterFails) {
    return err(429, "Nhập sai nhiều lần", { minutes: Math.max(1, Math.ceil((mine.first + R.masterBlockMin * 60000 - t) / 60000)) });
  }
  const all = await fails(env, "master", t - HOUR);
  if (all.n >= R.masterGlobalFails) return err(429, "Nhập sai nhiều lần", { minutes: Math.max(1, Math.ceil((all.first + HOUR - t) / 60000)) });
  const code = typeof o.code === "string" ? o.code.trim() : "";
  const right = await checkMaster(env, code);
  if (right === null) return err(503, "Chưa đặt mã chủ");
  if (!right) {
    await noteFail(env, "master:" + d.id);
    await noteFail(env, "master");
    return err(403, "Mã chủ không đúng", { left: Math.max(0, R.masterFails - mine.n - 1) });
  }
  await env.DB.prepare("INSERT OR REPLACE INTO master(k, remote, at) VALUES(1, ?, ?)").bind(d.id, t).run();
  await env.DB.prepare("DELETE FROM fail WHERE who = ?").bind("master:" + d.id).run();
  return json({ master: true });
}

async function masterRelease(env, d) {
  await env.DB.prepare("DELETE FROM master WHERE k = 1 AND remote = ?").bind(d.id).run();
  return json({ master: false });
}

function newCode() {
  const b = crypto.getRandomValues(new Uint8Array(8));
  return [...b].map((x) => CODE_CHARS[x % CODE_CHARS.length]).join("");
}
const normCode = (s) => (typeof s === "string" ? s.toUpperCase().replace(/[^A-Z0-9]/g, "") : "");

async function pairNew(env, d) {
  if (d.kind !== "bell") return err(403, "Chỉ máy chuông");
  if (!d.enabled) return err(409, "Chưa bật điều khiển từ xa");
  const t = now(env);
  await env.DB.prepare("DELETE FROM pair_code WHERE bell = ? OR expires < ?").bind(d.id, t).run();
  const code = newCode();
  await env.DB.prepare("INSERT INTO pair_code(code, bell, expires, state) VALUES(?, ?, ?, 'open')").bind(code, d.id, t + R.pairTtl).run();
  return json({ code, expires: t + R.pairTtl });
}

async function pairClaim(request, env, ctx, d) {
  if (d.kind !== "remote") return err(403, "Chỉ Bell Remote");
  const o = await body(request, 1024);
  const t = now(env);
  if ((await fails(env, "pair:" + d.id, t - HOUR)).n >= R.pairFails) return err(429, "Nhập sai nhiều lần, thử lại sau");
  const c = await env.DB.prepare("SELECT * FROM pair_code WHERE code = ?").bind(normCode(o.code)).first();
  if (!c || c.expires < t || c.state !== "open") {
    await noteFail(env, "pair:" + d.id);
    return err(404, "Mã không đúng hoặc đã hết hạn");
  }
  const bell = await env.DB.prepare("SELECT * FROM device WHERE id = ?").bind(c.bell).first();
  if (!bell || !bell.enabled) return err(404, "Mã không đúng hoặc đã hết hạn");
  await env.DB.prepare("UPDATE pair_code SET state = 'claimed', remote = ? WHERE code = ?").bind(d.id, c.code).run();
  await wake(env, ctx, bell.id, "pair");
  return json({ state: "claimed", bell: { id: bell.id, name: bell.name || "" } });
}

async function pairPending(env, d) {
  if (d.kind !== "bell") return err(403, "Chỉ máy chuông");
  const c = await env.DB.prepare("SELECT * FROM pair_code WHERE bell = ? AND state = 'claimed' AND expires >= ?").bind(d.id, now(env)).first();
  if (!c) return json({ pending: null });
  const r = await env.DB.prepare("SELECT id, name FROM device WHERE id = ?").bind(c.remote).first();
  return json({ pending: { code: c.code, remote: { id: c.remote, name: (r && r.name) || "" } } });
}

async function pairConfirm(request, env, ctx, d) {
  if (d.kind !== "bell") return err(403, "Chỉ máy chuông");
  const o = await body(request, 1024);
  const c = await env.DB.prepare("SELECT * FROM pair_code WHERE code = ? AND bell = ?").bind(normCode(o.code), d.id).first();
  if (!c || c.state !== "claimed" || c.expires < now(env)) return err(404, "Không có yêu cầu ghép");
  if (o.ok === true) {
    await env.DB.prepare("INSERT OR REPLACE INTO pair(bell, remote, at) VALUES(?, ?, ?)").bind(d.id, c.remote, now(env)).run();
    // Ghép lại ở máy chuông là muốn dùng lại: bỏ dấu đã xóa của máy chủ và của đúng Bell Remote này.
    await env.DB.prepare("DELETE FROM gone WHERE bell = ? AND remote IN ('', ?)").bind(d.id, c.remote).run();
    // Máy chủ tự ghép thì là máy hay dùng.
    if (c.remote === (await masterId(env))) await setStar(env, d.id, true);
  }
  await env.DB.prepare("UPDATE pair_code SET state = ? WHERE code = ?").bind(o.ok === true ? "done" : "denied", c.code).run();
  await wake(env, ctx, c.remote, "pair");
  return json({ state: o.ok === true ? "done" : "denied" });
}

async function pairStatus(url, env, d) {
  const c = await env.DB.prepare("SELECT * FROM pair_code WHERE code = ? AND remote = ?").bind(normCode(url.searchParams.get("code")), d.id).first();
  if (!c) return err(404, "Không có");
  const state = c.state === "claimed" && c.expires < now(env) ? "expired" : c.state;
  const bell = await env.DB.prepare("SELECT id, name FROM device WHERE id = ?").bind(c.bell).first();
  return json({ state, bell: { id: c.bell, name: (bell && bell.name) || "" } });
}

async function bellRemotes(env, d) {
  const r = await env.DB.prepare("SELECT p.remote AS id, p.at AS at, d.name AS name FROM pair p LEFT JOIN device d ON d.id = p.remote WHERE p.bell = ? ORDER BY p.at")
    .bind(d.id).all();
  return json({ items: (r.results || []).map((x) => ({ id: x.id, name: x.name || "", at: x.at })) });
}

const setStar = (env, bellId, on) => (on
  ? env.DB.prepare("INSERT OR IGNORE INTO sao(bell, at) VALUES(?, ?)").bind(bellId, now(env))
  : env.DB.prepare("DELETE FROM sao WHERE bell = ?").bind(bellId)).run();

/** Lần đầu app chủ bản 1.6d chạy: máy đang chọn và các máy chủ đã ghép tay thành máy hay dùng. Gọi lại không đổi gì. */
async function firstStars(request, env, d) {
  if ((await masterId(env)) !== d.id) return err(403, "Chỉ máy chủ");
  const o = await body(request, 1024), t = now(env);
  const u = await env.DB.prepare("INSERT OR IGNORE INTO sao(bell, at) VALUES('', ?)").bind(t).run();
  if (u.meta && u.meta.changes) {
    await env.DB.prepare("INSERT OR IGNORE INTO sao(bell, at) SELECT id, ? FROM device WHERE kind = 'bell' AND (id = ? OR id IN (SELECT bell FROM pair WHERE remote = ?))")
      .bind(t, ID.test(o.bell || "") ? o.bell : "", d.id).run();
  }
  return json({ sao: true });
}

async function devices(env, d) {
  const isMaster = (await masterId(env)) === d.id;
  const stars = new Set(isMaster ? ((await env.DB.prepare("SELECT bell FROM sao").all()).results || []).map((x) => x.bell) : []);
  const rows = isMaster
    ? await env.DB.prepare("SELECT * FROM device WHERE kind = 'bell' AND enabled = 1 AND id NOT IN (SELECT bell FROM gone WHERE remote = '') ORDER BY name, created").all()
    : await env.DB.prepare("SELECT d.* FROM device d JOIN pair p ON p.bell = d.id WHERE p.remote = ? AND d.enabled = 1 AND d.id NOT IN (SELECT bell FROM gone WHERE remote IN ('', p.remote)) ORDER BY d.name, d.created").bind(d.id).all();
  const items = [];
  for (const b of rows.results || []) {
    if (isMaster && EMULATOR.test(b.name || "") && !(await env.DB.prepare("SELECT 1 AS x FROM pair WHERE bell = ? AND remote = ?").bind(b.id, d.id).first())) continue;
    const s = await env.DB.prepare("SELECT rev FROM snapshot WHERE bell = ?").bind(b.id).first();
    const op = await env.DB.prepare("SELECT online FROM bell_opt WHERE bell = ?").bind(b.id).first();
    const extra = { rev: s ? s.rev : null, online: !!(op && op.online) };
    if (isMaster) {
      extra.sao = stars.has(b.id);
      const r = await env.DB.prepare("SELECT p.remote AS id, d.name AS name FROM pair p LEFT JOIN device d ON d.id = p.remote WHERE p.bell = ?").bind(b.id).all();
      extra.remotes = (r.results || []).map((x) => ({ id: x.id, name: x.name || "" }));
    }
    items.push(deviceView(b, extra));
  }
  return json({ master: isMaster, proto: PROTO, now: now(env), items, gone: await goneList(env, d, isMaster), ...(isMaster ? { coSao: stars.has("") } : {}) });
}

/** Máy đã xóa tạm mà Bell Remote này lấy lại được. Máy chuông đã bỏ ghép hay đã tắt điều khiển từ xa thì không hiện. */
async function goneList(env, d, isMaster) {
  const r = isMaster
    ? await env.DB.prepare("SELECT d.id AS id, d.name AS name, g.at AS at FROM gone g JOIN device d ON d.id = g.bell WHERE g.remote = '' AND g.ignored = 0 AND d.enabled = 1 ORDER BY g.at DESC").all()
    : await env.DB.prepare("SELECT d.id AS id, d.name AS name, g.at AS at FROM gone g JOIN device d ON d.id = g.bell JOIN pair p ON p.bell = g.bell AND p.remote = g.remote WHERE g.remote = ? AND d.enabled = 1 AND d.id NOT IN (SELECT bell FROM gone WHERE remote = '') ORDER BY g.at DESC").bind(d.id).all();
  return (r.results || []).map((x) => ({ id: x.id, name: x.name || "", at: x.at }));
}

/** Xóa tạm: máy chủ thì ẩn ở mọi nơi và hủy lệnh đang chờ; máy phụ thì chỉ ẩn ở máy phụ đó. */
async function hide(env, d, isMaster, bellId) {
  await env.DB.batch(hideSql(env, isMaster ? "" : d.id, bellId));
}

export function hideSql(env, remoteId, bellId) {
  const t = now(env);
  const l = [env.DB.prepare("INSERT OR REPLACE INTO gone(bell, remote, at, ignored) VALUES(?, ?, ?, 0)").bind(bellId, remoteId, t)];
  if (!remoteId) l.push(env.DB.prepare("UPDATE command SET state = 'cancelled', done = ? WHERE bell = ? AND state = 'pending'").bind(t, bellId));
  return l;
}

/** Máy chủ xóa hẳn máy chuông: mất dữ liệu, ghép, tên, dấu sao; giữ dòng device kèm dấu ignored. Máy đó mở app có mạng thì khoa.js bỏ dấu. */
export function dropSql(env, bellId) {
  const q = (sql, ...a) => env.DB.prepare(sql).bind(...a);
  return ["pair", "pair_code", "snapshot", "command", "event", "bell_opt", "gone", "sao"].map((t) => q("DELETE FROM " + t + " WHERE bell = ?", bellId)).concat(
    q("UPDATE device SET name = '', status = NULL WHERE id = ?", bellId),
    q("INSERT INTO gone(bell, remote, at, ignored) VALUES(?, '', ?, 1)", bellId, now(env)),
  );
}

/** Lấy lại (POST) hay xóa hẳn (DELETE) một máy trong danh sách đã xóa. */
async function goneAct(env, d, m, bellId) {
  const isMaster = (await masterId(env)) === d.id;
  if (!(await goneList(env, d, isMaster)).some((x) => x.id === bellId)) return err(404, "Không có máy này");
  const q = (sql, ...a) => env.DB.prepare(sql).bind(...a);
  if (m === "POST") {
    await q("DELETE FROM gone WHERE bell = ? AND remote = ?", bellId, isMaster ? "" : d.id).run();
    return json({ restored: bellId });
  }
  if (isMaster) {
    await env.DB.batch(dropSql(env, bellId));
  } else {
    await env.DB.batch([q("DELETE FROM pair WHERE bell = ? AND remote = ?", bellId, d.id), q("DELETE FROM gone WHERE bell = ? AND remote = ?", bellId, d.id)]);
  }
  return json({ removed: bellId });
}

/** Bỏ ghép thật (chủ máy chuông hay máy chủ bỏ): không còn gì để lấy lại. */
const unpair = (env, bellId, remoteId) => env.DB.batch(["pair", "gone"].map((t) => env.DB.prepare("DELETE FROM " + t + " WHERE bell = ? AND remote = ?").bind(bellId, remoteId)));

async function addCommand(request, env, ctx, d, bell) {
  const o = await body(request, R.snapshot + 4096);
  if (!Object.prototype.hasOwnProperty.call(TTL, o.type)) return err(400, "Lệnh lạ");
  if ((bell.proto || 0) < PROTO) return err(409, "Máy cần cập nhật", { update: true });
  const b = o.body == null ? null : JSON.stringify(o.body);
  if (b && b.length > R.snapshot + 2048) return err(413, "Lệnh quá lớn");
  const t = now(env);
  if (o.type === "apply") {
    await env.DB.prepare("UPDATE command SET state = 'replaced', done = ? WHERE bell = ? AND type = 'apply' AND state = 'pending'").bind(t, bell.id).run();
  }
  const id = randomHex(8);
  // Bản 1.6: app gửi kèm hạn mong muốn (ttl, ms), lấy số nhỏ hơn. App 1.5 không gửi thì theo bảng TTL như cũ.
  const want = Number.isFinite(o.ttl) && o.ttl >= 1000 ? Math.round(o.ttl) : null;
  const ttl = TTL[o.type] == null ? want : want == null ? TTL[o.type] : Math.min(TTL[o.type], want);
  const add = env.DB.prepare("INSERT INTO command(id, bell, sender, type, body, base_rev, created, expires, state) VALUES(?, ?, ?, ?, ?, ?, ?, ?, 'pending')")
    .bind(id, bell.id, d.id, o.type, b, Number.isInteger(o.baseRev) ? o.baseRev : null, t, ttl == null ? null : t + ttl);
  if (o.type === "stop") {
    // Hủy lệnh đánh chuông còn chờ và ghi lệnh Dừng trong một giao dịch: không có lúc nào máy chuông lấy được lệnh đánh mà thiếu lệnh Dừng.
    const u = await env.DB.batch([
      env.DB.prepare("UPDATE command SET state = 'cancelled', done = ? WHERE bell = ? AND state = 'pending' AND type IN ('" + RINGS.join("', '") + "')").bind(t, bell.id),
      add,
    ]);
    await wake(env, ctx, bell.id, "cmd");
    return json({ id, state: "pending", cancelled: Number((u[0] && u[0].meta && u[0].meta.changes) || 0) });
  }
  await add.run();
  await wake(env, ctx, bell.id, "cmd");
  return json({ id, state: "pending" });
}

function commandView(c, t) {
  const state = c.state === "pending" && c.expires != null && c.expires < t ? "expired" : c.state;
  let result = null;
  try { result = c.result ? JSON.parse(c.result) : null; } catch (_) {}
  return { id: c.id, type: c.type, state, result, created: c.created, done: c.done || null };
}

async function bellCommands(env, d) {
  if (d.kind !== "bell") return err(403, "Chỉ máy chuông");
  const t = now(env);
  if (!d.enabled) return json({ items: [] });
  await env.DB.prepare("UPDATE command SET state = 'expired', done = ? WHERE bell = ? AND state = 'pending' AND expires IS NOT NULL AND expires < ?").bind(t, d.id, t).run();
  const r = await env.DB.prepare("SELECT * FROM command WHERE bell = ? AND state = 'pending' ORDER BY created, rowid").bind(d.id).all();
  return json({
    items: (r.results || []).map((c) => ({ id: c.id, type: c.type, body: c.body ? JSON.parse(c.body) : null, baseRev: c.base_rev, created: c.created, left: c.expires == null ? null : c.expires - t })),
  });
}

async function bellResult(request, env, ctx, d, cid) {
  if (d.kind !== "bell") return err(403, "Chỉ máy chuông");
  const o = await body(request, 16 * 1024);
  const c = await env.DB.prepare("SELECT * FROM command WHERE id = ? AND bell = ?").bind(cid, d.id).first();
  if (!c) return err(404, "Không có lệnh");
  if (c.state !== "pending") return json({ state: c.state });
  const state = o.ok === true ? "done" : "failed";
  await env.DB.prepare("UPDATE command SET state = ?, result = ?, done = ? WHERE id = ?")
    .bind(state, JSON.stringify(o.result == null ? null : o.result).slice(0, 8192), now(env), cid).run();
  await wake(env, ctx, c.sender, "result");
  return json({ state });
}

async function putSnapshot(request, env, d) {
  if (d.kind !== "bell") return err(403, "Chỉ máy chuông");
  const o = await body(request, R.snapshot + 1024);
  if (!Number.isInteger(o.rev) || typeof o.data !== "string" || !o.data) return err(400, "Thiếu rev hoặc data");
  if (o.data.length > R.snapshot) return err(413, "Gói dữ liệu quá lớn");
  const g = await goneOf(env, d.id);
  if (g && g.ignored) return json({ rev: o.rev });
  await env.DB.prepare("INSERT OR REPLACE INTO snapshot(bell, rev, data, at) VALUES(?, ?, ?, ?)").bind(d.id, o.rev, o.data, now(env)).run();
  return json({ rev: o.rev });
}

async function putSound(request, env, d, name) {
  if (d.kind !== "remote") return err(403, "Chỉ Bell Remote");
  if (!SOUND_NAME.test(name)) return err(400, "Tên file lạ");
  const n = Number(request.headers.get("content-length"));
  if (!Number.isFinite(n) || n < 0) return err(411, "Thiếu Content-Length");
  if (n > R.sound) return err(413, "File quá lớn");
  const t = now(env);
  const l = await env.BUCKET.list({ prefix: "remote/sound/" });
  for (const o of l.objects || []) {
    const at = Number((o.customMetadata || {}).at);
    if (Number.isFinite(at) && at < t - R.soundKeepDays * 86400000) await env.BUCKET.delete(o.key);
  }
  const o = await env.BUCKET.put("remote/sound/" + name, request.body, { customMetadata: { at: String(t), by: d.id } });
  return json({ name, size: o.size });
}

async function getSound(env, name) {
  if (!SOUND_NAME.test(name)) return err(400, "Tên file lạ");
  const o = await env.BUCKET.get("remote/sound/" + name);
  if (!o) return err(404, "Không có");
  return new Response(o.body, { headers: { "content-type": "application/octet-stream", "content-length": String(o.size), "cache-control": "no-store" } });
}

/** Kiểm API FCM đã bật chưa: gửi validate_only tới token giả. Không gửi tin thật. */
async function fcmCheck(env) {
  if (!serviceAccount(env)) return json({ fcm: "no-account" });
  tokenCache = null;
  const code = await fcmSend(env, "kiem-tra-token-gia", "check", true);
  // 400 INVALID_ARGUMENT với token giả nghĩa là API đã bật và khóa đúng.
  const fcm = code === 400 || code === 200 ? "on" : code === 403 ? "off" : code === 401 ? "bad-account" : "error";
  return json({ fcm, code });
}

/**
 * Đường /v1/remote/...; p là phần sau "remote". isApkKey: hàm kiểm khóa APK (Bearer) của index.js.
 */
export async function remote(request, env, ctx, p, isApkKey) {
  if (!env.DB) return err(503, "Chưa gắn cơ sở dữ liệu");
  try {
    await init(env.DB);
    const url = new URL(request.url);
    const m = request.method;
    const [a, b, c, e] = p;
    if (m === "GET" && a === "ping" && p.length === 1) return json({ ok: true, proto: PROTO });
    if (m === "POST" && a === "register" && p.length === 1) return register(request, env);
    if (m === "POST" && a === "fcm-check" && p.length === 1) {
      if (!(await isApkKey(request, env))) return err(401, "Khóa không đúng");
      return fcmCheck(env);
    }
    const d = await auth(request, env);
    if (!d) return err(401, "Máy chưa đăng ký hoặc khóa sai");

    if (a === "me" && m === "POST" && p.length === 1) return me(request, env, d);
    if (a === "master" && m === "POST" && p.length === 2) {
      if (b === "activate") return masterActivate(request, env, d);
      if (b === "release") return masterRelease(env, d);
    }
    if (a === "pair") {
      if (m === "POST" && b === "new" && p.length === 2) return pairNew(env, d);
      if (m === "POST" && b === "claim" && p.length === 2) return pairClaim(request, env, ctx, d);
      if (m === "GET" && b === "pending" && p.length === 2) return pairPending(env, d);
      if (m === "POST" && b === "confirm" && p.length === 2) return pairConfirm(request, env, ctx, d);
      if (m === "GET" && b === "status" && p.length === 2) return pairStatus(url, env, d);
    }
    if (a === "bell") {
      if (m === "GET" && b === "remotes" && p.length === 2) return bellRemotes(env, d);
      if (m === "DELETE" && b === "remotes" && p.length === 3 && d.kind === "bell") {
        if (c) await unpair(env, d.id, c);
        return json({ removed: c });
      }
      if (m === "GET" && b === "commands" && p.length === 2) return bellCommands(env, d);
      if (m === "POST" && b === "commands" && p.length === 3) return bellResult(request, env, ctx, d, c);
      if (m === "PUT" && b === "snapshot" && p.length === 2) return putSnapshot(request, env, d);
      if (m === "POST" && b === "events" && p.length === 2) return bellEvents(request, env, ctx, d);
    }
    if (a === "events" && m === "GET" && p.length === 1) return remoteEvents(url, env, d);
    if (a === "sao" && m === "POST" && p.length === 1) return await firstStars(request, env, d);
    if (a === "gone" && d.kind === "remote" && p.length === 2 && (m === "POST" || m === "DELETE")) return await goneAct(env, d, m, b);
    if (a === "devices" && d.kind === "remote") {
      if (m === "GET" && p.length === 1) return devices(env, d);
      const bell = await canControl(env, d, b);
      if (!bell) return err(404, "Không có máy này");
      const isMaster = (await masterId(env)) === d.id;
      if (p.length === 2 && m === "PATCH") {
        const o = await body(request, 1024);
        if (typeof o.online === "boolean") {
          await env.DB.prepare("INSERT INTO bell_opt(bell, online, alerted) VALUES(?, ?, 0) ON CONFLICT(bell) DO UPDATE SET online = excluded.online, alerted = 0").bind(bell.id, o.online ? 1 : 0).run();
          if (o.name === undefined) return json({ online: o.online });
        }
        const name = clean(o.name, 60);
        if (!name) return err(400, "Thiếu tên");
        await env.DB.prepare("UPDATE device SET name = ? WHERE id = ?").bind(name, bell.id).run();
        // Bản 1.6d: cùng một máy thì một tên (bảng của khoa.js có thể chưa tạo).
        if (isMaster) await env.DB.prepare("UPDATE k_app SET name = ? WHERE id IN (SELECT app FROM k_noi WHERE device = ?)").bind(name, bell.id).run().catch(() => {});
        await wake(env, ctx, bell.id, "name");
        return json({ name });
      }
      if (p.length === 2 && m === "DELETE") {
        await hide(env, d, isMaster, bell.id);
        return json({ removed: bell.id });
      }
      if (p.length === 3 && c === "sao" && (m === "PUT" || m === "DELETE")) {
        if (!isMaster) return err(403, "Chỉ máy chủ");
        await setStar(env, bell.id, m === "PUT");
        return json({ sao: m === "PUT" });
      }
      if (p.length === 3 && c === "snapshot" && m === "GET") {
        const s = await env.DB.prepare("SELECT rev, data, at FROM snapshot WHERE bell = ?").bind(bell.id).first();
        return s ? json(s) : err(404, "Máy chưa gửi dữ liệu");
      }
      if (p.length === 3 && c === "commands" && m === "POST") return addCommand(request, env, ctx, d, bell);
      if (p.length === 4 && c === "commands" && m === "GET") {
        const cmd = await env.DB.prepare("SELECT * FROM command WHERE id = ? AND bell = ? AND sender = ?").bind(e, bell.id, d.id).first();
        return cmd ? json(commandView(cmd, now(env))) : err(404, "Không có lệnh");
      }
      if (p.length === 4 && c === "remotes" && m === "DELETE") {
        if (!isMaster) return err(403, "Chỉ máy chủ");
        await unpair(env, bell.id, e);
        return json({ removed: e });
      }
    }
    if (a === "sound" && p.length === 2) {
      if (m === "PUT") return putSound(request, env, d, b);
      if (m === "GET") return getSound(env, b);
    }
    return err(404, "Không có");
  } catch (e) {
    if (e && e.status) return err(e.status, e.message);
    throw e;
  }
}
