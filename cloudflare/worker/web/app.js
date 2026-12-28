// Web quản trị 2.0 (Mẫu 118). Mã thật của trang; tools/dung-web.mjs gói thành src/web_app.js.
// Mọi chữ lấy từ máy chủ, tên máy, tên bài đều đi qua E() trước khi vào trang.
{
const OPEN = "audio/group-sittings/00 GS Opening.enc";
const P = {bell:'M6 9a6 6 0 0 1 12 0c0 6 2 7 2 8H4c0-1 2-2 2-8M10 20.5a2.2 2.2 0 0 0 4 0',cal:'M4 6h16v14H4zM4 10.5h16M8.5 3.5v4M15.5 3.5v4',note:'M9 18V6l10-2v12M9 18a2.8 2.8 0 1 1-2.8-2.8A2.8 2.8 0 0 1 9 18M19 16a2.8 2.8 0 1 1-2.8-2.8A2.8 2.8 0 0 1 19 16',grid:'M7 3.5h10v17H7zM11 17.5h2',lock:'M6 11h12v9H6zM8.5 11V8a3.5 3.5 0 0 1 7 0v3',gear:'M4 7h9M17 7h3M4 17h3M11 17h9M15 5v4M9 15v4',find:'M11 4.5a6.5 6.5 0 1 0 0 13 6.5 6.5 0 0 0 0-13M16 16l4 4',x:'M6.5 6.5l11 11M17.5 6.5l-11 11',more:'M5 12h.01M12 12h.01M19 12h.01',play:'M8.5 5.5l10 6.5-10 6.5z',pause:'M8.5 6v12M15.5 6v12',up:'M12 19V6M6.5 11 12 5.5 17.5 11',down:'M12 5v13M6.5 13l5.5 5.5 5.5-5.5',del:'M5 7h14M10 4h4M7 7l1 13h8l1-13',plus:'M12 5.5v13M5.5 12h13',edit:'M5 19l1-4L16 5l3 3L9 18zM14 7l3 3',copy:'M9 9h11v11H9zM5 15H4V4h11v1',swap:'M4 8h15l-3.5-3.5M20 16H5l3.5 3.5',undo:'M5 9h9a5 5 0 0 1 0 10H9M5 9l4-4M5 9l4 4',layers:'M12 4l9 5-9 5-9-5zM3 14l9 5 9-5',star:'M12 4l2.4 5 5.6.7-4 3.9 1 5.4-5-2.7-5 2.7 1-5.4-4-3.9 5.6-.7z',sun:'M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8M12 3v1.5M12 19.5V21M3 12h1.5M19.5 12H21M5.6 5.6l1 1M17.4 17.4l1 1M18.4 5.6l-1 1M6.6 17.4l-1 1',menu:'M4 7h16M4 12h16M4 17h16'};
const I = (n) => `<svg class="i" viewBox="0 0 24 24" aria-hidden="true"${n == 'more' ? ' style="stroke-width:3.2"' : ''}><path d="${P[n]}"/></svg>`;
const E = (s) => String(s ?? '').replace(/[&<>"']/g, (c) => '&#' + c.charCodeAt() + ';');
const $ = (q) => document.querySelector(q), $$ = (q) => [...document.querySelectorAll(q)];
const cp = (o) => JSON.parse(JSON.stringify(o)), J = JSON.stringify, pad = (n) => String(n).padStart(2, '0');
const sec = (t) => { const a = t.split(':'); return a[0] * 3600 + a[1] * 60; };
const hm = (s) => pad(Math.floor(s / 3600) % 24) + ':' + pad(Math.floor(s % 3600 / 60));
const hms = (s) => hm(s) + (Math.round(s) % 60 ? ':' + pad(Math.round(s) % 60) : '');
const ms = (s) => { s = Math.round(s); return s >= 3600 ? Math.floor(s / 3600) + ':' + pad(Math.floor(s % 3600 / 60)) + ':' + pad(s % 60) : Math.floor(s / 60) + ':' + pad(s % 60); };
const nz = (s) => s.toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/đ/g, 'd');
const tm = (v) => { const m = v.trim().match(/^(\d{1,2})[:hg. ]?(\d{2})?$/); if (!m) return null; const h = +m[1], p = +(m[2] || 0); return h < 24 && p < 60 ? pad(h) + ':' + pad(p) : null; };
const durS = (s) => String(s || '').split(':').reduce((a, x) => a * 60 + (+x || 0), 0);
const clock = (t) => { const d = new Date(t); return pad(d.getHours()) + ':' + pad(d.getMinutes()); };
const sameDay = (a, b) => new Date(a).toDateString() == new Date(b).toDateString();
const when = (t) => sameDay(t, Date.now()) ? clock(t) : clock(t) + ' ngày ' + new Date(t).getDate() + '/' + (new Date(t).getMonth() + 1);
const ago = (t) => { if (!t) return 'chưa thấy'; const m = Math.round((Date.now() - t) / 60000); return m < 2 ? 'vừa xong' : m < 60 ? m + ' phút trước' : m < 1440 ? Math.round(m / 60) + ' giờ trước' : Math.round(m / 1440) + ' ngày trước'; };
const epoch = () => { const d = new Date(); return Math.round(Date.UTC(d.getFullYear(), d.getMonth(), d.getDate()) / 864e5); };
const nid = () => 'x' + Math.random().toString(36).slice(2, 10);
const wait = (t) => new Promise((ok) => setTimeout(ok, t));

// ───── Gọi máy chủ ─────
const raw = async (method, path, body, file) => {
  const o = { method, headers: {} };
  if (file) o.body = file;
  else if (body !== undefined) { o.body = J(body); o.headers['content-type'] = 'application/json'; }
  let r;
  try { r = await fetch('/quan-tri/api/' + path, o); } catch (e) { return { ok: false, status: 0, j: { error: 'Không có mạng' } }; }
  let j = {};
  try { j = await r.json(); } catch (e) {}
  if (r.status == 401) { leaving = true; location.reload(); }
  return { ok: r.ok, status: r.status, j };
};
/** Gọi và báo lỗi nếu hỏng. Trả nội dung, hoặc null. */
const api = async (...a) => { const r = await raw(...a); if (r.ok) return r.j; toast(r.j.error || 'Lỗi ' + r.status); return null; };
const U = encodeURIComponent;
let leaving = false;

// ───── Dữ liệu ─────
let apps = [], gone = [], dev = [], khoa = [], groups = [], songs = [], bin = [], use = [], tpls = [], me = { email: '', ban: {} };
const snaps = new Map(); // lịch của từng máy chuông, tải khi mở máy đó
const S = { tab: 'tb', app: '', fl: 'all', fq: '', dev: '', df: 'all', ed: false, tpl: '', day: 0, grp: 'all', flt: 'all', q: '', sel: new Set(), kh: '', tk: 0, kd: 0, up: null, sheet: false, count: null, ready: false };

const loadFleet = async () => {
  let items = [], dead = [], from = 0;
  while (from !== null && from !== undefined) { const r = await raw('GET', 'khoa/may?from=' + from); if (!r.ok) return false; items = items.concat(r.j.items); dead = dead.concat(r.j.gone); from = r.j.next; }
  apps = items; gone = dead;
  if (!A2(S.app)) S.app = apps[0]?.key || '';
  return true;
};
const loadDev = async () => {
  const r = await raw('GET', 'dk/devices');
  if (!r.ok) return false;
  dev = r.j.items || [];
  if (!D(S.dev)) S.dev = (dev.find((d) => d.sao) || dev[0])?.id || '';
  return true;
};
const loadKhoa = async () => { const r = await raw('GET', 'khoa/khoa'); if (!r.ok) return false; khoa = r.j.items; if (!K(S.kh)) S.kh = khoa[0]?.id || ''; return true; };
const loadKho = async () => {
  const r = await raw('GET', 'kho');
  if (!r.ok) return false;
  groups = r.j.groups.map((g) => ({ id: g.id, n: g.name || g.id }));
  songs = r.j.groups.flatMap((g) => g.items.map((i) => ({ id: i.key, was: i.was || [], g: g.id, t: i.title, d: durS(i.duration), z: Math.max(1, Math.round((i.size_bytes || 0) / 1048576)), enc: !!i.encrypted })));
  bin = r.j.rac; use = r.j.may;
  S.sel = new Set([...S.sel].filter((id) => songs.some((s) => s.id == id)));
  if (!['all', 'bin'].includes(S.grp) && !groups.some((g) => g.id == S.grp)) S.grp = 'all';
  return true;
};
const loadMau = async () => {
  const r = await raw('GET', 'mau');
  if (!r.ok) return false;
  tpls = r.j.items.map((t) => { const o = T(t.id); return o && dirtyT(o) ? { ...o, pub: t.pub, ver: t.ver } : tplOf(t); });
  if (!T(S.tpl)) S.tpl = tpls[0]?.id || '';
  return true;
};
const loadMe = async () => { const r = await raw('GET', 'toi'); if (!r.ok) return false; me = r.j; return true; };
const tplOf = (t) => ({ id: t.id, n: t.name, data: t.data, srv: J([t.name, t.data]), pub: t.pub, ver: t.ver, at: t.at });
const T = (id) => tpls.find((t) => t.id == id), D = (id) => dev.find((d) => d.id == id), K = (id) => khoa.find((k) => k.id == id);
const A2 = (key) => apps.find((a) => a.key == key) || gone.find((a) => a.key == key);
const dirtyT = (t) => J([t.n, t.data]) != t.srv;
const song = (ref) => songs.find((s) => s.id == ref || s.was.includes(ref)), inG = (g) => songs.filter((s) => s.g == g), G = (id) => groups.find((g) => g.id == id)?.n || '';

// ───── Bài và phần ghép. Mã bài: raw:bell_3, đường dẫn trong kho, hoặc r:<số> là nhạc riêng của máy. ─────
const BELLS = { 1: 12, 3: 32, 6: 61, 9: 90 };
const own = (ref) => { const s = snaps.get(S.dev); return s && s.rings.get(ref); };
const tone = (ref) => {
  const m = /^raw:bell_(\d)$/.exec(ref);
  if (m) return { t: m[1] + ' tiếng', d: BELLS[m[1]] || 32 };
  if (ref == OPEN) return { t: 'Mở đầu thiền chung', d: 296 };
  const s = song(ref) || own(ref);
  if (s) return s;
  const b = bin.find((x) => x.key == ref);
  return b ? { t: b.title + ' (đã bỏ khỏi kho)', d: durS(b.duration), lost: true } : { t: 'Bài không còn', d: 0, lost: true };
};
const one = (ref) => ({ items: [[ref]], when: 'seq' });
const mode = (p) => p.rotate ? 'rot' : p.byDay ? 'day' : 'one';
/** Số ngày của khóa đang xem: phần "mỗi ngày một bài" lấy bài theo số này. */
const cday = () => { if (S.tab == 'mau') { const t = T(S.tpl); return t ? S.day - (t.data.course ? t.data.startIndex : 0) : 1; } const s = snaps.get(S.dev), p = s && s.prog; return p ? s.view - (p.isCourse ? p.startIndex || 0 : -1) : 1; };
const cur1 = (p) => p.items[p.byDay && p.items.length > 1 ? Math.min(Math.max(cday() - 1, 0), p.items.length - 1) : Math.min(p.idx || 0, p.items.length - 1)] || [];
const dur = (p) => cur1(p).reduce((a, r) => a + tone(r).d, 0);
const grpOf = (p) => { const s = song(p.items[0]?.[0]); return s ? s.g : p.g || groups[0]?.id || ''; };
const pn = (p) => mode(p) == 'one' ? p.items[0].map((r) => tone(r).t).join(' rồi ') : (G(grpOf(p)) || 'Nhạc') + (p.byDay ? ', mỗi ngày một bài' : ', xoay vòng');
const plan = (b) => { let e = 0; return b.p.map((p, i) => { const d = dur(p), a = p.when == 'end' ? sec(i ? p.at || b.t : b.t) - d : !i ? sec(b.t) : p.when == 'seq' ? e : sec(p.at || b.t), hit = i && a < e - .5 ? e - a : 0; e = a + d; return { a, e, d, hit }; }); };
const sum = (b) => b.p.length == 1 ? pn(b.p[0]) : `${b.p.length} phần: ` + b.p.map((p) => mode(p) == 'one' ? pn(p) : G(grpOf(p)) || 'Nhạc').join(', ');
const pk1 = (p) => [p.items, p.when || 'seq', p.when && p.when != 'seq' ? p.at || '' : '', !!p.rotate, !!p.byDay];
const same = (a, b) => J([a.t, a.n, !!a.on, a.p.map(pk1)]) == J([b.t, b.n, !!b.on, b.p.map(pk1)]);
const diffDay = (name, now, old) => {
  const r = [];
  now.forEach((b) => {
    const x = old.find((y) => y.id == b.id);
    if (!x) return r.push([name, `Thêm ${b.t} ${b.n}`]);
    if (same(b, x)) return;
    const w = [];
    if (b.t != x.t) w.push(`${x.t} thành ${b.t}`);
    if (b.n != x.n) w.push(`tên “${b.n}”`);
    if (!!b.on != !!x.on) w.push(b.on ? 'bật' : 'tắt');
    if (J(b.p.map(pk1)) != J(x.p.map(pk1))) w.push('âm thanh: ' + sum(b));
    r.push([name, x.n + ': ' + w.join('; ')]);
  });
  old.forEach((x) => now.some((b) => b.id == x.id) || r.push([name, `Xóa ${x.t} ${x.n}`]));
  return r;
};
/** Các chỗ khác nhau giữa bản đang sửa và bản đang phát hành của một lịch mẫu. */
const diffT = (t) => {
  if (!t.pub) return [];
  const o = t.pub, r = [], a = t.data.days, b = o.days;
  if (t.n != o.name) r.push(['Tên lịch', `${o.name} thành ${t.n}`]);
  if (a.length != b.length) r.push(['Số ngày', `${b.length} thành ${a.length}`]);
  const key = (d) => J(d.bells.map((x) => x.id));
  a.forEach((d, i) => {
    const old = b.find((x) => key(x) == key(d)) || b[i], n = dayName(t, i);
    if (!old) return r.push([n, 'Ngày mới, ' + d.bells.length + ' chuông']);
    if ((d.label || '') != (old.label || '')) r.push([n, `Tên ngày “${d.label || 'trống'}”`]);
    r.push(...diffDay(n, d.bells, old.bells));
  });
  return r;
};
const dayName = (t, i) => { const d = t.data; return d.days.length == 1 && !d.course ? 'Hằng ngày' : 'Ngày ' + (d.course ? i - d.startIndex : i + 1); };
const refsOf = (days) => new Set(days.flatMap((d) => d.bells).flatMap((b) => b.p).flatMap((p) => p.items.flat()));
const hits = (s, set) => [s.id, ...s.was].some((k) => set.has(k));
const usedT = (s) => tpls.filter((t) => hits(s, refsOf(t.data.days)) || (t.pub && hits(s, refsOf(t.pub.days)))).map((t) => t.n);
const usedD = (s) => use.filter((d) => hits(s, new Set(d.keys))).map((d) => d.name || 'Máy chưa đặt tên');

// ───── Lịch của một máy chuông (gói dữ liệu máy gửi lên) ─────
const unpack = async (s) => { const b = Uint8Array.from(atob(s), (c) => c.charCodeAt(0)); return JSON.parse(await new Response(new Blob([b]).stream().pipeThrough(new DecompressionStream('gzip'))).text()); };
const pack = async (o) => {
  const b = new Uint8Array(await new Response(new Blob([J(o)]).stream().pipeThrough(new CompressionStream('gzip'))).arrayBuffer());
  let s = '';
  for (let i = 0; i < b.length; i += 8192) s += String.fromCharCode.apply(null, b.subarray(i, i + 8192));
  return btoa(s);
};
/** Các chương trình nên cho sửa: đang chạy, sắp chạy, chuông riêng hôm nay, mẫu có trên máy. */
const programs = (data) => {
  const def = (data.prefs || {}).defaultProgramId, t = epoch(), out = [];
  (data.program || []).forEach((p) => {
    if (p.runOf == null) {
      if (p.forDay == null) out.push({ p, n: p.name + (p.id == def ? ' (ngày thường)' : ''), rank: p.id == def ? 2 : 4, today: 0 });
      else if (p.forDay == t) out.push({ p, n: 'Riêng hôm nay: ' + p.name, rank: 0, today: 0 });
      return;
    }
    (data.course_run || []).forEach((r) => {
      if (r.copyId != p.id) return;
      const start = r.startDay - (p.isCourse ? p.startIndex || 0 : 0), end = start + (r.dayCount || p.dayCount) - 1;
      if (t <= end) out.push({ p, n: (t >= start ? 'Đang chạy: ' : 'Sắp chạy: ') + r.name, rank: t >= start ? 1 : 3, today: t >= start ? t - start : -1 });
    });
  });
  return out.sort((a, b) => a.rank - b.rank);
};
const devDay = (p, i) => { const l = String(p.dayLabels || '').split('\n')[i] || '', n = p.dayCount == 1 && !p.isCourse ? 'Hằng ngày' : 'Ngày ' + (p.isCourse ? i - (p.startIndex || 0) : i + 1); return !p.numbered && p.numbered !== undefined ? { n: l || n, l: '' } : { n, l }; };
const partIn = (s, x) => { const i = x.timing ?? 1; return { items: (x.items || []).map((l) => l.map((id) => s.ref.get(id) || 'r:' + id)), when: i == 2 ? 'end' : i == 1 ? 'at' : 'seq', at: hm(x.sec || 0), rotate: !!x.rotate, byDay: !!x.byDay, idx: x.idx || 0, src: x }; };
/** Chuông của một ngày, đổi sang dạng chung với lịch mẫu. */
const bellIn = (s, b) => {
  let ext = null;
  try { ext = b.parts ? JSON.parse(b.parts) : null; } catch (e) {}
  const p = ext && ext.parts && ext.parts.length ? ext.parts.map((x) => partIn(s, x)) : [one(s.ref.get(b.ringtoneId) || 'r:' + b.ringtoneId)];
  if (p[0].when == 'at') p[0].when = 'seq';
  return { id: 'd' + b.id, t: pad(b.hour) + ':' + pad(b.minute), n: b.name, on: !!b.enabled, p, raw: b };
};
const openSnap = async (id, force) => {
  const d = D(id);
  if (!d) return null;
  const old = snaps.get(id);
  if (old && !force && (old.rev === d.rev || devDirty(old))) return old;
  const r = await raw('GET', 'dk/devices/' + id + '/snapshot');
  if (!r.ok) return null;
  let data;
  try { data = await unpack(r.j.data); } catch (e) { toast('Trình duyệt này không đọc được lịch, hãy cập nhật trình duyệt'); return null; }
  const s = { id, rev: r.j.rev, at: r.j.at, data, ref: new Map(), rings: new Map(), days: new Map() };
  (data.ringtone || []).forEach((x) => {
    const ref = x.builtIn ? x.uri : x.remoteKey ? song(x.remoteKey)?.id || x.remoteKey : 'r:' + x.id;
    s.ref.set(x.id, ref);
    if (!x.builtIn) s.rings.set(ref, { t: x.name, d: (x.durationMs || 0) / 1000 });
  });
  s.list = programs(data);
  pickProg(s, s.list[0]?.p.id);
  snaps.set(id, s);
  return s;
};
const pickProg = (s, pid) => { const x = s.list.find((y) => y.p.id == pid) || s.list[0]; if (!x) return; s.prog = x.p; s.pn = x.n; s.today = x.today; s.view = Math.max(0, Math.min(x.p.dayCount - 1, x.today)); };
const base = (s, pid, day) => s.data.bell.filter((b) => b.programId == pid && b.day == day).map((b) => bellIn(s, b));
/** Chuông của ngày đang sửa: lần đầu đụng tới thì chép từ gói của máy. */
const dayOf = (s, day) => { const k = s.prog.id + ':' + day; if (!s.days.has(k)) s.days.set(k, base(s, s.prog.id, day)); return s.days.get(k); };
const devDiff = (s) => s ? [...s.days].flatMap(([k, now]) => { const [pid, day] = k.split(':').map(Number), p = s.data.program.find((x) => x.id == pid); return diffDay(devDay(p, day).n, now, base(s, pid, day)); }) : [];
const devDirty = (s) => devDiff(s).length > 0;
const fileOf = (key) => 'kho_' + key.replace(/^audio\//, '').replace(/\//g, '_').replace(/[^\p{L}\p{N} ._()&,-]/gu, '_');
/** Ghép các chỗ đã sửa vào gói của máy. Chuông không đổi thì giữ nguyên từng chữ. */
const buildSnap = (s) => {
  const data = cp(s.data), ids = new Map([...s.ref].map(([id, ref]) => [ref, id]));
  const ring = (ref) => {
    if (ids.has(ref)) return ids.get(ref);
    const x = tone(ref), id = data.ringtone.reduce((m, r) => Math.max(m, r.id), 0) + 1;
    if (/^raw:/.test(ref) || /^r:/.test(ref)) throw new Error('Máy này không có âm thanh ' + x.t);
    data.ringtone.push({ id, name: x.t, uri: 'file:' + fileOf(ref), durationMs: Math.round(x.d * 1000), builtIn: 0, createdAt: Date.now(), remoteKey: ref });
    ids.set(ref, id);
    return id;
  };
  let next = data.bell.reduce((m, b) => Math.max(m, b.id), 0);
  s.days.forEach((now, k) => {
    const [pid, day] = k.split(':').map(Number), old = base(s, pid, day);
    data.bell = data.bell.filter((b) => b.programId != pid || b.day != day || now.some((x) => x.id == 'd' + b.id));
    now.forEach((x) => {
      const was = old.find((o) => o.id == x.id);
      if (was && same(was, x)) return;
      const parts = x.p.map((p, i) => {
        const o = p.src || {}, at = sec(p.at || x.t);
        return { items: p.items.map((l) => l.map(ring)), rotate: !!p.rotate, timing: p.when == 'end' ? 2 : p.when == 'at' || !i ? 1 : 0, sec: i && p.when != 'seq' ? (o.sec != null && hm(o.sec) == p.at ? o.sec : at) : o.sec || 0, idx: Math.min(o.idx || 0, p.items.length - 1), played: o.played ?? -1, ...(p.byDay ? { byDay: true } : {}), ...(o.disabled ? { disabled: true } : {}) };
      });
      const plain = parts.length == 1 && x.p[0].items.length == 1 && x.p[0].items[0].length == 1 && x.p[0].when == 'seq' && !x.p[0].rotate && !x.p[0].byDay;
      const [hour, minute] = x.t.split(':').map(Number);
      const set = { hour, minute, name: x.n, ringtoneId: parts[0].items[0][0], enabled: x.on ? 1 : 0, parts: plain ? null : J({ mode: parts.length > 1 || x.p[0].byDay ? 1 : x.p[0].rotate ? 2 : 0, parts }) };
      if (was) Object.assign(data.bell.find((b) => 'd' + b.id == x.id), set);
      else data.bell.push({ id: ++next, programId: pid, day, originId: null, ...set });
    });
  });
  return data;
};

// ───── Máy ─────
const bellApp = (d) => apps.find((a) => a.bell == d.id);
const nameOf = (d) => d.name || bellApp(d)?.model || 'Máy chưa đặt tên', appName = (a) => a.name || a.model || 'Máy chưa đặt tên';
const lost = (d) => !d.seen || Date.now() - d.seen > 36e5, old = (a) => !a.seen || Date.now() - a.seen > (a.kind == 'bell' ? 36e5 : 7 * 864e5);
const st = (d) => d.status || {}, low = (d) => st(d).battery >= 0 && st(d).battery < 20 && !st(d).charging, missed = (d) => (st(d).missed || [])[0];
const latest = (k) => me.ban[k] || '', behind = (a) => !!latest(a.kind) && !!a.app && cmpV(a.app, latest(a.kind)) < 0;
const cmpV = (a, b) => { const f = (v) => { const m = /^(\d+)\.(\d+)(?:\.(\d+))?([a-z]?)/.exec(v) || [0, 0, 0, 0, '']; return [+m[1], +m[2], +(m[3] || 0), m[4].charCodeAt(0) || 0]; }; const x = f(a), y = f(b); for (let i = 0; i < 4; i++) if (x[i] != y[i]) return x[i] - y[i]; return 0; };
/** Máy còn dùng app trước 2.0. */
const before2 = () => apps.filter((a) => a.kind == 'bell' && a.app && cmpV(a.app, '2.0') < 0);
const NAV = [['tb', 'Tất cả thiết bị', 'grid', () => apps.length], ['may', 'Máy chuông', 'bell', () => dev.length], ['mau', 'Lịch mẫu', 'cal', () => tpls.length], ['am', 'Kho âm thanh', 'note', () => songs.length], 0, ['hdt', 'Hướng dẫn thiền', 'lock', () => khoa.length]];

// ───── Mảnh dùng chung ─────
const B = (a, t, c = '', i = '', x = '') => `<button class="bt ${c}" data-a="${a}" ${x}>${i ? I(i) : ''}${t}</button>`;
const X = (a, i, l, x = '') => `<button class="ic" data-a="${a}" aria-label="${E(l)}" title="${E(l)}" ${x}>${I(i)}</button>`;
const seg = (a, o, v, x = '') => `<div class="seg">${o.map((k) => `<button data-a="${a}" data-v="${E(k[0])}" ${x} class="${k[0] == v ? 'on' : ''} ${k[2] || ''}" aria-pressed="${k[0] == v}">${k[1]}</button>`).join('')}</div>`;
const chips = (a, o, v, s = '') => `<div class="chips" ${s}>${o.map((k) => `<button class="chip ${k[0] == v ? 'on' : ''}" data-a="${a}" data-v="${k[0]}" aria-pressed="${k[0] == v}">${k[1]}</button>`).join('')}</div>`;
const opt = (o, v) => o.map((k) => `<option value="${E(k[0])}"${k[0] == v ? ' selected' : ''}>${E(k[1])}</option>`).join('');
const pk = (c, o, v) => `<div class="pk"><select class="in" id="pk-${c}" data-c="${c}" aria-label="Chọn">${opt(o, v)}</select></div>`;
const top = (h, s, end = '') => `<header class="top"><h1>${h}</h1>${s}<div class="end">${end}</div></header>`;
const empty = (t) => `<p class="mu" style="padding:28px 12px">${t}</p>`;
const table = (l, was) => l.length ? `<table class="tb"><thead><tr><th style="width:92px">Giờ</th><th>Tên chuông</th><th style="width:40%">Âm thanh</th><th style="width:60px">Bật</th><th style="width:52px"></th></tr></thead><tbody>${[...l].sort((a, b) => sec(a.t) - sec(b.t)).map((b) => { const o = was?.find((x) => x.id == b.id), c = was && (!o || !same(o, b)), bad = b.p.some((p) => p.items.flat().some((r) => tone(r).lost)); return `<tr data-id="${E(b.id)}"><td><input class="ce t" id="t${E(b.id)}" data-c="bt" value="${b.t}" inputmode="numeric" maxlength="5" aria-label="Giờ chuông"></td><td><div class="row"><input class="ce ${b.on ? '' : 'off'}" id="n${E(b.id)}" data-c="bn" value="${E(b.n)}" maxlength="60" aria-label="Tên chuông">${c ? '<span class="dot wa" title="Đã sửa"></span>' : ''}</div></td><td><button class="snd ${b.p.length > 1 ? 'm' : ''} ${bad ? 'badc' : ''}" data-a="combo">${I(b.p.length > 1 ? 'layers' : 'note')}<span class="cut">${E(sum(b))}</span></button></td><td><input type="checkbox" class="sw" data-c="bon" ${b.on ? 'checked' : ''} aria-label="Bật chuông"></td><td>${X('bdel', 'del', 'Xóa chuông')}</td></tr>`; }).join('')}</tbody></table>` : empty('Ngày này chưa có chuông nào.');
const dayRow = (ds, v, a, add) => `<div class="days">${ds.map((d, i) => `<button class="day ${i == v ? 'on' : ''}" data-a="${a}" data-v="${i}">${E(d.n)}<small>${E(d.l || d.c)}</small></button>`).join('')}${add ? B(add, 'Thêm ngày', 'q', 'plus') : ''}</div>`;

// ───── 1. Tất cả thiết bị ─────
const FL = [['all', 'Tất cả', () => 1], ['bell', 'Vipassana Bell', (d) => d.kind == 'bell'], ['remote', 'Bell Remote', (d) => d.kind == 'remote'], ['hdt', 'Có Hướng dẫn thiền', (d) => d.khoa.length], ['old', 'Lâu chưa liên hệ', old], ['upd', 'Cần cập nhật', behind]];
const kindOf = (a) => a.kind == 'bell' ? 'Vipassana Bell' : 'Bell Remote';
const tbList = () => (S.fl == 'gone' ? gone : apps.filter(FL.find((f) => f[0] == S.fl)[2])).filter((d) => nz([appName(d), d.code, d.model, d.app].join(' ')).includes(nz(S.fq)));
const tbTable = () => {
  const l = tbList();
  return l.length ? `<table class="cl tf"><thead><tr><th>Thiết bị</th><th>Phiên bản</th><th>App</th><th>Liên hệ cuối</th><th>Hướng dẫn thiền</th></tr></thead><tbody>${l.map((d) => { const o = old(d), s = ago(d.seen); return `<tr data-a="app" data-id="${E(d.key)}" class="${d.key == S.app ? 'on' : ''}" tabindex="0"><td><div class="row" style="gap:7px">${d.sao ? `<span class="stars" title="Hay dùng">${I('star')}</span>` : ''}<b class="b cut">${E(appName(d))}</b></div><span class="mu sm">${E([d.code, d.name ? d.model : ''].filter(Boolean).join(', ') || 'Chưa có mã')}</span></td><td><span class="pill ${behind(d) ? 'wa' : 'ok'} num">${E(d.app || '?')}</span></td><td class="mu">${kindOf(d)}</td><td><span class="row" style="gap:8px"><span class="dot ${o ? 'bad' : 'ok'}"></span><span class="${o ? 'badc' : 'mu'}">${s[0].toUpperCase() + s.slice(1)}</span></span></td><td>${d.khoa.length ? `<span class="row wrap" style="gap:5px">${d.khoa.map((k) => `<span class="pill ac">${E(K(k)?.name || 'Khóa đã xóa')}</span>`).join('')}</span>` : '<span class="mu hm">Chưa cấp</span>'}</td></tr>`; }).join('')}</tbody></table>` : empty('Không có thiết bị nào khớp.');
};
const close = () => X('shut', 'x', 'Đóng').replace('class="ic"', 'class="ic x"');
const inspApp = () => {
  const a = A2(S.app);
  if (!a) return '<p class="mu">Chọn một thiết bị để xem.</p>';
  if (!apps.includes(a)) return `<div class="row"><h2 class="gr">${E(appName(a))}</h2>${close()}</div><p class="mu">Đã xóa ${ago(a.at)}. Lấy lại được trong 30 ngày, giữ nguyên quyền cũ.</p>${B('aback', 'Lấy lại máy này', 'p full', 'undo')}`;
  const d = a.bell && D(a.bell), s = d ? st(d) : {};
  return `<div><div class="row"><input class="ce big gr" id="an" data-c="an" value="${E(appName(a))}" maxlength="60" aria-label="Tên máy">${close()}</div><p class="mu sm">${kindOf(a)} ${E(a.app)}${a.code ? ', mã ' + E(a.code) : ''}</p><p class="mu sm">${E(a.model || '')}${a.model ? ', ' : ''}liên hệ ${ago(a.seen)}</p></div>
<div class="sec"><h2>Hướng dẫn thiền</h2>${!a.id ? '<p class="mu sm">Cần cập nhật app trên máy này rồi mới cấp quyền được.</p>' : khoa.map((k) => `<label class="row"><span class="gr">${E(k.name)}${k.nhap ? ' <span class="mu sm">(nháp)</span>' : ''}</span><input type="checkbox" class="sw" data-c="grant" data-v="${E(k.id)}" ${a.khoa.includes(k.id) ? 'checked' : ''}></label>`).join('') || '<p class="mu sm">Chưa có khóa nào.</p>'}${a.id && a.kind == 'bell' && a.khoa.length ? `<div class="kv"><span>Mật khẩu vào</span><span>${a.vao ? a.tu ? 'Máy tự đặt' : 'Bạn đặt' : 'Chưa có'}</span></div>${B('pw', 'Đặt mật khẩu mới', 'full', 'lock')}` : ''}${a.khoa.length ? B('revoke', 'Thu hồi toàn bộ quyền', 'r full') : ''}</div>
${a.kind == 'bell' ? `<div class="sec"><h2>Máy chuông</h2>${d ? `<div><div class="kv"><span>Pin</span><span class="${low(d) ? 'badc b' : ''}">${s.battery >= 0 ? s.battery + '%' : 'Chưa rõ'}${s.charging ? ', đang sạc' : ''}</span></div><div class="kv"><span>Âm lượng</span><span>${s.volume ? s.volume + '%' : 'Chưa rõ'}</span></div><div class="kv"><span>Mã PIN</span><span>${s.askPassword ? 'Đang bật' : 'Đang tắt'}</span></div></div>${B('ctl', 'Mở điều khiển', 'p full', 'bell')}<div class="two">${B('pin', 'Mã PIN')}${B('bk', 'Sao lưu')}</div>${behind(a) ? B('upd', 'Gửi bản cập nhật ' + E(latest('bell')), 'full') : ''}` : '<p class="mu sm">Máy này chưa bật điều khiển từ xa.</p>'}</div>` : behind(a) ? `<div class="sec"><p class="sm mu">Đã có Bell Remote ${E(latest('remote'))}. App này tự báo khi có bản mới, web không gửi cập nhật được.</p></div>` : ''}
<div class="sec">${B('adel', 'Xóa khỏi danh sách', 'q r full', 'del')}</div>`;
};
const tb = () => top('Tất cả thiết bị', `<span class="pill ok h">${apps.filter((d) => !old(d)).length} máy đang liên hệ</span>`, `<div class="srb">${I('find')}<input class="in sr" id="fq" data-i="fq" placeholder="Tên, mã, dòng máy, phiên bản" aria-label="Tìm thiết bị" value="${E(S.fq)}"></div>`) + `<div class="split s2"><main class="pane main">${chips('fl', [...FL.map((f) => [f[0], f[1] + ' ' + apps.filter(f[2]).length]), ['gone', 'Đã xóa ' + gone.length]], S.fl)}<div id="tbl" style="margin-top:12px">${tbTable()}</div></main><aside class="pane insp ${S.sheet ? 'show' : ''}">${inspApp()}</aside></div>`;

// ───── 2. Máy chuông ─────
const may = () => {
  const d = D(S.dev);
  if (!d) return top('Máy chuông', '') + `<div class="split"><main class="pane main">${empty('Chưa có máy chuông nào bật điều khiển từ xa. Bật ở app Vipassana Bell, mục Cài đặt.')}</main></div>`;
  const s = snaps.get(d.id), v = st(d), n = v.next, ch = devDiff(s), off = v.pauseUntil > Date.now() ? v.pauseUntil : 0, m = missed(d), w = n ? Math.max(0, Math.round((n.at - Date.now()) / 60000)) : 0;
  const list = dev.filter((x) => S.df == 'all' || (S.df == 'star' ? x.sao : lost(x) || low(x) || missed(x)));
  const side = `<aside class="pane side">${chips('df', [['all', 'Tất cả'], ['star', 'Hay dùng'], ['warn', 'Chú ý']], S.df, 'style="padding:4px 2px 8px;gap:4px;--cp:10px"')}${list.map((x) => `<button class="li ${x.id == S.dev ? 'on' : ''}" data-a="dev" data-id="${E(x.id)}"><span class="dot ${lost(x) ? 'bad' : low(x) || missed(x) ? 'wa' : 'ok'}"></span><div><b class="cut">${E(nameOf(x))}</b><span class="sm ${lost(x) || low(x) ? 'badc' : 'mu'}">${lost(x) ? 'Mất liên hệ ' + ago(x.seen).replace(' trước', '') : missed(x) ? 'Có chuông lỡ' : st(x).battery >= 0 ? 'Pin ' + st(x).battery + '%' : 'Đang liên hệ'}</span></div></button>`).join('') || '<p class="mu sm" style="padding:12px">Không có máy nào.</p>'}</aside>`;
  const pill = lost(d) ? `<span class="pill bad">Mất liên hệ ${ago(d.seen)}</span>` : `<span class="pill ok">Liên hệ ${ago(d.seen)}</span>`, pick = pk('dev', dev.map((x) => [x.id, nameOf(x)]), S.dev);
  if (S.ed) {
    const p = s?.prog;
    return top(E(nameOf(d)), pill + (ch.length ? `<span class="pill wa">${ch.length} chỗ chưa gửi</span>` : ''), B('edoff', 'Về điều khiển', '', 'undo')) + pick + `<div class="split l2">${side}<main class="pane main">${!s ? empty('Đang tải lịch của máy.') : !p ? empty('Máy này chưa có lịch nào.') : `<div class="row wrap" style="margin-bottom:14px">${s.list.length > 1 ? `<select class="in gr" id="prog" data-c="prog" aria-label="Lịch của máy" style="max-width:460px;font-weight:600">${opt(s.list.map((x) => [x.p.id, x.n]), p.id)}</select><span class="gr"></span>` : `<h2 class="gr">${E(s.pn)}</h2>`}${p.dayCount > 1 ? B('copy', 'Chép ngày này', '', 'copy') : ''}</div>${dayRow(Array.from({ length: p.dayCount }, (_, i) => { const x = devDay(p, i); return { n: x.n, l: i == s.today ? 'Hôm nay' : x.l, c: dayOf(s, i).length + ' chuông' }; }), s.view, 'view')}${table(dayOf(s, s.view), base(s, p.id, s.view))}<div style="padding:10px 4px 0">${B('badd', 'Thêm chuông', 'q', 'plus')}</div>${ch.length ? `<div class="bar"><span class="gr">${ch.length} chỗ sửa chưa gửi tới máy</span>${B('dreset', 'Bỏ sửa')}${B('send', 'Xem và gửi', 'p')}</div>` : ''}`}</main></div>`;
  }
  const later = v.later || [];
  return top(E(nameOf(d)), pill, B('dstar', d.sao ? 'Bỏ hay dùng' : 'Hay dùng', '', 'star') + B('edon', 'Sửa lịch máy này', 'p', 'edit')) + pick + `<div class="split c3">${side}<main class="pane main">
${(v.missed || []).map((m) => `<div class="note">${I('bell')}<p><b class="b">Chuông ${when(m.at)} không kêu.</b> ${E(m.name)}</p>${B('mring', 'Đánh bù', '', '', `data-id="${E(m.id)}"`)}${B('mskip', 'Bỏ qua', '', '', `data-id="${E(m.id)}"`)}</div>`).join('')}
${v.ringing ? `<div class="note">${I('bell')}<p><b class="b">Đang kêu:</b> ${E(v.ringing)}</p>${B('stop', 'Dừng')}</div>` : ''}
${v.missingSounds ? `<div class="note">${I('note')}<p><b class="b">Máy còn thiếu ${v.missingSounds} bài</b> cho lịch sắp chạy.</p>${B('sget', 'Tải ngay')}</div>` : ''}
<div class="hero"><div><p class="mu" style="margin-bottom:8px">${off ? 'Đang tạm tắt chuông ' + (off - Date.now() > 300 * 864e5 ? 'đến khi bật lại' : 'đến ' + when(off)) : n ? `Chuông kế tiếp, còn ${w >= 60 ? Math.floor(w / 60) + ' giờ ' : ''}${w % 60 || !w ? w % 60 + ' phút' : ''}${sameDay(n.at, Date.now()) ? '' : ', ' + when(n.at).slice(6)}` : 'Không còn chuông nào sắp tới'}</p><p class="clock num">${n ? clock(n.at) : '--:--'}</p></div>${n ? `<div style="padding-bottom:6px"><p class="b" style="font-size:19px">${E(n.name)}</p><p class="mu">${E(n.sound || '')}</p></div>` : ''}</div>
<div class="ring">${[1, 3, 6, 9].map((r) => `<button data-a="ring" data-v="${r}">${S.count?.r == r ? `<span>Hủy</span><small>đánh sau ${S.count.s} giây</small>` : `<span>${r} tiếng</span><small>Đánh ngay</small>`}</button>`).join('')}<button class="stop" data-a="stop"><span>Dừng</span><small>Ngắt tiếng</small></button></div>
<div class="blk"><label class="row"><span class="b" style="flex:none;width:86px">Âm lượng</span><input type="range" id="vol" data-c="vol" min="5" max="100" step="5" value="${v.volume || 80}"><b class="num" id="vv" style="width:48px;text-align:end">${v.volume ? v.volume + '%' : '--'}</b></label></div>
<div class="blk"><h2 style="margin-bottom:12px">Điều chỉnh nhanh</h2><div class="row wrap">${B('late', 'Muộn 10 phút', '', '', n && !off ? '' : 'disabled')}${B('skip', 'Bỏ qua chuông kế', '', '', n && !off ? '' : 'disabled')}${B('pause', off ? 'Bật lại chuông' : 'Tạm tắt chuông', off ? 'p' : '')}${B('pin', 'Mã PIN')}${B('bk', 'Sao lưu')}</div></div></main>
<aside class="pane insp" style="gap:12px"><h2>Sắp tới</h2><div>${later.map((b) => `<div class="up"><b class="num">${clock(b.at)}</b><span class="cut">${E(b.name)}</span>${sameDay(b.at, Date.now()) ? b.sound ? `<small class="cut">${E(b.sound)}</small>` : '' : `<small>${when(b.at).slice(6)}</small>`}</div>`).join('') || '<p class="mu">Không còn chuông nào trong 24 giờ tới.</p>'}</div><h2 style="margin-top:8px">Trạng thái máy</h2><div>${s?.prog ? `<div class="kv"><span>Lịch</span><span style="text-align:end">${E(s.pn.replace(/^Đang chạy: /, ''))}${s.prog.dayCount > 1 ? ', ' + E(devDay(s.prog, s.view).n) : ''}</span></div>` : ''}<div class="kv"><span>Pin</span><span class="${low(d) ? 'badc b' : ''}">${v.battery >= 0 ? v.battery + '%' : 'Chưa rõ'}${v.charging ? ', đang sạc' : ''}</span></div>${v.output ? `<div class="kv"><span>Loa</span><span style="text-align:end">${E(v.output)}</span></div>` : ''}<div class="kv"><span>App</span><span>${E(d.app || '')}</span></div></div></aside></div>`;
};

// ───── 3. Lịch mẫu ─────
const tst = (t) => !t.pub ? ['Bản nháp', '', ''] : diffT(t).length ? ['Có sửa nháp', 'wa', 'wa'] : ['Đã phát hành', 'ok', 'ok'];
const mau = () => {
  const t = T(S.tpl);
  if (!t) return top('Lịch mẫu', '') + `<div class="split"><main class="pane main">${empty('Chưa có lịch mẫu nào.')}</main></div>`;
  const s = tst(t), ds = t.data.days, d = ds[S.day = Math.min(S.day, ds.length - 1)], c = diffT(t).length, dr = !t.pub, dirty = dirtyT(t);
  return top('Lịch mẫu', `<span class="pill ${s[1]}">${s[0]}</span><span class="mu sm hm">${dr ? 'App chưa thấy lịch này' : 'App đang thấy bản ' + t.ver}</span>`, `${B('save', dirty ? 'Lưu nháp' : 'Đã lưu', '', '', dirty ? '' : 'disabled')}${dr ? '' : B('unpub', 'Thu hồi về nháp')}${B('pub', c && !dr ? `Phát hành ${c} chỗ sửa` : 'Phát hành', 'p', '', dr || c ? '' : 'disabled')}`) + pk('tpl', tpls.map((x) => [x.id, x.n + (x.pub ? '' : ' (nháp)')]), S.tpl) +
`<div class="split l2"><aside class="pane side">${B('tnew', 'Tạo lịch mẫu', 'full', 'plus')}<div style="height:6px"></div>${tpls.map((x) => { const y = tst(x); return `<button class="li ${x.id == S.tpl ? 'on' : ''}" data-a="tpl" data-id="${E(x.id)}"><span class="dot ${y[2]}"></span><div><b>${E(x.n)}</b><span class="mu sm">${dirtyT(x) ? 'Chưa lưu' : y[0]}</span></div></button>`; }).join('')}</aside>
<main class="pane main"><div class="row tt" style="margin-bottom:12px"><input class="ce big gr" id="tn" data-c="tn" value="${E(t.n)}" maxlength="60" aria-label="Tên lịch mẫu">${ds.length > 1 ? B('copy', 'Chép ngày này', '', 'copy') : ''}${X('tmore', 'more', 'Thêm thao tác')}</div>${dayRow(ds.map((x, i) => ({ n: dayName(t, i), l: x.label, c: x.bells.length + ' chuông' })), S.day, 'day', 'dadd')}${table(d.bells, dr ? null : (t.pub.days.find((x) => J(x.bells.map((b) => b.id)) == J(d.bells.map((b) => b.id))) || t.pub.days[S.day])?.bells || [])}<div class="row wrap" style="padding:10px 4px 0">${B('badd', 'Thêm chuông', 'q', 'plus')}<span class="mu sm gr" style="text-align:end">App chưa thấy gì cho tới khi bạn bấm Phát hành.</span></div></main></div>`;
};

// ───── 4. Kho âm thanh ─────
const amList = () => songs.filter((s) => S.grp == 'all' || s.g == S.grp).filter((s) => S.flt == 'all' || (S.flt == 'enc' ? s.enc : S.flt == 'pub' ? !s.enc : !usedT(s).length && !usedD(s).length)).filter((s) => nz(s.t).includes(nz(S.q)));
const leftDays = (at) => Math.max(0, 30 - Math.floor((Date.now() - at) / 864e5));
const binTable = () => { const l = bin.filter((x) => nz(x.title).includes(nz(S.q))); return l.length ? `<table class="ts"><tbody>${l.map((x) => `<tr data-id="${E(x.id)}"><td></td><td>${x.kind == 'mau' ? I('cal') : X('listen', PL.key == x.key && !au.paused ? 'pause' : 'play', 'Nghe thử', `data-k="${E(x.key)}"`)}</td><td><b class="b">${E(x.title)}</b><br><span class="mu sm">${x.kind == 'mau' ? 'Lịch mẫu' : x.kind == 'file' ? 'File cũ của bài đã thay' : E(G(x.group) || 'Bài')}, ${leftDays(x.at) ? 'còn ' + leftDays(x.at) + ' ngày' : 'giữ vì còn máy dùng'}</span></td><td class="num">${E(x.duration || '')}</td><td></td><td>${B('unbin', x.kind == 'file' ? 'Dùng lại file này' : 'Lấy lại', '', 'undo')}</td><td></td></tr>`).join('')}</tbody></table>` : empty('Thùng rác trống.'); };
const amTable = () => {
  if (S.grp == 'bin') return binTable();
  const l = amList();
  return l.length ? `<table class="ts"><thead><tr><th style="width:40px"><input type="checkbox" data-c="all" aria-label="Chọn tất cả" ${l.every((s) => S.sel.has(s.id)) ? 'checked' : ''}></th><th style="width:46px"></th><th>Tên bài</th><th>Thời lượng</th><th class="h2">Đang dùng ở</th><th>Khi tải về máy</th><th></th></tr></thead><tbody>${l.map((s) => { const u = usedT(s).length, m = usedD(s).length; return `<tr data-id="${E(s.id)}" class="${S.sel.has(s.id) ? 'on' : ''}"><td><input type="checkbox" data-c="pick" aria-label="Chọn ${E(s.t)}" ${S.sel.has(s.id) ? 'checked' : ''}></td><td>${X('listen', PL.key == s.id && !au.paused ? 'pause' : 'play', 'Nghe thử', `data-k="${E(s.id)}"`)}</td><td><b class="b">${E(s.t)}</b><br><span class="mu sm">${S.grp == 'all' ? E(G(s.g)) + ', ' : ''}${s.z} MB</span></td><td class="num">${s.d ? ms(s.d) : ''}</td><td class="mu sm h2">${u || m ? [u ? u + ' lịch mẫu' : '', m ? m + ' máy' : ''].filter(Boolean).join(', ') : 'Chưa dùng'}</td><td>${seg('enc', [['', 'Thường'], ['1', 'Mã hóa', 'enc']], s.enc ? '1' : '')}</td><td style="text-align:end">${X('smore', 'more', 'Sửa bài')}</td></tr>`; }).join('')}</tbody></table>` : empty('Không có bài nào khớp.');
};
const am = () => {
  const gs = [['all', 'Tất cả bài', songs.length], ...groups.map((g) => [g.id, g.n, inG(g.id).length])];
  return top('Kho âm thanh', '', `<div class="srb">${I('find')}<input class="in sr" id="q" data-i="q" placeholder="Tìm tên bài" aria-label="Tìm tên bài" value="${E(S.q)}"></div>${B('upl', 'Tải bài lên', 'p', 'up')}`) + pk('grp', [...gs, ['bin', 'Thùng rác', bin.length]].map((g) => [g[0], `${g[1]} (${g[2]})`]), S.grp) +
`<div class="split l2"><aside class="pane side"><div class="lh"><span>Nhóm nhạc</span>${X('gnew', 'plus', 'Tạo nhóm')}</div>${gs.map((g) => `<div class="row" style="gap:0"><button class="li ${g[0] == S.grp ? 'on' : ''}" data-a="grp" data-id="${E(g[0])}" style="min-height:46px"><div><b class="cut">${E(g[1])}</b></div><span class="mu num">${g[2]}</span></button>${g[0] != 'all' && g[0] == S.grp ? X('gmore', 'more', 'Sửa nhóm') : ''}</div>`).join('')}<div class="lh" style="margin-top:8px"><span>Khác</span></div><button class="li" data-a="go" data-v="hdt" style="min-height:46px"><div><b>Khóa giữ kín</b></div><span class="mu num">${khoa.length}</span></button><button class="li ${S.grp == 'bin' ? 'on' : ''}" data-a="grp" data-id="bin" style="min-height:46px"><div><b>Thùng rác</b></div><span class="mu num">${bin.length}</span></button></aside>
<main class="pane main">${S.grp == 'bin' ? '<p class="mu" style="margin-bottom:14px">Mỗi thứ ở đây tự xóa hẳn sau 30 ngày. Bài còn máy dùng thì vẫn được giữ.</p>' : `<div class="pk gm">${S.grp == 'all' ? B('gnew', 'Tạo nhóm', 'q', 'plus') : B('gmore', 'Sửa nhóm này', 'q', 'edit')}</div><button class="drop" data-a="upl"><span>${I('up')}</span><div><b class="b">Kéo thả nhiều file âm thanh vào đây</b><p class="mu sm">Đổi tên, chọn nhóm và bật mã hóa trước khi tải lên. MP3 hoặc M4A.</p></div></button>${chips('flt', [['all', 'Tất cả'], ['enc', 'Mã hóa'], ['pub', 'Thường'], ['free', 'Chưa dùng']], S.flt)}`}<div id="tbl" style="margin-top:12px">${amTable()}</div>${S.sel.size && S.grp != 'bin' ? `<div class="bar"><span class="gr">Đã chọn ${S.sel.size} bài</span>${B('bgrp', 'Chuyển nhóm')}${B('benc', 'Mã hóa')}${B('bpub', 'Để thường')}${B('bbin', 'Bỏ vào thùng rác')}${B('bclr', 'Bỏ chọn', 'p')}</div>` : ''}</main></div>`;
};

// ───── 5. Hướng dẫn thiền ─────
const tkbs = (k) => [{ id: '0', name: k.ten, lich: k.lich }, ...k.tkb], tkName = (t) => t.name || (t.lich.flat()[0] ? 'Bắt đầu ' + t.lich.flat()[0].t : 'Mặc định');
const bai = (k, id) => k.bai.find((b) => b.id == id);
const hdt = () => {
  const k = K(S.kh);
  if (!k) return top('Hướng dẫn thiền', '') + `<div class="split"><main class="pane main">${empty('Chưa có khóa nào.')}${B('knew', 'Tạo khóa', 'p', 'plus')}</main></div>`;
  const tl = tkbs(k), t = tl[S.tk = Math.min(S.tk, tl.length - 1)], l = t.lich[S.kd = Math.min(S.kd, k.days - 1)] || [], g = apps.filter((d) => d.khoa.includes(k.id));
  return top('Hướng dẫn thiền', `<span class="pill ${k.nhap ? '' : 'ok'}">${k.nhap ? 'Bản nháp, chưa máy nào thấy' : 'Đang mở cho máy được cấp'}</span>`, k.nhap ? B('kopen', 'Mở khóa này', 'p') : B('kclose', 'Thu hồi về nháp')) + pk('kh', khoa.map((x) => [x.id, x.name]), S.kh) +
`<div class="split c3"><aside class="pane side">${B('knew', 'Tạo khóa', 'full', 'plus')}<div style="height:6px"></div>${khoa.map((x) => `<button class="li ${x.id == S.kh ? 'on' : ''}" data-a="kh" data-id="${E(x.id)}"><span class="dot ${x.nhap ? '' : 'ok'}"></span><div><b>${E(x.name)}</b><span class="mu sm">${x.days} ngày, ${x.bai.length} bài</span></div></button>`).join('')}</aside>
<main class="pane main"><div class="pk" style="margin-bottom:4px">${B('knew', 'Tạo khóa', 'q', 'plus')}</div><input class="ce big" id="kn" data-c="kn" value="${E(k.name)}" maxlength="60" aria-label="Tên khóa"><div class="row wrap" style="margin:10px 0 14px"><span class="mu sm">Thời khóa biểu</span>${seg('tk', tl.map((x, i) => [i, E(tkName(x))]), S.tk)}${X('tkmore', 'more', 'Sửa thời khóa biểu')}${B('tkadd', 'Thêm', 'q', 'plus')}</div>${dayRow(Array.from({ length: k.days }, (_, i) => ({ n: 'Ngày ' + (i + 1), c: (t.lich[i] || []).length + ' bài' })), S.kd, 'kd', 'kdadd')}
<table class="tb k"><thead><tr><th style="width:92px">Giờ phát</th><th>Bài hướng dẫn</th><th style="width:120px">Xong lúc</th><th style="width:52px"></th></tr></thead><tbody>${l.map((x, i) => { const e = sec(x.t) + (bai(k, x.b)?.ms || 0) / 1000, h = l[i + 1] && sec(l[i + 1].t) < e; return `<tr data-v="${i}"><td><input class="ce t" id="kt${i}" data-c="kt" value="${x.t}" inputmode="numeric" maxlength="5" aria-label="Giờ phát"></td><td><select class="ce" id="ks${i}" data-c="ks" aria-label="Bài phát">${bai(k, x.b) ? '' : '<option value="" selected>Bài đã xóa</option>'}${opt(k.bai.map((s) => [s.id, s.title]), x.b)}</select></td><td class="num ${h ? 'badc' : 'mu'}">${hm(e)}${h ? ', đè bài sau' : ''}</td><td>${X('kdel', 'del', 'Xóa giờ phát')}</td></tr>`; }).join('') || '<tr><td colspan="4" class="mu" style="padding:18px 12px">Ngày này chưa có bài nào.</td></tr>'}</tbody></table><div class="row wrap" style="padding:8px 4px 0">${B('kadd', 'Thêm giờ phát', 'q', 'plus')}${k.days > 1 && S.kd == k.days - 1 ? B('kdrop', 'Bớt ngày này', 'q r') : ''}<span class="mu sm gr" style="text-align:end">Sửa giờ là lưu ngay${k.nhap ? '' : ', máy được cấp nhận theo'}.</span></div>
<div class="blk"><div class="row"><h2 class="gr">Kho bài riêng của khóa</h2>${B('upl', 'Tải bài vào khóa', '', 'up')}</div><p class="mu sm" style="margin:2px 0 8px">Luôn mã hóa trên máy và không có trong kho âm thanh chung.</p>${k.bai.map((s) => `<div class="row" style="border-top:1px solid var(--line);min-height:52px">${X('kplay', PL.key == 'khoa:' + s.id && !au.paused ? 'pause' : 'play', 'Nghe thử', `data-v="${E(s.id)}"`)}<span class="gr">${E(s.title)}</span><span class="mu num">${s.ms ? ms(s.ms / 1000) : ''}</span>${X('kmore', 'more', 'Sửa bài', `data-v="${E(s.id)}"`)}</div>`).join('') || '<p class="mu">Chưa có bài nào.</p>'}</div></main>
<aside class="pane insp" style="gap:8px"><h2>Máy được dùng khóa này</h2>${g.map((d) => `<div class="row" style="min-height:54px;border-bottom:1px solid var(--line)"><div class="gr"><b class="b">${E(appName(d))}</b><br><span class="mu sm">${E([d.code, d.app].filter(Boolean).join(', '))}</span></div>${B('krev', 'Thu hồi', 'q r', '', `data-id="${E(d.key)}"`)}</div>`).join('') || '<p class="mu">Chưa cấp cho máy nào.</p>'}${B('kgive', 'Cấp thêm máy', 'full', 'plus')}</aside></div>`;
};

// ───── 6. Cài đặt ─────
const theme = () => document.documentElement.dataset.theme || '';
const setTheme = (v) => { if (v) document.documentElement.dataset.theme = v; else delete document.documentElement.dataset.theme; try { localStorage.setItem('nen', v); } catch (e) {} };
const cai = () => top('Cài đặt và bảo mật', '') + `<div class="split"><main class="pane main"><div style="max-width:460px;display:grid;gap:26px"><div class="sec"><h2>Nền</h2>${seg('theme', [['', 'Theo thiết bị'], ['light', 'Sáng'], ['dark', 'Tối']], theme())}</div><div class="sec"><h2>Mật khẩu quản trị</h2><p class="mu sm">Bell Remote dùng chung mật khẩu này.</p><label class="f">Mật khẩu hiện tại<input class="in" type="password" id="p1" autocomplete="current-password"></label><label class="f">Mật khẩu mới, ít nhất 10 ký tự<input class="in" type="password" id="p2" autocomplete="new-password"></label><label class="f">Nhập lại mật khẩu mới<input class="in" type="password" id="p3" autocomplete="new-password"></label><div>${B('cpw', 'Đổi mật khẩu', 'p')}</div></div><div class="sec"><h2>Email khôi phục</h2><p class="mu sm">${me.email ? 'Đang dùng: ' + E(me.email) : 'Chưa đặt, nên chưa dùng được Quên mật khẩu.'}</p><label class="f">Email mới<input class="in" id="em" type="email" autocomplete="off"></label><label class="f">Mật khẩu hiện tại<input class="in" type="password" id="p4" autocomplete="off"></label><div>${B('cem', 'Gửi thư xác nhận')}</div></div><div class="sec"><h2>Đăng nhập</h2><p class="mu">Tự đăng xuất sau 30 phút không chạm.</p><div class="row wrap">${B('out', 'Đăng xuất')}${B('outall', 'Đăng xuất các nơi khác', 'r')}</div></div></div></main></div>`;

// ───── Vẽ ─────
const V = { tb, may, mau, am, hdt, cai };
const R = () => {
  const f = document.activeElement?.id, k = [S.tab, S.dev, S.tpl, S.grp, S.kh, S.app, S.ed].join(), o = $$('.pane').map((p) => p.scrollTop), dx = $('.days')?.scrollLeft, wy = scrollY;
  $('#rail').innerHTML = `<div class="brand"><span>${I('bell')}</span><b>Quản trị chuông</b></div><button class="find" data-a="find" title="Tìm nhanh">${I('find')}<span>Tìm nhanh</span><kbd>Ctrl K</kbd></button>` + NAV.map((n) => n ? `<button class="nav ${S.tab == n[0] ? 'on' : ''}" data-a="go" data-v="${n[0]}" title="${n[1]}" ${S.tab == n[0] ? 'aria-current="page"' : ''}>${I(n[2])}<span>${n[1]}</span><em>${S.ready ? n[3]() : ''}</em></button>` : '<div class="sep"></div>').join('') + `<div class="gr"></div><button class="nav" data-a="flip" title="Đổi nền sáng, tối">${I('sun')}<span>Nền sáng, tối</span></button><button class="nav ${S.tab == 'cai' ? 'on' : ''}" data-a="go" data-v="cai" title="Cài đặt">${I('gear')}<span>Cài đặt</span></button>`;
  $('#bn').innerHTML = [['tb', 'Thiết bị', 'grid'], ['may', 'Chuông', 'bell'], ['mau', 'Lịch mẫu', 'cal'], ['am', 'Âm thanh', 'note'], ['more', 'Thêm', 'menu']].map((n) => `<button data-a="${n[0] == 'more' ? 'mmore' : 'go'}" data-v="${n[0]}" class="${S.tab == n[0] || n[0] == 'more' && /hdt|cai/.test(S.tab) ? 'on' : ''}">${I(n[2])}${n[1]}</button>`).join('');
  $('#work').innerHTML = S.ready ? V[S.tab]() : top('Quản trị chuông', '') + `<div class="split"><main class="pane main">${empty('Đang tải.')}</main></div>`;
  if (k == R.k) { $$('.pane').forEach((p, i) => { p.scrollTop = o[i] || 0; }); if ($('.days')) $('.days').scrollLeft = dx || 0; scrollTo(0, wy); }
  else { scrollTo(0, 0); const d = $('.day.on'); if (d) d.parentNode.scrollTo(Math.max(0, d.offsetLeft - $('.days').offsetLeft - 120), 0); }
  R.k = k;
  if (f && f !== 'vol') document.getElementById(f)?.focus({ preventScroll: true });
};
/** Vẽ lại khi có dữ liệu mới mà không cắt ngang việc đang gõ. */
const soft = () => { const a = document.activeElement; if (a && a.matches('#work input:not([type=checkbox]), #work select')) return; R(); };
let tt;
const toast = (t, undo, label = 'Hoàn tác') => {
  const e = $('#toast');
  clearTimeout(tt);
  e.innerHTML = `<span>${E(t)}</span>` + (undo ? `<button id="un">${E(label)}</button>` : '');
  const off = () => { e.classList.remove('on'); if (e.matches(':popover-open')) e.hidePopover(); };
  // Hiện lại từ đầu để nằm trên hộp thoại đang mở.
  if (e.showPopover) { off(); e.showPopover(); }
  e.classList.add('on');
  if (undo) $('#un').onclick = async () => { off(); await undo(); R(); };
  tt = setTimeout(off, undo ? 9000 : 5000);
};

// ───── Nghe thử ─────
const au = new Audio(), PL = { key: '', t: '' };
au.preload = 'none';
const listen = (key, t, url) => {
  if (PL.key == key) { if (au.paused) au.play().catch(() => {}); else au.pause(); return; }
  Object.assign(PL, { key, t });
  if (/^raw:/.test(key) || !url) { au.removeAttribute('src'); au.pause(); PL.key = ''; bar(); return toast('Tiếng chuông có sẵn trong app, web không nghe thử được'); }
  au.src = url;
  au.play().catch((e) => { if (e.name != 'AbortError') toast('Không phát được bài này'); });
};
const songUrl = (key) => '/quan-tri/api/nghe?key=' + U(key);
const bar = () => {
  const p = $('#play');
  p.hidden = !PL.key;
  document.body.classList.toggle('playing', !!PL.key);
  if (!PL.key) return;
  const d = isFinite(au.duration) ? au.duration : 0;
  p.innerHTML = `<button class="go" data-a="pp" aria-label="${au.paused ? 'Phát' : 'Dừng'}">${I(au.paused ? 'play' : 'pause')}</button><div class="nm"><b class="b cut" style="display:block">${E(PL.t)}</b><span class="mu sm">Nghe thử trên máy này</span></div><div class="tr"><span class="num mu sm" id="pc">${ms(au.currentTime)}</span><input type="range" id="seek" data-i="seek" min="0" max="${Math.max(1, Math.round(d))}" value="${Math.round(au.currentTime)}" aria-label="Tua"><span class="num mu sm">${d ? ms(d) : ''}</span></div>${X('pstop', 'x', 'Tắt nghe thử')}`;
};
['play', 'pause', 'loadedmetadata', 'ended'].forEach((n) => au.addEventListener(n, () => { bar(); if (/am|hdt/.test(S.tab) && !$('#dlg').open) soft(); }));
au.addEventListener('timeupdate', () => { const s = $('#seek'); if (s && document.activeElement != s) { s.value = au.currentTime; $('#pc').textContent = ms(au.currentTime); } });

// ───── Hộp thoại, menu ─────
const dlg = (h, b, f, w = '') => { const d = $('#dlg'); d.className = w; d.innerHTML = `<div class="dh"><h2 class="gr" style="font-size:18px">${h}</h2>${X('no', 'x', 'Đóng')}</div><div class="db">${b}</div><div class="df">${f}</div>`; if (!d.open) d.showModal(); };
let OK = null;
/** ok trả false thì hộp thoại ở lại. */
const ask = (h, b, y, ok, c = 'p') => { OK = ok; dlg(h, b, B('no', 'Để sau') + B('yes', y, c)); };
const menu = (el, l) => { const m = $('#menu'), r = el.getBoundingClientRect(); m.innerHTML = l.map((i) => `<button data-a="${i[0]}" data-v="${E(i[3] ?? '')}" ${i[4] ? `data-id="${E(i[4])}"` : ''} class="${i[5] || ''}">${I(i[2])}${E(i[1])}</button>`).join(''); m.classList.add('on'); m.style.top = Math.max(8, Math.min(r.bottom + 6, innerHeight - m.offsetHeight - 8)) + 'px'; m.style.left = Math.max(8, Math.min(r.right - m.offsetWidth, innerWidth - m.offsetWidth - 8)) + 'px'; };
const chg = (l) => `<div style="max-height:40vh;overflow:auto">${l.map((x) => `<div class="kv" style="border-top:1px solid var(--line);padding:9px 0"><span style="flex:none;width:76px">${E(x[0])}</span><span style="flex:1">${E(x[1])}</span></div>`).join('')}</div>`;
const val = (id) => { const e = $('#' + id), v = e.value.trim(); if (!v) { e.classList.add('err'); e.focus(); } return v; };

// ───── Lệnh gửi máy chuông ─────
const WHY = { held: 'Máy đang bị giữ yên, chưa làm được', ringing: 'Máy đang kêu chuông', gone: 'Đã quá lúc hoàn tác được', changed: 'Máy vừa được sửa thêm nên không hoàn tác nữa', nopin: 'Máy chưa có mã PIN', until: 'Giờ tạm tắt đã qua' };
const cmd = async (id, type, body, done, extra = {}) => {
  const r = await api('POST', 'dk/devices/' + id + '/commands', { type, ...(body ? { body } : {}), ...extra });
  if (!r) return null;
  toast('Đã gửi, đang chờ máy trả lời');
  for (let i = 0; i < 20; i++) {
    await wait(i < 5 ? 1200 : 2500);
    const s = await raw('GET', 'dk/devices/' + id + '/commands/' + r.id);
    if (!s.ok || s.j.state == 'pending') continue;
    const x = s.j.result || {}, d = D(id);
    if (d && x.status) { d.status = x.status; d.seen = Date.now(); }
    if (s.j.state == 'done') {
      if (done) toast(typeof done == 'function' ? done(x) : done, x.undo ? () => cmd(id, 'undo', { id: x.undo }, 'Đã hoàn tác') : null);
      soft();
      return { ok: true, x };
    }
    if (!x.conflict) toast(s.j.state == 'expired' ? 'Máy không nhận kịp, lệnh đã hủy' : s.j.state == 'cancelled' ? 'Đã hủy lệnh' : x.text || WHY[x.error] || (x.update ? 'Máy cần cập nhật app' : 'Máy chưa làm được'));
    soft();
    return { ok: false, x };
  }
  toast('Máy chưa trả lời. ' + (type == 'apply' || type == 'pin' ? 'Máy sẽ nhận khi có mạng.' : 'Xem lại mạng của máy.'));
  return { ok: false, late: true, x: {} };
};
const ctlId = () => S.tab == 'may' ? S.dev : A2(S.app)?.bell;

// ───── Chỗ đang sửa: lịch mẫu hoặc lịch máy ─────
const cur = () => S.tab == 'mau' ? T(S.tpl).data.days[S.day].bells : dayOf(snaps.get(S.dev), snaps.get(S.dev).view);
const put = (l) => { if (S.tab == 'mau') T(S.tpl).data.days[S.day].bells = l; else { const s = snaps.get(S.dev); s.days.set(s.prog.id + ':' + s.view, l); } };
const snap = () => { const t = S.tpl, i = S.day, m = S.tab == 'mau', s = snaps.get(S.dev), k = m ? '' : s.prog.id + ':' + s.view, o = cp(cur()); return () => { if (m) T(t).data.days[i].bells = o; else s.days.set(k, o); }; };
const bellRow = (e) => cur().find((b) => b.id == e.closest('tr').dataset.id);

// ───── Bộ ghép nhiều phần ─────
let C = null, openP = -1;
const comboDraw = () => {
  const pl = plan(C), a = Math.min(...pl.map((x) => x.a)), z = Math.max(...pl.map((x) => x.e)), w = Math.max(z - a, 1), y = $('.db')?.scrollTop;
  const mine = S.tab == 'may' ? [...(snaps.get(S.dev)?.rings || [])].filter(([r]) => /^r:/.test(r)).map(([r, x]) => [r, 'Của máy: ' + x.t]) : [];
  dlg(`${E(C.n)}, ${C.t}`, `<div class="tl" aria-label="Trình tự phát">${pl.map((x, i) => `<i class="${x.hit ? 'hit' : ''}" style="z-index:${i};left:min(14px + ${(x.a - a) / w * 100}% * .93,100% - 36px);width:calc(${x.d / w * 100}% * .93 - 2px)">${i + 1}</i>`).join('')}<em style="left:14px">${hms(a)}</em><em style="right:14px">Xong ${hms(z)}</em></div>
${C.p.map((p, i) => {
  const x = pl[i], m = mode(p), g = grpOf(p), many = m == 'one' && p.items[0].length > 1, l = m == 'one' ? [] : inG(g), has = new Set(p.items.map((y) => song(y[0])?.id || y[0])), ref = p.items[0]?.[0];
  const known = m == 'one' ? [...[1, 3, 6, 9].map((n) => ['raw:bell_' + n, n + ' tiếng chuông']), ...(ref == OPEN ? [[OPEN, 'Mở đầu thiền chung']] : []), ...songs.map((s) => [s.id, G(s.g) + ': ' + s.t]), ...mine] : [], v = song(ref)?.id || ref;
  return `<div class="pt ${x.hit ? 'hit' : ''}" data-i="${i}"><div class="row"><span class="no">${i + 1}</span><div class="gr"><b class="b cut" style="display:block">${E(pn(p))}</b><span class="sm num ${x.hit ? 'badc' : 'mu'}">${hms(x.a)} đến ${hms(x.e)}${m != 'one' && cur1(p)[0] ? ', ' + (m == 'day' ? 'ngày này' : 'lần tới') + ' phát ' + E(tone(cur1(p)[0]).t) : ''}</span></div>${X('pup', 'up', 'Đưa lên', i ? '' : 'disabled')}${X('pdn', 'down', 'Đưa xuống', i < C.p.length - 1 ? '' : 'disabled')}${X('pdel', 'del', 'Bỏ phần', C.p.length > 1 ? '' : 'disabled')}</div>
<div class="g"><select class="in" data-c="pm" aria-label="Cách chọn bài">${opt([['one', 'Một bài cố định'], ['day', 'Mỗi ngày một bài'], ['rot', 'Xoay vòng nhóm']], m)}</select><select class="in" data-c="pk" aria-label="Khi nào phát">${opt(i ? [['seq', 'Nối tiếp phần trước'], ['at', 'Bắt đầu lúc'], ['end', 'Kết thúc đúng lúc']] : [['seq', 'Bắt đầu đúng giờ chuông'], ['end', 'Kết thúc đúng giờ chuông']], p.when)}</select>${i && p.when != 'seq' ? `<input class="in num" id="pa${i}" data-c="pa" value="${p.at || C.t}" inputmode="numeric" maxlength="5" aria-label="Giờ">` : '<span></span>'}</div>
<div class="row"><select class="in gr" data-c="ps" aria-label="Âm thanh">${m == 'one' ? (many || !known.some((o) => o[0] == v) ? `<option value="" selected>${E(pn(p))}</option>` : '') + opt(known, many ? null : v) : opt(groups.map((o) => [o.id, o.n]), g)}</select>${m == 'one' ? '' : B('popen', `${p.items.length} bài`)}${X('plis', 'play', 'Nghe thử')}</div>
${m != 'one' && openP == i ? `<div class="pick">${l.map((s) => `<label class="row"><input type="checkbox" data-c="pi" data-v="${E(s.id)}" ${has.has(s.id) ? 'checked' : ''}><span class="gr">${E(s.t)}</span><span class="mu num sm">${s.d ? ms(s.d) : ''}</span></label>`).join('') || '<p class="mu sm">Nhóm này chưa có bài.</p>'}</div>` : ''}
${x.hit ? `<p class="badc sm">Đè lên phần trước ${ms(Math.ceil(x.hit))}. ${p.when == 'at' ? 'Chọn từ ' + hm(Math.ceil(pl[i - 1].e / 60) * 60) + ' trở đi' : 'Chọn giờ kết thúc từ ' + hm(Math.ceil((pl[i - 1].e + x.d) / 60) * 60)}, hoặc để nối tiếp.</p>` : ''}</div>`;
}).join('')}`, B('padd', 'Thêm phần', '', 'plus') + '<span class="gr"></span>' + B('no', 'Hủy') + B('csave', 'Xong', 'p', '', pl.some((x) => x.hit) ? 'disabled' : ''), 'w');
  if (y) $('.db').scrollTop = y;
};
const pi = (e) => +e.closest('.pt').dataset.i;
const mv = (i, n) => { const [p] = C.p.splice(i, 1); C.p.splice(i + n, 0, p); if (C.p[0].when == 'at') C.p[0].when = 'seq'; openP = -1; comboDraw(); };

// ───── Tải bài lên ─────
const fileName = (name) => {
  const dot = name.lastIndexOf('.'), ext = name.slice(dot + 1).toLowerCase();
  let b = name.slice(0, dot).replace(/đ/g, 'd').replace(/Đ/g, 'D').normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/[^A-Za-z0-9 _()-]+/g, ' ').replace(/\s+/g, ' ').trim().slice(0, 100);
  if (!/^[A-Za-z0-9]/.test(b)) b = 'Bai ' + b;
  return b.trim() + '.' + ext;
};
const lengthOf = (file) => new Promise((ok) => { const a = new Audio(), u = URL.createObjectURL(file), end = (v) => { URL.revokeObjectURL(u); ok(v); }; a.onloadedmetadata = () => end(isFinite(a.duration) ? Math.round(a.duration * 1000) : 0); a.onerror = () => end(0); setTimeout(() => ok(0), 15000); a.src = u; });
const send = (path, file, step) => new Promise((ok) => { const x = new XMLHttpRequest(); x.open('PUT', '/quan-tri/api/' + path); x.upload.onprogress = (e) => step(e.loaded / file.size * 100); x.onload = () => { let j = {}; try { j = JSON.parse(x.responseText); } catch (e) {} if (x.status == 401) { leaving = true; location.reload(); } ok({ ok: x.status == 200, status: x.status, j }); }; x.onerror = () => ok({ ok: false, status: 0, j: { error: 'Mất mạng khi đang tải' } }); x.send(file); });
const TYPES = () => S.tab == 'hdt' ? /\.(mp3|m4a|aac|ogg|opus|wav|flac)$/i : /\.(mp3|m4a)$/i;
const upl = () => {
  S.up ??= [];
  const kin = S.tab == 'hdt';
  dlg(kin ? 'Tải bài vào ' + E(K(S.kh).name) : 'Tải âm thanh lên', `<label class="drop" style="margin:0;cursor:pointer"><span>${I('up')}</span><div><b class="b">Kéo thả file vào đây, hoặc bấm để chọn</b><p class="mu sm">${kin ? 'MP3, M4A, WAV, FLAC, OGG' : 'MP3 hoặc M4A'}, mỗi file dưới 95 MB.</p></div><input type="file" data-c="file" multiple accept="audio/*" hidden></label>${S.up.map((u, i) => `<div class="pt"><div class="row"><input class="in gr" id="u${i}" value="${E(u.t)}" maxlength="120" aria-label="Tên bài">${X('udel', 'x', 'Bỏ file này', `data-v="${i}"`)}</div>${kin ? '' : `<div class="row wrap"><select class="in gr" id="g${i}" aria-label="Nhóm" style="flex-basis:170px">${opt(groups.map((g) => [g.id, g.n]), u.g)}</select><label class="row" style="min-height:40px"><input type="checkbox" class="sw" id="e${i}" ${u.enc ? 'checked' : ''}>Mã hóa</label></div>`}<div class="row sm mu"><progress max="100" value="${u.v}" id="v${i}"></progress><span class="num" style="flex:none" id="w${i}">${u.err ? E(u.err) : Math.max(1, Math.round(u.file.size / 1048576)) + ' MB' + (u.d ? ', ' + ms(u.d / 1000) : '')}</span></div></div>`).join('')}`, B('no', 'Đóng') + B('ugo', `Tải ${S.up.length} bài lên`, 'p', '', S.up.length ? '' : 'disabled'), 'w');
};
const keepUp = () => (S.up || []).forEach((u, i) => { if ($('#u' + i)) u.t = $('#u' + i).value; if ($('#g' + i)) { u.g = $('#g' + i).value; u.enc = $('#e' + i).checked; } });
const add = async (files) => {
  keepUp();
  S.up ??= [];
  const def = groups.some((g) => g.id == S.grp) ? S.grp : groups[0]?.id;
  let no = 0;
  for (const f of files) {
    if (!TYPES().test(f.name) || f.size > 95 * 1048576 || !f.size) { no++; continue; }
    const u = { file: f, t: f.name.replace(/\.\w+$/, ''), g: def, enc: false, v: 0, d: 0 };
    S.up.push(u);
    lengthOf(f).then((d) => { u.d = d; const i = S.up ? S.up.indexOf(u) : -1; if (i >= 0 && $('#w' + i) && !u.v) $('#w' + i).textContent = Math.max(1, Math.round(f.size / 1048576)) + ' MB' + (d ? ', ' + ms(d / 1000) : ''); });
  }
  upl();
  if (no) toast(no + ' file bị bỏ qua vì sai loại hoặc quá 95 MB');
};
let busy = false;
const run = async () => {
  keepUp();
  if (busy) return;
  busy = true;
  $$('#dlg button, #dlg input, #dlg select').forEach((e) => { e.disabled = true; });
  const kin = S.tab == 'hdt', kid = S.kh, list = S.up;
  let done = 0;
  for (let i = 0; i < list.length; i++) {
    const u = list[i], show = (v, t) => { u.v = v; if ($('#v' + i)) $('#v' + i).value = v; if ($('#w' + i)) $('#w' + i).textContent = t; };
    if (!u.d) u.d = await lengthOf(u.file);
    const name = fileName(u.file.name), title = u.t.trim() || u.file.name;
    let r;
    for (let n = 1; n < 20; n++) {
      const f = n > 1 ? name.replace(/(\.\w+)$/, ` (${n})$1`) : name;
      const have = kin && K(kid).bai.some((b) => b.file == f);
      if (have) continue;
      r = await send((kin ? 'khoa/khoa/' + kid + '/bai/' : 'kho/' + u.g + '/') + U(f) + '?title=' + U(title) + '&ms=' + u.d + (u.enc ? '&enc=1' : ''), u.file, (v) => show(v, v >= 100 ? 'Đang lưu' : Math.round(v) + '%'));
      if (r.status != 409) break;
    }
    if (r?.ok) { show(100, 'Xong'); u.ok = true; done++; } else { u.err = r?.j.error || 'Lỗi, chưa tải được'; show(0, u.err); }
  }
  busy = false;
  await (kin ? loadKhoa() : loadKho());
  S.up = list.filter((u) => !u.ok);
  if (S.up.length) upl(); else $('#dlg').close();
  R();
  toast(done ? `Đã thêm ${done} bài` + (S.up?.length ? `, ${S.up.length} bài chưa được` : '') : 'Chưa bài nào tải lên được');
};
const replaceFile = async (key, file) => {
  if (!/\.(mp3|m4a)$/i.test(file.name) || file.size > 95 * 1048576) return toast('Cần file MP3 hoặc M4A dưới 95 MB');
  const s = song(key), p = $('#rv');
  $$('#dlg button').forEach((e) => { e.disabled = true; });
  if (p) p.hidden = false;
  const r = await send('kho/' + s.g + '/' + U(fileName(file.name)) + '?ms=' + await lengthOf(file) + '&thay=' + U(key), file, (v) => { if (p) p.value = v; });
  $('#dlg').close();
  if (!r.ok) return toast(r.j.error || 'Chưa thay được file');
  await loadKho();
  R();
  const b = bin.find((x) => x.kind == 'file' && (x.key == s.id || x.key == key));
  toast('Đã thay file của ' + s.t, b ? async () => { await api('POST', 'kho/lai', { id: b.id }); await loadKho(); } : null);
};

// ───── Tìm nhanh ─────
let PI = 0, PA = [];
const pal = (q) => {
  const all = [...dev.map((d) => ['bell', nameOf(d), 'Máy chuông', () => { S.tab = 'may'; S.dev = d.id; S.ed = false; }]), ...tpls.map((t) => ['cal', t.n, 'Lịch mẫu', () => { S.tab = 'mau'; S.tpl = t.id; S.day = 0; }]), ...khoa.map((k) => ['lock', k.name, 'Hướng dẫn thiền', () => { S.tab = 'hdt'; S.kh = k.id; }]), ...songs.map((s) => ['note', s.t, 'Âm thanh', () => { S.tab = 'am'; S.grp = 'all'; S.flt = 'all'; S.q = s.t; }])];
  PA = all.filter((x) => nz(x[1]).includes(nz(q))).slice(0, 8);
  PI = Math.max(0, Math.min(PI, PA.length - 1));
  $('#pal').innerHTML = PA.map((x, i) => `<button class="li ${i == PI ? 'on' : ''}" style="min-height:46px" data-a="prun" data-v="${i}">${I(x[0])}<div><b class="cut">${E(x[1])}</b></div><span class="mu sm">${x[2]}</span></button>`).join('') || '<p class="mu" style="padding:12px">Không tìm thấy.</p>';
};

// ───── Việc lưu hay dùng lại ─────
const binIt = (ids) => {
  const l = ids.map(song), u = l.filter((s) => usedT(s).length || usedD(s).length);
  const go = async () => {
    if (!(await api('POST', 'kho/rac', { keys: l.map((s) => s.id) }))) return;
    S.sel.clear();
    await loadKho();
    R();
    toast(`Đã bỏ ${l.length} bài vào thùng rác`, async () => { for (const s of l) { const b = bin.find((x) => x.kind == 'bai' && x.key == s.id); if (b) await api('POST', 'kho/lai', { id: b.id }); } await loadKho(); });
  };
  if (!u.length) return go();
  const m = [...new Set(u.flatMap(usedT))], d = [...new Set(u.flatMap(usedD))];
  ask(`Bỏ ${l.length} bài vào thùng rác?`, `<p>${u.length} bài đang được dùng.</p>${m.length ? `<p class="mu">Lịch mẫu: ${E(m.join(', '))}.</p>` : ''}${d.length ? `<p class="mu">Máy chuông: ${E(d.join(', '))}. Máy đã tải bài thì vẫn phát như cũ.</p>` : ''}`, 'Bỏ vào thùng rác', go, 'r');
};
const patch = async (keys, set, text, back) => { if (!(await api('PATCH', 'kho/bai', { keys, ...set }))) return; S.sel.clear(); await loadKho(); R(); toast(text, back); };
const setEnc = (ids, on) => {
  const l = ids.map(song).filter((s) => s.enc != on), low2 = before2();
  if (!l.length) return toast(on ? 'Các bài này đã mã hóa rồi' : 'Các bài này đang để thường');
  const go = async () => {
    let n = 0;
    for (const s of l) { toast(`${on ? 'Đang chuyển sang kho riêng' : 'Đang đưa về kho thường'} ${n + 1}/${l.length}`); if (!(await api('PATCH', 'kho/bai', { keys: [s.id], encrypted: on }))) break; n++; }
    S.sel.clear();
    await loadKho();
    R();
    if (n) toast(on ? `Đã đặt mã hóa cho ${n} bài` : `Đã để thường ${n} bài`);
  };
  if (!on || !low2.length) { go(); return; }
  ask(`Mã hóa ${l.length} bài?`, `<p>${low2.length} máy chuông chưa lên bản 2.0 sẽ không tải được bài mã hóa: ${E(low2.map(appName).join(', '))}.</p><p class="mu">Máy đã tải bài rồi thì vẫn phát như cũ.</p>`, 'Mã hóa', () => { go(); });
};
const grant = async (a, list, text) => { const was = a.khoa, r = await api('PUT', 'khoa/app/' + a.id + '/quyen', { khoa: list }); if (!r) { R(); return; } a.khoa = r.khoa; R(); if (text) toast(text, async () => { const b = await api('PUT', 'khoa/app/' + a.id + '/quyen', { khoa: was }); if (b) a.khoa = b.khoa; }); };
/** Lưu thời khóa biểu đang xem; hỏng thì tải lại cho đúng. */
const saveTk = async (change, text, undo) => {
  const k = K(S.kh), t = tkbs(k)[S.tk], l = cp(t.lich);
  while (l.length < k.days) l.push([]);
  const keep = cp(l);
  change(l);
  l.forEach((d) => d.sort((a, b) => sec(a.t) - sec(b.t)));
  const r = await api('PUT', 'khoa/khoa/' + k.id + '/tkb/' + t.id, { lich: l });
  if (r) Object.assign(k, r); else await loadKhoa();
  R();
  if (r && text) toast(text, undo ? async () => { const b = await api('PUT', 'khoa/khoa/' + k.id + '/tkb/' + t.id, { lich: keep }); if (b) Object.assign(k, b); } : null);
};
const putKhoa = async (path, body, method = 'PUT') => { const k = K(S.kh), r = await api(method, 'khoa/khoa/' + k.id + path, body); if (r) { Object.assign(k, r); R(); } return r; };
const saveT = async (t) => { const r = await api('PUT', 'mau/' + t.id, { name: t.n, data: t.data, at: t.at }); if (!r) return false; Object.assign(t, tplOf(r)); return true; };
const takeT = (r) => { const n = tplOf(r), i = tpls.findIndex((t) => t.id == n.id); if (i < 0) tpls.push(n); else tpls[i] = n; return n; };
const openTab = async () => {
  const t = S.tab, load = { tb: () => Promise.all([loadFleet(), loadDev()]), may: loadDev, mau: loadMau, am: loadKho, hdt: () => Promise.all([loadKhoa(), loadFleet()]), cai: loadMe }[t];
  await load();
  if (S.tab == t) soft();
  if (t == 'may') needSnap();
};
const needSnap = async () => { const id = S.dev; if (!id) return; const s = await openSnap(id); if (s && S.dev == id && S.tab == 'may') soft(); };
const undirty = (ok) => { const s = snaps.get(S.dev); if (!S.ed || !devDirty(s)) return ok(); ask('Bỏ các chỗ chưa gửi?', `<p>${devDiff(s).length} chỗ sửa của ${E(nameOf(D(S.dev)))} chưa gửi tới máy.</p>`, 'Bỏ sửa', () => { s.days.clear(); ok(); }, 'r'); };

// ───── Nút bấm ─────
const A = {
  go(v) { undirty(() => { Object.assign(S, { tab: v, sheet: false, ed: false, q: v == 'am' ? S.q : '' }); stopCount(); S.sel.clear(); R(); openTab(); }); },
  no() { if (busy) return; S.up = null; C = null; $('#dlg').close(); },
  async yes(v, b) { b.disabled = true; const r = await OK?.(); if (r !== false) { $('#dlg').close(); R(); } else b.disabled = false; },
  flip() { const dk = theme() ? theme() == 'dark' : matchMedia('(prefers-color-scheme:dark)').matches; setTheme(dk ? 'light' : 'dark'); R(); }, theme(v) { setTheme(v); R(); },
  mmore(v, e) { menu(e, [['go', 'Hướng dẫn thiền', 'lock', 'hdt'], ['go', 'Cài đặt', 'gear', 'cai'], ['find', 'Tìm nhanh', 'find'], ['flip', 'Đổi nền sáng, tối', 'sun']]); },
  find() { PI = 0; dlg('Tìm nhanh', '<input class="in" id="pq" data-i="pq" placeholder="Tên máy, lịch mẫu, bài nhạc" aria-label="Tìm nhanh"><div id="pal" style="display:grid;gap:2px"></div>', '<span class="mu sm gr">Mũi tên để chọn, Enter để mở</span>'); pal(''); $('#pq').focus(); },
  prun(v) { $('#dlg').close(); const f = PA[v]?.[3]; if (f) undirty(() => { f(); R(); openTab(); }); },

  fl(v) { S.fl = v; R(); }, app(v, e) { S.app = e.dataset.id; S.sheet = true; R(); }, shut() { S.sheet = false; R(); },
  ctl() { S.dev = A2(S.app).bell; A.go('may'); },
  revoke() { const a = A2(S.app); grant(a, [], 'Đã thu hồi quyền của ' + appName(a)); },
  pw() {
    const a = A2(S.app);
    ask('Mật khẩu vào mới', '<label class="f">Ít nhất 4 ký tự<input class="in" id="v1" type="password" autocomplete="new-password"></label><p class="mu sm">Máy hỏi mật khẩu này ở lần mở Hướng dẫn thiền tiếp theo.</p>', 'Đặt mật khẩu', async () => {
      const p = $('#v1').value.trim().toLowerCase();
      if (p.length < 4) { $('#v1').classList.add('err'); return false; }
      // Băm ngay tại đây, máy chủ không nhận mật khẩu thật.
      const hex = (b) => [...new Uint8Array(b)].map((x) => x.toString(16).padStart(2, '0')).join(''), enc = new TextEncoder(), salt = hex(crypto.getRandomValues(new Uint8Array(16))), iter = 60000;
      const k = await crypto.subtle.importKey('raw', enc.encode(p), 'PBKDF2', false, ['deriveBits']);
      const hash = hex(await crypto.subtle.deriveBits({ name: 'PBKDF2', hash: 'SHA-256', salt: enc.encode(salt), iterations: iter }, k, 256));
      if (!(await api('PUT', 'khoa/app/' + a.id + '/vao', { vao: { salt, hash, iter } }))) return false;
      Object.assign(a, { vao: true, tu: false });
      toast('Đã đặt mật khẩu mới');
    });
  },
  pin() {
    const id = ctlId(), d = D(id);
    ask('Mã PIN của ' + E(nameOf(d)), `<label class="f">Mã mới, 4 số<input class="in" id="v1" type="password" inputmode="numeric" maxlength="4" autocomplete="off"></label><p class="mu sm">Máy hỏi mã này trước khi cho sửa.</p>${st(d).askPassword ? B('pinoff', 'Tắt hỏi mã PIN', 'q r', '', `data-id="${E(id)}"`) : ''}`, 'Đặt mã', () => { const v = $('#v1').value; if (!/^\d{4}$/.test(v)) { $('#v1').classList.add('err'); return false; } cmd(id, 'pin', { pin: v, on: true }, 'Máy đã đổi mã PIN'); });
  },
  pinoff(v, e) { $('#dlg').close(); cmd(e.dataset.id, 'pin', { on: false }, 'Máy đã tắt hỏi mã PIN'); },
  bk() { cmd(ctlId(), 'backup_now', null, 'Máy đã sao lưu'); },
  upd() { cmd(ctlId(), 'update', null, (x) => x.latest ? 'Máy đang dùng bản mới nhất' : x.ready ? 'Máy đã tải bản ' + (x.version || 'mới') + '. Người ở máy chuông cần bấm cài.' : 'Máy đang tải bản mới, tải xong sẽ hiện thông báo'); },
  adel() { const a = A2(S.app); ask(`Xóa ${E(appName(a))} khỏi danh sách?`, '<p>Máy mất quyền Hướng dẫn thiền ngay. Lấy lại được trong 30 ngày.</p>', 'Xóa khỏi danh sách', async () => { if (!(await api('DELETE', 'khoa/may/' + a.key))) return false; S.sheet = false; await Promise.all([loadFleet(), loadDev()]); toast('Đã xóa ' + appName(a), async () => { await api('POST', 'khoa/may/' + a.key + '/lai'); await Promise.all([loadFleet(), loadDev()]); }); }, 'r'); },
  async aback() { const k = S.app; if (!(await api('POST', 'khoa/may/' + k + '/lai'))) return; await Promise.all([loadFleet(), loadDev()]); S.fl = 'all'; S.app = k; R(); toast('Đã lấy lại máy'); },

  df(v) { S.df = v; R(); }, dev(v, e) { pickDev(e.dataset.id); },
  async dstar() { const d = D(S.dev), on = !d.sao; if (!(await api(on ? 'PUT' : 'DELETE', 'dk/devices/' + d.id + '/sao', on ? {} : undefined))) return; d.sao = on; const a = bellApp(d); if (a) a.sao = on; R(); },
  async edon() { S.ed = true; stopCount(); R(); const s = await openSnap(S.dev, true); if (!s) { S.ed = false; toast('Máy chưa gửi lịch lên, thử lại sau'); } R(); }, edoff() { undirty(() => { S.ed = false; R(); }); }, view(v) { snaps.get(S.dev).view = +v; R(); },
  ring(v) { if (S.count?.r == v) { stopCount(); R(); return; } stopCount(); const id = S.dev; S.count = { r: +v, s: 3, t: setInterval(() => { if (--S.count.s > 0) return R(); stopCount(); R(); cmd(id, 'ring', { uri: 'raw:bell_' + v }, 'Máy đang đánh ' + v + ' tiếng'); }, 1000) }; R(); },
  stop() { stopCount(); R(); cmd(S.dev, 'stop', null, (x) => x.was ? 'Đã dừng' : 'Máy không có gì đang kêu'); },
  mring(v, e) { cmd(S.dev, 'missed', { id: +e.dataset.id || e.dataset.id, do: 'ring' }, 'Máy đang đánh bù'); }, mskip(v, e) { cmd(S.dev, 'missed', { id: +e.dataset.id || e.dataset.id, do: 'skip' }, 'Đã bỏ qua chuông lỡ'); },
  sget() { cmd(S.dev, 'sounds_get', null, (x) => !x.n ? 'Máy đã đủ nhạc' : x.wifi ? 'Máy đang dùng 4G, sẽ tải khi có Wi-Fi' : 'Máy đang tải ' + x.n + ' bài'); },
  late() { const n = st(D(S.dev)).next; cmd(S.dev, 'shift', { delta: 10, all: false, at: n.at }, 'Đã dời sang ' + clock(n.at + 6e5)); },
  skip() { const n = st(D(S.dev)).next; cmd(S.dev, 'skip', { at: n.at }, 'Đã bỏ qua chuông ' + clock(n.at)); },
  pause(v, e) { if (st(D(S.dev)).pauseUntil > Date.now()) return cmd(S.dev, 'resume', null, 'Đã bật lại chuông'); menu(e, [['pz', '1 giờ', 'pause', '1'], ['pz', 'Đến hết hôm nay', 'pause', '0'], ['pz', 'Đến khi bật lại', 'pause', '-1']]); },
  pz(v) { const id = S.dev, end = new Date(); end.setHours(24, 0, 0, 0); cmd(id, 'pause', { until: v == 1 ? Date.now() + 36e5 : v == 0 ? end.getTime() : Date.now() + 365 * 864e5 }, 'Đã tạm tắt ' + ({ 1: '1 giờ', 0: 'đến hết hôm nay' }[v] || 'đến khi bật lại')).then((r) => { if (r?.ok) toast('Đã tạm tắt chuông', () => cmd(id, 'resume', null, 'Đã bật lại chuông'), 'Bật lại'); }); },
  dreset() { const s = snaps.get(S.dev), o = new Map(s.days); s.days = new Map(); R(); toast('Đã bỏ các chỗ sửa', () => { s.days = o; }); },
  send() {
    const id = S.dev, d = D(id), s = snaps.get(id), c = devDiff(s), enc = [...s.days.values()].flat().flatMap((b) => b.p).flatMap((p) => p.items.flat()).some((r) => song(r)?.enc) && cmpV(d.app || '0', '2.0') < 0;
    ask(`Gửi ${c.length} chỗ sửa tới ${E(nameOf(d))}?`, `${lost(d) ? '<p>Máy đang mất liên hệ, lịch mới áp dụng khi máy có mạng lại.</p>' : ''}${enc ? '<p class="badc">Lịch có bài mã hóa mà máy này chưa lên bản 2.0 nên chưa tải được bài đó.</p>' : ''}${chg(c)}`, 'Gửi tới máy', async () => {
      let data;
      try { data = await pack(buildSnap(s)); } catch (e) { toast(e.message); return false; }
      cmd(id, 'apply', { data }, 'Máy đã nhận lịch mới', { baseRev: s.rev }).then(async (r) => {
        if (!r) return;
        if (r.x.conflict) { s.days.clear(); await loadDev(); await openSnap(id, true); R(); return toast('Máy vừa được sửa tại chỗ. Đã tải lịch mới, hãy sửa lại.'); }
        if (r.ok || r.late) { s.days.clear(); if (S.dev == id) S.ed = false; await loadDev(); if (r.ok) await openSnap(id, true); R(); }
      });
    });
  },

  tpl(v, e) { S.tpl = e.dataset.id; S.day = 0; R(); }, day(v) { S.day = +v; R(); },
  async save() { const t = T(S.tpl); if (await saveT(t)) toast('Đã lưu nháp'); R(); },
  badd() { const b = { id: nid(), t: '12:00', n: 'Chuông mới', on: true, p: [one('raw:bell_3')] }; cur().push(b); R(); const n = $('#n' + b.id); n.scrollIntoView({ block: 'center' }); n.focus(); n.select(); },
  bdel(v, e) { const u = snap(), b = bellRow(e); put(cur().filter((x) => x != b)); R(); toast(`Đã xóa chuông ${b.t} ${b.n}`, u); },
  combo(v, e) { C = cp(bellRow(e)); openP = -1; comboDraw(); }, padd() { C.p.push(one('raw:bell_3')); comboDraw(); $('.db').scrollTop = 1e5; }, pdel(v, e) { C.p.splice(pi(e), 1); if (C.p[0].when == 'at') C.p[0].when = 'seq'; openP = -1; comboDraw(); }, pup(v, e) { mv(pi(e), -1); }, pdn(v, e) { mv(pi(e), 1); }, popen(v, e) { openP = openP == pi(e) ? -1 : pi(e); comboDraw(); },
  plis(v, e) { const r = cur1(C.p[pi(e)])[0], s = song(r); listen(r, tone(r).t, s ? songUrl(s.id) : ''); },
  csave() { const l = cur(); l[l.findIndex((b) => b.id == C.id)] = C; C = null; $('#dlg').close(); R(); },
  copy() {
    const m = S.tab == 'mau', t = T(S.tpl), s = snaps.get(S.dev), i = m ? S.day : s.view, src = cp(cur()), n = m ? t.data.days.length : s.prog.dayCount, name = (j) => m ? dayName(t, j) : devDay(s.prog, j).n, pid = m ? 0 : s.prog.id;
    const get = (j) => m ? t.data.days[j].bells : dayOf(s, j), set = (j, l) => { if (m) t.data.days[j].bells = l; else s.days.set(pid + ':' + j, l); };
    ask(`Chép ${src.length} chuông của ${E(name(i))}`, `<p class="mu">Chuông cũ của ngày được chọn sẽ bị thay.</p><div style="display:grid;grid-template-columns:repeat(auto-fill,minmax(120px,1fr))">${Array.from({ length: n }, (_, j) => j == i ? '' : `<label class="row" style="min-height:42px"><input type="checkbox" class="cd" value="${j}">${E(name(j))}</label>`).join('')}</div>`, 'Chép', () => {
      const l = $$('.cd:checked').map((x) => +x.value), o = l.map((j) => cp(get(j)));
      if (!l.length) return false;
      l.forEach((j) => set(j, cp(src).map((b) => ({ ...b, id: nid(), raw: undefined }))));
      toast(`Đã chép sang ${l.length} ngày`, () => l.forEach((j, x) => set(j, o[x])));
    });
  },
  dadd() { const t = T(S.tpl), o = cp(t.data), l = t.data.days; l.push({ name: '', label: '', bells: cp(l.at(-1).bells).map((b) => ({ ...b, id: nid() })) }); S.day = l.length - 1; R(); toast('Đã thêm ngày, chép từ ngày trước', () => { t.data = o; }); },
  tnew() { ask('Tạo lịch mẫu', `<label class="f">Tên lịch<input class="in" id="v1" maxlength="60"></label><label class="f">Bắt đầu từ<select class="in" id="v2">${opt(tpls.map((t) => [t.id, t.n]), S.tpl)}</select></label><p class="mu sm">Lịch mới là bản nháp cho tới khi bạn phát hành.</p>`, 'Tạo bản nháp', async () => { const n = val('v1'); if (!n) return false; const r = await api('POST', 'mau', { name: n, data: T($('#v2').value).data }); if (!r) return false; S.tpl = takeT(r).id; S.day = 0; }); },
  tmore(v, e) { const t = T(S.tpl); menu(e, [['dren', 'Tên riêng của ' + dayName(t, S.day), 'edit'], ['tdup', 'Nhân bản lịch này', 'copy'], ...(t.pub && diffT(t).length ? [['treset', 'Bỏ các chỗ sửa', 'undo']] : []), ...(t.data.days.length > 1 ? [['ddel', 'Xóa ' + dayName(t, S.day), 'del', '', '', 'badc']] : []), ...(!t.pub ? [['tdel', 'Xóa bản nháp', 'del', '', '', 'badc']] : [])]); },
  dren() { const t = T(S.tpl), d = t.data.days[S.day]; ask('Tên riêng của ' + dayName(t, S.day), `<label class="f">Ví dụ Khai giảng, Ngày Vipassana<input class="in" id="v1" maxlength="60" value="${E(d.label)}"></label>`, 'Xong', () => { d.label = $('#v1').value.trim(); }); },
  async tdup() { const t = T(S.tpl), r = await api('POST', 'mau', { name: (t.n + ' (bản sao)').slice(0, 60), data: t.data }); if (!r) return; S.tpl = takeT(r).id; R(); toast('Đã nhân bản, đang là bản nháp'); },
  treset() { const t = T(S.tpl), o = [t.n, t.data], { name, ...d } = cp(t.pub); t.n = name; t.data = d; R(); toast('Đã về bản đang phát hành, nhớ bấm Lưu nháp', () => { [t.n, t.data] = o; }); },
  ddel() {
    const t = T(S.tpl), i = S.day, o = cp(t.data), n = dayName(t, i);
    t.data.days.splice(i, 1);
    if (i < t.data.startIndex) t.data.startIndex--;
    t.data.startIndex = Math.min(t.data.startIndex, t.data.days.length - 1);
    // Nhóm ngày ghi theo thứ tự ngày: ngày bị xóa thì bỏ ra, các ngày sau lùi một.
    t.data.dayGroups = (t.data.dayGroups || '').split(',').map((g) => g.split('+').map(Number).filter((x) => x != i && !isNaN(x)).map((x) => x > i ? x - 1 : x).join('+')).filter((g) => g !== '').join(',');
    R();
    toast('Đã xóa ' + n, () => { t.data = o; });
  },
  async tdel() { const t = T(S.tpl), r = await api('DELETE', 'mau/' + t.id); if (!r) return; tpls = tpls.filter((x) => x != t); S.tpl = tpls[0]?.id || ''; R(); toast('Đã bỏ ' + t.n + ' vào thùng rác', async () => { if (await api('POST', 'kho/lai', { id: r.rac })) { await loadMau(); S.tpl = t.id; } }); },
  pub() {
    const t = T(S.tpl), c = diffT(t), dr = !t.pub, o = before2();
    ask(`Phát hành ${E(t.n)}?`, `<p>Lịch ${dr ? 'sẽ hiện' : 'được cập nhật'} trong “Mẫu có sẵn” của app. Máy đã lấy lịch này về vẫn giữ lịch đang chạy.</p>${o.length ? `<p class="mu">${o.length} máy chưa lên bản 2.0 sẽ chưa thấy: ${E(o.map(appName).join(', '))}.</p>` : ''}${dr ? '' : chg(c)}`, 'Phát hành', async () => { if (dirtyT(t) && !(await saveT(t))) return false; const r = await api('POST', 'mau/' + t.id + '/phat-hanh', {}); if (!r) return false; takeT(r); toast('Đã phát hành bản ' + r.ver); });
  },
  unpub() { const t = T(S.tpl); ask(`Thu hồi ${E(t.n)} về nháp?`, '<p>Lịch ẩn khỏi “Mẫu có sẵn” của app. Máy đã lấy lịch này về vẫn chạy như cũ.</p>', 'Thu hồi về nháp', async () => { if (dirtyT(t) && !(await saveT(t))) return false; const r = await api('POST', 'mau/' + t.id + '/thu-hoi', {}); if (!r) return false; takeT(r); toast('Đã thu hồi về nháp'); }); },

  grp(v, e) { S.grp = e.dataset.id; S.sel.clear(); R(); }, flt(v) { S.flt = v; R(); },
  listen(v, e) { const k = e.dataset.k; listen(k, tone(k).t, songUrl(k)); },
  enc(v, e) { setEnc([e.closest('tr').dataset.id], !!v); }, upl() { upl(); }, udel(v) { keepUp(); S.up.splice(+v, 1); upl(); }, ugo() { run(); },
  smore(v, e) { const id = e.closest('tr').dataset.id; menu(e, [['sren', 'Đổi tên', 'edit', '', id], ['srep', 'Thay file', 'swap', '', id], ['smv', 'Đưa lên trong nhóm', 'up', '-1', id], ['smv', 'Đưa xuống trong nhóm', 'down', '1', id], ['sgrp', 'Chuyển nhóm', 'note', '', id], ['sbin', 'Bỏ vào thùng rác', 'del', '', id, 'badc']]); },
  sren(v, e) { const s = song(e.dataset.id); ask('Đổi tên bài', `<label class="f">Tên bài<input class="in" id="v1" maxlength="120" value="${E(s.t)}"></label><p class="mu sm">Máy từ bản 2.0 đổi tên theo, lịch không đổi.</p>`, 'Đổi tên', async () => { const n = val('v1'); if (!n) return false; await patch([s.id], { title: n }, 'Đã đổi tên', () => patch([s.id], { title: s.t }, 'Đã về tên cũ')); }); },
  srep(v, e) { const s = song(e.dataset.id), d = usedD(s); RF = s.id; dlg('Thay file của ' + E(s.t), `<label class="drop" style="margin:0;cursor:pointer"><span>${I('swap')}</span><div><b class="b">Chọn file mới</b><p class="mu sm">Lịch mẫu và lịch máy vẫn trỏ đúng bài này.</p></div><input type="file" data-c="rfile" accept="audio/*" hidden></label><progress max="100" value="0" id="rv" hidden></progress><p class="mu">${d.length ? E(d.join(', ')) + ' đang dùng bài này. Máy từ bản 2.0 tự tải file mới khi có Wi-Fi, máy cũ hơn vẫn phát file cũ.' : 'Chưa máy nào dùng bài này.'} File cũ giữ 30 ngày để lấy lại.</p>`, B('no', 'Để sau')); },
  async smv(v, e) { const s = song(e.dataset.id), l = inG(s.g).map((x) => x.id), i = l.indexOf(s.id), j = i + +v; if (j < 0 || j >= l.length) return; [l[i], l[j]] = [l[j], l[i]]; if (await api('POST', 'kho/thu-tu', { group: s.g, ids: l })) { await loadKho(); R(); } },
  sgrp(v, e) { S.sel = new Set([e.dataset.id]); A.bgrp(); }, sbin(v, e) { binIt([e.dataset.id]); },
  async unbin(v, e) { if (!(await api('POST', 'kho/lai', { id: e.closest('tr').dataset.id }))) return; await Promise.all([loadKho(), loadMau()]); R(); toast('Đã lấy lại'); },
  bclr() { S.sel.clear(); R(); }, benc() { setEnc([...S.sel], true); }, bpub() { setEnc([...S.sel], false); }, bbin() { binIt([...S.sel]); },
  bgrp() { const l = [...S.sel]; ask(`Chuyển ${l.length} bài sang nhóm khác`, `<label class="f">Nhóm<select class="in" id="v1">${opt(groups.map((g) => [g.id, g.n]), song(l[0]).g)}</select></label>`, 'Chuyển nhóm', async () => { await patch(l, { group: $('#v1').value }, `Đã chuyển ${l.length} bài`); }); },
  gnew() { ask('Tạo nhóm nhạc', '<label class="f">Tên nhóm<input class="in" id="v1" maxlength="60"></label><p class="mu sm">App từ bản 2.0 hiện nhóm mới ở màn Nhạc chuông, khi nhóm đã có bài.</p>', 'Tạo nhóm', async () => { const n = val('v1'); if (!n) return false; const r = await api('POST', 'kho/nhom', { name: n }); if (!r) return false; await loadKho(); S.grp = r.id; }); },
  gmore(v, e) { menu(e, [['gren', 'Đổi tên nhóm', 'edit'], ['gmv', 'Đưa lên', 'up', '-1'], ['gmv', 'Đưa xuống', 'down', '1'], ['gdel', 'Xóa nhóm', 'del', '', '', 'badc']]); },
  gren() { const g = groups.find((x) => x.id == S.grp); ask('Đổi tên nhóm', `<label class="f">Tên nhóm<input class="in" id="v1" maxlength="60" value="${E(g.n)}"></label>`, 'Đổi tên', async () => { const n = val('v1'); if (!n || !(await api('PATCH', 'kho/nhom/' + g.id, { name: n }))) return false; await loadKho(); }); },
  async gmv(v) { const l = groups.map((g) => g.id), i = l.indexOf(S.grp), j = i + +v; if (j < 0 || j >= l.length) return; [l[i], l[j]] = [l[j], l[i]]; if (await api('POST', 'kho/thu-tu', { ids: l })) { await loadKho(); R(); } },
  async gdel() { const g = groups.find((x) => x.id == S.grp), n = inG(S.grp).length; if (n) return dlg('Chưa xóa được nhóm', `<p>${E(g.n)} còn ${n} bài. Chuyển các bài sang nhóm khác hoặc bỏ vào thùng rác trước.</p>`, B('no', 'Đã hiểu', 'p')); if (!(await api('DELETE', 'kho/nhom/' + g.id))) return; S.grp = 'all'; await loadKho(); R(); toast('Đã xóa nhóm ' + g.n); },

  kh(v, e) { Object.assign(S, { kh: e.dataset.id, tk: 0, kd: 0 }); R(); }, tk(v) { S.tk = +v; R(); }, kd(v) { S.kd = +v; R(); },
  knew() { ask('Tạo khóa giữ kín', '<label class="f">Tên khóa<input class="in" id="v1" maxlength="60"></label><label class="f">Số ngày<input class="in" id="v2" inputmode="numeric" value="1"></label>', 'Tạo bản nháp', async () => { const n = val('v1'); if (!n) return false; const r = await api('POST', 'khoa/khoa', { name: n, days: Math.min(60, Math.max(1, parseInt($('#v2').value) || 1)), nhap: true }); if (!r) return false; await loadKhoa(); Object.assign(S, { kh: r.id, tk: 0, kd: 0 }); }); },
  kopen() { const k = K(S.kh); ask(`Mở ${E(k.name)}?`, '<p>Các máy được cấp sẽ thấy khóa này. Mở rồi vẫn thu hồi về nháp được.</p>', 'Mở khóa', async () => { if (!(await api('PUT', 'khoa/khoa/' + k.id + '/nhap', { nhap: false }))) return false; k.nhap = false; toast('Đã mở ' + k.name); }); },
  kclose() { const k = K(S.kh); ask(`Thu hồi ${E(k.name)} về nháp?`, '<p>Khóa ẩn khỏi các máy được cấp. Quyền vẫn giữ, mở lại là thấy như cũ.</p>', 'Thu hồi về nháp', async () => { if (!(await api('PUT', 'khoa/khoa/' + k.id + '/nhap', { nhap: true }))) return false; k.nhap = true; toast('Đã thu hồi ' + k.name + ' về nháp'); }); },
  tkadd() { const k = K(S.kh); ask('Thêm thời khóa biểu', '<label class="f">Tên<input class="in" id="v1" maxlength="60" placeholder="Bắt đầu 10:00"></label><p class="mu sm">Chép giờ từ thời khóa biểu đang xem.</p>', 'Thêm', async () => { const n = val('v1'); if (!n || !(await putKhoa('/tkb', { name: n, lich: tkbs(k)[S.tk].lich }, 'POST'))) return false; S.tk = k.tkb.length; }); },
  tkmore(v, e) { menu(e, [['tkren', 'Đổi tên thời khóa biểu', 'edit'], ...(K(S.kh).tkb.length ? [['tkdel', 'Xóa thời khóa biểu này', 'del', '', '', 'badc']] : [])]); },
  tkren() { const t = tkbs(K(S.kh))[S.tk]; ask('Đổi tên thời khóa biểu', `<label class="f">Tên<input class="in" id="v1" maxlength="60" value="${E(tkName(t))}"></label>`, 'Đổi tên', async () => { const n = val('v1'); if (!n || !(await putKhoa('/tkb/' + t.id, { name: n }))) return false; }); },
  tkdel() { const t = tkbs(K(S.kh))[S.tk]; ask(`Xóa ${E(tkName(t))}?`, '<p>Lịch riêng mà các máy đã sửa từ thời khóa biểu này cũng mất. Không lấy lại được.</p>', 'Xóa', async () => { if (!(await putKhoa('/tkb/' + t.id, undefined, 'DELETE'))) return false; S.tk = 0; }, 'r'); },
  async kdadd() { const k = K(S.kh); if (await putKhoa('', { days: k.days + 1 })) { S.kd = k.days - 1; R(); toast('Đã thêm ngày ' + k.days); } },
  kdrop() { const k = K(S.kh), n = tkbs(k).some((t) => (t.lich[k.days - 1] || []).length); const go = async () => { if (!(await putKhoa('', { days: k.days - 1 }))) return false; S.kd = k.days - 1; }; if (!n) return go(); ask(`Bớt Ngày ${k.days}?`, '<p>Các giờ phát của ngày này trong mọi thời khóa biểu sẽ mất.</p>', 'Bớt ngày này', go, 'r'); },
  kadd() { const k = K(S.kh); if (!k.bai.length) return toast('Tải bài vào khóa trước rồi mới đặt giờ'); const l = tkbs(k)[S.tk].lich[S.kd] || [], z = l.at(-1), t = z ? hm(Math.min(sec(z.t) + Math.ceil(((bai(k, z.b)?.ms || 0) / 1000 + 600) / 300) * 300, 85800)) : '09:00'; saveTk((x) => x[S.kd].push({ t, b: k.bai[0].id }), 'Đã thêm giờ phát ' + t, true); },
  kdel(v, e) { const i = +e.closest('tr').dataset.v; saveTk((x) => x[S.kd].splice(i, 1), 'Đã xóa giờ phát', true); },
  kplay(v) { const s = bai(K(S.kh), v); listen('khoa:' + v, s.title, '/quan-tri/api/khoa/bai/' + v); },
  kmore(v, e) { menu(e, [['kren', 'Đổi tên', 'edit', v], ['kbin', 'Xóa bài', 'del', v, '', 'badc']]); },
  kren(v) { const s = bai(K(S.kh), v); ask('Đổi tên bài', `<label class="f">Tên bài<input class="in" id="v1" maxlength="120" value="${E(s.title)}"></label>`, 'Đổi tên', async () => { const n = val('v1'); if (!n || !(await api('PATCH', 'khoa/bai/' + v, { title: n }))) return false; s.title = n; }); },
  kbin(v) { const k = K(S.kh), s = bai(k, v), used = tkbs(k).filter((t) => t.lich.flat().some((x) => x.b == v)); if (used.length) return dlg('Chưa xóa được bài', `<p>${E(s.title)} còn ở: ${E(used.map(tkName).join(', '))}. Xóa giờ phát của bài trước.</p>`, B('no', 'Đã hiểu', 'p')); ask(`Xóa ${E(s.title)}?`, '<p>Bài mất hẳn khỏi kho của khóa, không có trong Thùng rác.</p>', 'Xóa hẳn', async () => { if (!(await api('DELETE', 'khoa/bai/' + v))) return false; await loadKhoa(); toast('Đã xóa ' + s.title); }, 'r'); },
  krev(v, e) { const a = A2(e.dataset.id); grant(a, a.khoa.filter((x) => x != S.kh), 'Đã thu hồi của ' + appName(a)); },
  kgive() { const l = apps.filter((d) => d.id && !d.khoa.includes(S.kh)); ask('Cấp thêm máy', l.map((d) => `<label class="row" style="min-height:44px"><input type="checkbox" class="cd" value="${E(d.key)}"><span class="gr"><b class="b">${E(appName(d))}</b> <span class="mu sm">${kindOf(d)}${d.code ? ', mã ' + E(d.code) : ''}</span></span></label>`).join('') || '<p>Mọi máy đều đã được cấp.</p>', 'Cấp quyền', async () => { const s = $$('.cd:checked').map((x) => A2(x.value)); if (!s.length) return false; for (const a of s) await grant(a, [...a.khoa, S.kh]); toast(`Đã cấp cho ${s.length} máy`); }); },

  pp() { if (!PL.key) return; if (au.paused) au.play().catch(() => {}); else au.pause(); }, pstop() { au.pause(); au.removeAttribute('src'); PL.key = ''; bar(); soft(); },
  async cpw() { if ($('#p2').value != $('#p3').value) return toast('Hai ô mật khẩu mới chưa giống nhau'); if (await api('POST', 'doimk', { cu: $('#p1').value, moi: $('#p2').value })) { ['p1', 'p2', 'p3'].forEach((i) => { $('#' + i).value = ''; }); toast('Đã đổi mật khẩu'); } },
  async cem() { const r = await api('POST', 'email', { email: $('#em').value.trim(), mk: $('#p4').value }); if (r) toast(r.sent ? 'Đã gửi thư tới email mới. Bấm đường dẫn trong thư để xác nhận.' : r.verify ? 'Cloudflare vừa gửi thư xác nhận tới email đó. Bấm xác nhận rồi quay lại gửi lần nữa.' : 'Chưa gửi được. Email này cần được thêm và xác nhận trong Cloudflare trước.'); },
  async out() { await raw('POST', 'ra', {}); leaving = true; location.reload(); }, async outall() { if (await api('POST', 'raHet', {})) toast('Đã đăng xuất các nơi khác'); },
};
let RF = '';
const stopCount = () => { if (S.count) clearInterval(S.count.t); S.count = null; };
const pickDev = (id) => undirty(() => { S.dev = id; S.ed = false; stopCount(); R(); needSnap(); });
const bad = (e) => { e.classList.add('err'); toast('Giờ chưa đúng, nhập dạng 06:30'); };
const items = (g) => inG(g).map((s) => [s.id]);

// ───── Ô nhập ─────
const Ch = {
  bt(e) { const t = tm(e.value); if (!t) return bad(e); bellRow(e).t = t; R(); }, bn(e) { const b = bellRow(e); b.n = e.value.trim() || b.n; R(); }, bon(e) { bellRow(e).on = e.checked; R(); },
  async an(e) { const a = A2(S.app), n = e.value.trim(); if (!n || n == appName(a)) return R(); if (await api('PATCH', 'khoa/may/' + a.key, { name: n })) { a.name = n; const d = a.bell && D(a.bell); if (d) d.name = n; toast('Đã đổi tên máy'); } R(); },
  tn(e) { const t = T(S.tpl); t.n = e.value.trim() || t.n; R(); }, async kn(e) { const n = e.value.trim(); if (n && n != K(S.kh).name && (await putKhoa('', { name: n }))) toast('Đã đổi tên khóa'); else R(); },
  grant(e) { const a = A2(S.app), k = e.dataset.v; grant(a, e.checked ? [...a.khoa, k] : a.khoa.filter((x) => x != k), `${e.checked ? 'Đã cấp' : 'Đã thu hồi'} ${K(k).name}`); },
  vol(e) { const id = S.dev, o = st(D(id)).volume, v = +e.value; cmd(id, 'volume', { pct: v }, `Đã đặt âm lượng ${v}%`).then((r) => { if (r?.ok && o) toast(`Đã đặt âm lượng ${v}%`, () => cmd(id, 'volume', { pct: o }, `Đã về ${o}%`)); }); },
  prog(e) { const s = snaps.get(S.dev); pickProg(s, +e.value); R(); },
  dev(e) { pickDev(e.value); }, tpl(e) { S.tpl = e.value; S.day = 0; R(); }, grp(e) { S.grp = e.value; S.sel.clear(); R(); }, kh(e) { Object.assign(S, { kh: e.value, tk: 0, kd: 0 }); R(); },
  all(e) { S.sel = new Set(e.checked ? amList().map((s) => s.id) : []); R(); }, pick(e) { const id = e.closest('tr').dataset.id; if (e.checked) S.sel.add(id); else S.sel.delete(id); R(); },
  kt(e) { const t = tm(e.value), i = +e.closest('tr').dataset.v; if (!t) return bad(e); saveTk((l) => { l[S.kd][i].t = t; }, 'Đã lưu', true); }, ks(e) { const i = +e.closest('tr').dataset.v; if (e.value) saveTk((l) => { l[S.kd][i].b = e.value; }, 'Đã lưu', true); },
  pm(e) { const p = C.p[pi(e)], g = grpOf(p), v = e.value; delete p.rotate; delete p.byDay; delete p.src; p.idx = 0; if (v == 'one') p.items = [[p.items[0]?.[0] || 'raw:bell_3']]; else { const l = p.items.length > 1 ? p.items : items(g); if (!l.length) { toast('Nhóm này chưa có bài'); return comboDraw(); } p.items = l; if (v == 'rot') p.rotate = true; else p.byDay = true; } comboDraw(); },
  pk(e) { const i = pi(e), p = C.p[i]; p.when = e.value; if (i && p.when != 'seq') { const z = plan({ ...C, p: C.p.slice(0, i) }).at(-1).e; p.at = hm(Math.min(86340, Math.ceil((z + (p.when == 'end' ? dur(p) : 0)) / 60) * 60)); } comboDraw(); },
  pa(e) { const t = tm(e.value); if (!t) return bad(e); C.p[pi(e)].at = t; comboDraw(); },
  ps(e) { const p = C.p[pi(e)]; if (!e.value) return; if (mode(p) == 'one') p.items = [[e.value]]; else { const l = items(e.value); if (!l.length) { toast('Nhóm này chưa có bài'); return comboDraw(); } p.items = l; p.idx = 0; } comboDraw(); },
  pi(e) { const p = C.p[pi(e)], id = e.dataset.v, at = p.items.findIndex((x) => (song(x[0])?.id || x[0]) == id); if (e.checked && at < 0) p.items.push([id]); else if (!e.checked && at >= 0) { if (p.items.length == 1) { e.checked = true; return toast('Cần ít nhất một bài'); } p.items.splice(at, 1); } p.idx = 0; comboDraw(); },
  file(e) { add([...e.files]); }, rfile(e) { if (e.files[0]) replaceFile(RF, e.files[0]); },
};

// ───── Dựng trang ─────
document.getElementById('app').outerHTML = '<div class="app"><nav class="rail" id="rail" aria-label="Mục chính"></nav><div class="work" id="work"></div><div class="play" id="play" hidden></div></div><nav class="bn" id="bn" aria-label="Mục chính"></nav><dialog id="dlg"></dialog><div class="menu" id="menu"></div><div id="toast" role="status" popover="manual"></div>';
document.title = 'Quản trị chuông';
try { const n = localStorage.getItem('nen'); if (n) setTheme(n); } catch (e) {}
document.addEventListener('click', (e) => { const t = e.target; if ($('#menu').classList.contains('on') && !t.closest('#menu')) $('#menu').classList.remove('on'); if (t == $('#dlg')) return A.no(); if (t.matches('input,select,option')) return; const b = t.closest('[data-a]'); if (!b || b.disabled) return; if (b.closest('#menu')) $('#menu').classList.remove('on'); A[b.dataset.a]?.(b.dataset.v, b); });
document.addEventListener('change', (e) => Ch[e.target.dataset?.c]?.(e.target));
document.addEventListener('input', (e) => { const t = e.target, i = t.dataset?.i; if (t.id == 'vol') $('#vv').textContent = t.value + '%'; if (i == 'fq') { S.fq = t.value; $('#tbl').innerHTML = tbTable(); } if (i == 'q') { S.q = t.value; $('#tbl').innerHTML = amTable(); } if (i == 'seek') { au.currentTime = +t.value; $('#pc').textContent = ms(+t.value); } if (i == 'pq') { PI = 0; pal(t.value); } });
document.addEventListener('keydown', (e) => {
  const ed = e.target.matches?.('input:not([type=checkbox]):not([type=range]),select');
  if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() == 'k') { e.preventDefault(); if (!$('#dlg').open) A.find(); return; }
  if ($('#pq') && $('#dlg').open) { if (/Arrow(Up|Down)/.test(e.key)) { e.preventDefault(); PI = (PI + (e.key == 'ArrowDown' ? 1 : -1) + PA.length) % (PA.length || 1); pal($('#pq').value); } if (e.key == 'Enter') { e.preventDefault(); A.prun(PI); } return; }
  if (e.key == 'Enter') { if (ed) { if ($('#dlg').open && $('#dlg [data-a=yes]') && e.target.id == 'v1') { e.preventDefault(); $('#dlg [data-a=yes]').click(); } else e.target.blur(); } else if (e.target.matches('tr[data-a]')) e.target.click(); }
  if (e.key == ' ' && !ed && !e.target.closest?.('button,label,input,dialog') && PL.key) { e.preventDefault(); A.pp(); }
});
$('#dlg').addEventListener('cancel', (e) => { if (busy) e.preventDefault(); });
$('#dlg').addEventListener('close', () => { C = null; if (!busy) S.up = null; $('#dlg').innerHTML = ''; });
addEventListener('dragover', (e) => { e.preventDefault(); document.body.classList.add('drag'); });
addEventListener('dragleave', (e) => { if (!e.relatedTarget) document.body.classList.remove('drag'); });
addEventListener('drop', (e) => { e.preventDefault(); document.body.classList.remove('drag'); if (/am|hdt/.test(S.tab) && S.grp != 'bin' && !busy && e.dataTransfer.files.length) add([...e.dataTransfer.files]); });
addEventListener('beforeunload', (e) => { if (!leaving && (busy || tpls.some(dirtyT) || [...snaps.values()].some(devDirty))) e.preventDefault(); });

// Đường dẫn trong thư mở khi đang đăng nhập.
const hash = location.hash;
if (hash.startsWith('#mk=')) raw('POST', 'ra', {}).then(() => { leaving = true; location.reload(); });
else {
  R();
  Promise.all([loadMe(), loadKho(), loadFleet(), loadDev(), loadKhoa(), loadMau()]).then((l) => { S.ready = true; R(); if (l.some((x) => !x)) toast('Có phần chưa tải được, bấm lại mục đó để thử lại'); if (S.tab == 'may') needSnap(); });
  if (hash.startsWith('#email=')) { history.replaceState(null, '', location.pathname); raw('POST', 'xacnhan', { token: hash.slice(7) }).then((r) => toast(r.ok ? 'Đã xác nhận email' : r.j.error || 'Lỗi')); }
}
// Không chạm vào trang quá lâu thì tự đăng xuất; tự làm mới không tính là đang dùng.
let touched = Date.now();
['pointerdown', 'keydown'].forEach((n) => document.addEventListener(n, () => { touched = Date.now(); }));
setInterval(async () => {
  if (Date.now() - touched > 30 * 60000 && !busy) { await raw('POST', 'ra', {}); leaving = true; location.reload(); return; }
  if (document.hidden || $('#dlg').open || busy) return;
  if (S.tab == 'may' && !S.ed && !S.count) { await loadDev(); soft(); needSnap(); }
}, 30000);
}
