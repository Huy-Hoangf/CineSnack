"use strict";
window.CineSnackTheater = window.CineSnackTheater || {};
window.CineSnackTheater.rooms = (nguCanh) => {
  const {
    layPhanTu,
    field: truong,
    node: phanTu,
    api,
    error: loi,
    busy: dangBan,
    action: hanhDong,
    seats: ghe,
  } = nguCanh;
  let trangPhong = 0,
    phongDangSua,
    lanTaiPhong = 0;
  function suaPhong(phong) {
    phongDangSua = phong;
    const bieuMau = layPhanTu("room-form");
    bieuMau.reset();
    if (phong)
      for (const ten of ["name", "type", "status"])
        truong(bieuMau, ten).value = phong[ten];
    layPhanTu("room-title").textContent = phong
      ? "Sửa " + phong.name
      : "Thêm phòng";
    layPhanTu("room-error").textContent = "";
    layPhanTu("room-dialog").showModal();
  }
  async function taiPhong() {
    const lanTai = ++lanTaiPhong;
    const danhSachPhong = await api(`/management?page=${trangPhong}&size=20`);
    if (lanTai !== lanTaiPhong) return;
    layPhanTu("rooms-list").replaceChildren();
    for (const [viTri, phong] of danhSachPhong.entries()) {
      const hang = phanTu("tr");
      for (const [nhan, giaTri] of [
        ["STT", trangPhong * 20 + viTri + 1],
        ["Phòng", phong.name],
        ["Loại", phong.type],
        ["Số ghế", phong.seatCount],
        [
          "Trạng thái",
          phong.status === "HOAT_DONG" ? "Hoạt động" : "Ngừng hoạt động",
        ],
      ]) {
        const o = phanTu("td", giaTri);
        o.dataset.label = nhan;
        hang.append(o);
      }

      const oHanhDong = phanTu("td");

      oHanhDong.append(
        hanhDong("Sơ đồ ghế", () => ghe.openSeats(phong)),

        hanhDong("Bảng giá", () => {
          ghe.generation++;
          ghe.selectedRoom = null;
          layPhanTu("seats-panel").hidden = true;
          return CineSnackTheaterSettings.selectRoom(phong);
        }),

        hanhDong("Sửa phòng", () => suaPhong(phong)),

        hanhDong(
          "Xóa phòng",
          async () => {
            if (!confirm(`Xóa phòng “${phong.name}”?`)) return;

            await api(`/${phong.id}`, { method: "DELETE" });

            if (ghe.selectedRoom?.id === phong.id) {
              ghe.selectedRoom = null;
              layPhanTu("seats-panel").hidden = true;
            }

            CineSnackTheaterSettings.clearRoom();
            await taiPhong();

            layPhanTu("theater-status").textContent = "Đã xóa phòng chiếu.";
          },
          "account-button ops-danger",
        ),
      );

      hang.append(oHanhDong);

      layPhanTu("rooms-list").append(hang);
    }
    layPhanTu("rooms-prev").disabled = trangPhong === 0;
    layPhanTu("rooms-next").disabled = danhSachPhong.length < 20;
    layPhanTu("rooms-page").textContent = "Trang " + (trangPhong + 1);
    layPhanTu("rooms-empty").hidden = danhSachPhong.length > 0;
  }
  async function taiPhongLuuTru() {
    const danhSachPhong = await api("/archived?size=100");
    const danhSach = layPhanTu("archived-rooms");
    danhSach.replaceChildren();
    if (!danhSachPhong.length)
      danhSach.append(phanTu("p", "Chưa có phòng lưu trữ."));
    for (const [viTri, phong] of danhSachPhong.entries()) {
      const hang = phanTu(
        "p",
        `${phong.name} · ${phong.type} · ${phong.seatCount} ghế · Đã lưu trữ`,
      );
      hang.append(
        " ",
        hanhDong("Khôi phục", async () => {
          await api(`/${phong.id}/restore`, { method: "POST" });
          await Promise.all([taiPhong(), taiPhongLuuTru()]);
          layPhanTu("theater-status").textContent =
            "Đã khôi phục phòng về trạng thái ngừng hoạt động.";
        }),
      );
      danhSach.append(hang);
    }
  }
  layPhanTu("room-add").addEventListener("click", () => suaPhong(null));
  layPhanTu("archived-refresh").addEventListener("click", () =>
    taiPhongLuuTru().catch(loi),
  );
  for (const [ma, doLech] of [
    ["rooms-prev", -1],
    ["rooms-next", 1],
  ])
    layPhanTu(ma).addEventListener("click", () => {
      if (layPhanTu(ma).disabled) return;
      trangPhong = Math.max(0, trangPhong + doLech);
      layPhanTu("rooms-prev").disabled = true;
      layPhanTu("rooms-next").disabled = true;
      taiPhong().catch(loi);
    });
  layPhanTu("room-form").addEventListener("submit", (suKien) => {
    suKien.preventDefault();
    const bieuMau = suKien.currentTarget;
    dangBan(
      bieuMau.querySelector('[type="submit"]'),
      async () => {
        const noiDung = Object.fromEntries(
          ["name", "type", "status"].map((khoa) => [
            khoa,
            truong(bieuMau, khoa).value.trim(),
          ]),
        );
        const ketQua = await api(phongDangSua ? "/" + phongDangSua.id : "", {
          method: phongDangSua ? "PUT" : "POST",
          body: noiDung,
        });
        layPhanTu("room-dialog").close();
        trangPhong = 0;
        await taiPhong();
        if (ghe.selectedRoom?.id === ketQua.id)
          await ghe.openSeats({ ...ghe.selectedRoom, ...noiDung });
        layPhanTu("theater-status").textContent = "Đã lưu phòng chiếu.";
      },
      layPhanTu("room-error"),
    );
  });
  return { loadRooms: taiPhong };
};
