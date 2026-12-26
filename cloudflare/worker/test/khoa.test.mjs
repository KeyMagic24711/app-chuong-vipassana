// Test phần hướng dẫn khóa thiền (/v1/khoa/) và phần mới của điều khiển từ xa bản 1.6. Chạy: node --test cloudflare/worker/test/*.test.mjs
import { test } from "node:test";
import assert from "node:assert/strict";
import { createHash } from "node:crypto";
import worker from "../src/index.js";
import { K, cleanLich, khoaTick, shortCode } from "../src/khoa.js";
import { EMULATOR, R, TTL, tick } from "../src/remote.js";
import { FakeBucket, FakeD1, call, makeEnv, pair, reg, setup } from "./gia.mjs";

const sha = (b) => createHash("sha256").update(b).digest("hex");
const H1 = sha("may-1|vn.chuongthien.app"), H2 = sha("may-1|vn.vipassanabell.remote");

async function kcall(e, method, path, { h, dev, body, headers = {} } = {}) {
  const hd = new Headers(headers);
  if (h) hd.set("authorization", "Khoa " + h);
  if (dev) hd.set("authorization", "Device " + dev.id + "." + dev.key);
  let b;
  if (body !== undefined) { b = body instanceof Uint8Array ? body : JSON.stringify(body); hd.set("content-length", String(b instanceof Uint8Array ? b.length : new TextEncoder().encode(b).length)); }
  const r = await worker.fetch(new Request("https://api.test/v1/khoa/" + path, { method, headers: hd, body: b }), e, {});
  const raw = new Uint8Array(await r.arrayBuffer());
  let j = null;
  try { j = JSON.parse(new TextDecoder().decode(raw)); } catch (_) {}
  return { status: r.status, j, raw, headers: r.headers };
}

/** Máy chủ có một khóa hai bài, app chuông H1 và Bell Remote H2 đã báo mã. */
async function khoaSetup() {
  const s = await setup();
  s.e.KHOA = new FakeBucket();
  const kh = (await kcall(s.e, "POST", "chu/khoa", { dev: s.master, body: { name: "Khóa thử", days: 1 } })).j;
  const up = async (file, text) => (await kcall(s.e, "PUT", "chu/khoa/" + kh.id + "/bai/" + encodeURIComponent(file) + "?title=" + encodeURIComponent("Bài " + text) + "&ms=60000", { dev: s.master, body: new TextEncoder().encode(text) })).j;
  const b1 = await up("D01_0900_mot.mp3", "0123456789"), b2 = await up("D01_1000 hai.mp3", "abc");
  await kcall(s.e, "PUT", "chu/khoa/" + kh.id, { dev: s.master, body: { lich: [[{ t: "10:00", b: b2.id }, { t: "09:00", b: b1.id }]] } });
  const hello = (h, kind = "bell") => kcall(s.e, "POST", "hello", { h, body: { kind, model: "Máy thử", app: "1.6a", token: "ktok-" + h.slice(0, 4) } });
  await hello(H1); await hello(H2, "remote");
  const apps = async () => (await kcall(s.e, "GET", "chu/app", { dev: s.master })).j.items;
  const idOf = async (h) => (await apps()).find((a) => a.code === shortCode(h)).id;
  const cap = async (h, l = [kh.id]) => (await kcall(s.e, "PUT", "chu/app/" + (await idOf(h)) + "/quyen", { dev: s.master, body: { khoa: l } })).j;
  /** App đang chờ mã như thời 1.6a đến 1.6c: có quyền, chưa kích hoạt, mã do máy chủ tạo bằng đường cũ. */
  const cho = async (h) => {
    await cap(h);
    const id = await idOf(h);
    await s.e.DB.prepare("UPDATE k_app SET active = 0 WHERE id = ?").bind(id).run();
    return (await kcall(s.e, "POST", "chu/app/" + id + "/ma", { dev: s.master })).j.ma;
  };
  return { ...s, kh, b1, b2, hello, apps, idOf, cap, cho };
}

