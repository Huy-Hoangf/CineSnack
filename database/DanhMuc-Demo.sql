-- Optional demo for a new, empty CineSnack catalog. No account or payment data.
BEGIN;
SET LOCAL search_path = cinesnack, pg_catalog;
SET LOCAL TIME ZONE 'Asia/Ho_Chi_Minh';
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM phim) OR EXISTS (SELECT 1 FROM phong_chieu)
       OR EXISTS (SELECT 1 FROM san_pham) OR EXISTS (SELECT 1 FROM combo) THEN
        RAISE EXCEPTION 'Chỉ nạp demo khi danh mục trống';
    END IF;
END $$;

INSERT INTO phim (ten_phim, the_loai, thoi_luong_phut, phan_loai_do_tuoi, poster_url, trang_thai, dinh_dang)
VALUES
('Dune: Hành tinh cát – Phần hai','Khoa học viễn tưởng, Phiêu lưu',166,'T16','/assets/images/movies/dune.jpg','DANG_CHIEU','2D'),
('Những mảnh ghép cảm xúc 2','Hoạt hình, Gia đình',96,'P','/assets/images/movies/inside-out.jpg','DANG_CHIEU','2D'),
('Kung Fu Panda 4','Hoạt hình, Hành động',94,'P','/assets/images/movies/kung-fu-panda.jpg','DANG_CHIEU','2D'),
('Godzilla x Kong: Đế chế mới','Hành động, Phiêu lưu',115,'T13','/assets/images/movies/godzilla.jpg','DANG_CHIEU','2D'),
('Người Nhện: Du hành vũ trụ nhện','Hoạt hình, Phiêu lưu',140,'T13','/assets/images/movies/spider-man.jpg','SAP_CHIEU','2D'),
('Interstellar: Hố đen tử thần','Khoa học viễn tưởng',169,'T13','/assets/images/movies/interstellar.jpg','SAP_CHIEU','2D');

INSERT INTO phong_chieu (ten_phong,loai_phong,trang_thai)
SELECT 'Phòng 0' || n, '2D', 'HOAT_DONG' FROM generate_series(1,8) n;
INSERT INTO ghe (phong_id,ma_ghe,loai_ghe,trang_thai)
SELECT phong_id, chr(h) || n, CASE WHEN h>=68 THEN 'VIP' ELSE 'THUONG' END, 'HOAT_DONG'
FROM phong_chieu CROSS JOIN generate_series(65,70) h CROSS JOIN generate_series(1,10) n;

WITH movies AS (
    SELECT phim_id,thoi_luong_phut,row_number() OVER (ORDER BY phim_id) AS i FROM phim WHERE trang_thai='DANG_CHIEU'
), slots AS (
    SELECT p.phim_id,r.phong_id,p.thoi_luong_phut,current_date + d + make_time(g,0,0) AS bat_dau
    FROM movies p CROSS JOIN generate_series(0,30) d CROSS JOIN (VALUES (10),(15),(20)) times(g)
    CROSS JOIN phong_chieu r
    WHERE r.ten_phong='Phòng 0' || (p.i + 4 * (d%2))
)
INSERT INTO suat_chieu (phim_id,phong_id,bat_dau,ket_thuc,gia_co_ban,trang_thai,suc_chua_luc_tao)
SELECT phim_id,phong_id,bat_dau,bat_dau+thoi_luong_phut*interval '1 minute',75000,'SAP_CHIEU',60
FROM slots WHERE bat_dau>localtimestamp;

-- Sample items, prices and combo composition for the demo.
INSERT INTO san_pham(ten_san_pham,loai_san_pham,gia_ban,trang_thai)
VALUES ('Bắp rang bơ','BAP',45000,'HOAT_DONG'), ('Nước ngọt','NUOC',20000,'HOAT_DONG');
INSERT INTO combo(ten_combo,gia_ban,trang_thai)
VALUES ('Combo Một Mình Vui',59000,'HOAT_DONG'), ('Combo Hẹn Hò',99000,'HOAT_DONG');
INSERT INTO combo_san_pham(combo_id,san_pham_id,so_luong)
SELECT combo_id,san_pham_id,CASE WHEN ten_combo='Combo Hẹn Hò' THEN 2 ELSE 1 END
FROM combo CROSS JOIN san_pham;
COMMIT;
