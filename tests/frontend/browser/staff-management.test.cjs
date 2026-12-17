const kiemThu = require("node:test");
const kiemTra = require("node:assert/strict");
const { chuanBi } = require("./helpers.cjs");
kiemThu("admin searches/pages staff, edits a name, locks and views the audit", async (t) => {
  const ungDungTest = await chuanBi(t),
    trang = await ungDungTest.trangMoi();
  trang.setDefaultTimeout(5000);
  const nhanVien = Array.from(
    {
      length: 21,
    },
    (_, i) => ({
      id: i + 10,
      name: "Nhân viên " + (i + 1),
      email: `staff${i}@example.test`,
      role: "NHAN_VIEN",
      status: "HOAT_DONG",
    }),
  );
  const journal = [];
  await trang.route("**/api/admin/staff**", async (route) => {
    const duongDan = new URL(route.request().url());
    const match = duongDan.pathname.match(/\/staff\/(\d+)\/(name|status|history)$/);
    if (match) {
      const person = nhanVien.find((s) => s.id === Number(match[1]));
      if (match[2] === "history")
        return route.fulfill({
          json: journal,
        });
      const noiDung = route.request().postDataJSON();
      const action = match[2] === "name" ? "SUA_TEN" : "KHOA";
      const giaTri = match[2] === "name" ? noiDung.name : noiDung.status;
      journal.unshift({
        id: journal.length + 1,
        adminId: 1,
        action,
        oldValue: person[match[2]],
        newValue: giaTri,
        createdAt: "2026-12-11T10:00:00+07:00",
      });
      person[match[2]] = giaTri;
      return route.fulfill({
        json: person,
      });
    }
    const q = duongDan.searchParams.get("q") || "",
      viTri = Number(duongDan.searchParams.get("page") || 0),
      kichThuoc = Number(duongDan.searchParams.get("size") || 20);
    return route.fulfill({
      json: nhanVien
        .filter((s) => s.name.includes(q) || s.email.includes(q))
        .slice(viTri * kichThuoc, (viTri + 1) * kichThuoc),
    });
  });
  await ungDungTest.dangNhap(trang, "admin@example.test", "admin.html");
  await trang.locator('[data-muc="nhanvien"]').click();
  await trang.locator("#nhanvien-list article").first().waitFor();
  kiemTra.equal(await trang.locator("#nhanvien-list article").count(), 20);
  await trang.locator("#nhanvien-next").click();
  await trang
    .locator("#nhanvien-list")
    .getByText("Nhân viên 21", {
      exact: true,
    })
    .waitFor();
  kiemTra.equal(await trang.locator("#nhanvien-list article").count(), 1);
  await trang.locator("#nhanvien-q").fill("staff0@example.test");
  await trang.locator("#nhanvien-search button[type=submit]").click();
  const dong = trang.locator("#nhanvien-list article").first();
  await dong
    .getByText("Nhân viên 1", {
      exact: true,
    })
    .waitFor();
  await dong
    .getByRole("button", {
      name: "Sửa họ tên",
      exact: true,
    })
    .click();
  await dong.getByLabel("Họ tên mới").fill("Tên mới");
  await dong
    .getByRole("button", {
      name: "Lưu họ tên",
    })
    .click();
  await dong
    .getByText("Tên mới", {
      exact: true,
    })
    .waitFor();
  trang.once("dialog", (hopThoai) => hopThoai.accept());
  await dong
    .getByRole("button", {
      name: "Khóa tài khoản",
      exact: true,
    })
    .click();
  await dong
    .getByRole("button", {
      name: "Mở khóa",
      exact: true,
    })
    .waitFor();
  await dong
    .getByRole("button", {
      name: "Nhật ký",
      exact: true,
    })
    .click();
  await dong.getByText(/Khóa tài khoản.*Hoạt động.*Đã khóa/).waitFor();
  kiemTra.equal(journal.length, 2);
  for (const width of [1440, 1024, 390]) {
    await trang.setViewportSize({
      width,
      height: 900,
    });
    kiemTra.ok(
      await trang.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth + 1),
      `staff layout fits ${width}px`,
    );
  }
  kiemTra.deepEqual(ungDungTest.loi, []);
});
