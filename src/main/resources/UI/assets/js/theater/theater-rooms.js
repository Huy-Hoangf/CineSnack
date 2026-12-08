"use strict";
window.CineSnackTheater = window.CineSnackTheater || {};
window.CineSnackTheater.rooms = (context) => {
  const { layPhanTu, field, node, api, error, busy, action, seats } = context;
  let roomPage = 0, editedRoom, roomGeneration = 0;
  function editRoom(room) {
    editedRoom = room;
    const f = layPhanTu("room-form");
    f.reset();
    if (room)
      for (const name of ["name", "type", "status"])
        field(f, name).value = room[name];
    layPhanTu("room-title").textContent = room
      ? "Sửa " + room.name
      : "Thêm phòng";
    layPhanTu("room-error").textContent = "";
    layPhanTu("room-dialog").showModal();
  }
  async function loadRooms() {
    const generation = ++roomGeneration;
    const rooms = await api(`/management?page=${roomPage}&size=20`);
    if (generation !== roomGeneration) return;
    layPhanTu("rooms-list").replaceChildren();
    for (const room of rooms) {
      const row = node("tr");
      for (const [label, value] of [
        ["Phòng", room.name],
        ["Loại", room.type],
        ["Số ghế", room.seatCount],
        [
          "Trạng thái",
          room.status === "HOAT_DONG" ? "Hoạt động" : "Ngừng hoạt động",
        ],
      ]) {
        const cell = node("td", value);
        cell.dataset.label = label;
        row.append(cell);
      }
      const actions = node("td");
      actions.append(
        action("Sơ đồ ghế", () => seats.openSeats(room)),
        action("Bảng giá", () => {
          seats.generation++;
          seats.selectedRoom = null;
          layPhanTu("seats-panel").hidden = true;
          return CineSnackTheaterSettings.selectRoom(room);
        }),
        action("Sửa phòng", () => editRoom(room)),
        action("Xóa phòng", async () => {
          if (!confirm(`Xóa phòng “${room.name}”?`)) return;
          await api(`/${room.id}`, { method: "DELETE" });
          if (seats.selectedRoom?.id === room.id) {
            seats.selectedRoom = null;
            layPhanTu("seats-panel").hidden = true;
          }
          CineSnackTheaterSettings.clearRoom();
          await loadRooms();
          layPhanTu("theater-status").textContent = "Đã xóa phòng chiếu.";
        }, "account-button ops-danger"),
      );
      row.append(actions);
      layPhanTu("rooms-list").append(row);
    }
    layPhanTu("rooms-prev").disabled = roomPage === 0;
    layPhanTu("rooms-next").disabled = rooms.length < 20;
    layPhanTu("rooms-page").textContent = "Trang " + (roomPage + 1);
    layPhanTu("rooms-empty").hidden = rooms.length > 0;
  }
  async function loadArchived() {
    const rooms = await api("/archived?size=100");
    const list = layPhanTu("archived-rooms");
    list.replaceChildren();
    if (!rooms.length) list.append(node("p", "Chưa có phòng lưu trữ."));
    for (const room of rooms) {
      const row = node(
        "p",
        `${room.name} · ${room.type} · ${room.seatCount} ghế · Đã lưu trữ`,
      );
      row.append(
        " ",
        action("Khôi phục", async () => {
          await api(`/${room.id}/restore`, { method: "POST" });
          await Promise.all([loadRooms(), loadArchived()]);
          layPhanTu("theater-status").textContent =
            "Đã khôi phục phòng về trạng thái ngừng hoạt động.";
        }),
      );
      list.append(row);
    }
  }
  layPhanTu("room-add").addEventListener("click", () => editRoom(null));
  layPhanTu("archived-refresh").addEventListener("click", () =>
    loadArchived().catch(error),
  );
  for (const [id, delta] of [
    ["rooms-prev", -1],
    ["rooms-next", 1],
  ])
    layPhanTu(id).addEventListener("click", () => {
      if (layPhanTu(id).disabled) return;
      roomPage = Math.max(0, roomPage + delta);
      layPhanTu("rooms-prev").disabled = true;
      layPhanTu("rooms-next").disabled = true;
      loadRooms().catch(error);
    });
  layPhanTu("room-form").addEventListener("submit", (event) => {
    event.preventDefault();
    const f = event.currentTarget;
    busy(
      f.querySelector('[type="submit"]'),
      async () => {
        const body = Object.fromEntries(
          ["name", "type", "status"].map((k) => [k, field(f, k).value.trim()]),
        );
        const result = await api(editedRoom ? "/" + editedRoom.id : "", {
          method: editedRoom ? "PUT" : "POST",
          body,
        });
        layPhanTu("room-dialog").close();
        roomPage = 0;
        await loadRooms();
        if (seats.selectedRoom?.id === result.id)
          await seats.openSeats({ ...seats.selectedRoom, ...body });
        layPhanTu("theater-status").textContent = "Đã lưu phòng chiếu.";
      },
      layPhanTu("room-error"),
    );
  });
  return { loadRooms };
};
