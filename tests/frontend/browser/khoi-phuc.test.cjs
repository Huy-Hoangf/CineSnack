const thu = require("node:test");
const kt = require("node:assert/strict");
const { chuanBi } = require("./helpers.cjs");
thu("Khôi phục khách gửi mã đơn và email, thông báo không tiết lộ kết quả tra cứu", async (t) => {
  const ungDungTest = await chuanBi(t),
    trang = await ungDungTest.trangMoi();
  let noiDung;
  await trang.route("**/api/recovery/guest", (r) => {
    noiDung = r.request().postDataJSON();
    return r.fulfill({
      status: 202,
      json: {
        message: "Nếu thông tin phù hợp, liên kết xác minh sẽ được gửi tới email của bạn.",
      },
    });
  });
  await trang.goto(ungDungTest.goc + "khoi-phuc.html?loai=DON_KHACH");
  await trang.getByLabel("Email đã sử dụng").fill("guest@example.test");
  await trang
    .getByLabel("Mã đơn", {
      exact: true,
    })
    .fill("DH001");
  await trang
    .getByRole("button", {
      name: "Gửi liên kết xác minh",
    })
    .click();
  await trang
    .getByRole("status")
    .getByText(/Nếu thông tin phù hợp/)
    .waitFor();
  kt.deepEqual(noiDung, {
    email: "guest@example.test",
    orderCode: "DH001",
  });
  kt.deepEqual(ungDungTest.loi, []);
});
thu("Đặt lại mật khẩu giữ token trong bộ nhớ, xóa fragment và kiểm tra xác nhận", async (t) => {
  const ungDungTest = await chuanBi(t),
    trang = await ungDungTest.trangMoi();
  const token = "a".repeat(43);
  let noiDung;
  await trang.route("**/api/recovery/password/confirm", (r) => {
    noiDung = r.request().postDataJSON();
    return r.fulfill({
      status: 204,
    });
  });
  await trang.goto(ungDungTest.goc + "khoi-phuc.html#loai=MAT_KHAU&token=" + token);
  await trang
    .getByLabel("Mật khẩu mới", {
      exact: true,
    })
    .fill("MatKhauMoi123");
  await trang.getByLabel("Nhập lại mật khẩu mới").fill("KhongTrung123");
  await trang
    .getByRole("button", {
      name: "Lưu mật khẩu mới",
    })
    .click();
  await trang
    .getByRole("status")
    .getByText(/phải trùng khớp/)
    .waitFor();
  kt.equal(noiDung, undefined);
  await trang.getByLabel("Nhập lại mật khẩu mới").fill("MatKhauMoi123");
  await trang
    .getByRole("button", {
      name: "Lưu mật khẩu mới",
    })
    .click();
  await trang
    .getByRole("status")
    .getByText(/Đã đặt lại mật khẩu/)
    .waitFor();
  kt.equal(new URL(trang.url()).hash, "");
  kt.equal(noiDung.token, token);
  kt.equal(noiDung.password, "MatKhauMoi123");
  kt.deepEqual(ungDungTest.loi, []);
});
