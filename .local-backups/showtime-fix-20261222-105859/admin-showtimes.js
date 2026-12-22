"use strict";

window.CineSnackAdmin = window.CineSnackAdmin || {};
window.CineSnackAdmin.showtimes = (nguCanh) => {
  const {
    layPhanTu,
    taoPhanTu,
    nhan,
    error: loi,
    notice,
    button: nut,
    cell,
    badge,
    field,
    confirmDelete,
    isAdmin,
  } = nguCanh;
  let cacSuat = [],
    showPage = 0;
  const timeline = CineSnackTimeline.init({
    container: layPhanTu("showtime-timeline"),
    listElement: layPhanTu("suat-list-panel"),
    countElement: layPhanTu("suat-so"),
    request: (duongDan) => CineSnackApi.goi(duongDan),
    onEdit: editShow,
    onError: loi,
  });
  function coTheSua(suat) {
    return suat.status === "SAP_CHIEU" && Number(suat.soldTickets || 0) === 0;
  }
  async function taiDanhSachSuatChieu() {
    cacSuat = await CineSnackApi.goi(`/api/admin/showtimes?page=${showPage}&size=100`);
    layPhanTu("quan-tri-suat").replaceChildren();
    for (const [viTri, s] of cacSuat.entries()) {
      const dong = taoPhanTu("tr");
      cell(dong, showPage * 100 + viTri + 1);
      const dau = cell(dong);
      dau.append(taoPhanTu("strong", s.movieName), taoPhanTu("small", s.roomName));
      if (s.soldTickets != null) dau.append(taoPhanTu("small", "Vé đã bán: " + s.soldTickets));
      const time = cell(dong);
      time.append(
        taoPhanTu("strong", CineSnack.dinhDangSuat(s.startsAt)),
        taoPhanTu("small", "Đến " + CineSnack.dinhDangSuat(s.endsAt)),
      );
      cell(
        dong,
        CineSnack.dinhDangTien(s.price) +
          " / " +
          CineSnack.dinhDangTien(Number(s.price) + Number(s.vipSurcharge || 0)) +
          " / " +
          CineSnack.dinhDangTien(s.couplePrice ?? 2 * (Number(s.price) + Number(s.vipSurcharge || 0))),
      );
      cell(dong).append(
        badge(nhan[s.status] || s.status, s.status === "HUY" ? "closed" : "neutral"),
      );
      const actions = taoPhanTu("div", undefined, "workspace-row-actions");
      if (coTheSua(s)) {
        actions.append(nut("Sửa", () => editShow(s), { editShow: s.id }));
      }
      actions.append(
        nut(
          "Xóa",
          () =>
            confirmDelete(
              "Xóa suất chiếu này? Suất đã phát sinh vé sẽ được hệ thống bảo vệ.",
              async () => {
                await CineSnackApi.goi(`/api/admin/showtimes/${s.id}`, {
                  method: "DELETE",
                });
                await taiDanhSachSuatChieu();
                notice("Đã cập nhật lịch chiếu.");
              },
            ),
          {
            deleteShow: s.id,
          },
        ),
      );
      if (s.status === "SAP_CHIEU")
        actions.append(
          nut("Hủy suất", () => moHuySuat(s), {
            cancelShow: s.id,
          }),
        );
      if (s.status === "HUY")
        actions.append(
          nut("Xem hủy/hoàn", () => moHuySuat(s), {
            cancelShow: s.id,
          }),
        );
      cell(dong).append(actions);
      layPhanTu("quan-tri-suat").append(dong);
    }
    layPhanTu("suat-so").textContent = `Trang ${showPage + 1} · ${cacSuat.length} suất`;
    layPhanTu("suat-truoc").disabled = showPage === 0;
    layPhanTu("suat-sau").disabled = cacSuat.length < 100;
    await timeline.refresh();
  }
  async function moHuySuat(suat) {
    if (!isAdmin()) return;
    try {
      const anhHuong = await CineSnackApi.goi(`/api/admin/showtimes/${suat.id}/cancellation`);
      const hop = taoPhanTu("dialog");
      hop.setAttribute("aria-label", "Hủy suất chiếu");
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
        taoPhanTu("h2", "Hủy suất chiếu"),
        thongTin,
        nhanLyDo,
        nhanXacNhan,
        taoPhanTu(
          "p",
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
          const ketQua = await CineSnackApi.goi(`/api/admin/showtimes/${suat.id}/cancellation`, {
            method: "POST",
            body: {
              reason: lyDo.value.trim(),
              confirmed: xacNhan.checked,
            },
          });
          hop.close();
          await taiDanhSachSuatChieu();
          notice(
            `Đã hủy suất; ${ketQua.refunds.length} yêu cầu hoàn tiền đang chờ xử lý thủ công. Chưa ghi nhận hoàn tiền thành công.`,
          );
        } catch (suCo) {
          thongBao.textContent = suCo.message;
        } finally {
          nutHuy.disabled = false;
          nutDong.disabled = false;
        }
      });
      hop.append(bieuMau);
      document.body.append(hop);
      hop.showModal();
      (anhHuong.cancellationRecorded ? nutDong : lyDo).focus();
    } catch (suCo) {
      loi(suCo);
    }
  }
  async function editShow(show) {
    if (!isAdmin()) return;
    if (!coTheSua(show)) {
      notice("Chỉ được sửa suất sắp chiếu chưa bán vé.");
      return;
    }
    const bieuMau = layPhanTu("suat-form");
    bieuMau.reset();
    layPhanTu("suat-form-error").textContent = "";
    const [movieOptions, rooms] = await Promise.all([
      CineSnackApi.goi("/api/admin/movies?size=100"),
      CineSnackApi.goi("/api/admin/rooms"),
    ]);
    const movieSelect = field(bieuMau, "movieId"),
      roomSelect = field(bieuMau, "roomId");
    movieSelect.replaceChildren();
    for (const p of movieOptions) {
      const option = taoPhanTu("option", `${p.name} (${p.format || "chưa có định dạng"})`);
      option.value = p.id;
      movieSelect.append(option);
    }
    if (!movieOptions.some((p) => p.id === show.movieId)) {
      const option = taoPhanTu(
        "option",
        `${show.movieName} (${show.movieFormat || "chưa có định dạng"})`,
      );
      option.value = show.movieId;
      movieSelect.append(option);
    }
    field(bieuMau, "id").value = show.id;
    const batDau = field(bieuMau, "startsAt");
    movieSelect.value = show.movieId;
    batDau.value = show.startsAt.slice(0, 19);
    field(bieuMau, "price").value = show.price;
    field(bieuMau, "vipSurcharge").value = show.vipSurcharge || 0;
    field(bieuMau, "couplePrice").value = show.couplePrice ?? "";
    const originalStart = batDau.value;
    function filterRooms(selectedRoom) {
      const maPhim = Number(movieSelect.value);

      const dinhDang =
        movieOptions.find(
          (phim) => Number(phim.id) === maPhim
        )?.format ??
        (maPhim === Number(show.movieId)
          ? show.movieFormat
          : null);

      const matching = rooms.filter(
        (phong) =>
          ["2D", "3D"].includes(dinhDang) &&
          phong.type === dinhDang &&
          phong.status === "HOAT_DONG"
      );

      roomSelect.replaceChildren();

      const placeholder = taoPhanTu(
        "option",
        !dinhDang
          ? "Phim ch\u01b0a c\u00f3 \u0111\u1ecbnh d\u1ea1ng"
          : matching.length
            ? "Ch\u1ecdn ph\u00f2ng " + dinhDang
            : "Kh\u00f4ng c\u00f3 ph\u00f2ng " + dinhDang + " ph\u00f9 h\u1ee3p"
      );

      placeholder.value = "";
      roomSelect.append(placeholder);

      for (const phong of matching) {
        const option = taoPhanTu(
          "option",
          `${phong.name} (${phong.type})`
        );

        option.value = phong.id;
        roomSelect.append(option);
      }

      roomSelect.value = matching.some(
        (phong) => String(phong.id) === String(selectedRoom)
      ) ? String(selectedRoom) : "";

      roomSelect.disabled = !matching.length;

      function capNhatNutLuu() {
        const submit = bieuMau.querySelector(
          "button[type=submit]"
        );

        submit.disabled =
          !matching.length ||
          !matching.some(
            (phong) => String(phong.id) === roomSelect.value
          );
      }

      roomSelect.onchange = capNhatNutLuu;
      capNhatNutLuu();
    }

    filterRooms(String(show.roomId));
    movieSelect.onchange = batDau.onchange = () => filterRooms(roomSelect.value);
    CineSnackShowPricing.datCheDo(bieuMau, show.pricingMode || "MANUAL");
    layPhanTu("suat-hop").showModal();
  }
  layPhanTu("suat-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    if (!isAdmin()) return;
    const bieuMau = event.currentTarget,
      submit = bieuMau.querySelector("button[type=submit]");
    const maSo = field(bieuMau, "id").value;
    if (!maSo || submit.disabled || !bieuMau.reportValidity()) return;
    const phongDaChon = field(bieuMau, "roomId");

    if (phongDaChon.disabled || !phongDaChon.value) {
      layPhanTu("suat-form-error").textContent =
        "H\u00e3y ch\u1ecdn ph\u00f2ng t\u01b0\u01a1ng th\u00edch v\u1edbi phim.";
      return;
    }

    const nhanBanDau = submit.textContent;
    submit.disabled = true;
    submit.textContent = "Đang lưu suất chiếu…";
    submit.setAttribute("aria-busy", "true");
    layPhanTu("suat-form-error").textContent = "";
    try {
      const raw = field(bieuMau, "startsAt").value;
      const noiDung = {
        movieId: Number(field(bieuMau, "movieId").value),
        roomId: Number(field(bieuMau, "roomId").value),
        startsAt: raw + (raw.length === 16 ? ":00" : "") + "+07:00",
        ...CineSnackShowPricing.taoYeuCau(bieuMau),
        status: "SAP_CHIEU",
      };
      await CineSnackApi.goi("/api/admin/showtimes/" + maSo, {
        method: "PUT",
        body: noiDung,
      });
      layPhanTu("suat-hop").close();
      await taiDanhSachSuatChieu();
      notice("Đã lưu suất chiếu.");
    } catch (err) {
      layPhanTu("suat-form-error").textContent = err.message;
    } finally {
      submit.disabled = false;
      submit.textContent = nhanBanDau;
      submit.removeAttribute("aria-busy");
    }
  });
  CineSnackAdmin.ganTaoNhieuSuat(nguCanh, taiDanhSachSuatChieu);
  for (const [maSo, delta] of [
    ["suat-truoc", -1],
    ["suat-sau", 1],
  ])
    layPhanTu(maSo).addEventListener("click", () => {
      showPage = Math.max(0, showPage + delta);
      taiDanhSachSuatChieu().catch(loi);
    });
  return {
    taiDanhSachSuatChieu,
    editShow,
  };
};
