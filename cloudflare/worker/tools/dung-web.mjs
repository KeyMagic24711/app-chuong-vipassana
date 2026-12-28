// Gói web/app.js, web/login.js, web/style.css thành src/web_app.js.
// Chạy: node cloudflare/worker/tools/dung-web.mjs   (test/web.test.mjs báo lỗi nếu quên chạy lại)
// Mã Worker đưa lên bằng String.raw nên file sinh ra không được có dấu huyền hay dấu mở mẫu chuỗi.
import { readFileSync, writeFileSync } from "node:fs";

const read = (n) => readFileSync(new URL("../web/" + n, import.meta.url), "utf8");
const text = (s) => JSON.stringify(s).replaceAll("`", "\\u0060").replaceAll("${", "\\u0024{").replaceAll("\u2028", "\\u2028").replaceAll("\u2029", "\\u2029");

export function build() {
  // Màn đăng nhập ai cũng xem được: bỏ hết ghi chú khỏi phần gửi đi.
  const css = read("style.css").replace(/\/\*[\s\S]*?\*\//g, "").replace(/\n+/g, "\n").trim();
  const login = read("login.js").replace(/^\/\/.*\n/gm, "");
  return "// Sinh ra từ cloudflare/worker/web/ bằng tools/dung-web.mjs. Đừng sửa tay.\n" +
    "export const CSS = " + text(css) + ";\nconst LOGIN = " + text(login) + ";\nconst APP = " + text(read("app.js")) + ";\n" +
    "export const loginJs = () => LOGIN;\nexport const appJs = () => APP;\n";
}
export const OUT = new URL("../src/web_app.js", import.meta.url);
if (process.argv[1] && import.meta.url.endsWith(process.argv[1].split("/").pop())) writeFileSync(OUT, build());
