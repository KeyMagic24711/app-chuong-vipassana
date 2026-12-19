// Test điều khiển từ xa (bản 1.4) bằng D1 giả (node:sqlite), R2 giả và FCM giả. Chạy: node --test cloudflare/worker/test/*.test.mjs
import { test } from "node:test";
import assert from "node:assert/strict";
import { createHash, generateKeyPairSync } from "node:crypto";
import { DatabaseSync } from "node:sqlite";
import worker from "../src/index.js";
import { R, PROTO } from "../src/remote.js";

const sha = (b) => createHash("sha256").update(b).digest("hex");
const MASTER = "ma-chu-thu-nghiem-123";
const APK_KEY = "khoa-apk-thu";

/** D1 giả: prepare().bind().first()/all()/run() và batch() như D1 thật. */
class FakeD1 {
  constructor() { this.db = new DatabaseSync(":memory:"); }
  prepare(sql) {
    const db = this.db;
    const stmt = (args) => ({
      bind: (...a) => stmt(a),
      async first() { return db.prepare(sql).get(...args) ?? null; },
      async all() { return { results: db.prepare(sql).all(...args) }; },
      async run() { const r = db.prepare(sql).run(...args); return { meta: { changes: Number(r.changes) } }; },
    });
    return stmt([]);
  }
  async batch(list) { const out = []; for (const s of list) out.push(await s.run()); return out; }
}

class FakeBucket {
  constructor() { this.m = new Map(); }
  async head(k) { const o = this.m.get(k); return o ? { key: k, size: o.body.length, customMetadata: o.customMetadata } : null; }
  async get(k) { const o = this.m.get(k); return o ? { key: k, size: o.body.length, body: new Response(o.body).body } : null; }
  async put(k, body, opt = {}) {
    const b = body instanceof Uint8Array ? body : typeof body === "string" ? new TextEncoder().encode(body) : new Uint8Array(await new Response(body).arrayBuffer());
    this.m.set(k, { body: b, customMetadata: opt.customMetadata || {} });
    return { key: k, size: b.length };
  }
  async list({ prefix }) {
    return { objects: [...this.m.keys()].filter((k) => k.startsWith(prefix)).map((k) => ({ key: k, size: this.m.get(k).body.length, customMetadata: this.m.get(k).customMetadata })) };
  }
  async delete(k) { this.m.delete(k); }
}

const { privateKey } = generateKeyPairSync("rsa", { modulusLength: 2048 });
const SA = JSON.stringify({ client_email: "fcm@thu.iam", project_id: "vipassana-thu", private_key: privateKey.export({ type: "pkcs8", format: "pem" }) });

/** FCM giả: ghi lại các tin đã gửi; `fcmStatus` đổi được mã trả về. */
function fakeFcm(state) {
  return async (url, init) => {
    if (url.startsWith("https://oauth2.googleapis.com/token")) {
      state.tokens++;
      return new Response(JSON.stringify({ access_token: "at-thu", expires_in: 3600 }), { status: 200 });
    }
    const b = JSON.parse(init.body);
    state.sent.push({ token: b.message.token, t: b.message.data.t, validate: b.validate_only });
    return new Response("{}", { status: state.fcmStatus });
  };
}

function makeEnv() {
  const fcm = { sent: [], tokens: 0, fcmStatus: 200 };
  const clock = { t: 1_800_000_000_000 };
  const e = {
    DB: new FakeD1(), BUCKET: new FakeBucket(), MASTER_KEY_SHA256: sha(MASTER), APK_KEY_SHA256: sha(APK_KEY),
    FCM_SERVICE_ACCOUNT: SA, FCM_FETCH: fakeFcm(fcm), NOW: () => clock.t,
  };
  return { e, fcm, clock };
}

