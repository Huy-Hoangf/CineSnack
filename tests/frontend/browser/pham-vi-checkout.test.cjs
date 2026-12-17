const kiemThu = require("node:test");
const kiemTra = require("node:assert/strict");
const { chuanBi } = require("./helpers.cjs");

kiemThu("Mất phiên sau khi checkout mất phản hồi không tự tạo thêm đơn", async nguCanh => {
  const ungDung = await chuanBi(nguCanh), trang = await ungDung.trangMoi();
  let phamVi = "phien-dau", soLanGui = 0;
  await trang.route("**/api/csrf", async tuyen => {
    const phanHoi = await tuyen.fetch(), duLieu = await phanHoi.json();
    await tuyen.fulfill({ response: phanHoi, json: { ...duLieu, checkoutScope: phamVi } });
  });
  await ungDung.mo(trang, "index.html");
  await trang.evaluate(() => sessionStorage.setItem("cinesnack-gio-v2", JSON.stringify({ version: 2, maSuatChieu: null, phim: null, suat: null, ghe: [], combos: [], snacks: [{ productId: 31, name: "Nước", quantity: 1, unitPrice: 30000 }] })));
  await trang.route("**/api/guest/orders", async tuyen => { if (tuyen.request().method() === "POST") { soLanGui++; await tuyen.abort(); } else await tuyen.continue(); });
  await ungDung.mo(trang, "checkout.html");
  await trang.locator("#khach-email").fill("guest@example.test");
  await trang.locator("#mau-dong-y").check();
  await trang.locator("#thanh-toan-bieu-mau button[type=submit]").click();
  await trang.getByText(/Mất kết nối/).first().waitFor();
  const khoaCu = await trang.evaluate(() => JSON.parse(sessionStorage.getItem("cinesnack-checkout-request")).maYeuCau);
  phamVi = "phien-sau";
  await trang.reload();
  await trang.locator("#khach-email").fill("guest@example.test");
  await trang.locator("#mau-dong-y").check();
  await trang.locator("#thanh-toan-bieu-mau button[type=submit]").click();
  await trang.getByText(/Phiên giữ đơn đã thay đổi/).first().waitFor();
  kiemTra.equal(soLanGui, 1);
  kiemTra.equal(await trang.evaluate(() => JSON.parse(sessionStorage.getItem("cinesnack-checkout-request")).maYeuCau), khoaCu);
  kiemTra.deepEqual(ungDung.loi, []);
});

kiemThu("Xác minh email khôi phục chỉ cập nhật phạm vi cho đúng mã checkout cũ", async nguCanh => {
  const ungDung = await chuanBi(nguCanh), trang = await ungDung.trangMoi();
  await ungDung.mo(trang, "index.html");
  await trang.evaluate(() => sessionStorage.setItem("cinesnack-checkout-request", JSON.stringify({ phamVi: "GUEST", phamViCheckout: "cu", maYeuCau: "khoa-da-xac-minh", noiDung: "giu-nguyen" })));
  await trang.route("**/api/recovery/guest/confirm", tuyen => tuyen.fulfill({ json: { orderCode: "DHREC", requestId: "khoa-da-xac-minh", checkoutScope: "phien-da-xac-minh" } }));
  await trang.goto(ungDung.goc + "khoi-phuc.html#loai=DON_KHACH&token=" + "a".repeat(43));
  await trang.getByRole("button", { name: "Xác minh và xem đơn", exact: true }).click();
  await trang.waitForURL("**/orders.html?code=DHREC");
  const daLuu = await trang.evaluate(() => JSON.parse(sessionStorage.getItem("cinesnack-checkout-request")));
  kiemTra.equal(daLuu.phamViCheckout, "phien-da-xac-minh");
  kiemTra.equal(daLuu.maYeuCau, "khoa-da-xac-minh");
  kiemTra.equal(daLuu.noiDung, "giu-nguyen");
  kiemTra.deepEqual(ungDung.loi, []);
});
