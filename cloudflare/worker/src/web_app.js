/**
 * Mã chạy trong trình duyệt của web quản trị (Mẫu 114, Đợt 2).
 * Viết thành hàm thật rồi gửi đi bằng toString() để còn kiểm cú pháp được.
 * Không dùng dấu huyền hay mẫu chuỗi (Worker triển khai bằng String.raw). Mọi chữ từ máy chủ đưa vào bằng textContent.
 */
export const CSS = [
  "*{margin:0;padding:0;box-sizing:border-box}",
  "body{font-family:system-ui,-apple-system,'Segoe UI',Roboto,sans-serif;background:#F4F1EA;color:#1C2541;font-size:15px;line-height:1.45}",
  "button,input,select{font:inherit;color:inherit}",
  ".top{display:flex;flex-wrap:wrap;gap:6px;align-items:center;padding:12px 20px;border-bottom:1px solid #E7E2D7;position:sticky;top:0;background:#fff;z-index:5}",
  ".top b{margin-right:14px;color:#1E2B58;font-size:16px;letter-spacing:-.01em}",
  ".nav{display:flex;gap:4px;flex:1;min-width:0;overflow-x:auto}",
  ".tab{border:0;background:none;padding:8px 14px;border-radius:99px;color:#5F6474;cursor:pointer;font-weight:500;white-space:nowrap;font-size:14px}",
  ".tab:hover{background:#F4F1EA}",
  ".tab.on{background:#1E2B58;color:#fff;font-weight:600}",
  ".gear{border:1px solid #E2DDD2;background:#fff;padding:7px 13px;border-radius:99px;color:#5F6474;cursor:pointer;font-size:13.5px;font-weight:500}",
  ".gear.on{background:#1E2B58;color:#fff;border-color:#1E2B58}",
  ".shell{max-width:1120px;margin:18px auto;background:#fff;border:1px solid #E2DDD2;border-radius:16px;overflow:hidden;box-shadow:0 2px 14px rgba(30,43,88,.05)}",
  ".wrap{display:flex;align-items:stretch;min-height:calc(100vh - 96px)}",
  ".side{width:268px;flex:none;background:#FAF7F0;padding:14px 12px;border-right:1px solid #E7E2D7;display:flex;flex-direction:column;gap:4px}",
  ".main{flex:1;min-width:0;padding:26px 32px}",
  ".it{display:flex;width:100%;justify-content:space-between;gap:8px;align-items:center;text-align:left;padding:11px 12px;border:1px solid transparent;border-radius:11px;background:none;cursor:pointer;font-weight:600;font-size:14px;color:#1C2541}",
  ".it:hover{background:#F1ECE0}",
  ".it.on{background:#fff;border-color:#DCCB9F;box-shadow:0 1px 3px rgba(30,43,88,.06)}",
  ".it span{font-weight:500;color:#5F6474;font-size:12.5px;text-align:right;font-variant-numeric:tabular-nums}",
  ".it.add{color:#84590F;font-weight:600;margin-top:4px}",
  ".sep{height:1px;background:#E7E2D7;margin:8px 4px}",
  ".bad{color:#A5231B!important;font-weight:600}",
  ".lab{color:#5F6474;font-size:13.5px}",
  ".meta{display:flex;flex-wrap:wrap;gap:6px;margin-bottom:10px;align-items:center}",
  ".pill{display:inline-flex;align-items:center;gap:4px;padding:4px 10px;border-radius:99px;font-size:12.5px;font-weight:600;background:#F1ECE0;color:#5F6474;border:0}",
  ".pill.ok{background:#E8F3EC;color:#1F6E3D}.pill.gold{background:#F6ECD6;color:#84590F}.pill.bad{background:#FBE8E7;color:#A5231B}",
  ".pill.click{cursor:pointer}",
  ".hero{display:flex;align-items:baseline;flex-wrap:wrap;gap:12px;margin:6px 0 4px}",
  ".big{font-size:56px;font-weight:700;color:#1E2B58;line-height:1.05;font-variant-numeric:tabular-nums;letter-spacing:-.02em}",
  ".big em{font-style:normal;font-size:21px;font-weight:600;margin-left:12px;color:#1C2541;letter-spacing:0}",
  ".btns{display:flex;flex-wrap:wrap;gap:8px;margin:16px 0;align-items:center}",
  ".b{border:1px solid transparent;padding:10px 16px;border-radius:11px;background:#F1ECE0;font-weight:600;font-size:14px;cursor:pointer;min-height:42px}",
  ".b:hover{filter:brightness(.97)}",
  ".b.p{background:#1E2B58;color:#fff}.b.g{background:#fff;border-color:#D6CFBF}.b.d{background:#FBE8E7;color:#A5231B}.b.sm{padding:6px 12px;min-height:34px;font-size:13px}.b:disabled{opacity:.5;cursor:default}",
  ".drawer{background:#FAF7F0;border:1px solid #E7E2D7;border-radius:13px;padding:14px 16px;margin:10px 0 16px}",
  ".drawer .btns{margin:8px 0 0}",
  ".sec{font-size:12.5px;font-weight:700;text-transform:uppercase;letter-spacing:.04em;color:#5F6474;margin:22px 0 8px}",
  ".row{display:flex;flex-wrap:wrap;gap:12px;align-items:center;padding:13px 0;border-top:1px solid #ECE7DC}",
  ".row .tm{width:56px;font-weight:700;font-size:16px;color:#1E2B58;font-variant-numeric:tabular-nums}",
  ".row .r{margin-left:auto;display:flex;flex-wrap:wrap;gap:8px;align-items:center}",
  ".editbox{width:100%;background:#FAF7F0;border:1px solid #E2DDD2;border-radius:12px;padding:12px;margin-top:6px;display:flex;flex-wrap:wrap;gap:8px;align-items:center}",
  ".act{border:0;background:none;color:#84590F;font-weight:600;font-size:13.5px;cursor:pointer;padding:6px 8px;border-radius:8px}",
  ".act:hover{background:#F6ECD6}",
  "input,select{border:1px solid #D6CFBF;border-radius:10px;padding:9px 12px;background:#fff;max-width:100%;font-size:14px}",
  "input[type=checkbox]{width:18px;height:18px;accent-color:#1E2B58}",
  "input[type=range]{padding:0;accent-color:#1E2B58}",
  "label{display:inline-flex;gap:6px;align-items:center;font-size:14px}",
  "h2{font-size:17px;color:#1E2B58;margin:20px 0 8px}h2:first-child{margin-top:0}",
  ".note{background:#F6ECD6;color:#7A510D;border:1px solid #EAD9B3;border-radius:12px;padding:12px 15px;margin:10px 0;font-size:14px;display:flex;flex-wrap:wrap;gap:8px;align-items:center}",
  ".drop{border:2px dashed #DCCB9F;border-radius:14px;background:#FAF7F0;padding:24px 16px;text-align:center;margin:12px 0 18px;cursor:pointer;transition:background .15s,border-color .15s}",
  ".drop.over{background:#F6ECD6;border-color:#84590F}",
  ".seg{display:inline-flex;background:#F1ECE0;border-radius:99px;padding:3px;font-size:12.5px}",
  ".seg button{border:0;background:none;padding:5px 11px;border-radius:99px;color:#5F6474;font-weight:500;cursor:pointer}",
  ".seg button.on{background:#1E2B58;color:#fff;font-weight:600}",
  ".card{border:1px solid #E7E2D7;border-radius:14px;padding:16px 18px;margin-bottom:14px;background:#fff}",
  ".login{max-width:360px;margin:12vh auto;padding:28px 24px;background:#fff;border:1px solid #E2DDD2;border-radius:16px;box-shadow:0 4px 20px rgba(30,43,88,.06);display:flex;flex-direction:column;gap:12px}",
  ".link{border:0;background:none;color:#84590F;cursor:pointer;padding:6px;font-weight:500}",
  "#toast{position:fixed;left:50%;bottom:18px;transform:translateX(-50%);background:#1E2B58;color:#fff;border-radius:12px;padding:12px 18px;max-width:92vw;z-index:9;box-shadow:0 4px 16px rgba(0,0,0,.2)}",
  ".mob-pick{display:none;width:100%;margin-bottom:12px}",
  "@media(max-width:760px){.shell{margin:0;border:0;border-radius:0;box-shadow:none}.wrap{display:block;min-height:0}.side{display:none}.mob-pick{display:block}.main{padding:16px}.top{padding:10px 12px;gap:6px}.top b{font-size:15px}.nav{order:3;width:100%;padding-top:4px}.gear{margin-left:auto}.big{font-size:44px}.big em{font-size:18px;margin-left:8px}}",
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
  var tab = "may", body = h("div", { class: "shell" });
  if (location.hash.indexOf("#email=") === 0) {
    api("POST", "xacnhan", { token: location.hash.slice(7) }).then(function (r) { toast(r.ok ? "Đã xác nhận email" : r.j.error || "Lỗi"); });
    history.replaceState(null, "", location.pathname);
  }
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
  function fmtSize(b) { return !b ? "" : b >= 1048576 ? Math.round(b / 1048576) + " MB" : Math.round(b / 1024) + " KB"; }
  function button(label, fn, cls) {
    var b = h("button", { class: "b" + (cls ? " " + cls : ""), type: "button", onclick: async function () {
      b.disabled = true;
      try { await fn(); } finally { b.disabled = false; }
    } }, label);
    return b;
  }
  function sideList(items, on, pick, extra) {
    return h("div", { class: "side" }, items.map(function (x) {
      return h("button", { class: "it" + (x.id === on ? " on" : ""), type: "button", onclick: function () { pick(x.id); } },
        x.name, h("span", { class: x.bad ? "bad" : "" }, x.note || ""));
    }), extra || null);
  }
  function mobilePicker(items, on, pick, label) {
    var sel = h("select", { class: "mob-pick", "aria-label": label, onchange: function () { pick(sel.value); } },
      items.map(function (x) { return h("option", { value: x.id }, x.name + (x.note ? " (" + x.note + ")" : "")); }));
    sel.value = on;
    return sel;
  }

  // ───── 1. Máy chuông ─────
  var devices = [], devId = "", editing = null, undo = null, panel = "";
  function note(d) {
    var s = d.status || {};
    if (d.seen && Date.now() - d.seen > 3600000) return { note: "Mất mạng", bad: true };
    if (s.battery >= 0 && s.battery < 20 && !s.charging) return { note: "Pin " + s.battery + "%", bad: true };
    return { note: s.next ? clock(s.next.at) : "" };
  }
  async function loadDevices() {
    var r = await api("GET", "dk/devices");
    if (!r.ok) return fail(r);
    devices = (r.j.items || []).sort(function (a, b) { return (b.sao ? 1 : 0) - (a.sao ? 1 : 0); });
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
      panel = "";
      await loadDevices(); draw();
    }
  }
  function deviceDrawer(d, s, next, paused) {
    if (panel === "ring") {
      return h("div", { class: "drawer" },
        h("div", { class: "lab" }, "Chọn số tiếng chuông để đánh ngay:"),
        h("div", { class: "btns" }, [1, 3, 6, 9].map(function (n) {
          return button(n + " tiếng", function () { return control("ring", { uri: "raw:bell_" + n }, "Máy đang đánh " + n + " tiếng"); }, n === 3 ? "p" : "g");
        })));
    }
    if (panel === "vol") {
      var vol = h("input", { type: "range", min: 10, max: 100, step: 5, value: s.volume || 80, "aria-label": "Âm lượng" });
      var volText = h("b", null, (s.volume || 80) + "%");
      vol.addEventListener("input", function () { volText.textContent = vol.value + "%"; });
      return h("div", { class: "drawer" },
        h("div", { class: "lab" }, "Âm lượng chuông trên máy:"),
        h("div", { class: "btns" }, vol, volText, button("Đặt âm lượng", function () { return control("volume", { pct: Number(vol.value) }, "Đã đặt âm lượng " + vol.value + "%"); }, "p")));
    }
    if (panel === "more") {
      var hours = h("select", { "aria-label": "Tạm tắt bao lâu" }, [1, 2, 4, 12, 24].map(function (n) { return h("option", { value: n }, "Tạm tắt " + n + " giờ"); }));
      return h("div", { class: "drawer" },
        h("div", { class: "lab" }, "Thao tác thêm cho " + (d.name || "máy chuông") + ":"),
        h("div", { class: "btns" },
          paused ? button("Bật lại chuông", function () { return control("resume", null, "Đã bật lại"); }, "p")
            : [hours, button("Tạm tắt", function () { return control("pause", { until: Date.now() + Number(hours.value) * 3600000 }, "Đã tạm tắt"); }, "g")],
          next ? button("Bỏ qua chuông kế", function () { return confirm("Bỏ qua chuông " + clock(next.at) + "?") ? control("skip", { at: next.at }, "Đã bỏ qua") : null; }, "g") : null,
          next ? button("Muộn 10 phút", function () { return control("shift", { delta: 10, all: false, at: next.at }, "Đã lùi 10 phút"); }, "g") : null),
        h("div", { class: "btns" },
          s.missingSounds ? button("Tải " + s.missingSounds + " bài còn thiếu", function () { return control("sounds_get", null, "Máy đang tải nhạc"); }, "g") : null,
          button("Đặt mã PIN", function () {
            var pin = prompt("Nhập mã PIN mới (4 đến 8 chữ số, để trống để hủy):");
            if (!pin || !/^\d{4,8}$/.test(pin.trim())) return pin ? toast("Mã PIN cần 4 đến 8 chữ số") : null;
            return control("pin_set", { pin: pin.trim() }, "Đã đặt mã PIN");
          }, "g"),
          button("Bỏ mã PIN", function () { return confirm("Bỏ mã PIN trên máy này?") ? control("pin_clear", null, "Đã bỏ mã PIN") : null; }, "g"),
          button("Sao lưu máy", function () { return control("backup_now", null, "Máy đã sao lưu"); }, "g"),
          button("Cập nhật app" + (d.app ? " (" + d.app + ")" : ""), async function () {
            var r = await command("update", null, "Máy đã kiểm tra bản mới");
            if (r && r.result.latest) toast("Máy đang dùng bản mới nhất");
            else if (r && r.result.ready) toast("Máy đã tải bản " + r.result.version + ". Người ở máy chuông cần bấm cài.");
          }, "g"),
          button("Đổi tên", async function () {
            var name = prompt("Tên máy", d.name || "");
            if (!name || !name.trim()) return;
            var r = await api("PATCH", "dk/devices/" + d.id, { name: name.trim() });
            if (!r.ok) return fail(r);
            await loadDevices(); draw();
          }, "g"),
          button("Xóa máy", async function () {
            if (!confirm("Xóa " + (d.name || "máy này") + " khỏi danh sách? Lấy lại được trong 30 ngày.")) return;
            var r = await api("DELETE", "dk/devices/" + d.id);
            if (!r.ok) return fail(r);
            toast("Đã xóa máy"); panel = ""; await loadDevices(); draw();
          }, "d")));
    }
    return null;
  }
  function deviceMain(d, sideItems) {
    var s = d.status || {}, next = s.next, offline = d.seen && Date.now() - d.seen > 3600000;
    var paused = s.pauseUntil && s.pauseUntil > Date.now();
    var toggle = function (name) { panel = panel === name ? "" : name; draw(); };
    return h("div", { class: "main" },
      mobilePicker(sideItems, devId, function (id) { editing = null; panel = ""; devId = id; draw(); }, "Chọn máy chuông"),
      h("div", { class: "meta" },
        h("span", { class: "pill " + (offline ? "bad" : "ok") }, offline ? "Mất mạng · " + ago(d.seen) : "Liên lạc " + ago(d.seen)),
        s.battery >= 0 ? h("span", { class: "pill" + (s.battery < 20 && !s.charging ? " bad" : "") }, "Pin " + s.battery + "%" + (s.charging ? " (sạc)" : "")) : null,
        h("span", { class: "pill" }, "Âm lượng " + (s.volume || 80) + "%"),
        h("button", { class: "pill click" + (d.sao ? " gold" : ""), type: "button", onclick: async function () {
          var r = await api(d.sao ? "DELETE" : "PUT", "dk/devices/" + d.id + "/sao");
          if (!r.ok) return fail(r);
          await loadDevices(); draw();
        } }, d.sao ? "★ Hay dùng" : "☆ Đánh dấu hay dùng")),
      next ? h("div", { class: "hero" }, h("div", { class: "big" }, clock(next.at), h("em", null, next.name || "")))
        : h("h2", null, "Chưa có chuông kế tiếp"),
      h("div", { class: "lab" }, (d.name || "Máy chưa đặt tên") + (next ? " · Chuông kế tiếp " + dayClock(next.at) : "")),
      s.ringing ? h("div", { class: "note" }, "Đang kêu: " + s.ringing) : null,
      paused ? h("div", { class: "note" }, "Đang tạm tắt đến " + dayClock(s.pauseUntil), " ", button("Bật lại", function () { return control("resume", null, "Đã bật lại"); }, "p sm")) : null,
      undo && undo.dev === d.id && undo.until > Date.now() ? h("div", { class: "note" }, "Vừa thực hiện lệnh.", button("Hoàn tác", function () { var id = undo.id; undo = null; return control("undo", { id: id }, "Đã hoàn tác"); }, "g sm")) : null,
      (s.missed || []).map(function (m) {
        return h("div", { class: "note" }, "Chuông " + (m.name || "") + " lúc " + dayClock(m.at) + " không kêu",
          button("Đánh bù", function () { return control("missed", { id: m.id, "do": "ring" }, "Máy đang đánh bù"); }, "p sm"),
          button("Bỏ qua", function () { return control("missed", { id: m.id, "do": "skip" }, "Đã bỏ qua"); }, "g sm"));
      }),
      h("div", { class: "btns" },
        h("button", { class: "b p", type: "button", onclick: function () { toggle("ring"); } }, "Đánh chuông"),
        button("Dừng", function () { return control("stop", null, "Đã dừng"); }),
        h("button", { class: "b" + (panel === "vol" ? " p" : ""), type: "button", onclick: function () { toggle("vol"); } }, "Âm lượng"),
        button("Sửa lịch", function () { return openSchedule(d); }),
        h("button", { class: "b g", type: "button", onclick: function () { toggle("more"); } }, panel === "more" ? "Thu gọn" : "⋯ Thêm")),
      deviceDrawer(d, s, next, paused),
      (s.later || []).length ? [h("div", { class: "sec" }, "Sau đó"), s.later.map(function (x) {
        return h("div", { class: "row" }, h("span", { class: "tm" }, clock(x.at)), h("span", null, x.name || ""));
      })] : null);
  }

  // ───── Sửa lịch của một máy (gọn như Mẫu 114: bấm Sửa mới mở dòng đó) ─────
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
    if (!r) return "";
    var m = /^raw:bell_(\d)$/.exec(r.uri || "");
    return m && r.builtIn ? m[1] + " tiếng" : r.name;
  }
  async function openSchedule(d) {
    var r = await api("GET", "dk/devices/" + d.id + "/snapshot");
    if (!r.ok) return fail(r);
    var data;
    try { data = await unpack(r.j.data); } catch (e) { return toast("Trình duyệt này không đọc được lịch, hãy cập nhật trình duyệt"); }
    var list = programs(data);
    if (!list.length) return toast("Máy này chưa có mẫu khóa nào");
    var origMap = {};
    (data.bell || []).forEach(function (b) { origMap[b.id] = { hour: b.hour, minute: b.minute, name: b.name, ringtoneId: b.ringtoneId, enabled: b.enabled }; });
    editing = { raw: JSON.stringify(data), orig: origMap, data: data, rev: r.j.rev, at: r.j.at, pid: list[0].p.id, day: 0, all: true, dirty: false, openId: null, adding: false };
    var run = list[0];
    (data.course_run || []).forEach(function (c) {
      if (c.copyId === run.p.id) editing.day = Math.max(0, Math.min(run.p.dayCount - 1, today() - c.startDay + (run.p.startIndex || 0)));
    });
    panel = "";
    draw();
  }
  function change(bell, fn) {
    var e = editing, p = e.data.program.find(function (x) { return x.id === e.pid; });
    var targets = [bell];
    if (e.all) sameDays(e.data, p, e.day).forEach(function (i) {
      var k = bellsOf(e.data, p.id, e.day).indexOf(bell);
      if (bellsOf(e.data, p.id, i)[k]) targets.push(bellsOf(e.data, p.id, i)[k]);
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
    e.dirty = true; e.adding = false;
    draw();
  }
  function taken(pid, day, hour, minute, except) {
    return bellsOf(editing.data, pid, day).some(function (b) { return b !== except && b.hour === hour && b.minute === minute; });
  }
  function bellBadge(e, b) {
    var o = e.orig[b.id];
    if (!o) return "Mới thêm";
    if (o.hour !== b.hour || o.minute !== b.minute) return "Đã đổi từ " + two(o.hour) + ":" + two(o.minute);
    if (o.name !== b.name || o.ringtoneId !== b.ringtoneId || !!o.enabled !== !!b.enabled) return "Đã sửa";
    return "";
  }
  function scheduleMain(d) {
    var e = editing, list = programs(e.data);
    var p = e.data.program.find(function (x) { return x.id === e.pid; });
    if (e.day >= p.dayCount) e.day = 0;
    var pickP = h("select", { "aria-label": "Mẫu khóa", onchange: function () { e.pid = Number(pickP.value); e.day = 0; e.openId = null; draw(); } },
      list.map(function (x) { return h("option", { value: x.p.id }, x.name); }));
    pickP.value = String(e.pid);
    var pickD = h("select", { "aria-label": "Ngày", onchange: function () { e.day = Number(pickD.value); e.openId = null; draw(); } },
      Array.from({ length: p.dayCount }, function (_, i) { return h("option", { value: i }, dayName(p, i)); }));
    pickD.value = String(e.day);
    var same = sameDays(e.data, p, e.day);
    var rows = bellsOf(e.data, p.id, e.day).map(function (b) {
      var ring = e.data.ringtone.find(function (x) { return x.id === b.ringtoneId; });
      var badge = bellBadge(e, b);
      var isOpen = e.openId === b.id;
      var editor = null;
      if (isOpen) {
        var time = h("input", { type: "time", value: two(b.hour) + ":" + two(b.minute), "aria-label": "Giờ", onchange: function () {
          var v = time.value.split(":").map(Number);
          if (v.length !== 2) return draw();
          if (taken(p.id, e.day, v[0], v[1], b)) { toast("Đã có chuông giờ này"); return draw(); }
          change(b, function (x) { x.hour = v[0]; x.minute = v[1]; });
        } });
        var name = h("input", { value: b.name, "aria-label": "Tên chuông", maxlength: 60, onchange: function () { var v = name.value.trim(); change(b, function (x) { x.name = v; }); } });
        var tone = b.parts ? h("span", { class: "lab" }, "Bài ghép (đổi trên app)") : h("select", { "aria-label": "Nhạc chuông", onchange: function () {
          var v = Number(tone.value); change(b, function (x) { x.ringtoneId = v; });
        } }, e.data.ringtone.map(function (x) { return h("option", { value: x.id }, toneName(x)); }));
        if (!b.parts) tone.value = String(b.ringtoneId);
        var on = h("input", { type: "checkbox", checked: !!b.enabled, onchange: function () { var v = on.checked ? 1 : 0; change(b, function (x) { x.enabled = v; }); } });
        editor = h("div", { class: "editbox" }, time, name, tone, h("label", null, on, "Bật"),
          button("Xóa", function () {
            if (!confirm("Xóa chuông " + two(b.hour) + ":" + two(b.minute) + "?")) return;
            var gone = [];
            change(b, function (x) { gone.push(x); });
            e.data.bell = e.data.bell.filter(function (x) { return gone.indexOf(x) < 0; });
            e.openId = null; draw();
          }, "d sm"),
          h("button", { class: "b g sm", type: "button", onclick: function () { e.openId = null; draw(); } }, "Xong"));
      }
      return h("div", { class: "row" },
        h("span", { class: "tm", style: b.enabled ? "" : "opacity:.45" }, two(b.hour) + ":" + two(b.minute)),
        h("span", { style: b.enabled ? "" : "opacity:.45;text-decoration:line-through" }, b.name),
        h("div", { class: "r" },
          badge ? h("span", { class: "pill gold" }, badge) : h("span", { class: "lab" }, b.parts ? "Bài ghép" : toneName(ring)),
          h("button", { class: "act", type: "button", onclick: function () { e.openId = isOpen ? null : b.id; draw(); } }, isOpen ? "Đóng" : "Sửa")),
        editor);
    });
    var addBox = null;
    if (e.adding) {
      var nt = h("input", { type: "time", "aria-label": "Giờ chuông mới" });
      var nn = h("input", { placeholder: "Tên chuông mới", maxlength: 60 });
      addBox = h("div", { class: "editbox" }, nt, nn,
        button("Lưu chuông", function () {
          var v = nt.value.split(":").map(Number);
          if (v.length !== 2) return toast("Chọn giờ trước");
          if (taken(p.id, e.day, v[0], v[1])) return toast("Đã có chuông giờ này");
          addBell(p, v[0], v[1], nn.value.trim() || "Chuông");
        }, "p sm"),
        h("button", { class: "b g sm", type: "button", onclick: function () { e.adding = false; draw(); } }, "Hủy"));
    }
    var all = h("input", { type: "checkbox", checked: e.all, onchange: function () { e.all = all.checked; } });
    return h("div", { class: "main" },
      h("div", { class: "btns", style: "margin-top:0" },
        h("button", { class: "act", type: "button", onclick: function () { if (!e.dirty || confirm("Bỏ các thay đổi chưa gửi?")) { editing = null; draw(); } } }, "← Quay lại"),
        h("span", { class: "lab" }, "Lịch của " + (d.name || "máy") + " · cập nhật " + ago(e.at))),
      h("div", { class: "btns" }, pickP, pickD),
      same.length ? h("label", { class: "note" }, all, "Sửa luôn " + same.length + " ngày giống ngày này (" + same.map(function (i) { return dayName(p, i); }).join(", ") + ")") : null,
      rows.length ? rows : h("div", { class: "row" }, "Ngày này chưa có chuông nào."),
      addBox,
      h("div", { class: "btns" },
        h("button", { class: "b", type: "button", onclick: function () { e.adding = !e.adding; draw(); } }, "+ Thêm chuông"),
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
        e.dirty ? h("button", { class: "b g", type: "button", onclick: function () {
          if (!confirm("Bỏ mọi thay đổi chưa gửi?")) return;
          e.data = JSON.parse(e.raw); e.dirty = false; e.openId = null; draw();
        } }, "Bỏ thay đổi") : null));
  }
  function bellsTab() {
    var d = devices.find(function (x) { return x.id === devId; });
    if (!d) return h("div", { class: "main" }, "Chưa có máy chuông nào bật điều khiển từ xa.");
    var sideItems = devices.map(function (x) { var n = note(x); return { id: x.id, name: (x.sao ? "★ " : "") + (x.name || "Chưa đặt tên"), note: n.note, bad: n.bad }; });
    return h("div", { class: "wrap" },
      sideList(sideItems, devId, function (id) {
        if (editing && editing.dirty && !confirm("Bỏ các thay đổi chưa gửi?")) return;
        editing = null; panel = ""; devId = id; draw();
      }),
      editing ? scheduleMain(d) : deviceMain(d, sideItems));
  }

  // ───── 2. Lịch mẫu (Đợt 2: sửa từ xa) ─────
  var catalog = null, catRaw = "", tplId = "", tplDay = 0, tplOpen = -1, tplDirty = false, tplAdding = false;
  async function loadPresets() {
    var r = await api("GET", "mau");
    if (!r.ok) return fail(r);
    if (r.j.exists && r.j.catalog) {
      catalog = r.j.catalog;
      catRaw = JSON.stringify(catalog);
      tplDirty = false;
      var list = catalog.chuongTrinh || [];
      if (!list.some(function (t) { return t.id === tplId; })) { tplId = list.length ? list[0].id : ""; tplDay = 0; }
    } else {
      catalog = null;
    }
  }
  function soundOptions() {
    var out = [
      { v: "1", l: "1 tiếng chuông" }, { v: "3", l: "3 tiếng chuông" },
      { v: "6", l: "6 tiếng chuông" }, { v: "9", l: "9 tiếng chuông" },
      { v: "3+DOHA", l: "3 tiếng + Doha theo ngày" },
      { v: "CHANTING_SANG_END", l: "Tụng sáng xoay vòng" },
      { v: "THIEN_CHUNG_A", l: "Thiền chung A" }, { v: "THIEN_CHUNG_B", l: "Thiền chung B" },
    ];
    (library.groups || []).forEach(function (g) {
      (g.items || []).forEach(function (i) { out.push({ v: i.key, l: (g.name || g.id) + " · " + i.title }); });
    });
    return out;
  }
  function soundLabel(v) {
    var map = { "1": "1 tiếng", "3": "3 tiếng", "6": "6 tiếng", "9": "9 tiếng", "3+DOHA": "3 tiếng + Doha", "CHANTING_SANG_END": "Tụng sáng", "THIEN_CHUNG_A": "Thiền chung A", "THIEN_CHUNG_B": "Thiền chung B" };
    if (map[v]) return map[v];
    for (var i = 0; i < (library.groups || []).length; i++) {
      var g = library.groups[i];
      for (var j = 0; j < (g.items || []).length; j++) if (g.items[j].key === v) return g.items[j].title;
    }
    return String(v || "3 tiếng");
  }
  function presetsTab() {
    if (!catalog) {
      var imp = h("input", { type: "file", accept: ".json" });
      return h("div", { class: "main" },
        h("h2", null, "Lịch mẫu từ xa"),
        h("div", { class: "note" }, "Chưa có bộ lịch mẫu trên máy chủ. Bạn có thể tạo mẫu đầu tiên hoặc nhập file chuong_mau.json."),
        h("div", { class: "btns" },
          button("Tạo bộ mẫu mới", function () {
            catalog = { phienBan: 7, loai: "chuong-trinh-chuong-mau", khoAmThanh: {}, danhSachDoiTheoNgay: {}, chuongTrinh: [{ id: "ngay-thuong", ten: "Ngày không có khóa thiền", dungChoKhoaThien: false, startIndex: 0, hienThanhThoiGian: false, dayGroups: "", ngay: [{ ten: "Ngày 1", nhan: "", chuong: [["04:00", "Thức dậy", "3"], ["04:30", "Thiền buổi sáng", "3"]] }] }] };
            tplId = "ngay-thuong"; tplDay = 0; tplDirty = true; draw();
          }, "p"),
          imp,
          button("Nhập JSON", async function () {
            if (!imp.files.length) return toast("Chọn file chuong_mau.json trước");
            try {
              var parsed = JSON.parse(await imp.files[0].text());
              if (!Array.isArray(parsed.chuongTrinh) || !parsed.chuongTrinh.length) return toast("File JSON không đúng dạng mẫu khóa");
              catalog = parsed; tplId = parsed.chuongTrinh[0].id; tplDay = 0; tplDirty = true; draw();
            } catch (e) { toast("File JSON hỏng"); }
          }, "g")));
    }
    var list = catalog.chuongTrinh || [];
    var t = list.find(function (x) { return x.id === tplId; }) || list[0];
    if (!t) return h("div", { class: "main" }, "Chưa có mẫu nào.");
    tplId = t.id;
    if (tplDay >= t.ngay.length) tplDay = 0;
    var day = t.ngay[tplDay];
    var ver = Number(catalog.phienBan) || 7;
    var sideItems = list.map(function (x) { return { id: x.id, name: x.ten, note: "bản " + ver }; });
    var addTplBtn = h("button", { class: "it add", type: "button", onclick: function () {
      var name = prompt("Tên mẫu khóa mới (vd: Khóa 5 ngày):");
      if (!name || !name.trim()) return;
      var id = name.trim().replace(/đ/g, "d").replace(/Đ/g, "D").normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLowerCase().replace(/[^a-z0-9]+/g, "-").replace(/^-+|-+$/g, "").slice(0, 36);
      if (!id || list.some(function (x) { return x.id === id; })) return toast("Mã mẫu trùng hoặc không hợp lệ");
      list.push({ id: id, ten: name.trim(), dungChoKhoaThien: true, startIndex: 0, hienThanhThoiGian: false, dayGroups: "", ngay: [{ ten: "Ngày 1", nhan: "", chuong: [["04:00", "Thức dậy", "3"]] }] });
      tplId = id; tplDay = 0; tplDirty = true; draw();
    } }, "+ Thêm mẫu mới");
    var opts = soundOptions();
    var dayPick = t.ngay.length <= 10
      ? h("div", { class: "btns", style: "margin-top:8px" }, t.ngay.map(function (d, i) {
          return h("button", { class: "b sm" + (i === tplDay ? " p" : " g"), type: "button", onclick: function () { tplDay = i; tplOpen = -1; draw(); } }, d.ten || "Ngày " + (i + 1));
        }))
      : (function () {
          var sel = h("select", { "aria-label": "Chọn ngày", onchange: function () { tplDay = Number(sel.value); tplOpen = -1; draw(); } },
            t.ngay.map(function (d, i) { return h("option", { value: i }, (d.ten || "Ngày " + (i + 1)) + (d.nhan ? " · " + d.nhan : "")); }));
          sel.value = String(tplDay);
          return h("div", { class: "btns", style: "margin-top:8px" }, sel);
        })();
    var rows = day.chuong.map(function (b, idx) {
      var isOpen = tplOpen === idx;
      var editor = null;
      if (isOpen) {
        var ti = h("input", { type: "time", value: b[0], onchange: function () { if (ti.value) { b[0] = ti.value; day.chuong.sort(function (a, c) { return a[0] < c[0] ? -1 : a[0] > c[0] ? 1 : 0; }); tplDirty = true; draw(); } } });
        var nm = h("input", { value: b[1], maxlength: 60, onchange: function () { b[1] = nm.value.trim() || "Chuông"; tplDirty = true; draw(); } });
        var sd = h("select", { onchange: function () { b[2] = sd.value; tplDirty = true; draw(); } },
          opts.map(function (o) { return h("option", { value: o.v }, o.l); }));
        if (!opts.some(function (o) { return o.v === String(b[2]); })) sd.appendChild(h("option", { value: String(b[2]) }, String(b[2])));
        sd.value = String(b[2]);
        editor = h("div", { class: "editbox" }, ti, nm, sd,
          button("Xóa", function () { day.chuong.splice(idx, 1); tplOpen = -1; tplDirty = true; draw(); }, "d sm"),
          h("button", { class: "b g sm", type: "button", onclick: function () { tplOpen = -1; draw(); } }, "Xong"));
      }
      return h("div", { class: "row" },
        h("span", { class: "tm" }, b[0]),
        h("span", null, b[1]),
        h("div", { class: "r" },
          h("span", { class: "lab" }, soundLabel(b[2])),
          h("button", { class: "act", type: "button", onclick: function () { tplOpen = isOpen ? -1 : idx; draw(); } }, isOpen ? "Đóng" : "Sửa")),
        editor);
    });
    var addRow = null;
    if (tplAdding) {
      var nt = h("input", { type: "time", value: "05:00" });
      var nn = h("input", { placeholder: "Tên chuông mới", maxlength: 60 });
      var ns = h("select", null, opts.map(function (o) { return h("option", { value: o.v }, o.l); }));
      ns.value = "3";
      addRow = h("div", { class: "editbox" }, nt, nn, ns,
        button("Thêm", function () {
          if (!nt.value) return toast("Chọn giờ trước");
          day.chuong.push([nt.value, nn.value.trim() || "Chuông", ns.value]);
          day.chuong.sort(function (a, c) { return a[0] < c[0] ? -1 : a[0] > c[0] ? 1 : 0; });
          tplAdding = false; tplDirty = true; draw();
        }, "p sm"),
        h("button", { class: "b g sm", type: "button", onclick: function () { tplAdding = false; draw(); } }, "Hủy"));
    }
    return h("div", { class: "wrap" },
      sideList(sideItems, tplId, function (id) { tplId = id; tplDay = 0; tplOpen = -1; draw(); }, addTplBtn),
      h("div", { class: "main" },
        mobilePicker(sideItems, tplId, function (id) { tplId = id; tplDay = 0; tplOpen = -1; draw(); }, "Chọn mẫu khóa"),
        h("div", { class: "note" }, "Máy đã tải mẫu này giữ nguyên lịch đang dùng. Ai tải sau khi bạn lưu mới nhận bản mới."),
        h("div", { class: "meta" },
          h("h2", { style: "margin:0;margin-right:auto" }, t.ten),
          button("Đổi tên", function () {
            var n = prompt("Tên mẫu khóa", t.ten);
            if (n && n.trim()) { t.ten = n.trim(); tplDirty = true; draw(); }
          }, "g sm"),
          button("+ Thêm ngày", function () {
            t.ngay.push({ ten: "Ngày " + (t.ngay.length + 1), nhan: "", chuong: day.chuong.map(function (x) { return x.slice(); }) });
            tplDay = t.ngay.length - 1; tplDirty = true; draw();
          }, "g sm")),
        dayPick,
        rows.length ? rows : h("div", { class: "row" }, "Ngày này chưa có chuông nào."),
        addRow,
        h("div", { class: "btns" },
          h("button", { class: "b", type: "button", onclick: function () { tplAdding = !tplAdding; draw(); } }, "+ Thêm chuông"),
          button("Lưu thành bản " + (ver + 1), async function () {
            var r = await api("PUT", "mau", catalog);
            if (!r.ok) return fail(r);
            toast("Đã lưu thành bản " + r.j.phienBan);
            await loadPresets(); draw();
          }, "p"),
          tplDirty ? h("button", { class: "b g", type: "button", onclick: function () {
            if (!confirm("Bỏ mọi thay đổi chưa lưu?")) return;
            catalog = JSON.parse(catRaw); tplDirty = false; tplOpen = -1; draw();
          } }, "Bỏ thay đổi") : null)));
  }

  // ───── 3. Âm thanh (Đợt 2: kéo thả, tạo nhóm mới, mã hóa khi tải về) ─────
  var library = { groups: [] }, group = "", uploadEnc = false;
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
  function dropUploader(path, types, after, allowEnc) {
    var input = h("input", { type: "file", accept: types, multiple: true, style: "display:none" });
    async function sendFiles(files) {
      files = Array.from(files || []);
      if (!files.length) return;
      for (var i = 0; i < files.length; i++) {
        var f = files[i];
        if (f.size > 95 * 1024 * 1024) { toast(f.name + " quá 95 MB"); continue; }
        toast("Đang tải " + (i + 1) + "/" + files.length + ": " + f.name);
        var title = f.name.replace(/\.[^.]+$/, "");
        var q = "?title=" + encodeURIComponent(title) + "&ms=" + await duration(f) + (allowEnc && uploadEnc ? "&enc=1" : "");
        var r = await api("PUT", path + "/" + encodeURIComponent(fileName(f.name)) + q, undefined, f);
        if (!r.ok) { toast(f.name + ": " + (r.j.error || "Lỗi " + r.status)); return; }
      }
      toast("Đã tải xong " + files.length + " file");
      await after(); draw();
    }
    input.addEventListener("change", function () { sendFiles(input.files); input.value = ""; });
    var zone = h("div", {
      class: "drop",
      onclick: function () { input.click(); },
      ondragover: function (e) { e.preventDefault(); zone.className = "drop over"; },
      ondragleave: function () { zone.className = "drop"; },
      ondrop: function (e) { e.preventDefault(); zone.className = "drop"; sendFiles(e.dataTransfer.files); },
    }, h("b", null, "Kéo file vào đây để tải lên"), h("div", { class: "lab", style: "margin-top:4px" }, "hoặc bấm để chọn · " + types.replace(/\./g, "").replace(/,/g, ", ") + " (tối đa 95 MB)"), input);
    if (!allowEnc) return zone;
    var chk = h("input", { type: "checkbox", checked: uploadEnc, onchange: function () { uploadEnc = chk.checked; } });
    return h("div", null, zone, h("label", { class: "lab", style: "margin:-8px 0 14px" }, chk, "Mã hóa khi tải về cho các bài tải lên mới"));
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
    var newGroupBtn = h("button", { class: "it add", type: "button", onclick: async function () {
      var name = prompt("Tên nhóm nhạc mới (vd: Thiền buổi tối):");
      if (!name || !name.trim()) return;
      var r = await api("POST", "kho/nhom", { name: name.trim() });
      if (!r.ok) return fail(r);
      toast("Đã tạo nhóm " + r.j.name);
      await loadLibrary(); group = r.j.id; draw();
    } }, "+ Tạo nhóm mới");
    var main;
    if (group === "kin") {
      var name = h("input", { placeholder: "Tên khóa mới", maxlength: 60 });
      var days = h("input", { type: "number", min: 1, max: 60, value: 1, style: "width:84px", "aria-label": "Số ngày" });
      main = h("div", { class: "main" },
        mobilePicker(items, group, function (id) { group = id; draw(); }, "Chọn nhóm âm thanh"),
        courses.map(function (k) {
          return h("div", { class: "card" },
            h("h2", null, k.name + " (" + k.days + " ngày)"),
            dropUploader("khoa/khoa/" + k.id + "/bai", ".mp3,.m4a,.aac,.ogg,.opus,.wav,.flac", loadCourses, false),
            k.bai.map(function (b) {
              return h("div", { class: "row" }, h("span", null, b.title), h("span", { class: "lab" }, length(b.ms)), h("div", { class: "r" },
                h("button", { class: "act", type: "button", onclick: async function () {
                  var t = prompt("Tên bài", b.title);
                  if (!t || !t.trim()) return;
                  var r = await api("PATCH", "khoa/bai/" + b.id, { title: t.trim() });
                  if (!r.ok) return fail(r);
                  await loadCourses(); draw();
                } }, "Đổi tên")));
            }));
        }),
        h("div", { class: "card" },
          h("h2", null, "Tạo khóa giữ kín mới"),
          h("div", { class: "btns" }, name, h("label", null, "Số ngày", days), button("Tạo khóa", async function () {
            if (!name.value.trim()) return toast("Đặt tên trước");
            var r = await api("POST", "khoa/khoa", { name: name.value.trim(), days: Number(days.value) || 1 });
            if (!r.ok) return fail(r);
            await loadCourses(); draw();
          }, "p")),
          h("div", { class: "lab" }, "Lịch của khóa đặt trên Bell Remote của máy chủ. Máy được dùng thì chọn ở mục Cho phép.")));
    } else {
      var g = groups.find(function (x) { return x.id === group; });
      main = h("div", { class: "main" },
        mobilePicker(items, group, function (id) { group = id; draw(); }, "Chọn nhóm âm thanh"),
        h("div", { class: "meta" },
          h("h2", { style: "margin:0;margin-right:auto" }, g.name || g.id),
          button("Đổi tên nhóm", async function () {
            var n = prompt("Tên nhóm", g.name || g.id);
            if (!n || !n.trim()) return;
            var r = await api("PATCH", "kho/nhom/" + g.id, { name: n.trim() });
            if (!r.ok) return fail(r);
            await loadLibrary(); draw();
          }, "g sm")),
        dropUploader("kho/" + g.id, ".mp3,.m4a", loadLibrary, true),
        (g.items || []).length ? (g.items || []).map(function (i) {
          var setEnc = async function (enc) {
            if (!!i.encrypted === enc) return;
            var r = await api("PATCH", "kho/item", { key: i.key, encrypted: enc });
            if (!r.ok) return fail(r);
            toast(enc ? "Đã bật mã hóa khi tải về" : "Đã chuyển về để thường");
            await loadLibrary(); draw();
          };
          return h("div", { class: "row" },
            h("div", null, h("div", null, i.title), h("div", { class: "lab" }, [i.duration, fmtSize(i.size_bytes)].filter(Boolean).join(" · "))),
            h("div", { class: "r" },
              h("div", { class: "seg" },
                h("button", { class: !i.encrypted ? "on" : "", type: "button", onclick: function () { setEnc(false); } }, "Để thường"),
                h("button", { class: i.encrypted ? "on" : "", type: "button", onclick: function () { setEnc(true); } }, "Mã hóa khi tải về")),
              h("button", { class: "act", type: "button", onclick: async function () {
                var t = prompt("Tên bài", i.title);
                if (!t || !t.trim()) return;
                var r = await api("PATCH", "kho/item", { key: i.key, title: t.trim() });
                if (!r.ok) return fail(r);
                await loadLibrary(); draw();
              } }, "Sửa")));
        }) : h("div", { class: "lab" }, "Nhóm này chưa có bài nào. Kéo file vào khung trên để tải lên."));
    }
    return h("div", { class: "wrap" }, sideList(items, group, function (id) { group = id; draw(); }, newGroupBtn), main);
  }

  // ───── 4. Cho phép ─────
  var machines = null, courses = [], showGone = false, filterQ = "";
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
    var qInput = h("input", { placeholder: "Tìm theo tên, mã 4 ký tự, loại máy…", value: filterQ, style: "width:100%;max-width:360px", oninput: function () { filterQ = qInput.value; draw(); } });
    var fq = filterQ.trim().toLowerCase();
    var list = machines.items.filter(function (a) {
      if (!fq) return true;
      return ((a.name || "") + " " + (a.model || "") + " " + (a.code || "")).toLowerCase().indexOf(fq) >= 0;
    });
    return h("div", { class: "main" },
      h("div", { class: "meta" }, h("h2", { style: "margin:0;margin-right:auto" }, "Máy được dùng phần giữ kín"), qInput),
      courses.length ? null : h("div", { class: "note" }, "Chưa có khóa nào. Tạo ở mục Âm thanh › Giữ kín."),
      list.map(function (a) {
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
            }) : h("span", { class: "lab" }, "Cần cập nhật app"),
            h("button", { class: "act", type: "button", onclick: function () {
              var name = prompt("Tên máy", a.name || "");
              return name && name.trim() ? machineCall("PATCH", "may/" + a.key, { name: name.trim() }) : null;
            } }, "Đổi tên"),
            button("Xóa", function () { return confirm("Xóa " + title + " khỏi danh sách? Lấy lại được trong 30 ngày.") ? machineCall("DELETE", "may/" + a.key) : null; }, "d sm")));
      }),
      machines.gone.length ? h("div", { style: "margin-top:20px" },
        h("button", { class: "act", type: "button", onclick: function () { showGone = !showGone; draw(); } },
          (showGone ? "▾ " : "▸ ") + "Máy đã xóa (" + machines.gone.length + ")"),
        showGone ? machines.gone.map(function (a) {
          return h("div", { class: "row" }, h("b", null, a.name || a.model || "Máy chưa đặt tên"), h("span", { class: "lab" }, a.code),
            h("div", { class: "r" }, button("Lấy lại", function () { return machineCall("POST", "may/" + a.key + "/lai"); }, "g sm")));
        }) : null) : null);
  }

  // ───── 5. Cài đặt ─────
  var me = { email: "" };
  function settingsTab() {
    var cu = h("input", { type: "password", placeholder: "Mật khẩu đang dùng", autocomplete: "current-password" });
    var m1 = h("input", { type: "password", placeholder: "Mật khẩu mới (≥ 10 ký tự)", autocomplete: "new-password" });
    var m2 = h("input", { type: "password", placeholder: "Nhập lại mật khẩu mới", autocomplete: "new-password" });
    var mk = h("input", { type: "password", placeholder: "Mật khẩu đang dùng", autocomplete: "off" });
    var email = h("input", { type: "email", placeholder: "Email mới" });
    return h("div", { class: "main" },
      h("div", { class: "card" },
        h("h2", null, "Đổi mật khẩu quản trị"),
        h("div", { class: "lab", style: "margin-bottom:8px" }, "Đây cũng là mật khẩu kích hoạt máy chủ trên Bell Remote."),
        h("div", { class: "btns" }, cu, m1, m2, button("Đổi mật khẩu", async function () {
          if (m1.value !== m2.value) return toast("Hai ô mật khẩu mới chưa giống nhau");
          var r = await api("POST", "doimk", { cu: cu.value, moi: m1.value });
          if (!r.ok) return fail(r);
          cu.value = m1.value = m2.value = ""; toast("Đã đổi mật khẩu");
        }, "p"))),
      h("div", { class: "card" },
        h("h2", null, "Email khôi phục"),
        h("div", { class: "lab", style: "margin-bottom:8px" }, me.email ? "Đang dùng: " + me.email : "Chưa đặt. Chưa đặt thì chưa dùng được Quên mật khẩu."),
        h("div", { class: "btns" }, email, mk, button("Gửi thư xác nhận", async function () {
          var r = await api("POST", "email", { email: email.value.trim(), mk: mk.value });
          if (!r.ok) return fail(r);
          toast(r.j.sent ? "Đã gửi thư tới email mới. Bấm đường dẫn trong thư để xác nhận."
            : r.j.verify ? "Cloudflare vừa gửi thư xác nhận tới email đó. Bấm xác nhận rồi quay lại bấm Gửi lần nữa."
            : "Chưa gửi được. Email này cần được thêm và xác nhận trong Cloudflare trước.");
        }, "p"))),
      h("div", { class: "card" },
        h("h2", null, "Phiên đăng nhập"),
        h("div", { class: "lab" }, "Tự đăng xuất sau 30 phút không thao tác."),
        h("div", { class: "btns" }, button("Đăng xuất", async function () { await api("POST", "ra", {}); location.reload(); }, "g"))));
  }

  var TABS = [["may", "Máy chuông"], ["mau", "Lịch mẫu"], ["am", "Âm thanh"], ["phep", "Cho phép"]];
  function draw() {
    var y = window.scrollY;
    root.textContent = "";
    root.appendChild(h("div", { class: "top" },
      h("b", null, "Quản trị chuông"),
      h("div", { class: "nav" }, TABS.map(function (t) {
        return h("button", { class: "tab" + (tab === t[0] ? " on" : ""), type: "button", onclick: function () { open(t[0]); } }, t[1]);
      })),
      h("button", { class: "gear" + (tab === "cai" ? " on" : ""), type: "button", onclick: function () { open("cai"); } }, "Cài đặt")));
    root.appendChild(body);
    body.textContent = "";
    body.appendChild(
      tab === "may" ? bellsTab()
        : tab === "mau" ? presetsTab()
        : tab === "am" ? soundTab()
        : tab === "phep" ? (machines ? allowTab() : h("div", { class: "main" }, "Đang tải…"))
        : settingsTab());
    window.scrollTo(0, y);
  }
  async function open(t) {
    tab = t;
    if (t === "may") await loadDevices();
    if (t === "mau") await Promise.all([loadPresets(), loadLibrary()]);
    if (t === "am") await Promise.all([loadLibrary(), loadCourses()]);
    if (t === "phep") await Promise.all([loadMachines(), loadCourses()]);
    if (t === "cai") { var r = await api("GET", "toi"); if (!r.ok) return fail(r); me = r.j; }
    draw();
    window.scrollTo(0, 0);
  }
  open("may");
  var used = Date.now();
  ["pointerdown", "keydown"].forEach(function (n) { document.addEventListener(n, function () { used = Date.now(); }); });
  setInterval(async function () {
    if (Date.now() - used > 30 * 60000) { await api("POST", "ra", {}); location.reload(); return; }
    var a = document.activeElement;
    if (tab !== "may" || editing || panel || document.hidden || (a && (a.tagName === "INPUT" || a.tagName === "SELECT"))) return;
    await loadDevices(); if (tab === "may" && !editing && !panel) draw();
  }, 60000);
}

export const loginJs = () => "(" + loginPage.toString() + ")((" + kit.toString() + ")());";
export const appJs = () => "(" + adminPage.toString() + ")((" + kit.toString() + ")());";
