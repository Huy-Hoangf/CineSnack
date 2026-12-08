"use strict";
window.CineSnackAdmin = window.CineSnackAdmin || {};
window.CineSnackAdmin.movies = (context) => {
  const {
    layPhanTu, taoPhanTu, nhan, error, notice, button, cell, badge, field, confirmDelete,
    isAdmin,
  } = context;
  let movies = [], moviePage = 0;
  async function loadMovies() {
    movies = await CineSnackApi.goi(
      `/api/admin/movies?page=${moviePage}&size=100`,
    );
    layPhanTu("quan-tri-phim").replaceChildren();
    for (const p of movies) {
      const row = taoPhanTu("tr"),
        first = cell(row);
      first.append(
        taoPhanTu("strong", p.name),
        taoPhanTu("small", `${p.genre} · ${p.format || "Chưa có định dạng"}`),
      );
      cell(row, p.duration + " phút");
      cell(row, p.ageRating);
      cell(row).append(
        badge(
          nhan[p.status] || p.status,
          p.status === "DANG_CHIEU" ? "paid" : "neutral",
        ),
      );
      const actions = taoPhanTu("div", undefined, "workspace-row-actions");
      actions.append(
        button("Sửa", () => editMovie(p), { editMovie: p.id }),
        button(
          "Xóa / ngừng chiếu",
          () =>
            confirmDelete(
              `Xử lý phim “${p.name}”? Phim đã có lịch chiếu sẽ chuyển sang ngừng chiếu; phim chưa có lịch chiếu sẽ bị xóa.`,
              async () => {
                await CineSnackApi.goi(`/api/admin/movies/${p.id}`, {
                  method: "DELETE",
                });
                await loadMovies();
                notice("Đã cập nhật danh mục phim.");
              },
            ),
          { deleteMovie: p.id },
        ),
      );
      cell(row).append(actions);
      layPhanTu("quan-tri-phim").append(row);
    }
    layPhanTu("dem-phim").textContent =
      `Trang ${moviePage + 1} · ${movies.length} phim`;
    layPhanTu("phim-truoc").disabled = moviePage === 0;
    layPhanTu("phim-sau").disabled = movies.length < 100;
  }
  let posterPreviewUrl = null;
  function xoaPreviewTam() {
    if (posterPreviewUrl) URL.revokeObjectURL(posterPreviewUrl);
    posterPreviewUrl = null;
  }
  function hienPoster(src) {
    const preview = layPhanTu("poster-preview");
    preview.replaceChildren();
    preview.hidden = !src;
    if (src) {
      const image = document.createElement("img");
      image.alt = "Ảnh poster xem trước";
      image.src = src;
      preview.append(image);
    }
  }
  function kiemTraFilePoster(file) {
    if (!["image/jpeg", "image/png"].includes(file.type))
      throw new Error("Chỉ hỗ trợ ảnh JPG hoặc PNG.");
    if (!file.size || file.size > 5 * 1024 * 1024)
      throw new Error("Ảnh poster phải có dung lượng từ 1 byte đến 5 MB.");
  }
  field(layPhanTu("phim-form"), "posterFile").addEventListener(
    "change",
    (event) => {
      const input = event.currentTarget,
        file = input.files[0];
      xoaPreviewTam();
      layPhanTu("phim-form-error").textContent = "";
      if (!file) return hienPoster(input.form.dataset.posterUrl || null);
      try {
        kiemTraFilePoster(file);
        posterPreviewUrl = URL.createObjectURL(file);
        hienPoster(posterPreviewUrl);
      } catch (err) {
        input.value = "";
        hienPoster(input.form.dataset.posterUrl || null);
        layPhanTu("phim-form-error").textContent = err.message;
      }
    },
  );
  layPhanTu("phim-hop").addEventListener("close", () => {
    xoaPreviewTam();
    hienPoster(null);
  });
  function editMovie(movie) {
    const form = layPhanTu("phim-form");
    xoaPreviewTam();
    form.reset();
    layPhanTu("phim-form-error").textContent = "";
    field(form, "id").value = movie?.id || "";
    field(form, "format").required = !movie || Boolean(movie.format);
    form.dataset.posterUrl = movie?.posterUrl || "";
    hienPoster(form.dataset.posterUrl || null);
    if (movie)
      for (const name of [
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
        field(form, name).value = movie[name] ?? "";
    layPhanTu("phim-form-title").textContent = movie ? "Sửa phim" : "Thêm phim";
    layPhanTu("phim-hop").showModal();
  }
  layPhanTu("phim-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    if (!isAdmin()) return;
    const form = event.currentTarget,
      submit = form.querySelector("button[type=submit]");
    if (submit.disabled || !form.reportValidity()) return;
    const nhanBanDau = submit.textContent;
    submit.disabled = true;
    submit.textContent = "Đang lưu phim…";
    submit.setAttribute("aria-busy", "true");
    layPhanTu("phim-form-error").textContent = "";
    try {
      const id = field(form, "id").value;
      const body = Object.fromEntries(
        [
          "name",
          "genre",
          "description",
          "actors",
          "director",
          "trailerUrl",
          "ageRating",
          "status",
        ].map((name) => [name, field(form, name).value.trim()]),
      );
      body.duration = Number(field(form, "duration").value);
      body.posterUrl = form.dataset.posterUrl || null;
      body.format = field(form, "format").value || null;
      const file = field(form, "posterFile").files[0];
      if (file) kiemTraFilePoster(file);
      const duLieu = new FormData();
      duLieu.append(
        "movie",
        new Blob([JSON.stringify(body)], { type: "application/json" }),
      );
      if (file) duLieu.append("poster", file);
      await CineSnackApi.goi("/api/admin/movies" + (id ? "/" + id : ""), {
        method: id ? "PUT" : "POST",
        body: duLieu,
      });
      layPhanTu("phim-hop").close();
      await loadMovies();
      notice("Đã lưu phim.");
    } catch (err) {
      layPhanTu("phim-form-error").textContent = err.message;
    } finally {
      submit.disabled = false;
      submit.textContent = nhanBanDau;
      submit.removeAttribute("aria-busy");
    }
  });
  layPhanTu("them-phim").addEventListener("click", () => {
    if (isAdmin()) editMovie(null);
  });
  for (const [id, delta] of [
    ["phim-truoc", -1],
    ["phim-sau", 1],
  ])
    layPhanTu(id).addEventListener("click", () => {
      moviePage = Math.max(0, moviePage + delta);
      loadMovies().catch(error);
    });
  return { loadMovies, editMovie };
};
