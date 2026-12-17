"use strict";
CineSnackBooking.taoBapNuoc = ({ state: trangThai, o: layPhanTu, viewOnly: chiXem, capNhat }) => {
  const { g: gio } = trangThai;
  function hienMon() {
    layPhanTu("chon-combo").replaceChildren();
    if (chiXem) return;
    if (!trangThai.food.combos.length && !trangThai.food.products.length) {
      const thongBaoRong = document.createElement("p");
      thongBaoRong.className = "goi-y";
      thongBaoRong.textContent = "Rạp chưa có bắp nước để đặt.";
      layPhanTu("chon-combo").append(thongBaoRong);
      return;
    }
    for (const [khoa, khoaMa, danhSach] of [
      ["combos", "comboId", trangThai.food.combos],
      ["snacks", "productId", trangThai.food.products],
    ])
      for (const mon of danhSach) {
        const hang = document.createElement("article");
        hang.className = "combo-hang";
        const thongTin = document.createElement("div");
        thongTin.className = "combo-mo-ta";
        const tenMon = document.createElement("h3");
        tenMon.textContent = mon.name;
        const giaMon = document.createElement("strong");
        giaMon.textContent = CineSnack.dinhDangTien(mon.price);
        thongTin.append(tenMon, giaMon);
        if (mon.components?.length) {
          const thanhPhan = document.createElement("p");
          thanhPhan.textContent =
            "Gồm: " + mon.components.map((p) => `${p.quantity} × ${p.name}`).join(", ");
          thongTin.append(thanhPhan);
        }
        const nhom = document.createElement("div");
        nhom.className = "chon-luong";
        nhom.setAttribute("role", "group");
        nhom.setAttribute("aria-label", "Số lượng " + mon.name);
        const soLuong = document.createElement("output");
        const daLuu = gio[khoa].find((muc) => muc[khoaMa] === mon.id)?.quantity || 0;
        soLuong.textContent = daLuu;
        soLuong.id = `luong-${khoa}-${mon.id}`;
        soLuong.setAttribute("aria-live", "polite");
        const thayDoi = (mucDoi) => {
          const mucCu = gio[khoa].find((muc) => muc[khoaMa] === mon.id);
          const soMoi = (mucCu?.quantity || 0) + mucDoi;
          if (soMoi < 0 || soMoi > 10) return;
          gio[khoa] = gio[khoa].filter((muc) => muc[khoaMa] !== mon.id);
          if (soMoi)
            gio[khoa].push({
              [khoaMa]: mon.id,
              name: mon.name,
              quantity: soMoi,
              unitPrice: mon.price,
            });
          soLuong.textContent = soMoi;
          tru.disabled = soMoi === 0;
          cong.disabled = soMoi === 10;
          capNhat();
        };
        const tru = document.createElement("button");
        tru.type = "button";
        tru.textContent = "−";
        tru.disabled = daLuu === 0;
        tru.setAttribute("aria-label", "Giảm " + mon.name);
        tru.addEventListener("click", () => thayDoi(-1));
        const cong = document.createElement("button");
        cong.type = "button";
        cong.textContent = "+";
        cong.disabled = daLuu === 10;
        cong.dataset.combo = mon.id;
        cong.dataset.loai = khoa;
        cong.dataset.doi = "1";
        cong.setAttribute("aria-label", "Tăng " + mon.name);
        cong.addEventListener("click", () => thayDoi(1));
        nhom.append(tru, soLuong, cong);
        hang.append(thongTin, nhom);
        layPhanTu("chon-combo").append(hang);
      }
  }

  return { hienMon };
};
