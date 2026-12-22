"use strict";

window.CineSnackQuanTri = window.CineSnackQuanTri || {};
window.CineSnackQuanTri.suatChieu = (nguCanh) => {
  const {
    layPhanTu,
    taoPhanTu,
    nhan,
    error: loi,
    notice: baoTrangThai,
    button: nut,
    cell: taoO,
    badge: nhanTrangThai,
    field: truongNhap,
    confirmDelete: xacNhanXoaMuc,
    laQuanTri,
  } = nguCanh;
  let cacSuat = [],
    trangSuat = 0;
  const lichTheoGio = CineSnackLichChieu.init({
    container: layPhanTu("lich-theo-gio"),
    listElement: layPhanTu("suat-list-panel"),
    countElement: layPhanTu("suat-so"),
    request: (duongDan) => CineSnackApi.goi(duongDan),
    onEdit: suat => suat.status === "DANG_CHIEU" ? moHuySuat(suat, true) : suaSuatChieu(suat),
    onError: loi,
  });
  function coTheSua(suat) {
    return suat.status === "SAP_CHIEU" && Number(suat.soldTickets || 0) === 0;
  }
  async function taiDanhSachSuatChieu() {
    cacSuat = await CineSnackApi.goi(`/api/admin/showtimes?page=${trangSuat}&size=100`);
    layPhanTu("quan-tri-suat").replaceChildren();
    for (const [viTri, s] of cacSuat.entries()) {
      const dong = taoPhanTu("tr");
      taoO(dong, trangSuat * 100 + viTri + 1);
      const dau = taoO(dong);
      dau.append(taoPhanTu("strong", s.movieName), taoPhanTu("small", s.roomName));
      if (s.soldTickets != null) dau.append(taoPhanTu("small", "Vé đã bán: " + s.soldTickets));
      const thoiGianChieu = taoO(dong);
      thoiGianChieu.append(
        taoPhanTu("strong", CineSnack.dinhDangSuat(s.startsAt)),
        taoPhanTu("small", "Đến " + CineSnack.dinhDangSuat(s.endsAt)),
      );
      taoO(
        dong,
        CineSnack.dinhDangTien(s.price) +
          " / " +
          CineSnack.dinhDangTien(Number(s.price) + Number(s.vipSurcharge || 0)) +
          " / " +
          CineSnack.dinhDangTien(s.couplePrice ?? 2 * (Number(s.price) + Number(s.vipSurcharge || 0))),
      );
      taoO(dong).append(
        nhanTrangThai(nhan[s.status] || s.status, s.status === "HUY" ? "closed" : "neutral"),
      );
      const cacThaoTac = taoPhanTu("div", undefined, "thao-tac-dong");
      if (coTheSua(s)) {
        cacThaoTac.append(nut("Sửa", () => suaSuatChieu(s), { editShow: s.id }));
      }
      cacThaoTac.append(
        nut(
          "Xóa",
          () =>
            xacNhanXoaMuc(
              "Xóa suất chiếu này? Suất đã phát sinh vé sẽ được hệ thống bảo vệ.",
              async () => {
                await CineSnackApi.goi(`/api/admin/showtimes/${s.id}`, {
                  method: "DELETE",
                });
                await taiDanhSachSuatChieu();
                baoTrangThai("Đã cập nhật lịch chiếu.");
              },
            ),
          {
            deleteShow: s.id,
          },
        ),
      );
      const dangChieu = s.status !== "HUY" && Date.parse(s.startsAt) <= Date.now() && Date.now() < Date.parse(s.endsAt);
      if (dangChieu || s.status === "DANG_CHIEU")
        cacThaoTac.append(nut("Dừng suất khẩn cấp", () => moHuySuat(s, true), { emergency: s.id }));
      else if (s.status === "SAP_CHIEU")
        cacThaoTac.append(
          nut("Hủy suất", () => moHuySuat(s), {
            cancelShow: s.id,
          }),
        );
      if (s.status === "HUY")
        cacThaoTac.append(
          nut("Xem hủy/hoàn", () => moHuySuat(s), {
            cancelShow: s.id,
          }),
        );
      taoO(dong).append(cacThaoTac);
      layPhanTu("quan-tri-suat").append(dong);
    }
    layPhanTu("suat-so").textContent = `Trang ${trangSuat + 1} · ${cacSuat.length} suất`;
    layPhanTu("suat-truoc").disabled = trangSuat === 0;
    layPhanTu("suat-sau").disabled = cacSuat.length < 100;
    await lichTheoGio.refresh();
  }
  async function moHuySuat(suat, khanCap = false) {
    const tieuDe = suat.status === "HUY" ? "Chi tiết hủy suất" : khanCap ? "Dừng suất khẩn cấp" : "Hủy suất chiếu";
    if (!laQuanTri()) return;
    try {
      const anhHuong = await CineSnackApi.goi(`/api/admin/showtimes/${suat.id}/cancellation`);
      const hop = taoPhanTu("dialog");
      hop.setAttribute("aria-label", tieuDe);
      const bieuMau = taoPhanTu("form");
      const thongTin = taoPhanTu(
        "p",
        `${suat.movieName} · ${suat.roomName} · ${CineSnack.dinhDangSuat(suat.startsAt)}. ${anhHuong.paidOrders} đơn đã trả tiền, ${anhHuong.paidTickets} vé đã trả tiền, ${anhHuong.heldTickets} vé đang giữ, ${anhHuong.checkedTickets} vé đã soát. Tổng tiền các đơn liên quan: ${CineSnack.dinhDangTien(anhHuong.paidAmount)}; ${anhHuong.snackQuantity} phần bắp nước.`,
      );
      const lyDo = taoPhanTu("textarea");
      lyDo.required = true;
      lyDo.maxLength = 500;
      const nhanLyDo = taoPhanTu("label", "Lý do hủy suất");
      nhanLyDo.append(lyDo);
      const xacNhan = taoPhanTu("input");
      xacNhan.type = "checkbox";
      xacNhan.required = true;
      const nhanXacNhan = taoPhanTu(
        "label",
        "Tôi xác nhận ngừng bán và vô hiệu hóa vé; yêu cầu hoàn tiền chỉ được ghi nhận chờ xử lý, chưa có tiền được hoàn.",
      );
      nhanXacNhan.prepend(xacNhan);
      const nutHuy = taoPhanTu("button", "Xác nhận hủy suất", "nut");
      nutHuy.type = "submit";
      const nutDong = taoPhanTu("button", "Đóng", "nut phu");
      nutDong.type = "button";
      const thongBao = taoPhanTu("p");
      thongBao.setAttribute("role", "status");
      nutDong.addEventListener("click", () => hop.close());
      hop.addEventListener("close", () => hop.remove());
      bieuMau.append(
        taoPhanTu("h2", tieuDe),
        thongTin,
        taoPhanTu("p", anhHuong.cancellationRecorded ? "Đã ghi nhận hủy" :
          "Đã bán " + (anhHuong.paidTickets + anhHuong.checkedTickets) + " vé. " + CineSnack.tongHopSuCo([anhHuong])),
        nhanLyDo,
        nhanXacNhan,
        taoPhanTu(
          "p",
          anhHuong.cancellationRecorded ? "Trạng thái hoàn tiền theo đơn" : khanCap ? "Giữ lịch sử soát vé. Bắp nước đã nhận không được tự động hoàn." :
          "Không thể hủy nếu khách đã nhận bắp nước hoặc đã soát vé. Đơn đủ điều kiện được tính hoàn toàn bộ tiền thực trả. Admin chuyển tiền riêng.",
        ),
        nutHuy,
        nutDong,
        thongBao,
      );
      if (anhHuong.cancellationRecorded) {
        nhanLyDo.hidden = nhanXacNhan.hidden = nutHuy.hidden = true;
        lyDo.required = xacNhan.required = false;
        for (const yeuCau of anhHuong.refunds)
          bieuMau.append(
            taoPhanTu(
              "p",
              `${yeuCau.orderCode} · ${({CHO_XU_LY: "Chờ hoàn", DA_HOAN_TIEN: "Đã hoàn", KHONG_CAN_HOAN: "Không cần hoàn"})[yeuCau.status] || yeuCau.status} · Giá trị đơn: ${CineSnack.dinhDangTien(yeuCau.maximumAmount)}${yeuCau.manualReview ? " · Cần phân bổ và duyệt thủ công" : ""}.`,
            ),
          );
      }
      bieuMau.addEventListener("submit", async (suKien) => {
        suKien.preventDefault();
        if (nutHuy.disabled || !bieuMau.reportValidity()) return;
        nutHuy.disabled = true;
        nutDong.disabled = true;
        try {
          const ketQua = await CineSnackApi.goi(`/api/admin/showtimes/${suat.id}/cancellation` + (khanCap ? "/emergency" : ""), {
            method: "POST",
            body: {
              reason: lyDo.value.trim(),
              confirmed: xacNhan.checked,
            },
          });
          hop.close();
          const dangCho = ketQua.refunds.filter(d => d.status === "CHO_XU_LY").length;
          try {
            await taiDanhSachSuatChieu();
          } catch {
            loi(new Error("Đã ghi nhận hủy, hãy tải lại để cập nhật danh sách."));
            return;
          }
          baoTrangThai(
            `Đã hủy suất. Có ${dangCho} yêu cầu hoàn tiền chờ xử lý.`,
          );
        } catch (suCo) {
          thongBao.textContent = suCo.message;
        } finally {
          nutHuy.disabled = false;
          nutDong.disabled = false;
        }
      });
      // Giao diện riêng cho form hủy suất.
      hop.classList.add("hop-huy-suat");
      bieuMau.classList.add("mau-huy-suat");
      thongTin.classList.add("thong-tin-huy-suat");
      nhanLyDo.classList.add("ly-do-huy-suat");
      nhanXacNhan.classList.add("xac-nhan-huy-suat");
      thongBao.classList.add("thong-bao-huy-suat");

      lyDo.placeholder = "Nhập lý do hủy suất chiếu...";
      lyDo.rows = 4;

      // Tách thông tin phim và số liệu ảnh hưởng.
      const thongKe = taoPhanTu("div");
      thongKe.className = "thong-ke-huy-suat";

      const cacSoLieu = [
        ["Đơn đã thanh toán", anhHuong.paidOrders],
        ["Vé đã thanh toán", anhHuong.paidTickets],
        ["Vé đang giữ", anhHuong.heldTickets],
        ["Vé đã soát", anhHuong.checkedTickets],
        ["Bắp nước", anhHuong.snackQuantity],
        ["Tổng tiền liên quan",
          CineSnack.dinhDangTien(anhHuong.paidAmount)]
      ];

      for (const [nhan, giaTri] of cacSoLieu) {
        const o = taoPhanTu("div");
        o.className = "o-thong-ke-huy-suat";

        o.append(
          taoPhanTu("span", nhan),
          taoPhanTu("strong", String(giaTri ?? 0))
        );

        thongKe.append(o);
      }

      thongTin.textContent =
        suat.movieName + " · " +
        suat.roomName + " · " +
        CineSnack.dinhDangSuat(suat.startsAt);

      thongTin.after(thongKe);

      const tieuDeThongKe = taoPhanTu(
        "h3",
        "Thông tin ảnh hưởng"
      );

      thongKe.before(tieuDeThongKe);

      // Gom nút thao tác xuống cuối form.
      const thanhNut = taoPhanTu("div");
      thanhNut.className = "thao-tac-huy-suat";

      nutDong.textContent =
        anhHuong.cancellationRecorded ? "Đóng" : "Hủy bỏ";

      thanhNut.append(nutDong, nutHuy);
      bieuMau.append(thanhNut);

      // CSS giới hạn trong popup này.
      if (!document.getElementById("giao-dien-huy-suat")) {
        const css = document.createElement("style");
        css.id = "giao-dien-huy-suat";

        css.textContent = `
          dialog.hop-huy-suat {
            position: fixed;
            inset: 0;
            margin: auto;
            width: min(620px, calc(100vw - 32px));
            max-width: calc(100vw - 32px);
            max-height: calc(100dvh - 40px);
            overflow-y: auto;
            box-sizing: border-box;
            padding: 26px;
            border: 1px solid #e2e8f0;
            border-radius: 16px;
            background: #ffffff;
            color: #172033;
            box-shadow: 0 24px 80px rgba(15,23,42,.24);
          }

          .hop-huy-suat::backdrop {
            background: rgba(15,23,42,.48);
            backdrop-filter: blur(2px);
          }

          .hop-huy-suat .mau-huy-suat {
            display: flex;
            flex-direction: column;
            gap: 15px;
            margin: 0;
          }

          .hop-huy-suat h2 {
            margin: 0;
            font-size: 24px;
            font-weight: 750;
            line-height: 1.3;
            color: #172033;
          }

          .hop-huy-suat h3 {
            margin: 0;
            font-size: 14px;
            font-weight: 650;
          }

          .hop-huy-suat p {
            margin: 0;
            font-size: 13px;
            line-height: 1.65;
            overflow-wrap: anywhere;
          }

          .hop-huy-suat .thong-tin-huy-suat {
            padding: 14px;
            border-radius: 10px;
            background: #f1f5f9;
            font-size: 14px;
            font-weight: 600;
          }

          .hop-huy-suat .thong-ke-huy-suat {
            display: grid;
            grid-template-columns: repeat(3, minmax(0, 1fr));
            gap: 10px;
          }

          .hop-huy-suat .o-thong-ke-huy-suat {
            display: flex;
            flex-direction: column;
            gap: 7px;
            padding: 13px;
            border: 1px solid #e2e8f0;
            border-radius: 10px;
            background: #ffffff;
            min-width: 0;
          }

          .hop-huy-suat .o-thong-ke-huy-suat span {
            font-size: 12px;
            color: #64748b;
          }

          .hop-huy-suat .o-thong-ke-huy-suat strong {
            font-size: 19px;
            color: #172033;
            overflow-wrap: anywhere;
          }

          .hop-huy-suat .ly-do-huy-suat {
            display: flex;
            flex-direction: column;
            gap: 8px;
            font-size: 14px;
            font-weight: 600;
          }

          .hop-huy-suat textarea {
            display: block;
            width: 100%;
            min-height: 96px;
            box-sizing: border-box;
            padding: 12px;
            border: 1px solid #cbd5e1;
            border-radius: 9px;
            background: #ffffff;
            color: #172033;
            font: inherit;
            font-weight: 400;
            resize: vertical;
          }

          .hop-huy-suat textarea:focus {
            outline: 2px solid rgba(153,46,36,.15);
            border-color: #992e24;
          }

          .hop-huy-suat .xac-nhan-huy-suat {
            display: flex;
            align-items: flex-start;
            gap: 10px;
            padding: 14px;
            background: #fff7ed;
            border: 1px solid #fed7aa;
            border-radius: 10px;
            color: #78350f;
            font-size: 13px;
            line-height: 1.65;
            cursor: pointer;
          }

          .hop-huy-suat input[type="checkbox"] {
            appearance: auto;
            width: 17px;
            height: 17px;
            min-width: 17px;
            flex: 0 0 17px;
            margin: 3px 0 0;
            accent-color: #992e24;
            cursor: pointer;
          }

          .hop-huy-suat .thao-tac-huy-suat {
            display: flex;
            justify-content: flex-end;
            flex-wrap: wrap;
            gap: 10px;
            padding-top: 16px;
            border-top: 1px solid #e2e8f0;
          }

          .hop-huy-suat .thao-tac-huy-suat button {
            min-height: 42px;
            padding: 10px 20px;
            border-radius: 8px;
            font-size: 14px;
            font-weight: 600;
            cursor: pointer;
          }

          .hop-huy-suat button[type="submit"] {
            background: #992e24;
            color: #ffffff;
            border: 1px solid #992e24;
          }

          .hop-huy-suat button[type="submit"]:hover:not(:disabled) {
            background: #81251d;
          }

          .hop-huy-suat button[type="button"] {
            background: #ffffff;
            color: #334155;
            border: 1px solid #cbd5e1;
          }

          .hop-huy-suat button:disabled {
            opacity: .55;
            cursor: not-allowed;
          }

          .hop-huy-suat .thong-bao-huy-suat {
            color: #b91c1c;
            font-weight: 500;
          }

          .hop-huy-suat .thong-bao-huy-suat:empty {
            display: none;
          }

          .hop-huy-suat [hidden] {
            display: none !important;
          }

          @media (max-width: 520px) {
            dialog.hop-huy-suat {
              padding: 18px;
            }

            .hop-huy-suat .thong-ke-huy-suat {
              grid-template-columns: repeat(2, minmax(0, 1fr));
            }

            .hop-huy-suat .thao-tac-huy-suat button {
              flex: 1;
            }
          }
        `;

        document.head.append(css);
      }

      hop.append(bieuMau);
      document.body.append(hop);
      hop.showModal();
      (anhHuong.cancellationRecorded ? nutDong : lyDo).focus();
    } catch (suCo) {
      loi(suCo);
    }
  }
  async function suaSuatChieu(suatDangXet) {
    if (!laQuanTri()) return;
    if (!coTheSua(suatDangXet)) {
      baoTrangThai("Chỉ được sửa suất sắp chiếu chưa bán vé.");
      return;
    }
    const bieuMau = layPhanTu("suat-form");
    bieuMau.reset();
    layPhanTu("suat-form-error").textContent = "";
    const [luaChonPhim, danhSachPhongChieu] = await Promise.all([
      CineSnackApi.goi("/api/admin/movies?size=100"),
      CineSnackApi.goi("/api/admin/rooms"),
    ]);
    const oChonPhim = truongNhap(bieuMau, "movieId"),
      oChonPhong = truongNhap(bieuMau, "roomId");
    oChonPhim.replaceChildren();
    for (const p of luaChonPhim) {
      const luaChonMuc = taoPhanTu("option", `${p.name} (${p.format || "chưa có định dạng"})`);
      luaChonMuc.value = p.id;
      oChonPhim.append(luaChonMuc);
    }
    if (!luaChonPhim.some((p) => p.id === suatDangXet.movieId)) {
      const luaChonMuc = taoPhanTu(
        "option",
        `${suatDangXet.movieName} (${suatDangXet.movieFormat || "chưa có định dạng"})`,
      );
      luaChonMuc.value = suatDangXet.movieId;
      oChonPhim.append(luaChonMuc);
    }
    truongNhap(bieuMau, "id").value = suatDangXet.id;
    const batDau = truongNhap(bieuMau, "startsAt");
    oChonPhim.value = suatDangXet.movieId;
    batDau.value = suatDangXet.startsAt.slice(0, 19);
    truongNhap(bieuMau, "price").value = suatDangXet.price;
    truongNhap(bieuMau, "vipSurcharge").value = suatDangXet.vipSurcharge || 0;
    truongNhap(bieuMau, "couplePrice").value = suatDangXet.couplePrice ?? "";
    const gioBatDauCu = batDau.value;
    function locPhongTheoDinhDang(phongDuocChon) {
      const maPhim = Number(oChonPhim.value);

      const dinhDang =
        luaChonPhim.find(
          (phim) => Number(phim.id) === maPhim
        )?.format ??
        (maPhim === Number(suatDangXet.movieId)
          ? suatDangXet.movieFormat
          : null);

      const khopDieuKien = danhSachPhongChieu.filter(
        (phong) =>
          ["2D", "3D"].includes(dinhDang) &&
          phong.type === dinhDang
      );

      oChonPhong.replaceChildren();

      const goiYNhap = taoPhanTu(
        "option",
        !dinhDang
          ? "Phim ch\u01b0a c\u00f3 \u0111\u1ecbnh d\u1ea1ng"
          : khopDieuKien.length
            ? "Ch\u1ecdn ph\u00f2ng " + dinhDang
            : "Kh\u00f4ng c\u00f3 ph\u00f2ng " + dinhDang + " ph\u00f9 h\u1ee3p"
      );

      goiYNhap.value = "";
      oChonPhong.append(goiYNhap);

      for (const phong of khopDieuKien) {
        const luaChonMuc = taoPhanTu(
          "option",
          `${phong.name} (${phong.type})`
        );

        luaChonMuc.value = phong.id;
        oChonPhong.append(luaChonMuc);
      }

      oChonPhong.value = khopDieuKien.some(
        (phong) => String(phong.id) === String(phongDuocChon)
      ) ? String(phongDuocChon) : "";

      oChonPhong.disabled = !khopDieuKien.length;

      function capNhatNutLuu() {
        const guiBieuMau = bieuMau.querySelector(
          "button[type=submit]"
        );

        guiBieuMau.disabled =
          !khopDieuKien.length ||
          !khopDieuKien.some(
            (phong) => String(phong.id) === oChonPhong.value
          );
      }

      oChonPhong.onchange = capNhatNutLuu;
      capNhatNutLuu();
    }

    locPhongTheoDinhDang(String(suatDangXet.roomId));
    oChonPhim.onchange = batDau.onchange = () => locPhongTheoDinhDang(oChonPhong.value);
    CineSnackGiaSuat.datCheDo(bieuMau, suatDangXet.pricingMode || "MANUAL");
    layPhanTu("suat-hop").showModal();
  }
  layPhanTu("suat-form").addEventListener("submit", async (suKien) => {
    suKien.preventDefault();
    if (!laQuanTri()) return;
    const bieuMau = suKien.currentTarget,
      guiBieuMau = bieuMau.querySelector("button[type=submit]");
    const maSo = truongNhap(bieuMau, "id").value;
    if (!maSo || guiBieuMau.disabled || !bieuMau.reportValidity()) return;
    const phongDaChon = truongNhap(bieuMau, "roomId");

    if (phongDaChon.disabled || !phongDaChon.value) {
      layPhanTu("suat-form-error").textContent =
        "H\u00e3y ch\u1ecdn ph\u00f2ng t\u01b0\u01a1ng th\u00edch v\u1edbi phim.";
      return;
    }

    const nhanBanDau = guiBieuMau.textContent;
    guiBieuMau.disabled = true;
    guiBieuMau.textContent = "Đang lưu suất chiếu…";
    guiBieuMau.setAttribute("aria-busy", "true");
    layPhanTu("suat-form-error").textContent = "";
    try {
      const duLieuTho = truongNhap(bieuMau, "startsAt").value;
      const noiDung = {
        movieId: Number(truongNhap(bieuMau, "movieId").value),
        roomId: Number(truongNhap(bieuMau, "roomId").value),
        startsAt: duLieuTho + (duLieuTho.length === 16 ? ":00" : "") + "+07:00",
        ...CineSnackGiaSuat.taoYeuCau(bieuMau),
        status: "SAP_CHIEU",
      };
      await CineSnackApi.goi("/api/admin/showtimes/" + maSo, {
        method: "PUT",
        body: noiDung,
      });
      layPhanTu("suat-hop").close();
      await taiDanhSachSuatChieu();
      baoTrangThai("Đã lưu suất chiếu.");
    } catch (ngoaiLe) {
      layPhanTu("suat-form-error").textContent = ngoaiLe.message;
    } finally {
      guiBieuMau.disabled = false;
      guiBieuMau.textContent = nhanBanDau;
      guiBieuMau.removeAttribute("aria-busy");
    }
  });
  CineSnackQuanTri.ganTaoNhieuSuat(nguCanh, taiDanhSachSuatChieu);
  for (const [maSo, doThayDoi] of [
    ["suat-truoc", -1],
    ["suat-sau", 1],
  ])
    layPhanTu(maSo).addEventListener("click", () => {
      trangSuat = Math.max(0, trangSuat + doThayDoi);
      taiDanhSachSuatChieu().catch(loi);
    });
  return {
    taiDanhSachSuatChieu,
    editShow: suaSuatChieu,
  };
};
