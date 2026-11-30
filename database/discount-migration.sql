USE [CineSnack];
SET XACT_ABORT ON;
SET QUOTED_IDENTIFIER ON;
SET ARITHABORT ON;
BEGIN TRANSACTION;
IF OBJECT_ID(N'dbo.MA_GIAM_GIA', N'U') IS NULL
CREATE TABLE dbo.MA_GIAM_GIA (
    ma VARCHAR(32) PRIMARY KEY,
    loai VARCHAR(12) NOT NULL CHECK (loai IN ('SO_TIEN','PHAN_TRAM')),
    gia_tri DECIMAL(12,2) NOT NULL CHECK (gia_tri > 0),
    don_toi_thieu DECIMAL(12,2) NOT NULL CHECK (don_toi_thieu >= 0),
    giam_toi_da DECIMAL(12,2) NULL,
    bat_dau DATETIME2 NOT NULL,
    ket_thuc DATETIME2 NOT NULL,
    gioi_han_luot INT NOT NULL CHECK (gioi_han_luot > 0),
    dang_hoat_dong BIT NOT NULL DEFAULT 1,
    CHECK (ket_thuc > bat_dau),
    CHECK (loai <> 'PHAN_TRAM' OR gia_tri <= 100),
    CHECK (giam_toi_da IS NULL OR (loai='PHAN_TRAM' AND giam_toi_da > 0))
);
IF COL_LENGTH('dbo.DON_HANG','ma_giam_gia') IS NULL
    ALTER TABLE dbo.DON_HANG ADD ma_giam_gia VARCHAR(32) NULL REFERENCES dbo.MA_GIAM_GIA(ma);
IF COL_LENGTH('dbo.DON_HANG','tien_giam') IS NULL
    ALTER TABLE dbo.DON_HANG ADD tien_giam DECIMAL(12,2) NOT NULL DEFAULT 0 CHECK (tien_giam >= 0);
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID('dbo.DON_HANG') AND name='IX_DON_HANG_MA_GIAM')
    EXEC(N'CREATE INDEX IX_DON_HANG_MA_GIAM ON dbo.DON_HANG(ma_giam_gia,trang_thai,het_han_luc) WHERE ma_giam_gia IS NOT NULL');
COMMIT;
