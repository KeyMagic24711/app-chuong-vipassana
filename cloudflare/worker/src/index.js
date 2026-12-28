/**
 * Worker "vipassana-bell-api" (bản 1.3, Bước 5 trong ban-giao/KE-HOACH-v1.3.md).
 * Chạy ở https://api.nguyenanhviet.ap.vn, gắn bucket R2 "vipassana-bell-data" (binding BUCKET).
 *
 * Việc được làm:
 *  - Sao lưu trên cloud của Quản trị (Q5, Q11): nhạc tự thêm đẩy từng bài vào audio/own/<sha256>.<đuôi>;
 *    bản sao lưu (.zip không kèm nhạc) vào default-program/, giữ 7 bản mới nhất.
 *  - Bản dựng đưa APK và latest.json lên apk/ (bản chính thức) hoặc apk/test/ (bản thử) (Q8, Q9).
 * Khóa: Worker chỉ giữ SHA-256 của 2 khóa (biến PROGRAM_KEY_SHA256, APK_KEY_SHA256), không giữ khóa thật.
 *  - Bản 1.4: điều khiển từ xa dưới /v1/remote/ (remote.js, D1 binding DB); kênh APK Bell Remote apk/remote/ và apk/remote/test/.
 * Mọi đường khác trả 404. Đọc công khai âm thanh và APK vẫn đi thẳng R2 (audio.nguyenanhviet.ap.vn, r2.dev).
 */

import { web } from "./web.js";
import { khoApp, khoTick } from "./kho.js";
import { khoa, khoaTick } from "./khoa.js";
import { remote, tick } from "./remote.js";

export const LIMITS = {
  ownMusic: 95 * 1024 * 1024, // Cloudflare gói miễn phí nhận tối đa 100 MB mỗi lần gửi; chừa phần đầu thư
  backup: 5 * 1024 * 1024,
  apk: 60 * 1024 * 1024,
  keep: 7,
  // Rà soát 17/12/2026, mục 4 (anh chốt): khóa đẩy nằm trong APK công khai nên đặt trần để người lạ không đẩy rác tới mức tốn tiền.
  ownTotal: 2 * 1024 * 1024 * 1024, // tổng dung lượng nhạc tự thêm trên cloud (audio/own/)
  ownPerHour: 60, // số bài nhạc tự thêm mới mỗi giờ
  backupsPerHour: 10, // số bản sao lưu mỗi giờ
};

/** Sổ đếm lần đẩy trong 1 giờ qua (một file nhỏ trên R2, chỉ ghi giờ đẩy). */
const RATE_KEY = "meta/rate.json";
const HOUR = 3600 * 1000;

async function readRate(env, now) {
  let r = {};
  try {
    const o = await env.BUCKET.get(RATE_KEY);
    if (o) r = JSON.parse(await new Response(o.body).text());
  } catch (_) {}
  const keep = (a) => (Array.isArray(a) ? a.filter((t) => Number.isFinite(t) && t > now - HOUR && t <= now) : []);
  return { own: keep(r.own), backups: keep(r.backups) };
}

async function noteRate(env, kind, now) {
  const r = await readRate(env, now);
  r[kind].push(now);
  await env.BUCKET.put(RATE_KEY, JSON.stringify(r), { httpMetadata: { contentType: "application/json" } });
}

/** Còn bao nhiêu phút nữa thì lần đẩy cũ nhất trong giờ hết tính. */
const waitMinutes = (list, now) => Math.max(1, Math.ceil((Math.min(...list) + HOUR - now) / 60000));

/** Tổng dung lượng các bài nhạc tự thêm đang có trên cloud. */
async function ownTotal(env) {
  let total = 0, cursor;
  do {
    const l = await env.BUCKET.list({ prefix: "audio/own/", cursor });
    for (const o of l.objects) total += o.size || 0;
    cursor = l.truncated ? l.cursor : undefined;
  } while (cursor);
  return total;
}

