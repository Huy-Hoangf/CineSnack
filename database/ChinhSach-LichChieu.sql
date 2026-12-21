BEGIN;
SET LOCAL search_path = cinesnack, pg_catalog;

INSERT INTO chinh_sach_rap (chinh_sach_id, gioi_han_soat_muon_phut)
VALUES (1, NULL) ON CONFLICT (chinh_sach_id) DO NOTHING;

INSERT INTO hang_thanh_vien (ma_hang, ten_hang, chi_tieu_toi_thieu, phan_tram_giam, giam_toi_da)
VALUES ('CLASSIC', 'Cơ bản', 0, 0, 0),
       ('SILVER', 'Bạc', 1000000, 3, 50000),
       ('GOLD', 'Vàng', 3000000, 5, 50000),
       ('DIAMOND', 'Kim cương', 7000000, 10, 50000)
ON CONFLICT (ma_hang) DO NOTHING;

-- Reserve the room for an additional 15 minutes after each active screening.
ALTER TABLE suat_chieu ADD CONSTRAINT suat_chieu_khong_trung_gio
EXCLUDE USING gist (
    int8range(phong_id, phong_id, '[]') WITH &&,
    tsrange(bat_dau, ket_thuc + interval '15 minutes', '[)') WITH &&
) WHERE (trang_thai <> 'HUY');

COMMIT;
