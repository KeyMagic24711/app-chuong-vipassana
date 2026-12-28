/**
 * Web quản trị (đợt 1): đường /quan-tri. Đăng nhập bằng admin và mật khẩu chủ; sau đó gọi lại đúng các đường của
 * remote.js và khoa.js với quyền máy chủ (env.ACTOR). Mã trang quản trị chỉ gửi sau khi đăng nhập đúng.
 */
import { body, checkMaster, clean, err, init as initRemote, json, now, randomHex, remote, sha256Hex } from "./remote.js";
import { khoa } from "./khoa.js";
import { appJs, loginJs, CSS } from "./web_app.js";

export const W = {
  idleMin: 30, // không dùng bao lâu thì phải đăng nhập lại
  maxHour: 12,
  ipFails: 5, // sai bao nhiêu lần trong 15 phút thì chặn địa chỉ đó
  allFails: 30, // cả hệ thống, trong 1 giờ
  linkMin: 15, // đường dẫn đặt lại mật khẩu, đổi email
  mailGapMin: 2,
  mailPerDay: 10,
  minPassword: 10,
  song: 95 * 1024 * 1024,
};
const MIN = 60000;
const COOKIE = "qt";
const SITE = "https://admin.nguyenanhviet.ap.vn/";
const FROM = "quantri@nguyenanhviet.ap.vn";
const EMAIL = /^[^\s@<>"']{1,64}@[^\s@<>"']{1,190}\.[A-Za-z]{2,24}$/;
const SONG = /^[A-Za-z0-9][A-Za-z0-9 _().&,-]{0,119}\.(mp3|m4a)$/;
const GROUP = /^[a-z0-9][a-z0-9-]{0,39}$/;

const SCHEMA = [
  "CREATE TABLE IF NOT EXISTS web_phien(hash TEXT PRIMARY KEY, at INTEGER NOT NULL, seen INTEGER NOT NULL)",
  "CREATE TABLE IF NOT EXISTS web_link(hash TEXT PRIMARY KEY, kind TEXT NOT NULL, data TEXT, expires INTEGER NOT NULL)",
  "CREATE TABLE IF NOT EXISTS web_cai(k TEXT PRIMARY KEY, v TEXT NOT NULL)",
];
const ready = new WeakSet();
async function init(db) {
  await initRemote(db);
  if (ready.has(db)) return;
  await db.batch(SCHEMA.map((s) => db.prepare(s)));
  ready.add(db);
}

const q = (env, sql, ...a) => env.DB.prepare(sql).bind(...a);
const setting = async (env, k) => { const r = await q(env, "SELECT v FROM web_cai WHERE k = ?", k).first(); return r ? r.v : ""; };
const failsOf = async (env, who, since) => Number((await q(env, "SELECT COUNT(*) AS n FROM fail WHERE who = ? AND at > ?", who, since).first()).n);
const note = (env, who) => q(env, "INSERT INTO fail(who, at) VALUES(?, ?)", who, now(env)).run();

const HEADERS = {
  "cache-control": "no-store",
  "x-robots-tag": "noindex, nofollow",
  "x-content-type-options": "nosniff",
  "referrer-policy": "no-referrer",
  "x-frame-options": "DENY",
  "content-security-policy": "default-src 'none'; script-src 'self'; style-src 'unsafe-inline'; connect-src 'self'; media-src blob:; base-uri 'none'; form-action 'none'; frame-ancestors 'none'",
};
const text = (s, type) => new Response(s, { headers: { ...HEADERS, "content-type": type + "; charset=utf-8" } });
const page = (script) => text('<!doctype html><html lang="vi"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1"><meta name="robots" content="noindex"><title>Đăng nhập</title><style>' +
  CSS + '</style></head><body><div id="app"></div><script src="/quan-tri/' + script + '"></script></body></html>', "text/html");

const cookie = (value, seconds) => COOKIE + "=" + value + "; Path=/; Max-Age=" + seconds + "; HttpOnly; Secure; SameSite=Strict";

/** Băm của phiên đang dùng, hoặc null. */
async function session(request, env) {
  const m = new RegExp("(?:^|; )" + COOKIE + "=([0-9a-f]{64})").exec(request.headers.get("cookie") || "");
  if (!m) return null;
  const h = await sha256Hex(m[1]), t = now(env);
  const s = await q(env, "SELECT at, seen FROM web_phien WHERE hash = ?", h).first();
  if (!s || s.seen < t - W.idleMin * MIN || s.at < t - W.maxHour * 60 * MIN) return null;
  await q(env, "UPDATE web_phien SET seen = ? WHERE hash = ?", t, h).run();
  return h;
}

async function login(request, env) {
  const o = await body(request, 2048);
  const t = now(env);
  const ip = "web:" + (await sha256Hex(request.headers.get("cf-connecting-ip") || "")).slice(0, 16);
  if ((await failsOf(env, ip, t - 15 * MIN)) >= W.ipFails || (await failsOf(env, "web", t - 60 * MIN)) >= W.allFails) return err(429, "Nhập sai nhiều lần, thử lại sau");
  const code = typeof o.mk === "string" ? o.mk.trim().slice(0, 200) : "";
  const right = await checkMaster(env, code);
  if (right === null) return err(503, "Chưa đặt mật khẩu");
  if (o.id !== "admin" || !right) {
    await note(env, ip);
    await note(env, "web");
    return err(403, "Tên hoặc mật khẩu không đúng");
  }
  const token = randomHex(32);
  await env.DB.batch([
    q(env, "DELETE FROM web_phien WHERE at < ? OR seen < ?", t - W.maxHour * 60 * MIN, t - W.idleMin * MIN),
    q(env, "INSERT INTO web_phien(hash, at, seen) VALUES(?, ?, ?)", await sha256Hex(token), t, t),
    q(env, "DELETE FROM fail WHERE who = ?", ip),
  ]);
  const r = json({ ok: true });
  r.headers.set("set-cookie", cookie(token, W.maxHour * 3600));
  return r;
}

async function savePassword(env, pw) {
  const salt = randomHex(16);
  await q(env, "INSERT OR REPLACE INTO web_mk(k, salt, hash, at) VALUES(1, ?, ?, ?)", salt, await sha256Hex(salt + pw), now(env)).run();
}
const newPassword = (v) => (typeof v === "string" && v.trim().length >= W.minPassword && v.trim().length <= 200 ? v.trim() : null);

async function send(env, to, subject, lines) {
  if (!env.EMAIL || !to) return "no-mail";
  try {
    await env.EMAIL.send({ from: env.MAIL_FROM || FROM, to, subject, text: lines.join("\n") });
    return "ok";
  } catch (e) {
    return String((e && (e.code || e.message)) || "lỗi");
  }
}

/** Chặn bấm liên tục: cách nhau vài phút và có trần mỗi ngày. */
async function mayMail(env, who) {
  const t = now(env);
  if ((await failsOf(env, who, t - W.mailGapMin * MIN)) > 0 || (await failsOf(env, who, t - 86400000)) >= W.mailPerDay) return false;
  await note(env, who);
  return true;
}

async function makeLink(env, kind, data) {
  const token = randomHex(32), t = now(env);
  await env.DB.batch([
    q(env, "DELETE FROM web_link WHERE kind = ? OR expires < ?", kind, t),
    q(env, "INSERT INTO web_link(hash, kind, data, expires) VALUES(?, ?, ?, ?)", await sha256Hex(token), kind, data, t + W.linkMin * MIN),
  ]);
  return token;
}
async function useLink(env, kind, token) {
  if (typeof token !== "string" || !/^[0-9a-f]{64}$/.test(token)) return null;
  const h = await sha256Hex(token);
  const l = await q(env, "SELECT data FROM web_link WHERE hash = ? AND kind = ? AND expires >= ?", h, kind, now(env)).first();
  if (l) await q(env, "DELETE FROM web_link WHERE hash = ?", h).run();
  return l;
}

/** Quên mật khẩu: luôn trả lời như nhau, người lạ không biết có email hay không. */
async function forgot(env) {
  const to = await setting(env, "email");
  if (to && (await mayMail(env, "mail:quen"))) {
    const token = await makeLink(env, "mk", null);
    await send(env, to, "Đặt lại mật khẩu quản trị", [
      "Có người vừa bấm Quên mật khẩu ở trang quản trị.",
      "Đường dẫn đặt mật khẩu mới, dùng một lần, hết hạn sau " + W.linkMin + " phút:",
      (env.WEB_URL || SITE) + "#mk=" + token,
      "Không phải bạn bấm thì bỏ qua thư này, mật khẩu không đổi.",
    ]);
  }
  return json({ ok: true });
}

async function reset(request, env) {
  const o = await body(request, 2048);
  const pw = newPassword(o.moi);
  if (!pw) return err(400, "Mật khẩu mới cần ít nhất " + W.minPassword + " ký tự");
  if (!(await useLink(env, "mk", o.token))) return err(403, "Đường dẫn đã dùng hoặc đã hết hạn");
  await savePassword(env, pw);
  await q(env, "DELETE FROM web_phien").run();
  return json({ ok: true });
}

async function changePassword(request, env, phien) {
  const o = await body(request, 2048);
  if (!(await checkMaster(env, typeof o.cu === "string" ? o.cu.trim() : ""))) {
    await note(env, "web");
    return err(403, "Mật khẩu đang dùng không đúng");
  }
  const pw = newPassword(o.moi);
  if (!pw) return err(400, "Mật khẩu mới cần ít nhất " + W.minPassword + " ký tự");
  await savePassword(env, pw);
  await env.DB.batch([q(env, "DELETE FROM web_phien WHERE hash <> ?", phien), q(env, "DELETE FROM web_link")]);
  await send(env, await setting(env, "email"), "Mật khẩu quản trị vừa được đổi", ["Mật khẩu của trang quản trị (cũng là mật khẩu máy chủ trên Bell Remote) vừa được đổi.", "Không phải bạn đổi thì bấm Quên mật khẩu ở " + (env.WEB_URL || SITE)]);
  return json({ ok: true });
}

/** Email mới chỉ có hiệu lực khi bấm đường dẫn gửi tới chính nó. */
async function changeEmail(request, env) {
  const o = await body(request, 2048);
  if (!(await checkMaster(env, typeof o.mk === "string" ? o.mk.trim() : ""))) {
    await note(env, "web");
    return err(403, "Mật khẩu đang dùng không đúng");
  }
  const to = typeof o.email === "string" ? o.email.trim() : "";
  if (!EMAIL.test(to)) return err(400, "Email không đúng dạng");
  if (!(await mayMail(env, "mail:doi"))) return err(429, "Vừa gửi thư, chờ vài phút rồi thử lại");
  const token = await makeLink(env, "email", to);
  const sent = await send(env, to, "Xác nhận email khôi phục", [
    "Bấm đường dẫn này để dùng địa chỉ của bạn làm email khôi phục trang quản trị. Hết hạn sau " + W.linkMin + " phút:",
    (env.WEB_URL || SITE) + "#email=" + token,
  ]);
  if (sent === "ok") return json({ sent: true });
  await q(env, "DELETE FROM fail WHERE who = 'mail:doi'").run();
  // Gói miễn phí chỉ gửi được tới địa chỉ đã xác nhận với Cloudflare: thêm địa chỉ để Cloudflare gửi thư xác nhận.
  if (await addDestination(env, to)) return json({ sent: false, verify: true });
  return json({ sent: false, manual: true });
}

async function addDestination(env, email) {
  if (!env.CF_EMAIL_TOKEN || !env.CF_ACCOUNT_ID) return false;
  try {
    const r = await (env.CF_FETCH || fetch)("https://api.cloudflare.com/client/v4/accounts/" + env.CF_ACCOUNT_ID + "/email/routing/addresses", {
      method: "POST",
      headers: { authorization: "Bearer " + env.CF_EMAIL_TOKEN, "content-type": "application/json" },
      body: JSON.stringify({ email }),
    });
    return r.ok;
  } catch (_) {
    return false;
  }
}

async function confirmEmail(request, env) {
  const o = await body(request, 2048);
  const l = await useLink(env, "email", o.token);
  if (!l) return err(403, "Đường dẫn đã dùng hoặc đã hết hạn");
  const old = await setting(env, "email");
  await q(env, "INSERT OR REPLACE INTO web_cai(k, v) VALUES('email', ?)", l.data).run();
  if (old && old !== l.data) await send(env, old, "Email khôi phục vừa được đổi", ["Trang quản trị từ nay gửi thư khôi phục tới: " + l.data, "Không phải bạn đổi thì đăng nhập " + (env.WEB_URL || SITE) + " và đổi mật khẩu ngay."]);
  return json({ ok: true });
}

// ───────── Kho âm thanh chung ─────────

async function library(env) {
  const o = await env.BUCKET.get("audio/list.json");
  return o ? JSON.parse(await new Response(o.body).text()) : { groups: [] };
}

const RESERVED_GROUPS = new Set(["bells", "own", "kin"]);
const HHMM = /^([01]?\d|2[0-3]):[0-5]\d$/;

function slugify(s) {
  return String(s || "").replace(/đ/g, "d").replace(/Đ/g, "D").normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "").toLowerCase().replace(/[^a-z0-9]+/g, "-").replace(/^-+|-+$/g, "").slice(0, 40);
}

