const thu = require("node:test");
const kt = require("node:assert/strict");
const { chuanBi } = require("./helpers.cjs");

thu("Admin sửa thành phần combo và mở lại thấy số lượng đã lưu", async t => {
  const app = await chuanBi(t), trang = await app.trangMoi();
  const cacMon = [{ id: 1, kind: "PRODUCT", name: "Bắp kiểm thử", productType: "BAP", price: 30000, status: "HOAT_DONG" },
    { id: 2, kind: "COMBO", name: "Combo kiểm thử", price: 50000, status: "NGUNG_HOAT_DONG" }];
  let cacPhan = [{ productId: 1, name: "Bắp kiểm thử", quantity: 2, status: "HOAT_DONG" }];
  await trang.route("**/api/admin/snacks", r => r.fulfill({ json: cacMon }));
  await trang.route("**/api/admin/snacks/combos/2/components", r => {
    if (r.request().method() === "PUT") cacPhan = r.request().postDataJSON().map(p => ({ ...p, name: "Bắp kiểm thử", status: "HOAT_DONG" }));
    return r.fulfill({ json: cacPhan });
  });
  await app.dangNhap(trang, "admin@example.test", "admin.html?muc=bap");
  await trang.getByRole("button", { name: "Thành phần Combo kiểm thử", exact: true }).click();
  const hop = trang.getByRole("dialog", { name: "Thành phần Combo kiểm thử" });
  await hop.getByLabel("Số lượng thành phần").fill("3");
  await hop.getByRole("button", { name: "Lưu thành phần", exact: true }).click();
  await hop.waitFor({ state: "detached" });
  kt.equal(cacPhan[0].quantity, 3);
  await trang.getByRole("button", { name: "Thành phần Combo kiểm thử", exact: true }).click();
  kt.equal(await trang.getByLabel("Số lượng thành phần").inputValue(), "3");
  await trang.getByRole("dialog").getByRole("button", { name: "Đóng", exact: true }).click();
  kt.deepEqual(app.loi, []);
});

thu("Nhật ký hiển thị bằng văn bản và menu hoàn tiền, nhật ký chỉ dành Admin", async t => {
  const app = await chuanBi(t), trang = await app.trangMoi();
  await trang.route("**/api/admin/audit-log?*", r => r.fulfill({ json: [{ ma: 1, nguoiThucHien: 2, thoiDiem: "2026-12-17T10:00:00", hanhDong: "XAC_NHAN_HOAN_TIEN", loaiDoiTuong: "DON_HANG", maDoiTuong: "DH001", noiDung: '<img src=x onerror="throw Error(1)">' }] }));
  await app.dangNhap(trang, "admin@example.test", "admin.html?muc=nhatky");
  await trang.locator("#nhat-ky-danh-sach").getByText(/<img src=x/).waitFor();
  kt.equal(await trang.locator("#nhat-ky-danh-sach img").count(), 0);
  kt.equal(await trang.locator('[data-muc="hoantien"]').count(), 1);
  const nhanVien = await app.trangMoi();
  await app.dangNhap(nhanVien, "nhanvien@example.test", "admin.html?muc=nhatky");
  kt.equal(await nhanVien.locator('[data-muc="nhatky"]').count(), 0);
  kt.equal(await nhanVien.locator('[data-muc="hoantien"]').count(), 0);
  kt.deepEqual(app.loi, []);
});

thu("Báo cáo vận hành phân biệt ghế giữ, đã bán và sức chứa chưa xác định trên điện thoại", async t => {
  const app = await chuanBi(t), trang = await app.trangMoi();
  await trang.setViewportSize({ width: 390, height: 844 });
  await trang.route("**/api/admin/reports/operations?*", r => r.fulfill({ json: {
    lapDay: [{ loai: "SUAT", ma: 1, ten: "Phim kiểm thử", soSuat: 1, sucChua: 2, daBan: 1, dangGiu: 1, conTrong: 1, tyLe: 50, suatThieuSnapshot: 0 },
      { loai: "SUAT", ma: 2, ten: "Suất cũ", soSuat: 1, sucChua: null, daBan: 1, dangGiu: 0, conTrong: null, tyLe: null, suatThieuSnapshot: 1 }],
    phimBanChay: [{ ma: 1, ten: "Phim kiểm thử", soVe: 1, soSuat: 1, doanhThuTruocGiam: 80000, tienVeSauGiam: 72000, tyLeLapDay: 50 }],
  } }));
  await app.dangNhap(trang, "admin@example.test", "admin.html?muc=baocao");
  await trang.locator("#van-hanh-result").getByText("Theo suất", { exact: true }).click();
  await trang.locator("#van-hanh-result").getByText("50%", { exact: true }).first().waitFor();
  kt.ok(await trang.locator("#van-hanh-result").getByText("Chưa xác định", { exact: true }).count() >= 3);
  await trang.locator("#van-hanh-result").getByText("Phim bán chạy", { exact: true }).click();
  kt.match(await trang.locator("#van-hanh-result").innerText(), /72\.000/);
  kt.equal(await trang.evaluate(() => document.documentElement.scrollWidth <= innerWidth), true);
  kt.deepEqual(app.loi, []);
});

thu("Đối soát giữ chính xác số tiền vượt giới hạn số nguyên JavaScript", async t => {
  const app = await chuanBi(t), trang = await app.trangMoi();
  let daXuLy;
  const soTien = "9007199254740993";
  await trang.route("**/api/admin/sepay-review?*", r => r.fulfill({ json: [{ transactionId: "123", orderCode: "KHONG_XAC_DINH", amount: Number(soTien), amountExact: soTien, expectedAmount: null, difference: null, reason: "KHONG_TIM_THAY_DON", status: daXuLy ? "DA_HOAN_TIEN" : "CHO_XU_LY", receivedAt: "2026-12-17T10:00:00" }] }));
  await trang.route("**/api/admin/payment-evidence", r => r.fulfill({ status: 201, json: { id: "123e4567-e89b-12d3-a456-426614174000" } }));
  await trang.route("**/api/admin/sepay-review/123", r => { daXuLy = r.request().postDataJSON(); return r.fulfill({ status: 204 }); });
  await app.dangNhap(trang, "admin@example.test", "admin.html?muc=doisoat");
  await trang.locator("#doi-soat-danh-sach")
    .getByText("9.007.199.254.740.993", { exact: false })
    .waitFor({ state: "visible", timeout: 10000 });
  kt.match(await trang.locator("#doi-soat-danh-sach").innerText(), /9\.007\.199\.254\.740\.993/);
  await trang.getByRole("button", { name: "Ghi nhận kết quả", exact: true }).click();
  const hop = trang.locator("#doi-soat-hop");
  await hop.locator('[name="status"]').selectOption("DA_HOAN_TIEN");
  await hop.locator('[name="note"]').fill("Đã xác minh chứng từ giao dịch số tiền lớn");
  await hop.locator('[name="amount"]').fill(soTien);
  await hop.locator('[name="reference"]').fill("REF-EXACT");
  await hop.locator('input[type="file"]').setInputFiles({ name: "hoan.pdf", mimeType: "application/pdf", buffer: Buffer.from("%PDF-1.4\nTest") });
  await hop.locator('[name="confirmed"]').check();
  await hop.getByRole("button", { name: "Ghi nhận", exact: true }).click();
  await hop.waitFor({ state: "hidden" });
  kt.equal(daXuLy.amount, soTien);
  kt.deepEqual(app.loi, []);
});