async function call(e, method, path, { dev, body, bearer, headers = {} } = {}) {
  const h = new Headers(headers);
  if (dev) h.set("authorization", `Device ${dev.id}.${dev.key}`);
  if (bearer) h.set("authorization", "Bearer " + bearer);
  let b;
  if (body !== undefined) { b = typeof body === "string" || body instanceof Uint8Array ? body : JSON.stringify(body); h.set("content-length", String(typeof b === "string" ? new TextEncoder().encode(b).length : b.length)); }
  const r = await worker.fetch(new Request("https://api.test/v1/remote/" + path, { method, headers: h, body: b }), e, {});
  const text = await r.text();
  let j = null;
  try { j = JSON.parse(text); } catch (_) {}
  return { status: r.status, j };
}

async function reg(e, kind, name = "") {
  const r = await call(e, "POST", "register", { body: { kind, name, app: "1.4", proto: PROTO } });
  assert.equal(r.status, 200);
  const dev = { id: r.j.id, key: r.j.key };
  await call(e, "POST", "me", { dev, body: { token: "tok-" + r.j.id, proto: PROTO } });
  return dev;
}

async function setup() {
  const s = makeEnv();
  const bell = await reg(s.e, "bell", "Thiền đường Nam");
  const bell2 = await reg(s.e, "bell", "Thiền đường Nữ");
  const master = await reg(s.e, "remote", "Máy chủ");
  const other = await reg(s.e, "remote", "Điện thoại phụ");
  assert.equal((await call(s.e, "POST", "master/activate", { dev: master, body: { code: "  " + MASTER + " " } })).status, 200);
  return { ...s, bell, bell2, master, other };
}

async function pair(e, bell, remote, ok = true) {
  const code = (await call(e, "POST", "pair/new", { dev: bell })).j.code;
  const c = await call(e, "POST", "pair/claim", { dev: remote, body: { code: code.slice(0, 4).toLowerCase() + " " + code.slice(4) } });
  assert.equal(c.status, 200);
  const p = await call(e, "GET", "pair/pending", { dev: bell });
  assert.equal(p.j.pending.remote.id, remote.id);
  await call(e, "POST", "pair/confirm", { dev: bell, body: { code, ok } });
  return code;
}

test("ping, đăng ký, khóa sai bị 401, cơ sở dữ liệu chưa gắn thì 503", async () => {
  const { e } = makeEnv();
  assert.deepEqual((await call(e, "GET", "ping")).j, { ok: true, proto: PROTO });
  assert.equal((await call(e, "POST", "register", { body: { kind: "la" } })).status, 400);
  const bell = await reg(e, "bell", "A");
  assert.match(bell.id, /^[0-9a-f]{16}$/);
  assert.equal((await call(e, "POST", "me", { dev: { id: bell.id, key: "x".repeat(43) }, body: {} })).status, 401);
  assert.equal((await call(e, "POST", "me", { body: {} })).status, 401);
  const me = await call(e, "POST", "me", { dev: bell, body: {} });
  assert.deepEqual(me.j, { id: bell.id, kind: "bell", name: "A", enabled: true, proto: PROTO });
  const noDb = await worker.fetch(new Request("https://api.test/v1/remote/ping"), { BUCKET: new FakeBucket() }, {});
  assert.equal(noDb.status, 503);
});

test("đăng ký bị giới hạn mỗi giờ", async () => {
  const { e, clock } = makeEnv();
  for (let i = 0; i < R.registersPerHour; i++) await call(e, "POST", "register", { body: { kind: "bell" } });
  assert.equal((await call(e, "POST", "register", { body: { kind: "bell" } })).status, 429);
  clock.t += 3600 * 1000 + 1;
  assert.equal((await call(e, "POST", "register", { body: { kind: "bell" } })).status, 200);
});

