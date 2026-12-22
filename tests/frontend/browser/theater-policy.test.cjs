const kiemThu = require("node:test");
const kiemTra = require("node:assert/strict");
const { chuanBi, chupNeuYeuCau } = require("./helpers.cjs");
const initialPrices = {
  weekdayRegular: 70000,
  weekdayVip: 90000,
  weekendRegular: 100000,
  weekendVip: 130000,
};
async function routeSettings(trang) {
  let prices = {
      ...initialPrices,
    },
    settings = {
      lateCheckInMinutes: null,
    };
  const requests = [];
  await trang.route("**/api/admin/rooms/1/pricing", async (route) => {
    if (route.request().method() === "PUT") {
      prices = route.request().postDataJSON();
      requests.push(["prices", prices]);
    }
    await route.fulfill({
      json: prices,
    });
  });
  await trang.route("**/api/admin/theater-policy", async (route) => {
    if (route.request().method() === "PUT") {
      settings = route.request().postDataJSON();
      requests.push(["settings", settings]);
    }
    await route.fulfill({
      json: settings,
    });
  });
  await trang.route("**/api/admin/rooms/management?*", (route) =>
    route.fulfill({
      json: [
        {
          id: 1,
          name: "Phòng 01",
          type: "2D",
          status: "HOAT_DONG",
          seatCount: 0,
        },
      ],
    }),
  );
  await trang.route("**/api/admin/rooms/1/seats", (route) =>
    route.fulfill({
      json: [],
    }),
  );
  return requests;
}
kiemThu(
  "admin saves room six prices and nullable global late cutoff on desktop and mobile",
  async (t) => {
    const ungDungTest = await chuanBi(t),
      trang = await ungDungTest.trangMoi(),
      requests = await routeSettings(trang);
    await ungDungTest.dangNhap(trang, "admin@example.test", "theater.html");
    await trang
      .getByRole("button", {
        name: "Bảng giá",
        exact: true,
      })
      .click();
    const bieuMau = trang.locator("#room-pricing-form");
    kiemTra.equal(await bieuMau.locator("[name=weekdayCouple]").inputValue(), "180000");
    await bieuMau.locator("[name=weekdayCouple]").fill("150000");
    await bieuMau.locator("[name=weekendCouple]").fill("220000");
    await bieuMau.locator("[name=weekdayRegular]").fill("75000");
    await bieuMau
      .getByRole("button", {
        name: "Lưu bảng giá",
      })
      .click();
    await trang
      .locator("#room-pricing-status")
      .filter({
        hasText: "Đã lưu",
      })
      .waitFor();
    kiemTra.deepEqual(requests[0], [
      "prices",
      {
        ...initialPrices,
        weekdayRegular: 75000, weekdayCouple: 150000, weekendCouple: 220000,
      },
    ]);
    const policy = trang.locator("#theater-policy-form");
    await policy.locator("[name=lateCheckInMinutes]").fill("15");
    await policy
      .getByRole("button", {
        name: "Lưu chính sách soát vé",
      })
      .click();
    await trang
      .locator("#theater-policy-status")
      .filter({
        hasText: "Đã lưu",
      })
      .waitFor();
    kiemTra.deepEqual(requests[1], [
      "settings",
      {
        lateCheckInMinutes: 15,
      },
    ]);
    await chupNeuYeuCau(trang, "policies-desktop.png", {
      fullPage: true,
    });
    await trang.setViewportSize({
      width: 390,
      height: 844,
    });
    await policy.locator("[name=lateCheckInMinutes]").fill("");
    await policy
      .getByRole("button", {
        name: "Lưu chính sách soát vé",
      })
      .click();
    await trang.waitForFunction(() =>
      document.querySelector("#theater-policy-status").textContent.includes("Đã lưu"),
    );
    kiemTra.deepEqual(requests.at(-1), [
      "settings",
      {
        lateCheckInMinutes: null,
      },
    ]);
    kiemTra.equal(
      await trang.evaluate(() => document.documentElement.scrollWidth <= innerWidth),
      true,
    );
    await chupNeuYeuCau(trang, "policies-mobile.png", {
      fullPage: true,
    });
    kiemTra.deepEqual(ungDungTest.loi, []);
  },
);
kiemThu("POLICY show sends no manual price and restores persisted mode when edited", async (t) => {
  const ungDungTest = await chuanBi(t),
    trang = await ungDungTest.trangMoi();
  ungDungTest.catalog.showTime.pricingMode = "POLICY";
  let saved;
  await trang.route("**/api/admin/showtimes/101", async (route) => {
    saved = route.request().postDataJSON();
    await route.fulfill({
      json: {
        ...ungDungTest.catalog.showTime,
        ...saved,
      },
    });
  });
  await ungDungTest.dangNhap(trang, "admin@example.test", "admin.html");
  await trang.locator("[data-muc=suat]").click();
  await trang
    .getByRole("button", {
      name: "Danh sách",
      exact: true,
    })
    .click();
  await trang
    .getByRole("button", {
      name: "Sửa",
      exact: true,
    })
    .first()
    .click();
  await trang.locator("#suat-hop[open]").waitFor();
  const bieuMau = trang.locator("#suat-form");
  kiemTra.equal(await bieuMau.locator("[name=pricingMode]").inputValue(), "POLICY");
  kiemTra.equal(await bieuMau.locator("[name=price]").isDisabled(), true);
  kiemTra.equal(await bieuMau.locator("[name=couplePrice]").isDisabled(), true);
  await bieuMau
    .getByRole("button", {
      name: "Lưu suất chiếu",
    })
    .click();
  await trang.locator("#suat-hop").waitFor({
    state: "hidden",
  });
  kiemTra.equal(saved.pricingMode, "POLICY");
  kiemTra.equal(saved.price, undefined);
  kiemTra.equal(saved.vipSurcharge, undefined);
  kiemTra.equal(saved.couplePrice, undefined);
  kiemTra.deepEqual(ungDungTest.loi, []);
});
kiemThu("staff cannot see or request admin policy forms", async (t) => {
  const ungDungTest = await chuanBi(t),
    trang = await ungDungTest.trangMoi();
  const requests = [];
  trang.on("request", (r) => {
    if (r.url().includes("theater-policy") || r.url().endsWith("/pricing")) requests.push(r.url());
  });
  await ungDungTest.dangNhap(trang, "nhanvien@example.test", "theater.html");
  kiemTra.equal(await trang.locator("#theater-policy-panel").isVisible(), false);
  kiemTra.equal(await trang.locator("#room-pricing-panel").isVisible(), false);
  kiemTra.deepEqual(requests, []);
  kiemTra.deepEqual(ungDungTest.loi, []);
});
kiemThu("late room save and load cannot change the newly selected room form", async (t) => {
  const ungDungTest = await chuanBi(t),
    trang = await ungDungTest.trangMoi();
  await routeSettings(trang);
  await trang.route("**/api/admin/rooms/management?*", (route) =>
    route.fulfill({
      json: [1, 2].map((maSo) => ({
        id: maSo,
        name: `Phòng 0${maSo}`,
        type: "2D",
        status: "HOAT_DONG",
        seatCount: 0,
      })),
    }),
  );
  let finishSave, finishLoad, saveStarted, loadStarted;
  let delayRoomOneLoad = false,
    delayRoomTwoLoad = true,
    finishOldLoad,
    oldLoadStarted;
  const oldLoadReady = new Promise((resolve) => {
    oldLoadStarted = resolve;
  });
  const saveReady = new Promise((resolve) => {
    saveStarted = resolve;
  });
  const loadReady = new Promise((resolve) => {
    loadStarted = resolve;
  });
  await trang.route("**/api/admin/rooms/1/pricing", async (route) => {
    if (route.request().method() === "PUT") {
      saveStarted();
      await new Promise((resolve) => {
        finishSave = resolve;
      });
    } else if (delayRoomOneLoad) {
      oldLoadStarted();
      await new Promise((resolve) => {
        finishOldLoad = resolve;
      });
    }
    await route.fulfill({
      json: initialPrices,
    });
  });
  await trang.route("**/api/admin/rooms/2/pricing", async (route) => {
    if (delayRoomTwoLoad) {
      loadStarted();
      await new Promise((resolve) => {
        finishLoad = resolve;
      });
    }
    await route.fulfill({
      json: {
        ...initialPrices,
        weekdayRegular: 80000,
      },
    });
  });
  await ungDungTest.dangNhap(trang, "admin@example.test", "theater.html");
  const prices = trang.locator("#room-pricing-form"),
    luu = prices.getByRole("button", {
      name: "Lưu bảng giá",
    });
  await trang
    .getByRole("button", {
      name: "Bảng giá",
      exact: true,
    })
    .nth(0)
    .click();
  await prices.locator("[name=weekdayRegular]").waitFor();
  await trang.waitForFunction(
    () => document.querySelector("[name=weekdayRegular]").value === "70000",
  );
  await luu.click();
  await saveReady;
  await trang
    .getByRole("button", {
      name: "Bảng giá",
      exact: true,
    })
    .nth(1)
    .click();
  await loadReady;
  finishSave();
  await trang.waitForTimeout(100);
  kiemTra.equal(await luu.isDisabled(), true);
  kiemTra.match(await trang.locator("#room-pricing-status").textContent(), /Đang tải/);
  finishLoad();
  await trang.waitForFunction(
    () => document.querySelector("[name=weekdayRegular]").value === "80000",
  );
  kiemTra.equal(await luu.isDisabled(), false);
  kiemTra.equal(await trang.locator("#room-pricing-status").textContent(), "");
  delayRoomOneLoad = true;
  delayRoomTwoLoad = false;
  await trang
    .getByRole("button", {
      name: "Bảng giá",
      exact: true,
    })
    .nth(0)
    .click();
  await oldLoadReady;
  await trang
    .getByRole("button", {
      name: "Bảng giá",
      exact: true,
    })
    .nth(1)
    .click();
  await trang.waitForFunction(
    () => document.querySelector("[name=weekdayRegular]").value === "80000",
  );
  finishOldLoad();
  await trang.waitForTimeout(100);
  kiemTra.equal(await prices.locator("[name=weekdayRegular]").inputValue(), "80000");
  kiemTra.equal(await trang.locator("#room-pricing-title").textContent(), "Bảng giá · Phòng 02");
  kiemTra.deepEqual(ungDungTest.loi, []);
});

