/**
 * Mã chạy trong trình duyệt của web quản trị. Viết thành hàm thật rồi gửi đi bằng toString() để còn kiểm cú pháp được.
 * Không dùng dấu huyền hay mẫu chuỗi (Worker triển khai bằng String.raw). Mọi chữ từ máy chủ đưa vào bằng textContent.
 */
export const CSS = [
  "*{margin:0;padding:0;box-sizing:border-box}",
  "body{font-family:system-ui,-apple-system,Segoe UI,Roboto,sans-serif;background:#fff;color:#1C2541;font-size:16px}",
  "button,input,select{font:inherit;color:inherit}",
  ".top{display:flex;flex-wrap:wrap;gap:6px;align-items:center;padding:12px 16px;border-bottom:1px solid #E7E2D7;position:sticky;top:0;background:#fff;z-index:2}",
  ".top b{margin-right:auto;color:#1F2D5C;font-size:17px}",
  ".tab{border:0;background:none;padding:8px 13px;border-radius:99px;color:#5F6474;cursor:pointer}",
  ".tab.on{background:#1E2B58;color:#fff;font-weight:600}",
  ".wrap{display:flex;align-items:flex-start;max-width:1100px;margin:0 auto}",
  ".side{width:280px;flex:none;background:#FAF7F0;padding:14px;min-height:calc(100vh - 62px);border-right:1px solid #E7E2D7}",
  ".main{flex:1;min-width:0;padding:22px}",
  "@media(max-width:720px){.wrap{display:block}.side{width:auto;min-height:0;border-right:0;border-bottom:1px solid #E7E2D7}.main{padding:16px}.top{gap:2px;padding:10px 8px}.top b{width:100%;padding-left:6px}.tab{flex:1;padding:8px 2px;font-size:14px}.sch input[type=time]{width:128px}.sch input:not([type]){flex:1;width:120px;min-width:0}}",
  ".it{display:flex;width:100%;justify-content:space-between;gap:10px;align-items:center;text-align:left;padding:12px;border:1px solid transparent;border-radius:12px;background:none;cursor:pointer;font-weight:600}",
  ".it.on{background:#fff;border-color:#DCCB9F}",
  ".it span{font-weight:400;color:#5F6474;font-size:13px;text-align:right}",
  ".bad{color:#A5231B!important}",
  ".lab{color:#5F6474;font-size:14px}",
  ".big{font-size:52px;font-weight:700;color:#1F2D5C;line-height:1.2}",
  ".big em{font-style:normal;font-size:20px;font-weight:500;margin-left:12px;color:#1C2541}",
  ".btns{display:flex;flex-wrap:wrap;gap:8px;margin:14px 0}",
  ".b{border:0;padding:11px 18px;border-radius:12px;background:#F1ECE0;font-weight:600;cursor:pointer}",
  ".b.p{background:#1E2B58;color:#fff}.b.d{color:#A5231B}.b:disabled{opacity:.5}",
  ".row{display:flex;flex-wrap:wrap;gap:10px;align-items:center;padding:12px 0;border-top:1px solid #E7E2D7}",
  ".row .r{margin-left:auto;display:flex;flex-wrap:wrap;gap:6px}",
  "input,select{border:1px solid #D6CFBF;border-radius:10px;padding:10px 12px;background:#fff;max-width:100%}",
  "input[type=checkbox]{width:20px;height:20px;accent-color:#1E2B58}",
  "label{display:inline-flex;gap:6px;align-items:center}",
  "h2{font-size:18px;color:#1F2D5C;margin:22px 0 8px}h2:first-child{margin-top:0}",
  ".note{background:#F6ECD6;color:#84590F;border-radius:12px;padding:12px 14px;margin:10px 0;font-size:14px}",
  ".login{max-width:340px;margin:14vh auto;padding:0 20px;display:flex;flex-direction:column;gap:12px}",
  ".link{border:0;background:none;color:#84590F;cursor:pointer;padding:6px}",
  "#toast{position:fixed;left:50%;bottom:18px;transform:translateX(-50%);background:#1C2541;color:#fff;border-radius:12px;padding:12px 18px;max-width:92vw;z-index:9}",
].join("");

/** Đồ dùng chung của hai trang: dựng phần tử, gọi máy chủ, báo ngắn. */
function kit() {
  function h(tag, attrs) {
    var e = document.createElement(tag);
    for (var k in attrs || {}) {
      var v = attrs[k];
      if (v === null || v === undefined || v === false) continue;
      if (k.slice(0, 2) === "on") e.addEventListener(k.slice(2), v);
      else if (k === "class") e.className = v;
      else if (k === "value" || k === "checked") e[k] = v;
      else e.setAttribute(k, v === true ? "" : v);
    }
    for (var i = 2; i < arguments.length; i++) {
      var add = function (c) {
        if (Array.isArray(c)) c.forEach(add);
        else if (c !== null && c !== undefined && c !== false) e.appendChild(typeof c === "object" ? c : document.createTextNode(String(c)));
      };
      add(arguments[i]);
    }
    return e;
  }
  var timer;
  function toast(t) {
    var e = document.getElementById("toast") || document.body.appendChild(h("div", { id: "toast", role: "status" }));
    e.textContent = t;
    e.style.display = "block";
    clearTimeout(timer);
    timer = setTimeout(function () { e.style.display = "none"; }, 5000);
  }
  async function api(method, path, data, raw) {
    var o = { method: method, headers: {} };
    if (raw) { o.body = raw; }
    else if (data !== undefined) { o.body = JSON.stringify(data); o.headers["content-type"] = "application/json"; }
    var r;
    try { r = await fetch("/quan-tri/api/" + path, o); }
    catch (e) { return { ok: false, status: 0, j: { error: "Không có mạng" } }; }
    var j = {};
    try { j = await r.json(); } catch (e) {}
    return { ok: r.ok, status: r.status, j: j };
  }
  return { h: h, api: api, toast: toast, root: document.getElementById("app") };
}

