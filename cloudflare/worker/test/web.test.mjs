import { test } from "node:test";
import assert from "node:assert/strict";
import worker from "../src/index.js";
import { appJs, loginJs } from "../src/web_app.js";
import { call, MASTER, setup } from "./gia.mjs";

const HOST = "https://api.test";
async function web(e, method, path, { cookie, body, raw, origin = HOST, ip = "1.1.1.1" } = {}) {
  const h = new Headers({ "cf-connecting-ip": ip });
  if (origin) h.set("origin", origin);
  if (cookie) h.set("cookie", cookie);
  const b = raw !== undefined ? raw : body !== undefined ? JSON.stringify(body) : undefined;
  if (b !== undefined) h.set("content-length", String(typeof b === "string" ? new TextEncoder().encode(b).length : b.length));
  const r = await worker.fetch(new Request(HOST + "/quan-tri" + path, { method, headers: h, body: b }), e, {});
  const text = await r.text();
  let j = null;
  try { j = JSON.parse(text); } catch (_) {}
  return { status: r.status, j, text, headers: r.headers };
}
async function login(e, mk = MASTER) {
  const r = await web(e, "POST", "/api/login", { body: { id: "admin", mk } });
  return { ...r, cookie: (r.headers.get("set-cookie") || "").split(";")[0] };
}
async function withMail() {
  const s = await setup();
  const mails = [];
  s.e.EMAIL = { async send(m) { mails.push(m); } };
  s.e.WEB_URL = HOST + "/quan-tri";
  return { ...s, mails };
}
const linkIn = (mail, k) => new RegExp("#" + k + "=([0-9a-f]{64})").exec(mail.text)[1];

test("trang: chưa đăng nhập không có mã quản trị; mã trang chạy được", async () => {
  const { e } = await setup();
  const r = await web(e, "GET", "");
  assert.equal(r.status, 200);
  assert.match(r.text, /login\.js/);
  assert.doesNotMatch(r.text, /Vipassana|chuông/i);
  assert.match(r.headers.get("content-security-policy"), /default-src 'none'/);
  assert.doesNotMatch((await web(e, "GET", "/app.js")).text, /Máy chuông/);
  new Function(loginJs());
  new Function(appJs());
  const c = (await login(e)).cookie;
  assert.match((await web(e, "GET", "", { cookie: c })).text, /app\.js/);
  assert.match((await web(e, "GET", "/app.js", { cookie: c })).text, /Máy chuông/);
});

test("đăng nhập: sai thì khóa theo địa chỉ, sai nguồn gọi bị chặn, hết hạn và đăng xuất", async () => {
  const { e, clock } = await setup();
  assert.equal((await web(e, "POST", "/api/login", { body: { id: "admin", mk: MASTER }, origin: "https://ke-xau.test" })).status, 403);
  for (let i = 0; i < 5; i++) assert.equal((await login(e, "sai")).status, 403);
  assert.equal((await login(e)).status, 429);
  clock.t += 16 * 60000;
  const ok = await login(e);
  assert.equal(ok.status, 200);
  assert.match(ok.headers.get("set-cookie"), /HttpOnly; Secure; SameSite=Strict/);
  assert.equal((await web(e, "GET", "/api/toi", { cookie: ok.cookie })).status, 200);
  clock.t += 31 * 60000;
  assert.equal((await web(e, "GET", "/api/toi", { cookie: ok.cookie })).status, 401);
  const c = (await login(e)).cookie;
  assert.equal((await web(e, "POST", "/api/ra", { cookie: c, body: {} })).status, 200);
  assert.equal((await web(e, "GET", "/api/toi", { cookie: c })).status, 401);
});

test("điều khiển máy: xem, đánh chuông, gửi lịch; máy chủ trên điện thoại giữ nguyên quyền", async () => {
  const { e, bell, master } = await setup();
  const c = (await login(e)).cookie;
  const list = await web(e, "GET", "/api/dk/devices", { cookie: c });
  assert.equal(list.status, 200);
  assert.equal(list.j.items.length, 2);
  const sent = await web(e, "POST", "/api/dk/devices/" + bell.id + "/commands", { cookie: c, body: { type: "ring", body: { uri: "raw:bell_3" } } });
  assert.equal(sent.status, 200, sent.text);
  const got = await call(e, "GET", "bell/commands", { dev: bell });
  assert.equal(got.j.items[0].type, "ring");
  await call(e, "POST", "bell/commands/" + sent.j.id, { dev: bell, body: { ok: true, result: {} } });
  assert.equal((await web(e, "GET", "/api/dk/devices/" + bell.id + "/commands/" + sent.j.id, { cookie: c })).j.state, "done");
  assert.equal((await call(e, "GET", "devices", { dev: master })).j.master, true);
  assert.equal((await web(e, "GET", "/api/dk/devices", {})).status, 401);
  assert.equal((await web(e, "POST", "/api/dk/master/activate", { cookie: c, body: {} })).status, 404);
  assert.equal((await web(e, "GET", "/api/khoa/may", { cookie: c })).status, 200);
});

