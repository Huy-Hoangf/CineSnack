"use strict";
window.CineSnackAccountHeader = {
  khoiTao: async () => {
    if (!document.querySelector(".account-actions, .chinh-dieu-huong, #bieu-mau-tai-khoan"))
      return null;
    document.querySelectorAll(".chinh-dieu-huong").forEach((trinhDon) => {
      const khung = document.createElement("div");
      khung.className = "dieu-huong-khung";
      trinhDon.before(khung);
      khung.append(trinhDon);
      const capNhat = () =>
        khung.classList.toggle(
          "con-noi-dung",
          trinhDon.scrollLeft + trinhDon.clientWidth < trinhDon.scrollWidth - 1,
        );
      trinhDon.addEventListener("scroll", capNhat);
      window.addEventListener("resize", capNhat);
      capNhat();
    });
    document.querySelectorAll(".mobile-navigation").forEach((trinhDon) => {
      trinhDon.addEventListener("click", (suKien) => {
        if (suKien.target.closest("a")) trinhDon.open = false;
      });
      trinhDon.addEventListener("keydown", (suKien) => {
        if (suKien.key === "Escape" && trinhDon.open) {
          trinhDon.open = false;
          trinhDon.querySelector("summary").focus();
        }
      });
    });
    const bieuMau = document.querySelector("#bieu-mau-tai-khoan");
    const nutDangNhap = document.querySelector("#gui-tai-khoan");
    if (nutDangNhap) nutDangNhap.disabled = true;
    let nguoiDung;
    try {
      nguoiDung = await CineSnackApi.taiKhoan();
    } catch {
      nguoiDung = undefined;
    }
    const vaiTroVanHanh = nguoiDung && ["NHAN_VIEN", "QUAN_TRI"].includes(nguoiDung.role);
    if (
      vaiTroVanHanh &&
      (location.pathname === "/" || /^\/(?:html\/)?index\.html$/.test(location.pathname))
    ) {
      location.replace("/html/admin.html");
      return;
    }
    const thanhToanTaiQuay =
      nguoiDung?.role === "NHAN_VIEN" &&
      new URLSearchParams(location.search).get("mode") === "counter";
    if (thanhToanTaiQuay && /\/checkout\.html$/.test(location.pathname)) {
      document.body.classList.add("ops");
      document.querySelector(".trang-mo-dau h1").textContent = "Thanh toán tại quầy";
      document.querySelector(".trang-mo-dau .bao > p").textContent =
        "Đối chiếu tổng tiền và chọn phương thức thanh toán của khách.";
      document.querySelector("#trong-thanh-toan a").href = "booking.html?mode=counter";
    }
    if (nguoiDung?.role === "NHAN_VIEN" && /\/booking\.html$/.test(location.pathname) && !thanhToanTaiQuay) {
      location.replace("admin.html");
      return;
    }
    const chuyenDenQuanTri =
      vaiTroVanHanh &&
      (/\/orders\.html$/.test(location.pathname) ||
        (/\/checkout\.html$/.test(location.pathname) && !thanhToanTaiQuay));
    if (chuyenDenQuanTri) {
      location.replace("admin.html");
      return;
    }
    if (vaiTroVanHanh)
      document.querySelectorAll(".dau-nut").forEach((phanTu) => {
        phanTu.textContent = "Xem lịch & ghế";
      });
    if (
      vaiTroVanHanh &&
      (/\/booking\.html$/.test(location.pathname) ||
        (thanhToanTaiQuay && /\/checkout\.html$/.test(location.pathname)))
    ) {
      const datVeTaiQuay =
        nguoiDung.role === "NHAN_VIEN" &&
        new URLSearchParams(location.search).get("mode") === "counter";
      document.body.classList.add("ops");
      CineSnackWorkspace.attach(nguoiDung.role, datVeTaiQuay ? "ban-tai-quay" : "xem-lich");
    }

    function ganThongBao(khung) {
      const trinhDon = document.createElement("details");
      trinhDon.className = "thong-bao-thanh-vien";

      // Tao bieu tuong chuong
      const nut = document.createElement("summary");
      nut.className = "nut-chuong-thong-bao";
      nut.title = "Thông báo";
      nut.setAttribute("aria-label", "Thông báo");

      nut.innerHTML = `
    <svg width="24" height="24" viewBox="0 0 24 24"
         fill="none" stroke="currentColor" stroke-width="1.8"
         stroke-linecap="round" stroke-linejoin="round"
         aria-hidden="true">
      <path d="M18 8a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9"/>
      <path d="M10 21h4"/>
    </svg>
  `;

      // So luong thong bao chua doc
      const huyHieu = document.createElement("span");
      huyHieu.className = "so-thong-bao-chua-doc";
      huyHieu.hidden = true;
      nut.append(huyHieu);

      // Popup thong bao
      const noiDung = document.createElement("div");
      noiDung.className = "thong-bao-danh-sach";

      const tieuDePopup = document.createElement("div");
      tieuDePopup.className = "thong-bao-tieu-de";
      tieuDePopup.innerHTML = "<strong>Thông báo</strong>";

      const nutDong = document.createElement("button");
      nutDong.type = "button";
      nutDong.className = "nut-dong-thong-bao";
      nutDong.textContent = "×";
      nutDong.setAttribute("aria-label", "Đóng thông báo");

      nutDong.addEventListener("click", () => {
        trinhDon.open = false;
        nut.focus();
      });

      const docTatCa = document.createElement("button");
      docTatCa.type = "button";
      docTatCa.className = "nut-doc-thong-bao";
      docTatCa.textContent = "Đọc tất cả";
      docTatCa.addEventListener("click", async () => {
        if (docTatCa.disabled) return;
        docTatCa.disabled = true;
        try {
          await CineSnackApi.goi("/api/notifications/read-all", { method: "POST" });
          await taiThongBao();
        } catch (loi) {
          trangThai.textContent = loi.message;
        } finally {
          docTatCa.disabled = false;
        }
      });
      tieuDePopup.append(docTatCa, nutDong);

      const trangThai = document.createElement("p");
      trangThai.className = "thong-bao-trang-thai";
      trangThai.setAttribute("aria-live", "polite");

      const danhSach = document.createElement("div");
      danhSach.className = "thong-bao-noi-dung";
      danhSach.textContent = "Đang tải thông báo...";

      noiDung.append(tieuDePopup, trangThai, danhSach);
      trinhDon.append(nut, noiDung);
      khung.append(trinhDon);

      // Luu nhung thong bao da popup trong phien dang nhap
      const khoaDaHien = "cinesnack-thong-bao-da-hien:" + nguoiDung.id;

      let daHien = new Set();

      try {
        const duLieu = JSON.parse(sessionStorage.getItem(khoaDaHien) || "[]");

        if (Array.isArray(duLieu)) {
          daHien = new Set(duLieu);
        }
      } catch (loi) {
        console.warn("Không đọc được trạng thái thông báo", loi);
      }

      // Dinh dang rieng, khong phu thuoc vao cinema.js
      function dinhDangTien(giaTri) {
        return Number(giaTri).toLocaleString("vi-VN", {
          style: "currency",
          currency: "VND",
        });
      }

      function dinhDangHetHan(thoiGian) {
        if (!thoiGian) return "Chưa xác định";

        const chuoi = String(thoiGian);
        const coMuiGio = /(Z|[+-]\d{2}:\d{2})$/.test(chuoi);

        const ngay = new Date(chuoi + (coMuiGio ? "" : "+07:00"));

        if (Number.isNaN(ngay.getTime())) {
          return "Chưa xác định";
        }

        return ngay.toLocaleString("vi-VN", {
          timeZone: "Asia/Ho_Chi_Minh",
        });
      }

      let lanTai = null;
      let dangDanhDau = false;

      // Tai thong bao tu API hien co
      function taiThongBao() {
        if (dangDanhDau) return Promise.resolve();
        if (lanTai) return lanTai;

        lanTai = (async () => {
          try {
            const dsThongBao = await CineSnackApi.goi("/api/notifications");

            if (!Array.isArray(dsThongBao)) {
              throw new Error("Dữ liệu thông báo không hợp lệ");
            }

            const dsChuaDoc = dsThongBao.filter((thongBao) => !thongBao.daDoc);

            const soChuaDoc = dsChuaDoc.length;

            // Cap nhat so thong bao tren chuong
            huyHieu.hidden = soChuaDoc === 0;
            huyHieu.textContent = soChuaDoc > 99 ? "99+" : String(soChuaDoc);

            nut.setAttribute("aria-label", "Thông báo: " + soChuaDoc + " chưa đọc");

            danhSach.replaceChildren();
            trangThai.textContent = "";

            if (dsThongBao.length === 0) {
              danhSach.textContent = "Bạn chưa có thông báo nào.";
            }

            // Hien thi tung thong bao
            for (const thongBao of dsThongBao) {
              const dong = document.createElement("article");
              dong.className = "thong-bao-muc";

              if (!thongBao.daDoc) {
                dong.classList.add("thong-bao-chua-doc");
              }

              const tieuDe = document.createElement("strong");
              tieuDe.textContent = thongBao.tieuDe || "Ưu đãi CineSnack";

              const maGiamGia = document.createElement("p");
              maGiamGia.className = "thong-bao-ma-giam";
              maGiamGia.textContent = "Mã ưu đãi: " + thongBao.maGiamGia;

              const moTa = document.createElement("p");

              const mucGiam =
                thongBao.loaiGiam === "PHAN_TRAM"
                  ? thongBao.giaTri + "%"
                  : dinhDangTien(thongBao.giaTri);

              moTa.textContent =
                "Giảm " +
                mucGiam +
                (Number(thongBao.donToiThieu) > 0
                  ? " · Đơn từ " + dinhDangTien(thongBao.donToiThieu)
                  : "") +
                (thongBao.giamToiDa != null ? " · Tối đa " + dinhDangTien(thongBao.giamToiDa) : "");

              const hetHan = document.createElement("p");
              hetHan.className = "thong-bao-het-han";
              hetHan.textContent = "Hết hạn: " + dinhDangHetHan(thongBao.ketThuc);

              if (thongBao.loaiThongBao) {
                maGiamGia.textContent = "Đơn: " + thongBao.maDon;
                moTa.textContent = thongBao.noiDung;
                hetHan.hidden = true;
              }
              dong.append(tieuDe, maGiamGia, moTa, hetHan);

              if (!thongBao.daDoc) {
                const danhDau = document.createElement("button");
                danhDau.type = "button";
                danhDau.className = "nut-doc-thong-bao";
                danhDau.textContent = "Đánh dấu đã đọc";

                danhDau.addEventListener("click", async () => {
                  if (dangDanhDau) return;

                  dangDanhDau = true;
                  danhDau.disabled = true;

                  let thanhCong = false;

                  try {
                    // Doi yeu cau tai truoc do hoan thanh
                    await lanTai;

                    await CineSnackApi.goi(
                      "/api/notifications/" + encodeURIComponent(thongBao.maGiamGia) + "/read",
                      { method: "POST" },
                    );

                    thanhCong = true;
                  } catch (loi) {
                    console.error("Không đánh dấu được thông báo", loi);

                    trangThai.textContent = "Chưa thể đánh dấu đã đọc. Vui lòng thử lại.";
                  } finally {
                    dangDanhDau = false;
                    danhDau.disabled = false;
                  }

                  if (thanhCong) {
                    await taiThongBao();
                  }
                });

                dong.append(danhDau);
              } else {
                const daDoc = document.createElement("span");
                daDoc.className = "thong-bao-da-doc";
                daDoc.textContent = "✓ Đã đọc";
                dong.append(daDoc);
              }

              danhSach.append(dong);
            }

            // Tu dong popup neu co thong bao moi
            const coThongBaoMoi = dsChuaDoc.some((thongBao) => !daHien.has(thongBao.maGiamGia));

            if (coThongBaoMoi && !document.hidden) {
              trinhDon.open = true;

              dsChuaDoc.forEach((thongBao) => {
                daHien.add(thongBao.maGiamGia);
              });

              try {
                sessionStorage.setItem(khoaDaHien, JSON.stringify([...daHien]));
              } catch (loi) {
                console.warn("Không lưu được trạng thái popup", loi);
              }
            }
          } catch (loi) {
            console.error("Lỗi tải thông báo:", loi);

            danhSach.replaceChildren();

            trangThai.textContent = "Không tải được thông báo. Vui lòng thử lại.";

            const nutThuLai = document.createElement("button");
            nutThuLai.type = "button";
            nutThuLai.className = "nut-doc-thong-bao";
            nutThuLai.textContent = "Thử lại";
            nutThuLai.addEventListener("click", taiThongBao);

            danhSach.append(nutThuLai);
          } finally {
            lanTai = null;
          }
        })();

        return lanTai;
      }

      // Tai lai khi nguoi dung bam mo chuong
      nut.addEventListener("click", () => {
        if (!trinhDon.open) {
          taiThongBao();
        }
      });

      // Dong popup khi bam ra ngoai
      document.addEventListener("click", (suKien) => {
        if (!trinhDon.contains(suKien.target)) {
          trinhDon.open = false;
        }
      });

      // Dong popup bang phim Escape
      trinhDon.addEventListener("keydown", (suKien) => {
        if (suKien.key === "Escape" && trinhDon.open) {
          trinhDon.open = false;
          nut.focus();
          suKien.stopPropagation();
        }
      });

      // Kiem tra khi nguoi dung quay lai tab
      document.addEventListener("visibilitychange", () => {
        if (!document.hidden) {
          taiThongBao();
        }
      });

      // Tai ngay sau khi khoi tao
      taiThongBao();

      // Kiem tra thong bao moi moi 60 giay
      setInterval(() => {
        if (!document.hidden) {
          taiThongBao();
        }
      }, 60000);
    }
    const duongDanQuayLai = location.pathname + location.search;
    for (const khungTaiKhoan of document.querySelectorAll(".account-actions")) {
      khungTaiKhoan.replaceChildren();
      if (nguoiDung) {
        const danhTinh = document.createElement("span");
        danhTinh.className = "account-identity";
        danhTinh.textContent =
          nguoiDung.role === "QUAN_TRI"
            ? "Quản trị viên"
            : nguoiDung.role === "NHAN_VIEN"
              ? "Nhân viên quầy"
              : "Tài khoản của bạn";
        khungTaiKhoan.append(danhTinh);
        if (nguoiDung.role === "KHACH_HANG") {
          CineSnackApi.goi("/api/membership/me")
            .then((hang) => {
              danhTinh.textContent =
                (hang.tenHang || hang.maHang) + " · " + hang.phanTramGiam + "% ưu đãi";
              danhTinh.title =
                "Chi tiêu tích lũy: " +
                Number(hang.tongChiTieu).toLocaleString("vi-VN") +
                " đ · Giảm tối đa " +
                CineSnack.dinhDangTien(hang.giamToiDa);
              if (hang.tienDo != null && document.body.matches(".home-page, .orders-page")) {
                const tienDo = document.createElement("progress");
                tienDo.max = 100;
                tienDo.setAttribute("aria-label", "Tiến độ hạng thành viên");
                tienDo.value = Math.max(0, Math.min(100, Number(hang.tienDo) || 0));
                const thongTin = document.createElement("span");
                thongTin.textContent = hang.maHangTiepTheo
                  ? `Còn ${CineSnack.dinhDangTien(hang.conThieu)} để đạt hạng ${hang.tenHangTiepTheo}`
                  : "Bạn đã đạt hạng cao nhất";
                let khungTienDo = document.querySelector(".thanh-vien-tien-do");
                if (!khungTienDo) {
                  khungTienDo = document.createElement("section");
                  khungTienDo.className = "thanh-vien-tien-do";
                  khungTienDo.setAttribute("aria-label", "Hạng thành viên");
                  document.querySelector("main")?.prepend(khungTienDo);
                }
                const tomTat = document.createElement("p");
                const uuDai = Number(hang.phanTramGiam) > 0
                  ? `Ưu đãi ${hang.phanTramGiam}%${Number(hang.giamToiDa) > 0 ? ` · Tối đa ${CineSnack.dinhDangTien(hang.giamToiDa)}` : ""}`
                  : "Chưa có ưu đãi";
                tomTat.textContent = `Hạng ${hang.tenHang || hang.maHang} · Tích lũy ${CineSnack.dinhDangTien(hang.tongChiTieu)} · ${uuDai}`;
                khungTienDo.replaceChildren(tomTat, tienDo, thongTin);
              }
            })
            .catch(() => {});
          ganThongBao(khungTaiKhoan);
        }
      }
      const lienKet = document.createElement("a");
      lienKet.className = "account-button";
      lienKet.href = vaiTroVanHanh
        ? "admin.html"
        : nguoiDung
          ? "orders.html"
          : "orders.html?guest=1";
      lienKet.textContent = vaiTroVanHanh
        ? nguoiDung.role === "QUAN_TRI"
          ? "Quản trị rạp"
          : "Quầy nhân viên"
        : "Đơn của tôi";
      khungTaiKhoan.append(lienKet);
      if (nguoiDung) {
        const nutDangXuat = document.createElement("button");
        nutDangXuat.type = "button";
        nutDangXuat.className = "account-button account-secondary";
        nutDangXuat.textContent = "Đăng xuất";
        nutDangXuat.addEventListener("click", async () => {
          nutDangXuat.disabled = true;
          try {
            await CineSnackApi.dangXuat();
            location.href = "index.html";
          } catch (loi) {
            nutDangXuat.disabled = false;
            nutDangXuat.textContent = "Thử đăng xuất lại";
            nutDangXuat.title = loi.message;
          }
        });
        khungTaiKhoan.append(nutDangXuat);
      } else {
        const lienKetDangNhap = document.createElement("a");
        lienKetDangNhap.className = "account-button account-primary";
        lienKetDangNhap.href = "authentication.html?next=" + encodeURIComponent(duongDanQuayLai);
        lienKetDangNhap.textContent = "Đăng nhập";
        khungTaiKhoan.append(lienKetDangNhap);
      }
    }
    return { form: bieuMau, loginButton: nutDangNhap };
  },
};
