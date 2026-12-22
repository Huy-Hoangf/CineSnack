"use strict";

window.CineSnackQuanTri = window.CineSnackQuanTri || {};
window.CineSnackQuanTri.giaoMon = (nguCanh) => {
  const {
    layPhanTu,
    taoPhanTu,
    error: loi,
    notice: thongBao,
    button: nut,
    badge: nhanTrangThai,
  } = nguCanh;
  layPhanTu("giao-scan-form").addEventListener("submit", async (suKien) => {
    suKien.preventDefault();
    const nutGui = suKien.currentTarget.querySelector('[type="submit"]');
    if (nutGui.disabled) return;
    nutGui.disabled = true;
    const ketQua = layPhanTu("giao-scan-result");
    ketQua.dataset.state = "pending";
    ketQua.textContent = "Đang xác nhận hóa đơn…";
    try {
      const phanHoi = await CineSnackApi.goi("/api/admin/orders/snack-pickups/scan", {
        method: "POST",
        body: {
          code: layPhanTu("giao-scan-code").value.trim(),
        },
      });
      ketQua.dataset.state = "success";
      ketQua.textContent = `Đã giao ${phanHoi.deliveredLines} dòng món còn chờ của hóa đơn.`;
      layPhanTu("giao-scan-code").value = "";
      try {
        await taiDonCanGiao();
      } catch (suCo) {
        ketQua.textContent += " Chưa tải lại được hàng chờ: " + suCo.message;
      }
    } catch (suCo) {
      ketQua.dataset.state = "error";
      ketQua.textContent = suCo.message;
    } finally {
      nutGui.disabled = false;
      layPhanTu("giao-scan-code").focus();
    }
  });
  const danhSachGiao = layPhanTu("giao-list");
  const hopThoaiGiao = layPhanTu("hop-giao-mon");
  const phieuGiao = document.querySelector(".phieu-giao");
  const quayNho = matchMedia("(max-width: 700px)");
  let donCanGiao = new Map(),
    maGiaoDangChon = null,
    lanTaiGiao = 0;
  hopThoaiGiao.addEventListener("close", () => {
    layPhanTu("vung-phieu-giao").append(phieuGiao);
    const dangChon = danhSachGiao.querySelector('[aria-pressed="true"]');
    (dangChon || layPhanTu("giao-refresh")).focus();
  });
  quayNho.addEventListener("change", () => {
    if (!quayNho.matches && hopThoaiGiao.open) hopThoaiGiao.close();
  });
  function hienPhieuGiao() {
    const phieu = layPhanTu("giao-phieu");
    phieu.replaceChildren();
    const cacMuc = donCanGiao.get(maGiaoDangChon);
    if (!cacMuc) {
      phieu.append(
        taoPhanTu(
          "p",
          "Chọn đơn trong hàng chờ để xem số lượng và xác nhận từng món.",
          "chua-co-don-giao",
        ),
      );
      return;
    }
    const tieuDe = taoPhanTu("div", undefined, "dau-phieu-giao");
    tieuDe.append(
      taoPhanTu("strong", maGiaoDangChon, "ma-nhan-mon"),
      nhanTrangThai("Còn " + cacMuc.length + " dòng món"),
    );
    const thuDienTu = cacMuc.find((muc) => muc.email)?.email;
    if (thuDienTu) tieuDe.append(taoPhanTu("small", thuDienTu));
    phieu.append(tieuDe);
    const phanHoi = taoPhanTu("p");
    phanHoi.setAttribute("role", "status");
    for (const muc of cacMuc) {
      const hang = taoPhanTu("div", undefined, "dong-giao-mon");
      const nutGiao = nut("Giao món này", async () => {
        try {
          await CineSnackApi.goi(
            `/api/admin/orders/${encodeURIComponent(muc.orderCode)}/snacks/${muc.itemId}/deliver`,
            {
              method: "POST",
            },
          );
        } catch (suCo) {
          phanHoi.textContent = suCo.message;
          return;
        }
        const thongDiep = `Đã giao ${muc.quantity} × ${muc.name} của đơn ${muc.orderCode}.`;
        thongBao(thongDiep);
        let ketQua = thongDiep;
        try {
          await taiDonCanGiao();
        } catch (suCo) {
          const conLai = (donCanGiao.get(muc.orderCode) || []).filter(
            (dong) => dong.itemId !== muc.itemId,
          );
          if (conLai.length) donCanGiao.set(muc.orderCode, conLai);
          else donCanGiao.delete(muc.orderCode);
          hienQuayGiao();
          ketQua += " Chưa tải lại được hàng chờ: " + suCo.message;
          thongBao(ketQua);
        }
        if (hopThoaiGiao.open && maGiaoDangChon === muc.orderCode)
          layPhanTu("giao-phieu").querySelector('[role="status"]').textContent = ketQua;
      });
      nutGiao.setAttribute(
        "aria-label",
        `Giao món này ${muc.quantity} × ${muc.name}, đơn ${muc.orderCode}`,
      );
      hang.append(
        taoPhanTu("strong", muc.quantity + " ×", "so-luong-giao"),
        taoPhanTu("span", muc.name),
        nutGiao,
      );
      phieu.append(hang);
    }
    phieu.append(phanHoi);
  }
  async function taiDonCanGiao() {
    const lanTai = ++lanTaiGiao;
    const soLuong = layPhanTu("dem-don-giao");
    soLuong.textContent = "Đang tải hàng chờ…";
    try {
      const duLieu = await CineSnackApi.goi("/api/admin/orders/snack-pickups");
      if (lanTai !== lanTaiGiao) return;
      const donHang = new Map();
      for (const muc of duLieu) {
        if (!donHang.has(muc.orderCode)) donHang.set(muc.orderCode, []);
        donHang.get(muc.orderCode).push(muc);
      }
      donCanGiao = donHang;
      hienQuayGiao();
    } catch (suCo) {
      if (lanTai !== lanTaiGiao) return;
      soLuong.textContent = "Không tải được hàng chờ. Hãy thử tải lại.";
      throw suCo;
    }
  }
  function hienQuayGiao() {
    const dangDungPhieu = phieuGiao.contains(document.activeElement) || hopThoaiGiao.open;
    const maDangChon = document.activeElement.dataset.pickup;
    if (!donCanGiao.has(maGiaoDangChon)) maGiaoDangChon = null;
    layPhanTu("dem-don-giao").textContent = donCanGiao.size
      ? `Có ${donCanGiao.size} đơn trong hàng chờ`
      : "";
    danhSachGiao.replaceChildren();
    for (const [ma, cacMuc] of donCanGiao) {
      const nutChon = taoPhanTu("button", undefined, "don-giao");
      nutChon.type = "button";
      nutChon.dataset.pickup = ma;
      nutChon.setAttribute("aria-pressed", String(ma === maGiaoDangChon));
      nutChon.setAttribute("aria-controls", "giao-phieu");
      nutChon.append(
        taoPhanTu("strong", ma),
        taoPhanTu("span", `${cacMuc.length} dòng món`),
        nhanTrangThai("Chờ nhận"),
      );
      nutChon.addEventListener("click", () => {
        danhSachGiao.querySelector('[aria-pressed="true"]')?.setAttribute("aria-pressed", "false");
        maGiaoDangChon = ma;
        nutChon.setAttribute("aria-pressed", "true");
        hienPhieuGiao();
        if (quayNho.matches) {
          hopThoaiGiao.append(phieuGiao);
          hopThoaiGiao.showModal();
        }
        layPhanTu("pickup-slip-title").focus();
      });
      danhSachGiao.append(nutChon);
    }
    if (!donCanGiao.size)
      danhSachGiao.append(taoPhanTu("p", "Không có đơn chờ nhận.", "chua-co-don-giao"));
    hienPhieuGiao();
    if (!maGiaoDangChon && hopThoaiGiao.open) hopThoaiGiao.close();
    else if (dangDungPhieu)
      (maGiaoDangChon ? layPhanTu("pickup-slip-title") : layPhanTu("giao-refresh")).focus();
    else if (maDangChon)
      (
        danhSachGiao.querySelector(`[data-pickup="${CSS.escape(maDangChon)}"]`) ||
        layPhanTu("giao-refresh")
      ).focus();
  }
  layPhanTu("giao-refresh").addEventListener("click", () => taiDonCanGiao().catch(loi));
  return {
    taiDanhSachGiao: taiDonCanGiao,
  };
};
