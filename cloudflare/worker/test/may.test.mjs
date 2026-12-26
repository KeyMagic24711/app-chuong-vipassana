// Bản 1.6d: một danh sách máy cho máy chủ (/v1/khoa/chu/may), máy hay dùng, xóa rồi hiện lại. Chạy: node --test cloudflare/worker/test/*.test.mjs
import { test } from "node:test";
import assert from "node:assert/strict";
import { createHash } from "node:crypto";
import worker from "../src/index.js";
import { K, khoaTick, shortCode } from "../src/khoa.js";
import { R, tick } from "../src/remote.js";
import { FakeBucket, call, makeEnv, pair, reg, setup } from "./gia.mjs";

const H = (s) => createHash("sha256").update(s).digest("hex");
const B1 = H("b1"), B2 = H("b2"), R1 = H("r1"), RM = H("rm");

async function k(e, method, path, { h, dev, x, body } = {}) {
  const hd = new Headers();
  if (h) hd.set("authorization", "Khoa " + h);
  if (dev) hd.set("authorization", "Device " + dev.id + "." + dev.key);
  if (x) hd.set("x-device", x.id + "." + x.key);
  const b = body === undefined ? undefined : JSON.stringify(body);
  if (b) hd.set("content-length", String(new TextEncoder().encode(b).length));
  const r = await worker.fetch(new Request("https://api.test/v1/khoa/" + path, { method, headers: hd, body: b }), e, {});
  return { status: r.status, j: await r.json().catch(() => null) };
}

/** Hai máy chuông (bell nối bằng mã máy, bell2 còn app cũ nối bằng token), một Bell Remote, và máy chủ. */
async function start() {
  const s = await setup();
  s.e.KHOA = new FakeBucket();
  const kh = (await k(s.e, "POST", "chu/khoa", { dev: s.master, body: { name: "Khóa 1 ngày", days: 1 } })).j;
  const hello = async (h, kind, model, o = {}, x) => (await k(s.e, "POST", "hello", { h, x, body: { kind, model, app: "1.6d", ...o } })).j;
  const h1 = (o = { open: true }) => hello(B1, "bell", "Máy A", o, s.bell);
  const h2 = (o = {}) => hello(B2, "bell", "Máy B", { token: "tok-" + s.bell2.id, ...o });
  await h1(); await h2();
  await hello(R1, "remote", "Người A", { open: true }, s.other);
  await hello(RM, "remote", "Máy chủ", { open: true }, s.master);
  const may = async () => (await k(s.e, "GET", "chu/may", { dev: s.master })).j;
  const of = async (h) => (await may()).items.find((m) => m.code === shortCode(h));
  const act = (method, key, tail = "", body) => k(s.e, method, "chu/may/" + key + tail, { dev: s.master, body });
  const devs = async (dev = s.master) => (await call(s.e, "GET", "devices", { dev })).j;
  const star = (id, on) => call(s.e, on ? "PUT" : "DELETE", "devices/" + id + "/sao", { dev: s.master });
  const first = (bell = "") => call(s.e, "POST", "sao", { dev: s.master, body: { bell } });
  return { ...s, kh, hello, h1, h2, may, of, act, devs, star, first };
}
const day = 86400000;

test("một danh sách: nối theo mã máy hay token, không có chính máy chủ, máy chủ khác không xem được", async () => {
  const s = await start();
  const l = await s.may();
  assert.deepEqual(l.items.map((m) => [m.model, m.kind, m.bell]).sort(), [["Máy A", "bell", s.bell.id], ["Máy B", "bell", s.bell2.id], ["Người A", "remote", null]]);
  assert.deepEqual([l.next, l.coSao], [null, false]);
  assert.equal((await k(s.e, "GET", "chu/may", { dev: s.other })).status, 404);
  assert.equal((await k(s.e, "PATCH", "chu/may/" + l.items[0].key, { dev: s.other, body: { name: "x" } })).status, 404);
  assert.equal((await s.act("PATCH", "la", "", { name: "x" })).status, 404);
  // App chuông chưa từng báo mã: vẫn có dòng, không cấp được.
  const b3 = await reg(s.e, "bell", "Máy C");
  const c = (await s.may()).items.find((m) => m.bell === b3.id);
  assert.deepEqual([c.key, c.id, c.code, c.name], [b3.id, null, "", "Máy C"]);
  // App không nối được máy nào.
  await s.hello(H("b4"), "bell", "Máy D");
  assert.equal((await s.of(H("b4"))).bell, null);
});

