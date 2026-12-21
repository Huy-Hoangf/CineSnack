"use strict";
window.CineSnackAdmin=window.CineSnackAdmin||{};
window.CineSnackAdmin.hangThanhVien=({layPhanTu,taoPhanTu,isAdmin:laQuanTri})=>{
 const khung=layPhanTu("hang-thanh-vien-danh-sach"),thongBao=layPhanTu("hang-thanh-vien-trang-thai");
 let lanTai=0;
 async function taiHangThanhVien(){
  if(!laQuanTri())return;
  const lan=++lanTai;thongBao.textContent="Đang tải cấu hình hạng…";khung.replaceChildren();
  try{
   const cacHang=await CineSnackApi.goi("/api/admin/membership-tiers");if(lan!==lanTai)return;
   for(const hang of cacHang){
    const bieuMau=taoPhanTu("form",undefined,"workspace-form workspace-card");bieuMau.dataset.hang=hang.maHang;
    bieuMau.append(taoPhanTu("h3",hang.maHang));
    for(const [ten,nhan]of[["tenHang","Tên hạng"],["chiTieuToiThieu","Chi tiêu tối thiểu"],["phanTramGiam","Phần trăm giảm"],["giamToiDa","Mức giảm tối đa"]]){
     const boc=taoPhanTu("label",nhan),oNhap=taoPhanTu("input");oNhap.name=ten;oNhap.required=true;oNhap.value=hang[ten];
     if(ten==="tenHang"){oNhap.maxLength=50;}else{oNhap.type="number";oNhap.min="0";oNhap.step=ten==="giamToiDa"?"1":"0.01";oNhap.max=ten==="phanTramGiam"?"100":ten==="giamToiDa"?"9999999999":"99999999999999999.99";}
     boc.append(oNhap);bieuMau.append(boc);
    }
    const nut=taoPhanTu("button","Lưu cấu hình hạng","nut");nut.type="submit";
    const ketQua=taoPhanTu("p");ketQua.setAttribute("role","status");bieuMau.append(nut,ketQua);
    bieuMau.addEventListener("submit",async suKien=>{
     suKien.preventDefault();if(nut.disabled||!bieuMau.reportValidity())return;
     if(!confirm("Thay đổi cấu hình hạng áp dụng cho các đơn mới. Đơn đã mua giữ nguyên ưu đãi. Tiếp tục?"))return;
     nut.disabled=true;nut.setAttribute("aria-busy","true");ketQua.textContent="Đang lưu cấu hình…";
     try{
      await CineSnackApi.goi("/api/admin/membership-tiers/"+encodeURIComponent(hang.maHang),{method:"PUT",body:Object.fromEntries(new FormData(bieuMau))});
      ketQua.textContent="Đã lưu hạng và ghi nhật ký quản trị.";
     }catch(loi){ketQua.textContent=loi.message;}
     finally{nut.disabled=false;nut.removeAttribute("aria-busy");}
    });khung.append(bieuMau);
   }
   thongBao.textContent=cacHang.length?"Ngưỡng hạng phải tăng theo thứ tự; hạng đầu tiên bắt đầu từ 0.":"Chưa có cấu hình hạng trong database.";
  }catch(loi){if(lan===lanTai)thongBao.textContent=loi.message+" Bấm Tải lại để thử lại.";}
 }
 layPhanTu("hang-thanh-vien-tai-lai").addEventListener("click",taiHangThanhVien);
 return{taiHangThanhVien};
};