test("mã chủ: sai thì đếm lùi, sai 5 lần thì chặn 15 phút, máy mới kích hoạt thì máy cũ mất quyền", async () => {
  const { e, clock } = makeEnv();
  const a = await reg(e, "remote"), b = await reg(e, "remote"), bell = await reg(e, "bell");
  const r1 = await call(e, "POST", "master/activate", { dev: a, body: { code: "sai" } });
  assert.equal(r1.status, 403);
  assert.equal(r1.j.left, 4);
  for (let i = 0; i < 4; i++) await call(e, "POST", "master/activate", { dev: a, body: { code: "sai" } });
  const blocked = await call(e, "POST", "master/activate", { dev: a, body: { code: MASTER } });
  assert.equal(blocked.status, 429);
  assert.equal(blocked.j.minutes, 15);
  clock.t += 15 * 60 * 1000 + 1;
  assert.equal((await call(e, "POST", "master/activate", { dev: a, body: { code: MASTER } })).status, 200);
  assert.equal((await call(e, "GET", "devices", { dev: a })).j.items.length, 1);
  assert.equal((await call(e, "POST", "me", { dev: a, body: {} })).j.master, true);
  // máy chuông không kích hoạt được
  assert.equal((await call(e, "POST", "master/activate", { dev: bell, body: { code: MASTER } })).status, 403);
  // máy b kích hoạt: a mất quyền ngay
  assert.equal((await call(e, "POST", "master/activate", { dev: b, body: { code: MASTER } })).status, 200);
  const la = await call(e, "GET", "devices", { dev: a });
  assert.equal(la.j.master, false);
  assert.equal(la.j.items.length, 0);
  assert.equal((await call(e, "POST", "me", { dev: a, body: {} })).j.master, false);
  // bỏ quyền chủ
  await call(e, "POST", "master/release", { dev: b });
  assert.equal((await call(e, "GET", "devices", { dev: b })).j.master, false);
});

test("cả hệ thống sai mã chủ quá nhiều trong 1 giờ thì chặn mọi máy", async () => {
  const { e } = makeEnv();
  for (let i = 0; i < R.masterGlobalFails / 4; i++) {
    const d = await reg(e, "remote");
    for (let k = 0; k < 4; k++) await call(e, "POST", "master/activate", { dev: d, body: { code: "sai" } });
  }
  const fresh = await reg(e, "remote");
  assert.equal((await call(e, "POST", "master/activate", { dev: fresh, body: { code: MASTER } })).status, 429);
});

test("máy chủ thấy mọi máy chuông không cần ghép; máy phụ chỉ thấy máy đã ghép", async () => {
  const { e, bell, bell2, master, other } = await setup();
  const lm = await call(e, "GET", "devices", { dev: master });
  assert.equal(lm.j.master, true);
  assert.deepEqual(lm.j.items.map((x) => x.name).sort(), ["Thiền đường Nam", "Thiền đường Nữ"]);
  assert.equal((await call(e, "GET", "devices", { dev: other })).j.items.length, 0);
  assert.equal((await call(e, "GET", `devices/${bell.id}/snapshot`, { dev: other })).status, 404);
  await pair(e, bell, other);
  const lo = await call(e, "GET", "devices", { dev: other });
  assert.deepEqual(lo.j.items.map((x) => x.id), [bell.id]);
  assert.equal(lo.j.items[0].remotes, undefined, "máy phụ không thấy danh sách máy phụ khác");
  const lm2 = await call(e, "GET", "devices", { dev: master });
  assert.deepEqual(lm2.j.items.find((x) => x.id === bell.id).remotes.map((x) => x.id), [other.id]);
  // máy chuông không đọc được danh sách máy, không xem được máy khác
  assert.equal((await call(e, "GET", "devices", { dev: bell })).status, 404);
  assert.equal((await call(e, "GET", `devices/${bell2.id}/snapshot`, { dev: bell })).status, 404);
});