test("khóa: chưa được cấp thì chỉ biết none, không mở được gì; mã 4 ký tự khớp app", async () => {
  const s = await khoaSetup();
  assert.deepEqual((await s.hello(H1)).j, { state: "none" });
  assert.equal((await kcall(s.e, "POST", "activate", { h: H1, body: { ma: "123456" } })).status, 404);
  assert.equal((await kcall(s.e, "GET", "bai/" + s.b1.id, { h: H1 })).status, 404);
  assert.equal((await kcall(s.e, "PUT", "lich/" + s.kh.id, { h: H1, body: { lich: [[]] } })).status, 404);
  assert.equal((await kcall(s.e, "POST", "hello", { body: { kind: "bell" } })).status, 401);
  assert.equal((await kcall(s.e, "POST", "hello", { h: H1, body: { kind: "la" } })).status, 400);
  assert.match(shortCode(H1), /^[A-HJKMNP-Z2-9]{4}$/);
  const l = await s.apps();
  assert.deepEqual(l.map((a) => a.kind).sort(), ["bell", "remote"], "hai app trên cùng điện thoại là hai mục");
  assert.equal(JSON.stringify(l).includes(H1), false, "không trả lại khóa của app");
});

test("1.6d: cấp là dùng được ngay, không còn mã; cài lại vẫn còn quyền; thu hồi rồi cấp lại dùng được liền", async () => {
  const s = await khoaSetup();
  for (const [h, kind] of [[H1, "bell"], [H2, "remote"]]) {
    s.fcm.sent.length = 0;
    assert.deepEqual(await s.cap(h), { khoa: [s.kh.id], ma: null });
    assert.ok(s.fcm.sent.some((x) => x.t === "khoa" && x.token === "ktok-" + h.slice(0, 4)), "máy đó được báo ngay");
    const on = await s.hello(h, kind);
    assert.equal(on.j.state, "on");
    assert.equal(on.j.khoa[0].name, "Khóa thử");
    assert.deepEqual(on.j.khoa[0].lich[0].map((x) => x.t), ["09:00", "10:00"]);
    assert.equal(on.j.khoa[0].mine, null);
    if (kind === "bell") assert.deepEqual((await s.hello(H2, "remote")).j, { state: "none" }, "quyền cấp riêng từng app");
    // App cũ đang mở màn nhập mã: gõ gì cũng vào.
    assert.equal((await kcall(s.e, "POST", "activate", { h, body: { ma: "123456" } })).j.state, "on");
    assert.equal((await kcall(s.e, "POST", "chu/app/" + (await s.idOf(h)) + "/ma", { dev: s.master })).status, 409, "app chủ cũ xin mã thì báo đã dùng được");
    await s.cap(h, []);
    assert.deepEqual((await s.hello(h, kind)).j, { state: "none" });
    assert.equal((await kcall(s.e, "GET", "bai/" + s.b1.id, { h })).status, 404, "thu hồi thì không tải được nữa");
    await s.cap(h);
    assert.equal((await s.hello(h, kind)).j.state, "on");
  }
});

test("1.6d: app đang chờ mã từ bản trước được chuyển sang dùng được", async () => {
  const s = await khoaSetup();
  await s.cho(H1);
  assert.deepEqual((await s.hello(H1)).j, { state: "wait" });
  // Worker khởi động lại: cùng dữ liệu, đối tượng khác.
  const db = new FakeD1(); db.db = s.e.DB.db; s.e.DB = db;
  assert.equal((await s.hello(H1)).j.state, "on");
  assert.deepEqual((await s.hello(H2, "remote")).j, { state: "none" });
});

test("đường kích hoạt cũ: sai mã 5 lần thì khóa 15 phút, tạo mã khác thì nhập được ngay", async () => {
  const s = await khoaSetup();
  const go = (h, ma) => kcall(s.e, "POST", "activate", { h, body: { ma } });
  const ma = await s.cho(H2);
  assert.match(ma, /^\d{6}$/);
  const bad = ma === "000000" ? "111111" : "000000";
  for (let i = 1; i < K.fails; i++) assert.deepEqual((await go(H2, bad)).j.left, K.fails - i);
  assert.equal((await go(H2, bad)).status, 429);
  assert.equal((await go(H2, ma)).status, 429, "đang khóa thì mã đúng cũng không nhận");
  const m2 = (await kcall(s.e, "POST", "chu/app/" + (await s.idOf(H2)) + "/ma", { dev: s.master })).j.ma;
  assert.equal((await go(H2, m2.slice(0, 3) + " " + m2.slice(3))).j.state, "on");
  // Đường còn lại: chờ hết 15 phút.
  const m3 = await s.cho(H1);
  for (let i = 0; i < K.fails; i++) await go(H1, m3 === "000000" ? "111111" : "000000");
  s.clock.t += K.blockMin * 60000 + 1;
  assert.equal((await go(H1, m3)).j.state, "on");
});