function loginPage(K) {
  var h = K.h, api = K.api, toast = K.toast, root = K.root;
  var hash = location.hash.slice(1);
  function show() {
    root.textContent = "";
    root.appendChild(h.apply(null, ["form", { class: "login", onsubmit: function (e) { e.preventDefault(); } }].concat(Array.from(arguments))));
  }
  function signIn() {
    var id = h("input", { placeholder: "Tên", autocomplete: "username", value: "admin" });
    var mk = h("input", { placeholder: "Mật khẩu", type: "password", autocomplete: "current-password" });
    show(h("h2", null, "Đăng nhập"), id, mk,
      h("button", { class: "b p", onclick: async function () {
        var r = await api("POST", "login", { id: id.value.trim(), mk: mk.value });
        if (r.ok) location.reload(); else toast(r.j.error || "Lỗi");
      } }, "Vào"),
      h("button", { class: "link", type: "button", onclick: async function () {
        var r = await api("POST", "quen", {});
        toast(r.ok ? "Nếu đã đặt email khôi phục, thư đã được gửi. Xem cả mục Spam." : r.j.error || "Lỗi");
      } }, "Quên mật khẩu"));
  }
  if (hash.indexOf("mk=") === 0) {
    var a = h("input", { placeholder: "Mật khẩu mới", type: "password", autocomplete: "new-password" });
    var b = h("input", { placeholder: "Nhập lại", type: "password", autocomplete: "new-password" });
    show(h("h2", null, "Mật khẩu mới"), a, b, h("button", { class: "b p", onclick: async function () {
      if (a.value !== b.value) return toast("Hai ô chưa giống nhau");
      var r = await api("POST", "datlai", { token: hash.slice(3), moi: a.value });
      if (!r.ok) return toast(r.j.error || "Lỗi");
      history.replaceState(null, "", location.pathname);
      signIn(); toast("Đã đổi. Đăng nhập bằng mật khẩu mới.");
    } }, "Lưu"));
  } else if (hash.indexOf("email=") === 0) {
    show(h("h2", null, "Xác nhận email"), h("button", { class: "b p", onclick: async function () {
      var r = await api("POST", "xacnhan", { token: hash.slice(6) });
      history.replaceState(null, "", location.pathname);
      signIn(); toast(r.ok ? "Đã xác nhận email" : r.j.error || "Lỗi");
    } }, "Xác nhận"));
  } else signIn();
}

