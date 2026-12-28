// Bản 2.0: kho âm thanh và lịch mẫu sửa trên web, bài mã hóa, khóa ở dạng nháp.
import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { gzipSync } from "node:zlib";
import worker from "../src/index.js";
import { convertOld, khoTick, MAU, OPENING } from "../src/kho.js";
import { call, FakeBucket, MASTER, setup } from "./gia.mjs";

const HOST = "https://api.test", DAY = 24 * 3600 * 1000;
const OLD = readFileSync(new URL("../../../app/src/main/assets/chuong_mau.json", import.meta.url), "utf8");
const H = "a".repeat(64);

async function open() {
  const s = await setup();
  s.e.KHOA = new FakeBucket();
  const oldKeys = Object.keys(JSON.parse(OLD).khoAmThanh);
  const g = (id, name) => ({ id, name, items: oldKeys.filter((k) => k.startsWith("audio/" + id + "/")).map((key, i) => ({ order: i + 1, title: key.split("/")[2], key, size_bytes: 3, duration: "1:00" })) });
  const list = { version: 1, groups: [g("morning-chantings", "Morning Chantings"), g("dohas", "Dohas"), g("group-sittings", "Group Sittings")] };
  for (const x of list.groups.flatMap((x) => x.items)) await s.e.BUCKET.put(x.key, "abc");
  await s.e.BUCKET.put("audio/list.json", JSON.stringify(list));
  await s.e.BUCKET.put("presets/chuong_mau.json", OLD);
  const req = async (method, path, body, { raw, headers = {}, cookie = s.cookie } = {}) => {
    const h = new Headers({ origin: HOST, "cf-connecting-ip": "1.1.1.1", ...headers });
    if (cookie) h.set("cookie", cookie);
    const b = raw !== undefined ? raw : body !== undefined ? JSON.stringify(body) : undefined;
    if (b !== undefined) h.set("content-length", String(typeof b === "string" ? new TextEncoder().encode(b).length : b.length));
    const r = await worker.fetch(new Request(HOST + "/quan-tri/api/" + path, { method, headers: h, body: b }), s.e, {});
    const text = await r.text();
    let j = null;
    try { j = JSON.parse(text); } catch (_) {}
    return { status: r.status, j, text, headers: r.headers };
  };
  const l = await req("POST", "login", { id: "admin", mk: MASTER });
  s.cookie = l.headers.get("set-cookie").split(";")[0];
  const list2 = async () => JSON.parse(new TextDecoder().decode(s.e.BUCKET.m.get("audio/list.json").body));
  const app = (path, headers = {}) => worker.fetch(new Request(HOST + "/v1/" + path, { headers }), s.e, {});
  return { ...s, req, list: list2, app, up: (path, n = 10) => req("PUT", "kho/" + path, undefined, { raw: new Uint8Array(n) }) };
}
const D1 = "audio/dohas/01 Hindi Dohas 1.mp3", D2 = "audio/dohas/02 Hindi Dohas 2.mp3";

test("chưa đăng nhập thì không đụng được kho và lịch mẫu", async () => {
  const s = await open();
  for (const [m, p] of [["GET", "kho"], ["GET", "mau"], ["POST", "kho/rac"], ["GET", "nghe?key=" + encodeURIComponent(D1)]])
    assert.equal((await s.req(m, p, m === "POST" ? { keys: [D1] } : undefined, { cookie: "x=1" })).status, 401, p);
  assert.equal((await s.req("POST", "kho/rac", { keys: [D1] }, { headers: { origin: "https://ke-xau.test" } })).status, 403);
});