test("đổi mật khẩu trên web thì Bell Remote cũng dùng mật khẩu mới", async () => {
  const { e, other } = await setup();
  const c = (await login(e)).cookie;
  assert.equal((await web(e, "POST", "/api/doimk", { cookie: c, body: { cu: "sai", moi: "mat-khau-moi-dai" } })).status, 403);
  assert.equal((await web(e, "POST", "/api/doimk", { cookie: c, body: { cu: MASTER, moi: "ngan" } })).status, 400);
  assert.equal((await web(e, "POST", "/api/doimk", { cookie: c, body: { cu: MASTER, moi: "mat-khau-moi-dai" } })).status, 200);
  assert.equal((await login(e)).status, 403);
  assert.equal((await login(e, "mat-khau-moi-dai")).status, 200);
  assert.equal((await call(e, "POST", "master/activate", { dev: other, body: { code: MASTER } })).status, 403);
  assert.equal((await call(e, "POST", "master/activate", { dev: other, body: { code: "mat-khau-moi-dai" } })).status, 200);
});

test("email khôi phục và quên mật khẩu: đường dẫn dùng một lần, hết hạn sau 15 phút", async () => {
  const { e, clock, mails } = await withMail();
  assert.equal((await web(e, "POST", "/api/quen", { body: {} })).status, 200);
  assert.equal(mails.length, 0);
  const c = (await login(e)).cookie;
  assert.equal((await web(e, "POST", "/api/email", { cookie: c, body: { email: "a@b.vn", mk: "sai" } })).status, 403);
  assert.equal((await web(e, "POST", "/api/email", { cookie: c, body: { email: "a@b.vn", mk: MASTER } })).j.sent, true);
  assert.equal((await web(e, "GET", "/api/toi", { cookie: c })).j.email, "");
  assert.equal((await web(e, "POST", "/api/xacnhan", { body: { token: linkIn(mails[0], "email") } })).status, 200);
  assert.equal((await web(e, "GET", "/api/toi", { cookie: c })).j.email, "a@b.vn");
  await web(e, "POST", "/api/quen", { body: {} });
  await web(e, "POST", "/api/quen", { body: {} });
  assert.equal(mails.length, 2);
  const token = linkIn(mails[1], "mk");
  clock.t += 16 * 60000;
  assert.equal((await web(e, "POST", "/api/datlai", { body: { token, moi: "mat-khau-moi-dai" } })).status, 403);
  await web(e, "POST", "/api/quen", { body: {} });
  const t2 = linkIn(mails[2], "mk");
  assert.equal((await web(e, "POST", "/api/datlai", { body: { token: t2, moi: "mat-khau-moi-dai" } })).status, 200);
  assert.equal((await web(e, "POST", "/api/datlai", { body: { token: t2, moi: "mat-khau-khac-nua" } })).status, 403);
  assert.equal((await web(e, "GET", "/api/toi", { cookie: c })).status, 401);
  assert.equal((await login(e, "mat-khau-moi-dai")).status, 200);
});

test("tải bài vào nhóm đang có: thêm vào list.json, không ghi đè", async () => {
  const { e } = await setup();
  await e.BUCKET.put("audio/list.json", JSON.stringify({ groups: [{ id: "dohas", name: "Dohas", items: [{ order: 3, title: "Cu", key: "audio/dohas/Cu.mp3" }] }] }));
  const c = (await login(e)).cookie;
  const up = (name, group = "dohas") => web(e, "PUT", "/api/kho/" + group + "/" + encodeURIComponent(name) + "?title=B%C3%A0i%20m%E1%BB%9Bi&ms=65000", { cookie: c, raw: new Uint8Array(10) });
  assert.equal((await up("Moi.mp3")).status, 200);
  assert.equal((await up("Moi.mp3")).status, 409);
  assert.equal((await up("Cu.mp3")).status, 409);
  assert.equal((await up("Moi.mp3", "khong-co")).status, 404);
  assert.equal((await up("../x.mp3")).status, 400);
  const list = (await web(e, "GET", "/api/kho", { cookie: c })).j;
  assert.deepEqual(list.groups[0].items[1], { order: 4, title: "Bài mới", key: "audio/dohas/Moi.mp3", size_bytes: 10, duration: "1:05" });
  assert.equal((await e.BUCKET.head("audio/list.truoc.json")) !== null, true);
});

test("tạo khóa giữ kín và tải bài vào khóa", async () => {
  const { e } = await setup();
  const c = (await login(e)).cookie;
  const made = await web(e, "POST", "/api/khoa/khoa", { cookie: c, body: { name: "Khóa thử", days: 1 } });
  assert.equal(made.status, 200, made.text);
  const id = (await web(e, "GET", "/api/khoa/khoa", { cookie: c })).j.items[0].id;
  e.KHOA = e.BUCKET;
  const up = await web(e, "PUT", "/api/khoa/khoa/" + id + "/bai/Bai.mp3?title=Bai&ms=1000", { cookie: c, raw: new Uint8Array(8) });
  assert.equal(up.status, 200, up.text);
});

