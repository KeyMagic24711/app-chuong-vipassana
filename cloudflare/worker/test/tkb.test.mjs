// Test bản 1.6b: máy chủ dùng được mọi khóa (X), một khóa nhiều thời khóa biểu (AX), app 1.6a chạy như cũ.
import { test } from "node:test";
import assert from "node:assert/strict";
import { createHash } from "node:crypto";
import worker from "../src/index.js";
import { K } from "../src/khoa.js";
import { FakeBucket, reg, setup } from "./gia.mjs";

const sha = (b) => createHash("sha256").update(b).digest("hex");
const H1 = sha("may-1|vn.chuongthien.app"), H2 = sha("may-1|vn.vipassanabell.remote");

async function kcall(e, method, path, { h, dev, xdev, body } = {}) {
  const hd = new Headers();
  if (h) hd.set("authorization", "Khoa " + h);
  if (dev) hd.set("authorization", "Device " + dev.id + "." + dev.key);
  if (xdev) hd.set("x-device", xdev.id + "." + xdev.key);
  let b;
  if (body !== undefined) { b = body instanceof Uint8Array ? body : JSON.stringify(body); hd.set("content-length", String(b instanceof Uint8Array ? b.length : new TextEncoder().encode(b).length)); }
  const r = await worker.fetch(new Request("https://api.test/v1/khoa/" + path, { method, headers: hd, body: b }), e, {});
  const raw = new Uint8Array(await r.arrayBuffer());
  let j = null;
  try { j = JSON.parse(new TextDecoder().decode(raw)); } catch (_) {}
  return { status: r.status, j };
}

async function base() {
  const s = await setup();
  s.e.KHOA = new FakeBucket();
  const chu = (method, path, body) => kcall(s.e, method, "chu/" + path, { dev: s.master, body });
  const kh = (await chu("POST", "khoa", { name: "Khóa thử", days: 1 })).j;
  const b1 = (await chu("PUT", "khoa/" + kh.id + "/bai/a.mp3?title=A&ms=60000", new TextEncoder().encode("0123"))).j;
  const L = (t) => [[{ t, b: b1.id }]];
  await chu("PUT", "khoa/" + kh.id, { lich: L("09:00") });
  const hello = (h, kind, xdev) => kcall(s.e, "POST", "hello", { h, xdev, body: { kind, model: "M", app: "1.6b", token: "ktok-" + h.slice(0, 4) } });
  const cap = async (h, kind = "bell") => {
    await hello(h, kind);
    const id = createHash("sha256").update(h).digest("hex");
    const { ma } = (await chu("PUT", "app/" + id + "/quyen", { khoa: [kh.id] })).j;
    return (await kcall(s.e, "POST", "activate", { h, body: { ma } })).j;
  };
  return { ...s, chu, kh, b1, L, hello, cap };
}
const times = (l) => l[0].map((x) => x.t);

test("X: máy chủ thấy mọi khóa có bài khi chưa cấp, tải được, lưu được lịch riêng; máy khác tự báo thì không", async () => {
  const s = await base();
  await s.chu("POST", "khoa", { name: "Chưa có bài", days: 1 });
  assert.deepEqual((await s.hello(H2, "remote")).j, { state: "none" }, "không gửi danh tính thì như 1.6a");
  const on = (await s.hello(H2, "remote", s.master)).j;
  assert.equal(on.state, "on"); assert.equal(on.chu, true);
  assert.deepEqual(on.khoa.map((k) => k.name), ["Khóa thử"]);
  assert.equal((await kcall(s.e, "GET", "bai/" + s.b1.id, { h: H2, xdev: s.master })).status, 200);
  assert.equal((await kcall(s.e, "GET", "bai/" + s.b1.id, { h: H2 })).status, 404);
  assert.equal((await kcall(s.e, "PUT", "lich/" + s.kh.id, { h: H2, xdev: s.master, body: { lich: s.L("08:00") } })).status, 200);
  assert.deepEqual(times((await s.hello(H2, "remote", s.master)).j.khoa[0].mine), ["08:00"]);
  // Khóa máy sai, máy Bell Remote thường, hay App chuông mượn danh tính máy chủ: không có gì.
  assert.deepEqual((await s.hello(H2, "remote", { id: s.master.id, key: "x".repeat(43) })).j, { state: "none" });
  const other = await reg(s.e, "remote", "Máy khác");
  assert.deepEqual((await s.hello(H2, "remote", other)).j, { state: "none" });
  assert.equal((await kcall(s.e, "GET", "bai/" + s.b1.id, { h: H2, xdev: other })).status, 404);
  assert.deepEqual((await s.hello(H1, "bell", s.master)).j, { state: "none" });
  // Mất quyền chủ thì hết vào; quyền cấp riêng vẫn giữ.
  await s.e.DB.prepare("DELETE FROM master").bind().run();
  assert.deepEqual((await s.hello(H2, "remote", s.master)).j, { state: "none" });
});

