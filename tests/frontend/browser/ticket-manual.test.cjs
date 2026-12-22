const kiemThu = require("node:test");
const kiemTra = require("node:assert/strict");
const { chuanBi } = require("./helpers.cjs");

kiemThu("Nhận và soát vé thủ công, yêu cầu in lại không tự in", async t => {
  const m = await chuanBi(t), trang = await m.trangMoi();
  let yeuCau = null, soLanIn = 0, soLanSoat = 0;
  await trang.route("**/api/staff/tickets/reprint-requests", r => r.fulfill({ json: yeuCau ? [yeuCau] : [] }));
  await trang.route("**/api/staff/tickets/reprint-request", r => {
    const body = r.request().postDataJSON();
    yeuCau = { id: 1, staffId: 2, ...body, status: "CHO_DUYET" };
    return r.fulfill({ json: yeuCau });
  });
  await trang.route("**/api/staff/tickets/issue", r => { soLanIn++; return r.fulfill({ status: 409, json: { message: "Chờ duyệt" } }); });
  await trang.route("**/api/staff/tickets/scan", r => {
    soLanSoat++;
    return r.fulfill({ json: { ticket: { code: "VE456", seatCode: "A1", movieName: "Phim demo",
      roomName: "Phòng 01", startsAt: "2030-01-01T19:00:00+07:00" }, checkedAt: "2030-01-01T18:45:00+07:00" } });
  });
  await m.dangNhap(trang, "nhanvien@example.test", "theater.html");
  await trang.locator("#issue-code").fill("VE123");
  await trang.locator("#issue-reason").fill("Máy in hết giấy");
  await trang.locator("#request-reprint").click();
  await trang.locator("#reprint-list").getByText("Chờ Admin duyệt").waitFor();
  kiemTra.equal(soLanIn, 0);
  kiemTra.equal(await trang.locator("video, #issue-camera-start, #checkin-camera-start").count(), 0);
  await trang.locator("#choose-scan").click();
  await trang.locator("#ticket-code").fill("VE456");
  kiemTra.equal(soLanSoat, 0);
  await trang.locator('#checkin-form button[type="submit"]').click();
  await trang.locator("#checkin-result").getByText("Mã vé: VE456").waitFor();
  kiemTra.equal(soLanSoat, 1);
  kiemTra.deepEqual(m.loi, []);
});

kiemThu("Admin tự nhận yêu cầu in lại mới và xác nhận qua hộp thoại", async t => {
  const m = await chuanBi(t), trang = await m.trangMoi();
  let ds = [], quyetDinh;
  await trang.route("**/api/staff/tickets/reprint-requests", r => r.fulfill({ json: ds }));
  await trang.route("**/api/staff/tickets/reprint-requests/123/decision", r => {
    quyetDinh = r.request().postDataJSON();
    ds = ds.map(yc => ({ ...yc, status: "DA_DUYET_IN_LAI" }));
    return r.fulfill({ status: 204 });
  });
  await m.dangNhap(trang, "admin@example.test", "admin.html?muc=duyetinlai");
  await trang.locator("#duyet-in-lai-trang-thai").getByText("0 yêu cầu chờ duyệt", { exact: false }).waitFor();
  ds = [{ id: 123, code: "VE123", staffId: 2, reason: "Mất vé", requestedAt: "2026-12-22T19:00:00", status: "CHO_DUYET" }];
  const hop = trang.locator("#duyet-in-lai-hop");
  await hop.waitFor({ state: "visible", timeout: 12000 });
  await hop.getByText("Mã vé: VE123").waitFor();
  await hop.locator('[name="note"]').fill("Đã đối chiếu");
  await hop.getByRole("button", { name: "Duyệt in lại", exact: true }).click();
  await hop.waitFor({ state: "hidden" });
  await trang.locator("#duyet-in-lai-danh-sach").getByText("Đã duyệt", { exact: true }).waitFor();
  kiemTra.deepEqual(quyetDinh, { approved: true, note: "Đã đối chiếu" });
  kiemTra.deepEqual(m.loi, []);
});