kiemThu("Admin tạo sơ đồ hỗn hợp có lối đi và ghế đôi", async (t) => {
  const m = await chuanBi(t);
  const trang = await m.trangMoi();
  await routeSettings(trang);
  let noiDung;
  await trang.route("**/api/admin/rooms/1/seats/setup", (route) => {
    noiDung = route.request().postDataJSON();
    return route.fulfill({ json: [] });
  });
  await m.dangNhap(trang, "admin@example.test", "theater.html");
  await trang.getByRole("button", { name: "Sơ đồ ghế", exact: true }).click();
  const form = trang.locator("#thiet-lap-ghe");
  await form.locator("[name=rows]").fill("2");
  await form.locator("[name=columns]").fill("4");
  const loai = form.locator("[name=type]");
  await loai.selectOption("VIP");
  await trang.getByTitle("Chọn cả hàng B").click();
  await trang.getByText("Áp dụng loại ghế", {exact:true}).click();
  await trang.getByLabel("Tô trực tiếp").check();
  trang.once("dialog", hop => hop.accept());
  await loai.selectOption("COUPLE");
  await trang.getByTitle("B4 · VIP").click();
  kiemTra.equal(await trang.locator("#so-do-ghe .couple").count(), 2);
  await trang.setViewportSize({ width: 390, height: 844 });
  await loai.selectOption("LOI_DI");
  await trang.getByTitle("A2 · Thường").click();
  await Promise.all([trang.waitForResponse("**/rooms/1/seats/setup"), form.locator("[type=submit]").click()]);
  kiemTra.deepEqual(noiDung, { rows: 2, columns: 4, layout: [
    ["THUONG", "LOI_DI", "THUONG", "THUONG"], ["VIP", "VIP", "COUPLE", "COUPLE"],
  ] });
  kiemTra.deepEqual(m.loi, []);
});

