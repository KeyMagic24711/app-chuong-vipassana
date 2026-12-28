// Đồ giả dùng chung cho các test: D1 bằng node:sqlite, R2 và FCM giả.
import { createHash, generateKeyPairSync } from "node:crypto";
import { DatabaseSync } from "node:sqlite";
import assert from "node:assert/strict";
import worker from "../src/index.js";
import { PROTO } from "../src/remote.js";

export const sha = (b) => createHash("sha256").update(b).digest("hex");
export const MASTER = "ma-chu-thu-nghiem-123";
export const APK_KEY = "khoa-apk-thu";

/** D1 giả: prepare().bind().first()/all()/run() và batch() như D1 thật. */
export class FakeD1 {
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

export class FakeBucket {
  constructor() { this.m = new Map(); this.n = 0; }
  async head(k) { const o = this.m.get(k); return o ? { key: k, size: o.body.length, etag: o.etag, customMetadata: o.customMetadata } : null; }
  async get(k, opt = {}) {
    const o = this.m.get(k), r = opt.range || {}, from = r.offset || 0;
    return o ? { key: k, size: o.body.length, etag: o.etag, body: new Response(o.body.slice(from, r.length === undefined ? undefined : from + r.length)).body } : null;
  }
  async put(k, body, opt = {}) {
    const b = body instanceof Uint8Array ? body : typeof body === "string" ? new TextEncoder().encode(body) : new Uint8Array(await new Response(body).arrayBuffer());
    if (opt.onlyIf && opt.onlyIf.etagMatches !== (this.m.get(k) || {}).etag) return null;
    this.m.set(k, { body: b, etag: "e" + ++this.n, customMetadata: opt.customMetadata || {} });
    return { key: k, size: b.length };
  }
  async list({ prefix }) {
    return { objects: [...this.m.keys()].filter((k) => k.startsWith(prefix)).map((k) => ({ key: k, size: this.m.get(k).body.length, customMetadata: this.m.get(k).customMetadata })) };
  }
  async delete(k) { this.m.delete(k); }
}

const { privateKey } = generateKeyPairSync("rsa", { modulusLength: 2048 });
export const SA = JSON.stringify({ client_email: "fcm@thu.iam", project_id: "vipassana-thu", private_key: privateKey.export({ type: "pkcs8", format: "pem" }) });

/** FCM giả: ghi lại các tin đã gửi; `fcmStatus` đổi được mã trả về. */
export function fakeFcm(state) {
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

export function makeEnv() {
  const fcm = { sent: [], tokens: 0, fcmStatus: 200 };
  const clock = { t: 1_800_000_000_000 };
  const e = {
    DB: new FakeD1(), BUCKET: new FakeBucket(), MASTER_KEY_SHA256: sha(MASTER), APK_KEY_SHA256: sha(APK_KEY),
    FCM_SERVICE_ACCOUNT: SA, FCM_FETCH: fakeFcm(fcm), NOW: () => clock.t,
  };
  return { e, fcm, clock };
}

export async function call(e, method, path, { dev, body, bearer, headers = {} } = {}) {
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

export async function reg(e, kind, name = "") {
  const r = await call(e, "POST", "register", { body: { kind, name, app: "1.4", proto: PROTO } });
  assert.equal(r.status, 200);
  const dev = { id: r.j.id, key: r.j.key };
  await call(e, "POST", "me", { dev, body: { token: "tok-" + r.j.id, proto: PROTO } });
  return dev;
}

export async function setup() {
  const s = makeEnv();
  const bell = await reg(s.e, "bell", "Thiền đường Nam");
  const bell2 = await reg(s.e, "bell", "Thiền đường Nữ");
  const master = await reg(s.e, "remote", "Máy chủ");
  const other = await reg(s.e, "remote", "Điện thoại phụ");
  assert.equal((await call(s.e, "POST", "master/activate", { dev: master, body: { code: "  " + MASTER + " " } })).status, 200);
  return { ...s, bell, bell2, master, other };
}

export async function pair(e, bell, remote, ok = true) {
  const code = (await call(e, "POST", "pair/new", { dev: bell })).j.code;
  const c = await call(e, "POST", "pair/claim", { dev: remote, body: { code: code.slice(0, 4).toLowerCase() + " " + code.slice(4) } });
  assert.equal(c.status, 200);
  const p = await call(e, "GET", "pair/pending", { dev: bell });
  assert.equal(p.j.pending.remote.id, remote.id);
  await call(e, "POST", "pair/confirm", { dev: bell, body: { code, ok } });
  return code;
}
