const kiemThu = require("node:test");
const kiemTra = require("node:assert/strict");
const fs = require("node:fs");
const vm = require("node:vm");
const path = require("node:path");

const nguCanh = vm.createContext({ window: {} });
vm.runInContext(fs.readFileSync(path.join(__dirname,
  "../../../src/main/resources/UI/assets/js/theater/so-do-ghe-phong-chieu.js"), "utf8"), nguCanh);
const tinhThayDoi = nguCanh.tinhThayDoiSoDoGhe;

kiemThu("Ghép cả hàng cuối có lối đi hai bên, giữ lối đi", () => {
  const hang = ["LOI_DI", "THUONG", "THUONG", "VIP", "VIP", "LOI_DI"];
  const ketQua = tinhThayDoi([hang], new Set(hang.map((_, cot) => `0:${cot}`)), "COUPLE");
  kiemTra.deepEqual([...ketQua.moRong].sort(), ["0:1", "0:2", "0:3", "0:4"]);
  kiemTra.equal(ketQua.gheLe, 0);
});

kiemThu("Bỏ qua ghế lẻ và không ghép xuyên qua lối đi", () => {
  const hang = ["LOI_DI", "THUONG", "LOI_DI", "THUONG", "THUONG", "LOI_DI"];
  const ketQua = tinhThayDoi([hang], new Set(hang.map((_, cot) => `0:${cot}`)), "COUPLE");
  kiemTra.deepEqual([...ketQua.moRong].sort(), ["0:3", "0:4"]);
  kiemTra.equal(ketQua.gheLe, 1);
});

kiemThu("Đổi loại một nửa Couple lệch cột phải đổi đúng cặp", () => {
  const hang = ["LOI_DI", "COUPLE", "COUPLE", "COUPLE", "COUPLE", "LOI_DI"];
  const ketQua = tinhThayDoi([hang], new Set(["0:2"]), "VIP");
  kiemTra.deepEqual([...ketQua.moRong].sort(), ["0:1", "0:2"]);
});

kiemThu("Không lấy ghế đã thuộc cặp khác khi tô Couple", () => {
  const hang = ["LOI_DI", "THUONG", "COUPLE", "COUPLE", "LOI_DI"];
  const ketQua = tinhThayDoi([hang], new Set(["0:1"]), "COUPLE");
  kiemTra.equal(ketQua.moRong.size, 0);
  kiemTra.equal(ketQua.gheLe, 1);
});