kiemThu("Sự cố phòng chỉ gửi một lần, phân biệt lỗi và đơn trùng", async t => {
  const m = await chuanBi(t), trang = await m.trangMoi();
  await routeSettings(trang);
  let soLan = 0;
  await trang.route("**/rooms/1/incident", r => {
    if (r.request().method() === "POST") {
      soLan++;
      kiemTra.deepEqual(r.request().postDataJSON().cacSuat, [1,2]);
      return r.fulfill({json:[{maSuat:1,thanhCong:true,thongBao:"Đã hủy"},{maSuat:2,thanhCong:false,thongBao:"Có đơn mới"}]});
    }
    return r.fulfill({json:{tamNgung:false,cacSuat:[1,2].map(showtimeId => ({
      showtimeId, tenPhim:"Phim " + showtimeId, startsAt:"2030-01-01T10:00:00+07:00", checkedTickets:1,
      paidTickets:0,heldTickets:0,donLienQuan:[{maDonHang:"DH1",daThu:90000,giaGoc:100000,ve:40000,bap:20000,soSuat:2}]
    }))}});
  });
  await m.dangNhap(trang,"admin@example.test","theater.html");
  await trang.getByText("Tạm ngừng khẩn cấp",{exact:true}).first().click();
  const hop = trang.getByRole("dialog");
  await hop.getByLabel("Chọn tất cả suất").check();
  await hop.getByText(/2 suất · 2 vé · 1 đơn/).waitFor();
  await hop.getByLabel("Lý do tạm ngừng").fill("Mất điện");
  await hop.getByLabel(/Xác nhận ngừng/).check();
  await hop.getByText("Xác nhận xử lý").click();
  await hop.getByText(/Chưa hủy · Có đơn mới/).waitFor();
  kiemTra.equal(soLan,1);
  kiemTra.deepEqual(m.loi,[]);
});

