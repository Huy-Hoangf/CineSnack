"use strict";
window.CineSnackAdmin = window.CineSnackAdmin || {};
window.CineSnackAdmin.staff = (nguCanh) => {
  const { layPhanTu, taoPhanTu, error: loi, notice: thongBao, button: nut, badge: nhanTrangThai, field: truong } = nguCanh;
  async function taiNhanVien() {
    const duLieu = await CineSnackApi.goi("/api/admin/staff");
    const danhSach = layPhanTu("nhanvien-list");
    danhSach.replaceChildren();
    if (!duLieu.length) danhSach.append(taoPhanTu("p", "Chưa có nhân viên."));
    for (const [viTri, nhanVien] of duLieu.entries()) {
      const hang = taoPhanTu("article", undefined, "ops-person");
      const danhTinh = taoPhanTu("div");
      danhTinh.append(
        taoPhanTu("small", "STT " + (viTri + 1)),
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
          "workspace-badge " + (dangHoatDong ? "paid" : "closed"),
        ),
      );
      if (nhanVien.role === "NHAN_VIEN")
        hang.append(
          nut(
            dangHoatDong ? "Khóa tài khoản" : "Mở khóa",
            async () => {
              if (dangHoatDong && !confirm("Khóa tài khoản của " + nhanVien.name + "?"))
                return;
              await CineSnackApi.goi(`/api/admin/staff/${nhanVien.id}/status`, {
                method: "PUT",
                body: {
                  status:
                    nhanVien.status === "HOAT_DONG"
                      ? "NGUNG_HOAT_DONG"
                      : "HOAT_DONG",
                },
              });
              await taiNhanVien();
            },
            { destructive: dangHoatDong },
          ),
        );
      danhSach.append(hang);
    }
  }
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
  return { loadStaff: taiNhanVien };
};
