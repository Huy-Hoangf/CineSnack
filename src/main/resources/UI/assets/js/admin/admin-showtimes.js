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
  async function loadShows() {
    shows = await CineSnackApi.goi(
      `/api/admin/showtimes?page=${showPage}&size=100`,
    );
    layPhanTu("quan-tri-suat").replaceChildren();
    for (const s of shows) {
      const row = taoPhanTu("tr"),
        first = cell(row);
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
                await loadShows();
                notice("Đã cập nhật lịch chiếu.");
              },
            ),
          { deleteShow: s.id },
        ),
      );
      cell(row).append(actions);
      layPhanTu("quan-tri-suat").append(row);
    }
    layPhanTu("suat-so").textContent =
      `Trang ${showPage + 1} · ${shows.length} suất`;
    layPhanTu("suat-truoc").disabled = showPage === 0;
    layPhanTu("suat-sau").disabled = shows.length < 100;
    await timeline.refresh();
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
    if (show && !movieOptions.some((p) => p.id === show.movieId)) {
      const option = taoPhanTu("option", `${show.movieName} (${show.movieFormat || "chưa có định dạng"})`);
      option.value = show.movieId;
      movieSelect.append(option);
    }
    field(form, "id").value = show?.id || "";
    const startsAt = field(form, "startsAt"),
      status = field(form, "status");
    if (show) {
      movieSelect.value = show.movieId;
      startsAt.value = show.startsAt.slice(0, 19);
      field(form, "price").value = show.price;
      field(form, "vipSurcharge").value = show.vipSurcharge || 0;
      status.value = show.status;
    }
    const originalStart = startsAt.value;
    function filterRooms(selectedRoom) {
      const movieId = Number(movieSelect.value),
        originalMovie = show && movieId === show.movieId,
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
    filterRooms(show ? String(show.roomId) : "");
    movieSelect.onchange = startsAt.onchange = status.onchange = () => filterRooms(roomSelect.value);
    CineSnackShowPricing.setMode(form, show?.pricingMode || "MANUAL");
    layPhanTu("suat-form-title").textContent = show
      ? "Sửa suất chiếu"
      : "Thêm suất chiếu";
    layPhanTu("suat-hop").showModal();
  }
  layPhanTu("suat-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    if (!isAdmin()) return;
    const form = event.currentTarget,
      submit = form.querySelector("button[type=submit]");
    if (submit.disabled || !form.reportValidity()) return;
    const nhanBanDau = submit.textContent;
    submit.disabled = true;
    submit.textContent = "Đang lưu suất chiếu…";
    submit.setAttribute("aria-busy", "true");
    layPhanTu("suat-form-error").textContent = "";
    try {
      const id = field(form, "id").value,
        raw = field(form, "startsAt").value;
      const body = {
        movieId: Number(field(form, "movieId").value),
        roomId: Number(field(form, "roomId").value),
        startsAt: raw + (raw.length === 16 ? ":00" : "") + "+07:00",
        ...CineSnackShowPricing.request(form),
        status: field(form, "status").value,
      };
      await CineSnackApi.goi("/api/admin/showtimes" + (id ? "/" + id : ""), {
        method: id ? "PUT" : "POST",
        body,
      });
      layPhanTu("suat-hop").close();
      await loadShows();
      notice("Đã lưu suất chiếu.");
    } catch (err) {
      layPhanTu("suat-form-error").textContent = err.message;
    } finally {
      submit.disabled = false;
      submit.textContent = nhanBanDau;
      submit.removeAttribute("aria-busy");
    }
  });
  layPhanTu("them-suat").addEventListener("click", () => {
    if (isAdmin()) editShow(null).catch(error);
  });
  for (const [id, delta] of [
    ["suat-truoc", -1],
    ["suat-sau", 1],
  ])
    layPhanTu(id).addEventListener("click", () => {
      showPage = Math.max(0, showPage + delta);
      loadShows().catch(error);
    });
  return { loadShows, editShow };
};