async function saveLibrary(env, list) {
  const before = await env.BUCKET.get("audio/list.json");
  if (before) await env.BUCKET.put("audio/list.truoc.json", await new Response(before.body).text(), { httpMetadata: { contentType: "application/json" } });
  await env.BUCKET.put("audio/list.json", JSON.stringify(list, null, 2), { httpMetadata: { contentType: "application/json", cacheControl: "no-cache" } });
}

/** Thêm một bài vào nhóm đang có. Không ghi đè bài cũ; giữ một bản list.json trước khi sửa. */
async function addSong(request, env, url, group, file) {
  if (!GROUP.test(group) || !SONG.test(file)) return err(400, "Tên nhóm hoặc tên file lạ");
  const n = Number(request.headers.get("content-length"));
  if (!Number.isFinite(n) || n <= 0) return err(411, "Thiếu Content-Length");
  if (n > W.song) return err(413, "File quá lớn");
  const list = await library(env);
  const g = (list.groups || []).find((x) => x.id === group);
  if (!g) return err(404, "Không có nhóm này");
  const key = "audio/" + group + "/" + file;
  if ((list.groups || []).some((x) => (x.items || []).some((i) => i.key === key)) || (await env.BUCKET.head(key))) return err(409, "Đã có file tên này, đổi tên file rồi tải lại");
  const o = await env.BUCKET.put(key, request.body, { httpMetadata: { contentType: file.endsWith(".m4a") ? "audio/mp4" : "audio/mpeg" } });
  const ms = Math.max(0, Math.round(Number(url.searchParams.get("ms")) || 0));
  const s = Math.round(ms / 1000), two = (x) => String(x).padStart(2, "0");
  const duration = s ? (s >= 3600 ? Math.floor(s / 3600) + ":" + two(Math.floor(s / 60) % 60) : Math.floor(s / 60)) + ":" + two(s % 60) : null;
  g.items = g.items || [];
  const item = { order: g.items.reduce((m, i) => Math.max(m, Number(i.order) || 0), 0) + 1, title: clean(url.searchParams.get("title"), 120) || file.replace(/\.[^.]+$/, ""), key, size_bytes: o.size, duration };
  if (url.searchParams.get("enc") === "1") item.encrypted = true;
  g.items.push(item);
  await saveLibrary(env, list);
  return json({ key, encrypted: !!item.encrypted });
}