test("AX: máy chủ thêm, sửa, đổi tên; lịch riêng theo từng cái; app 1.6a vẫn đọc cái đầu tiên", async () => {
  const s = await base();
  const p = "khoa/" + s.kh.id + "/tkb";
  assert.equal((await s.chu("POST", p, { name: "", lich: s.L("08:30") })).status, 400);
  assert.equal((await s.chu("POST", p, { name: "A", lich: [[{ t: "25:00", b: s.b1.id }]] })).status, 400);
  const v = (await s.chu("POST", p, { name: "Bắt đầu 8:30", lich: s.L("08:30") })).j;
  const id = v.tkb[0].id;
  assert.deepEqual(times(v.lich), ["09:00"]); assert.deepEqual(times(v.tkb[0].lich), ["08:30"]);
  const on = await s.cap(H1);
  assert.deepEqual(times(on.khoa[0].lich), ["09:00"]); assert.equal(on.khoa[0].mine, null); assert.equal(on.khoa[0].tkb[0].mine, null); assert.deepEqual(on.khoa[0].rieng, []);
  // Sửa riêng cái này, cái kia không đổi.
  assert.equal((await kcall(s.e, "PUT", "lich/" + s.kh.id + "/" + id, { h: H1, body: { lich: s.L("08:40") } })).status, 200);
  let k = (await s.hello(H1, "bell")).j.khoa[0];
  assert.deepEqual(times(k.tkb[0].mine), ["08:40"]); assert.equal(k.mine, null);
  // Tên và lịch của cái đầu tiên.
  assert.equal((await s.chu("PUT", p + "/0", { name: "Bắt đầu 9:00" })).j.ten, "Bắt đầu 9:00");
  const w = (await s.chu("PUT", p + "/" + id, { name: "Sớm", lich: s.L("08:20") })).j;
  assert.equal(w.tkb[0].name, "Sớm"); assert.equal(w.tkb[0].ver, 2);
  assert.ok(s.fcm.sent.some((x) => x.t === "khoa"));
  k = (await s.hello(H1, "bell")).j.khoa[0];
  assert.deepEqual(times(k.tkb[0].lich), ["08:20"]); assert.deepEqual(times(k.tkb[0].mine), ["08:40"], "máy chủ sửa không mất lịch riêng");
  await kcall(s.e, "DELETE", "lich/" + s.kh.id + "/" + id, { h: H1 });
  assert.equal((await s.hello(H1, "bell")).j.khoa[0].tkb[0].mine, null);
  // Đổi số ngày thì mọi thời khóa biểu có đủ ngày.
  assert.equal((await s.chu("PUT", "khoa/" + s.kh.id, { days: 2 })).j.tkb[0].lich.length, 2);
  // Không phải máy chủ thì không có đường này.
  const other = await reg(s.e, "remote", "Máy khác");
  assert.equal((await kcall(s.e, "POST", "chu/" + p, { dev: other, body: { name: "x", lich: s.L("08:00") } })).status, 404);
});