test("nhóm: tạo, đổi tên, xếp thứ tự, chỉ xóa được nhóm trống; mã nhóm không trùng nhóm app giữ riêng", async () => {
  const s = await open();
  const a = await s.req("POST", "kho/nhom", { name: "Pháp thoại Đợt 1" });
  assert.equal(a.j.id, "phap-thoai-dot-1");
  assert.equal((await s.req("POST", "kho/nhom", { name: "pháp thoại đợt 1" })).status, 409);
  assert.equal((await s.req("POST", "kho/nhom", { name: "Own" })).j.id, "own-2");
  assert.equal((await s.req("PATCH", "kho/nhom/dohas", { name: "Dohas sáng" })).status, 200);
  assert.equal((await s.req("POST", "kho/thu-tu", { ids: ["dohas", "phap-thoai-dot-1"] })).status, 200);
  assert.deepEqual((await s.list()).groups.map((g) => g.id), ["dohas", "phap-thoai-dot-1", "morning-chantings", "group-sittings", "own-2"]);
  assert.equal((await s.list()).groups[0].name, "Dohas sáng");
  assert.equal((await s.req("DELETE", "kho/nhom/dohas")).status, 409);
  assert.equal((await s.req("DELETE", "kho/nhom/own-2")).status, 200);
});

test("bài: đổi tên, chuyển nhóm, xếp thứ tự; đường dẫn file giữ nguyên cho app cũ", async () => {
  const s = await open();
  assert.equal((await s.req("PATCH", "kho/bai", { keys: [D1], title: "Tên mới" })).status, 200);
  assert.equal((await s.req("PATCH", "kho/bai", { keys: [D1, D2], group: "group-sittings" })).status, 200);
  const g = (await s.list()).groups;
  assert.deepEqual(g[2].items.slice(-2).map((i) => [i.key, i.order]), [[D1, g[2].items.length - 1], [D2, g[2].items.length]]);
  assert.equal(g[2].items.at(-2).title, "Tên mới");
  assert.equal(g[1].items[0].order, 1);
  assert.equal((await s.req("POST", "kho/thu-tu", { group: "group-sittings", ids: [D2, D1] })).status, 200);
  assert.deepEqual((await s.list()).groups[2].items.slice(0, 2).map((i) => i.key), [D2, D1]);
  assert.equal((await s.req("PATCH", "kho/bai", { keys: ["audio/dohas/khong-co.mp3"], title: "x" })).status, 404);
  assert.equal((await s.req("PATCH", "kho/bai", { keys: [D1], group: "khong-co" })).status, 404);
});

test("thay file: file mới tên khác, file cũ còn nguyên và lấy lại được", async () => {
  const s = await open();
  const r = await s.up("dohas/" + encodeURIComponent("01 Hindi Dohas 1.mp3") + "?ms=125000&thay=" + encodeURIComponent(D1), 20);
  assert.equal(r.status, 200, r.text);
  assert.equal(r.j.key, "audio/dohas/01 Hindi Dohas 1 v2.mp3");
  let i = (await s.list()).groups[1].items[0];
  assert.deepEqual([i.key, i.was, i.size_bytes, i.duration, i.title], [r.j.key, [D1], 20, "2:05", "01 Hindi Dohas 1.mp3"]);
  assert.equal(new TextDecoder().decode(s.e.BUCKET.m.get(D1).body), "abc");
  const bin = (await s.req("GET", "kho")).j.rac;
  assert.deepEqual([bin[0].kind, bin[0].key], ["file", D1]);
  assert.equal((await s.req("PATCH", "kho/bai", { keys: [D1], title: "Gọi bằng đường cũ" })).status, 200);
  assert.equal((await s.req("POST", "kho/lai", { id: bin[0].id })).status, 200);
  i = (await s.list()).groups[1].items[0];
  assert.deepEqual([i.key, i.was, i.size_bytes, i.title], [D1, [r.j.key], 3, "Gọi bằng đường cũ"]);
  assert.equal((await s.req("GET", "kho")).j.rac[0].key, r.j.key);
});

