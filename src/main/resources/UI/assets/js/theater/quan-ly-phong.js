"use strict";
window.CineSnackRap = window.CineSnackRap || {};
window.CineSnackRap.phong = (nguCanh) => {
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
    const bieuMau = layPhanTu("mau-phong");
    bieuMau.reset();
    if (phong)
      for (const ten of ["name", "type", "status"]) truong(bieuMau, ten).value = phong[ten];
    layPhanTu("tieu-de-phong").textContent = phong ? "Sửa " + phong.name : "Thêm phòng";
    layPhanTu("loi-phong").textContent = "";
    layPhanTu("hop-phong").showModal();
  }
  async function khoiPhucHoatDong(phong) {
    const duongDan = `/${phong.id}/incident`;
    const {
      cacSuat,
      tamNgung,
      quaGio = []
    } = await api(duongDan);

    const hop = phanTu("dialog", undefined, "su-co-phong");
    const mau = phanTu("form");
    const ketQua = phanTu("div");

    hop.setAttribute("aria-label", "Khôi phục phòng chiếu");
    ketQua.setAttribute("role", "status");

    mau.append(
      phanTu("h2", "Khôi phục phòng chiếu"),
      phanTu("p", phong.name + " · " + phong.type),
      phanTu("p", "Trạng thái hiện tại: Ngừng hoạt động")
    );

    {
      if (tamNgung && cacSuat.length > 0) {
        mau.append(
          phanTu(
            "p",
            "Phòng hiện còn " + cacSuat.length +
            " suất chiếu chưa kết thúc."
          ),
          phanTu(
            "p",
            "Các suất tương lai chưa hủy sẽ tiếp tục hoạt động bình thường."
          ),
          phanTu(
            "p",
            "Nếu có suất đang trong giờ chiếu, cần xử lý riêng trước khi mở lại."
          )
        );
      }

      mau.append(
        phanTu("p", "Trạng thái sau khôi phục: Hoạt động"),
        phanTu(
          "p",
          "Các suất đã hủy và yêu cầu hoàn tiền được giữ nguyên."
        )
      );

      function taoXacNhan(noiDung) {
        const nhan = phanTu("label", noiDung);
        const o = phanTu("input");

        o.type = "checkbox";
        o.required = true;

        Object.assign(o.style, {
          width: "17px",
          height: "17px",
          minWidth: "17px",
          margin: "0",
          flexShrink: "0",
          accentColor: "#172554"
        });

        Object.assign(nhan.style, {
          display: "flex",
          alignItems: "center",
          gap: "10px",
          padding: "12px",
          border: "1px solid #e2e8f0",
          borderRadius: "8px",
          background: "#f8fafc",
          cursor: "pointer"
        });

        nhan.prepend(o);
        mau.append(nhan);

        return o;
      }

      let doiChieu = null;

      if (tamNgung && quaGio.length) {
        mau.append(
          phanTu(
            "p",
            "Các suất cần đối chiếu: " + quaGio.join(", ")
          )
        );

        doiChieu = taoXacNhan(
          "Tôi đã đối chiếu các suất trên và không còn vướng mắc."
        );
      }

      const xacNhan = taoXacNhan(
        "Tôi xác nhận phòng đã đủ điều kiện phục vụ."
      );

      const gui = phanTu(
        "button",
        "Khôi phục phòng",
        "nut-tai-khoan"
      );

      gui.type = "submit";
      gui.disabled = true;

      function capNhatNut() {
        gui.disabled =
          !xacNhan.checked ||
          (doiChieu && !doiChieu.checked);
      }

      xacNhan.onchange = capNhatNut;

      if (doiChieu) {
        doiChieu.onchange = capNhatNut;
      }

      mau.append(
        gui,
        ketQua,
        hanhDong("Hủy bỏ", () => hop.close())
      );

      mau.onsubmit = e => {
        e.preventDefault();

        if (gui.disabled || !xacNhan.checked ||
            (doiChieu && !doiChieu.checked)) return;

        dangBan(gui, async () => {
          if (tamNgung) {
            await api(duongDan + "/restore", {
              method: "POST",
              body: {
                xacNhan: true,
                daDoiChieu: quaGio
              }
            });
          } else {
            await api(`/${phong.id}`, {
              method: "PUT",
              body: {
                name: phong.name,
                type: phong.type,
                status: "HOAT_DONG"
              }
            });
          }

          gui.hidden = true;
          xacNhan.disabled = true;
          if (doiChieu) doiChieu.disabled = true;

          CineSnackCauHinhRap.boPhong();

          try {
            await taiPhong();

            layPhanTu("trang-thai-rap").textContent =
              "Đã khôi phục hoạt động " + phong.name + ".";

            hop.close();
          } catch {
            ketQua.textContent =
              "Đã khôi phục phòng. Hãy tải lại danh sách.";
          }
        }, ketQua);
      };
    }

    Object.assign(hop.style, {
      width: "min(480px, calc(100vw - 32px))",
      padding: "24px",
      borderRadius: "14px",
      border: "1px solid #e2e8f0",
      boxSizing: "border-box"
    });

    Object.assign(mau.style, {
      display: "flex",
      flexDirection: "column",
      gap: "12px"
    });

    hop.append(mau);
    document.body.append(hop);
    hop.onclose = () => hop.remove();
    hop.showModal();
  }

  async function moSuCo(phong) {
    const duongDan = "/" + phong.id + "/incident";
    const { cacSuat, tamNgung, quaGio = [] } = await api(duongDan);
    if (!tamNgung && phong.status !== "HOAT_DONG")
      throw new Error("Phòng đang ngừng hoạt động thông thường. Dùng Sửa phòng để đổi trạng thái.");
    const hop = phanTu("dialog", undefined, "su-co-phong");
    const mau = phanTu("form"), ketQua = phanTu("div"), tong = phanTu("strong");
    hop.setAttribute("aria-label", "Sự cố phòng");
    ketQua.setAttribute("role", "status");
    const khoiPhuc = tamNgung && !cacSuat.length;
    const lyDo = phanTu("textarea");
    lyDo.maxLength = 500;
    lyDo.required = !khoiPhuc;
    const nhan = phanTu("label", "Lý do tạm ngừng");
    nhan.append(lyDo);
    const oChon = (ten, xuLy) => {
      const dong = phanTu("label", ten), o = phanTu("input");
      o.type = "checkbox";
      dong.prepend(o);
      mau.append(dong);
      if (xuLy) o.onchange = xuLy;
      return o;
    };
    mau.append(phanTu("h2", phong.name + (tamNgung ? " · Tạm ngừng" : " · Sự cố")));
    const daChon = () => cacSuat.filter((_, i) => cacO[i].checked);
    function tinhLai() {
      const chon = daChon();
      tatCa.checked = chon.length === cacSuat.length && !!chon.length;
      tatCa.indeterminate = chon.length > 0 && !tatCa.checked;
      tong.textContent = CineSnack.tongHopSuCo(chon);
    }
    const tatCa = oChon("Chọn tất cả suất", () => {
      for (const o of cacO) o.checked = tatCa.checked;
      tinhLai();
    });
    if (!cacSuat.length) tatCa.parentElement.remove();
    const ten = s => s.tenPhim + " · " + CineSnack.dinhDangSuat(s.startsAt);
    const cacO = cacSuat.map(s => oChon(ten(s) + " · " + s.checkedTickets + " vé đã soát", tinhLai));
    if (!khoiPhuc) {
      tinhLai();
      mau.append(tong, phanTu("p", "Chỉ hủy suất được chọn. Phòng ngừng bán cả khi có suất xử lý lỗi. Tiền hoàn cần xác nhận riêng."), nhan);
    }
    if (khoiPhuc && quaGio.length) {
      mau.append(phanTu("p", "Suất có vé đã hết giờ trong thời gian ngừng phòng: " + quaGio.join(", ") +
        ". Không thể hủy hồi tố. Hãy xử lý riêng với khách trước khi mở lại."));
      oChon("Tôi đã đối chiếu các suất trên và không còn vướng mắc").required = true;
    }
    const xacNhan = oChon(khoiPhuc ? "Phòng đã đủ điều kiện phục vụ" : "Xác nhận ngừng phòng và hủy các suất đã chọn");
    xacNhan.required = true;
    const gui = phanTu("button", khoiPhuc ? "Mở lại phòng" : "Xác nhận xử lý", "nut-tai-khoan");
    mau.append(gui, ketQua, hanhDong("Đóng", () => hop.close()));
    mau.onsubmit = e => {
      e.preventDefault();
      if (gui.hidden) return;
      dangBan(gui, async () => {
        const chon = daChon();
        const duLieu = khoiPhuc ? { xacNhan: true, daDoiChieu: quaGio } :
          { lyDo: lyDo.value.trim(), xacNhan: true, cacSuat: chon.map(s => s.showtimeId) };
        const ds = await api(duongDan + (khoiPhuc ? "/restore" : ""), { method: "POST", body: duLieu });
        gui.hidden = true;
        ketQua.replaceChildren(phanTu("p", khoiPhuc ? "Đã mở lại phòng." : "Phòng đã tạm ngừng."));
        for (const dong of ds || []) {
          const suat = chon.find(s => s.showtimeId === dong.maSuat);
          ketQua.append(phanTu("p", ten(suat) + (dong.thanhCong ? " · " : " · Chưa hủy · ") + dong.thongBao));
        }
        if (ds?.some(d => !d.thanhCong)) ketQua.append(phanTu("p", "Mở lại Xử lý sự cố để thử lại các suất còn lại."));
        for (const o of mau.querySelectorAll("input,textarea")) o.disabled = true;
        try {
          await taiPhong();
        } catch {
          ketQua.append(phanTu("p", "Hãy tải lại để cập nhật danh sách phòng."));
        }
      }, ketQua);
    };
    hop.append(mau);
    document.body.append(hop);
    hop.onclose = () => hop.remove();
    hop.showModal();
  }

  async function taiPhong() {
    const lanTai = ++lanTaiPhong;
    const danhSachPhong = await api(`/management?page=${trangPhong}&size=20`);
    if (lanTai !== lanTaiPhong) return;
    layPhanTu("danh-sach-phong").replaceChildren();
    for (const [viTri, phong] of danhSachPhong.entries()) {
      const hang = phanTu("tr");
      for (const [nhan, giaTri] of [
        ["STT", trangPhong * 20 + viTri + 1],
        ["Phòng", phong.name],
        ["Loại", phong.type],
        ["Số ghế", phong.seatCount],
        ["Trạng thái", phong.status === "HOAT_DONG" ? "Hoạt động" : "Ngừng hoạt động"],
      ]) {
        const o = phanTu("td", giaTri);
        o.dataset.label = nhan;
        hang.append(o);
      }

      const oHanhDong = phanTu("td");

      oHanhDong.append(
        hanhDong("Sơ đồ ghế", () => ghe.moGhe(phong)),

        hanhDong("Bảng giá", () => {
          ghe.generation++;
          ghe.phongDaChon = null;
          layPhanTu("khung-ghe").hidden = true;
          return CineSnackCauHinhRap.chonPhong(phong);
        }),

        hanhDong(
          phong.status === "HOAT_DONG"
            ? "Tạm ngừng khẩn cấp"
            : "Khôi phục phòng",
          () => phong.status === "HOAT_DONG"
            ? moSuCo(phong)
            : khoiPhucHoatDong(phong),
          phong.status === "HOAT_DONG"
            ? "nut-tai-khoan thao-tac-nguy-hiem"
            : "nut-tai-khoan"
        ),
        hanhDong("Sửa phòng", () => suaPhong(phong)),

        hanhDong(
          "Xóa phòng",
          async () => {
            if (!confirm(`Xóa phòng “${phong.name}”? Phòng có lịch sử sẽ được lưu trữ để có thể khôi phục.`)) return;

            await api(`/${phong.id}`, { method: "DELETE" });

            if (ghe.phongDaChon?.id === phong.id) {
              ghe.phongDaChon = null;
              layPhanTu("khung-ghe").hidden = true;
            }

            CineSnackCauHinhRap.boPhong();
            await taiPhong();

            layPhanTu("trang-thai-rap").textContent = "Đã xóa phòng khỏi danh sách. Phòng có lịch sử được lưu trữ.";
          },
          "nut-tai-khoan thao-tac-nguy-hiem",
        ),
      );

      hang.append(oHanhDong);

      layPhanTu("danh-sach-phong").append(hang);
    }
    layPhanTu("phong-truoc").disabled = trangPhong === 0;
    layPhanTu("phong-sau").disabled = danhSachPhong.length < 20;
    layPhanTu("trang-phong").textContent = "Trang " + (trangPhong + 1);
    layPhanTu("phong-trong").hidden = danhSachPhong.length > 0;
  }
  async function taiPhongLuuTru() {
    const danhSachPhong = await api("/archived?size=100");
    const danhSach = layPhanTu("phong-luu-tru");
    danhSach.replaceChildren();
    if (!danhSachPhong.length) danhSach.append(phanTu("p", "Chưa có phòng lưu trữ."));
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
          layPhanTu("trang-thai-rap").textContent =
            "Đã khôi phục phòng về trạng thái ngừng hoạt động.";
        }),
      );
      danhSach.append(hang);
    }
  }
  layPhanTu("room-add").addEventListener("click", () => suaPhong(null));
  layPhanTu("archived-refresh").addEventListener("click", () => taiPhongLuuTru().catch(loi));
  for (const [ma, doLech] of [
    ["phong-truoc", -1],
    ["phong-sau", 1],
  ])
    layPhanTu(ma).addEventListener("click", () => {
      if (layPhanTu(ma).disabled) return;
      trangPhong = Math.max(0, trangPhong + doLech);
      layPhanTu("phong-truoc").disabled = true;
      layPhanTu("phong-sau").disabled = true;
      taiPhong().catch(loi);
    });
  layPhanTu("mau-phong").addEventListener("submit", (suKien) => {
    suKien.preventDefault();
    const bieuMau = suKien.currentTarget;
    dangBan(
      bieuMau.querySelector('[type="submit"]'),
      async () => {
        const noiDung = Object.fromEntries(
          ["name", "type", "status"].map((khoa) => [khoa, truong(bieuMau, khoa).value.trim()]),
        );
        const ketQua = await api(phongDangSua ? "/" + phongDangSua.id : "", {
          method: phongDangSua ? "PUT" : "POST",
          body: noiDung,
        });
        layPhanTu("hop-phong").close();
        trangPhong = 0;
        await taiPhong();
        if (ghe.phongDaChon?.id === ketQua.id)
          await ghe.moGhe({ ...ghe.phongDaChon, ...noiDung });
        layPhanTu("trang-thai-rap").textContent = "Đã lưu phòng chiếu.";
      },
      layPhanTu("loi-phong"),
    );
  });
  return { taiPhong };
};
