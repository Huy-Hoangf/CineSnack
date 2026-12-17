"use strict";
window.CineSnackAdmin = window.CineSnackAdmin || {};
window.CineSnackAdmin.showtimes = (context) => {
  const {
    layPhanTu, taoPhanTu, nhan, error, notice, button, cell, badge, field, confirmDelete,
    isAdmin,
  } = context;
  let shows = [], showPage = 0;
  const timeline = CineSnackTimeline.init({
    container: layPhanTu("showtime-timeline"),
    listElement: layPhanTu("suat-list-panel"),
    countElement: layPhanTu("suat-so"),
    request: (url) => CineSnackApi.goi(url),
    onEdit: editShow,
    onError: error,
  });
  async function taiDanhSachSuatChieu() {
    shows = await CineSnackApi.goi(
      `/api/admin/showtimes?page=${showPage}&size=100`,
    );
    layPhanTu("quan-tri-suat").replaceChildren();
    for (const [viTri, s] of shows.entries()) {
      const row = taoPhanTu("tr");
      cell(row, showPage * 100 + viTri + 1);
      const first = cell(row);
      first.append(
        taoPhanTu("strong", s.movieName),
        taoPhanTu("small", s.roomName),
      );
      const time = cell(row);
      time.append(
        taoPhanTu("strong", CineSnack.dinhDangSuat(s.startsAt)),
        taoPhanTu("small", "Đến " + CineSnack.dinhDangSuat(s.endsAt)),
      );
      cell(
        row,
        CineSnack.dinhDangTien(s.price) +
          " / " +
          CineSnack.dinhDangTien(Number(s.price) + Number(s.vipSurcharge || 0)),
      );
      cell(row).append(
        badge(
          nhan[s.status] || s.status,
          s.status === "HUY" ? "closed" : "neutral",
        ),
      );
      const actions = taoPhanTu("div", undefined, "workspace-row-actions");
      actions.append(
        button("Sửa", () => editShow(s), { editShow: s.id }),
        button(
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
          { deleteShow: s.id },
        ),
      );
      if (s.status === "SAP_CHIEU") actions.append(button("Hủy suất", () => moHuySuat(s), { cancelShow: s.id }));
      if (s.status === "HUY") actions.append(button("Xem hủy/hoàn", () => moHuySuat(s), { cancelShow: s.id }));
      cell(row).append(actions);
      layPhanTu("quan-tri-suat").append(row);
    }
    layPhanTu("suat-so").textContent =
      `Trang ${showPage + 1} · ${shows.length} suất`;
    layPhanTu("suat-truoc").disabled = showPage === 0;
    layPhanTu("suat-sau").disabled = shows.length < 100;
    await timeline.refresh();
  }
  async function moHuySuat(suat) {
    if (!isAdmin()) return;
    try {
      const anhHuong = await CineSnackApi.goi(`/api/admin/showtimes/${suat.id}/cancellation`);
      const hop = taoPhanTu("dialog");
      hop.setAttribute("aria-label", "Hủy suất chiếu");
      const bieuMau = taoPhanTu("form");
      const thongTin = taoPhanTu("p", `${suat.movieName} · ${suat.roomName} · ${CineSnack.dinhDangSuat(suat.startsAt)}. ${anhHuong.paidOrders} đơn đã trả tiền, ${anhHuong.paidTickets} vé đã trả tiền, ${anhHuong.heldTickets} vé đang giữ, ${anhHuong.checkedTickets} vé đã soát. Tổng tiền các đơn liên quan: ${CineSnack.dinhDangTien(anhHuong.paidAmount)}; ${anhHuong.snackQuantity} phần bắp nước.`);
      const lyDo = taoPhanTu("textarea");
      lyDo.required = true; lyDo.maxLength = 500;
      const nhanLyDo = taoPhanTu("label", "Lý do hủy suất"); nhanLyDo.append(lyDo);
      const xacNhan = taoPhanTu("input"); xacNhan.type = "checkbox"; xacNhan.required = true;
      const nhanXacNhan = taoPhanTu("label", "Tôi xác nhận ngừng bán và vô hiệu hóa vé; yêu cầu hoàn tiền chỉ được ghi nhận chờ xử lý, chưa có tiền được hoàn.");
      nhanXacNhan.prepend(xacNhan);
      const nutHuy = taoPhanTu("button", "Xác nhận hủy suất", "nut"); nutHuy.type = "submit";
      const nutDong = taoPhanTu("button", "Đóng", "nut phu"); nutDong.type = "button";
      const thongBao = taoPhanTu("p"); thongBao.setAttribute("role", "status");
      nutDong.addEventListener("click", () => hop.close());
      hop.addEventListener("close", () => hop.remove());
      bieuMau.append(taoPhanTu("h2", "Hủy suất chiếu"), thongTin, nhanLyDo, nhanXacNhan,
        taoPhanTu("p", "Đơn có nhiều suất hoặc bắp nước đã nhận sẽ cần đối chiếu thủ công; không tự hoàn tiền hay xóa hóa đơn."),
        nutHuy, nutDong, thongBao);
      if (anhHuong.cancellationRecorded) {
        nhanLyDo.hidden = nhanXacNhan.hidden = nutHuy.hidden = true;
        lyDo.required = xacNhan.required = false;
        for (const yeuCau of anhHuong.refunds) bieuMau.append(taoPhanTu("p",
          `${yeuCau.orderCode} · Chờ xử lý hoàn tiền · Giới hạn tối đa theo tiền đơn: ${CineSnack.dinhDangTien(yeuCau.maximumAmount)}${yeuCau.manualReview ? " · Cần phân bổ và duyệt thủ công" : ""}. Chưa hoàn tiền.`));
      }
      bieuMau.addEventListener("submit", async (suKien) => {
        suKien.preventDefault();
        if (nutHuy.disabled || !bieuMau.reportValidity()) return;
        nutHuy.disabled = true; nutDong.disabled = true;
        try {
          const ketQua = await CineSnackApi.goi(`/api/admin/showtimes/${suat.id}/cancellation`, {
            method: "POST", body: { reason: lyDo.value.trim(), confirmed: xacNhan.checked },
          });
          hop.close();
          await taiDanhSachSuatChieu();
          notice(`Đã hủy suất; ${ketQua.refunds.length} yêu cầu hoàn tiền đang chờ xử lý thủ công. Chưa ghi nhận hoàn tiền thành công.`);
        } catch (suCo) { thongBao.textContent = suCo.message; }
        finally { nutHuy.disabled = false; nutDong.disabled = false; }
      });
      hop.append(bieuMau); document.body.append(hop); hop.showModal();
      (anhHuong.cancellationRecorded ? nutDong : lyDo).focus();
    } catch (suCo) { error(suCo); }
  }
  async function editShow(show) {
    const form = layPhanTu("suat-form");
    form.reset();
    layPhanTu("suat-form-error").textContent = "";
    const [movieOptions, rooms] = await Promise.all([
      CineSnackApi.goi("/api/admin/movies?size=100"),
      CineSnackApi.goi("/api/admin/rooms"),
    ]);
    const movieSelect = field(form, "movieId"),
      roomSelect = field(form, "roomId");
    movieSelect.replaceChildren();
    for (const p of movieOptions) {
      const option = taoPhanTu("option", `${p.name} (${p.format || "chưa có định dạng"})`);
      option.value = p.id;
      movieSelect.append(option);
    }
    if (!movieOptions.some((p) => p.id === show.movieId)) {
      const option = taoPhanTu("option", `${show.movieName} (${show.movieFormat || "chưa có định dạng"})`);
      option.value = show.movieId;
      movieSelect.append(option);
    }
    field(form, "id").value = show.id;
    const startsAt = field(form, "startsAt"),
      status = field(form, "status");
    movieSelect.value = show.movieId;
    startsAt.value = show.startsAt.slice(0, 19);
    field(form, "price").value = show.price;
    field(form, "vipSurcharge").value = show.vipSurcharge || 0;
    status.value = show.status;
    const originalStart = startsAt.value;
    function filterRooms(selectedRoom) {
      const movieId = Number(movieSelect.value),
        originalMovie = movieId === show.movieId,
        format = movieOptions.find((movie) => movie.id === movieId)?.format ??
          (originalMovie ? show.movieFormat : null);
      const matching = rooms.filter((room) => format && room.type === format);
      const keepsOriginalSchedule = originalMovie && startsAt.value === originalStart &&
        !(show.status === "HUY" && status.value !== "HUY");
      if (keepsOriginalSchedule && !matching.some((room) => room.id === show.roomId)) {
        matching.unshift({ id: show.roomId, name: `${show.roomName} (phòng hiện tại)` });
      }
      roomSelect.replaceChildren();
      for (const room of matching) {
        const option = taoPhanTu("option", room.name);
        option.value = room.id;
        roomSelect.append(option);
      }
      if (matching.some((room) => String(room.id) === selectedRoom)) {
        roomSelect.value = selectedRoom;
      }
      if (!matching.length) {
        const option = taoPhanTu("option", format ? `Chưa có phòng ${format} hoạt động` : "Hãy cập nhật định dạng 2D hoặc 3D cho phim");
        option.value = "";
        roomSelect.append(option);
      }
    }
    filterRooms(String(show.roomId));
    movieSelect.onchange = startsAt.onchange = status.onchange = () => filterRooms(roomSelect.value);
    CineSnackShowPricing.datCheDo(form, show.pricingMode || "MANUAL");
    layPhanTu("suat-hop").showModal();
  }
  layPhanTu("suat-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    if (!isAdmin()) return;
    const form = event.currentTarget,
      submit = form.querySelector("button[type=submit]");
    const id = field(form, "id").value;
    if (!id || submit.disabled || !form.reportValidity()) return;
    const nhanBanDau = submit.textContent;
    submit.disabled = true;
    submit.textContent = "Đang lưu suất chiếu…";
    submit.setAttribute("aria-busy", "true");
    layPhanTu("suat-form-error").textContent = "";
    try {
      const raw = field(form, "startsAt").value;
      const body = {
        movieId: Number(field(form, "movieId").value),
        roomId: Number(field(form, "roomId").value),
        startsAt: raw + (raw.length === 16 ? ":00" : "") + "+07:00",
        ...CineSnackShowPricing.taoYeuCau(form),
        status: field(form, "status").value,
      };
      await CineSnackApi.goi("/api/admin/showtimes/" + id, {
        method: "PUT",
        body,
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
  CineSnackAdmin.ganTaoNhieuSuat(context, taiDanhSachSuatChieu);
  for (const [id, delta] of [
    ["suat-truoc", -1],
    ["suat-sau", 1],
  ])
    layPhanTu(id).addEventListener("click", () => {
      showPage = Math.max(0, showPage + delta);
      taiDanhSachSuatChieu().catch(error);
    });
  return { taiDanhSachSuatChieu, editShow };
};
