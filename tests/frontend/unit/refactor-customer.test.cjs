const kiemThu = require("node:test");
const kiemTra = require("node:assert/strict");
const fs = require("node:fs");
const duongDan = require("node:path");
const vm = require("node:vm");
function taoPhanTu() {
  const listeners = {};
  const attributes = {};
  return {
    listeners,
    children: [],
    dataset: {},
    value: "",
    textContent: "",
    hidden: false,
    classList: {
      add() {},
      toggle() {},
    },
    addEventListener(loai, callback) {
      listeners[loai] = callback;
    },
    append(...children) {
      this.children.push(...children);
    },
    replaceChildren(...children) {
      this.children = children;
    },
    setAttribute(khoa, giaTri) {
      attributes[khoa] = giaTri;
    },
    getAttribute(khoa) {
      return attributes[khoa];
    },
    removeAttribute(khoa) {
      delete attributes[khoa];
    },
    querySelectorAll() {
      return [];
    },
    contains() {
      return false;
    },
    focus() {},
    reportValidity() {
      return true;
    },
  };
}
function chuanBi(files, extra = {}) {
  const nodes = new Map();
  const o = (maSo) => {
    if (!nodes.has(maSo)) nodes.set(maSo, taoPhanTu());
    return nodes.get(maSo);
  };
  const nguCanh = vm.createContext({
    console,
    URLSearchParams,
    location: {},
    history: {
      replaceState() {},
    },
    sessionStorage: {
      getItem() {
        return null;
      },
      setItem() {},
      removeItem() {},
    },
    document: {
      getElementById: o,
      querySelector: o,
      createElement: taoPhanTu,
      addEventListener(loai, callback) {
        o("document").addEventListener(loai, callback);
      },
    },
    addEventListener(loai, callback) {
      o("window").addEventListener(loai, callback);
    },
    CineSnack: {
      dinhDangTien: String,
      gioSuat: String,
      gioHopLe: () => true,
    },
    ...extra,
  });
  nguCanh.window = nguCanh;
  for (const file of files)
    vm.runInContext(
      fs.readFileSync(
        duongDan.join(__dirname, "../../../src/main/resources/UI/assets/js", file),
        "utf8",
      ),
      nguCanh,
    );
  return {
    context: nguCanh,
    o,
  };
}
const taoHenPhanHoi = () => {
  let resolve, reject;
  const promise = new Promise((yes, no) => {
    resolve = yes;
    reject = no;
  });
  return {
    promise,
    resolve,
    reject,
  };
};
kiemThu(
  "booking shares generation across seat requests and selects Couple seats together",
  async () => {
    const requests = [];
    const { context: nguCanh, o } = chuanBi(
      ["booking/trang-thai-dat-ve.js", "booking/chon-ghe.js"],
      {
        CineSnackApi: {
          goi() {
            const yeuCau = taoHenPhanHoi();
            requests.push(yeuCau);
            return yeuCau.promise;
          },
        },
      },
    );
    const trangThai = nguCanh.CineSnackDatVe.taoTrangThai();
    const cacGhe = nguCanh.CineSnackDatVe.taoGhe({
      state: trangThai,
      o,
      loi() {},
      worker: false,
      viewOnly: false,
      capNhat() {},
    });
    const dau = cacGhe.chonSuat({
      id: 1,
    });
    const sau = cacGhe.chonSuat({
      id: 2,
    });
    const pair = [
      {
        id: 20,
        code: "A1",
        type: "COUPLE",
        partnerId: 21,
        available: true,
        price: 50000,
      },
      {
        id: 21,
        code: "A2",
        type: "COUPLE",
        partnerId: 20,
        available: true,
        price: 50000,
      },
    ];
    requests[1].resolve(pair);
    await sau;
    requests[0].resolve([
      {
        id: 10,
        code: "A1",
        available: true,
      },
    ]);
    await dau;
    kiemTra.equal(trangThai.g.maSuatChieu, 2);
    kiemTra.equal(trangThai.ghe, pair);
    kiemTra.equal(trangThai.dangTai, false);
    const nut = o("hang-ghe").children[0].children[1];
    nut.listeners.click();
    kiemTra.deepEqual(
      Array.from(trangThai.g.ghe, (s) => s.id),
      [20, 21],
    );
    nut.listeners.click();
    kiemTra.equal(trangThai.g.ghe.length, 0);
    trangThai.g.ghe = Array.from(
      {
        length: 9,
      },
      (_, maSo) => ({
        id: maSo,
      }),
    );
    nut.listeners.click();
    kiemTra.equal(trangThai.g.ghe.length, 9);
    kiemTra.equal(o("ghe-loi").textContent, "Tối đa 10 ghế mỗi đơn.");
  },
);
kiemThu("booking summary shows selected seats after local state rename", () => {
  const { context: nguCanh, o } = chuanBi(["booking/trang-thai-dat-ve.js"]);
  nguCanh.CineSnack.hienTomTat = () => {};
  nguCanh.CineSnack.tinhTien = () => ({
    tong: 50000,
  });
  const trangThai = nguCanh.CineSnackDatVe.taoTrangThai();
  trangThai.g.phim = {
    name: "Phim",
  };
  trangThai.g.ghe = [
    {
      id: 1,
    },
  ];
  trangThai.g.suat = {
    roomName: "Phòng 1",
  };
  trangThai.dangTai = false;
  o("chon-phim").value = "1";
  nguCanh.CineSnackDatVe.taoTomTat({
    state: trangThai,
    o,
    viewOnly: false,
  }).capNhat();
  kiemTra.equal(o("di-dong-so-ghe").textContent, "1 ghế đã chọn");
});
kiemThu(
  "checkout prevents concurrent submission and blocks retry after unknown network result",
  async () => {
    const phanHoi = taoHenPhanHoi();
    let calls = 0;
    const { context: nguCanh } = chuanBi(["checkout/xu-ly-thanh-toan.js"], {
      CineSnackApi: {
        goi() {
          calls++;
          return phanHoi.promise;
        },
      },
    });
    nguCanh.CineSnack.taoYeuCau = () => ({
      seatIds: [1],
    });
    const trangThai = {
      gui: false,
      previewing: false,
      khongRo: false,
      appliedCode: "",
    };
    const bieuMau = taoPhanTu(),
      nut = taoPhanTu(),
      thuDienTu = taoPhanTu(),
      loi = taoPhanTu();
    thuDienTu.value = "guest@example.com";
    const thanhToan = nguCanh.CineSnackThanhToan.taoThanhToan({
      state: trangThai,
      g: {},
      loi,
      form: bieuMau,
      nut,
      email: thuDienTu,
      voucher: taoPhanTu(),
      codeInput: taoPhanTu(),
      status: taoPhanTu(),
      openQr: taoPhanTu(),
      watchDeadline() {},
      hienQr() {},
    });
    thanhToan.ganSuKien();
    const dau = bieuMau.listeners.submit({
      preventDefault() {},
    });
    await bieuMau.listeners.submit({
      preventDefault() {},
    });
    kiemTra.equal(calls, 1);
    phanHoi.reject(new Error("Network error"));
    await dau;
    kiemTra.equal(trangThai.khongRo, true);
    kiemTra.equal(nut.disabled, true);
    kiemTra.equal(thuDienTu.readOnly, true);
    await bieuMau.listeners.submit({
      preventDefault() {},
    });
    kiemTra.equal(calls, 1);
  },
);
kiemThu("discount ignores a late preview when email invalidates its generation", async () => {
  const phanHoi = taoHenPhanHoi();
  const { context: nguCanh } = chuanBi(["checkout/uu-dai-thanh-toan.js"], {
    CineSnackApi: {
      goi: () => phanHoi.promise,
    },
  });
  nguCanh.CineSnack.tinhTien = () => ({
    tong: 100000,
  });
  const trangThai = {
    appliedCode: "",
    previewVersion: 0,
    previewing: false,
  };
  const thuDienTu = taoPhanTu(),
    apply = taoPhanTu(),
    codeInput = taoPhanTu(),
    status = taoPhanTu(),
    nut = taoPhanTu();
  codeInput.value = "SAVE";
  nguCanh.CineSnackThanhToan.taoUuDai({
    state: trangThai,
    g: {},
    nut,
    email: thuDienTu,
    voucher: taoPhanTu(),
    codeInput,
    apply,
    remove: taoPhanTu(),
    status,
    hienNutThanhToan() {},
    orderBody: () => ({}),
  });
  const pending = apply.listeners.click();
  thuDienTu.listeners.input();
  phanHoi.resolve({
    subtotal: 100000,
    discount: 10000,
    total: 90000,
  });
  await pending;
  kiemTra.equal(trangThai.appliedCode, "");
  kiemTra.equal(trangThai.previewing, false);
  kiemTra.equal(nut.disabled, false);
  kiemTra.equal(status.textContent, "Email đã thay đổi. Hãy áp dụng lại mã.");
});
kiemThu(
  "member preview uses server discount while keeping the order request contract",
  async () => {
    const yeuCau = [];
    const { context: nguCanh, o } = chuanBi(["checkout/uu-dai-thanh-toan.js"], {
      CineSnackApi: {
        goi: async (duongDan, tuyChon) => {
          yeuCau.push({
            duongDan,
            tuyChon,
          });
          return {
            subtotal: 100000,
            discount: 10000,
            total: 90000,
            nguonUuDai: "THANH_VIEN",
            hangThanhVien: "VANG",
          };
        },
      },
    });
    nguCanh.CineSnack.tinhTien = () => ({
      tong: 100000,
    });
    const trangThai = {
      user: {
        role: "KHACH_HANG",
      },
      appliedCode: "",
      previewVersion: 0,
      previewing: false,
    };
    const nut = taoPhanTu();
    const uuDai = nguCanh.CineSnackThanhToan.taoUuDai({
      state: trangThai,
      g: {},
      nut,
      email: taoPhanTu(),
      voucher: taoPhanTu(),
      codeInput: taoPhanTu(),
      apply: taoPhanTu(),
      remove: taoPhanTu(),
      status: taoPhanTu(),
      hienNutThanhToan() {},
      orderBody: (ma) => ({
        discountCode: ma,
      }),
    });
    await uuDai.lamMoiUuDaiThanhVien();
    kiemTra.equal(yeuCau.length, 1);
    kiemTra.equal(yeuCau[0].duongDan, "/api/discounts/preview");
    kiemTra.equal(yeuCau[0].tuyChon.body.discountCode, "");
    kiemTra.equal(o("#tom-tat-tong").textContent, "90000");
    kiemTra.match(o("#discount-source").textContent, /thành viên VANG/);
    kiemTra.equal(trangThai.previewing, false);
  },
);
kiemThu("member notifications show unread count and mark a message read", async () => {
  const khungTaiKhoan = taoPhanTu();
  const cacYeuCau = [];
  let daDoc = false;
  const taiLieu = {
    querySelector: () => khungTaiKhoan,
    querySelectorAll: (boChon) => (boChon === ".thao-tac-tai-khoan" ? [khungTaiKhoan] : []),
    createElement: () => taoPhanTu(),
    addEventListener() {},
  };
  const { context: nguCanh } = chuanBi(["dau-trang-tai-khoan.js"], {
    document: taiLieu,
    location: {
      pathname: "/html/index.html",
      search: "",
    },
    sessionStorage: {
      getItem: () => null,
      setItem() {},
    },
    setInterval() {},
    CineSnackApi: {
      taiKhoan: async () => ({
        role: "KHACH_HANG",
        email: "member@example.test",
      }),
      goi: async (duongDan, tuyChon) => {
        cacYeuCau.push({
          duongDan,
          tuyChon,
        });
        if (duongDan === "/api/membership/me")
          return {
            maHang: "VANG",
            phanTramGiam: 10,
            tongChiTieu: 500000,
          };
        if (duongDan.endsWith("/read")) {
          daDoc = true;
          return {};
        }
        return [
          {
            maGiamGia: "SAVE",
            tieuDe: "Khuyến mãi",
            daDoc,
            loaiGiam: "PHAN_TRAM",
            giaTri: 10,
            donToiThieu: 0,
            giamToiDa: null,
            ketThuc: "2026-12-31T23:59:59",
          },
        ];
      },
    },
    CineSnack: {
      dinhDangTien: String,
      dinhDangSuat: String,
    },
  });
  await nguCanh.CineSnackDauTrangTaiKhoan.khoiTao();
  await new Promise(setImmediate);
  const thongBao = khungTaiKhoan.children[1];
  const huyHieu = thongBao.children[0].children[0];
  kiemTra.equal(huyHieu.textContent, "1");
  const danhDau = thongBao.children[1].children[2].children[0].children[4];
  await danhDau.listeners.click();
  kiemTra.equal(huyHieu.hidden, true);
  kiemTra.equal(cacYeuCau.at(-2).duongDan, "/api/notifications/SAVE/read");
  kiemTra.equal(cacYeuCau.at(-2).tuyChon.method, "POST");
});
kiemThu("QR lifecycle refreshes on visible and stops deadline on pagehide", () => {
  let stopped = 0,
    refreshed = 0;
  const { context: nguCanh, o } = chuanBi(["checkout/hop-thoai-qr.js"], {
    CineSnackHanThanhToan: {
      start: () => ({
        stop() {
          stopped++;
        },
        refresh() {
          refreshed++;
        },
      }),
    },
  });
  const qr = nguCanh.CineSnackThanhToan.taoHopQr({
    state: {},
    g: {},
    loi: taoPhanTu(),
    email: taoPhanTu(),
    qrDialog: taoPhanTu(),
    openQr: taoPhanTu(),
    downloadQr: taoPhanTu(),
    qrStatus: taoPhanTu(),
  });
  qr.theoDoiHan("expiry", "server", 0);
  o("document").listeners.visibilitychange();
  o("window").listeners.pagehide();
  kiemTra.equal(refreshed, 1);
  kiemTra.equal(stopped, 1);
});