test("thùng rác: bỏ và lấy lại đúng chỗ; quá 30 ngày mới xóa hẳn, trừ bài app cũ hay một máy còn dùng", async () => {
  const s = await open();
  await s.up("dohas/Moi.mp3?ms=1000&title=Moi");
  await s.up("dohas/Dang%20dung.mp3?ms=1000&title=Dung");
  const N = "audio/dohas/Moi.mp3", U = "audio/dohas/Dang dung.mp3";
  assert.equal((await s.req("POST", "kho/rac", { keys: [D2] })).j.removed, 1);
  assert.equal((await s.list()).groups[1].items.some((i) => i.key === D2), false);
  const id = (await s.req("GET", "kho")).j.rac[0].id;
  assert.equal((await s.req("POST", "kho/lai", { id })).status, 200);
  assert.equal((await s.list()).groups[1].items[1].key, D2);
  assert.equal((await s.req("POST", "kho/lai", { id })).status, 404);

  const data = { ringtone: [{ id: 5, remoteKey: U }, { id: 6, remoteKey: N }], bell: [{ ringtoneId: 5, parts: null }] };
  await call(s.e, "PUT", "bell/snapshot", { dev: s.bell, body: { rev: 1, data: gzipSync(JSON.stringify(data)).toString("base64"), hash: "h" } });
  assert.deepEqual((await s.req("GET", "kho")).j.may.map((d) => [d.name, d.keys]), [["Thiền đường Nam", [U]]]);
  await s.req("POST", "kho/rac", { keys: [N, U, D1] });
  s.clock.t += 29 * DAY;
  assert.equal((await khoTick(s.e)).wiped, 0);
  s.clock.t += 2 * DAY;
  assert.equal((await khoTick(s.e)).wiped, 1);
  assert.deepEqual([N, U, D1].map((k) => s.e.BUCKET.m.has(k)), [false, true, true]);
});

test("mã hóa: file rời kho công khai, app đã báo mã tải được, bỏ mã hóa thì về chỗ cũ", async () => {
  const s = await open();
  assert.equal((await s.req("PATCH", "kho/bai", { keys: [D1], encrypted: true })).status, 200);
  assert.equal(s.e.BUCKET.m.has(D1), false);
  assert.equal((await s.list()).groups[1].items[0].encrypted, true);
  const path = "kho/" + D1.split("/").map(encodeURIComponent).join("/");
  assert.equal((await s.app(path)).status, 401);
  assert.equal((await s.app(path, { authorization: "Khoa " + H })).status, 401);
  await worker.fetch(new Request(HOST + "/v1/khoa/hello", { method: "POST", headers: { authorization: "Khoa " + H, "content-length": "60" }, body: JSON.stringify({ kind: "bell", model: "m", app: "2.0" }) }), s.e, {});
  const ok = await s.app(path, { authorization: "Khoa " + H });
  assert.equal(ok.status, 200);
  assert.equal(await ok.text(), "abc");
  const part = await s.app(path, { authorization: "Device " + s.bell.id + "." + s.bell.key, range: "bytes=1-" });
  assert.deepEqual([part.status, part.headers.get("content-range"), await part.text()], [206, "bytes 1-2/3", "bc"]);
  assert.equal((await s.app("kho/" + ["audio", "dohas", "..%2F..%2Fk1%2Fx.mp3"].join("/"), { authorization: "Khoa " + H })).status, 404);
  const up = await s.up("dohas/Kin.mp3?enc=1&ms=1000");
  assert.equal(up.status, 200);
  assert.equal(s.e.BUCKET.m.has("audio/dohas/Kin.mp3"), false);
  assert.equal((await s.up("dohas/Kin.mp3")).status, 409);
  assert.equal((await s.req("GET", "nghe?key=" + encodeURIComponent(D1), undefined, { headers: { range: "bytes=0-1" } })).text, "ab");
  assert.equal((await s.req("PATCH", "kho/bai", { keys: [D1], encrypted: false })).status, 200);
  assert.equal(s.e.BUCKET.m.has(D1), true);
  assert.equal(s.e.KHOA.m.has("_kho/" + D1), false);
  assert.equal("encrypted" in (await s.list()).groups[1].items[0], false);
});