kiemThu("Kéo quét tự do, tô chữ nhật ngược và hoàn tác", async t => {
  const m = await chuanBi(t), trang = await m.trangMoi();
  await routeSettings(trang);
  await m.dangNhap(trang,"admin@example.test","theater.html");
  await trang.getByRole("button",{name:"Sơ đồ ghế",exact:true}).first().click();
  const mau = trang.locator("#thiet-lap-ghe");
  await mau.locator("[name=rows]").fill("3");
  await mau.locator("[name=columns]").fill("4");
  await mau.locator("[name=type]").selectOption("VIP");
  await trang.locator("#so-do-ghe").scrollIntoViewIfNeeded();
  const keo = async (...cacO) => {
    for (const [i,o] of cacO.entries()) {
      const viTri = await trang.locator('[data-vi-tri="' + o + '"]').boundingBox();
      await trang.mouse.move(viTri.x + 18,viTri.y + 18,{steps:5});
      if (!i) await trang.mouse.down();
    }
    await trang.mouse.move(1,1);
    await trang.mouse.up();
  };
  await keo("0:0","0:3","0:0");
  kiemTra.equal(await trang.locator("#so-do-ghe [aria-pressed=true]").count(),4);
  await trang.getByText("Bỏ chọn",{exact:true}).click();
  await trang.getByLabel("Tô trực tiếp").check();
  await trang.getByLabel("Kiểu kéo").selectOption("vung");
  await keo("2:3","0:1");
  kiemTra.equal(await trang.locator("#so-do-ghe .vip").count(),9);
  await trang.getByText("Hoàn tác",{exact:true}).click();
  kiemTra.equal(await trang.locator("#so-do-ghe .vip").count(),0);
  kiemTra.deepEqual(m.loi,[]);
});

kiemThu("Mở lại phòng cần xác nhận riêng suất có vé đã hết giờ", async t => {
  const m = await chuanBi(t), trang = await m.trangMoi();
  await routeSettings(trang);
  await trang.route("**/rooms/management?*", r => r.fulfill({json:[
    {id:1, name:"Phòng 1", type:"2D", status:"NGUNG_HOAT_DONG", seatCount:4}
  ]}));
  await trang.route("**/rooms/1/incident", r => r.fulfill({json:{tamNgung:true,cacSuat:[],quaGio:[7]}}));
  let duLieu;
  await trang.route("**/rooms/1/incident/restore", r => {
    duLieu = r.request().postDataJSON();
    return r.fulfill({status:204});
  });
  await m.dangNhap(trang,"admin@example.test","theater.html");
  await trang.getByRole("button",{name:"Xử lý sự cố"}).click();
  const hop = trang.getByRole("dialog");
  await hop.getByLabel(/Phòng đã đủ/).check();
  await hop.getByText("Mở lại phòng",{exact:true}).click();
  kiemTra.equal(duLieu,undefined);
  await hop.getByLabel(/Tôi đã đối chiếu/).check();
  await hop.getByText("Mở lại phòng",{exact:true}).click();
  await hop.getByText("Đã mở lại phòng.").waitFor();
  kiemTra.deepEqual(duLieu,{xacNhan:true,daDoiChieu:[7]});
  kiemTra.deepEqual(m.loi,[]);
});
