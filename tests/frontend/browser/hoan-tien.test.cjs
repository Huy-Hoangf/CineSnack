const thu = require("node:test");
const kt = require("node:assert/strict");
const { chuanBi } = require("./helpers.cjs");
for (const rieng of [true, false]) thu(
  rieng ? "Admin đối chiếu dịch vụ riêng, Staff không thấy chức năng"
        : "Hoàn toàn bộ đơn đã tính sẵn với một xác nhận và chứng từ",
  async (t) => {
    const ungDungTest = await chuanBi(t),
      trang = await ungDungTest.trangMoi();
    let daHoan = false,
      daTai = false,
      noiDung;
    const yeuCau = () => ({
      ma: 1,
      maDon: "DHREFUND",
      trangThai: daHoan ? "DA_HOAN_TIEN" : "CHO_XU_LY",
      doiSoatRieng: rieng,
      chuanBiLuc: rieng ? null : "2026-12-22 12:00:00",
      canHoan: 72000,
      lyDo: "Sự cố máy chiếu",
    });
    await trang.route("**/api/admin/refunds?*", (r) =>
      r.fulfill({
        json: [yeuCau()],
      }),
    );
    await trang.route(rieng ? "**/api/admin/refunds/1/prepare" : "**/api/admin/refunds/1", (r) =>
      r.fulfill({
        json: {
          yeuCau: yeuCau(),
          dichVu: [
            {
              loai: "VE",
              maDichVu: 11,
              thuTu: 1,
              giaGoc: 80000,
              tienGiam: 8000,
              soTienHoan: 72000,
            },
          ],
        },
      }),
    );
    await trang.route("**/api/admin/payment-evidence", (r) => {
      daTai = true;
      return r.fulfill({
        status: 201,
        json: {
          id: "123e4567-e89b-12d3-a456-426614174000",
        },
      });
    });
    await trang.route("**/api/admin/refunds/1/confirm", (r) => {
      kt.equal(daTai, true);
      noiDung = r.request().postDataJSON();
      daHoan = true;
      return r.fulfill({
        json: {
          yeuCau: yeuCau(),
          dichVu: [],
        },
      });
    });
    await ungDungTest.dangNhap(trang, "admin@example.test", "admin.html?muc=hoantien");
    await trang
      .getByRole("button", {
        name: rieng ? "Đối chiếu phạm vi hoàn" : "Xác nhận hoàn",
        exact: true,
      })
      .click();
    const hop = trang.locator("dialog[open]");
    if (rieng) await hop.getByText(/Chỉ hoàn các dòng bên dưới/).waitFor();
    await hop.getByLabel("Mã chứng từ hoàn tiền ngân hàng").fill("REF-BANK-001");
    await hop.locator('input[type="file"]').setInputFiles({
      name: "hoan.pdf",
      mimeType: "application/pdf",
      buffer: Buffer.from("%PDF-1.4\nTest"),
    });
    if (rieng) await hop.getByLabel("Ghi chú xác minh").fill("Đã kiểm tra giao dịch hoàn phần vé bị hủy");
    if (rieng) await hop.locator('input[name="reviewedScope"]').check();
    else kt.equal(await hop.locator('[type=checkbox]').count(), 1);
    await hop.locator('input[name="confirmed"]').check();
    await hop
      .getByRole("button", {
        name: "Ghi nhận đã hoàn tiền",
        exact: true,
      })
      .click();
    await trang
      .locator("#hoan-tien-danh-sach")
      .getByText("Đã hoàn tiền", {
        exact: true,
      })
      .waitFor();
    kt.equal(noiDung.amount, 72000);
    kt.equal(noiDung.reviewedScope, true);
    kt.equal(noiDung.confirmed, true);
    const nhanVien = await ungDungTest.trangMoi();
    await ungDungTest.dangNhap(nhanVien, "nhanvien@example.test", "admin.html?muc=hoantien");
    kt.equal(await nhanVien.locator("#muc-hoantien").isVisible(), false);
    kt.deepEqual(ungDungTest.loi, []);
  },
);