test("hai nơi cùng sửa danh sách: không mất thay đổi nào", async () => {
  const s = await open();
  const put = s.e.BUCKET.put.bind(s.e.BUCKET);
  let once = true;
  s.e.BUCKET.put = async (k, b, o) => {
    if (k === "audio/list.json" && once) {
      once = false;
      const l = await s.list();
      l.groups[0].name = "Nơi khác sửa";
      await put(k, JSON.stringify(l));
    }
    return put(k, b, o);
  };
  assert.equal((await s.req("PATCH", "kho/bai", { keys: [D1], title: "Tên mới" })).status, 200);
  const l = await s.list();
  assert.deepEqual([l.groups[0].name, l.groups[1].items[0].title], ["Nơi khác sửa", "Tên mới"]);
});

test("lịch mẫu: lần đầu lấy đủ 8 lịch của app cũ, 418 chuông, file của app cũ không đổi", async () => {
  const s = await open();
  const l = (await s.req("GET", "mau")).j.items;
  assert.equal(l.length, 8);
  assert.equal(l.flatMap((t) => t.data.days).flatMap((d) => d.bells).length, 418);
  assert.ok(l.every((t) => t.ver === 7 && t.pub && t.pub.name === t.name));
  assert.equal(s.e.BUCKET.m.has(MAU), false);
  const sit = l.find((t) => t.id === "nhac-thien-chung").data.days[0].bells[0];
  assert.deepEqual([sit.t, sit.p[0].items, sit.p[1].when, sit.p[1].at, sit.p[1].rotate, sit.p[1].items.length], ["05:30", [[OPENING]], "end", "06:35", true, 11]);
  const doha = l.find((t) => t.id === "khoa-10-ngay").data.days[2].bells.find((b) => b.p.length > 1);
  assert.deepEqual([doha.p[0].items, doha.p[1].byDay, doha.p[1].at, doha.p[1].items[0]], [[["raw:bell_3"]], true, "06:34", [D1]]);
  assert.equal(convertOld(JSON.parse(OLD)).length, 8);
});

test("lịch mẫu: nháp không ra tới app, phát hành mới ra, thu hồi thì ẩn, mỗi lần giữ bản trước", async () => {
  const s = await open();
  const pub = () => { const o = s.e.BUCKET.m.get(MAU); return o ? JSON.parse(new TextDecoder().decode(o.body)) : null; };
  const t = (await s.req("GET", "mau")).j.items.find((x) => x.id === "khoa-3-ngay");
  t.data.days[0].bells[0].t = "04:05";
  const saved = await s.req("PUT", "mau/khoa-3-ngay", { name: "Khóa 3 ngày mới", data: t.data, at: t.at });
  assert.equal(saved.status, 200, saved.text);
  assert.equal((await s.req("PUT", "mau/khoa-3-ngay", { data: t.data, at: t.at })).status, 409);
  assert.equal(pub(), null);
  const p = await s.req("POST", "mau/khoa-3-ngay/phat-hanh", {});
  assert.equal(p.j.ver, 8);
  let f = pub();
  assert.equal(f.templates.length, 8);
  const mine = f.templates.find((x) => x.id === "khoa-3-ngay");
  assert.deepEqual([mine.name, mine.ver, mine.days[0].bells[0].t, mine.meta.presetId], ["Khóa 3 ngày mới", 8, "04:05", "khoa-3-ngay"]);
  assert.equal(s.e.DB.db.prepare("SELECT ver FROM w_mau_cu WHERE id = 'khoa-3-ngay'").get().ver, 7);

  const made = await s.req("POST", "mau", { name: "Lịch riêng", data: t.data });
  assert.equal(made.j.pub, null);
  assert.equal(pub().templates.length, 8);
  assert.equal((await s.req("DELETE", "mau/khoa-3-ngay")).status, 409);
  assert.equal((await s.req("POST", "mau/khoa-3-ngay/thu-hoi", {})).status, 200);
  f = pub();
  assert.equal(f.templates.some((x) => x.id === "khoa-3-ngay"), false);
  const del = await s.req("DELETE", "mau/" + made.j.id);
  assert.equal(del.status, 200);
  assert.equal((await s.req("GET", "mau")).j.items.length, 8);
  assert.equal((await s.req("POST", "kho/lai", { id: del.j.rac })).status, 200);
  assert.equal((await s.req("GET", "mau")).j.items.length, 9);
});