test("khóa: tải bài có kiểm quyền, tải tiếp từ giữa; lịch riêng lưu trên máy chủ và không bị lịch mới đè", async () => {
  const s = await khoaSetup();
  await s.cap(H1);
  const all = await kcall(s.e, "GET", "bai/" + s.b1.id, { h: H1 });
  assert.equal(new TextDecoder().decode(all.raw), "0123456789");
  const part = await kcall(s.e, "GET", "bai/" + s.b1.id, { h: H1, headers: { range: "bytes=4-" } });
  assert.equal(part.status, 206);
  assert.equal(new TextDecoder().decode(part.raw), "456789");
  assert.equal(part.headers.get("content-range"), "bytes 4-9/10");
  const mine = [[{ t: "08:30", b: s.b1.id }]];
  assert.equal((await kcall(s.e, "PUT", "lich/" + s.kh.id, { h: H1, body: { lich: mine } })).status, 200);
  assert.equal((await kcall(s.e, "PUT", "lich/" + s.kh.id, { h: H1, body: { lich: [[{ t: "25:00", b: s.b1.id }]] } })).status, 400);
  await kcall(s.e, "PUT", "chu/khoa/" + s.kh.id, { dev: s.master, body: { lich: [[{ t: "11:00", b: s.b2.id }]] } });
  let k = (await s.hello(H1)).j.khoa[0];
  assert.deepEqual(k.mine, mine);
  assert.equal(k.lich[0][0].t, "11:00");
  await kcall(s.e, "DELETE", "lich/" + s.kh.id, { h: H1 });
  k = (await s.hello(H1)).j.khoa[0];
  assert.equal(k.mine, null, "đặt về mặc định");
});

test("khóa: mật khẩu vào chỉ gửi cho App chuông, chỉ máy chủ đặt được", async () => {
  const s = await khoaSetup();
  await s.cap(H1);
  await s.cap(H2);
  const vao = { salt: "aa", hash: "bb", iter: 60000 };
  for (const h of [H1, H2]) assert.equal((await kcall(s.e, "PUT", "chu/app/" + (await s.idOf(h)) + "/vao", { dev: s.master, body: { vao } })).status, 200);
  assert.deepEqual((await s.hello(H1)).j.vao, vao);
  assert.equal((await s.hello(H2, "remote")).j.vao, null);
  const id = await s.idOf(H1);
  for (const dev of [s.other, s.bell, undefined]) {
    assert.equal((await kcall(s.e, "GET", "chu/app", { dev })).status, 404);
    assert.equal((await kcall(s.e, "PUT", "chu/app/" + id + "/quyen", { dev, body: { khoa: [s.kh.id] } })).status, 404);
  }
  assert.equal((await kcall(s.e, "GET", "chu/app", { h: H1 })).status, 404);
});

test("khóa: đặt tên app, xóa app, xóa bài và xóa khóa thì file cũng mất", async () => {
  const s = await khoaSetup();
  const id = await s.idOf(H1);
  await kcall(s.e, "PATCH", "chu/app/" + id, { dev: s.master, body: { name: "Máy của chú Năm" } });
  assert.equal((await s.apps()).find((a) => a.id === id).name, "Máy của chú Năm");
  await kcall(s.e, "DELETE", "chu/app/" + id, { dev: s.master });
  assert.equal((await s.apps()).length, 1);
  assert.equal(s.e.KHOA.m.size, 2);
  await kcall(s.e, "DELETE", "chu/bai/" + s.b1.id, { dev: s.master });
  assert.equal(s.e.KHOA.m.size, 1);
  assert.equal((await kcall(s.e, "PUT", "chu/khoa/" + s.kh.id + "/bai/..%2Fx.mp3", { dev: s.master, body: new Uint8Array(3) })).status, 400);
  await kcall(s.e, "DELETE", "chu/khoa/" + s.kh.id, { dev: s.master });
  assert.equal(s.e.KHOA.m.size, 0);
  assert.deepEqual((await kcall(s.e, "GET", "chu/khoa", { dev: s.master })).j.items, []);
});

