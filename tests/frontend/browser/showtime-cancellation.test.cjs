const kiemThu = require("node:test");
const kiemTra = require("node:assert/strict");
const { chuanBi } = require("./helpers.cjs");
kiemThu("admin previews cancellation and explicitly records pending manual refunds", async (t) => {
  const ungDungTest = await chuanBi(t),
    trang = await ungDungTest.trangMoi();
  let soLanHuy = 0;
  await trang.route("**/api/admin/showtimes/101/cancellation", (route) => {
    if (route.request().method() === "POST") {
      kiemTra.deepEqual(route.request().postDataJSON(), {
        reason: "Mất điện phòng chiếu",
        confirmed: true,
      });
      soLanHuy++;
      return route.fulfill({
        json: {
          refunds: [
            {
              orderCode: "DH01",
              status: "CHO_XU_LY",
            },
          ],
        },
      });
    }
    return route.fulfill({
      json: {
        paidOrders: 1,
        paidTickets: 2,
        heldTickets: 1,
        checkedTickets: 0,
        paidAmount: 160000,
        snackQuantity: 1,
        cancellationRecorded: false,
        refunds: [],
      },
    });
  });
  await ungDungTest.dangNhap(trang, "admin@example.test", "admin.html");
  await trang.locator("[data-muc=suat]").click();
  await trang.locator("#lich-theo-gio").waitFor();
  await trang
    .locator("#lich-theo-gio")
    .getByRole("button", {
      name: "Danh sách",
      exact: true,
    })
    .click();
  await trang.locator("[data-cancel-show='101']").click();
  const hop = trang.getByRole("dialog", {
    name: "Hủy suất chiếu",
    exact: true,
  });
  await hop.getByText(/1 đơn đã trả tiền, 2 vé đã trả tiền, 1 vé đang giữ/).waitFor();
  await hop.getByLabel("Lý do hủy suất").fill("Mất điện phòng chiếu");
  await hop.getByRole("checkbox").check();
  await hop
    .getByRole("button", {
      name: "Xác nhận hủy suất",
      exact: true,
    })
    .click();
  await hop.waitFor({
    state: "detached",
  });
  kiemTra.equal(soLanHuy, 1);
  kiemTra.deepEqual(ungDungTest.loi, []);
});

kiemThu("Quản trị dừng suất đang chiếu có vé đã soát", async t => {
  const m = await chuanBi(t), trang = await m.trangMoi();
  const suat = {id:101, movieId:1, roomId:1, movieName:"Phim thử", roomName:"Phòng thử",
    startsAt:new Date(Date.now()-60000).toISOString(), endsAt:new Date(Date.now()+3600000).toISOString(),
    price:80000, status:"DANG_CHIEU", soldTickets:1};
  await trang.route("**/api/admin/showtimes?page=*", r => r.fulfill({json:[suat]}));
  await trang.route("**/api/admin/showtimes/101/cancellation", r => r.fulfill({json:{
    paidTickets:0,checkedTickets:1,heldTickets:0,paidOrders:1,paidAmount:72000,snackQuantity:0,
    donLienQuan:[{maDonHang:"DH1",ve:80000,bap:0,soSuat:1,daThu:72000,giaGoc:80000}],refunds:[]}}));
  let yeuCau;
  await trang.route("**/api/admin/showtimes/101/cancellation/emergency",r=>{
    yeuCau=r.request().postDataJSON();
    return r.fulfill({json:{refunds:[{status:"CHO_XU_LY"}]}});
  });
  await m.dangNhap(trang,"admin@example.test","admin.html?muc=suat");
  await trang.locator("#lich-theo-gio").getByRole("button",{name:"Danh sách",exact:true}).click();
  await trang.getByRole("button",{name:"Dừng suất khẩn cấp",exact:true}).click();
  const hop=trang.getByRole("dialog",{name:"Dừng suất khẩn cấp"});
  await hop.getByText(/1 vé đã soát/).waitFor();
  await hop.getByText(/dự kiến xem xét hoàn .*72.000/).waitFor();
  await hop.getByLabel("Lý do hủy suất").fill("Mất điện");
  await hop.getByRole("checkbox").check();
  await hop.getByRole("button",{name:"Xác nhận hủy suất"}).click();
  await hop.waitFor({state:"detached"});
  kiemTra.deepEqual(yeuCau,{reason:"Mất điện",confirmed:true});
  kiemTra.deepEqual(m.loi,[]);
});
