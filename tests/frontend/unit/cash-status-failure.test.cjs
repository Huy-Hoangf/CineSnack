const kiemThu = require("node:test");
const kiemTra = require("node:assert/strict");
const vm = require("node:vm");
const fs = require("node:fs");
const duongDan = require("node:path");
kiemThu(
  "successful cash collection keeps paid status and change when detail reload fails",
  async () => {
    const taoPhanTu = (tag, text, cls) => ({
      tag,
      textContent: text,
      className: cls,
      children: [],
      append(...cacMatHang) {
        this.children.push(...cacMatHang);
      },
      prepend(matHang) {
        this.children.unshift(matHang);
      },
      addEventListener(event, callback) {
        this[event] = callback;
      },
      setAttribute() {},
      removeAttribute() {},
      focus() {},
    });
    const goc = taoPhanTu("div"),
      khung = taoPhanTu("div"),
      trangThai = taoPhanTu("dd", "Chờ thanh toán");
    goc.querySelector = () => trangThai;
    const donHang = {
      code: "DH1",
      status: "CHO_THANH_TOAN",
      total: 80000,
    };
    const nguCanh = vm.createContext({
      window: {},
      CineSnack: {
        dinhDangTien: String,
      },
      CineSnackApi: {
        goi: async () => ({
          change: 20000,
        }),
      },
    });
    nguCanh.window = nguCanh;
    vm.runInContext(
      fs.readFileSync(
        duongDan.join(
          __dirname,
          "../../../src/main/resources/UI/assets/js/orders/order-actions.js",
        ),
        "utf8",
      ),
      nguCanh,
    );
    const actions = nguCanh.CineSnackOrderModules.actions({
      box: khung,
      code: "DH1",
      user: {
        role: "NHAN_VIEN",
      },
      thayDoi: async () => {},
      hopLe: () => true,
      donHang,
      root: goc,
      prefix: "/api/orders",
      taoPhanTu,
      nhan: {
        DA_THANH_TOAN: "Đã thanh toán",
      },
      lanMoi() {},
      hienChiTiet: async () => {
        throw new Error("Không tải được chi tiết");
      },
      getPaymentQr: () => null,
    });
    const bieuMau = goc.children.find((child) => child.id === "cash-form");
    bieuMau.children.find((child) => child.id === "tien-khach-dua").value = "100000";
    bieuMau.submit({
      preventDefault() {},
    });
    await new Promise((resolve) => setImmediate(resolve));
    kiemTra.equal(donHang.status, "DA_THANH_TOAN");
    kiemTra.equal(trangThai.textContent, "Đã thanh toán");
    kiemTra.equal(bieuMau.hidden, true);
    kiemTra.equal(actions.cancel.disabled, true);
    kiemTra.match(khung.children[0].textContent, /20000/);
    kiemTra.match(actions.message.textContent, /Không tải được chi tiết/);
  },
);
