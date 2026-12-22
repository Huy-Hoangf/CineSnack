const kiemThu = require("node:test");
const kiemTra = require("node:assert/strict");
const vm = require("node:vm");
const fs = require("node:fs");
const duongDan = require("node:path");
kiemThu(
  "reload after lost response keeps checkout request id; changed pending cart requires confirmation",
  async () => {
    const storage = new Map(),
      requests = [];
    const nguon = fs.readFileSync(
      duongDan.join(
        __dirname,
        "../../../src/main/resources/UI/assets/js/checkout/xu-ly-thanh-toan.js",
      ),
      "utf8",
    );
    async function submit(soLuong, approve = true) {
      const bieuMau = {
        addEventListener(ten, callback) {
          this[ten] = callback;
        },
      };
      const node = () => ({
        value: "",
        setAttribute() {},
        removeAttribute() {},
      });
      const thuDienTu = node();
      thuDienTu.value = "guest@example.test";
      const nguCanh = vm.createContext({
        console,
        confirm: () => approve,
        sessionStorage: {
          getItem: (k) => storage.get(k) || null,
          setItem: (k, v) => storage.set(k, v),
          removeItem: (k) => storage.delete(k),
        },
        CineSnack: {
          gioHopLe: () => true,
          taoYeuCau: () => ({
            email: thuDienTu.value,
            seatIds: [],
            snacks: [
              {
                productId: 1,
                quantity: soLuong,
              },
            ],
            combos: [],
          }),
        },
        CineSnackApi: {
          goi: async (url, tuyChon) => {
            requests.push(tuyChon.body);
            throw new Error("Lost response");
          },
        },
      });
      nguCanh.window = nguCanh;
      vm.runInContext(nguon, nguCanh);
      nguCanh.CineSnackThanhToan.taoThanhToan({
        state: {},
        g: {},
        loi: node(),
        form: bieuMau,
        nut: node(),
        email: thuDienTu,
        voucher: node(),
        codeInput: node(),
        status: node(),
        openQr: node(),
      }).ganSuKien();
      await bieuMau.submit({
        preventDefault() {},
      });
    }
    await submit(1);
    await submit(1);
    kiemTra.ok(requests[0].requestId);
    kiemTra.equal(requests[0].requestId, requests[1].requestId);
    await submit(2, false);
    kiemTra.equal(requests.length, 2);
    await submit(2, true);
    kiemTra.equal(requests.length, 3);
    kiemTra.notEqual(requests[2].requestId, requests[0].requestId);
  },
);