/** Đợt 2: tạo nhóm nhạc mới trong audio/list.json. */
async function createGroup(request, env) {
  const o = await body(request, 2048);
  const name = clean(o.name, 60);
  if (!name) return err(400, "Chưa đặt tên nhóm");
  const id = typeof o.id === "string" && o.id.trim() ? o.id.trim().toLowerCase() : slugify(name);
  if (!GROUP.test(id) || RESERVED_GROUPS.has(id)) return err(400, "Mã nhóm không hợp lệ");
  const list = await library(env);
  list.groups = list.groups || [];
  if (list.groups.some((g) => g.id === id)) return err(409, "Đã có nhóm này");
  list.groups.push({ id, name, items: [] });
  await saveLibrary(env, list);
  return json({ id, name });
}

async function renameGroup(request, env, id) {
  if (!GROUP.test(id)) return err(400, "Mã nhóm không hợp lệ");
  const o = await body(request, 2048);
  const name = clean(o.name, 60);
  if (!name) return err(400, "Chưa đặt tên nhóm");
  const list = await library(env);
  const g = (list.groups || []).find((x) => x.id === id);
  if (!g) return err(404, "Không có nhóm này");
  g.name = name;
  await saveLibrary(env, list);
  return json({ id, name });
}

/** Đợt 2: bật/tắt mã hóa khi tải về hoặc đổi tên một bài trong audio/list.json. */
async function updateSongItem(request, env) {
  const o = await body(request, 4096);
  const key = typeof o.key === "string" ? o.key.trim() : "";
  if (!key) return err(400, "Thiếu mã bài");
  const list = await library(env);
  let found = null;
  for (const g of list.groups || []) {
    for (const it of g.items || []) if (it.key === key) { found = it; break; }
    if (found) break;
  }
  if (!found) return err(404, "Không thấy bài này");
  if (typeof o.encrypted === "boolean") {
    if (o.encrypted) found.encrypted = true;
    else delete found.encrypted;
  }
  if (typeof o.title === "string") {
    const t = clean(o.title, 120);
    if (t) found.title = t;
  }
  await saveLibrary(env, list);
  return json({ ok: true, key, encrypted: !!found.encrypted, title: found.title });
}

