/**
 * Worker "vipassana-bell-web": trang giới thiệu bell.nguyenanhviet.ap.vn.
 *  - /, /en, /a/...         trang tiếng Việt, tiếng Anh và ảnh, đọc từ R2 dưới web/
 *  - /tai/vipassana-bell    APK Vipassana Bell mới nhất (apk/latest.json)
 *  - /tai/bell-remote       APK Bell Remote mới nhất (apk/remote/latest.json)
 * Bản dựng chính thức ghi latest.json sau khi đã tải APK lên, nên link tải tự đổi theo, không phải sửa trang.
 * Chỉ đọc bucket. Đường nào không có ở trên thì trả 404, không lộ file khác trong bucket.
 */
const APPS = {
  bell: { prefix: "apk/", name: /^VipassanaBell-[0-9A-Za-z.\-]{1,40}\.apk$/ },
  remote: { prefix: "apk/remote/", name: /^BellRemote-[0-9A-Za-z.\-]{1,40}\.apk$/ },
};
const DOWNLOADS = { "/tai/vipassana-bell": "bell", "/tai/bell-remote": "remote" };
const PAGES = { "/": ["web/index.html", "Bản mới nhất", "vi"], "/en": ["web/en.html", "Latest version", "en"] };
const TYPES = { css: "text/css; charset=utf-8", webp: "image/webp", png: "image/png", svg: "image/svg+xml", woff2: "font/woff2" };
const ASSET = /^\/a\/[a-z0-9\-]{1,40}\.(webp|png|svg|woff2|css)$/;

async function latest(env, app) {
  const o = await env.BUCKET.get(APPS[app].prefix + "latest.json");
  if (!o) return null;
  try {
    const j = await o.json();
    if (!APPS[app].name.test(j.file)) return null;
    return { key: APPS[app].prefix + j.file, file: j.file, version: String(j.versionName), size: Number(j.size), date: o.uploaded };
  } catch {
    return null;
  }
}

/** Ví dụ: "Bản 1.6a · 13,2 MB · 25/12/2026" (giờ Việt Nam). */
export function label(v, lang) {
  const d = new Date(v.date.getTime() + 7 * 3600e3);
  const two = (n) => String(n).padStart(2, "0");
  const mb = (v.size / 1e6).toFixed(1);
  if (lang === "en") {
    const month = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"][d.getUTCMonth()];
    return "Version " + v.version + " · " + mb + " MB · " + d.getUTCDate() + " " + month + " " + d.getUTCFullYear();
  }
  return "Bản " + v.version + " · " + mb.replace(".", ",") + " MB · " + two(d.getUTCDate()) + "/" + two(d.getUTCMonth() + 1) + "/" + d.getUTCFullYear();
}

const escapeHtml = (s) => s.replace(/[&<>"']/g, (c) => "&#" + c.charCodeAt(0) + ";");

function text(status, message) {
  return new Response(message, { status, headers: { "Content-Type": "text/plain; charset=utf-8", "Cache-Control": "no-store" } });
}

async function page(env, [key, blank, lang]) {
  const [o, bell, remote] = await Promise.all([env.BUCKET.get(key), latest(env, "bell"), latest(env, "remote")]);
  if (!o) return text(503, "Trang đang được cập nhật, thử lại sau ít phút.");
  let html = await o.text();
  for (const [id, v] of [["bell", bell], ["remote", remote]]) {
    if (v) html = html.replaceAll('data-ban="' + id + '">' + blank + "<", () => 'data-ban="' + id + '">' + escapeHtml(label(v, lang)) + "<");
  }
  return new Response(html, {
    headers: { "Content-Type": "text/html; charset=utf-8", "Cache-Control": "no-cache", "X-Content-Type-Options": "nosniff" },
  });
}

async function download(request, env, app) {
  const v = await latest(env, app);
  const h = v && (await env.BUCKET.head(v.key));
  if (!h) return text(503, "Chưa tải được lúc này, thử lại sau ít phút.");
  const headers = new Headers({
    "Content-Type": "application/vnd.android.package-archive",
    "Content-Disposition": 'attachment; filename="' + v.file + '"',
    "Cache-Control": "no-store",
    "Accept-Ranges": "bytes",
    ETag: h.httpEtag,
  });
  if (request.method === "HEAD") {
    headers.set("Content-Length", String(h.size));
    return new Response(null, { headers });
  }
  // Tải tiếp khi rớt mạng: chỉ nhận dạng "bytes=a-b" hoặc "bytes=a-", và chỉ khi vẫn là đúng file đang tải dở.
  const m = /^bytes=(\d+)-(\d*)$/.exec(request.headers.get("Range") || "");
  const same = !request.headers.get("If-Range") || request.headers.get("If-Range") === h.httpEtag;
  if (m && same) {
    const from = Number(m[1]);
    const to = Math.min(m[2] ? Number(m[2]) : h.size - 1, h.size - 1);
    if (from > to) return new Response(null, { status: 416, headers: { "Content-Range": "bytes */" + h.size } });
    const part = await env.BUCKET.get(v.key, { range: { offset: from, length: to - from + 1 } });
    if (!part) return text(503, "Chưa tải được lúc này, thử lại sau ít phút.");
    headers.set("Content-Range", "bytes " + from + "-" + to + "/" + h.size);
    headers.set("Content-Length", String(to - from + 1));
    return new Response(part.body, { status: 206, headers });
  }
  const o = await env.BUCKET.get(v.key);
  if (!o) return text(503, "Chưa tải được lúc này, thử lại sau ít phút.");
  headers.set("Content-Length", String(o.size));
  return new Response(o.body, { headers });
}

export default {
  async fetch(request, env) {
    if (request.method !== "GET" && request.method !== "HEAD") return text(405, "Không hỗ trợ");
    const path = new URL(request.url).pathname;
    if (Object.hasOwn(PAGES, path)) return page(env, PAGES[path]);
    if (path === "/en/") return Response.redirect(new URL("/en", request.url).toString(), 301);
    if (Object.hasOwn(DOWNLOADS, path)) return download(request, env, DOWNLOADS[path]);
    const a = ASSET.exec(path);
    if (a) {
      const o = await env.BUCKET.get("web" + path);
      if (o) return new Response(o.body, { headers: { "Content-Type": TYPES[a[1]], "Cache-Control": a[1] === "css" ? "no-cache" : "public, max-age=86400", ETag: o.httpEtag } });
    }
    return text(404, "Không có trang này");
  },
};
