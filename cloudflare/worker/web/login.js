// Màn đăng nhập. Gửi cho người chưa đăng nhập nên không nhắc gì tới việc trang này quản lý cái gì.
{
const $ = (q) => document.querySelector(q);
const api = async (path, data) => { let r; try { r = await fetch('/quan-tri/api/' + path, { method: 'POST', headers: { 'content-type': 'application/json' }, body: JSON.stringify(data) }); } catch (e) { return { ok: false, j: { error: 'Không có mạng' } }; } let j = {}; try { j = await r.json(); } catch (e) {} return { ok: r.ok, j }; };
const say = (t, ok) => { $('#say').textContent = t; $('#say').className = ok ? 'okc' : 'badc'; };
const field = (id, label, type, auto) => `<label class="f">${label}<input class="in" id="${id}" type="${type}" autocomplete="${auto}"></label>`;
const show = (title, body, go) => {
  $('#app').innerHTML = `<form class="login pane"><h1>${title}</h1>${body}<p id="say" role="status"></p></form>`;
  const f = $('form');
  f.onsubmit = async (e) => { e.preventDefault(); const b = $('.bt.p'); b.disabled = true; try { await go(); } finally { b.disabled = false; } };
  $('input')?.focus();
};
const signIn = (text, ok) => {
  show('Đăng nhập', field('id', 'Tên', 'text', 'username') + field('mk', 'Mật khẩu', 'password', 'current-password') + '<button class="bt p full">Vào</button><button class="bt q full" type="button" id="quen">Quên mật khẩu</button>', async () => { const r = await api('login', { id: $('#id').value.trim(), mk: $('#mk').value }); if (r.ok) location.reload(); else say(r.j.error || 'Lỗi'); });
  $('#id').value = 'admin';
  $('#mk').focus();
  $('#quen').onclick = async () => { const r = await api('quen', {}); say(r.ok ? 'Nếu đã đặt email khôi phục, thư đã được gửi. Xem cả mục Spam.' : r.j.error || 'Lỗi', r.ok); };
  if (text) say(text, ok);
};
const back = () => history.replaceState(null, '', location.pathname), hash = location.hash.slice(1);
if (hash.startsWith('mk=')) show('Mật khẩu mới', field('a', 'Mật khẩu mới, ít nhất 10 ký tự', 'password', 'new-password') + field('b', 'Nhập lại', 'password', 'new-password') + '<button class="bt p full">Lưu</button>', async () => { if ($('#a').value !== $('#b').value) return say('Hai ô chưa giống nhau'); const r = await api('datlai', { token: hash.slice(3), moi: $('#a').value }); if (!r.ok) return say(r.j.error || 'Lỗi'); back(); signIn('Đã đổi. Đăng nhập bằng mật khẩu mới.', true); });
else if (hash.startsWith('email=')) show('Xác nhận email', '<button class="bt p full">Xác nhận</button>', async () => { const r = await api('xacnhan', { token: hash.slice(6) }); back(); signIn(r.ok ? 'Đã xác nhận email' : r.j.error || 'Lỗi', r.ok); });
else signIn();
}