test("đổi tên ở đâu thì mọi chỗ cùng tên, kể cả app chủ bản cũ", async () => {
  const s = await start();
  for (const h of [B1, B2]) {
    const m = await s.of(h);
    assert.equal((await s.act("PATCH", m.key, "", { name: "Thiền đường" })).status, 200);
    assert.equal((await s.of(h)).name, "Thiền đường");
    assert.equal((await s.devs()).items.find((x) => x.id === m.bell).name, "Thiền đường");
    await k(s.e, "PATCH", "chu/app/" + m.id, { dev: s.master, body: { name: "Nhà ăn" } });
    assert.equal((await s.devs()).items.find((x) => x.id === m.bell).name, "Nhà ăn");
    await call(s.e, "PATCH", "devices/" + m.bell, { dev: s.master, body: { name: "Cổng" } });
    assert.equal((await s.of(h)).name, "Cổng");
    await s.act("PATCH", m.key, "", { name: "" });
    assert.equal((await s.of(h)).name, "", "bỏ tên thì lại theo tên điện thoại");
  }
});

test("tên đặt ở app chủ cũ trước khi nối thì sang cả hai bên", async () => {
  const s = await setup();
  s.e.KHOA = new FakeBucket();
  const b = await reg(s.e, "bell", "Máy E");
  const hi = (x) => k(s.e, "POST", "hello", { h: B1, x, body: { kind: "bell", model: "Máy E", app: "1.6c" } });
  await hi();
  const id = (await k(s.e, "GET", "chu/app", { dev: s.master })).j.items[0].id;
  await k(s.e, "PATCH", "chu/app/" + id, { dev: s.master, body: { name: "Phòng thiền" } });
  await hi(b);
  assert.equal((await call(s.e, "GET", "devices", { dev: s.master })).j.items.find((x) => x.id === b.id).name, "Phòng thiền");
});

test("xóa là xóa cả hai bên; lấy lại còn nguyên tên, sao, quyền, mật khẩu, ghép", async () => {
  const s = await start();
  await s.first(); await pair(s.e, s.bell, s.other);
  const m = await s.of(B1);
  await s.act("PATCH", m.key, "", { name: "Thiền đường" });
  await s.star(m.bell, true);
  await k(s.e, "PUT", "chu/app/" + m.id + "/vao", { dev: s.master, body: { vao: { salt: "a", hash: "b", iter: 60000 } } });
  await k(s.e, "PUT", "chu/app/" + m.id + "/quyen", { dev: s.master, body: { khoa: [s.kh.id] } });
  const was = await s.of(B1);
  assert.deepEqual([was.sao, was.vao, was.khoa, was.active], [true, true, [s.kh.id], true]);
  assert.equal((await s.act("DELETE", m.key, "/han")).status, 409);
  await s.act("DELETE", m.key);
  let l = await s.may();
  assert.equal(l.items.some((x) => x.key === m.key), false);
  assert.deepEqual(l.gone.map((x) => [x.key, x.name, x.khoa, x.sao]), [[m.key, "Thiền đường", [s.kh.id], true]]);
  assert.equal((await s.devs()).items.some((x) => x.id === m.bell), false);
  assert.equal((await s.devs(s.other)).items.length, 0);
  // Máy đó được báo rồi hỏi ngầm: vẫn là đã xóa, hết quyền.
  assert.deepEqual(await s.h1({ open: false }), { state: "none" });
  await call(s.e, "POST", "me", { dev: s.bell, body: {} });
  assert.equal(await s.of(B1), undefined);
  await s.act("POST", m.key, "/lai");
  const { seen: _a, ...back } = await s.of(B1), { seen: _b, ...old } = was;
  assert.deepEqual(back, old);
  assert.equal((await s.h1()).state, "on");
  assert.equal((await s.devs(s.other)).items.length, 1);
  assert.deepEqual((await s.may()).gone, []);
});

