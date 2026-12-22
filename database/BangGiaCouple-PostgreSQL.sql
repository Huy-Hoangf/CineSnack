ALTER TABLE cinesnack.bang_gia_phong
  ADD COLUMN IF NOT EXISTS gia_couple_ngay_thuong NUMERIC(12,2)
    CHECK (gia_couple_ngay_thuong BETWEEN 2 AND 9999999999 AND gia_couple_ngay_thuong = floor(gia_couple_ngay_thuong)),
  ADD COLUMN IF NOT EXISTS gia_couple_cuoi_tuan NUMERIC(12,2)
    CHECK (gia_couple_cuoi_tuan BETWEEN 2 AND 9999999999 AND gia_couple_cuoi_tuan = floor(gia_couple_cuoi_tuan));
