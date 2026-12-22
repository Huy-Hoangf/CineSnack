"use strict";

(async () => {
  let nguoiDung,
    mucHienThi = "don";
  const dungChung = CineSnackQuanTri.dungChung();
  const { layPhanTu, error: loi } = dungChung;
  const laQuanTri = () => nguoiDung?.role === "QUAN_TRI";
  const nguCanh = {
    ...dungChung,
    laQuanTri,
    layNguoiDung: () => nguoiDung,
    layMuc: () => mucHienThi,
  };
  const { moDonHang, taiDanhSachDon } = CineSnackQuanTri.donHang(nguCanh);
  const { taiDanhSachPhim } = CineSnackQuanTri.phim(nguCanh);
  const { taiDanhSachSuatChieu } = CineSnackQuanTri.suatChieu(nguCanh);
  const { taiDanhSachBapNuoc } = CineSnackQuanTri.bapNuoc(nguCanh);
  const { taiDanhSachGiao } = CineSnackQuanTri.giaoMon(nguCanh);
  const { taiDanhSachUuDai } = CineSnackQuanTri.uuDai(nguCanh);
  const { taiDanhSachNhanVien } = CineSnackQuanTri.nhanVien(nguCanh);
  const { taiDoiSoat } = CineSnackQuanTri.doiSoat(nguCanh);
  const { taiHoanTien } = CineSnackQuanTri.hoanTien(nguCanh);
  const { taiHangThanhVien } = CineSnackQuanTri.hangThanhVien(nguCanh);
  const { taiNhatKy } = CineSnackQuanTri.nhatKy(nguCanh);
  const { taiYeuCau, batDauTheoDoi } = CineSnackQuanTri.duyetInLai(nguCanh);
  layPhanTu("khu-quan-tri").addEventListener("click", (suKien) => {
    const chuyenTrangThai = suKien.target.closest("button[data-form-toggle]");
    if (!chuyenTrangThai) return;
    const bieuMau = layPhanTu(chuyenTrangThai.getAttribute("aria-controls"));
    const dangMo = bieuMau.hidden;
    bieuMau.hidden = !dangMo;
    chuyenTrangThai.setAttribute("aria-expanded", String(dangMo));
    if (dangMo) bieuMau.querySelector("input:not([type=hidden]), select").focus();
  });
  const taiBaoCao = () => CineSnackBaoCao.taiBaoCao();
  const cacMucQuanTri = {
    duyetinlai: {
      title: "Duyệt in lại vé",
      description: "Kiểm tra yêu cầu in lại của nhân viên và ghi nhận quyết định.",
      adminOnly: true,
      load: taiYeuCau,
    },
    thanhvien: {title:"Hạng thành viên",description:"Cấu hình ngưỡng và ưu đãi cho đơn mới, giữ nguyên snapshot đơn đã mua.",adminOnly:true,load:taiHangThanhVien},
    nhatky: {
      title: "Nhật ký quản trị",
      description: "Truy vết thay đổi về tiền và vận hành, giữ nguyên lịch sử.",
      adminOnly: true,
      load: taiNhatKy,
    },
    hoantien: {
      title: "Hoàn tiền",
      description: "Đối chiếu dịch vụ bị hủy và ghi nhận chứng từ hoàn tiền thực tế.",
      adminOnly: true,
      load: taiHoanTien,
    },
    doisoat: {
      title: "Đối soát SePay",
      description: "Đối chiếu giao dịch bất thường và ghi nhận kết quả xử lý thủ công.",
      adminOnly: true,
      load: taiDoiSoat,
    },
    don: {
      title: "Đơn hàng",
      description: "Tra cứu đơn của khách hàng và khách vãng lai, đối chiếu trước khi nhận tiền.",
      adminOnly: false,
      load: taiDanhSachDon,
    },
    phim: {
      title: "Phim tại rạp",
      description: "Quản lý danh mục, nội dung và trạng thái phim.",
      adminOnly: true,
      load: taiDanhSachPhim,
    },
    suat: {
      title: "Lịch chiếu",
      description: "Xếp lịch theo phòng, giữ nguyên sơ đồ ghế có sẵn.",
      adminOnly: true,
      load: taiDanhSachSuatChieu,
    },
    bap: {
      title: "Bắp nước",
      description: "Quản lý giá và tình trạng bán.",
      adminOnly: true,
      load: taiDanhSachBapNuoc,
    },
    giamgia: {
      title: "Mã giảm giá",
      description: "Quản lý mức giảm, thời hạn và lượt sử dụng mã.",
      adminOnly: true,
      load: taiDanhSachUuDai,
    },
    baocao: {
      title: "Tổng quan doanh thu",
      description: "Doanh thu theo ngày thanh toán và tiền đã thu cho các suất sắp tới.",
      adminOnly: true,
      load: taiBaoCao,
    },
    nhanvien: {
      title: "Nhân sự",
      description: "Tạo tài khoản vận hành theo vai trò và khóa hoặc mở khóa nhân viên.",
      adminOnly: true,
      load: taiDanhSachNhanVien,
    },
    giao: {
      title: "Giao bắp nước",
      description: "Các món đã thanh toán đang chờ khách nhận.",
      adminOnly: false,
      load: taiDanhSachGiao,
    },
  };
  async function moMuc(maSo) {
    if (!Object.hasOwn(cacMucQuanTri, maSo)) return;
    const muc = cacMucQuanTri[maSo];
    if (!nguoiDung || (muc.adminOnly && !laQuanTri())) return;
    mucHienThi = maSo;
    layPhanTu("quan-tri-tieu-de").textContent = muc.title;
    const trinhDonChinh = layPhanTu("nut-trinh-don");
    const daChonTrinhDon = layPhanTu("dieu-huong-van-hanh").contains(document.activeElement);
    trinhDonChinh.textContent = layPhanTu("admin-role").textContent + " · " + muc.title;
    trinhDonChinh.setAttribute("aria-expanded", "false");
    if (daChonTrinhDon && trinhDonChinh.offsetWidth) trinhDonChinh.focus();
    layPhanTu("quan-tri-phu").textContent = muc.description;
    document.querySelectorAll(".quan-tri-muc").forEach((khungNoiDung) => {
      khungNoiDung.hidden = khungNoiDung.id !== "muc-" + maSo;
    });
    document.querySelectorAll("[data-muc]").forEach((nut) => {
      nut.setAttribute("aria-pressed", String(nut.dataset.muc === maSo));
    });
    await muc.load();
  }
  layPhanTu("nut-trinh-don").addEventListener("click", (suKien) => {
    const trinhDonChinh = suKien.currentTarget;
    trinhDonChinh.setAttribute("aria-expanded", String(trinhDonChinh.getAttribute("aria-expanded") !== "true"));
  });
  layPhanTu("dieu-huong-van-hanh").addEventListener("click", (suKien) => {
    const nut = suKien.target.closest("button[data-muc]");
    if (!nut) return;
    const duongDan = new URL(location.href);
    duongDan.searchParams.delete("code");
    duongDan.searchParams.set("muc", nut.dataset.muc);
    history.replaceState(history.state, "", duongDan);
    moMuc(nut.dataset.muc).catch(loi);
  });
  layPhanTu("admin-logout").addEventListener("click", async () => {
    layPhanTu("admin-logout").disabled = true;
    try {
      await CineSnackApi.dangXuat();
      location.href = "index.html";
    } catch (ngoaiLe) {
      loi(ngoaiLe);
      layPhanTu("admin-logout").disabled = false;
    }
  });
  try {
    nguoiDung = await CineSnackApi.taiKhoan();
    if (!nguoiDung) {
      layPhanTu("admin-login").hidden = false;
      return;
    }
    if (!["NHAN_VIEN", "QUAN_TRI"].includes(nguoiDung.role)) {
      loi(new Error("Tài khoản không có quyền vào không gian làm việc."));
      return;
    }
    layPhanTu("admin-role").textContent = laQuanTri() ? "Quản trị viên" : "Nhân viên quầy";
    layPhanTu("admin-email").textContent = nguoiDung.email;
    layPhanTu("admin-logout").hidden = false;
    layPhanTu("quan-tri-ngay").textContent = new Intl.DateTimeFormat("vi-VN", {
      timeZone: "Asia/Ho_Chi_Minh",
    }).format(new Date());
    document.querySelectorAll("[data-admin-only]").forEach((nutGiaoDien) => (nutGiaoDien.hidden = !laQuanTri()));
    document
      .querySelectorAll("[data-staff-only]")
      .forEach((nutGiaoDien) => (nutGiaoDien.hidden = nguoiDung.role !== "NHAN_VIEN"));
    CineSnackDieuHuong.render(layPhanTu("dieu-huong-van-hanh"), nguoiDung.role, true);
    layPhanTu("khu-quan-tri").hidden = false;
    if (laQuanTri()) batDauTheoDoi();
    const thamSoTruyVan = new URLSearchParams(location.search);
    const ma = thamSoTruyVan.get("code");
    if (ma && /^[A-Za-z0-9]{1,30}$/.test(ma)) {
      await moMuc("don");
      await moDonHang(ma);
    } else {
      const muc = thamSoTruyVan.get("muc");
      const duocPhepThaoTac =
        Object.hasOwn(cacMucQuanTri, muc) && (laQuanTri() || !cacMucQuanTri[muc].adminOnly);
      await moMuc(duocPhepThaoTac ? muc : laQuanTri() ? "baocao" : "don");
    }
  } catch (ngoaiLe) {
    loi(ngoaiLe);
  }
})().catch((ngoaiLe) => {
  const noiDungBao = document.getElementById("admin-loi");
  noiDungBao.textContent = "Không mở được giao diện quản trị. " + ngoaiLe.message;
  noiDungBao.focus();
});