test("máy đã xóa mở app có mạng thì hiện lại như máy mới; quyền cũ lấy lại được trong 30 ngày", async () => {
  const s = await start();
  await s.first();
  for (const [h, hi] of [[B1, s.h1], [B2, s.h2]]) {
    const m = await s.of(h);
    await s.act("PATCH", m.key, "", { name: "Tên đã đặt" });
    await s.star(m.bell, true);
    await k(s.e, "PUT", "chu/app/" + m.id + "/quyen", { dev: s.master, body: { khoa: [s.kh.id] } });
    await s.act("DELETE", m.key);
    s.clock.t += (K.oldOpenMin + 1) * 60000;
    assert.deepEqual(await hi(), { state: "none" });
    const n = await s.of(h);
    assert.deepEqual([n.name, n.sao, n.khoa, n.active, n.cu, n.since, n.on], ["Tên đã đặt", false, [], false, [s.kh.id], s.clock.t, true]);
    assert.deepEqual((await s.may()).gone, []);
    assert.equal((await s.devs()).items.find((x) => x.id === m.bell).sao, false);
    // Xóa lần nữa rồi lấy lại vẫn ra quyền cũ.
    await s.act("DELETE", m.key);
    await s.act("POST", m.key, "/lai");
    assert.deepEqual([(await s.of(h)).khoa, (await s.of(h)).active], [[s.kh.id], true]);
  }
  // Đã hiện lại: cấp mới được liền, dấu xóa hết hẳn; quá 30 ngày cũng không bị dọn.
  const m = await s.of(B1);
  await s.act("DELETE", m.key); await s.h1();
  assert.equal((await k(s.e, "PUT", "chu/app/" + m.id + "/quyen", { dev: s.master, body: { khoa: [s.kh.id] } })).status, 200);
  assert.equal((await s.h1()).state, "on");
  await s.act("DELETE", (await s.of(B2)).key); s.clock.t += day; await s.h2();
  s.clock.t += 40 * day;
  assert.equal((await khoaTick(s.e)).wiped, 0);
  assert.deepEqual([(await s.of(B1)).khoa, (await s.of(B2)).cu], [[s.kh.id], []]);
});

test("xóa hẳn: hỏi ngầm không hiện lại ở phần điều khiển, mở app thì hiện lại như máy mới", async () => {
  const s = await start();
  const m = await s.of(B1);
  await s.act("DELETE", m.key);
  assert.equal((await s.act("DELETE", m.key, "/han")).status, 200);
  await call(s.e, "POST", "me", { dev: s.bell, body: { enabled: true } });
  assert.equal((await s.devs()).items.some((x) => x.id === s.bell.id), false);
  assert.deepEqual((await s.may()).gone, []);
  assert.equal(await s.of(B1), undefined);
  await s.h1();
  const n = await s.of(B1);
  assert.deepEqual([n.bell, n.on, n.name, n.khoa, n.cu, n.sao], [s.bell.id, true, "", [], [], false]);
  assert.equal((await call(s.e, "POST", "me", { dev: s.bell, body: {} })).j.need, true, "máy gửi lại gói dữ liệu");
});

test("máy hay dùng: lần đầu lấy máy đang chọn và máy đã ghép tay; ghép với máy chủ thì tự có sao", async () => {
  const s = await start();
  const b3 = await reg(s.e, "bell", "Máy C"), b4 = await reg(s.e, "bell", "Máy D");
  await pair(s.e, s.bell2, s.other);
  await pair(s.e, b3, s.master);
  assert.equal((await s.devs()).coSao, false);
  assert.equal((await call(s.e, "POST", "sao", { dev: s.other, body: {} })).status, 403);
  await s.first(s.bell.id);
  const stars = async () => (await s.devs()).items.filter((x) => x.sao).map((x) => x.id).sort();
  assert.deepEqual(await stars(), [s.bell.id, b3.id].sort());
  await s.star(s.bell.id, false);
  await s.first(s.bell.id);
  assert.deepEqual(await stars(), [b3.id], "gọi lại không đánh sao lại");
  await pair(s.e, b4, s.master);
  assert.deepEqual(await stars(), [b3.id, b4.id].sort());
  assert.equal((await call(s.e, "PUT", "devices/" + s.bell2.id + "/sao", { dev: s.other })).status, 403);
  const o = await s.devs(s.other);
  assert.deepEqual([o.items.map((x) => x.id), "sao" in o.items[0], "coSao" in o], [[s.bell2.id], false, false], "Bell Remote thường như cũ");
});