test("tên miền admin mở thẳng trang quản trị ở gốc", async () => {
  const { e } = await setup();
  const c = (await login(e)).cookie;
  const r = await worker.fetch(new Request("https://admin.test/", { headers: { cookie: c } }), e, {});
  assert.match(await r.text(), /app\.js/);
  assert.equal((await worker.fetch(new Request("https://api.test/"), e, {})).status, 404);
});

test("đợt 2: tạo nhóm nhạc, đổi tên nhóm, đánh dấu mã hóa khi tải về", async () => {
  const { e } = await setup();
  await e.BUCKET.put("audio/list.json", JSON.stringify({ groups: [{ id: "dohas", name: "Dohas", items: [{ order: 1, title: "Cu", key: "audio/dohas/Cu.mp3" }] }] }));
  const c = (await login(e)).cookie;
  assert.equal((await web(e, "POST", "/api/kho/nhom", { cookie: c, body: { name: "" } })).status, 400);
  assert.equal((await web(e, "POST", "/api/kho/nhom", { cookie: c, body: { name: "Chuông", id: "bells" } })).status, 400);
  const made = await web(e, "POST", "/api/kho/nhom", { cookie: c, body: { name: "Thiền tối" } });
  assert.equal(made.status, 200, made.text);
  assert.equal(made.j.id, "thien-toi");
  assert.equal((await web(e, "POST", "/api/kho/nhom", { cookie: c, body: { name: "Thiền tối" } })).status, 409);
  assert.equal((await web(e, "PATCH", "/api/kho/nhom/thien-toi", { cookie: c, body: { name: "Thiền buổi tối" } })).status, 200);
  const up = await web(e, "PUT", "/api/kho/thien-toi/Bai1.mp3?title=Bai%201&ms=12000&enc=1", { cookie: c, raw: new Uint8Array(12) });
  assert.equal(up.status, 200, up.text);
  assert.equal(up.j.encrypted, true);
  const tog = await web(e, "PATCH", "/api/kho/item", { cookie: c, body: { key: "audio/dohas/Cu.mp3", encrypted: true, title: "Bài cũ" } });
  assert.equal(tog.status, 200, tog.text);
  assert.equal(tog.j.encrypted, true);
  assert.equal(tog.j.title, "Bài cũ");
  const off = await web(e, "PATCH", "/api/kho/item", { cookie: c, body: { key: "audio/dohas/Cu.mp3", encrypted: false } });
  assert.equal(off.status, 200);
  assert.equal(off.j.encrypted, false);
  const list = (await web(e, "GET", "/api/kho", { cookie: c })).j;
  assert.equal(list.groups.length, 2);
  assert.equal(list.groups[1].name, "Thiền buổi tối");
  assert.equal(list.groups[1].items[0].encrypted, true);
  assert.equal("encrypted" in list.groups[0].items[0], false);
});

test("đợt 2: lịch mẫu từ xa (đọc, kiểm tra lỗi, tăng phiên bản, giữ bản trước)", async () => {
  const { e } = await setup();
  const c = (await login(e)).cookie;
  assert.equal((await web(e, "GET", "/api/mau", { cookie: c })).j.exists, false);
  assert.equal((await web(e, "PUT", "/api/mau", { cookie: c, body: { chuongTrinh: [] } })).status, 400);
  assert.equal((await web(e, "PUT", "/api/mau", { cookie: c, body: { chuongTrinh: [{ id: "k1", ten: "K1", dungChoKhoaThien: true, ngay: [{ ten: "N1", nhan: "", chuong: [["25:00", "Sai", "3"]] }] }] } })).status, 400);
  const sample = { phienBan: 7, khoAmThanh: {}, danhSachDoiTheoNgay: {}, chuongTrinh: [{ id: "ngay-thuong", ten: "Ngày thường", dungChoKhoaThien: false, ngay: [{ ten: "Ngày 1", nhan: "", chuong: [["04:00", "Thức dậy", "3"]] }] }] };
  const s1 = await web(e, "PUT", "/api/mau", { cookie: c, body: sample });
  assert.equal(s1.status, 200, s1.text);
  assert.equal(s1.j.phienBan, 8);
  const got = await web(e, "GET", "/api/mau", { cookie: c });
  assert.equal(got.j.exists, true);
  assert.equal(got.j.catalog.phienBan, 8);
  const s2 = await web(e, "PUT", "/api/mau", { cookie: c, body: sample });
  assert.equal(s2.status, 200);
  assert.equal(s2.j.phienBan, 9);
  assert.equal((await e.BUCKET.head("presets/chuong_mau.truoc.json")) !== null, true);
});

