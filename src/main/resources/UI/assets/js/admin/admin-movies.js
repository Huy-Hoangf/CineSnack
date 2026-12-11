"use strict";
window.CineSnackAdmin = window.CineSnackAdmin || {};
window.CineSnackAdmin.movies = (nguCanh) => {
  const {
    layPhanTu, taoPhanTu, nhan, error: loi, notice: thongBao, button: nut, cell: o, badge: nhanTrangThai, field: truong, confirmDelete: xacNhanXoa,
    isAdmin: laQuanTri,
  } = nguCanh;
  let danhSachPhim = [], trangPhim = 0;
  async function taiPhim() {
    danhSachPhim = await CineSnackApi.goi(
      `/api/admin/movies?page=${trangPhim}&size=100`,
    );
    layPhanTu("quan-tri-phim").replaceChildren();
    for (const [viTri, phim] of danhSachPhim.entries()) {
      const hang = taoPhanTu("tr");
      o(hang, trangPhim * 100 + viTri + 1);
      const dauTien = o(hang);
      dauTien.append(
        taoPhanTu("strong", phim.name),
        taoPhanTu("small", `${phim.genre} · ${phim.format || "Chưa có định dạng"}`),
      );
      o(hang, phim.duration + " phút");
      o(hang, phim.ageRating);
      o(hang).append(
        nhanTrangThai(
          nhan[phim.status] || phim.status,
          phim.status === "DANG_CHIEU" ? "paid" : "neutral",
        ),
      );
      const hanhDong = taoPhanTu("div", undefined, "workspace-row-actions");
      hanhDong.append(
        nut("Sửa", () => suaPhim(phim), { editMovie: phim.id }),
        nut(
          "Xóa / ngừng chiếu",
          () =>
            xacNhanXoa(
              `Xử lý phim “${phim.name}”? Phim đã có lịch chiếu sẽ chuyển sang ngừng chiếu; phim chưa có lịch chiếu sẽ bị xóa.`,
              async () => {
                await CineSnackApi.goi(`/api/admin/movies/${phim.id}`, {
                  method: "DELETE",
                });
                await taiPhim();
                thongBao("Đã cập nhật danh mục phim.");
              },
            ),
          { deleteMovie: phim.id },
        ),
      );
      o(hang).append(hanhDong);
      layPhanTu("quan-tri-phim").append(hang);
    }
    layPhanTu("dem-phim").textContent =
      `Trang ${trangPhim + 1} · ${danhSachPhim.length} phim`;
    layPhanTu("phim-truoc").disabled = trangPhim === 0;
    layPhanTu("phim-sau").disabled = danhSachPhim.length < 100;
  }
  let urlXemTruocPoster = null;
  function xoaPreviewTam() {
    if (urlXemTruocPoster) URL.revokeObjectURL(urlXemTruocPoster);
    urlXemTruocPoster = null;
  }
  function hienPoster(nguon) {
    const xemTruoc = layPhanTu("poster-preview");
    xemTruoc.replaceChildren();
    xemTruoc.hidden = !nguon;
    if (nguon) {
      const hinhAnh = document.createElement("img");
      hinhAnh.alt = "Ảnh poster xem trước";
      hinhAnh.src = nguon;
      xemTruoc.append(hinhAnh);
    }
  }
  function kiemTraFilePoster(tep) {
    if (!["image/jpeg", "image/png"].includes(tep.type))
      throw new Error("Chỉ hỗ trợ ảnh JPG hoặc PNG.");
    if (!tep.size || tep.size > 5 * 1024 * 1024)
      throw new Error("Ảnh poster phải có dung lượng từ 1 byte đến 5 MB.");
  }
  truong(layPhanTu("phim-form"), "posterFile").addEventListener(
    "change",
    (suKien) => {
      const oNhap = suKien.currentTarget,
        tep = oNhap.files[0];
      xoaPreviewTam();
      layPhanTu("phim-form-error").textContent = "";
      if (!tep) return hienPoster(oNhap.form.dataset.posterUrl || null);
      try {
        kiemTraFilePoster(tep);
        urlXemTruocPoster = URL.createObjectURL(tep);
        hienPoster(urlXemTruocPoster);
      } catch (suCo) {
        oNhap.value = "";
        hienPoster(oNhap.form.dataset.posterUrl || null);
        layPhanTu("phim-form-error").textContent = suCo.message;
      }
    },
  );
  layPhanTu("phim-hop").addEventListener("close", () => {
    xoaPreviewTam();
    hienPoster(null);
  });
  function suaPhim(phim) {
    const bieuMau = layPhanTu("phim-form");
    xoaPreviewTam();
    bieuMau.reset();
    layPhanTu("phim-form-error").textContent = "";
    truong(bieuMau, "id").value = phim?.id || "";
    truong(bieuMau, "format").required = !phim || Boolean(phim.format);
    bieuMau.dataset.posterUrl = phim?.posterUrl || "";
    hienPoster(bieuMau.dataset.posterUrl || null);
    if (phim)
      for (const ten of [
        "name",
        "genre",
        "description",
        "actors",
        "director",
        "trailerUrl",
        "duration",
        "ageRating",
        "status",
        "format",
      ])
        truong(bieuMau, ten).value = phim[ten] ?? "";
    layPhanTu("phim-form-title").textContent = phim ? "Sửa phim" : "Thêm phim";
    layPhanTu("phim-hop").showModal();
  }
  layPhanTu("phim-form").addEventListener("submit", async (suKien) => {
    suKien.preventDefault();
    if (!laQuanTri()) return;
    const bieuMau = suKien.currentTarget,
      nutGui = bieuMau.querySelector("button[type=submit]");
    if (nutGui.disabled || !bieuMau.reportValidity()) return;
    const nhanBanDau = nutGui.textContent;
    nutGui.disabled = true;
    nutGui.textContent = "Đang lưu phim…";
    nutGui.setAttribute("aria-busy", "true");
    layPhanTu("phim-form-error").textContent = "";
    try {
      const ma = truong(bieuMau, "id").value;
      const noiDung = Object.fromEntries(
        [
          "name",
          "genre",
          "description",
          "actors",
          "director",
          "trailerUrl",
          "ageRating",
          "status",
        ].map((ten) => [ten, truong(bieuMau, ten).value.trim()]),
      );
      noiDung.duration = Number(truong(bieuMau, "duration").value);
      noiDung.posterUrl = bieuMau.dataset.posterUrl || null;
      noiDung.format = truong(bieuMau, "format").value || null;
      const tep = truong(bieuMau, "posterFile").files[0];
      if (tep) kiemTraFilePoster(tep);
      const duLieu = new FormData();
      duLieu.append(
        "movie",
        new Blob([JSON.stringify(noiDung)], { type: "application/json" }),
      );
      if (tep) duLieu.append("poster", tep);
      await CineSnackApi.goi("/api/admin/movies" + (ma ? "/" + ma : ""), {
        method: ma ? "PUT" : "POST",
        body: duLieu,
      });
      layPhanTu("phim-hop").close();
      await taiPhim();
      thongBao("Đã lưu phim.");
    } catch (suCo) {
      layPhanTu("phim-form-error").textContent = suCo.message;
    } finally {
      nutGui.disabled = false;
      nutGui.textContent = nhanBanDau;
      nutGui.removeAttribute("aria-busy");
    }
  });
  layPhanTu("them-phim").addEventListener("click", () => {
    if (laQuanTri()) suaPhim(null);
  });
  for (const [ma, doLech] of [
    ["phim-truoc", -1],
    ["phim-sau", 1],
  ])
    layPhanTu(ma).addEventListener("click", () => {
      trangPhim = Math.max(0, trangPhim + doLech);
      taiPhim().catch(loi);
    });
  return { loadMovies: taiPhim, editMovie: suaPhim };
};