const OWN_NAME = /^[0-9a-f]{64}\.(mp3|m4a|aac|ogg|oga|opus|wav|flac|amr|3gp|mp4|wma|webm|mid|midi)$/;
const APK_NAME = /^VipassanaBell-[0-9A-Za-z.\-]{1,40}\.apk$/;
const REMOTE_APK_NAME = /^BellRemote-[0-9A-Za-z.\-]{1,40}\.apk$/;
const BACKUP_ID = /^\d{8}-\d{6}-[0-9a-f]{4}$/;

const json = (o, status = 200) =>
  new Response(JSON.stringify(o), { status, headers: { "content-type": "application/json; charset=utf-8", "cache-control": "no-store" } });
const err = (status, message) => json({ error: message }, status);

const hex = (buf) => [...new Uint8Array(buf)].map((b) => b.toString(16).padStart(2, "0")).join("");
async function sha256Hex(text) {
  return hex(await crypto.subtle.digest("SHA-256", new TextEncoder().encode(text)));
}
function sameText(a, b) {
  if (typeof a !== "string" || typeof b !== "string" || a.length !== b.length) return false;
  let d = 0;
  for (let i = 0; i < a.length; i++) d |= a.charCodeAt(i) ^ b.charCodeAt(i);
  return d === 0;
}

/** Vai trò của khóa gửi kèm (Authorization: Bearer <khóa>): "program", "apk" hoặc null. */
export async function role(request, env) {
  const h = request.headers.get("authorization") || "";
  if (!h.startsWith("Bearer ")) return null;
  const key = h.slice(7).trim();
  if (!key) return null;
  const sum = await sha256Hex(key);
  if (env.PROGRAM_KEY_SHA256 && sameText(sum, env.PROGRAM_KEY_SHA256.toLowerCase())) return "program";
  if (env.APK_KEY_SHA256 && sameText(sum, env.APK_KEY_SHA256.toLowerCase())) return "apk";
  return null;
}

function length(request) {
  const n = Number(request.headers.get("content-length"));
  return Number.isFinite(n) && n >= 0 ? n : -1;
}

// ───────── Đọc file .zip (chỉ cần data.json; file do app tạo bằng ZipOutputStream) ─────────

/** Danh sách mục trong .zip theo thư mục trung tâm. Lỗi dạng file thì ném lỗi. */
export function zipEntries(bytes) {
  const v = new DataView(bytes.buffer, bytes.byteOffset, bytes.byteLength);
  let eocd = -1;
  for (let i = bytes.length - 22; i >= Math.max(0, bytes.length - 22 - 65535); i--) {
    if (v.getUint32(i, true) === 0x06054b50) { eocd = i; break; }
  }
  if (eocd < 0) throw new Error("không phải file .zip");
  const count = v.getUint16(eocd + 10, true);
  let p = v.getUint32(eocd + 16, true);
  const out = [];
  for (let n = 0; n < count; n++) {
    if (p + 46 > bytes.length || v.getUint32(p, true) !== 0x02014b50) throw new Error("file .zip hỏng");
    const method = v.getUint16(p + 10, true);
    const compSize = v.getUint32(p + 20, true);
    const size = v.getUint32(p + 24, true);
    const nameLen = v.getUint16(p + 28, true);
    const extraLen = v.getUint16(p + 30, true);
    const commentLen = v.getUint16(p + 32, true);
    const local = v.getUint32(p + 42, true);
    const name = new TextDecoder().decode(bytes.subarray(p + 46, p + 46 + nameLen));
    out.push({ name, method, compSize, size, local });
    p += 46 + nameLen + extraLen + commentLen;
  }
  return out;
}