// ───────── Lịch mẫu từ xa (Đợt 2) ─────────

const PRESETS_KEY = "presets/chuong_mau.json";

async function getPresets(env) {
  const o = await env.BUCKET.get(PRESETS_KEY);
  if (!o) return json({ exists: false, catalog: null });
  return json({ exists: true, catalog: JSON.parse(await new Response(o.body).text()) });
}

async function putPresets(request, env) {
  const o = await body(request, 2 * 1024 * 1024);
  if (!Array.isArray(o.chuongTrinh) || o.chuongTrinh.length === 0) return err(400, "Danh sách mẫu khóa trống");
  const seen = new Set();
  for (const t of o.chuongTrinh) {
    if (!t || typeof t.id !== "string" || !GROUP.test(t.id) || seen.has(t.id)) return err(400, "Mã mẫu khóa không hợp lệ hoặc trùng");
    seen.add(t.id);
    if (!clean(t.ten, 80)) return err(400, "Mẫu khóa thiếu tên");
    if (!Array.isArray(t.ngay) || t.ngay.length === 0 || t.ngay.length > 60) return err(400, "Số ngày của mẫu không hợp lệ");
    for (const d of t.ngay) {
      if (!d || !Array.isArray(d.chuong)) return err(400, "Ngày thiếu danh sách chuông");
      for (const b of d.chuong) {
        if (!Array.isArray(b) || b.length < 3 || !HHMM.test(String(b[0]))) return err(400, "Giờ chuông không đúng định dạng HH:MM");
      }
    }
  }
  let oldVer = 7;
  const before = await env.BUCKET.get(PRESETS_KEY);
  if (before) {
    const raw = await new Response(before.body).text();
    try { oldVer = Math.max(oldVer, Number(JSON.parse(raw).phienBan) || 7); } catch (_) {}
    await env.BUCKET.put("presets/chuong_mau.truoc.json", raw, { httpMetadata: { contentType: "application/json" } });
  }
  o.phienBan = Math.max(oldVer, Number(o.phienBan) || 7) + 1;
  o.loai = o.loai || "chuong-trinh-chuong-mau";
  await env.BUCKET.put(PRESETS_KEY, JSON.stringify(o, null, 2), { httpMetadata: { contentType: "application/json", cacheControl: "no-cache" } });
  return json({ ok: true, phienBan: o.phienBan });
}