test("khóa: lọc lịch, đủ số ngày, xếp theo giờ", () => {
  const b = "0123456789abcdef";
  assert.deepEqual(cleanLich([[{ t: "10:00", b, x: 1 }, { t: "09:00", b }]], 2), [[{ t: "09:00", b }, { t: "10:00", b }], []]);
  assert.equal(cleanLich([[{ t: "9:00", b }]], 1), null);
  assert.equal(cleanLich("x", 1), null);
});

// ───────── Điều khiển từ xa bản 1.6 ─────────

test("1.6: lệnh đánh chuông hết hạn sau 15 giây; app 1.5 không gửi hạn vẫn 2 phút", async () => {
  const s = await setup();
  const send = (body) => call(s.e, "POST", "devices/" + s.bell.id + "/commands", { dev: s.master, body });
  const get = async () => (await call(s.e, "GET", "bell/commands", { dev: s.bell })).j.items;
  await send({ type: "ring", ttl: 15000 });
  s.clock.t += 9000;
  assert.deepEqual((await get()).map((c) => [c.type, c.left]), [["ring", 6000]]);
  s.clock.t += 7000;
  assert.deepEqual(await get(), []);
  await send({ type: "test_bell" });
  assert.equal((await get())[0].left, TTL.test_bell);
  await send({ type: "test_bell", ttl: 15000 });
  assert.equal((await get())[1].left, 15000);
  await send({ type: "ring", ttl: 3600000 });
  assert.equal((await get())[2].left, 15000, "app không xin dài hơn mức của máy chủ được");
});

test("1.6: Dừng hủy lệnh đánh chuông còn chờ, không đụng lệnh khác", async () => {
  const s = await setup();
  const send = (body) => call(s.e, "POST", "devices/" + s.bell.id + "/commands", { dev: s.master, body });
  const ring = (await send({ type: "ring", ttl: 15000 })).j.id;
  await send({ type: "test_bell" });
  await send({ type: "volume", body: { pct: 50 } });
  const st = await send({ type: "stop" });
  assert.equal(st.j.cancelled, 2);
  assert.deepEqual((await call(s.e, "GET", "bell/commands", { dev: s.bell })).j.items.map((c) => c.type), ["volume", "stop"]);
  assert.equal((await call(s.e, "GET", "devices/" + s.bell.id + "/commands/" + ring, { dev: s.master })).j.state, "cancelled");
  assert.equal((await call(s.e, "POST", "bell/commands/" + ring, { dev: s.bell, body: { ok: true } })).j.state, "cancelled", "máy chuông biết lệnh đã hủy");
});

test("1.6: sự kiện của máy chuông tới các Bell Remote điều khiển được, máy khác không thấy", async () => {
  const s = await setup();
  await pair(s.e, s.bell, s.other);
  const ev = (dev, after) => call(s.e, "GET", "events?after=" + after, { dev });
  const l0 = (await ev(s.other, -1)).j.last;
  s.fcm.sent.length = 0;
  assert.equal((await call(s.e, "POST", "bell/events", { dev: s.bell, body: { items: [{ type: "missed", at: 5, data: { name: "Thiền 9:00" } }, { type: "la" }] } })).j.saved, 1);
  await call(s.e, "POST", "bell/events", { dev: s.bell2, body: { items: [{ type: "battery", data: { pct: 12 } }] } });
  assert.deepEqual(s.fcm.sent.filter((x) => x.token === "tok-" + s.other.id).map((x) => x.t), ["event"]);
  assert.equal(s.fcm.sent.filter((x) => x.token === "tok-" + s.master.id).length, 2);
  s.clock.t += 1000;
  const o = (await ev(s.other, l0)).j;
  assert.deepEqual(o.items.map((x) => [x.bell, x.type, x.data.name, x.age]), [[s.bell.id, "missed", "Thiền 9:00", 1000]]);
  assert.deepEqual((await ev(s.other, o.last)).j.items, []);
  assert.equal((await ev(s.master, l0)).j.items.length, 2);
  assert.equal((await ev(s.bell, 0)).status, 403);
});