export async function zipRead(bytes, e) {
  const v = new DataView(bytes.buffer, bytes.byteOffset, bytes.byteLength);
  if (e.local + 30 > bytes.length || v.getUint32(e.local, true) !== 0x04034b50) throw new Error("file .zip hỏng");
  const start = e.local + 30 + v.getUint16(e.local + 26, true) + v.getUint16(e.local + 28, true);
  const raw = bytes.subarray(start, start + e.compSize);
  if (e.method === 0) return raw;
  if (e.method !== 8) throw new Error("file .zip nén kiểu lạ");
  const ds = new Response(raw).body.pipeThrough(new DecompressionStream("deflate-raw"));
  return new Uint8Array(await new Response(ds).arrayBuffer());
}

/** Kiểm file sao lưu cloud; trả tóm tắt và các bài audio/own/ mà bản này dùng. */
export async function inspectBackup(bytes) {
  let entries;
  try {
    entries = zipEntries(bytes);
  } catch (e) {
    throw new Error("Không phải file sao lưu: " + e.message);
  }
  if (entries.some((e) => e.name.startsWith("nhac/"))) throw new Error("Bản sao lưu cloud không được kèm nhạc (Q11)");
  const d = entries.find((e) => e.name === "data.json");
  if (!d) throw new Error("Không phải file sao lưu: thiếu data.json");
  if (d.size > 4 * LIMITS.backup) throw new Error("data.json quá lớn");
  let data;
  try {
    data = JSON.parse(new TextDecoder().decode(await zipRead(bytes, d)));
  } catch (e) {
    throw new Error("data.json hỏng");
  }
  if (!Number.isInteger(data.schema) || data.schema < 7) throw new Error("File sao lưu của bản app cũ (cần bản 1.3 trở lên)");
  if (!Array.isArray(data.program) || !Array.isArray(data.bell)) throw new Error("File sao lưu thiếu dữ liệu chương trình chuông");
  const rings = Array.isArray(data.ringtone) ? data.ringtone : [];
  const own = [...new Set(rings.map((r) => r && r.remoteKey).filter((k) => typeof k === "string" && k.startsWith("audio/own/")))];
  for (const k of own) if (!OWN_NAME.test(k.slice("audio/own/".length))) throw new Error("Tên bài nhạc lạ: " + k);
  return {
    app: typeof data.app === "string" ? data.app.slice(0, 40) : "",
    programs: data.program.filter((p) => p && p.runOf == null && p.forDay == null).length,
    bells: data.bell.length,
    runs: Array.isArray(data.course_run) ? data.course_run.length : 0,
    own,
  };
}

function backupItem(o) {
  const m = o.customMetadata || {};
  return {
    id: o.key.slice("default-program/".length, -".zip".length),
    at: Number(m.at) || 0,
    device: m.device || "",
    app: m.app || "",
    size: o.size,
    programs: Number(m.programs) || 0,
    bells: Number(m.bells) || 0,
    runs: Number(m.runs) || 0,
    own: Number(m.own) || 0,
  };
}

async function listBackups(env) {
  const l = await env.BUCKET.list({ prefix: "default-program/", include: ["customMetadata"] });
  return l.objects
    .filter((o) => o.key.endsWith(".zip") && BACKUP_ID.test(o.key.slice(16, -4)))
    .map(backupItem)
    .sort((a, b) => (b.id > a.id ? 1 : b.id < a.id ? -1 : 0));
}

function idFor(now) {
  const t = new Date(now).toISOString(); // 2026-12-17T09:30:05.123Z (giờ UTC)
  const rnd = hex(crypto.getRandomValues(new Uint8Array(2)));
  return t.slice(0, 10).replaceAll("-", "") + "-" + t.slice(11, 19).replaceAll(":", "") + "-" + rnd;
}

// ───────── Các đường ─────────

