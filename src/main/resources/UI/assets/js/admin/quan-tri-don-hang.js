"use strict";
window.CineSnackQuanTri = window.CineSnackQuanTri || {};
window.CineSnackQuanTri.donHang = (nguCanh) => {
  const {
    layPhanTu,
    taoPhanTu,
    nhan,
    error: loi,
    button: nut,
    cell: o,
    badge: nhanTrangThai,
  } = nguCanh;
  let trang = 0,
    lanTaiDanhSach = 0,
    lanTaiChiTiet = 0;
  async function hienDonHang(ma) {
    const lanTai = ++lanTaiChiTiet;
    layPhanTu("admin-loi").textContent = "";
    await CineSnackDonHang.hienChiTiet(
      layPhanTu("don-chi-tiet"),
      ma,
      nguCanh.layNguoiDung(),
      taiDonHang,
      () => lanTai === lanTaiChiTiet,
    );
    if (lanTai !== lanTaiChiTiet) return;
    layPhanTu("don-chi-tiet-tieu-de").textContent = "Đơn " + ma;
    if (!layPhanTu("don-hop").open) layPhanTu("don-hop").showModal();
  }
  layPhanTu("don-hop").addEventListener("close", () => lanTaiChiTiet++);
  async function taiDonHang() {
    const lanTai = ++lanTaiDanhSach;
    const tuKhoa = layPhanTu("quan-tri-don-tim").value.trim(),
      trangThai = layPhanTu("don-trang-thai").value;
    const ds = await CineSnackApi.goi(
      `/api/admin/orders?page=${trang}&size=20&q=${encodeURIComponent(tuKhoa)}&status=${encodeURIComponent(trangThai)}`,
    );
    if (lanTai !== lanTaiDanhSach) return;
    const thanBang = layPhanTu("quan-tri-don");
    const maDangChon = thanBang.contains(document.activeElement)
      ? document.activeElement.dataset.don
      : null;
    thanBang.replaceChildren();
    if (!ds.length) {
      const hang = taoPhanTu("tr");
      o(hang, "Không có đơn phù hợp trên trang này.").colSpan = 6;
      thanBang.append(hang);
    }
    for (const [viTri, donHang] of ds.entries()) {
      const hang = taoPhanTu("tr");
      o(hang, trang * 20 + viTri + 1);
      const dauTien = o(hang);
      dauTien.append(
        taoPhanTu("strong", donHang.code),
        taoPhanTu("small", donHang.email),
        nhanTrangThai(donHang.userId == null ? "Khách vãng lai" : "Thành viên", "neutral"),
      );
      o(hang, CineSnack.dinhDangSuat(donHang.createdAt));
      o(hang, CineSnack.dinhDangTien(donHang.total));
      o(hang).append(
        nhanTrangThai(
          nhan[donHang.status] || donHang.status,
          donHang.status === "DA_THANH_TOAN"
            ? "paid"
            : donHang.status === "CHO_THANH_TOAN"
              ? "pending"
              : "closed",
        ),
      );
      o(hang).append(
        nut("Xem đơn", () => hienDonHang(donHang.code), {
          don: donHang.code,
        }),
      );
      thanBang.append(hang);
    }
    if (maDangChon) {
      const cungDonHang = thanBang.querySelector(`[data-don="${CSS.escape(maDangChon)}"]`);
      (cungDonHang ?? layPhanTu("quan-tri-don-tim")).focus({
        preventScroll: true,
      });
    }
    const choThanhToan = ds.filter((donHang) => donHang.status === "CHO_THANH_TOAN").length;
    const daThanhToan = ds.filter((donHang) => donHang.status === "DA_THANH_TOAN").length;
    layPhanTu("don-so").textContent =
      `Trang ${trang + 1} · ${ds.length} đơn · ${choThanhToan} chờ thanh toán · ${daThanhToan} đã thanh toán`;
    layPhanTu("admin-truoc").disabled = trang === 0;
    layPhanTu("admin-sau").disabled = ds.length < 20;
  }
  layPhanTu("don-search-form").addEventListener("submit", (suKien) => {
    suKien.preventDefault();
    trang = 0;
    taiDonHang().catch(loi);
  });
  let henGioTim;
  layPhanTu("quan-tri-don-tim").addEventListener("input", () => {
    clearTimeout(henGioTim);
    henGioTim = setTimeout(() => {
      trang = 0;
      taiDonHang().catch(loi);
    }, 250);
  });
  layPhanTu("don-trang-thai").addEventListener("change", () => {
    trang = 0;
    capNhatBoLocNhanh();
    taiDonHang().catch(loi);
  });
  function capNhatBoLocNhanh() {
    document.querySelectorAll("[data-loc-don]").forEach((nut) => {
      nut.setAttribute(
        "aria-pressed",
        String(nut.dataset.locDon === layPhanTu("don-trang-thai").value),
      );
    });
  }
  document.querySelectorAll("[data-loc-don]").forEach((nut) => {
    nut.addEventListener("click", () => {
      layPhanTu("don-trang-thai").value = nut.dataset.locDon;
      trang = 0;
      capNhatBoLocNhanh();
      taiDonHang().catch(loi);
    });
  });
  layPhanTu("admin-refresh").addEventListener("click", () => taiDonHang().catch(loi));
  setInterval(() => {
    if (nguCanh.layMuc() === "don" && !document.hidden && nguCanh.layNguoiDung())
      taiDonHang().catch(loi);
  }, 10000);
  for (const [ma, doLech] of [
    ["admin-truoc", -1],
    ["admin-sau", 1],
  ])
    layPhanTu(ma).addEventListener("click", () => {
      trang = Math.max(0, trang + doLech);
      taiDonHang().catch(loi);
    });
  return { moDonHang: hienDonHang, taiDanhSachDon: taiDonHang };
};
