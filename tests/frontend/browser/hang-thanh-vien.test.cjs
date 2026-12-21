const thu=require("node:test"),kt=require("node:assert/strict");
const {chuanBi}=require("./helpers.cjs");
thu("Admin lưu cấu hình hạng từ database và Staff không có menu cấu hình",async t=>{
 const app=await chuanBi(t),trang=await app.trangMoi();
 let cacHang=[{maHang:"CLASSIC",tenHang:"Cơ bản",chiTieuToiThieu:"0.00",phanTramGiam:"0.00",giamToiDa:"0.00"},{maHang:"SILVER",tenHang:"Bạc",chiTieuToiThieu:"1000000.00",phanTramGiam:"10.00",giamToiDa:"50000.00"}];
 await trang.route("**/api/admin/membership-tiers**",r=>{
  if(r.request().method()==="PUT")cacHang[1]={...cacHang[1],...r.request().postDataJSON()};
  return r.fulfill({json:r.request().method()==="GET"?cacHang:{}});
 });
 trang.on("dialog",d=>d.accept());
 await app.dangNhap(trang,"admin@example.test","admin.html?muc=thanhvien");
 const bieuMau=trang.locator('form[data-hang="SILVER"]');
 const tran = bieuMau.getByLabel("Mức giảm tối đa");
 await tran.fill("1000.50");
 kt.equal(await tran.evaluate(o => o.checkValidity()), false);
 await tran.fill("50000.00");
 kt.equal(await tran.evaluate(o => o.checkValidity()), true);
 await bieuMau.getByLabel("Tên hạng").fill("Bạc mới");
 await bieuMau.getByLabel("Phần trăm giảm").fill("12");
 await bieuMau.getByRole("button",{name:"Lưu cấu hình hạng"}).click();
 await trang.getByText("Đã lưu hạng và ghi nhật ký quản trị.",{exact:true}).waitFor();
 kt.equal(cacHang[1].tenHang,"Bạc mới");kt.equal(cacHang[1].phanTramGiam,"12");
 const nv=await app.trangMoi();await app.dangNhap(nv,"nhanvien@example.test","admin.html");
 kt.equal(await nv.locator('[data-muc="thanhvien"]').count(),0);kt.deepEqual(app.loi,[]);
});