async function putOwn(request, env, name) {
  if (!OWN_NAME.test(name)) return err(400, "Tên bài phải là <sha256>.<đuôi nhạc>");
  const n = length(request);
  if (n < 0) return err(411, "Thiếu Content-Length");
  if (n > LIMITS.ownMusic) return err(413, "Bài nhạc quá 95 MB");
  const key = "audio/own/" + name;
  const old = await env.BUCKET.head(key);
  if (old) return json({ key, size: old.size, existed: true });
  const now = Date.now();
  const rate = await readRate(env, now);
  if (rate.own.length >= LIMITS.ownPerHour)
    return err(429, "Đã đẩy " + LIMITS.ownPerHour + " bài nhạc trong 1 giờ qua. Đợi khoảng " + waitMinutes(rate.own, now) + " phút rồi đẩy tiếp (bài đã lên cloud không phải đẩy lại).");
  if ((await ownTotal(env)) + n > LIMITS.ownTotal)
    return err(413, "Nhạc tự thêm trên cloud đã gần đủ 2 GB nên không nhận thêm bài này. Báo người quản lý app để dọn bớt.");
  try {
    const o = await env.BUCKET.put(key, request.body, {
      sha256: name.slice(0, 64),
      httpMetadata: { contentType: request.headers.get("content-type") || "application/octet-stream" },
    });
    await noteRate(env, "own", now);
    return json({ key, size: o.size, existed: false });
  } catch (e) {
    return err(400, "Nội dung không khớp mã băm trong tên (file hỏng khi gửi?)");
  }
}

async function putBackup(request, env) {
  const n = length(request);
  if (n > LIMITS.backup) return err(413, "File sao lưu quá 5 MB");
  const rate = await readRate(env, Date.now());
  if (rate.backups.length >= LIMITS.backupsPerHour)
    return err(429, "Đã đẩy " + LIMITS.backupsPerHour + " bản sao lưu trong 1 giờ qua. Đợi khoảng " + waitMinutes(rate.backups, Date.now()) + " phút rồi đẩy lại.");
  const bytes = new Uint8Array(await request.arrayBuffer());
  if (bytes.length > LIMITS.backup) return err(413, "File sao lưu quá 5 MB");
  let info;
  try {
    info = await inspectBackup(bytes);
  } catch (e) {
    return err(400, e.message);
  }
  for (const k of info.own) if (!(await env.BUCKET.head(k))) return err(409, "Thiếu bài nhạc trên cloud: " + k);
  let device = "";
  try {
    device = decodeURIComponent(request.headers.get("x-device") || "");
  } catch (_) {}
  device = device.replace(/[\u0000-\u001f]/g, "").slice(0, 60);
  const now = Date.now();
  const id = idFor(now);
  const meta = { at: String(now), device, app: info.app, programs: String(info.programs), bells: String(info.bells), runs: String(info.runs), own: String(info.own.length) };
  await env.BUCKET.put("default-program/" + id + ".zip", bytes, { httpMetadata: { contentType: "application/zip" }, customMetadata: meta });
  await noteRate(env, "backups", now);
  const all = await listBackups(env);
  const removed = all.slice(LIMITS.keep).map((b) => b.id);
  for (const r of removed) await env.BUCKET.delete("default-program/" + r + ".zip");
  return json({ item: all.find((b) => b.id === id), removed });
}