test("ghép máy phụ: mã dùng một lần, hết hạn 10 phút, máy chuông từ chối được, nhập sai nhiều bị chặn", async () => {
  const { e, bell, other, clock, fcm } = await setup();
  const code = (await call(e, "POST", "pair/new", { dev: bell })).j.code;
  assert.match(code, /^[A-HJKMNP-Z2-9]{8}$/);
  assert.equal((await call(e, "POST", "pair/new", { dev: other })).status, 403);
  const c = await call(e, "POST", "pair/claim", { dev: other, body: { code } });
  assert.equal(c.j.bell.name, "Thiền đường Nam");
  assert.ok(fcm.sent.some((m) => m.token === "tok-" + bell.id && m.t === "pair"), "gõ cửa máy chuông");
  assert.equal((await call(e, "GET", "pair/status?code=" + code, { dev: other })).j.state, "claimed");
  await call(e, "POST", "pair/confirm", { dev: bell, body: { code, ok: false } });
  assert.equal((await call(e, "GET", "pair/status?code=" + code, { dev: other })).j.state, "denied");
  assert.equal((await call(e, "GET", "devices", { dev: other })).j.items.length, 0);
  // mã đã dùng không nhận lại được
  assert.equal((await call(e, "POST", "pair/claim", { dev: other, body: { code } })).status, 404);
  // hết hạn
  const code2 = (await call(e, "POST", "pair/new", { dev: bell })).j.code;
  clock.t += R.pairTtl + 1;
  assert.equal((await call(e, "POST", "pair/claim", { dev: other, body: { code: code2 } })).status, 404);
  // nhập sai nhiều lần bị chặn
  for (let i = 0; i < R.pairFails; i++) await call(e, "POST", "pair/claim", { dev: other, body: { code: "AAAAAAAA" } });
  const code3 = (await call(e, "POST", "pair/new", { dev: bell })).j.code;
  assert.equal((await call(e, "POST", "pair/claim", { dev: other, body: { code: code3 } })).status, 429);
});

test("máy chuông xem và gỡ máy phụ; không gỡ được máy chủ; máy chủ gỡ được máy phụ của mọi máy", async () => {
  const { e, bell, bell2, master, other } = await setup();
  await pair(e, bell, other);
  await pair(e, bell2, other);
  const rs = await call(e, "GET", "bell/remotes", { dev: bell });
  assert.deepEqual(rs.j.items.map((x) => x.id), [other.id], "máy chủ không hiện ở máy chuông");
  await call(e, "DELETE", "bell/remotes/" + master.id, { dev: bell });
  assert.equal((await call(e, "GET", "devices", { dev: master })).j.items.length, 2, "máy chủ vẫn điều khiển được");
  await call(e, "DELETE", "bell/remotes/" + other.id, { dev: bell });
  assert.deepEqual((await call(e, "GET", "devices", { dev: other })).j.items.map((x) => x.id), [bell2.id]);
  // máy phụ không gỡ được máy phụ khác qua đường của máy chủ
  assert.equal((await call(e, "DELETE", `devices/${bell2.id}/remotes/${other.id}`, { dev: other })).status, 403);
  await call(e, "DELETE", `devices/${bell2.id}/remotes/${other.id}`, { dev: master });
  assert.equal((await call(e, "GET", "devices", { dev: other })).j.items.length, 0);
});

