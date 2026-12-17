"use strict";

window.CineSnackReport = (() => {
  const bieuMau = document.getElementById("baocao-form");
  const ketQua = document.getElementById("baocao-result");
  const trangThai = document.getElementById("report-status");
  const trangThaiSapToi = document.getElementById("upcoming-revenue-status");
  const ketQuaSapToi = document.getElementById("upcoming-revenue-result");
  const dinhDangTien = (giaTri) => CineSnack.dinhDangTien(giaTri);
  const nhanNgay = (ngay) => ngay.split("-").reverse().join("/");
  let lanTai = 0;
  function taoPhanTu(the, noiDung, tenLop) {
    const phanTu = document.createElement(the);
    if (noiDung != null) phanTu.textContent = noiDung;
    if (tenLop) phanTu.className = tenLop;
    return phanTu;
  }
  function datKhoangNgay(cacNgay) {
    const homNay = new Intl.DateTimeFormat("en-CA", {
      timeZone: "Asia/Ho_Chi_Minh",
    }).format(new Date());
    bieuMau.elements.to.value = homNay;
    const ngayBatDau = new Date(homNay + "T00:00:00Z");
    ngayBatDau.setUTCDate(ngayBatDau.getUTCDate() - cacNgay + 1);
    bieuMau.elements.from.value = ngayBatDau.toISOString().slice(0, 10);
  }
  function bieuDoDoanhThuThuc(cacNgay) {
    const khung = taoPhanTu("section", null, "workspace-card report-net");
    khung.append(taoPhanTu("h2", "Doanh thu thuần theo ngày"));
    const cacGiaTri = cacNgay.map((ngay) => Number(ngay.netRevenue ?? ngay.totalRevenue));
    const mucCaoNhat = Math.max(0, ...cacGiaTri);
    const mucThapNhat = Math.min(0, ...cacGiaTri);
    const khongGianTen = "http://www.w3.org/2000/svg";
    const bieuDo = document.createElementNS(khongGianTen, "svg");
    bieuDo.setAttribute("class", "report-net-graph");
    bieuDo.setAttribute("viewBox", "0 0 640 180");
    bieuDo.setAttribute("preserveAspectRatio", "none");
    bieuDo.setAttribute("role", "img");
    bieuDo.setAttribute(
      "aria-label",
      "Doanh thu thuần bằng tiền đã thu trừ tiền đã hoàn. Số liệu từng ngày nằm trong bảng chi tiết.",
    );
    const cacDiem = cacGiaTri.map((giaTri, viTri) => [
      8 + (624 * viTri) / (cacGiaTri.length - 1),
      171 - (162 * (giaTri - mucThapNhat)) / (mucCaoNhat - mucThapNhat || 1),
    ]);
    const chuoiDiem = cacDiem.map((diem) => diem.join(",")).join(" ");
    const duongGoc = 171 - (162 * (0 - mucThapNhat)) / (mucCaoNhat - mucThapNhat || 1);
    const vungTo = document.createElementNS(khongGianTen, "polygon");
    vungTo.setAttribute("points", "8," + duongGoc + " " + chuoiDiem + " 632," + duongGoc);
    vungTo.setAttribute("fill", "var(--selected)");
    const duongVe = document.createElementNS(khongGianTen, "polyline");
    duongVe.setAttribute("points", chuoiDiem);
    duongVe.setAttribute("fill", "none");
    duongVe.setAttribute("stroke", "var(--brand)");
    duongVe.setAttribute("stroke-width", "2.5");
    duongVe.setAttribute("vector-effect", "non-scaling-stroke");
    bieuDo.append(vungTo, duongVe);
    const thangGiaTri = taoPhanTu("div", null, "report-net-axis");
    thangGiaTri.append(
      taoPhanTu("span", dinhDangTien(mucThapNhat)),
      taoPhanTu("span", "Mốc cao nhất " + dinhDangTien(mucCaoNhat)),
    );
    const khoangNgay = taoPhanTu("div", null, "report-net-range");
    khoangNgay.append(
      taoPhanTu("span", nhanNgay(cacNgay[0].date)),
      taoPhanTu("span", nhanNgay(cacNgay[cacNgay.length - 1].date)),
    );
    khung.append(thangGiaTri, bieuDo, khoangNgay);
    return khung;
  }
  function hienThi(cacNgay) {
    const tongCong = {
      orders: 0,
      tickets: 0,
      snacks: 0,
      ticketRevenue: 0,
      snackRevenue: 0,
      discountTotal: 0,
      totalRevenue: 0,
      refundTotal: 0,
      netRevenue: 0,
    };
    for (const ngay of cacNgay)
      for (const khoa of Object.keys(tongCong))
        tongCong[khoa] += Number(ngay[khoa] ?? (khoa === "netRevenue" ? ngay.totalRevenue : 0));
    const tomTat = taoPhanTu("div", null, "report-summary");
    const cacChiSo = [
      ["Tiền đã thu sau giảm", dinhDangTien(tongCong.totalRevenue)],
      ["Tiền đã hoàn", dinhDangTien(tongCong.refundTotal)],
      ["Doanh thu thuần", dinhDangTien(tongCong.netRevenue)],
      ["Tổng tiền giảm", dinhDangTien(tongCong.discountTotal)],
      ["Đơn đã thanh toán", tongCong.orders],
      ["Vé bán", tongCong.tickets],
      ["Món bắp nước", tongCong.snacks],
    ];
    if (tongCong.orders)
      cacChiSo.push(["Trung bình mỗi đơn", dinhDangTien(tongCong.totalRevenue / tongCong.orders)]);
    for (const [nhan, giaTri] of cacChiSo) {
      const theThongKe = taoPhanTu("article", null, "workspace-stat");
      theThongKe.append(taoPhanTu("span", nhan), taoPhanTu("strong", String(giaTri)));
      tomTat.append(theThongKe);
    }
    ketQua.append(tomTat);
    if (!tongCong.orders) {
      ketQua.append(taoPhanTu("p", "Chưa có đơn đã thanh toán trong khoảng này."));
    }
    const tongQuan = taoPhanTu("div", null, "report-overview");
    if (cacNgay.length > 1) tongQuan.append(bieuDoDoanhThuThuc(cacNgay));
    ketQua.append(tongQuan);
    const khung = taoPhanTu("section", null, "workspace-card report-panel");
    const chuGiai = taoPhanTu("p", null, "report-legend");
    chuGiai.append(taoPhanTu("span", "■ Vé", "tickets"), taoPhanTu("span", "■ Bắp nước", "snacks"));
    khung.append(
      taoPhanTu("h2", "Doanh thu trước giảm theo ngày"),
      taoPhanTu(
        "p",
        "Tính theo ngày thanh toán tại Việt Nam. Chọn một cột để xem chi tiết.",
        "workspace-hint",
      ),
      chuGiai,
    );
    const chiTiet = taoPhanTu("p", "", "report-day-detail");
    chiTiet.setAttribute("role", "status");
    const chonNgay = (ngay) => {
      chiTiet.textContent =
        nhanNgay(ngay.date) +
        " · Vé " +
        dinhDangTien(ngay.ticketRevenue) +
        " · Bắp nước " +
        dinhDangTien(ngay.snackRevenue) +
        " · Tiền giảm " +
        dinhDangTien(ngay.discountTotal) +
        " · Thực thu " +
        dinhDangTien(ngay.totalRevenue) +
        " · Đã hoàn " +
        dinhDangTien(ngay.refundTotal ?? 0) +
        " · Thuần " +
        dinhDangTien(ngay.netRevenue ?? ngay.totalRevenue) +
        " · " +
        ngay.orders +
        " đơn · " +
        ngay.tickets +
        " vé · " +
        ngay.snacks +
        " món";
    };
    const doanhThuTruocGiam = (ngay) => Number(ngay.ticketRevenue) + Number(ngay.snackRevenue);
    const mucCaoNhat = Math.max(0, ...cacNgay.map(doanhThuTruocGiam));
    khung.append(taoPhanTu("p", "Mốc cao nhất " + dinhDangTien(mucCaoNhat), "workspace-hint"));
    const khungCuon = taoPhanTu("div", null, "report-chart-scroll");
    khungCuon.tabIndex = 0;
    khungCuon.setAttribute("role", "region");
    khungCuon.setAttribute("aria-label", "Biểu đồ doanh thu, cuộn ngang để xem các ngày");
    const bieuDoCot = taoPhanTu("div", null, "report-chart");
    for (const ngay of cacNgay) {
      const muc = taoPhanTu("div", null, "report-chart-day");
      const nut = taoPhanTu("button", null, "report-column");
      nut.type = "button";
      nut.setAttribute(
        "aria-label",
        nhanNgay(ngay.date) +
          ", trước giảm " +
          dinhDangTien(doanhThuTruocGiam(ngay)) +
          ", thực thu " +
          dinhDangTien(ngay.totalRevenue),
      );
      nut.title = nut.getAttribute("aria-label");
      for (const [loai, giaTri] of [
        ["tickets", ngay.ticketRevenue],
        ["snacks", ngay.snackRevenue],
      ]) {
        const doanCot = taoPhanTu("span", null, "report-segment " + loai);
        doanCot.style.height = (mucCaoNhat ? (100 * Number(giaTri)) / mucCaoNhat : 0) + "%";
        nut.append(doanCot);
      }
      nut.addEventListener("click", () => {
        bieuDoCot.querySelector('[aria-pressed="true"]')?.setAttribute("aria-pressed", "false");
        nut.setAttribute("aria-pressed", "true");
        chonNgay(ngay);
      });
      nut.setAttribute("aria-pressed", "false");
      muc.append(nut, taoPhanTu("small", nhanNgay(ngay.date).slice(0, 5)));
      bieuDoCot.append(muc);
    }
    khungCuon.append(bieuDoCot);
    khung.append(khungCuon, chiTiet);
    if (cacNgay.length) chonNgay(cacNgay[cacNgay.length - 1]);
    ketQua.append(khung);
    const coCau = taoPhanTu("section", null, "workspace-card");
    coCau.append(taoPhanTu("h2", "Cơ cấu doanh thu trước giảm"));
    const tongTruocGiam = doanhThuTruocGiam(tongCong);
    if (tongTruocGiam > 0) {
      const tyLe = (100 * tongCong.ticketRevenue) / tongTruocGiam;
      const thanh = taoPhanTu("div", null, "report-composition");
      const phanVe = taoPhanTu("span", null, "tickets");
      phanVe.style.width = tyLe + "%";
      thanh.append(phanVe);
      thanh.setAttribute("aria-hidden", "true");
      coCau.append(
        thanh,
        taoPhanTu("p", "Vé " + tyLe.toFixed(1) + "% · " + dinhDangTien(tongCong.ticketRevenue)),
        taoPhanTu(
          "p",
          "Bắp nước " + (100 - tyLe).toFixed(1) + "% · " + dinhDangTien(tongCong.snackRevenue),
        ),
      );
    } else
      coCau.append(
        taoPhanTu(
          "p",
          "Vé " +
            dinhDangTien(tongCong.ticketRevenue) +
            " · Bắp nước " +
            dinhDangTien(tongCong.snackRevenue),
        ),
      );
    tongQuan.append(coCau);
    const khungBang = taoPhanTu("section", null, "workspace-card");
    khungBang.append(taoPhanTu("h2", "Chi tiết theo ngày"));
    const bang = taoPhanTu("table", null, "workspace-table report-table");
    bang.append(taoPhanTu("caption", "Doanh thu và số lượng theo ngày thanh toán"));
    const hangTieuDe = taoPhanTu("tr");
    const cacNhan = [
      "STT",
      "Ngày",
      "Đơn",
      "Vé",
      "Món",
      "Vé trước giảm",
      "Bắp nước trước giảm",
      "Tiền giảm",
      "Thực thu",
    ];
    for (const nhan of cacNhan) {
      const oTieuDe = taoPhanTu("th", nhan);
      oTieuDe.scope = "col";
      hangTieuDe.append(oTieuDe);
    }
    const dauBang = taoPhanTu("thead");
    dauBang.append(hangTieuDe);
    bang.append(dauBang);
    const thanBang = taoPhanTu("tbody");
    for (const [viTri, ngay] of cacNgay.entries()) {
      const hang = taoPhanTu("tr");
      hang.append(taoPhanTu("td", String(viTri + 1)));
      [
        nhanNgay(ngay.date),
        ngay.orders,
        ngay.tickets,
        ngay.snacks,
        dinhDangTien(ngay.ticketRevenue),
        dinhDangTien(ngay.snackRevenue),
        dinhDangTien(ngay.discountTotal),
        dinhDangTien(ngay.totalRevenue),
      ].forEach((giaTri, viTri) => {
        const oDuLieu = taoPhanTu("td", String(giaTri));
        oDuLieu.dataset.label = cacNhan[viTri + 1];
        hang.append(oDuLieu);
      });
      thanBang.append(hang);
    }
    bang.append(thanBang);
    const khungCuonBang = taoPhanTu("div", null, "bang-cuon report-table-scroll");
    khungCuonBang.tabIndex = 0;
    khungCuonBang.setAttribute("role", "region");
    khungCuonBang.setAttribute("aria-label", "Bảng chi tiết doanh thu theo ngày");
    khungCuonBang.append(bang);
    khungBang.append(khungCuonBang);
    ketQua.append(khungBang);
  }
  async function taiSapToi(lanHienTai) {
    if (ketQuaSapToi.hidden) trangThaiSapToi.textContent = "Đang tải doanh thu 7 ngày tới…";
    try {
      const cacNgay = await CineSnackApi.goi("/api/admin/reports/upcoming");
      if (lanHienTai !== lanTai) return;
      const cacHang = cacNgay.map((ngay, viTri) => {
        const hang = taoPhanTu("tr");
        hang.append(
          taoPhanTu("td", String(viTri + 1)),
          taoPhanTu("td", nhanNgay(ngay.date)),
          taoPhanTu("td", dinhDangTien(ngay.totalRevenue)),
        );
        return hang;
      });
      ketQuaSapToi.querySelector("tbody").replaceChildren(...cacHang);
      const tongCong = cacNgay.reduce((tong, ngay) => tong + Number(ngay.totalRevenue), 0);
      trangThaiSapToi.replaceChildren(
        nhanNgay(cacNgay[0].date) +
          " – " +
          nhanNgay(cacNgay[cacNgay.length - 1].date) +
          " · Đã thu ",
        taoPhanTu("strong", dinhDangTien(tongCong)),
      );
      ketQuaSapToi.hidden = false;
    } catch {
      if (lanHienTai !== lanTai) return;
      ketQuaSapToi.hidden = true;
      trangThaiSapToi.textContent =
        "Không tải được doanh thu 7 ngày tới. Bấm Xem báo cáo để thử lại.";
    }
  }
  async function taiBaoCao() {
    const lanHienTai = ++lanTai;
    taiSapToi(lanHienTai);
    ketQua.removeAttribute("aria-busy");
    if (!bieuMau.reportValidity()) return;
    const tuNgay = bieuMau.elements.from.value,
      denNgay = bieuMau.elements.to.value;
    const soNgay = (Date.parse(denNgay) - Date.parse(tuNgay)) / 86400000;
    ketQua.replaceChildren();
    if (soNgay < 0 || soNgay > 365) {
      trangThai.textContent =
        "Chọn khoảng từ 1 đến 366 ngày, ngày kết thúc từ ngày bắt đầu trở đi.";
      return;
    }
    trangThai.textContent = "Đang tải báo cáo…";
    taiVanHanh(lanHienTai, tuNgay, denNgay);
    ketQua.setAttribute("aria-busy", "true");
    try {
      const cacNgay = await CineSnackApi.goi(
        "/api/admin/reports/range?" +
          new URLSearchParams({
            from: tuNgay,
            to: denNgay,
          }),
      );
      if (lanHienTai !== lanTai) return;
      hienThi(cacNgay);
      trangThai.textContent =
        nhanNgay(tuNgay) + " – " + nhanNgay(denNgay) + " · " + cacNgay.length + " ngày";
    } catch (loi) {
      if (lanHienTai === lanTai) trangThai.textContent = "Không tải được báo cáo. " + loi.message;
    } finally {
      if (lanHienTai === lanTai) ketQua.removeAttribute("aria-busy");
    }
  }
  async function taiVanHanh(lanHienTai, tu, den) {
    const khung = document.getElementById("van-hanh-result"),
      thongBao = document.getElementById("van-hanh-status");
    if (!khung || !thongBao) return;
    thongBao.textContent = "Đang tải báo cáo vận hành…";
    khung.replaceChildren();
    try {
      const duLieu = await CineSnackApi.goi(
        "/api/admin/reports/operations?" +
          new URLSearchParams({
            from: tu,
            to: den,
          }),
      );
      if (lanHienTai !== lanTai) return;
      const bang = (ten, cot, cacDong) => {
        const chiTiet = taoPhanTu("details"),
          tieuDe = taoPhanTu("summary", ten),
          vung = taoPhanTu("div", null, "bang-cuon"),
          bang = taoPhanTu("table");
        bang.setAttribute("aria-label", ten);
        vung.tabIndex = 0;
        const dau = taoPhanTu("thead"),
          hangDau = taoPhanTu("tr"),
          than = taoPhanTu("tbody");
        cot.forEach((c) => {
          const o = taoPhanTu("th", c);
          o.scope = "col";
          hangDau.append(o);
        });
        dau.append(hangDau);
        for (const dong of cacDong) {
          const hang = taoPhanTu("tr");
          dong.forEach((c) => hang.append(taoPhanTu("td", c)));
          than.append(hang);
        }
        bang.append(dau, than);
        vung.append(bang);
        chiTiet.append(tieuDe, vung);
        khung.append(chiTiet);
      };
      for (const [loai, nhan] of [
        ["SUAT", "Theo suất"],
        ["PHONG", "Theo phòng"],
        ["PHIM", "Theo phim"],
      ])
        bang(
          nhan,
          ["Tên / mã", "Số suất", "Sức chứa", "Đã bán", "Đang giữ", "Có thể đặt", "Lấp đầy (đã bán)"],
          duLieu.lapDay
            .filter((d) => d.loai === loai)
            .map((d) => [
              d.ten + " #" + d.ma,
              d.soSuat,
              d.sucChua ?? "Chưa xác định",
              d.daBan,
              d.dangGiu,
              d.conTrong ?? "Chưa xác định",
              d.tyLe == null ? "Chưa xác định" : d.tyLe + "%",
            ]),
        );
      bang(
        "Phim bán chạy",
        ["Phim", "Vé đã bán", "Số suất", "Tiền vé trước giảm", "Tiền vé sau giảm", "Lấp đầy"],
        duLieu.phimBanChay.map((d) => [
          d.ten,
          d.soVe,
          d.soSuat,
          dinhDangTien(d.doanhThuTruocGiam),
          dinhDangTien(d.tienVeSauGiam),
          d.tyLeLapDay == null ? "Chưa xác định" : d.tyLeLapDay + "%",
        ]),
      );
      thongBao.textContent = duLieu.lapDay.length
        ? "Số liệu theo khoảng ngày chiếu đã chọn."
        : "Chưa có suất chiếu trong khoảng ngày này.";
    } catch (loi) {
      if (lanHienTai === lanTai)
        thongBao.textContent = loi.message + " Bấm Xem báo cáo để thử lại.";
    }
  }
  bieuMau.addEventListener("submit", (suKien) => {
    suKien.preventDefault();
    taiBaoCao();
  });
  bieuMau.querySelectorAll("[data-report-days]").forEach((nut) =>
    nut.addEventListener("click", () => {
      datKhoangNgay(Number(nut.dataset.reportDays));
      taiBaoCao();
    }),
  );
  datKhoangNgay(7);
  return {
    taiBaoCao,
  };
})();
