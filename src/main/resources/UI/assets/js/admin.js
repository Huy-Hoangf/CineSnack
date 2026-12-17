"use strict";
(async () => {
  let user, section = "don";
  const common = CineSnackAdmin.common();
  const { layPhanTu, error } = common;
  const isAdmin = () => user?.role === "QUAN_TRI";
  const context = {
    ...common, isAdmin, getUser: () => user, getSection: () => section,
  };
  const { showOrder, loadOrders } = CineSnackAdmin.orders(context);
  const { loadMovies } = CineSnackAdmin.movies(context);
  const { taiDanhSachSuatChieu } = CineSnackAdmin.showtimes(context);
  const { loadSnacks } = CineSnackAdmin.snacks(context);
  const { loadPickups } = CineSnackAdmin.pickups(context);
  const { loadDiscounts } = CineSnackAdmin.discounts(context);
  const { loadStaff } = CineSnackAdmin.staff(context);
  const { loadReviews } = CineSnackAdmin.sepayReview(context);
  const { taiHoanTien } = CineSnackAdmin.hoanTien(context);
  layPhanTu("admin-workspace").addEventListener("click", (event) => {
    const toggle = event.target.closest("button[data-form-toggle]");
    if (!toggle) return;
    const form = layPhanTu(toggle.getAttribute("aria-controls"));
    const opening = form.hidden;
    form.hidden = !opening;
    toggle.setAttribute("aria-expanded", String(opening));
    if (opening) form.querySelector("input:not([type=hidden]), select").focus();
  });
  const taiBaoCao = () => CineSnackReport.taiBaoCao();
  const cacMucQuanTri = {
    hoantien: { title: "Hoàn tiền", description: "Đối chiếu dịch vụ bị hủy và ghi nhận chứng từ hoàn tiền thực tế.", adminOnly: true, load: taiHoanTien },
    doisoat: { title: "Đối soát SePay", description: "Đối chiếu giao dịch bất thường và ghi nhận kết quả xử lý thủ công.", adminOnly: true, load: loadReviews },
    don: {
      title: "Đơn hàng",
      description:
        "Tra cứu đơn của user và guest, đối chiếu trước khi nhận tiền.",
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
      description:
        "Tạo tài khoản vận hành theo vai trò và khóa hoặc mở khóa nhân viên.",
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

  async function openSection(id) {
    if (!Object.hasOwn(cacMucQuanTri, id)) return;
    const muc = cacMucQuanTri[id];
    if (!user || (muc.adminOnly && !isAdmin())) return;
    section = id;
    layPhanTu("quan-tri-tieu-de").textContent = muc.title;
    const menu = layPhanTu("ops-menu");
    const hadMenuFocus = layPhanTu("ops-navigation").contains(
      document.activeElement,
    );
    menu.textContent = layPhanTu("admin-role").textContent + " · " + muc.title;
    menu.setAttribute("aria-expanded", "false");
    if (hadMenuFocus && menu.offsetWidth) menu.focus();
    layPhanTu("quan-tri-phu").textContent = muc.description;
    document.querySelectorAll(".quan-tri-muc").forEach((panel) => {
      panel.hidden = panel.id !== "muc-" + id;
    });
    document.querySelectorAll("[data-muc]").forEach((button) => {
      button.setAttribute("aria-pressed", String(button.dataset.muc === id));
    });
    await muc.load();
  }
  layPhanTu("ops-menu").addEventListener("click", (event) => {
    const menu = event.currentTarget;
    menu.setAttribute(
      "aria-expanded",
      String(menu.getAttribute("aria-expanded") !== "true"),
    );
  });
  layPhanTu("ops-navigation").addEventListener("click", (event) => {
    const button = event.target.closest("button[data-muc]");
    if (!button) return;
    const url = new URL(location.href);
    url.searchParams.delete("code");
    url.searchParams.set("muc", button.dataset.muc);
    history.replaceState(history.state, "", url);
    openSection(button.dataset.muc).catch(error);
  });
  layPhanTu("admin-logout").addEventListener("click", async () => {
    layPhanTu("admin-logout").disabled = true;
    try {
      await CineSnackApi.dangXuat();
      location.href = "index.html";
    } catch (err) {
      error(err);
      layPhanTu("admin-logout").disabled = false;
    }
  });
  try {
    user = await CineSnackApi.taiKhoan();
    if (!user) {
      layPhanTu("admin-login").hidden = false;
      return;
    }
    if (!["NHAN_VIEN", "QUAN_TRI"].includes(user.role)) {
      error(new Error("Tài khoản không có quyền vào không gian làm việc."));
      return;
    }
    layPhanTu("admin-role").textContent = isAdmin()
      ? "Quản trị viên"
      : "Nhân viên quầy";
    layPhanTu("admin-email").textContent = user.email;
    layPhanTu("admin-logout").hidden = false;
    layPhanTu("quan-tri-ngay").textContent = new Intl.DateTimeFormat("vi-VN", {
      timeZone: "Asia/Ho_Chi_Minh",
    }).format(new Date());
    document
      .querySelectorAll("[data-admin-only]")
      .forEach((node) => (node.hidden = !isAdmin()));
    document
      .querySelectorAll("[data-staff-only]")
      .forEach((node) => (node.hidden = user.role !== "NHAN_VIEN"));
    CineSnackWorkspace.render(layPhanTu("ops-navigation"), user.role, true);
    layPhanTu("admin-workspace").hidden = false;
    const params = new URLSearchParams(location.search);
    const code = params.get("code");
    if (code && /^[A-Za-z0-9]{1,30}$/.test(code)) {
      await openSection("don");
      await showOrder(code);
    } else {
      const muc = params.get("muc");
      const allowed = Object.hasOwn(cacMucQuanTri, muc) &&
        (isAdmin() || !cacMucQuanTri[muc].adminOnly);
      await openSection(allowed ? muc : isAdmin() ? "phim" : "don");
    }
  } catch (err) {
    error(err);
  }
})().catch((err) => {
  const message = document.getElementById("admin-loi");
  message.textContent = "Không mở được giao diện quản trị. " + err.message;
  message.focus();
});
