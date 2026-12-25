import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import worker from "../src/index.js";

const EN = readFileSync(new URL("../public/en.html", import.meta.url), "utf8");
const HTML = readFileSync(new URL("../public/index.html", import.meta.url), "utf8");
function bucket(files) {
  const hit = (k) => files[k] === undefined ? null : { size: Buffer.byteLength(files[k]), httpEtag: '"' + k + '"', uploaded: new Date("2026-12-25T20:00:00Z") };
  return {
    files,
    async head(k) { return hit(k); },
    async get(k, o) {
      const h = hit(k); if (!h) return null;
      const s = o?.range ? files[k].slice(o.range.offset, o.range.offset + o.range.length) : files[k];
      return { ...h, body: s, text: async () => s, json: async () => JSON.parse(s) };
    },
  };
}
const files = () => ({
  "web/index.html": HTML, "web/en.html": EN, "web/a/qr.svg": "<svg/>", "secret.json": "x",
  "apk/latest.json": JSON.stringify({ versionName: "1.6a", file: "VipassanaBell-1.6a.apk", size: 13198781 }), "apk/VipassanaBell-1.6a.apk": "0123456789",
  "apk/remote/latest.json": JSON.stringify({ versionName: "1.6a", file: "BellRemote-1.6a.apk", size: 13489002 }), "apk/remote/BellRemote-1.6a.apk": "remote",
});
const call = (b, path, init) => worker.fetch(new Request("https://x" + path, init), { BUCKET: b });

test("trang ghi số bản đang phát hành, ngày theo giờ Việt Nam", async () => {
  const t = await (await call(bucket(files()), "/")).text();
  assert.equal(t.split("Bản 1.6a · 13,2 MB · 26/12/2026").length - 1, 2);
  assert.equal(t.split("Bản 1.6a · 13,5 MB · 26/12/2026").length - 1, 2);
});
test("link tải giữ nguyên, ra bản mới thì trả file mới", async () => {
  const b = bucket(files());
  let r = await call(b, "/tai/vipassana-bell");
  assert.match(r.headers.get("Content-Disposition"), /VipassanaBell-1\.6a\.apk/);
  b.files["apk/VipassanaBell-1.6b.apk"] = "moi";
  b.files["apk/latest.json"] = JSON.stringify({ versionName: "1.6b", file: "VipassanaBell-1.6b.apk", size: 3 });
  r = await call(b, "/tai/vipassana-bell");
  assert.match(r.headers.get("Content-Disposition"), /VipassanaBell-1\.6b\.apk/);
  assert.equal(await r.text(), "moi");
  assert.equal(await (await call(b, "/tai/bell-remote")).text(), "remote");
});
test("tải tiếp, HEAD, ngoài khoảng", async () => {
  const b = bucket(files());
  let r = await call(b, "/tai/vipassana-bell", { headers: { Range: "bytes=4-" } });
  assert.equal(r.status, 206); assert.equal(r.headers.get("Content-Range"), "bytes 4-9/10"); assert.equal(await r.text(), "456789");
  r = await call(b, "/tai/vipassana-bell", { headers: { Range: "bytes=4-", "If-Range": '"cu"' } });
  assert.equal(r.status, 200);
  assert.equal((await call(b, "/tai/vipassana-bell", { headers: { Range: "bytes=99-" } })).status, 416);
  assert.equal((await call(b, "/tai/vipassana-bell", { method: "HEAD" })).headers.get("Content-Length"), "10");
});
test("không lộ file khác, latest.json hỏng thì báo lỗi, trang vẫn mở", async () => {
  const b = bucket(files());
  for (const p of ["/secret.json", "/a/../secret.json", "/apk/latest.json", "/a/x.json", "/toString"]) assert.equal((await call(b, p)).status, 404);
  assert.equal((await call(b, "/", { method: "POST" })).status, 405);
  b.files["apk/latest.json"] = JSON.stringify({ file: "../secret.json" });
  assert.equal((await call(b, "/tai/vipassana-bell")).status, 503);
  assert.match(await (await call(b, "/")).text(), /data-ban="bell">Bản mới nhất</);
});
test("trang tiếng Anh", async () => {
  const b = bucket(files());
  const t = await (await call(b, "/en")).text();
  assert.equal(t.split("Version 1.6a · 13.2 MB · 26 Dec 2026").length - 1, 2);
  assert.equal(t.split("Version 1.6a · 13.5 MB · 26 Dec 2026").length - 1, 2);
  assert.equal((await call(b, "/en/")).status, 301);
});
test("hai trang cùng khung, mọi file được gọi đều có", () => {
  const tags = (h) => h.match(/<[a-z0-9]+/g).filter((t) => !["<a", "<b"].includes(t)).join();
  assert.equal(tags(EN), tags(HTML));
  for (const h of [HTML, EN]) for (const m of h.matchAll(/(?:src|href)="(a\/[^"]+)"/g)) readFileSync(new URL("../public/" + m[1], import.meta.url));
});