async function putApk(request, env, channel, file) {
  const CH = { release: "apk/", test: "apk/test/", remote: "apk/remote/", "remote-test": "apk/remote/test/" };
  const prefix = Object.prototype.hasOwnProperty.call(CH, channel) ? CH[channel] : null;
  if (!prefix) return err(404, "Kênh phải là release, test, remote hoặc remote-test");
  const NAME = channel.startsWith("remote") ? REMOTE_APK_NAME : APK_NAME;
  const nameHint = channel.startsWith("remote") ? "BellRemote" : "VipassanaBell";
  const n = length(request);
  if (file === "latest.json") {
    if (n > 64 * 1024) return err(413, "latest.json quá lớn");
    const text = await request.text();
    let o;
    try {
      o = JSON.parse(text);
    } catch (_) {
      return err(400, "latest.json hỏng");
    }
    if (!Number.isInteger(o.versionCode) || typeof o.versionName !== "string" || !NAME.test(o.file || "") ||
        !/^[0-9a-f]{64}$/.test(o.sha256 || "") || !Number.isInteger(o.size) || o.size <= 0)
      return err(400, "latest.json thiếu versionCode, versionName, file, sha256 hoặc size");
    if (!(await env.BUCKET.head(prefix + o.file))) return err(409, "Chưa có file APK " + o.file + " trên kênh này");
    await env.BUCKET.put(prefix + "latest.json", text, { httpMetadata: { contentType: "application/json", cacheControl: "no-cache" } });
    return json({ key: prefix + "latest.json" });
  }
  if (!NAME.test(file)) return err(400, "Tên APK phải là " + nameHint + "-<phiên bản>.apk");
  if (n < 0) return err(411, "Thiếu Content-Length");
  if (n > LIMITS.apk) return err(413, "APK quá lớn");
  const o = await env.BUCKET.put(prefix + file, request.body, { httpMetadata: { contentType: "application/vnd.android.package-archive" } });
  return json({ key: prefix + file, size: o.size });
}

export default {
  async fetch(request, env, ctx) {
    const url = new URL(request.url);
    const p = url.pathname.split("/").filter(Boolean).map((s) => {
      try { return decodeURIComponent(s); } catch (_) { return "\u0000"; }
    });
    const m = request.method;
    // Tên miền admin.… mở thẳng trang quản trị ở gốc.
    if (p.length === 0 && url.hostname.startsWith("admin.")) return web(request, env, ctx, []);
    if (p[0] === "quan-tri") return web(request, env, ctx, p.slice(1));
    if (p[0] !== "v1") return err(404, "Không có");
    const [, a, b, c] = p;

    if (m === "GET" && a === "ping" && p.length === 2) return json({ ok: true });
    if (m === "GET" && a === "auth" && p.length === 2) {
      const r = await role(request, env);
      return r ? json({ role: r }) : err(401, "Khóa không đúng");
    }
    if (a === "own" && p.length === 3) {
      if (m === "GET" || m === "HEAD") {
        if (!OWN_NAME.test(b)) return err(400, "Tên bài lạ");
        const o = await env.BUCKET.head("audio/own/" + b);
        return o ? json({ exists: true, size: o.size }) : err(404, "Chưa có");
      }
      if (m === "PUT") {
        if ((await role(request, env)) !== "program") return err(401, "Khóa không đúng");
        return putOwn(request, env, b);
      }
    }
    if (a === "backups") {
      if (m === "GET" && p.length === 2) return json({ items: await listBackups(env) });
      if (m === "GET" && p.length === 3) {
        if (!BACKUP_ID.test(b)) return err(404, "Không có");
        const o = await env.BUCKET.get("default-program/" + b + ".zip");
        if (!o) return err(404, "Không có");
        return new Response(o.body, { headers: { "content-type": "application/zip", "content-length": String(o.size), "cache-control": "no-store" } });
      }
      if (m === "PUT" && p.length === 2) {
        if ((await role(request, env)) !== "program") return err(401, "Khóa không đúng");
        return putBackup(request, env);
      }
    }
    if (a === "khoa") return khoa(request, env, ctx, p.slice(2));
    if (a === "kho" && p.length > 2) return khoApp(request, env, p.slice(2));
    if (a === "remote") return remote(request, env, ctx, p.slice(2), async (r, e) => (await role(r, e)) === "apk");
    if (a === "apk" && m === "PUT" && p.length === 4) {
      if ((await role(request, env)) !== "apk") return err(401, "Khóa không đúng");
      return putApk(request, env, b, c);
    }
    return err(404, "Không có");
  },

  /** Cron Trigger mỗi 15 phút (bản 1.6). */
  async scheduled(event, env, ctx) {
    await tick(env, ctx);
    await khoaTick(env);
    await khoTick(env);
  },
};