test("1.6: máy chuông chỉ được nhờ báo sắp kêu, vừa kêu khi có Bell Remote muốn", async () => {
  const s = await setup();
  const want = async () => (await call(s.e, "POST", "me", { dev: s.bell, body: {} })).j.want;
  await call(s.e, "POST", "me", { dev: s.other, body: { want: { soon: true, rang: true } } });
  assert.deepEqual(await want(), { soon: false, rang: false }, "chưa ghép thì không tính");
  await pair(s.e, s.bell, s.other);
  assert.deepEqual(await want(), { soon: true, rang: true });
  await call(s.e, "POST", "me", { dev: s.other, body: { want: { soon: false, rang: true } } });
  assert.deepEqual(await want(), { soon: false, rang: true });
});

test("1.6: máy luôn có mạng mà im quá 60 phút thì báo một lần; máy hay tắt mạng không báo", async () => {
  const s = await setup();
  const set = (id, online) => call(s.e, "PATCH", "devices/" + id, { dev: s.master, body: { online } });
  assert.equal((await set(s.bell.id, true)).status, 200);
  assert.equal((await call(s.e, "GET", "devices", { dev: s.master })).j.items.find((x) => x.id === s.bell.id).online, true);
  s.clock.t += (R.lostMin - 1) * 60000;
  assert.deepEqual(await tick(s.e), { lost: 0 });
  s.clock.t += 2 * 60000;
  assert.deepEqual(await tick(s.e), { lost: 1 });
  assert.deepEqual(await tick(s.e), { lost: 0 });
  assert.deepEqual((await call(s.e, "GET", "events?after=0", { dev: s.master })).j.items.map((x) => [x.bell, x.type]), [[s.bell.id, "lost"]]);
  await call(s.e, "POST", "me", { dev: s.bell, body: {} });
  s.clock.t += (R.lostMin + 1) * 60000;
  assert.deepEqual(await tick(s.e), { lost: 1 }, "có mạng lại rồi mất nữa thì báo lần nữa");
});

test("1.6: máy ảo của kiểm thử không hiện ở máy chủ, trừ khi đã ghép", async () => {
  const s = await setup();
  const emu = await reg(s.e, "bell", "Google sdk_gphone64_x86_64");
  const names = async () => (await call(s.e, "GET", "devices", { dev: s.master })).j.items.map((x) => x.id);
  assert.equal((await names()).includes(emu.id), false);
  await pair(s.e, emu, s.master);
  assert.equal((await names()).includes(emu.id), true);
  assert.equal(EMULATOR.test("Samsung SM-A155F"), false);
});

test("1.6: lệnh mã PIN và lệnh gỡ dọn cũ", async () => {
  const s = await setup();
  await call(s.e, "POST", "devices/" + s.bell.id + "/commands", { dev: s.master, body: { type: "pin", body: { pin: "1234" } } });
  s.clock.t += 40 * 86400000;
  assert.deepEqual((await call(s.e, "GET", "bell/commands", { dev: s.bell })).j.items.map((c) => [c.type, c.left]), [["pin", null]]);
  await tick(s.e);
  assert.equal((await call(s.e, "GET", "bell/commands", { dev: s.bell })).j.items.length, 1, "lệnh còn chờ không bị dọn");
});

