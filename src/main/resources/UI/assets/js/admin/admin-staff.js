"use strict";
window.CineSnackAdmin = window.CineSnackAdmin || {};
window.CineSnackAdmin.staff = (context) => {
  const { layPhanTu, taoPhanTu, error, notice, button, badge, field } = context;
  async function loadStaff() {
    const data = await CineSnackApi.goi("/api/admin/staff");
    const list = layPhanTu("nhanvien-list");
    list.replaceChildren();
    if (!data.length) list.append(taoPhanTu("p", "Chưa có nhân viên."));
    for (const staff of data) {
      const row = taoPhanTu("article", undefined, "ops-person");
      const identity = taoPhanTu("div");
      identity.append(
        taoPhanTu("strong", staff.name),
        taoPhanTu("small", staff.email),
      );
      const active = staff.status === "HOAT_DONG";
      row.append(
        identity,
        taoPhanTu("span", staff.role === "QUAN_TRI" ? "Quản trị" : "Nhân viên"),
        taoPhanTu(
          "span",
          active ? "Đang hoạt động" : "Đã khóa",
          "workspace-badge " + (active ? "paid" : "closed"),
        ),
      );
      if (staff.role === "NHAN_VIEN")
        row.append(
          button(
            active ? "Khóa tài khoản" : "Mở khóa",
            async () => {
              if (active && !confirm("Khóa tài khoản của " + staff.name + "?"))
                return;
              await CineSnackApi.goi(`/api/admin/staff/${staff.id}/status`, {
                method: "PUT",
                body: {
                  status:
                    staff.status === "HOAT_DONG"
                      ? "NGUNG_HOAT_DONG"
                      : "HOAT_DONG",
                },
              });
              await loadStaff();
            },
            { destructive: active },
          ),
        );
      list.append(row);
    }
  }
  layPhanTu("nhanvien-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    const form = event.currentTarget;
    const submit = form.querySelector('[type="submit"]');
    submit.disabled = true;
    try {
      await CineSnackApi.goi("/api/admin/staff", {
        method: "POST",
        body: {
          name: field(form, "name").value.trim(),
          email: field(form, "email").value.trim(),
          password: field(form, "password").value,
          role: field(form, "role").value,
        },
      });
      form.reset();
      await loadStaff();
      notice("Đã tạo tài khoản vận hành.");
    } catch (err) {
      error(err);
    } finally {
      submit.disabled = false;
    }
  });
  return { loadStaff };
};
