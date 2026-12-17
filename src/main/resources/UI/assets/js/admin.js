"use strict";

(async () => {
  let nguoiDung,
    section = "don";
  const common = CineSnackAdmin.common();
  const { layPhanTu, error: loi } = common;
  const isAdmin = () => nguoiDung?.role === "QUAN_TRI";
  const nguCanh = {
    ...common,
    isAdmin,
    getUser: () => nguoiDung,
    getSection: () => section,
  };
  const { showOrder, loadOrders } = CineSnackAdmin.orders(nguCanh);
  const { loadMovies } = CineSnackAdmin.movies(nguCanh);
  const { taiDanhSachSuatChieu } = CineSnackAdmin.showtimes(nguCanh);
  const { loadSnacks } = CineSnackAdmin.snacks(nguCanh);
  const { loadPickups } = CineSnackAdmin.pickups(nguCanh);
  const { loadDiscounts } = CineSnackAdmin.discounts(nguCanh);
  const { loadStaff } = CineSnackAdmin.staff(nguCanh);
  const { loadReviews } = CineSnackAdmin.sepayReview(nguCanh);
  const { taiHoanTien } = CineSnackAdmin.hoanTien(nguCanh);
  const { taiHangThanhVien } = CineSnackAdmin.hangThanhVien(nguCanh);
  const { taiNhatKy } = CineSnackAdmin.nhatKy(nguCanh);
  layPhanTu("admin-workspace").addEventListener("click", (event) => {
    const toggle = event.target.closest("button[data-form-toggle]");
    if (!toggle) return;
    const bieuMau = layPhanTu(toggle.getAttribute("aria-controls"));
    const opening = bieuMau.hidden;
    bieuMau.hidden = !opening;
    toggle.setAttribute("aria-expanded", String(opening));
    if (opening) bieuMau.querySelector("input:not([type=hidden]), select").focus();
  });
  const taiBaoCao = () => CineSnackReport.taiBaoCao();
  const cacMucQuanTri = {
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
      load: loadReviews,
    },
    don: {
      title: "Đơn hàng",
      description: "Tra cứu đơn của khách hàng và khách vãng lai, đối chiếu trước khi nhận tiền.",
      adminOnly: false,
      load: loadOrders,
    },
    phim: {
      title: "Phim tại rạp",
      description: "Quản lý danh mục, nội dung và trạng thái phim.",
      adminOnly: true,
      load: loadMovies,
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
      load: loadSnacks,
    },
    giamgia: {
      title: "Mã giảm giá",
      description: "Quản lý mức giảm, thời hạn và lượt sử dụng mã.",
      adminOnly: true,
      load: loadDiscounts,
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
      load: loadStaff,
    },
    giao: {
      title: "Giao bắp nước",
      description: "Các món đã thanh toán đang chờ khách nhận.",
      adminOnly: false,
      load: loadPickups,
    },
  };
  async function openSection(maSo) {
    if (!Object.hasOwn(cacMucQuanTri, maSo)) return;
    const muc = cacMucQuanTri[maSo];
    if (!nguoiDung || (muc.adminOnly && !isAdmin())) return;
    section = maSo;
    layPhanTu("quan-tri-tieu-de").textContent = muc.title;
    const menu = layPhanTu("ops-menu");
    const hadMenuFocus = layPhanTu("ops-navigation").contains(document.activeElement);
    menu.textContent = layPhanTu("admin-role").textContent + " · " + muc.title;
    menu.setAttribute("aria-expanded", "false");
    if (hadMenuFocus && menu.offsetWidth) menu.focus();
    layPhanTu("quan-tri-phu").textContent = muc.description;
    document.querySelectorAll(".quan-tri-muc").forEach((panel) => {
      panel.hidden = panel.id !== "muc-" + maSo;
    });
    document.querySelectorAll("[data-muc]").forEach((nut) => {
      nut.setAttribute("aria-pressed", String(nut.dataset.muc === maSo));
    });
    await muc.load();
  }
  layPhanTu("ops-menu").addEventListener("click", (event) => {
    const menu = event.currentTarget;
    menu.setAttribute("aria-expanded", String(menu.getAttribute("aria-expanded") !== "true"));
  });
  layPhanTu("ops-navigation").addEventListener("click", (event) => {
    const nut = event.target.closest("button[data-muc]");
    if (!nut) return;
    const duongDan = new URL(location.href);
    duongDan.searchParams.delete("code");
    duongDan.searchParams.set("muc", nut.dataset.muc);
    history.replaceState(history.state, "", duongDan);
    openSection(nut.dataset.muc).catch(loi);
  });
  layPhanTu("admin-logout").addEventListener("click", async () => {
    layPhanTu("admin-logout").disabled = true;
    try {
      await CineSnackApi.dangXuat();
      location.href = "index.html";
    } catch (err) {
      loi(err);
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
    layPhanTu("admin-role").textContent = isAdmin() ? "Quản trị viên" : "Nhân viên quầy";
    layPhanTu("admin-email").textContent = nguoiDung.email;
    layPhanTu("admin-logout").hidden = false;
    layPhanTu("quan-tri-ngay").textContent = new Intl.DateTimeFormat("vi-VN", {
      timeZone: "Asia/Ho_Chi_Minh",
    }).format(new Date());
    document.querySelectorAll("[data-admin-only]").forEach((node) => (node.hidden = !isAdmin()));
    document
      .querySelectorAll("[data-staff-only]")
      .forEach((node) => (node.hidden = nguoiDung.role !== "NHAN_VIEN"));
    CineSnackWorkspace.render(layPhanTu("ops-navigation"), nguoiDung.role, true);
    layPhanTu("admin-workspace").hidden = false;
    const params = new URLSearchParams(location.search);
    const ma = params.get("code");
    if (ma && /^[A-Za-z0-9]{1,30}$/.test(ma)) {
      await openSection("don");
      await showOrder(ma);
    } else {
      const muc = params.get("muc");
      const allowed =
        Object.hasOwn(cacMucQuanTri, muc) && (isAdmin() || !cacMucQuanTri[muc].adminOnly);
      await openSection(allowed ? muc : isAdmin() ? "phim" : "don");
    }
  } catch (err) {
    loi(err);
  }
})().catch((err) => {
  const message = document.getElementById("admin-loi");
  message.textContent = "Không mở được giao diện quản trị. " + err.message;
  message.focus();
});