test("công tắc tắt: máy biến khỏi mọi danh sách, lệnh chờ bị hủy, không ghép được; bật lại thì như cũ", async () => {
  const { e, bell, master, other } = await setup();
  await pair(e, bell, other);
  await call(e, "PUT", "bell/snapshot", { dev: bell, body: { rev: 1, data: "gz" } });
  const cmd = (await call(e, "POST", `devices/${bell.id}/commands`, { dev: master, body: { type: "apply", body: { d: 1 }, baseRev: 1 } })).j.id;
  const off = await call(e, "POST", "me", { dev: bell, body: { enabled: false } });
  assert.equal(off.j.enabled, false);
  assert.equal((await call(e, "GET", "devices", { dev: master })).j.items.some((x) => x.id === bell.id), false);
  assert.equal((await call(e, "GET", "devices", { dev: other })).j.items.length, 0);
  assert.equal((await call(e, "POST", `devices/${bell.id}/commands`, { dev: master, body: { type: "stop" } })).status, 404);
  assert.equal((await call(e, "GET", `devices/${bell.id}/snapshot`, { dev: master })).status, 404);
  assert.deepEqual((await call(e, "GET", "bell/commands", { dev: bell })).j.items, []);
  assert.equal((await call(e, "POST", "pair/new", { dev: bell })).status, 409);
  await call(e, "POST", "me", { dev: bell, body: { enabled: true } });
  assert.equal((await call(e, "GET", "devices", { dev: other })).j.items.length, 1, "ghép cũ còn giữ");
  assert.deepEqual((await call(e, "GET", "bell/commands", { dev: bell })).j.items, [], "lệnh cũ đã hủy, không chạy lại");
  const st = await call(e, "GET", `devices/${bell.id}/commands/${cmd}`, { dev: master });
  assert.equal(st.j.state, "cancelled");
});

test("gói dữ liệu và lệnh: apply mới thay apply cũ, lệnh có hạn dùng, kết quả báo về máy gửi", async () => {
  const { e, bell, master, fcm, clock } = await setup();
  assert.equal((await call(e, "GET", `devices/${bell.id}/snapshot`, { dev: master })).status, 404);
  assert.equal((await call(e, "PUT", "bell/snapshot", { dev: master, body: { rev: 1, data: "x" } })).status, 403);
  await call(e, "PUT", "bell/snapshot", { dev: bell, body: { rev: 7, data: "H4sI-goi" } });
  const s = await call(e, "GET", `devices/${bell.id}/snapshot`, { dev: master });
  assert.equal(s.j.rev, 7);
  assert.equal(s.j.data, "H4sI-goi");
  assert.equal((await call(e, "GET", "devices", { dev: master })).j.items.find((x) => x.id === bell.id).rev, 7);

  assert.equal((await call(e, "POST", `devices/${bell.id}/commands`, { dev: master, body: { type: "xoa-het" } })).status, 400);
  const a1 = (await call(e, "POST", `devices/${bell.id}/commands`, { dev: master, body: { type: "apply", body: { v: 1 }, baseRev: 7 } })).j.id;
  const a2 = (await call(e, "POST", `devices/${bell.id}/commands`, { dev: master, body: { type: "apply", body: { v: 2 }, baseRev: 7 } })).j.id;
  const stop = (await call(e, "POST", `devices/${bell.id}/commands`, { dev: master, body: { type: "stop" } })).j.id;
  assert.ok(fcm.sent.filter((m) => m.token === "tok-" + bell.id && m.t === "cmd").length >= 3);
  assert.equal((await call(e, "GET", `devices/${bell.id}/commands/${a1}`, { dev: master })).j.state, "replaced");
  let list = (await call(e, "GET", "bell/commands", { dev: bell })).j.items;
  assert.deepEqual(list.map((x) => x.id), [a2, stop]);
  assert.deepEqual(list[0].body, { v: 2 });
  assert.equal(list[0].baseRev, 7);
  // dừng chuông quá 2 phút chưa nhận thì hết hạn; apply vẫn chờ
  clock.t += 2 * 60 * 1000 + 1;
  assert.equal((await call(e, "GET", `devices/${bell.id}/commands/${stop}`, { dev: master })).j.state, "expired");
  list = (await call(e, "GET", "bell/commands", { dev: bell })).j.items;
  assert.deepEqual(list.map((x) => x.id), [a2]);
  // kết quả
  const n = fcm.sent.length;
  await call(e, "POST", "bell/commands/" + a2, { dev: bell, body: { ok: false, result: { conflict: true, rev: 8 } } });
  assert.ok(fcm.sent.slice(n).some((m) => m.token === "tok-" + master.id && m.t === "result"));
  const r = await call(e, "GET", `devices/${bell.id}/commands/${a2}`, { dev: master });
  assert.equal(r.j.state, "failed");
  assert.deepEqual(r.j.result, { conflict: true, rev: 8 });
  // báo kết quả lần hai không đổi gì
  assert.equal((await call(e, "POST", "bell/commands/" + a2, { dev: bell, body: { ok: true } })).j.state, "failed");
  assert.deepEqual((await call(e, "GET", "bell/commands", { dev: bell })).j.items, []);
});

