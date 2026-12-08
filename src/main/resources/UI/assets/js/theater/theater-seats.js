"use strict";
window.CineSnackTheater = window.CineSnackTheater || {};
window.CineSnackTheater.seats = (context) => {
  const { layPhanTu, field, api, busy, action, loadRooms } = context;
  let selectedRoom, editedSeat, seatGeneration = 0;
  function editSeat(seat) {
    editedSeat = { ...seat, roomId: selectedRoom.id };
    const f = layPhanTu("seat-form");
    for (const name of ["code", "type", "status"])
      field(f, name).value = seat[name];
    layPhanTu("seat-title").textContent =
      selectedRoom.name + " · Ghế " + seat.code;
    layPhanTu("seat-error").textContent = "";
    layPhanTu("seat-dialog").showModal();
  }
  async function openSeats(room) {
    CineSnackTheaterSettings.clearRoom();
    const generation = ++seatGeneration;
    layPhanTu("seats-panel").hidden = true;
    const seats = await api(`/${room.id}/seats`);
    if (generation !== seatGeneration) return;
    selectedRoom = room;
    layPhanTu("seats-panel").hidden = false;
    layPhanTu("seats-title").textContent = "Sơ đồ ghế · " + room.name;
    layPhanTu("seat-setup").hidden =
      seats.length > 0 || room.status !== "HOAT_DONG";
    layPhanTu("seat-summary").textContent =
      seats.length +
      " ghế · " +
      seats.filter((s) => s.status === "HOAT_DONG").length +
      " ghế hoạt động";
    const map = layPhanTu("seat-map");
    map.replaceChildren();
    const parsed = seats.map((seat) => ({
      seat,
      match: /^([A-Z])(\d+)$/.exec(seat.code),
    }));
    const columns = Math.max(
      1,
      ...parsed.map((x) => (x.match ? Number(x.match[2]) : 1)),
    );
    map.style.gridTemplateColumns = `repeat(${Math.min(columns, 100)}, 44px)`;
    for (const { seat, match } of parsed) {
      const b = action(seat.code, () => editSeat(seat));
      b.className =
        "theater-seat" +
        (seat.type === "VIP" ? " vip" : "") +
        (seat.type === "COUPLE" ? " couple" : "") +
        (seat.status !== "HOAT_DONG" ? " locked" : "");
      const type = seat.type === "COUPLE" ? "Couple" : seat.type === "VIP" ? "VIP" : "thường";
      b.setAttribute(
        "aria-label",
        `Ghế ${seat.code}, ${type}, ${seat.status === "HOAT_DONG" ? "hoạt động" : "đang khóa"}`,
      );
      if (match) {
        b.style.gridRow = String(match[1].charCodeAt(0) - 64);
        b.style.gridColumn = String(Number(match[2]));
      }
      map.append(b);
    }
    layPhanTu("seats-title").focus();
  }
  layPhanTu("seat-setup").addEventListener("submit", (event) => {
    event.preventDefault();
    const f = event.currentTarget;
    const room = selectedRoom;
    busy(f.querySelector('[type="submit"]'), async () => {
      await api(`/${room.id}/seats/setup`, {
        method: "POST",
        body: {
          rows: Number(field(f, "rows").value),
          columns: Number(field(f, "columns").value),
          type: field(f, "type").value,
        },
      });
      await loadRooms();
      if (selectedRoom?.id === room.id) await openSeats(room);
      layPhanTu("theater-status").textContent = "Đã tạo sơ đồ ghế.";
    });
  });
  layPhanTu("seat-form").addEventListener("submit", (event) => {
    event.preventDefault();
    const f = event.currentTarget;
    const seat = editedSeat;
    busy(
      f.querySelector('[type="submit"]'),
      async () => {
        const body = Object.fromEntries(
          ["code", "type", "status"].map((k) => [k, field(f, k).value.trim()]),
        );
        await api(`/${seat.roomId}/seats/${seat.id}`, { method: "PUT", body });
        layPhanTu("seat-dialog").close();
        if (selectedRoom?.id === seat.roomId) await openSeats(selectedRoom);
        layPhanTu("theater-status").textContent = "Đã lưu ghế.";
      },
      layPhanTu("seat-error"),
    );
  });
  return {
    openSeats,
    get selectedRoom() { return selectedRoom; },
    set selectedRoom(room) { selectedRoom = room; },
    get generation() { return seatGeneration; },
    set generation(value) { seatGeneration = value; },
  };
};
