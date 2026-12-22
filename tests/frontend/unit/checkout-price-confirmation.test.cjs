const kiemThu = require("node:test");
const kiemTra = require("node:assert/strict");
const vm = require("node:vm");
const fs = require("node:fs");
const duongDan = require("node:path");
for (const accepted of [false, true, "HUY", "DA_THANH_TOAN"])
  kiemThu(`server price change requires confirmation before QR: ${accepted}`, async () => {
    const nodes = new Map(),
      storage = new Map(),
      prompts = [],
      qr = [];
    const node = () => ({
      value: "",
      textContent: "",
      addEventListener(ten, fn) {
        this[ten] = fn;
      },
      setAttribute() {},
      removeAttribute() {},
    });
    const get = (maSo) => {
      if (!nodes.has(maSo)) nodes.set(maSo, node());
      return nodes.get(maSo);
    };
    const trangThai = {
      tongXemTruoc: 100000,
    };
    const bieuMau = node(),
      thuDienTu = node(),
      nut = node(),
      loi = node();
    thuDienTu.value = "test@example.test";
    let posts = 0;
    const nguCanh = vm.createContext({
      console,
      confirm: (message) => {
        prompts.push(message);
        return accepted;
      },
      sessionStorage: {
        getItem: (k) => storage.get(k) || null,
        setItem: (k, v) => storage.set(k, v),
        removeItem: (k) => storage.delete(k),
      },
      document: {
        querySelector: get,
      },
      history: {
        replaceState() {},
      },
      location: {},
      CineSnack: {
        gioHopLe: () => true,
        taoYeuCau: () => ({
          email: thuDienTu.value,
        }),
        dinhDangTien: String,
      },
      CineSnackApi: {
        goi: async () => {
          posts++;
          return {
            code: "DHONE",
            total: 110000,
            discount: 0,
            status: typeof accepted === "string" ? accepted : "CHO_THANH_TOAN",
          };
        },
      },
    });
    nguCanh.window = nguCanh;
    vm.runInContext(
      fs.readFileSync(
        duongDan.join(
          __dirname,
          "../../../src/main/resources/UI/assets/js/checkout/xu-ly-thanh-toan.js",
        ),
        "utf8",
      ),
      nguCanh,
    );
    nguCanh.CineSnackThanhToan.taoThanhToan({
      state: trangThai,
      g: {},
      loi: loi,
      form: bieuMau,
      nut: nut,
      email: thuDienTu,
      voucher: node(),
      codeInput: node(),
      status: node(),
      openQr: node(),
      watchDeadline() {},
      hienQr: async (ma) => qr.push(ma),
    }).ganSuKien();
    await bieuMau.submit({
      preventDefault() {},
    });
    if (typeof accepted === "string") {
      kiemTra.deepEqual(qr, []);
      kiemTra.equal(prompts.length, 0);
      kiemTra.match(nguCanh.location.href, /DHONE/);
      kiemTra.equal(posts, 1);
      return;
    }
    kiemTra.equal(prompts.length, 1);
    kiemTra.match(prompts[0], /100000.*110000/);
    kiemTra.equal(trangThai.maDaTao, "DHONE");
    kiemTra.deepEqual(qr, accepted ? ["DHONE"] : []);
    if (!accepted) {
      kiemTra.match(loi.textContent, /DHONE/);
      kiemTra.ok(storage.get("cinesnack-checkout-request"));
      await bieuMau.submit({
        preventDefault() {},
      });
      kiemTra.match(nguCanh.location.href, /DHONE/);
    }
    kiemTra.equal(posts, 1);
  });