test("1.6c: xóa app là xóa tạm, lấy lại nguyên quyền và lịch riêng; xóa hẳn hay quá 30 ngày thì hết", async () => {
  const s = await khoaSetup();
  await s.cap(H1);
  await kcall(s.e, "PUT", "lich/" + s.kh.id, { h: H1, body: { lich: [[{ t: "07:00", b: s.b1.id }]] } });
  const id = await s.idOf(H1), D = { dev: s.master };
  const gone = async () => (await kcall(s.e, "GET", "chu/app", D)).j.gone;
  assert.equal((await kcall(s.e, "DELETE", "chu/app/" + id + "/han", D)).status, 409);
  s.fcm.sent.length = 0;
  await kcall(s.e, "DELETE", "chu/app/" + id, D);
  assert.ok(s.fcm.sent.some((x) => x.t === "khoa"), "máy đó được báo ngay");
  assert.deepEqual((await s.hello(H1)).j, { state: "none" });
  assert.equal((await kcall(s.e, "GET", "bai/" + s.b1.id, { h: H1 })).status, 404);
  assert.equal((await s.apps()).some((a) => a.id === id), false, "vừa xóa xong, app cũ hỏi lại vì được báo thì không tính là mở app");
  assert.deepEqual((await gone()).map((x) => [x.id, x.khoa]), [[id, [s.kh.id]]]);
  assert.equal((await kcall(s.e, "PUT", "chu/app/" + id + "/quyen", { ...D, body: { khoa: [s.kh.id] } })).status, 404);
  assert.deepEqual((await kcall(s.e, "POST", "chu/app/" + id + "/lai", D)).j.khoa, [s.kh.id]);
  const back = (await s.hello(H1)).j;
  assert.equal(back.state, "on", "không cần mã mới"); assert.equal(back.khoa[0].mine[0][0].t, "07:00");
  assert.deepEqual(await gone(), []);
  // Bản 1.6d: app chờ mã mà xóa rồi lấy lại thì dùng được luôn.
  const ma2 = await s.cho(H2), id2 = await s.idOf(H2);
  await kcall(s.e, "DELETE", "chu/app/" + id2, D);
  assert.equal((await kcall(s.e, "POST", "activate", { h: H2, body: { ma: ma2 } })).status, 404);
  await kcall(s.e, "POST", "chu/app/" + id2 + "/lai", D);
  assert.equal((await s.hello(H2, "remote")).j.state, "on");
  // Xóa hẳn: app còn cài thì hiện lại như máy mới, không có quyền.
  await kcall(s.e, "DELETE", "chu/app/" + id, D);
  assert.equal((await kcall(s.e, "DELETE", "chu/app/" + id + "/han", D)).status, 200);
  assert.deepEqual(await gone(), []);
  await s.hello(H1);
  const n = (await s.apps()).find((a) => a.id === id);
  assert.deepEqual([n.khoa, n.active, n.name], [[], false, ""]);
  // Cron 30 ngày.
  await kcall(s.e, "DELETE", "chu/app/" + id2, D);
  s.clock.t += 29 * 86400000;
  assert.equal((await khoaTick(s.e)).wiped, 0);
  s.clock.t += 2 * 86400000;
  assert.equal((await khoaTick(s.e)).wiped, 1);
  assert.deepEqual(await gone(), []);
});

test("1.6c: app chuông tự đặt mật khẩu vào khi máy chủ chưa đặt; máy chủ đặt thì thay, app không đè được", async () => {
  const s = await khoaSetup();
  const v = (hash) => ({ salt: "aa", hash, iter: 60000 });
  assert.equal((await kcall(s.e, "PUT", "vao", { h: H1, body: { vao: v("tu1") } })).status, 404, "chưa có quyền thì như không có đường này");
  await s.cap(H1);
  assert.equal((await kcall(s.e, "PUT", "vao", { h: H1, body: { vao: { salt: "a" } } })).status, 400);
  assert.equal((await kcall(s.e, "PUT", "vao", { h: H1, body: { vao: v("tu1") } })).status, 200);
  assert.equal((await kcall(s.e, "PUT", "vao", { h: H1, body: { vao: v("tu2") } })).status, 200, "tự đặt lại được");
  assert.deepEqual((await s.hello(H1)).j.vao, { ...v("tu2"), tu: 1 });
  const id = await s.idOf(H1);
  const row = async () => (await s.apps()).find((a) => a.id === id);
  assert.deepEqual([(await row()).vao, (await row()).tu], [true, true]);
  await kcall(s.e, "PUT", "chu/app/" + id + "/vao", { dev: s.master, body: { vao: v("chu") } });
  const r = await kcall(s.e, "PUT", "vao", { h: H1, body: { vao: v("tu3") } });
  assert.equal(r.status, 409); assert.deepEqual(r.j.vao, v("chu"));
  assert.deepEqual([(await row()).tu, (await s.hello(H1)).j.vao], [false, v("chu")]);
});