test("AX: xóa cái đang có, xóa cái đầu tiên thì cái kế lên thay, phải còn một cái", async () => {
  const s = await base();
  const p = "khoa/" + s.kh.id + "/tkb";
  assert.equal((await s.chu("DELETE", p + "/0")).status, 409);
  await s.cap(H1);
  const id = (await s.chu("POST", p, { name: "Sớm", lich: s.L("08:30") })).j.tkb[0].id;
  await kcall(s.e, "PUT", "lich/" + s.kh.id, { h: H1, body: { lich: s.L("09:15") } });
  await kcall(s.e, "PUT", "lich/" + s.kh.id + "/" + id, { h: H1, body: { lich: s.L("08:45") } });
  const v = (await s.chu("DELETE", p + "/0")).j;
  assert.equal(v.ten, "Sớm"); assert.deepEqual(v.tkb, []); assert.deepEqual(times(v.lich), ["08:30"]);
  assert.deepEqual(times((await s.hello(H1, "bell")).j.khoa[0].mine), ["08:45"], "lịch riêng đi theo cái của nó");
  assert.equal((await s.chu("DELETE", p + "/0")).status, 409);
  const id2 = (await s.chu("POST", p, { name: "Muộn", lich: s.L("09:30") })).j.tkb[0].id;
  assert.deepEqual((await s.chu("DELETE", p + "/" + id2)).j.tkb, []);
  assert.equal((await kcall(s.e, "PUT", "lich/" + s.kh.id + "/" + id2, { h: H1, body: { lich: s.L("08:45") } })).status, 404);
});

test("AX: cái người dùng tự thêm chỉ có ở máy đó, còn nguyên khi máy chủ sửa khóa, giới hạn số lượng, thu quyền thì không ghi được", async () => {
  const s = await base();
  await s.cap(H1); await s.cap(H2, "remote");
  const at = (r) => "lich/" + s.kh.id + "/r" + r.toString(16).padStart(8, "0");
  assert.equal((await kcall(s.e, "PUT", at(1), { h: H1, body: { lich: s.L("07:00") } })).status, 400, "thiếu tên");
  assert.equal((await kcall(s.e, "PUT", at(1), { h: H1, body: { name: "Của tôi", lich: s.L("07:00") } })).status, 200);
  await s.chu("PUT", "khoa/" + s.kh.id, { name: "Tên mới", lich: s.L("09:05") });
  const k = (await s.hello(H1, "bell")).j.khoa[0];
  assert.equal(k.rieng[0].name, "Của tôi"); assert.deepEqual(times(k.rieng[0].lich), ["07:00"]);
  assert.deepEqual((await s.hello(H2, "remote")).j.khoa[0].rieng, []);
  for (let i = 2; i <= K.tkb; i++) assert.equal((await kcall(s.e, "PUT", at(i), { h: H1, body: { name: "n" + i, lich: s.L("07:00") } })).status, 200);
  assert.equal((await kcall(s.e, "PUT", at(99), { h: H1, body: { name: "nữa", lich: s.L("07:00") } })).status, 409);
  assert.equal((await kcall(s.e, "PUT", at(1), { h: H1, body: { name: "Đổi tên", lich: s.L("07:10") } })).status, 200, "sửa cái đang có thì được");
  assert.equal((await s.hello(H1, "bell")).j.khoa[0].rieng[0].name, "Đổi tên", "thứ tự không đổi khi sửa");
  await kcall(s.e, "DELETE", at(2), { h: H1 });
  assert.equal((await s.hello(H1, "bell")).j.khoa[0].rieng.length, K.tkb - 1);
  await s.chu("PUT", "app/" + sha(H1) + "/quyen", { khoa: [] });
  assert.equal((await kcall(s.e, "PUT", at(1), { h: H1, body: { name: "x", lich: s.L("07:00") } })).status, 404);
  await s.chu("DELETE", "khoa/" + s.kh.id);
  assert.equal((await s.e.DB.prepare("SELECT COUNT(*) AS n FROM k_rieng").bind().first()).n, 0);
});
