const kiemThu = require("node:test");
const kiemTra = require("node:assert/strict");
const { chuanBi } = require("./helpers.cjs");
kiemThu("Admin lưu được giá bắp nước nguyên đồng, không bắt buộc bội số 1000", async (t) => {
  const ungDungTest = await chuanBi(t);
  const trang = await ungDungTest.trangMoi();
  const bapNuoc = {
    id: 1,
    kind: "COMBO",
    name: "Combo thử",
    price: 59000,
    status: "HOAT_DONG",
  };
  await trang.route("**/api/admin/snacks", (route) =>
    route.fulfill({
      json: [bapNuoc],
    }),
  );
  let saved;
  await trang.route("**/api/admin/snacks/combos/1", (route) => {
    saved = route.request().postDataJSON();
    return route.fulfill({
      json: {
        ...bapNuoc,
        ...saved,
      },
    });
  });
  await ungDungTest.dangNhap(trang, "admin@example.test", "admin.html");
  await trang.locator('[data-muc="bap"]').click();
  await trang
    .getByRole("button", {
      name: "Sửa Combo thử",
      exact: true,
    })
    .click();
  const gia = trang.getByRole("spinbutton", {
    name: "Giá Combo thử",
  });
  await gia.fill("59500");
  kiemTra.equal(await gia.evaluate((oNhap) => oNhap.checkValidity()), true);
  await trang.locator("#bap-list button[type=submit]").click();
  await trang
    .locator("#admin-status")
    .filter({
      hasText: "Đã cập nhật",
    })
    .waitFor();
  kiemTra.deepEqual(saved, {
    price: 59500,
    status: "HOAT_DONG",
  });
  kiemTra.deepEqual(ungDungTest.loi, []);
});
kiemThu("Admin thêm, sửa và xóa món lẻ cùng combo", async (t) => {
  const ungDungTest = await chuanBi(t);
  const trang = await ungDungTest.trangMoi();
  const cacBapNuoc = [];
  let nextId = 1;
  await trang.route("**/api/admin/snacks", (route) =>
    route.fulfill({
      json: cacBapNuoc,
    }),
  );
  await trang.route("**/api/admin/snacks/**", (route) => {
    const yeuCau = route.request();
    const parts = new URL(yeuCau.url()).pathname.split("/");
    const kind = parts[4] === "products" ? "PRODUCT" : "COMBO";
    if (yeuCau.method() === "POST") {
      const matHang = {
        id: nextId++,
        kind,
        ...yeuCau.postDataJSON(),
      };
      cacBapNuoc.push(matHang);
      return route.fulfill({
        status: 201,
        json: matHang,
      });
    }
    const maSo = Number(parts[5]);
    const viTri = cacBapNuoc.findIndex((matHang) => matHang.id === maSo && matHang.kind === kind);
    if (yeuCau.method() === "PUT") {
      Object.assign(cacBapNuoc[viTri], yeuCau.postDataJSON());
      return route.fulfill({
        json: cacBapNuoc[viTri],
      });
    }
    cacBapNuoc.splice(viTri, 1);
    return route.fulfill({
      status: 204,
      body: "",
    });
  });
  await ungDungTest.dangNhap(trang, "admin@example.test", "admin.html");
  await trang.locator('[data-muc="bap"]').click();
  const addSnack = trang.getByRole("button", {
    name: "Thêm món",
    exact: true,
  });
  kiemTra.equal(await trang.locator("#snack-create").isVisible(), false);
  await addSnack.click();
  kiemTra.equal(await addSnack.getAttribute("aria-expanded"), "true");
  await trang.locator('#snack-create [name="kind"]').selectOption("products");
  await trang.locator('#snack-create [name="name"]').fill("Bắp lớn");
  await trang.locator('#snack-create [name="productType"]').selectOption("BAP");
  await trang.locator('#snack-create [name="price"]').fill("35000");
  await trang.locator('#snack-create button[type="submit"]').click();
  await trang
    .getByRole("button", {
      name: "Sửa Bắp lớn",
      exact: true,
    })
    .click();
  await trang
    .getByRole("textbox", {
      name: "Tên Bắp lớn",
    })
    .waitFor();
  kiemTra.equal(cacBapNuoc[0].productType, "BAP");
  await trang
    .getByRole("textbox", {
      name: "Tên Bắp lớn",
    })
    .fill("Bắp bơ lớn");
  await trang.locator('#bap-list form button[type="submit"]').click();
  await trang
    .getByRole("button", {
      name: "Sửa Bắp bơ lớn",
      exact: true,
    })
    .click();
  await trang
    .getByRole("textbox", {
      name: "Tên Bắp bơ lớn",
    })
    .waitFor();
  kiemTra.equal(cacBapNuoc[0].name, "Bắp bơ lớn");
  trang.once("dialog", (hopThoai) => hopThoai.accept());
  await trang
    .getByRole("button", {
      name: "Xóa Bắp bơ lớn",
    })
    .click();
  await trang
    .getByRole("textbox", {
      name: "Tên Bắp bơ lớn",
    })
    .waitFor({
      state: "detached",
    });
  kiemTra.equal(cacBapNuoc.length, 0);
  await trang.locator('#snack-create [name="kind"]').selectOption("combos");
  await trang.locator('#snack-create [name="name"]').fill("Combo đôi");
  await trang.locator('#snack-create [name="price"]').fill("99000");
  await trang.locator('#snack-create button[type="submit"]').click();
  await trang
    .getByRole("button", {
      name: "Sửa Combo đôi",
      exact: true,
    })
    .click();
  await trang
    .getByRole("textbox", {
      name: "Tên Combo đôi",
    })
    .waitFor();
  kiemTra.equal(cacBapNuoc[0].kind, "COMBO");
  kiemTra.equal(cacBapNuoc[0].price, 99000);
  kiemTra.deepEqual(ungDungTest.loi, []);
});
kiemThu("Đơn đã thanh toán hiển thị đúng vé, trạng thái món và hóa đơn", async (t) => {
  const ungDungTest = await chuanBi(t);
  const trang = await ungDungTest.trangMoi();
  const chiTiet = {
    order: {
      id: 1,
      userId: null,
      code: "DHREVIEW",
      status: "DA_THANH_TOAN",
      total: 140000,
      email: "buyer@example.test",
      createdAt: "2026-11-05T10:00:00+07:00",
      expiresAt: null,
    },
    tickets: [
      {
        seatCode: "A1",
        code: "VE1",
        unitPrice: 80000,
        movieName: "Phim thử",
        roomName: "Phòng 1",
        startsAt: "2026-12-01T19:00:00+07:00",
      },
    ],
    snacks: [
      {
        name: "Bắp",
        quantity: 1,
        unitPrice: 30000,
        status: "CHO_NHAN",
      },
      {
        name: "Nước",
        quantity: 1,
        unitPrice: 30000,
        status: "DA_NHAN",
      },
    ],
  };
  await trang.route("**/api/guest/orders?*", (route) =>
    route.fulfill({
      json: [chiTiet.order],
    }),
  );
  await trang.route("**/api/guest/orders/DHREVIEW", (route) =>
    route.fulfill({
      json: chiTiet,
    }),
  );
  await trang.route("**/api/guest/orders/DHREVIEW/invoices", (route) =>
    route.fulfill({
      json: [
        {
          code: "HD1",
          type: "VE",
          total: 80000,
          issuedAt: chiTiet.tickets[0].startsAt,
          lines: [
            {
              quantity: 1,
              description: "Vé A1",
              unitPrice: 80000,
            },
          ],
        },
      ],
    }),
  );
  await ungDungTest.mo(trang, "orders.html?guest=1&code=DHREVIEW");
  await trang
    .locator("#hoa-don")
    .filter({
      hasText: "HD1",
    })
    .waitFor();
  await trang.locator(".ticket-codes summary").click();
  const text = await trang.locator("#chi-tiet-don").innerText();
  kiemTra.match(text, /Chờ nhận/);
  kiemTra.match(text, /Đã giao/);
  kiemTra.match(text, /VE1/);
  kiemTra.equal(
    await trang
      .getByRole("button", {
        name: "Xác nhận đã giao",
      })
      .count(),
    0,
  );
  kiemTra.deepEqual(ungDungTest.loi, []);
});
kiemThu("Nhân viên giao món một lần và thấy trạng thái đã giao sau khi tải lại", async (t) => {
  const ungDungTest = await chuanBi(t);
  const trang = await ungDungTest.trangMoi();
  const chiTiet = {
    order: {
      code: "DHGIAOMON",
      status: "DA_THANH_TOAN",
      total: 30000,
    },
    tickets: [],
    snacks: [
      {
        id: 7,
        name: "Bắp",
        quantity: 1,
        unitPrice: 30000,
        status: "CHO_NHAN",
      },
    ],
  };
  await trang.route("**/api/orders/DHGIAOMON", (route) =>
    route.fulfill({
      json: chiTiet,
    }),
  );
  await trang.route("**/api/orders/DHGIAOMON/invoices", (route) =>
    route.fulfill({
      json: [],
    }),
  );
  let deliveries = 0;
  await trang.route("**/api/admin/orders/DHGIAOMON/snacks/7/deliver", (route) => {
    kiemTra.equal(route.request().method(), "POST");
    deliveries++;
    chiTiet.snacks[0].status = "DA_NHAN";
    return route.fulfill({
      json: chiTiet,
    });
  });
  await ungDungTest.dangNhap(trang, "nhanvien@example.test", "admin.html?code=DHGIAOMON");
  await trang
    .getByRole("button", {
      name: "Xác nhận đã giao",
    })
    .click();
  await trang
    .getByRole("button", {
      name: "Xác nhận đã giao",
    })
    .waitFor({
      state: "detached",
    });
  await trang
    .locator("#don-chi-tiet")
    .filter({
      hasText: "Đã giao",
    })
    .waitFor();
  kiemTra.equal(deliveries, 1);
  kiemTra.equal(
    await trang
      .getByRole("button", {
        name: "Xác nhận đã giao",
      })
      .count(),
    0,
  );
  kiemTra.deepEqual(ungDungTest.loi, []);
});
