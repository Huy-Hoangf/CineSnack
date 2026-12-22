"use strict";
window.CineSnackQuanTri = window.CineSnackQuanTri || {};
window.CineSnackQuanTri.nhanVien = (nguCanh) => {
  const {
    layPhanTu,
    taoPhanTu,
    error: loi,
    notice: thongBao,
    button: nut,
    badge: nhanTrangThai,
    field: truong,
  } = nguCanh;
  let trang = 0,
    tuTim = "",
    phienBan = 0;
  const soLuong = 20;
  function taoSuaTen(nhanVien) {
    const bieuMau = taoPhanTu("form", undefined, "mau-nhap-lieu");
    bieuMau.hidden = true;
    const nhan = taoPhanTu("label", "Họ tên mới");
    const ten = taoPhanTu("input");
    ten.value = nhanVien.name;
    ten.required = true;
    ten.maxLength = 100;
    nhan.append(ten);
    const luu = taoPhanTu("button", "Lưu họ tên", "nut-tai-khoan");
    luu.type = "submit";
    const huy = nut("Hủy sửa", () => {
      bieuMau.hidden = true;
      sua.focus();
    });
    bieuMau.append(nhan, luu, huy);
    const sua = nut("Sửa họ tên", () => {
      bieuMau.hidden = false;
      ten.focus();
    });
    bieuMau.addEventListener("submit", async (suKien) => {
      suKien.preventDefault();
      if (luu.disabled) return;
      if (!ten.value.trim()) {
        ten.setCustomValidity("Vui lòng nhập họ tên.");
        ten.reportValidity();
        return;
      }
      ten.setCustomValidity("");
      luu.disabled = huy.disabled = true;
      try {
        await CineSnackApi.goi(`/api/admin/staff/${nhanVien.id}/name`, {
          method: "PUT",
          body: { name: ten.value.trim() },
        });
        await taiNhanVien();
        thongBao("Đã cập nhật họ tên nhân viên.");
      } catch (suCo) {
        loi(suCo);
      } finally {
        luu.disabled = huy.disabled = false;
      }
    });
    ten.addEventListener("input", () => ten.setCustomValidity(""));
    return [sua, bieuMau];
  }
  function taoNhatKy(nhanVien) {
    const noiDung = taoPhanTu("div");
    noiDung.hidden = true;
    const nutXem = nut("Nhật ký", async () => {
      if (!noiDung.hidden) {
        noiDung.hidden = true;
        return;
      }
      noiDung.hidden = false;
      noiDung.textContent = "Đang tải nhật ký…";
      try {
        const ds = await CineSnackApi.goi(`/api/admin/staff/${nhanVien.id}/history`);
        noiDung.replaceChildren();
        if (!ds.length) noiDung.textContent = "Chưa có thay đổi được ghi nhận.";
        const tenHanhDong = { KHOA: "Khóa tài khoản", MO_KHOA: "Mở khóa", SUA_TEN: "Sửa họ tên" };
        const tenTrangThai = { HOAT_DONG: "Hoạt động", NGUNG_HOAT_DONG: "Đã khóa" };
        for (const muc of ds)
          noiDung.append(
            taoPhanTu(
              "p",
              (tenHanhDong[muc.action] || muc.action) +
                ": " +
                (muc.action === "SUA_TEN"
                  ? muc.oldValue
                  : tenTrangThai[muc.oldValue] || muc.oldValue) +
                " → " +
                (muc.action === "SUA_TEN"
                  ? muc.newValue
                  : tenTrangThai[muc.newValue] || muc.newValue) +
                " · Quản trị #" +
                muc.adminId +
                " · " +
                new Date(muc.createdAt).toLocaleString("vi-VN"),
            ),
          );
      } catch (suCo) {
        noiDung.textContent = "Chưa tải được nhật ký. Đóng và mở lại để thử lại.";
        throw suCo;
      }
    });
    return [nutXem, noiDung];
  }
  async function taiNhanVien() {
    const lanTai = ++phienBan;
    const danhSach = layPhanTu("nhanvien-list");
    layPhanTu("nhanvien-prev").disabled = true;
    layPhanTu("nhanvien-next").disabled = true;
    layPhanTu("nhanvien-status").textContent = "Đang tải nhân viên…";
    let duLieu;
    try {
      duLieu = await CineSnackApi.goi(
        `/api/admin/staff?q=${encodeURIComponent(tuTim)}&page=${trang}&size=${soLuong}`,
      );
    } catch (suCo) {
      if (lanTai !== phienBan) return;
      layPhanTu("nhanvien-status").textContent = "Chưa tải được nhân viên.";
      danhSach.replaceChildren(nut("Thử lại", taiNhanVien));
      loi(suCo);
      return;
    }
    if (lanTai !== phienBan) return;
    layPhanTu("nhanvien-status").textContent = duLieu.length
      ? "Đã tải " + duLieu.length + " tài khoản."
      : "Không có tài khoản phù hợp.";
    layPhanTu("nhanvien-prev").disabled = trang === 0;
    layPhanTu("nhanvien-next").disabled = duLieu.length < soLuong;
    layPhanTu("nhanvien-page").textContent = "Trang " + (trang + 1);
    danhSach.replaceChildren();
    if (!duLieu.length) danhSach.append(taoPhanTu("p", "Chưa có nhân viên."));
    for (const [viTri, nhanVien] of duLieu.entries()) {
      const hang = taoPhanTu("article", undefined, "thong-tin-nguoi-dung");
      const danhTinh = taoPhanTu("div");
      danhTinh.append(
        taoPhanTu("small", "STT " + (trang * soLuong + viTri + 1)),
        taoPhanTu("strong", nhanVien.name),
        taoPhanTu("small", nhanVien.email),
      );
      const dangHoatDong = nhanVien.status === "HOAT_DONG";
      hang.append(
        danhTinh,
        taoPhanTu("span", nhanVien.role === "QUAN_TRI" ? "Quản trị" : "Nhân viên"),
        taoPhanTu(
          "span",
          dangHoatDong ? "Đang hoạt động" : "Đã khóa",
          "nhan-van-hanh " + (dangHoatDong ? "paid" : "closed"),
        ),
      );
      if (nhanVien.role === "NHAN_VIEN") {
        hang.append(
          nut(
            dangHoatDong ? "Khóa tài khoản" : "Mở khóa",
            async () => {
              if (dangHoatDong && !confirm("Khóa tài khoản của " + nhanVien.name + "?")) return;
              await CineSnackApi.goi(`/api/admin/staff/${nhanVien.id}/status`, {
                method: "PUT",
                body: {
                  status: nhanVien.status === "HOAT_DONG" ? "NGUNG_HOAT_DONG" : "HOAT_DONG",
                },
              });
              await taiNhanVien();
            },
            { destructive: dangHoatDong },
          ),
        );
        hang.append(...taoSuaTen(nhanVien), ...taoNhatKy(nhanVien));
      }
      danhSach.append(hang);
    }
  }
  layPhanTu("nhanvien-search").addEventListener("submit", async (suKien) => {
    suKien.preventDefault();
    tuTim = layPhanTu("nhanvien-q").value.trim();
    trang = 0;
    await taiNhanVien();
  });
  layPhanTu("nhanvien-search").addEventListener("reset", async () => {
    tuTim = "";
    trang = 0;
    await taiNhanVien();
  });
  layPhanTu("nhanvien-prev").addEventListener("click", async () => {
    if (trang > 0) {
      trang--;
      await taiNhanVien();
    }
  });
  layPhanTu("nhanvien-next").addEventListener("click", async () => {
    trang++;
    await taiNhanVien();
  });
  layPhanTu("nhanvien-form").addEventListener("submit", async (suKien) => {
    suKien.preventDefault();
    const bieuMau = suKien.currentTarget;
    const nutGui = bieuMau.querySelector('[type="submit"]');
    nutGui.disabled = true;
    try {
      await CineSnackApi.goi("/api/admin/staff", {
        method: "POST",
        body: {
          name: truong(bieuMau, "name").value.trim(),
          email: truong(bieuMau, "email").value.trim(),
          password: truong(bieuMau, "password").value,
          role: truong(bieuMau, "role").value,
        },
      });
      bieuMau.reset();
      await taiNhanVien();
      thongBao("Đã tạo tài khoản vận hành.");
    } catch (suCo) {
      loi(suCo);
    } finally {
      nutGui.disabled = false;
    }
  });
  return { taiDanhSachNhanVien: taiNhanVien };
};
