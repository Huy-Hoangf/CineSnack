"use strict";
window.CineSnackAdmin = window.CineSnackAdmin || {};
window.CineSnackAdmin.snacks = (nguCanh) => {
  const { layPhanTu, taoPhanTu, error: loi, notice: thongBao, button: nut } = nguCanh;
  async function taiBapNuoc() {
    const duLieu = await CineSnackApi.goi("/api/admin/snacks");
    const danhSach = layPhanTu("bap-list");
    danhSach.replaceChildren();
    if (!duLieu.length) danhSach.append(taoPhanTu("p", "Chưa có bắp nước."));
    for (const [viTri, muc] of duLieu.entries()) {
      const bieuMau = taoPhanTu("form", undefined, "workspace-form");
      bieuMau.append(taoPhanTu("small", "STT " + (viTri + 1)));
      const tieuDe = taoPhanTu(
        "strong",
        muc.name + (muc.kind === "COMBO" ? " · Combo" : " · Sản phẩm"),
      );
      const ten = taoPhanTu("input");
      ten.value = muc.name;
      ten.maxLength = 100;
      ten.required = true;
      ten.setAttribute("aria-label", "Tên " + muc.name);
      const loai = taoPhanTu("select");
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
      gia.type = "number";
      gia.min = "0";
      gia.step = "1";
      gia.value = muc.price;
      gia.required = true;
      gia.setAttribute("aria-label", "Giá " + muc.name);
      const trangThai = taoPhanTu("select");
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
      const hang = taoPhanTu("div", undefined, "ops-snack");
      const dongTieuDe = taoPhanTu("div", undefined, "ops-snack-row");
      bieuMau.id = "snack-edit-" + muc.kind + "-" + muc.id;
      bieuMau.hidden = true;
      const nutSua = taoPhanTu("button", "Sửa", "account-button");
      nutSua.type = "button";
      nutSua.dataset.formToggle = "";
      nutSua.setAttribute("aria-label", "Sửa " + muc.name);
      nutSua.setAttribute("aria-controls", bieuMau.id);
      nutSua.setAttribute("aria-expanded", "false");
      dongTieuDe.append(
        tieuDe,
        taoPhanTu("span", CineSnack.dinhDangTien(muc.price)),
        taoPhanTu(
          "small",
          trangThai.selectedOptions[0]?.textContent || muc.status,
        ),
        nutSua,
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
          productType:
            loai === "products" ? bieuMau.elements.productType.value : null,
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
  return { loadSnacks: taiBapNuoc };
};