test("máy chuông giao thức cũ thì báo cần cập nhật, không nhận lệnh", async () => {
  const { e, master } = await setup();
  const old = await reg(e, "bell", "Máy cũ");
  await call(e, "POST", "me", { dev: old, body: { proto: 0 } });
  const r = await call(e, "POST", `devices/${old.id}/commands`, { dev: master, body: { type: "stop" } });
  assert.equal(r.status, 409);
  assert.equal(r.j.update, true);
});

test("trạng thái, đổi tên, xóa máy: máy chủ xóa hẳn, máy phụ chỉ bỏ ghép", async () => {
  const { e, bell, bell2, master, other } = await setup();
  await call(e, "POST", "me", { dev: bell, body: { status: { next: { at: 1, name: "Hành thiền" }, battery: 80 } } });
  const it = (await call(e, "GET", "devices", { dev: master })).j.items.find((x) => x.id === bell.id);
  assert.equal(it.status.battery, 80);
  assert.ok(it.seen > 0);
  assert.equal((await call(e, "POST", "me", { dev: bell, body: { status: { x: "a".repeat(R.status) } } })).status, 413);
  await call(e, "PATCH", `devices/${bell.id}`, { dev: master, body: { name: "  Chánh điện  " } });
  assert.equal((await call(e, "POST", "me", { dev: bell, body: { name: "tên tự đặt" } })).j.name, "Chánh điện", "tên do máy điều khiển đặt không bị máy chuông ghi đè");
  await pair(e, bell2, other);
  await call(e, "DELETE", `devices/${bell2.id}`, { dev: other });
  assert.equal((await call(e, "GET", "devices", { dev: other })).j.items.length, 0);
  assert.equal((await call(e, "GET", "devices", { dev: master })).j.items.length, 2, "máy phụ bỏ ghép không xóa máy");
  await call(e, "DELETE", `devices/${bell2.id}`, { dev: master });
  assert.equal((await call(e, "GET", "devices", { dev: master })).j.items.length, 1);
  assert.equal((await call(e, "POST", "me", { dev: bell2, body: {} })).status, 401, "máy bị xóa phải đăng ký lại như máy mới");
});

test("nhạc từ xa: Bell Remote tải lên, máy chuông tải về, tên lạ hay quá lớn bị từ chối", async () => {
  const { e, bell, master } = await setup();
  const name = "0123456789abcdef0123456789abcdef.mp3";
  const bytes = new Uint8Array(3000).map((_, i) => i % 11);
  assert.equal((await call(e, "PUT", "sound/" + name, { dev: bell, body: bytes })).status, 403);
  assert.equal((await call(e, "PUT", "sound/../../x.mp3", { dev: master, body: bytes })).status, 404);
  assert.equal((await call(e, "PUT", "sound/la.exe", { dev: master, body: bytes })).status, 400);
  assert.equal((await call(e, "PUT", "sound/" + name, { dev: master, body: bytes })).j.size, 3000);
  const r = await worker.fetch(new Request("https://api.test/v1/remote/sound/" + name, { headers: { authorization: `Device ${bell.id}.${bell.key}` } }), e, {});
  assert.deepEqual(new Uint8Array(await r.arrayBuffer()), bytes);
  const big = await call(e, "PUT", "sound/" + name, { dev: master, headers: { "content-length": String(R.sound + 1) } });
  assert.equal(big.status, 413);
});

