-- Chạy trên database CineSnack đã có các bảng DON_HANG và NGUOI_DUNG.
SET XACT_ABORT ON;
BEGIN TRANSACTION;

IF OBJECT_ID(N'dbo.SEPAY_DOI_SOAT', N'U') IS NULL
CREATE TABLE dbo.SEPAY_DOI_SOAT (
    sepay_id BIGINT PRIMARY KEY CHECK (sepay_id > 0),
    ma_don_hang VARCHAR(30) NOT NULL,
    so_tien_nhan DECIMAL(19, 0) NOT NULL CHECK (so_tien_nhan > 0),
    tong_tien_don DECIMAL(12, 2) NULL,
    ly_do VARCHAR(30) NOT NULL CHECK (ly_do IN (
        'KHONG_TIM_THAY_DON', 'DON_DA_THANH_TOAN', 'HET_HAN',
        'DON_KHONG_CHO_THANH_TOAN', 'SAI_SO_TIEN', 'CHI_TIET_KHONG_KHOP'
    )),
    nhan_luc DATETIME2(0) NOT NULL
);

IF OBJECT_ID(N'dbo.LICH_SU_GUI_HOA_DON', N'U') IS NULL
CREATE TABLE dbo.LICH_SU_GUI_HOA_DON (
    lan_gui_id BIGINT IDENTITY PRIMARY KEY,
    don_hang_id BIGINT NOT NULL REFERENCES dbo.DON_HANG(don_hang_id),
    nhan_vien_id BIGINT NULL REFERENCES dbo.NGUOI_DUNG(nguoi_dung_id),
    trang_thai VARCHAR(10) NOT NULL CHECK (trang_thai IN (
        'PENDING', 'SENDING', 'SENT', 'FAILED', 'UNKNOWN'
    )),
    tao_luc DATETIME2(0) NOT NULL,
    cap_nhat_luc DATETIME2(0) NOT NULL
);

IF NOT EXISTS (
    SELECT 1 FROM sys.indexes WHERE object_id = OBJECT_ID('dbo.LICH_SU_GUI_HOA_DON')
        AND name = 'IX_LICH_SU_GUI_HOA_DON'
)
    CREATE INDEX IX_LICH_SU_GUI_HOA_DON ON dbo.LICH_SU_GUI_HOA_DON(don_hang_id, lan_gui_id DESC);

COMMIT;
