const kiemThu = require("node:test");
const kiemTra = require("node:assert/strict");
const { chuanBi, chupNeuYeuCau } = require("./helpers.cjs");
kiemThu("show form lists rooms matching the selected movie format", async (t) => {
  const ungDungTest = await chuanBi(t),
    trang = await ungDungTest.trangMoi();
  await trang.route("**/api/admin/movies?size=100", (route) =>
    route.fulfill({
      json: [
        {
          id: 1,
          name: "Phim hai chiều",
          format: "2D",
        },
        {
          id: 2,
          name: "Phim ba chiều",
          format: "3D",
        },
        {
          id: 3,
          name: "Phim chưa phân loại",
          format: null,
        },
      ],
    }),
  );
  await trang.route("**/api/admin/rooms", (route) =>
    route.fulfill({
      json: [
        {
          id: 1,
          name: "Phòng 01",
          type: "2D",
        },
        {
          id: 2,
          name: "Phòng 02",
          type: "3D",
        },
      ],
    }),
  );
  await ungDungTest.dangNhap(trang, "admin@example.test", "admin.html");
  await trang.locator("[data-muc=suat]").click();
  await trang.locator("#them-suat").click();
  const bieuMau = trang.locator("#nhieu-suat-form");
  const phim = bieuMau.locator("#nhieu-suat-phim");
  const phong = bieuMau.locator("[data-truong=phong]");
  await phim.selectOption("1");
  kiemTra.deepEqual(
    await phong.locator("option").evaluateAll((tuyChon) => tuyChon.map((option) => option.value)),
    ["", "1"],
  );
  await phim.selectOption("2");
  kiemTra.deepEqual(
    await phong.locator("option").evaluateAll((tuyChon) => tuyChon.map((option) => option.value)),
    ["", "2"],
  );
  kiemTra.equal(await phim.locator('option[value="3"]').isDisabled(), true);
});
kiemThu(
  "one create button opens one row and adds rooms with different available times",
  async (t) => {
    const ungDungTest = await chuanBi(t),
      trang = await ungDungTest.trangMoi();
    await trang.route("**/api/admin/rooms", (route) =>
      route.fulfill({
        json: [
          {
            id: 1,
            name: "Phòng 01",
            type: "2D",
          },
          {
            id: 2,
            name: "Phòng 02",
            type: "2D",
          },
        ],
      }),
    );
    await trang.route("**/api/admin/showtimes/availability?*", (route) => {
      const params = new URL(route.request().url()).searchParams;
      const ngay = params.get("date"),
        time = params.get("roomId") === "1" ? "09:00" : "13:57";
      return route.fulfill({
        json: [
          {
            somNhat: ngay + "T" + time,
            muonNhat: ngay + "T20:00",
          },
        ],
      });
    });
    await trang.route("**/api/admin/showtimes/batch", (route) =>
      route.fulfill({
        status: 201,
        json: [],
      }),
    );
    await ungDungTest.dangNhap(trang, "admin@example.test", "admin.html");
    await trang.locator("[data-muc=suat]").click();
    kiemTra.equal(
      await trang
        .getByRole("button", {
          name: /Thêm suất chiếu|Tạo nhiều suất/,
          exact: false,
        })
        .count(),
      1,
    );
    await trang.locator("#them-suat").click();
    const bieuMau = trang.locator("#nhieu-suat-form");
    await bieuMau.locator("fieldset").first().waitFor({
      state: "visible",
      timeout: 10000,
    });
    kiemTra.equal(await bieuMau.locator("fieldset").count(), 1);
    await bieuMau
      .getByRole("button", {
        name: "Lưu suất chiếu",
        exact: true,
      })
      .waitFor();
    await bieuMau.locator("#nhieu-suat-phim").selectOption("1");
    await bieuMau
      .getByRole("button", {
        name: "Thêm dòng",
      })
      .click();
    for (const [viTri, maPhong] of ["1", "2"].entries()) {
      const dong = bieuMau.locator("fieldset").nth(viTri);
      await dong.locator("[data-truong=phong]").selectOption(maPhong);
      const gio = dong.locator("[data-truong=gio]");
      const option = gio.locator('option:not([value=""])').first();
      await option.waitFor({
        state: "attached",
      });
      await gio.selectOption(await option.getAttribute("value"));
    }
    const yeuCau = trang.waitForRequest("**/api/admin/showtimes/batch");
    await bieuMau
      .getByRole("button", {
        name: "Lưu tất cả",
      })
      .click();
    const { dsSuat } = (await yeuCau).postDataJSON();
    kiemTra.deepEqual(
      dsSuat.map((x) => [x.roomId, x.startsAt.slice(11, 16), x.pricingMode, x.status]),
      [
        [1, "09:00", "POLICY", "SAP_CHIEU"],
        [2, "13:57", "POLICY", "SAP_CHIEU"],
      ],
    );
    await trang.locator("#nhieu-suat-hop").waitFor({
      state: "hidden",
    });
    kiemTra.deepEqual(ungDungTest.loi, []);
  },
);
kiemThu("movie metadata remains text, trailer opens safely, admin sends new fields", async (t) => {
  const ungDungTest = await chuanBi(t),
    trang = await ungDungTest.trangMoi();
  Object.assign(ungDungTest.catalog.movie, {
    director: "<img src=x onerror=alert(1)>",
    trailerUrl: "https://example.com/trailer",
  });
  await ungDungTest.mo(trang, "movies.html?phim=1");
  await trang.locator("#hop-phim[open]").waitFor();
  kiemTra.match(
    await trang.locator("#phim-chi-tiet").textContent(),
    /Đạo diễn: <img src=x onerror=alert\(1\)>/,
  );
  kiemTra.equal(await trang.locator("#phim-chi-tiet img").count(), 0);
  const trailer = trang.getByRole("link", {
    name: "Xem trailer (mở tab mới)",
  });
  kiemTra.equal(await trailer.getAttribute("href"), "https://example.com/trailer");
  kiemTra.equal(await trailer.getAttribute("target"), "_blank");
  kiemTra.equal(await trailer.getAttribute("rel"), "noopener noreferrer");
  await trang.locator("#hop-phim").evaluate((node) => node.close());
  await ungDungTest.dangNhap(trang, "admin@example.test", "admin.html");
  await trang.locator('[data-edit-movie="1"]').click();
  kiemTra.equal(
    await trang.locator("#phim-form [name=director]").inputValue(),
    ungDungTest.catalog.movie.director,
  );
  kiemTra.equal(
    await trang.locator("#phim-form [name=trailerUrl]").inputValue(),
    ungDungTest.catalog.movie.trailerUrl,
  );
  await trang.locator("#phim-form [name=director]").fill("Đạo diễn mới");
  let saved;
  await trang.route("**/api/admin/movies/1", async (route) => {
    const raw = route.request().postDataBuffer().toString("utf8");
    saved = JSON.parse(raw.slice(raw.indexOf("{"), raw.lastIndexOf("}") + 1));
    await route.fulfill({
      json: {
        ...saved,
        id: 1,
      },
    });
  });
  await trang.locator("#phim-form [type=submit]").click();
  await trang.locator("#phim-hop").waitFor({
    state: "hidden",
  });
  kiemTra.equal(saved.director, "Đạo diễn mới");
  kiemTra.equal(saved.trailerUrl, "https://example.com/trailer");
  kiemTra.deepEqual(ungDungTest.loi, []);
});
kiemThu(
  "daily timeline shows all rows, overnight clipping, filters, keyboard editing and mobile agenda",
  async (t) => {
    const ungDungTest = await chuanBi(t),
      trang = await ungDungTest.trangMoi();
    const day = "2026-11-09";
    const goc = {
      ...ungDungTest.catalog.showTime,
      startsAt: day + "T10:00:00+07:00",
      endsAt: day + "T12:00:00+07:00",
    };
    const cacSuat = Array.from(
      {
        length: 101,
      },
      (_, viTri) => ({
        ...goc,
        id: viTri + 1,
      }),
    );
    cacSuat.push({
      ...goc,
      id: 102,
      roomId: 2,
      roomName: "Phòng 02",
      startsAt: "2026-11-08T23:00:00+07:00",
      endsAt: day + "T01:00:00+07:00",
      status: "HUY",
    });
    cacSuat.push({
      ...goc,
      id: 103,
      roomId: 2,
      roomName: "Phòng 02",
      startsAt: day + "T23:00:00+07:00",
      endsAt: "2026-11-10T01:00:00+07:00",
    });
    await trang.route("**/api/admin/showtimes/timeline?*", (route) => {
      const q = new URL(route.request().url()).searchParams;
      return route.fulfill({
        json:
          q.get("date") === day
            ? cacSuat.filter(
                (s) =>
                  (!q.get("roomId") || String(s.roomId) === q.get("roomId")) &&
                  (!q.get("status") || s.status === q.get("status")),
              )
            : [],
      });
    });
    await ungDungTest.dangNhap(trang, "admin@example.test", "admin.html");
    await trang.locator("[data-muc=suat]").click();
    kiemTra.equal(
      await trang
        .getByRole("button", {
          name: "Lịch theo ngày",
          exact: true,
        })
        .getAttribute("aria-pressed"),
      "true",
    );
    await trang.getByLabel("Ngày (giờ Việt Nam)").fill(day);
    await trang.getByLabel("Ngày (giờ Việt Nam)").dispatchEvent("change");
    await trang.waitForFunction(() => document.querySelectorAll(".showtime-block").length === 103);
    await trang.locator(".showtime-accessible summary").click();
    kiemTra.equal(await trang.locator(".showtime-accessible tbody tr").count(), 103);
    kiemTra.equal(
      await trang.locator(".showtime-block[data-status=HUY]").evaluate((node) => node.style.left),
      "160px",
    );
    await trang
      .getByLabel("Phòng", {
        exact: true,
      })
      .selectOption("2");
    await trang.waitForFunction(() => document.querySelectorAll(".showtime-block").length === 2);
    await chupNeuYeuCau(trang.locator("#muc-suat"), "timeline-desktop.png");
    const locTrangThai = trang.locator("#muc-suat").getByLabel("Trạng thái", { exact: true });
    await locTrangThai.selectOption("HUY");
    await trang.waitForFunction(() => document.querySelectorAll(".showtime-block").length === 1);
    const block = trang.locator(".showtime-block");
    await block.focus();
    await trang.keyboard.press("Enter");
    kiemTra.equal(await trang.locator("#suat-hop[open]").count(), 0);
    await locTrangThai.selectOption("SAP_CHIEU");
    await trang.locator(".showtime-block[data-status=SAP_CHIEU]").press("Enter");
    await trang.locator("#suat-hop[open]").waitFor();
    kiemTra.equal(await trang.locator("#suat-form [name=id]").inputValue(), "103");
    await trang.locator("#suat-hop").evaluate((node) => node.close());
    await trang.setViewportSize({
      width: 390,
      height: 844,
    });
    kiemTra.equal(await trang.locator(".showtime-scroll").isVisible(), false);
    await trang.locator(".agenda-entry").click();
    await trang.locator("#suat-hop[open]").waitFor();
    kiemTra.equal(await trang.locator("#suat-form [name=id]").inputValue(), "103");
    await trang.locator("#suat-hop").evaluate((node) => node.close());
    kiemTra.equal(
      await trang.evaluate(() => document.documentElement.scrollWidth <= innerWidth),
      true,
      JSON.stringify(
        await trang.evaluate(() =>
          [...document.querySelectorAll("body *")]
            .filter(
              (node) =>
                node.getBoundingClientRect().width > innerWidth &&
                getComputedStyle(node).position !== "absolute",
            )
            .map((node) => [node.tagName, node.className, node.getBoundingClientRect().width])
            .slice(0, 20),
        ),
      ),
    );
    await chupNeuYeuCau(trang.locator("#muc-suat"), "timeline-mobile.png");
    await trang
      .getByRole("button", {
        name: "Ngày sau →",
        exact: true,
      })
      .click();
    await trang
      .getByText("Không có suất chiếu phù hợp trong ngày này.", {
        exact: true,
      })
      .waitFor();
    kiemTra.equal(await trang.getByLabel("Ngày (giờ Việt Nam)").inputValue(), "2026-11-10");
    kiemTra.deepEqual(ungDungTest.loi, []);
  },
);