function adminPage(K) {
  var h = K.h, api = K.api, toast = K.toast, root = K.root;
  var tab = "may", body = h("div");
  // Đường dẫn xác nhận email mở khi đang đăng nhập.
  if (location.hash.indexOf("#email=") === 0) {
    api("POST", "xacnhan", { token: location.hash.slice(7) }).then(function (r) { toast(r.ok ? "Đã xác nhận email" : r.j.error || "Lỗi"); });
    history.replaceState(null, "", location.pathname);
  }
  // Mở đường dẫn đặt lại mật khẩu khi đang đăng nhập: thoát rồi hiện màn mật khẩu mới.
  if (location.hash.indexOf("#mk=") === 0) { api("POST", "ra", {}).then(function () { location.reload(); }); return; }
  function fail(r) {
    if (r.status === 401) { location.reload(); return; }
    toast(r.j.error || "Lỗi " + r.status);
  }
  function two(n) { return String(n).padStart(2, "0"); }
  function clock(ms) { var d = new Date(ms); return two(d.getHours()) + ":" + two(d.getMinutes()); }
  function dayClock(ms) {
    var d = new Date(ms);
    return d.toDateString() === new Date().toDateString() ? clock(ms) : clock(ms) + " ngày " + d.getDate() + "/" + (d.getMonth() + 1);
  }
  function ago(ms) {
    if (!ms) return "chưa thấy";
    var m = Math.round((Date.now() - ms) / 60000);
    if (m < 2) return "vừa xong";
    if (m < 60) return m + " phút trước";
    if (m < 1440) return Math.round(m / 60) + " giờ trước";
    return Math.round(m / 1440) + " ngày trước";
  }
  function button(label, fn, cls) {
    var b = h("button", { class: "b" + (cls ? " " + cls : ""), type: "button", onclick: async function () {
      b.disabled = true;
      try { await fn(); } finally { b.disabled = false; }
    } }, label);
    return b;
  }
  function sideList(items, on, pick) {
    return h("div", { class: "side" }, items.map(function (x) {
      return h("button", { class: "it" + (x.id === on ? " on" : ""), type: "button", onclick: function () { pick(x.id); } }, x.name, h("span", { class: x.bad ? "bad" : "" }, x.note || ""));
    }));
  }

  // ───── Máy chuông ─────
  var devices = [], devId = "", editing = null, undo = null;
  function note(d) {
    var s = d.status || {};
    if (d.seen && Date.now() - d.seen > 3600000) return { note: "Mất liên lạc", bad: true };
    if (s.battery >= 0 && s.battery < 20 && !s.charging) return { note: "Pin yếu", bad: true };
    return { note: s.next ? clock(s.next.at) : "" };
  }
  async function loadDevices() {
    var r = await api("GET", "dk/devices");
    if (!r.ok) return fail(r);
    devices = r.j.items || [];
    if (!devices.some(function (d) { return d.id === devId; })) devId = devices.length ? devices[0].id : "";
  }
  async function command(type, data, done) {
    var id = devId, o = { type: type };
    if (data) o.body = data;
    var r = await api("POST", "dk/devices/" + id + "/commands", o);
    if (!r.ok) return fail(r), null;
    toast("Đã gửi, đang chờ máy");
    for (var i = 0; i < 12; i++) {
      await new Promise(function (ok) { setTimeout(ok, 2000); });
      var s = await api("GET", "dk/devices/" + id + "/commands/" + r.j.id);
      if (!s.ok || s.j.state === "pending") continue;
      var res = s.j.result || {};
      if (s.j.state === "done") { toast(done || "Máy đã làm xong"); return { state: "done", result: res }; }
      var why = { held: "Máy đang bị giữ, chưa làm được", ringing: "Máy đang kêu chuông", conflict: "Máy vừa được sửa tại chỗ" };
      toast(s.j.state === "expired" ? "Máy không nhận kịp, lệnh đã hủy" : why[res.error] || res.text || "Máy chưa làm được");
      return { state: s.j.state, result: res };
    }
    toast("Máy chưa trả lời. Máy sẽ nhận khi có mạng.");
    return { state: "pending", result: {} };
  }
  async function control(type, data, done) {
    var r = await command(type, data, done);
    if (r && r.state === "done") {
      if (r.result.undo) undo = { dev: devId, id: r.result.undo, until: Date.now() + 60000 };
      await loadDevices(); draw();
    }
  }
  function deviceMain(d) {
    var s = d.status || {}, next = s.next;
    var tones = h("select", { "aria-label": "Tiếng chuông" }, [1, 3, 6, 9].map(function (n) { return h("option", { value: "raw:bell_" + n }, n + " tiếng"); }));
    var vol = h("input", { type: "range", min: 10, max: 100, step: 5, value: s.volume || 80, "aria-label": "Âm lượng" });
    var volText = h("span", { class: "lab" }, (s.volume || 80) + "%");
    vol.addEventListener("input", function () { volText.textContent = vol.value + "%"; });
    var hours = h("select", { "aria-label": "Tạm tắt bao lâu" }, [1, 2, 4, 12, 24].map(function (n) { return h("option", { value: n }, n + " giờ"); }));
    var paused = s.pauseUntil && s.pauseUntil > Date.now();
    return h("div", { class: "main" },
      h("div", { class: "lab" }, d.name || "Máy chưa đặt tên", ", liên lạc " + ago(d.seen) + (s.battery >= 0 ? ", pin " + s.battery + "%" : "")),
      next ? h("div", { class: "big" }, clock(next.at), h("em", null, next.name || "")) : h("h2", null, "Chưa có chuông kế tiếp"),
      next ? h("div", { class: "lab" }, "Chuông kế tiếp " + dayClock(next.at)) : null,
      s.ringing ? h("div", { class: "note" }, "Đang kêu: " + s.ringing) : null,
      paused ? h("div", { class: "note" }, "Đang tạm tắt đến " + dayClock(s.pauseUntil)) : null,
      h("div", { class: "btns" }, tones,
        button("Đánh chuông", function () { return control("ring", { uri: tones.value }, "Máy đang đánh chuông"); }, "p"),
        button("Dừng", function () { return control("stop", null, "Đã dừng"); })),
      h("div", { class: "btns" }, h("span", null, "Âm lượng"), vol, volText, button("Đặt", function () { return control("volume", { pct: Number(vol.value) }, "Đã đặt âm lượng"); })),
      h("div", { class: "btns" }, paused
        ? button("Bật lại chuông", function () { return control("resume", null, "Đã bật lại"); }, "p")
        : [hours, button("Tạm tắt", function () { return control("pause", { until: Date.now() + Number(hours.value) * 3600000 }, "Đã tạm tắt"); })],
        next ? button("Bỏ qua chuông kế", function () { return confirm("Bỏ qua chuông " + clock(next.at) + "?") ? control("skip", { at: next.at }, "Đã bỏ qua") : null; }) : null,
        next ? button("Muộn 10 phút", function () { return control("shift", { delta: 10, all: false, at: next.at }, "Đã lùi 10 phút"); }) : null),
      undo && undo.dev === d.id && undo.until > Date.now() ? h("div", { class: "note" }, button("Hoàn tác việc vừa làm", function () { var id = undo.id; undo = null; return control("undo", { id: id }, "Đã hoàn tác"); })) : null,
      (s.missed || []).map(function (m) {
        return h("div", { class: "note" }, "Chuông " + (m.name || "") + " lúc " + dayClock(m.at) + " không kêu ",
          button("Đánh bù", function () { return control("missed", { id: m.id, "do": "ring" }, "Máy đang đánh bù"); }, "p"), " ",
          button("Bỏ qua", function () { return control("missed", { id: m.id, "do": "skip" }, "Đã bỏ qua"); }));
      }),
      h("div", { class: "btns" },
        button("Sửa lịch", function () { return openSchedule(d); }, "p"),
        s.missingSounds ? button("Tải " + s.missingSounds + " bài còn thiếu", function () { return control("sounds_get", null, "Máy đang tải nhạc"); }) : null,
        button("Sao lưu máy", function () { return control("backup_now", null, "Máy đã sao lưu"); }),
        button("Cập nhật app" + (d.app ? " (đang " + d.app + ")" : ""), async function () {
          var r = await command("update", null, "Máy đã kiểm tra bản mới");
          if (r && r.result.latest) toast("Máy đang dùng bản mới nhất");
          else if (r && r.result.ready) toast("Máy đã tải bản " + r.result.version + ". Người ở máy chuông cần bấm cài.");
        }),
        button("Đổi tên", async function () {
          var name = prompt("Tên máy", d.name || "");
          if (!name || !name.trim()) return;
          var r = await api("PATCH", "dk/devices/" + d.id, { name: name.trim() });
          if (!r.ok) return fail(r);
          await loadDevices(); draw();
        })),
      (s.later || []).length ? [h("h2", null, "Sau đó"), s.later.map(function (x) { return h("div", { class: "row" }, h("b", null, clock(x.at)), x.name || ""); })] : null);
  }

  // ───── Sửa lịch của một máy ─────
  async function unpack(s) {
    var bytes = Uint8Array.from(atob(s), function (c) { return c.charCodeAt(0); });
    var out = new Response(new Blob([bytes]).stream().pipeThrough(new DecompressionStream("gzip")));
    return JSON.parse(await out.text());
  }
  async function pack(o) {
    var out = new Response(new Blob([JSON.stringify(o)]).stream().pipeThrough(new CompressionStream("gzip")));
    var bytes = new Uint8Array(await out.arrayBuffer()), s = "";
    for (var i = 0; i < bytes.length; i += 8192) s += String.fromCharCode.apply(null, bytes.subarray(i, i + 8192));
    return btoa(s);
  }
  function today() { var d = new Date(); return Math.round(Date.UTC(d.getFullYear(), d.getMonth(), d.getDate()) / 86400000); }
  /** Các chương trình nên cho sửa: mẫu đang thấy trên máy, bản đang chạy của khóa, chuông riêng hôm nay. */
  function programs(data) {
    var prefs = data.prefs || {}, t = today(), out = [];
    (data.program || []).forEach(function (p) {
      if (p.runOf === null || p.runOf === undefined) {
        if (p.forDay === null || p.forDay === undefined) out.push({ p: p, name: p.name + (p.id === prefs.defaultProgramId ? " (mặc định)" : ""), rank: p.id === prefs.defaultProgramId ? 1 : 3 });
        else if (p.forDay === t) out.push({ p: p, name: "Riêng hôm nay: " + p.name, rank: 0 });
        return;
      }
      (data.course_run || []).forEach(function (r) {
        if (r.copyId !== p.id) return;
        var start = r.startDay - (p.isCourse ? p.startIndex || 0 : 0), end = start + (r.dayCount || p.dayCount) - 1;
        if (t <= end) out.push({ p: p, name: (t >= start ? "Đang chạy: " : "Sắp chạy: ") + r.name, rank: t >= start ? 0 : 2 });
      });
    });
    return out.sort(function (a, b) { return a.rank - b.rank; });
  }
  function dayName(p, i) {
    var label = String(p.dayLabels || "").split("\n")[i] || "";
    var n = "Ngày " + (p.isCourse ? i - (p.startIndex || 0) : i + 1);
    if (p.numbered === 0 || p.numbered === false) return label || n;
    return label ? n + " · " + label : n;
  }
  function bellsOf(data, pid, day) {
    return data.bell.filter(function (b) { return b.programId === pid && b.day === day; }).sort(function (a, b) { return a.hour - b.hour || a.minute - b.minute; });
  }
  function key(b) { return JSON.stringify([b.hour, b.minute, b.name, b.ringtoneId, !!b.enabled, b.parts || null]); }
  function sameDays(data, p, day) {
    var sig = function (i) { return bellsOf(data, p.id, i).map(key).join("|"); }, mine = sig(day), out = [];
    for (var i = 0; i < p.dayCount; i++) if (i !== day && sig(i) === mine) out.push(i);
    return out;
  }
  function toneName(r) {
    var m = /^raw:bell_(\d)$/.exec(r.uri || "");
    return m && r.builtIn ? m[1] + " tiếng chuông" : r.name;
  }
  async function openSchedule(d) {
    var r = await api("GET", "dk/devices/" + d.id + "/snapshot");
    if (!r.ok) return fail(r);
    var data;
    try { data = await unpack(r.j.data); } catch (e) { return toast("Trình duyệt này không đọc được lịch, hãy cập nhật trình duyệt"); }
    var list = programs(data);
    if (!list.length) return toast("Máy này chưa có mẫu khóa nào");
    editing = { data: data, rev: r.j.rev, at: r.j.at, pid: list[0].p.id, day: 0, all: true, dirty: false };
    var run = list[0];
    (data.course_run || []).forEach(function (c) {
      if (c.copyId === run.p.id) editing.day = Math.max(0, Math.min(run.p.dayCount - 1, today() - c.startDay + (run.p.startIndex || 0)));
    });
    draw();
  }
  /** Sửa một chuông ở ngày đang xem, và ở chuông giống hệt của các ngày đang giống ngày này nếu chọn. */
  function change(bell, fn) {
    var e = editing, p = e.data.program.find(function (x) { return x.id === e.pid; });
    var targets = [bell];
    if (e.all) sameDays(e.data, p, e.day).forEach(function (i) {
      var k = bellsOf(e.data, p.id, e.day).indexOf(bell);
      targets.push(bellsOf(e.data, p.id, i)[k]);
    });
    targets.forEach(fn);
    e.dirty = true;
    draw();
  }
  function addBell(p, hour, minute, name) {
    var e = editing;
    var days = [e.day].concat(e.all ? sameDays(e.data, p, e.day) : []);
    var id = e.data.bell.reduce(function (m, b) { return Math.max(m, b.id); }, 0);
    var tone = e.data.ringtone.find(function (x) { return x.uri === "raw:bell_3"; }) || e.data.ringtone[0];
    days.forEach(function (day) {
      e.data.bell.push({ id: ++id, hour: hour, minute: minute, name: name, ringtoneId: tone.id, enabled: 1, programId: p.id, day: day, parts: null, originId: null });
    });
    e.dirty = true;
    draw();
  }
  function taken(pid, day, hour, minute, except) {
    return bellsOf(editing.data, pid, day).some(function (b) { return b !== except && b.hour === hour && b.minute === minute; });
  }
  function scheduleMain(d) {
    var e = editing, list = programs(e.data);
    var p = e.data.program.find(function (x) { return x.id === e.pid; });
    if (e.day >= p.dayCount) e.day = 0;
    var pickP = h("select", { "aria-label": "Mẫu khóa", onchange: function () { e.pid = Number(pickP.value); e.day = 0; draw(); } },
      list.map(function (x) { return h("option", { value: x.p.id }, x.name); }));
    pickP.value = String(e.pid);
    var pickD = h("select", { "aria-label": "Ngày", onchange: function () { e.day = Number(pickD.value); draw(); } },
      Array.from({ length: p.dayCount }, function (_, i) { return h("option", { value: i }, dayName(p, i)); }));
    pickD.value = String(e.day);
    var same = sameDays(e.data, p, e.day);
    var rows = bellsOf(e.data, p.id, e.day).map(function (b) {
      var time = h("input", { type: "time", value: two(b.hour) + ":" + two(b.minute), "aria-label": "Giờ", onchange: function () {
        var v = time.value.split(":").map(Number);
        if (v.length !== 2) return draw();
        if (taken(p.id, e.day, v[0], v[1], b)) { toast("Đã có chuông giờ này"); return draw(); }
        change(b, function (x) { x.hour = v[0]; x.minute = v[1]; });
      } });
      var name = h("input", { value: b.name, "aria-label": "Tên chuông", maxlength: 60, onchange: function () { var v = name.value.trim(); change(b, function (x) { x.name = v; }); } });
      var tone = b.parts ? h("span", { class: "lab" }, "Bài ghép, đổi trên app") : h("select", { "aria-label": "Nhạc chuông", onchange: function () {
        var v = Number(tone.value); change(b, function (x) { x.ringtoneId = v; });
      } }, e.data.ringtone.map(function (x) { return h("option", { value: x.id }, toneName(x)); }));
      if (!b.parts) tone.value = String(b.ringtoneId);
      var on = h("input", { type: "checkbox", checked: !!b.enabled, onchange: function () { var v = on.checked ? 1 : 0; change(b, function (x) { x.enabled = v; }); } });
      return h("div", { class: "row sch" }, time, name, tone, h("div", { class: "r" }, h("label", null, on, "Bật"), button("Xóa", function () {
        if (!confirm("Xóa chuông " + two(b.hour) + ":" + two(b.minute) + "?")) return;
        var gone = [];
        change(b, function (x) { gone.push(x); });
        e.data.bell = e.data.bell.filter(function (x) { return gone.indexOf(x) < 0; });
        draw();
      }, "d")));
    });
    var newTime = h("input", { type: "time", "aria-label": "Giờ chuông mới" });
    var newName = h("input", { placeholder: "Tên chuông mới", maxlength: 60 });
    var all = h("input", { type: "checkbox", checked: e.all, onchange: function () { e.all = all.checked; } });
    return h("div", { class: "main" },
      h("div", { class: "lab" }, "Lịch của " + (d.name || "máy") + ", máy gửi " + ago(e.at)),
      h("div", { class: "btns" }, pickP, pickD),
      same.length ? h("label", { class: "note" }, all, "Sửa luôn " + same.length + " ngày đang giống ngày này (" + same.map(function (i) { return dayName(p, i); }).join(", ") + ")") : null,
      rows.length ? rows : h("div", { class: "row" }, "Ngày này chưa có chuông nào."),
      h("div", { class: "row sch" }, newTime, newName, button("Thêm chuông", function () {
        var v = newTime.value.split(":").map(Number);
        if (v.length !== 2) return toast("Chọn giờ trước");
        if (taken(p.id, e.day, v[0], v[1])) return toast("Đã có chuông giờ này");
        addBell(p, v[0], v[1], newName.value.trim() || "Chuông");
      })),
      h("div", { class: "btns" },
        button("Gửi tới máy", async function () {
          if (!e.dirty) return toast("Chưa có thay đổi");
          var r = await api("POST", "dk/devices/" + d.id + "/commands", { type: "apply", body: { data: await pack(e.data) }, baseRev: e.rev });
          if (!r.ok) return fail(r);
          toast("Đã gửi, đang chờ máy");
          for (var i = 0; i < 15; i++) {
            await new Promise(function (ok) { setTimeout(ok, 2000); });
            var s = await api("GET", "dk/devices/" + d.id + "/commands/" + r.j.id);
            if (!s.ok || s.j.state === "pending") continue;
            var res = s.j.result || {};
            if (s.j.state === "done") { editing = null; await loadDevices(); draw(); return toast("Máy đã nhận lịch mới"); }
            if (res.conflict) { await openSchedule(d); return toast("Máy vừa được sửa tại chỗ. Đã tải lịch mới, hãy sửa lại."); }
            return toast(res.update ? "Máy cần cập nhật app" : "Máy chưa nhận được lịch");
          }
          editing = null; draw(); toast("Máy chưa trả lời. Máy sẽ nhận lịch khi có mạng.");
        }, "p"),
        button("Đóng", function () { if (!e.dirty || confirm("Bỏ các thay đổi chưa gửi?")) { editing = null; draw(); } })));
  }
  function bellsTab() {
    var d = devices.find(function (x) { return x.id === devId; });
    if (!d) return h("div", { class: "main" }, "Chưa có máy chuông nào bật điều khiển từ xa.");
    return h("div", { class: "wrap" },
      sideList(devices.map(function (x) { var n = note(x); return { id: x.id, name: x.name || "Chưa đặt tên", note: n.note, bad: n.bad }; }), devId, function (id) {
        if (editing && editing.dirty && !confirm("Bỏ các thay đổi chưa gửi?")) return;
        editing = null; devId = id; draw();
      }),
      editing ? scheduleMain(d) : deviceMain(d));
  }

  // ───── Cho phép ─────
  var machines = null, courses = [];
  async function loadMachines() {
    var items = [], gone = [], from = 0;
    while (from !== null) {
      var r = await api("GET", "khoa/may?from=" + from);
      if (!r.ok) return fail(r);
      items = items.concat(r.j.items); gone = gone.concat(r.j.gone); from = r.j.next;
    }
    machines = { items: items, gone: gone };
  }
  async function loadCourses() {
    var r = await api("GET", "khoa/khoa");
    if (!r.ok) return fail(r);
    courses = r.j.items;
  }
  async function machineCall(method, path, data) {
    var r = await api(method, "khoa/" + path, data);
    if (!r.ok) return fail(r);
    toast("Đã lưu");
    await loadMachines(); draw();
  }
  function allowTab() {
    return h("div", { class: "main" },
      h("h2", null, "Máy được dùng phần giữ kín"),
      courses.length ? null : h("div", { class: "note" }, "Chưa có khóa nào. Tạo ở mục Âm thanh."),
      machines.items.map(function (a) {
        var title = a.name || a.model || "Máy chưa đặt tên";
        return h("div", { class: "row" },
          h("div", null, h("b", null, title), h("div", { class: "lab" }, [a.code, a.kind === "bell" ? "Máy chuông" : "Bell Remote", ago(a.seen)].filter(Boolean).join(" · "))),
          h("div", { class: "r" },
            a.id ? courses.map(function (k) {
              var box = h("input", { type: "checkbox", checked: a.khoa.indexOf(k.id) >= 0, onchange: function () {
                var want = a.khoa.filter(function (x) { return x !== k.id; });
                if (box.checked) want.push(k.id);
                return machineCall("PUT", "app/" + a.id + "/quyen", { khoa: want });
              } });
              return h("label", null, box, k.name);
            }) : h("span", { class: "lab" }, "Cần cập nhật app để cấp quyền"),
            button("Đổi tên", function () {
              var name = prompt("Tên máy", a.name || "");
              return name && name.trim() ? machineCall("PATCH", "may/" + a.key, { name: name.trim() }) : null;
            }),
            button("Xóa", function () { return confirm("Xóa " + title + " khỏi danh sách? Lấy lại được trong 30 ngày.") ? machineCall("DELETE", "may/" + a.key) : null; }, "d")));
      }),
      machines.gone.length ? [h("h2", null, "Máy đã xóa"), machines.gone.map(function (a) {
        return h("div", { class: "row" }, h("b", null, a.name || a.model || "Máy chưa đặt tên"), h("span", { class: "lab" }, a.code),
          h("div", { class: "r" }, button("Lấy lại", function () { return machineCall("POST", "may/" + a.key + "/lai"); })));
      })] : null);
  }

  // ───── Âm thanh ─────
  var library = { groups: [] }, group = "";
  function fileName(name) {
    var dot = name.lastIndexOf("."), ext = name.slice(dot + 1).toLowerCase();
    var base = name.slice(0, dot).replace(/đ/g, "d").replace(/Đ/g, "D").normalize("NFD").replace(/[\u0300-\u036f]/g, "").replace(/[^A-Za-z0-9 _()-]+/g, " ").replace(/\s+/g, " ").trim().slice(0, 100);
    if (!/^[A-Za-z0-9]/.test(base)) base = "Bai " + base;
    return base.trim() + "." + ext;
  }
  function duration(file) {
    return new Promise(function (ok) {
      var a = new Audio(), u = URL.createObjectURL(file);
      var end = function (ms) { URL.revokeObjectURL(u); ok(ms); };
      a.onloadedmetadata = function () { end(isFinite(a.duration) ? Math.round(a.duration * 1000) : 0); };
      a.onerror = function () { end(0); };
      a.src = u;
    });
  }
  function uploader(path, types, after) {
    var input = h("input", { type: "file", accept: types, multiple: true, "aria-label": "Chọn file" });
    var go = button("Tải lên", async function () {
      var files = Array.from(input.files);
      if (!files.length) return toast("Chọn file trước");
      for (var i = 0; i < files.length; i++) {
        var f = files[i];
        if (f.size > 95 * 1024 * 1024) { toast(f.name + " quá 95 MB"); continue; }
        toast("Đang tải " + (i + 1) + "/" + files.length + ": " + f.name);
        var title = f.name.replace(/\.[^.]+$/, "");
        var r = await api("PUT", path + "/" + encodeURIComponent(fileName(f.name)) + "?title=" + encodeURIComponent(title) + "&ms=" + await duration(f), undefined, f);
        if (!r.ok) { toast(f.name + ": " + (r.j.error || "Lỗi " + r.status)); return; }
      }
      toast("Đã tải xong");
      await after(); draw();
    }, "p");
    return h("div", { class: "btns" }, input, go);
  }
  async function loadLibrary() {
    var r = await api("GET", "kho");
    if (!r.ok) return fail(r);
    library = r.j;
  }
  function length(ms) { var s = Math.round(ms / 1000); return s ? Math.floor(s / 60) + ":" + two(s % 60) : ""; }
  function soundTab() {
    var groups = library.groups || [];
    var items = groups.map(function (g) { return { id: g.id, name: g.name || g.id, note: String((g.items || []).length) }; })
      .concat([{ id: "kin", name: "Giữ kín", note: String(courses.length) + " khóa" }]);
    if (!items.some(function (x) { return x.id === group; })) group = items[0].id;
    var main;
    if (group === "kin") {
      var name = h("input", { placeholder: "Tên khóa mới", maxlength: 60 });
      var days = h("input", { type: "number", min: 1, max: 60, value: 1, "aria-label": "Số ngày" });
      main = h("div", { class: "main" },
        courses.map(function (k) {
          return [h("h2", null, k.name + " (" + k.days + " ngày)"),
            k.bai.map(function (b) {
              return h("div", { class: "row" }, h("span", null, b.title), h("span", { class: "lab" }, length(b.ms)), h("div", { class: "r" }, button("Đổi tên", async function () {
                var t = prompt("Tên bài", b.title);
                if (!t || !t.trim()) return;
                var r = await api("PATCH", "khoa/bai/" + b.id, { title: t.trim() });
                if (!r.ok) return fail(r);
                await loadCourses(); draw();
              })));
            }),
            uploader("khoa/khoa/" + k.id + "/bai", ".mp3,.m4a,.aac,.ogg,.opus,.wav,.flac", loadCourses)];
        }),
        h("h2", null, "Tạo khóa mới"),
        h("div", { class: "btns" }, name, h("label", null, "Số ngày", days), button("Tạo", async function () {
          if (!name.value.trim()) return toast("Đặt tên trước");
          var r = await api("POST", "khoa/khoa", { name: name.value.trim(), days: Number(days.value) || 1 });
          if (!r.ok) return fail(r);
          await loadCourses(); draw();
        })),
        h("div", { class: "note" }, "Lịch của khóa đặt trên Bell Remote của máy chủ. Máy được dùng thì chọn ở mục Cho phép."));
    } else {
      var g = groups.find(function (x) { return x.id === group; });
      main = h("div", { class: "main" },
        h("h2", null, g.name || g.id),
        uploader("kho/" + g.id, ".mp3,.m4a", loadLibrary),
        h("div", { class: "lab" }, "File mp3 hoặc m4a. Máy đang dùng app tự thấy bài mới."),
        (g.items || []).map(function (i) { return h("div", { class: "row" }, h("span", null, i.title), h("span", { class: "lab" }, i.duration || "")); }));
    }
    return h("div", { class: "wrap" }, sideList(items, group, function (id) { group = id; draw(); }), main);
  }

  // ───── Cài đặt ─────
  var me = { email: "" };
  function settingsTab() {
    var cu = h("input", { type: "password", placeholder: "Mật khẩu đang dùng", autocomplete: "current-password" });
    var m1 = h("input", { type: "password", placeholder: "Mật khẩu mới, ít nhất 10 ký tự", autocomplete: "new-password" });
    var m2 = h("input", { type: "password", placeholder: "Nhập lại mật khẩu mới", autocomplete: "new-password" });
    var mk = h("input", { type: "password", placeholder: "Mật khẩu đang dùng", autocomplete: "off" });
    var email = h("input", { type: "email", placeholder: "Email mới" });
    return h("div", { class: "main" },
      h("h2", null, "Đổi mật khẩu"),
      h("div", { class: "note" }, "Đây cũng là mật khẩu kích hoạt máy chủ trên Bell Remote."),
      h("div", { class: "btns" }, cu, m1, m2, button("Đổi", async function () {
        if (m1.value !== m2.value) return toast("Hai ô mật khẩu mới chưa giống nhau");
        var r = await api("POST", "doimk", { cu: cu.value, moi: m1.value });
        if (!r.ok) return fail(r);
        cu.value = m1.value = m2.value = ""; toast("Đã đổi mật khẩu");
      }, "p")),
      h("h2", null, "Email khôi phục"),
      h("div", { class: "lab" }, me.email ? "Đang dùng: " + me.email : "Chưa đặt. Chưa đặt thì chưa dùng được Quên mật khẩu."),
      h("div", { class: "btns" }, email, mk, button("Gửi thư xác nhận", async function () {
        var r = await api("POST", "email", { email: email.value.trim(), mk: mk.value });
        if (!r.ok) return fail(r);
        toast(r.j.sent ? "Đã gửi thư tới email mới. Bấm đường dẫn trong thư để xác nhận."
          : r.j.verify ? "Cloudflare vừa gửi thư xác nhận tới email đó. Bấm xác nhận rồi quay lại bấm Gửi lần nữa."
          : "Chưa gửi được. Email này cần được thêm và xác nhận trong Cloudflare trước.");
      }, "p")),
      h("h2", null, "Phiên đăng nhập"),
      h("div", { class: "btns" }, button("Đăng xuất", async function () { await api("POST", "ra", {}); location.reload(); })));
  }

  var TABS = [["may", "Máy chuông"], ["phep", "Cho phép"], ["am", "Âm thanh"], ["cai", "Cài đặt"]];
  function draw() {
    var y = window.scrollY;
    root.textContent = "";
    root.appendChild(h("div", { class: "top" }, h("b", null, "Quản trị chuông"), TABS.map(function (t) {
      return h("button", { class: "tab" + (tab === t[0] ? " on" : ""), type: "button", onclick: function () { open(t[0]); } }, t[1]);
    })));
    root.appendChild(body);
    body.textContent = "";
    body.appendChild(tab === "may" ? bellsTab() : tab === "phep" ? (machines ? allowTab() : h("div", { class: "main" }, "Đang tải")) : tab === "am" ? soundTab() : settingsTab());
    window.scrollTo(0, y);
  }
  async function open(t) {
    tab = t;
    if (t === "may") await loadDevices();
    if (t === "phep") await Promise.all([loadMachines(), loadCourses()]);
    if (t === "am") await Promise.all([loadLibrary(), loadCourses()]);
    if (t === "cai") { var r = await api("GET", "toi"); if (!r.ok) return fail(r); me = r.j; }
    draw();
    window.scrollTo(0, 0);
  }
  open("may");
  // Không chạm vào trang quá lâu thì tự đăng xuất; màn điều khiển tự làm mới không tính là đang dùng.
  var used = Date.now();
  ["pointerdown", "keydown"].forEach(function (n) { document.addEventListener(n, function () { used = Date.now(); }); });
  setInterval(async function () {
    if (Date.now() - used > 30 * 60000) { await api("POST", "ra", {}); location.reload(); return; }
    var a = document.activeElement;
    if (tab !== "may" || editing || document.hidden || (a && (a.tagName === "INPUT" || a.tagName === "SELECT"))) return;
    await loadDevices(); if (tab === "may" && !editing) draw();
  }, 60000);
}

export const loginJs = () => "(" + loginPage.toString() + ")((" + kit.toString() + ")());";
export const appJs = () => "(" + adminPage.toString() + ")((" + kit.toString() + ")());";
