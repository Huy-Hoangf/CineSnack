"use strict";
// Đổi binding theo AST; tên thuộc tính và contract JSON được giữ nguyên.
const fs = require("node:fs");
const path = require("node:path");
const os = require("node:os");
const thuMucCongCu =
  process.env.CINESNACK_FORMAT_TOOLS || path.join(os.tmpdir(), "cinesnack-tools-gd2");
const layModule = (ten) => require(require.resolve(ten, { paths: [thuMucCongCu] }));
const boDoc = layModule("@babel/parser");
const duyet = layModule("@babel/traverse").default;
const taoMaNguon = layModule("@babel/generator").default;
const goc = path.resolve(__dirname, "../..");
const bangTen = new Map(
  fs
    .readFileSync(process.argv[2], "utf8")
    .split(/\r?\n/)
    .filter(Boolean)
    .map((d) => d.split("\t")),
);
const baoCao = [];
function cacTep(thuMuc) {
  return fs.readdirSync(thuMuc, { withFileTypes: true }).flatMap((muc) => {
    if (["vendor", "node_modules", "target"].includes(muc.name)) return [];
    const ten = path.join(thuMuc, muc.name);
    return muc.isDirectory() ? cacTep(ten) : /\.(?:js|cjs)$/.test(ten) ? [ten] : [];
  });
}
for (const tep of [
  ...cacTep(path.join(goc, "src/main/resources/UI/assets/js")),
  ...cacTep(path.join(goc, "tests/frontend")),
]) {
  const noiDung = fs.readFileSync(tep, "utf8");
  const cay = boDoc.parse(noiDung, { sourceType: "unambiguous" });
  const cacPhamVi = new Set();
  const cacDoi = [];
  duyet(cay, {
    Scope(viTri) {
      cacPhamVi.add(viTri.scope);
    },
  });
  for (const phamVi of cacPhamVi) {
    for (const ten of Object.keys(phamVi.bindings)) {
      const moi = bangTen.get(ten);
      if (!moi || moi === ten || phamVi.hasBinding(moi) || phamVi.hasGlobal(moi)) continue;
      const binding = phamVi.getBinding(ten);
      // Không đổi binding nếu tên mới đã được dùng trong một phạm vi con.
      if (binding.referencePaths.some((r) => r.scope.hasBinding(moi))) continue;
      phamVi.rename(ten, moi);
      cacDoi.push({ cu: ten, moi, dong: binding.identifier.loc?.start.line });
    }
  }
  if (!cacDoi.length) continue;
  const ketQua =
    taoMaNguon(cay, { comments: true, jsescOption: { minimal: true } }, noiDung).code + "\n";
  // Phân tích lại toàn bộ kết quả trước khi ghi.
  boDoc.parse(ketQua, { sourceType: "unambiguous" });
  if (process.argv.includes("--apply")) fs.writeFileSync(tep, ketQua, "utf8");
  baoCao.push({ tep: path.relative(goc, tep), cacDoi });
}
fs.writeFileSync(process.argv[3], JSON.stringify(baoCao, null, 2) + "\n");
console.log(
  JSON.stringify({
    soTep: baoCao.length,
    soBinding: baoCao.reduce((n, t) => n + t.cacDoi.length, 0),
    daGhi: process.argv.includes("--apply"),
  }),
);