test("FCM: ký JWT, giữ access token, token hỏng thì xóa; kiểm API chỉ khóa APK gọi được", async () => {
  const { e, bell, master, fcm } = await setup();
  await call(e, "POST", `devices/${bell.id}/commands`, { dev: master, body: { type: "status" } });
  assert.ok(fcm.sent.some((m) => m.token === "tok-" + bell.id && m.t === "cmd"), "gửi được tin (access token đã có hoặc vừa lấy)");
  const before = fcm.tokens;
  await call(e, "POST", `devices/${bell.id}/commands`, { dev: master, body: { type: "status" } });
  assert.equal(fcm.tokens, before, "access token dùng lại");
  fcm.fcmStatus = 404;
  await call(e, "POST", `devices/${bell.id}/commands`, { dev: master, body: { type: "status" } });
  fcm.fcmStatus = 200;
  const n = fcm.sent.length;
  await call(e, "POST", `devices/${bell.id}/commands`, { dev: master, body: { type: "status" } });
  assert.equal(fcm.sent.length, n, "token hỏng đã xóa, không gửi nữa");
  assert.equal((await call(e, "POST", "fcm-check")).status, 401);
  assert.equal((await call(e, "POST", "fcm-check", { bearer: "sai" })).status, 401);
  fcm.fcmStatus = 400;
  assert.deepEqual((await call(e, "POST", "fcm-check", { bearer: APK_KEY })).j, { fcm: "on", code: 400 });
  assert.equal(fcm.sent.at(-1).validate, true);
  fcm.fcmStatus = 403;
  assert.equal((await call(e, "POST", "fcm-check", { bearer: APK_KEY })).j.fcm, "off");
  delete e.FCM_SERVICE_ACCOUNT;
  assert.equal((await call(e, "POST", "fcm-check", { bearer: APK_KEY })).j.fcm, "no-account");
});

test("kênh APK Bell Remote: tên BellRemote-*.apk, latest.json riêng; đường cũ giữ nguyên", async () => {
  const { e } = makeEnv();
  const put = (path, body, type) => worker.fetch(new Request("https://api.test/v1/apk/" + path, {
    method: "PUT", body, headers: { authorization: "Bearer " + APK_KEY, "content-type": type, "content-length": String(body.length) },
  }), e, {});
  const apk = new Uint8Array(100);
  assert.equal((await put("remote/VipassanaBell-1.4.apk", apk, "x")).status, 400);
  assert.equal((await put("remote-test/BellRemote-1.4-thu1.apk", apk, "x")).status, 200);
  assert.ok(e.BUCKET.m.has("apk/remote/test/BellRemote-1.4-thu1.apk"));
  const latest = JSON.stringify({ versionCode: 150, versionName: "1.4-thu1", file: "BellRemote-1.4-thu1.apk", sha256: "a".repeat(64), size: 100 });
  assert.equal((await put("remote-test/latest.json", latest, "application/json")).status, 200);
  assert.ok(e.BUCKET.m.has("apk/remote/test/latest.json"));
  assert.equal((await put("remote/latest.json", latest, "application/json")).status, 409, "kênh chính thức chưa có file");
  assert.equal((await put("test/BellRemote-1.4-thu1.apk", apk, "x")).status, 400, "kênh app chuông không nhận file Bell Remote");
  assert.equal((await put("release/VipassanaBell-1.4.apk", apk, "x")).status, 200);
  assert.equal((await put("khac/VipassanaBell-1.4.apk", apk, "x")).status, 404);
});

test("mã Worker không dùng dấu ` (triển khai qua API Cloudflare dán mã trong String.raw)", async () => {
  const { readFileSync } = await import("node:fs");
  for (const f of ["index.js", "remote.js"]) {
    const s = readFileSync(new URL("../src/" + f, import.meta.url), "utf8");
    assert.equal(s.includes("`"), false, f);
    assert.equal(s.includes("${"), false, f);
  }
});