test("lịch mẫu: dữ liệu sai bị chặn, bài đã bỏ khỏi kho thì chưa cho phát hành", async () => {
  const s = await open();
  const day = (p, t = "05:00", n = "A") => ({ days: [{ name: "Ngày 1", bells: [{ t, n, p }] }] });
  const ok = [{ items: [["raw:bell_3"]], when: "seq" }];
  const make = (data) => s.req("POST", "mau", { name: "Thử", data });
  for (const bad of [{ days: [] }, day(ok, "25:00"), day(ok, "05:00", ""), day([]), day([{ items: [["raw:bell_7"]] }]), day([{ items: [["../x"]] }]), day([...ok, { items: [["raw:bell_1"]], when: "at" }])])
    assert.equal((await make(bad)).status, 400);
  const m = await make(day([...ok, { items: [[D1]], when: "at", at: "05:01" }]));
  assert.equal(m.status, 200, m.text);
  await s.req("POST", "kho/rac", { keys: [D1] });
  const r = await s.req("POST", "mau/" + m.j.id + "/phat-hanh", {});
  assert.equal(r.status, 400);
  assert.match(r.j.error, /không còn trong kho/);
});

test("khóa nháp: máy được cấp chưa thấy, mở ra thì thấy, đóng lại thì ẩn; khóa cũ là đang mở", async () => {
  const s = await open();
  const hello = async () => {
    const b = JSON.stringify({ kind: "bell", model: "m", app: "2.0" });
    const r = await worker.fetch(new Request(HOST + "/v1/khoa/hello", { method: "POST", headers: { authorization: "Khoa " + H, "content-length": String(b.length) }, body: b }), s.e, {});
    return r.json();
  };
  await hello();
  const k = (await s.req("POST", "khoa/khoa", { name: "Khóa nháp", days: 1, nhap: true })).j.id;
  const old = (await s.req("POST", "khoa/khoa", { name: "Khóa cũ", days: 1 })).j.id;
  await s.up("../x");
  const song = (await s.req("PUT", "khoa/khoa/" + k + "/bai/Bai.mp3?ms=1000", undefined, { raw: new Uint8Array(8) })).j;
  const id = (await s.req("GET", "khoa/may")).j.items.find((x) => x.id && x.app === "2.0").id;
  await s.req("PUT", "khoa/app/" + id + "/quyen", { khoa: [k, old] });
  assert.deepEqual((await s.req("GET", "khoa/khoa")).j.items.map((x) => x.nhap), [true, false]);
  assert.deepEqual((await hello()).khoa.map((x) => x.id), [old]);
  assert.equal((await s.app("khoa/bai/" + song.id, { authorization: "Khoa " + H })).status, 404);
  assert.equal((await s.req("PUT", "khoa/khoa/" + k + "/nhap", { nhap: false })).status, 200);
  assert.deepEqual((await hello()).khoa.map((x) => x.id), [k, old]);
  assert.equal((await s.app("khoa/bai/" + song.id, { authorization: "Khoa " + H })).status, 200);
  assert.equal((await s.req("GET", "khoa/bai/" + song.id)).status, 200);
  await s.req("PUT", "khoa/khoa/" + k + "/nhap", { nhap: true });
  assert.deepEqual((await hello()).khoa.map((x) => x.id), [old]);
});