/** p là phần sau "quan-tri". */
export async function web(request, env, ctx, p) {
  if (!env.DB) return err(503, "Chưa gắn cơ sở dữ liệu");
  try {
    await init(env.DB);
    const m = request.method, url = new URL(request.url);
    const [a, b, c] = p;
    if (m === "GET" && p.length === 0) return page((await session(request, env)) ? "app.js" : "login.js");
    if (m === "GET" && a === "login.js") return text(loginJs(), "text/javascript");
    if (m === "GET" && a === "app.js") return (await session(request, env)) ? text(appJs(), "text/javascript") : text("location.reload()", "text/javascript");
    if (a !== "api") return err(404, "Không có");
    // Lệnh ghi phải đến từ chính trang này.
    if (m !== "GET" && request.headers.get("origin") !== url.origin) return err(403, "Sai nguồn gọi");
    if (m === "POST" && p.length === 2) {
      if (b === "login") return await login(request, env);
      if (b === "quen") return await forgot(env);
      if (b === "datlai") return await reset(request, env);
      if (b === "xacnhan") return await confirmEmail(request, env);
    }
    const phien = await session(request, env);
    if (!phien) return err(401, "Hết phiên, đăng nhập lại");
    if (b === "toi" && m === "GET") return json({ email: await setting(env, "email"), doi: !!env.EMAIL, mk: !!(await q(env, "SELECT 1 AS x FROM web_mk").first()) });
    if (b === "ra" && m === "POST") {
      await q(env, "DELETE FROM web_phien WHERE hash = ?", phien).run();
      const r = json({ ok: true });
      r.headers.set("set-cookie", cookie("", 0));
      return r;
    }
    if (b === "doimk" && m === "POST") return await changePassword(request, env, phien);
    if (b === "email" && m === "POST") return await changeEmail(request, env);
    if (b === "kho" && m === "GET" && p.length === 2) return json(await library(env));
    if (b === "kho" && c === "nhom" && m === "POST" && p.length === 3) return await createGroup(request, env);
    if (b === "kho" && c === "nhom" && m === "PATCH" && p.length === 4) return await renameGroup(request, env, p[3]);
    if (b === "kho" && c === "item" && m === "PATCH" && p.length === 3) return await updateSongItem(request, env);
    if (b === "kho" && m === "PUT" && p.length === 4) return await addSong(request, env, url, c, p[3]);
    if (b === "mau" && p.length === 2) {
      if (m === "GET") return await getPresets(env);
      if (m === "PUT") return await putPresets(request, env);
    }
    const actor = { ...env, ACTOR: "web" };
    if (b === "dk" && (c === "devices" || c === "gone")) return await remote(request, actor, ctx, p.slice(2), async () => false);
    if (b === "khoa") return await khoa(request, actor, ctx, ["chu", ...p.slice(2)]);
    return err(404, "Không có");
  } catch (x) {
    return err(x.status || 500, x.status ? x.message : "Lỗi máy chủ");
  }
}
