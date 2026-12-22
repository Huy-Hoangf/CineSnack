"use strict";
window.CineSnackQuanTri = window.CineSnackQuanTri || {};
window.CineSnackQuanTri.bapNuoc = (nguCanh) => {
  const { layPhanTu, taoPhanTu, error: loi, notice: thongBao, button: nut } = nguCanh;
  async function taiBapNuoc() {
    const duLieu = await CineSnackApi.goi("/api/admin/snacks");
    const danhSach = layPhanTu("bap-list");
    danhSach.replaceChildren();
    if (!duLieu.length) danhSach.append(taoPhanTu("p", "Chưa có bắp nước."));
    for (const [viTri, muc] of duLieu.entries()) {
      const bieuMau = taoPhanTu("form", undefined, "mau-nhap-lieu");
      bieuMau.append(taoPhanTu("small", "STT " + (viTri + 1)));
      const tieuDe = taoPhanTu(
        "strong",
        muc.name + (muc.kind === "COMBO" ? " · Combo" : " · Sản phẩm"),
      );
      const ten = taoPhanTu("input");
      ten.value = muc.name;
      ten.name = "name";
      ten.maxLength = 100;
      ten.required = true;
      ten.setAttribute("aria-label", "Tên " + muc.name);
      const loai = taoPhanTu("select");
      loai.name = "productType";
      loai.setAttribute("aria-label", "Loại món " + muc.name);
      for (const [giaTri, nhan] of [
        ["BAP", "Bắp"],
        ["NUOC", "Nước"],
        ["KHAC", "Khác"],
      ]) {
        const luaChon = taoPhanTu("option", nhan);
        luaChon.value = giaTri;
        loai.append(luaChon);
      }
      loai.value = muc.productType || "KHAC";
      const gia = taoPhanTu("input");
      gia.name = "price";
      gia.type = "number";
      gia.min = "1";
      gia.max = "9999999999";
      gia.step = "1";
      gia.value = muc.price;
      gia.required = true;
      gia.setAttribute("aria-label", "Giá " + muc.name);
      const trangThai = taoPhanTu("select");
      trangThai.name = "status";
      trangThai.setAttribute("aria-label", "Tình trạng bán " + muc.name);
      for (const [giaTri, nhan] of [
        ["HOAT_DONG", "Đang bán"],
        ["NGUNG_HOAT_DONG", "Ngừng bán"],
      ]) {
        const luaChon = taoPhanTu("option", nhan);
        luaChon.value = giaTri;
        trangThai.append(luaChon);
      }
      trangThai.value = muc.status;
      const luu = taoPhanTu("button", "Lưu", "nut");
      luu.type = "submit";
      const hang = taoPhanTu("div", undefined, "mon-tai-quay");
      const dongTieuDe = taoPhanTu("div", undefined, "dong-mon");
      bieuMau.id = "snack-edit-" + muc.kind + "-" + muc.id;
      bieuMau.hidden = true;
      const nutSua = taoPhanTu("button", "Sửa", "nut-tai-khoan");
      nutSua.type = "button";
      nutSua.dataset.formToggle = "";
      nutSua.setAttribute("aria-label", "Sửa " + muc.name);
      nutSua.setAttribute("aria-controls", bieuMau.id);
      nutSua.setAttribute("aria-expanded", "false");
      dongTieuDe.append(
        tieuDe,
        taoPhanTu("span", CineSnack.dinhDangTien(muc.price)),
        taoPhanTu("small", trangThai.selectedOptions[0]?.textContent || muc.status),
        nutSua,
      );
      if (muc.kind === "COMBO")
        dongTieuDe.append(
          nut("Thành phần " + muc.name, async () => {
            const hop = taoPhanTu("dialog");
            hop.setAttribute("aria-label", "Thành phần " + muc.name);
            const mauNhap = taoPhanTu("form");
            const ds = taoPhanTu("div");
            const baoLoi = taoPhanTu("p");
            baoLoi.setAttribute("role", "status");
            const cacSanPham = duLieu.filter((p) => p.kind === "PRODUCT");
            const cacPhan = await CineSnackApi.goi(`/api/admin/snacks/combos/${muc.id}/components`);
            function themDong(phan = {}) {
              const dong = taoPhanTu("div", undefined, "workspace-inline");
              const sanPham = taoPhanTu("select");
              sanPham.required = true;
              sanPham.setAttribute("aria-label", "Sản phẩm thành phần");
              for (const p of cacSanPham) {
                const chon = taoPhanTu(
                  "option",
                  p.name + (p.status !== "HOAT_DONG" ? " · Ngừng bán" : ""),
                );
                chon.value = p.id;
                sanPham.append(chon);
              }
              if (phan.productId) sanPham.value = phan.productId;
              const soLuong = taoPhanTu("input");
              soLuong.type = "number";
              soLuong.min = "1";
              soLuong.max = "100";
              soLuong.step = "1";
              soLuong.required = true;
              soLuong.value = phan.quantity || 1;
              soLuong.setAttribute("aria-label", "Số lượng thành phần");
              const xoa = taoPhanTu("button", "Bỏ dòng");
              xoa.type = "button";
              xoa.addEventListener("click", () => dong.remove());
              dong.append(sanPham, soLuong, xoa);
              ds.append(dong);
            }
            cacPhan.forEach(themDong);
            const them = taoPhanTu("button", "Thêm thành phần");
            them.type = "button";
            them.addEventListener("click", () => themDong());
            const luuPhan = taoPhanTu("button", "Lưu thành phần", "nut");
            luuPhan.type = "submit";
            const dong = taoPhanTu("button", "Đóng");
            dong.type = "button";
            dong.addEventListener("click", () => hop.close());
            mauNhap.append(
              taoPhanTu("h2", "Thành phần " + muc.name),
              taoPhanTu(
                "p",
                "Combo đã có đơn không được đổi thành phần. Hãy tạo combo mới khi thay đổi nội dung đã bán.",
              ),
              ds,
              them,
              luuPhan,
              dong,
              baoLoi,
            );
            mauNhap.addEventListener("submit", async (e) => {
              e.preventDefault();
              luuPhan.disabled = true;
              baoLoi.textContent = "Đang lưu…";
              try {
                const noiDung = [...ds.children].map((d) => ({
                  productId: Number(d.querySelector("select").value),
                  quantity: Number(d.querySelector("input").value),
                }));
                await CineSnackApi.goi(`/api/admin/snacks/combos/${muc.id}/components`, {
                  method: "PUT",
                  body: noiDung,
                });
                thongBao("Đã lưu thành phần combo.");
                hop.close();
                await taiBapNuoc();
              } catch (loi) {
                baoLoi.textContent = loi.message;
              } finally {
                luuPhan.disabled = false;
              }
            });
            hop.append(mauNhap);
            document.body.append(hop);
            hop.addEventListener("close", () => hop.remove(), { once: true });
            hop.showModal();
          }),
        );
      hang.append(dongTieuDe, bieuMau);
      for (const [nhan, oNhap] of [
        ["Tên món", ten],
        ["Loại món", loai],
        ["Giá bán (đồng)", gia],
        ["Tình trạng", trangThai],
      ]) {
        if (oNhap === loai && muc.kind !== "PRODUCT") continue;
        const nhanTruong = taoPhanTu("label", nhan);
        nhanTruong.append(oNhap);
        bieuMau.append(nhanTruong);
      }
      bieuMau.append(luu);
      bieuMau.addEventListener("submit", async (suKien) => {
        suKien.preventDefault();
        luu.disabled = true;
        try {
          const noiDung = { price: Number(gia.value), status: trangThai.value };
          if (ten.value.trim() !== muc.name) noiDung.name = ten.value.trim();
          if (muc.kind === "PRODUCT" && loai.value !== muc.productType)
            noiDung.productType = loai.value;
          await CineSnackApi.goi(
            `/api/admin/snacks/${muc.kind === "COMBO" ? "combos" : "products"}/${muc.id}`,
            { method: "PUT", body: noiDung },
          );
          thongBao("Đã cập nhật giá và tình trạng bán " + muc.name + ".");
          await taiBapNuoc();
        } catch (suCo) {
          loi(suCo);
        } finally {
          luu.disabled = false;
        }
      });
      bieuMau.append(
        nut("Xóa " + muc.name, async () => {
          if (!confirm(`Xóa ${muc.name} khỏi danh mục?`)) return;
          await CineSnackApi.goi(
            `/api/admin/snacks/${muc.kind === "COMBO" ? "combos" : "products"}/${muc.id}`,
            { method: "DELETE" },
          );
          thongBao("Đã xóa " + muc.name + ".");
          await taiBapNuoc();
        }),
      );
      danhSach.append(hang);
    }
  }
  const bieuMauTaoBapNuoc = layPhanTu("snack-create");
  function capNhatLoaiBapNuoc() {
    const sanPham = bieuMauTaoBapNuoc.elements.kind.value === "products";
    layPhanTu("snack-product-type-row").hidden = !sanPham;
    bieuMauTaoBapNuoc.elements.productType.disabled = !sanPham;
    bieuMauTaoBapNuoc.elements.status.disabled = !sanPham;
    if (!sanPham) bieuMauTaoBapNuoc.elements.status.value = "NGUNG_HOAT_DONG";
  }
  bieuMauTaoBapNuoc.elements.kind.addEventListener("change", capNhatLoaiBapNuoc);
  capNhatLoaiBapNuoc();
  bieuMauTaoBapNuoc.addEventListener("submit", async (suKien) => {
    suKien.preventDefault();
    const bieuMau = suKien.currentTarget;
    const nutGui = bieuMau.querySelector('[type="submit"]');
    nutGui.disabled = true;
    try {
      const loai = bieuMau.elements.kind.value;
      await CineSnackApi.goi(`/api/admin/snacks/${loai}`, {
        method: "POST",
        body: {
          name: bieuMau.elements.name.value.trim(),
          productType: loai === "products" ? bieuMau.elements.productType.value : null,
          price: Number(bieuMau.elements.price.value),
          status: bieuMau.elements.status.value,
        },
      });
      thongBao("Đã thêm vào danh mục bắp nước.");
      bieuMau.reset();
      capNhatLoaiBapNuoc();
      await taiBapNuoc();
    } catch (suCo) {
      loi(suCo);
    } finally {
      nutGui.disabled = false;
    }
  });
  return { taiDanhSachBapNuoc: taiBapNuoc };
};
