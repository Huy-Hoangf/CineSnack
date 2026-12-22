IF COL_LENGTH('dbo.BANG_GIA_PHONG', 'gia_couple_ngay_thuong') IS NULL
    ALTER TABLE dbo.BANG_GIA_PHONG ADD gia_couple_ngay_thuong DECIMAL(12,2) NULL CHECK (gia_couple_ngay_thuong BETWEEN 2 AND 9999999999 AND gia_couple_ngay_thuong = FLOOR(gia_couple_ngay_thuong));
IF COL_LENGTH('dbo.BANG_GIA_PHONG', 'gia_couple_cuoi_tuan') IS NULL
    ALTER TABLE dbo.BANG_GIA_PHONG ADD gia_couple_cuoi_tuan DECIMAL(12,2) NULL CHECK (gia_couple_cuoi_tuan BETWEEN 2 AND 9999999999 AND gia_couple_cuoi_tuan = FLOOR(gia_couple_cuoi_tuan));