test("máy chủ chỉ nhận tin từ máy hay dùng; app chủ cũ nhận hết; Bell Remote thường không đổi", async () => {
  const s = await start();
  await pair(s.e, s.bell2, s.other);
  const ev = async (dev) => (await call(s.e, "GET", "events?after=0", { dev })).j.items.map((x) => x.bell);
  const send = (dev) => call(s.e, "POST", "bell/events", { dev, body: { items: [{ type: "missed", at: 1 }] } });
  const woke = (id) => s.fcm.sent.some((x) => x.t === "event" && x.token === "tok-" + id);
  const want = async (dev) => (await call(s.e, "POST", "me", { dev, body: {} })).j.want.soon;
  await call(s.e, "POST", "me", { dev: s.master, body: { want: { soon: true, rang: false } } });
  s.fcm.sent.length = 0; await send(s.bell2);
  assert.ok(woke(s.master.id)); assert.equal((await ev(s.master)).length, 1); assert.equal(await want(s.bell2), true);
  await s.first(s.bell.id);
  s.fcm.sent.length = 0; await send(s.bell2);
  assert.equal(woke(s.master.id), false); assert.ok(woke(s.other.id));
  assert.deepEqual(await ev(s.master), []); assert.equal((await ev(s.other)).length, 2); assert.equal(await want(s.bell2), false);
  s.fcm.sent.length = 0; await send(s.bell);
  assert.ok(woke(s.master.id)); assert.deepEqual(await ev(s.master), [s.bell.id]); assert.equal(await want(s.bell), true);
  // Báo mất liên lạc cũng chỉ từ máy có sao.
  for (const b of [s.bell, s.bell2]) await call(s.e, "PATCH", "devices/" + b.id, { dev: s.master, body: { online: true } });
  s.clock.t += (R.lostMin + 5) * 60000; s.fcm.sent.length = 0;
  assert.equal((await tick(s.e)).lost, 2);
  assert.deepEqual(await ev(s.master), [s.bell.id, s.bell.id]);
  assert.equal((await ev(s.other)).length, 3);
});

test("máy tắt điều khiển từ xa vẫn có dòng để cấp quyền; máy cũ tắt mà chưa báo mã thì ẩn", async () => {
  const s = await start();
  await call(s.e, "POST", "me", { dev: s.bell, body: { enabled: false } });
  const m = await s.of(B1);
  assert.deepEqual([m.bell, m.on], [s.bell.id, false]);
  const c = await reg(s.e, "bell", "Máy C");
  await call(s.e, "POST", "me", { dev: c, body: { enabled: false } });
  assert.equal((await s.may()).items.some((x) => x.bell === c.id), false);
});

test("nhiều máy: máy đã cho phép luôn có ở trang đầu dù cũ nhất, phần còn lại chia trang, ít câu hỏi", async () => {
  const s = await start();
  const m = await s.of(B1);
  await k(s.e, "PUT", "chu/app/" + m.id + "/quyen", { dev: s.master, body: { khoa: [s.kh.id] } });
  const q = s.e.DB.prepare("INSERT INTO k_app(id, code, kind, model, active, seen, created) VALUES(?, 'AAAA', ?, 'x', 0, 0, ?)");
  for (let i = 0; i < K.page + 20; i++) await q.bind(H("n" + i), i % 2 ? "bell" : "remote", s.clock.t + 1000 + i).run();
  let n = 0; const prep = s.e.DB.prepare.bind(s.e.DB);
  s.e.DB.prepare = (x) => { n++; return prep(x); };
  const a = await s.may();
  assert.ok(n < 25, "số câu hỏi: " + n);
  s.e.DB.prepare = prep;
  assert.equal(a.items[0].key, m.key);
  assert.equal(a.next, K.page);
  assert.equal(a.total.bell + a.total.remote, K.page + 24);
  const b = (await k(s.e, "GET", "chu/may?from=" + a.next, { dev: s.master })).j;
  assert.equal(b.next, null);
  const all = [...a.items, ...b.items].map((x) => x.key);
  assert.equal(new Set(all).size, all.length); assert.equal(all.length, K.page + 23, "trừ chính máy chủ");
});
