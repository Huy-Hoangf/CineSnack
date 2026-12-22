-- CineSnack | Chạy toàn bộ file này trong SSMS hoặc bằng sqlcmd.
-- Máy mới: tự tạo database, cấu trúc và dữ liệu demo cơ bản.
-- Database có sẵn: sao lưu trước khi chạy. Mặc định chỉ cập nhật cấu trúc.
USE [master];

IF DB_ID(N'CineSnack') IS NULL EXEC sys.sp_executesql N'CREATE DATABASE [CineSnack]';

GO
USE [CineSnack];

SET
XACT_ABORT ON;

SET
ANSI_NULLS ON;

SET
ANSI_PADDING ON;

SET
ANSI_WARNINGS ON;

SET
ARITHABORT ON;

SET
CONCAT_NULL_YIELDS_NULL ON;

SET
QUOTED_IDENTIFIER ON;

SET
NUMERIC_ROUNDABORT OFF;

IF OBJECT_ID(N'VE', N'U') IS NOT NULL
AND (
    COL_LENGTH('VE', 'hoa_don_ve_id') IS NULL
    OR COL_LENGTH('VE', 'phong_id') IS NULL
    OR OBJECT_ID(N'HOA_DON_VE', N'U') IS NULL
    OR OBJECT_ID(N'HOA_DON_BONG_NUOC', N'U') IS NULL
) THROW 50010,
N'Schema hiện có chưa tương thích hóa đơn tách; chưa thay đổi dữ liệu.',
1;

-- Không tự chuyển đổi hoặc xóa hóa đơn legacy để đoán lại lịch sử đơn hàng.
IF OBJECT_ID(N'dbo.VE', N'U') IS NOT NULL
AND (
    COL_LENGTH('dbo.VE', 'don_hang_id') IS NULL
    OR COL_LENGTH('dbo.CHI_TIET_HOA_DON_BONG_NUOC', 'don_hang_id') IS NULL
    OR EXISTS (
        SELECT
            1
        FROM
            sys.columns
        WHERE
            (
                object_id = OBJECT_ID(N'dbo.VE')
                AND name = N'hoa_don_ve_id'
                OR object_id = OBJECT_ID(N'dbo.CHI_TIET_HOA_DON_BONG_NUOC')
                AND name = N'hoa_don_bong_nuoc_id'
            )
            AND is_nullable = 0
    )
) THROW 50021,
N'Schema legacy cần đối chiếu thủ công từ bản sao lưu; chưa thay đổi dữ liệu. Kiểm tra don_hang_id và tính nullable của liên kết hóa đơn.',
1;

-- Preflight trước transaction: xuất mã bản ghi cần đối chiếu, không sửa bằng suy đoán.
IF OBJECT_ID(N'dbo.VE', N'U') IS NOT NULL EXEC sys.sp_executesql N'
IF EXISTS (SELECT 1 FROM VE v LEFT JOIN HOA_DON_VE h ON h.hoa_don_ve_id=v.hoa_don_ve_id
    WHERE v.hoa_don_ve_id IS NOT NULL AND (h.hoa_don_ve_id IS NULL OR h.don_hang_id<>v.don_hang_id))
BEGIN
    SELECT v.ve_id,v.don_hang_id,v.hoa_don_ve_id,h.don_hang_id AS don_hang_hoa_don
    FROM VE v LEFT JOIN HOA_DON_VE h ON h.hoa_don_ve_id=v.hoa_don_ve_id
    WHERE v.hoa_don_ve_id IS NOT NULL AND (h.hoa_don_ve_id IS NULL OR h.don_hang_id<>v.don_hang_id);
    THROW 50022, N''Vé liên kết hóa đơn không cùng đơn; cần đối chiếu thủ công.'', 1;
END;
IF EXISTS (SELECT 1 FROM CHI_TIET_HOA_DON_BONG_NUOC c LEFT JOIN HOA_DON_BONG_NUOC h ON h.hoa_don_bong_nuoc_id=c.hoa_don_bong_nuoc_id
    WHERE c.hoa_don_bong_nuoc_id IS NOT NULL AND (h.hoa_don_bong_nuoc_id IS NULL OR h.don_hang_id<>c.don_hang_id))
BEGIN
    SELECT c.chi_tiet_id,c.don_hang_id,c.hoa_don_bong_nuoc_id,h.don_hang_id AS don_hang_hoa_don
    FROM CHI_TIET_HOA_DON_BONG_NUOC c LEFT JOIN HOA_DON_BONG_NUOC h ON h.hoa_don_bong_nuoc_id=c.hoa_don_bong_nuoc_id
    WHERE c.hoa_don_bong_nuoc_id IS NOT NULL AND (h.hoa_don_bong_nuoc_id IS NULL OR h.don_hang_id<>c.don_hang_id);
    THROW 50023, N''Bắp nước liên kết hóa đơn không cùng đơn; cần đối chiếu thủ công.'', 1;
END;';

-- NULL: nạp cơ bản khi tạo schema lần đầu. 1: nạp thêm dữ liệu mẫu còn thiếu. 0: bỏ qua.
DECLARE @TaoDuLieuDemo bit = NULL;

-- 1: thêm lịch demo từ hôm nay đến 30 ngày tới, giữ nguyên các suất hiện có.
DECLARE @TaoLichDemoMoRong bit = 0;

IF @TaoDuLieuDemo IS NULL
SET
    @TaoDuLieuDemo = CASE
        WHEN OBJECT_ID(N'dbo.DON_HANG', N'U') IS NULL THEN 1
        ELSE 0
    END;

BEGIN TRY BEGIN TRANSACTION;

RAISERROR (N'[1/7] Kiem tra cau truc hoa don cu', 10, 1)
WITH
    NOWAIT;

-- Schema legacy không tương thích đã bị chặn ở preflight phía trên.
-- Không xóa hóa đơn hoặc suy đoán lại quan hệ đơn hàng để chuyển đổi tự động.
RAISERROR (N'[2/7] Chuan hoa trang thai', 10, 1)
WITH
    NOWAIT;

-- 2. Chuẩn hóa trạng thái cũ trước khi tạo các CHECK mới.
IF OBJECT_ID(N'dbo.DON_HANG', N'U') IS NOT NULL
AND OBJECT_ID(N'dbo.VE', N'U') IS NOT NULL
AND OBJECT_ID(N'dbo.CHI_TIET_HOA_DON_BONG_NUOC', N'U') IS NOT NULL BEGIN EXEC sys.sp_executesql N'
IF NOT EXISTS (
    SELECT 1 FROM sys.check_constraints
    WHERE parent_object_id IN (OBJECT_ID(N''DON_HANG''), OBJECT_ID(N''VE''), OBJECT_ID(N''CHI_TIET_HOA_DON_BONG_NUOC''))
      AND CHARINDEX(''''''HET_HAN'''''', definition) > 0
)
AND NOT EXISTS (SELECT 1 FROM DON_HANG WHERE trang_thai = ''HET_HAN'')
AND NOT EXISTS (SELECT 1 FROM VE WHERE trang_thai = ''HET_HAN'')
AND NOT EXISTS (SELECT 1 FROM CHI_TIET_HOA_DON_BONG_NUOC WHERE trang_thai_phuc_vu = ''HET_HAN'')
    RETURN;

DECLARE @tableName sysname, @constraintName sysname, @sql nvarchar(max);
DECLARE status_constraints CURSOR LOCAL FAST_FORWARD FOR
    SELECT OBJECT_NAME(parent_object_id), name
    FROM sys.check_constraints
    WHERE parent_object_id IN (
        OBJECT_ID(''DON_HANG''), OBJECT_ID(''VE''),
        OBJECT_ID(''CHI_TIET_HOA_DON_BONG_NUOC'')
    ) AND CHARINDEX(''''''HET_HAN'''''', definition) > 0;
OPEN status_constraints;
FETCH NEXT FROM status_constraints INTO @tableName, @constraintName;
WHILE @@FETCH_STATUS = 0
BEGIN
    SET @sql = N''ALTER TABLE '' + QUOTENAME(@tableName)
        + N'' DROP CONSTRAINT '' + QUOTENAME(@constraintName);
    EXEC sp_executesql @sql;
    FETCH NEXT FROM status_constraints INTO @tableName, @constraintName;
END;
CLOSE status_constraints;
DEALLOCATE status_constraints;

UPDATE DON_HANG
SET trang_thai = ''HUY''
WHERE trang_thai = ''HET_HAN'';

UPDATE VE
SET trang_thai = ''HUY''
WHERE trang_thai = ''HET_HAN'';

UPDATE CHI_TIET_HOA_DON_BONG_NUOC
SET trang_thai_phuc_vu = ''HUY''
WHERE trang_thai_phuc_vu = ''HET_HAN'';

IF NOT EXISTS (SELECT 1 FROM sys.check_constraints
    WHERE parent_object_id = OBJECT_ID(''DON_HANG'') AND name = ''CK_DON_HANG_TRANG_THAI'')
    ALTER TABLE DON_HANG WITH CHECK ADD CONSTRAINT CK_DON_HANG_TRANG_THAI
        CHECK (trang_thai IN (''CHO_THANH_TOAN'', ''DA_THANH_TOAN'', ''HUY''));
IF NOT EXISTS (SELECT 1 FROM sys.check_constraints
    WHERE parent_object_id = OBJECT_ID(''VE'') AND name = ''CK_VE_KHONG_HET_HAN'')
    ALTER TABLE VE WITH CHECK ADD CONSTRAINT CK_VE_KHONG_HET_HAN
        CHECK (trang_thai IN (''CHO_THANH_TOAN'', ''DA_THANH_TOAN'', ''DA_SOAT'', ''HUY''));
IF NOT EXISTS (SELECT 1 FROM sys.check_constraints
    WHERE parent_object_id = OBJECT_ID(''CHI_TIET_HOA_DON_BONG_NUOC'')
      AND name = ''CK_BONG_NUOC_KHONG_HET_HAN'')
    ALTER TABLE CHI_TIET_HOA_DON_BONG_NUOC WITH CHECK
        ADD CONSTRAINT CK_BONG_NUOC_KHONG_HET_HAN
        CHECK (trang_thai_phuc_vu IN (''CHO_THANH_TOAN'', ''CHO_NHAN'', ''DA_NHAN'', ''HUY''));
';

END;

RAISERROR (N'[3/7] Tao bang rap, don hang, hoa don', 10, 1)
WITH
    NOWAIT;

-- 3. Tạo cấu trúc rạp, đơn và hóa đơn.
-- Các khối EXEC biên dịch sau khi các bảng hoặc cột mà chúng dùng đã tồn tại.
EXEC (
    N'USE [CineSnack];

IF OBJECT_ID(N''PHONG_CHIEU'', N''U'') IS NULL BEGIN
CREATE TABLE PHONG_CHIEU (
    phong_id BIGINT IDENTITY(1, 1) PRIMARY KEY,
    ten_phong NVARCHAR(50) NOT NULL UNIQUE,
    loai_phong NVARCHAR(30) NOT NULL,
    trang_thai VARCHAR(20) NOT NULL
);
END;

IF OBJECT_ID(N''PHIM'', N''U'') IS NULL BEGIN
CREATE TABLE PHIM (
    phim_id BIGINT IDENTITY(1, 1) PRIMARY KEY,
    ten_phim NVARCHAR(200) NOT NULL,
    the_loai NVARCHAR(100) NOT NULL,
    mo_ta NVARCHAR(2000) NULL,
    dien_vien NVARCHAR(500) NULL,
    dao_dien NVARCHAR(200) NULL,
    trailer_url NVARCHAR(500) NULL,
    dinh_dang VARCHAR(2) NULL,
    thoi_luong_phut INT NOT NULL,
    phan_loai_do_tuoi VARCHAR(10) NOT NULL,
    poster_url NVARCHAR(500) NULL,
    trang_thai VARCHAR(20) NOT NULL,
    CHECK (thoi_luong_phut > 0)
);
END;

IF COL_LENGTH(''PHIM'', ''mo_ta'') IS NULL
    ALTER TABLE PHIM ADD mo_ta NVARCHAR(2000) NULL;
IF COL_LENGTH(''PHIM'', ''dien_vien'') IS NULL
    ALTER TABLE PHIM ADD dien_vien NVARCHAR(500) NULL;
IF COL_LENGTH(''PHIM'', ''dao_dien'') IS NULL
    ALTER TABLE PHIM ADD dao_dien NVARCHAR(200) NULL;
IF COL_LENGTH(''PHIM'', ''trailer_url'') IS NULL
    ALTER TABLE PHIM ADD trailer_url NVARCHAR(500) NULL;

IF OBJECT_ID(N''NGUOI_DUNG'', N''U'') IS NULL BEGIN
CREATE TABLE NGUOI_DUNG (
    nguoi_dung_id BIGINT IDENTITY(1, 1) PRIMARY KEY,
    ho_ten NVARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    mat_khau_hash VARCHAR(255) NOT NULL,
    vai_tro VARCHAR(20) NOT NULL,
    trang_thai VARCHAR(20) NOT NULL
);
END;

IF OBJECT_ID(N''SAN_PHAM'', N''U'') IS NULL BEGIN
CREATE TABLE SAN_PHAM (
    san_pham_id BIGINT IDENTITY(1, 1) PRIMARY KEY,
    ten_san_pham NVARCHAR(100) NOT NULL,
    loai_san_pham VARCHAR(20) NOT NULL,
    gia_ban DECIMAL(12, 2) NOT NULL,
    trang_thai VARCHAR(20) NOT NULL,
    CHECK (gia_ban >= 0)
);
END;

IF OBJECT_ID(N''COMBO'', N''U'') IS NULL BEGIN
CREATE TABLE COMBO (
    combo_id BIGINT IDENTITY(1, 1) PRIMARY KEY,
    ten_combo NVARCHAR(100) NOT NULL,
    gia_ban DECIMAL(12, 2) NOT NULL,
    trang_thai VARCHAR(20) NOT NULL,
    CHECK (gia_ban >= 0)
);
END;

IF OBJECT_ID(N''GHE'', N''U'') IS NULL BEGIN
CREATE TABLE GHE (
    ghe_id BIGINT IDENTITY(1, 1) PRIMARY KEY,
    phong_id BIGINT NOT NULL,
    ma_ghe VARCHAR(10) NOT NULL,
    loai_ghe VARCHAR(20) NOT NULL,
    trang_thai VARCHAR(20) NOT NULL,
    FOREIGN KEY (phong_id) REFERENCES PHONG_CHIEU (phong_id),
    UNIQUE (phong_id, ma_ghe)
);
END;

IF OBJECT_ID(N''SUAT_CHIEU'', N''U'') IS NULL BEGIN
CREATE TABLE SUAT_CHIEU (
    suat_chieu_id BIGINT IDENTITY(1, 1) PRIMARY KEY,
    phim_id BIGINT NOT NULL,
    phong_id BIGINT NOT NULL,
    bat_dau DATETIME2(0) NOT NULL,
    ket_thuc DATETIME2(0) NOT NULL,
    gia_co_ban DECIMAL(12, 2) NOT NULL,
    gia_couple DECIMAL(12,2) NULL CHECK (gia_couple BETWEEN 2 AND 9999999999 AND gia_couple = FLOOR(gia_couple)),
    phu_thu_vip DECIMAL(12, 2) NOT NULL DEFAULT 0 CHECK (phu_thu_vip >= 0),
    che_do_gia VARCHAR(10) NOT NULL CONSTRAINT DF_SUAT_CHIEU_CHE_DO_GIA DEFAULT ''MANUAL'',
    trang_thai VARCHAR(20) NOT NULL,
    FOREIGN KEY (phim_id) REFERENCES PHIM (phim_id),
    FOREIGN KEY (phong_id) REFERENCES PHONG_CHIEU (phong_id),
    CHECK (ket_thuc > bat_dau),
    CHECK (gia_co_ban >= 0)
);
END;

-- Repeatable movie metadata, room pricing and late check-in policy upgrade.
    IF COL_LENGTH(''dbo.SUAT_CHIEU'', ''che_do_gia'') IS NULL
        ALTER TABLE dbo.SUAT_CHIEU ADD che_do_gia VARCHAR(10) NOT NULL
            CONSTRAINT DF_SUAT_CHIEU_CHE_DO_GIA DEFAULT ''MANUAL'' WITH VALUES;
    -- Compile only after ALTER has made the column available.
    IF NOT EXISTS (SELECT 1 FROM sys.check_constraints
        WHERE parent_object_id = OBJECT_ID(N''dbo.SUAT_CHIEU'') AND name = N''CK_SUAT_CHIEU_CHE_DO_GIA'')
        EXEC(N''ALTER TABLE dbo.SUAT_CHIEU ADD CONSTRAINT CK_SUAT_CHIEU_CHE_DO_GIA
            CHECK (che_do_gia IN (''''MANUAL'''', ''''POLICY''''));'');

    IF OBJECT_ID(N''dbo.BANG_GIA_PHONG'', N''U'') IS NULL
    BEGIN
        CREATE TABLE dbo.BANG_GIA_PHONG (
            phong_id BIGINT NOT NULL CONSTRAINT PK_BANG_GIA_PHONG PRIMARY KEY,
            gia_thuong_ngay_thuong DECIMAL(12,2) NOT NULL,
            gia_vip_ngay_thuong DECIMAL(12,2) NOT NULL,
            gia_thuong_cuoi_tuan DECIMAL(12,2) NOT NULL,
            gia_vip_cuoi_tuan DECIMAL(12,2) NOT NULL,
            gia_couple_ngay_thuong DECIMAL(12,2) NULL CHECK (gia_couple_ngay_thuong BETWEEN 2 AND 9999999999 AND gia_couple_ngay_thuong = FLOOR(gia_couple_ngay_thuong)),
            gia_couple_cuoi_tuan DECIMAL(12,2) NULL CHECK (gia_couple_cuoi_tuan BETWEEN 2 AND 9999999999 AND gia_couple_cuoi_tuan = FLOOR(gia_couple_cuoi_tuan)),
            CONSTRAINT FK_BANG_GIA_PHONG_PHONG FOREIGN KEY (phong_id) REFERENCES dbo.PHONG_CHIEU(phong_id) ON DELETE CASCADE,
            CONSTRAINT CK_BANG_GIA_PHONG_GIA CHECK (
                gia_thuong_ngay_thuong >= 0 AND gia_vip_ngay_thuong >= gia_thuong_ngay_thuong
                AND gia_thuong_cuoi_tuan >= 0 AND gia_vip_cuoi_tuan >= gia_thuong_cuoi_tuan
                AND gia_thuong_ngay_thuong = FLOOR(gia_thuong_ngay_thuong)
                AND gia_vip_ngay_thuong = FLOOR(gia_vip_ngay_thuong)
                AND gia_thuong_cuoi_tuan = FLOOR(gia_thuong_cuoi_tuan)
                AND gia_vip_cuoi_tuan = FLOOR(gia_vip_cuoi_tuan))
        );
    END;
    IF OBJECT_ID(N''dbo.CHINH_SACH_RAP'', N''U'') IS NULL
    BEGIN
        CREATE TABLE dbo.CHINH_SACH_RAP (
            chinh_sach_id INT NOT NULL CONSTRAINT PK_CHINH_SACH_RAP PRIMARY KEY,
            gioi_han_soat_muon_phut INT NULL,
            CONSTRAINT CK_CHINH_SACH_RAP_DON CHECK (chinh_sach_id = 1),
            CONSTRAINT CK_CHINH_SACH_RAP_MUON CHECK (gioi_han_soat_muon_phut BETWEEN 0 AND 600)
        );
    END;
    IF NOT EXISTS (SELECT 1 FROM dbo.CHINH_SACH_RAP WITH (UPDLOCK, HOLDLOCK) WHERE chinh_sach_id = 1)
        INSERT INTO dbo.CHINH_SACH_RAP(chinh_sach_id, gioi_han_soat_muon_phut) VALUES (1, NULL);

IF OBJECT_ID(N''dbo.HANG_THANH_VIEN'', N''U'') IS NULL BEGIN
CREATE TABLE dbo.HANG_THANH_VIEN (
    ma_hang VARCHAR(16) NOT NULL PRIMARY KEY,
    ten_hang NVARCHAR(50) NOT NULL,
    chi_tieu_toi_thieu DECIMAL(19,2) NOT NULL UNIQUE CHECK (chi_tieu_toi_thieu >= 0),
    phan_tram_giam DECIMAL(5,2) NOT NULL CHECK (phan_tram_giam BETWEEN 0 AND 100),
    giam_toi_da DECIMAL(12,2) NOT NULL CHECK (giam_toi_da >= 0)
);
END;

IF OBJECT_ID(N''DON_HANG'', N''U'') IS NULL BEGIN
CREATE TABLE DON_HANG (
    don_hang_id BIGINT IDENTITY(1, 1) PRIMARY KEY,
    nguoi_dung_id BIGINT NULL,
    ma_don_hang VARCHAR(30) NOT NULL UNIQUE,
    email_nhan_ve VARCHAR(150) NULL,
    tong_tien DECIMAL(12, 2) NOT NULL,
    trang_thai VARCHAR(20) NOT NULL,
    het_han_luc DATETIME2(0) NULL,
    tao_luc DATETIME2(0) NOT NULL,
    hang_thanh_vien_luc_mua VARCHAR(16) NULL REFERENCES dbo.HANG_THANH_VIEN(ma_hang),
    FOREIGN KEY (nguoi_dung_id) REFERENCES NGUOI_DUNG (nguoi_dung_id),
    CHECK (tong_tien >= 0)
);
END;

IF OBJECT_ID(N''COMBO_SAN_PHAM'', N''U'') IS NULL BEGIN
CREATE TABLE COMBO_SAN_PHAM (
    combo_id BIGINT NOT NULL,
    san_pham_id BIGINT NOT NULL,
    so_luong INT NOT NULL,
    PRIMARY KEY (combo_id, san_pham_id),
    FOREIGN KEY (combo_id) REFERENCES COMBO (combo_id),
    FOREIGN KEY (san_pham_id) REFERENCES SAN_PHAM (san_pham_id),
    CHECK (so_luong > 0)
);
END;

IF NOT EXISTS (
    SELECT
        1
    FROM
        sys.objects
    WHERE
        name = N''UQ_GHE_PHONG''
        AND parent_object_id = OBJECT_ID(N''GHE'')
)
ALTER TABLE GHE
ADD CONSTRAINT UQ_GHE_PHONG UNIQUE (ghe_id, phong_id);
IF NOT EXISTS (
    SELECT
        1
    FROM
        sys.objects
    WHERE
        name = N''UQ_SUAT_CHIEU_PHONG''
        AND parent_object_id = OBJECT_ID(N''SUAT_CHIEU'')
)
ALTER TABLE SUAT_CHIEU
ADD CONSTRAINT UQ_SUAT_CHIEU_PHONG UNIQUE (suat_chieu_id, phong_id);
IF NOT EXISTS (
    SELECT
        1
    FROM
        sys.objects
    WHERE
        name = N''CK_SUAT_CHIEU_TRANG_THAI''
        AND parent_object_id = OBJECT_ID(N''SUAT_CHIEU'')
)
ALTER TABLE SUAT_CHIEU
ADD CONSTRAINT CK_SUAT_CHIEU_TRANG_THAI CHECK (
    trang_thai IN (''SAP_CHIEU'', ''DANG_CHIEU'', ''DA_CHIEU'', ''HUY'')
);
IF NOT EXISTS (
    SELECT
        1
    FROM
        sys.objects
    WHERE
        name = N''CK_DON_HANG_TRANG_THAI''
        AND parent_object_id = OBJECT_ID(N''DON_HANG'')
)
ALTER TABLE DON_HANG
ADD CONSTRAINT CK_DON_HANG_TRANG_THAI CHECK (
    trang_thai IN (
        ''CHO_THANH_TOAN'',
        ''DA_THANH_TOAN'',
        ''HUY''
    )
);
IF OBJECT_ID(N''HOA_DON_VE'', N''U'') IS NULL BEGIN
CREATE TABLE HOA_DON_VE (
    hoa_don_ve_id BIGINT IDENTITY(1, 1) PRIMARY KEY,
    don_hang_id BIGINT NOT NULL UNIQUE,
    ma_hoa_don VARCHAR(30) NOT NULL UNIQUE,
    tong_tien DECIMAL(12, 2) NOT NULL CHECK (tong_tien >= 0),
    trang_thai VARCHAR(20) NOT NULL DEFAULT ''DA_THANH_TOAN'' CHECK (trang_thai = ''DA_THANH_TOAN''),
    tao_luc DATETIME2(0) NOT NULL DEFAULT SYSDATETIME(),
    FOREIGN KEY (don_hang_id) REFERENCES DON_HANG (don_hang_id)
);
END;
IF OBJECT_ID(N''HOA_DON_BONG_NUOC'', N''U'') IS NULL BEGIN
CREATE TABLE HOA_DON_BONG_NUOC (
    hoa_don_bong_nuoc_id BIGINT IDENTITY(1, 1) PRIMARY KEY,
    don_hang_id BIGINT NOT NULL UNIQUE,
    ma_hoa_don VARCHAR(30) NOT NULL UNIQUE,
    tong_tien DECIMAL(12, 2) NOT NULL CHECK (tong_tien >= 0),
    trang_thai VARCHAR(20) NOT NULL DEFAULT ''DA_THANH_TOAN'' CHECK (trang_thai = ''DA_THANH_TOAN''),
    tao_luc DATETIME2(0) NOT NULL DEFAULT SYSDATETIME(),
    FOREIGN KEY (don_hang_id) REFERENCES DON_HANG (don_hang_id)
);
END;
IF OBJECT_ID(N''VE'', N''U'') IS NULL BEGIN
CREATE TABLE VE (
    ve_id BIGINT IDENTITY(1, 1) PRIMARY KEY,
    hoa_don_ve_id BIGINT NULL,
    don_hang_id BIGINT NOT NULL,
    suat_chieu_id BIGINT NOT NULL,
    ghe_id BIGINT NOT NULL,
    phong_id BIGINT NOT NULL,
    ma_ve VARCHAR(30) NOT NULL UNIQUE,
    don_gia DECIMAL(12, 2) NOT NULL CHECK (don_gia >= 0),
    trang_thai VARCHAR(20) NOT NULL DEFAULT ''CHO_THANH_TOAN'' CHECK (
        trang_thai IN (
            ''CHO_THANH_TOAN'',
            ''DA_THANH_TOAN'',
            ''DA_SOAT'',
            ''HUY''
        )
    ),
    soat_ve_luc DATETIME2(0) NULL,
    nhan_vien_soat_id BIGINT NULL,
    in_ve_luc DATETIME2(0) NULL,
    nhan_vien_in_id BIGINT NULL,
    FOREIGN KEY (hoa_don_ve_id) REFERENCES HOA_DON_VE (hoa_don_ve_id),
    FOREIGN KEY (don_hang_id) REFERENCES DON_HANG (don_hang_id),
    FOREIGN KEY (suat_chieu_id, phong_id) REFERENCES SUAT_CHIEU (suat_chieu_id, phong_id),
    FOREIGN KEY (ghe_id, phong_id) REFERENCES GHE (ghe_id, phong_id),
    FOREIGN KEY (nhan_vien_soat_id) REFERENCES NGUOI_DUNG (nguoi_dung_id),
    CONSTRAINT FK_VE_NHAN_VIEN_IN FOREIGN KEY (nhan_vien_in_id) REFERENCES NGUOI_DUNG (nguoi_dung_id),
    CONSTRAINT CK_VE_IN CHECK ((in_ve_luc IS NULL AND nhan_vien_in_id IS NULL)
        OR (in_ve_luc IS NOT NULL AND nhan_vien_in_id IS NOT NULL)),
    CONSTRAINT CK_VE_SOAT CHECK (
        (
            trang_thai = ''DA_SOAT''
            AND soat_ve_luc IS NOT NULL
            AND nhan_vien_soat_id IS NOT NULL
        )
        OR (
            trang_thai <> ''DA_SOAT''
            AND soat_ve_luc IS NULL
            AND nhan_vien_soat_id IS NULL
        )
    )
);
END;

IF NOT EXISTS (
    SELECT
        1
    FROM
        sys.indexes
    WHERE
        name = N''UX_VE_GHE_CON_HIEU_LUC''
        AND object_id = OBJECT_ID(N''VE'')
)
CREATE UNIQUE INDEX UX_VE_GHE_CON_HIEU_LUC ON VE (suat_chieu_id, ghe_id)
WHERE
    trang_thai IN (''CHO_THANH_TOAN'', ''DA_THANH_TOAN'', ''DA_SOAT'');
IF NOT EXISTS (
    SELECT
        1
    FROM
        sys.indexes
    WHERE
        name = N''IX_VE_HOA_DON''
        AND object_id = OBJECT_ID(N''VE'')
)
CREATE INDEX IX_VE_HOA_DON ON VE (hoa_don_ve_id);
IF OBJECT_ID(N''CHI_TIET_HOA_DON_BONG_NUOC'', N''U'') IS NULL BEGIN
CREATE TABLE CHI_TIET_HOA_DON_BONG_NUOC (
    chi_tiet_id BIGINT IDENTITY(1, 1) PRIMARY KEY,
    hoa_don_bong_nuoc_id BIGINT NULL,
    don_hang_id BIGINT NOT NULL,
    san_pham_id BIGINT NULL,
    combo_id BIGINT NULL,
    ten_luc_mua NVARCHAR(100) NOT NULL,
    so_luong INT NOT NULL CHECK (so_luong > 0),
    don_gia DECIMAL(12, 2) NOT NULL CHECK (don_gia >= 0),
    trang_thai_phuc_vu VARCHAR(20) NOT NULL DEFAULT ''CHO_THANH_TOAN'' CHECK (
        trang_thai_phuc_vu IN (
            ''CHO_THANH_TOAN'',
            ''CHO_NHAN'',
            ''DA_NHAN'',
            ''HUY''
        )
    ),
    nhan_luc DATETIME2(0) NULL,
    nhan_vien_giao_id BIGINT NULL,
    FOREIGN KEY (hoa_don_bong_nuoc_id) REFERENCES HOA_DON_BONG_NUOC (hoa_don_bong_nuoc_id),
    FOREIGN KEY (don_hang_id) REFERENCES DON_HANG (don_hang_id),
    FOREIGN KEY (san_pham_id) REFERENCES SAN_PHAM (san_pham_id),
    FOREIGN KEY (combo_id) REFERENCES COMBO (combo_id),
    FOREIGN KEY (nhan_vien_giao_id) REFERENCES NGUOI_DUNG (nguoi_dung_id),
    CHECK (
        (
            san_pham_id IS NOT NULL
            AND combo_id IS NULL
        )
        OR (
            san_pham_id IS NULL
            AND combo_id IS NOT NULL
        )
    ),
    CONSTRAINT CK_BONG_NUOC_NHAN CHECK (
        (
            trang_thai_phuc_vu = ''DA_NHAN''
            AND nhan_luc IS NOT NULL
            AND nhan_vien_giao_id IS NOT NULL
        )
        OR (
            trang_thai_phuc_vu <> ''DA_NHAN''
            AND nhan_luc IS NULL
            AND nhan_vien_giao_id IS NULL
        )
    )
);
END;
IF NOT EXISTS (
    SELECT
        1
    FROM
        sys.indexes
    WHERE
        name = N''IX_BONG_NUOC_HOA_DON''
        AND object_id = OBJECT_ID(N''CHI_TIET_HOA_DON_BONG_NUOC'')
)
CREATE INDEX IX_BONG_NUOC_HOA_DON ON CHI_TIET_HOA_DON_BONG_NUOC (hoa_don_bong_nuoc_id);
IF OBJECT_ID(N''THANH_TOAN'', N''U'') IS NULL BEGIN
CREATE TABLE THANH_TOAN (
    thanh_toan_id BIGINT IDENTITY(1, 1) PRIMARY KEY,
    don_hang_id BIGINT NOT NULL,
    nha_cung_cap VARCHAR(30) NOT NULL,
    ma_giao_dich VARCHAR(100) NULL,
    phuong_thuc VARCHAR(30) NOT NULL,
    so_tien DECIMAL(12, 2) NOT NULL CHECK (so_tien >= 0),
    trang_thai VARCHAR(20) NOT NULL DEFAULT ''CHO_XU_LY'' CHECK (
        trang_thai IN (''CHO_XU_LY'', ''THANH_CONG'', ''THAT_BAI'')
    ),
    thanh_toan_luc DATETIME2(0) NULL,
    FOREIGN KEY (don_hang_id) REFERENCES DON_HANG (don_hang_id),
    CHECK (
        ma_giao_dich IS NULL
        OR LEN(LTRIM(RTRIM(ma_giao_dich))) > 0
    ),
    CHECK (
        trang_thai <> ''THANH_CONG''
        OR thanh_toan_luc IS NOT NULL
    )
);
END;
IF NOT EXISTS (
    SELECT
        1
    FROM
        sys.indexes
    WHERE
        name = N''UX_THANH_TOAN_GIAO_DICH''
        AND object_id = OBJECT_ID(N''THANH_TOAN'')
)
CREATE UNIQUE INDEX UX_THANH_TOAN_GIAO_DICH ON THANH_TOAN (nha_cung_cap, ma_giao_dich)
WHERE
    ma_giao_dich IS NOT NULL;
IF NOT EXISTS (
    SELECT
        1
    FROM
        sys.indexes
    WHERE
        name = N''IX_THANH_TOAN_DON_HANG''
        AND object_id = OBJECT_ID(N''THANH_TOAN'')
)
CREATE INDEX IX_THANH_TOAN_DON_HANG ON THANH_TOAN (don_hang_id);
IF NOT EXISTS (
    SELECT
        1
    FROM
        sys.indexes
    WHERE
        name = N''IX_SUAT_CHIEU_PHONG_THOI_GIAN''
        AND object_id = OBJECT_ID(N''SUAT_CHIEU'')
)
CREATE INDEX IX_SUAT_CHIEU_PHONG_THOI_GIAN ON SUAT_CHIEU (phong_id, bat_dau) INCLUDE (ket_thuc, trang_thai);
'
);

-- P1-05: Rang buoc hoa don cung don hang.
-- Biên dịch sau khi cả bảng và cột mới đã tồn tại; tất cả nằm trong transaction gốc.
EXEC sys.sp_executesql N'
IF NOT EXISTS (SELECT 1 FROM sys.key_constraints WHERE parent_object_id=OBJECT_ID(''HOA_DON_VE'') AND name=''UQ_HOA_DON_VE_DON_HANG'')
    ALTER TABLE HOA_DON_VE ADD CONSTRAINT UQ_HOA_DON_VE_DON_HANG UNIQUE(hoa_don_ve_id,don_hang_id);
IF NOT EXISTS (SELECT 1 FROM sys.key_constraints WHERE parent_object_id=OBJECT_ID(''HOA_DON_BONG_NUOC'') AND name=''UQ_HOA_DON_BONG_DON_HANG'')
    ALTER TABLE HOA_DON_BONG_NUOC ADD CONSTRAINT UQ_HOA_DON_BONG_DON_HANG UNIQUE(hoa_don_bong_nuoc_id,don_hang_id);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE parent_object_id=OBJECT_ID(''VE'') AND name=''FK_VE_HOA_DON_CUNG_DON'')
    ALTER TABLE VE WITH CHECK ADD CONSTRAINT FK_VE_HOA_DON_CUNG_DON FOREIGN KEY(hoa_don_ve_id,don_hang_id) REFERENCES HOA_DON_VE(hoa_don_ve_id,don_hang_id);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE parent_object_id=OBJECT_ID(''CHI_TIET_HOA_DON_BONG_NUOC'') AND name=''FK_BONG_HOA_DON_CUNG_DON'')
    ALTER TABLE CHI_TIET_HOA_DON_BONG_NUOC WITH CHECK ADD CONSTRAINT FK_BONG_HOA_DON_CUNG_DON FOREIGN KEY(hoa_don_bong_nuoc_id,don_hang_id) REFERENCES HOA_DON_BONG_NUOC(hoa_don_bong_nuoc_id,don_hang_id);
ALTER TABLE VE WITH CHECK CHECK CONSTRAINT FK_VE_HOA_DON_CUNG_DON;
ALTER TABLE CHI_TIET_HOA_DON_BONG_NUOC WITH CHECK CHECK CONSTRAINT FK_BONG_HOA_DON_CUNG_DON;
';

-- Ket thuc P1-05.
RAISERROR (N'[3.1/7] Dang tao trigger', 10, 1)
WITH
    NOWAIT;

EXEC (
    N'USE [CineSnack];
EXEC(N''

CREATE OR ALTER
TRIGGER TR_SUAT_CHIEU_KHONG_TRUNG_GIO ON SUAT_CHIEU AFTER
INSERT
,
UPDATE AS BEGIN
SET NOCOUNT ON;
IF EXISTS (
    SELECT
        1
    FROM
        inserted AS i
        JOIN SUAT_CHIEU AS s
    WITH
        (
            UPDLOCK,
            HOLDLOCK,
            INDEX (IX_SUAT_CHIEU_PHONG_THOI_GIAN)
        ) ON s.phong_id = i.phong_id
        AND s.suat_chieu_id <> i.suat_chieu_id
        AND s.bat_dau < DATEADD(MINUTE,15,i.ket_thuc)
        AND s.ket_thuc > DATEADD(MINUTE,-15,i.bat_dau)
    WHERE
        i.trang_thai <> ''''HUY''''
        AND s.trang_thai <> ''''HUY''''
) BEGIN THROW 50001,
N''''Suat chieu bi trung gio trong cung phong.'''',
1;
END;
END;
'');
'
);

RAISERROR (N'[3.2/7] Dang tao procedure SOAT_VE', 10, 1)
WITH
    NOWAIT;

EXEC (
    N'USE [CineSnack];
EXEC(N''

CREATE OR ALTER PROCEDURE SOAT_VE @ma_ve VARCHAR(30),
@nhan_vien_id BIGINT AS BEGIN
SET NOCOUNT ON;
SET XACT_ABORT ON;
DECLARE @luc_soat DATETIME2(0) = CONVERT(DATETIME2(0), SYSDATETIMEOFFSET() AT TIME ZONE ''''SE Asia Standard Time'''');
DECLARE @gioi_han INT = (SELECT gioi_han_soat_muon_phut FROM CHINH_SACH_RAP WHERE chinh_sach_id=1);
IF NOT EXISTS (
    SELECT
        1
    FROM
        NGUOI_DUNG
    WHERE
        nguoi_dung_id = @nhan_vien_id
        AND vai_tro IN (''''NHAN_VIEN'''', ''''QUAN_TRI'''')
        AND trang_thai = ''''HOAT_DONG''''
) BEGIN THROW 50002,
N''''Tai khoan khong co quyen soat ve.'''',
1;
END;
UPDATE v
SET trang_thai = ''''DA_SOAT'''',
    soat_ve_luc = @luc_soat,
    nhan_vien_soat_id = @nhan_vien_id
FROM
    VE AS v
    JOIN HOA_DON_VE AS h
WITH
    (UPDLOCK, HOLDLOCK) ON h.hoa_don_ve_id = v.hoa_don_ve_id
    JOIN DON_HANG AS d
WITH
    (UPDLOCK, HOLDLOCK) ON d.don_hang_id = h.don_hang_id AND d.don_hang_id=v.don_hang_id
    JOIN SUAT_CHIEU AS s
WITH
    (UPDLOCK, HOLDLOCK) ON s.suat_chieu_id = v.suat_chieu_id
WHERE
    v.ma_ve = @ma_ve
    AND v.trang_thai = ''''DA_THANH_TOAN''''
    AND h.trang_thai = ''''DA_THANH_TOAN''''
    AND d.trang_thai = ''''DA_THANH_TOAN''''
    AND s.trang_thai IN (''''SAP_CHIEU'''', ''''DANG_CHIEU'''')
    AND @luc_soat >= DATEADD(MINUTE, -30, s.bat_dau)
    AND @luc_soat < s.ket_thuc
    AND (@gioi_han IS NULL OR @luc_soat <= DATEADD(MINUTE,@gioi_han,s.bat_dau));
IF @@ROWCOUNT = 0 BEGIN THROW 50003,
N''''Ve khong hop le, da soat, chua thanh toan hoac ngoai gio soat.'''',
1;
END;
SELECT
    ve_id,
    ma_ve,
    trang_thai,
    soat_ve_luc
FROM
    VE
WHERE
    ma_ve = @ma_ve;
END;
'');
'
);

RAISERROR (
    N'[3.3/7] Dang tao procedure NHAN_BONG_NUOC',
    10,
    1
)
WITH
    NOWAIT;

EXEC (
    N'USE [CineSnack];
EXEC(N''

CREATE OR ALTER PROCEDURE NHAN_BONG_NUOC @ma_hoa_don VARCHAR(30),
@chi_tiet_id BIGINT,
@nhan_vien_id BIGINT AS BEGIN
SET NOCOUNT ON;
SET XACT_ABORT ON;
DECLARE @luc_nhan DATETIME2(0) = CONVERT(DATETIME2(0), SYSDATETIMEOFFSET() AT TIME ZONE ''''SE Asia Standard Time'''');
IF NOT EXISTS (
    SELECT
        1
    FROM
        NGUOI_DUNG
    WHERE
        nguoi_dung_id = @nhan_vien_id
        AND vai_tro IN (''''NHAN_VIEN'''', ''''QUAN_TRI'''')
        AND trang_thai = ''''HOAT_DONG''''
) BEGIN THROW 50004,
N''''Tai khoan khong co quyen giao hang.'''',
1;
END;
UPDATE ct
SET trang_thai_phuc_vu = ''''DA_NHAN'''',
    nhan_luc = @luc_nhan,
    nhan_vien_giao_id = @nhan_vien_id
FROM
    CHI_TIET_HOA_DON_BONG_NUOC AS ct
    JOIN HOA_DON_BONG_NUOC AS h
WITH
    (UPDLOCK, HOLDLOCK) ON h.hoa_don_bong_nuoc_id = ct.hoa_don_bong_nuoc_id
    JOIN DON_HANG AS d
WITH
    (UPDLOCK, HOLDLOCK) ON d.don_hang_id = h.don_hang_id AND d.don_hang_id=ct.don_hang_id
WHERE
    ct.chi_tiet_id = @chi_tiet_id
    AND h.ma_hoa_don = @ma_hoa_don
    AND ct.trang_thai_phuc_vu = ''''CHO_NHAN''''
    AND h.trang_thai = ''''DA_THANH_TOAN''''
    AND d.trang_thai = ''''DA_THANH_TOAN'''';
IF @@ROWCOUNT = 0 BEGIN THROW 50005,
N''''Dong hang khong hop le, da nhan, chua thanh toan hoac da huy.'''',
1;
END;
SELECT
    chi_tiet_id,
    ten_luc_mua,
    so_luong,
    trang_thai_phuc_vu,
    nhan_luc
FROM
    CHI_TIET_HOA_DON_BONG_NUOC
WHERE
    chi_tiet_id = @chi_tiet_id;
END;
'');
'
);

RAISERROR (N'[3.4/7] Dang tao cot va index hoa don', 10, 1)
WITH
    NOWAIT;

EXEC (
    N'
USE [CineSnack];

SET XACT_ABORT ON;
SET ANSI_NULLS ON;
SET ANSI_PADDING ON;
SET ANSI_WARNINGS ON;
SET ARITHABORT ON;
SET CONCAT_NULL_YIELDS_NULL ON;
SET QUOTED_IDENTIFIER ON;
SET NUMERIC_ROUNDABORT OFF;
IF OBJECT_ID(''HOA_DON_VE'', ''U'') IS NULL
OR OBJECT_ID(''HOA_DON_BONG_NUOC'', ''U'') IS NULL
OR COL_LENGTH(''VE'', ''hoa_don_ve_id'') IS NULL THROW 50010,
N''Schema chưa theo main; không tự chuyển hoặc xóa dữ liệu. Xem docs/payment-invoice.md.'',
1;
BEGIN TRY
    BEGIN TRANSACTION;
IF COL_LENGTH(''HOA_DON_VE'', ''email_nhan'') IS NULL
ALTER TABLE HOA_DON_VE
ADD email_nhan VARCHAR(150) NULL;
IF COL_LENGTH(''HOA_DON_VE'', ''phat_hanh_luc'') IS NULL
ALTER TABLE HOA_DON_VE
ADD phat_hanh_luc DATETIME2(0) NULL;
IF COL_LENGTH(''HOA_DON_BONG_NUOC'', ''email_nhan'') IS NULL
ALTER TABLE HOA_DON_BONG_NUOC
ADD email_nhan VARCHAR(150) NULL;
IF COL_LENGTH(''HOA_DON_BONG_NUOC'', ''phat_hanh_luc'') IS NULL
ALTER TABLE HOA_DON_BONG_NUOC
ADD phat_hanh_luc DATETIME2(0) NULL;
IF COL_LENGTH(''VE'', ''mo_ta_luc_mua'') IS NULL
ALTER TABLE VE
ADD mo_ta_luc_mua NVARCHAR(400) NULL;
IF COL_LENGTH(''dbo.BANG_GIA_PHONG'', ''gia_couple_ngay_thuong'') IS NULL
    ALTER TABLE dbo.BANG_GIA_PHONG ADD gia_couple_ngay_thuong DECIMAL(12,2) NULL CHECK (gia_couple_ngay_thuong BETWEEN 2 AND 9999999999 AND gia_couple_ngay_thuong = FLOOR(gia_couple_ngay_thuong));
IF COL_LENGTH(''dbo.BANG_GIA_PHONG'', ''gia_couple_cuoi_tuan'') IS NULL
    ALTER TABLE dbo.BANG_GIA_PHONG ADD gia_couple_cuoi_tuan DECIMAL(12,2) NULL CHECK (gia_couple_cuoi_tuan BETWEEN 2 AND 9999999999 AND gia_couple_cuoi_tuan = FLOOR(gia_couple_cuoi_tuan));
IF COL_LENGTH(''SUAT_CHIEU'', ''gia_couple'') IS NULL
ALTER TABLE SUAT_CHIEU ADD gia_couple DECIMAL(12,2) NULL CHECK (gia_couple BETWEEN 2 AND 9999999999 AND gia_couple = FLOOR(gia_couple));
IF COL_LENGTH(''SUAT_CHIEU'', ''phu_thu_vip'') IS NULL
ALTER TABLE SUAT_CHIEU ADD phu_thu_vip DECIMAL(12,2) NOT NULL DEFAULT 0;
IF COL_LENGTH(''VE'', ''in_ve_luc'') IS NULL
ALTER TABLE VE ADD in_ve_luc DATETIME2(0) NULL;
IF COL_LENGTH(''VE'', ''nhan_vien_in_id'') IS NULL BEGIN
ALTER TABLE VE ADD nhan_vien_in_id BIGINT NULL;
END;
-- Biên dịch ràng buộc sau khi các cột mới đã được tạo.
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys
    WHERE parent_object_id=OBJECT_ID(''VE'') AND name=''FK_VE_NHAN_VIEN_IN'')
EXEC(N''ALTER TABLE VE ADD CONSTRAINT FK_VE_NHAN_VIEN_IN FOREIGN KEY (nhan_vien_in_id)
REFERENCES NGUOI_DUNG(nguoi_dung_id);'');
IF NOT EXISTS (SELECT 1 FROM sys.check_constraints
    WHERE parent_object_id=OBJECT_ID(''VE'') AND name=''CK_VE_IN'')
EXEC(N''ALTER TABLE VE ADD CONSTRAINT CK_VE_IN CHECK ((in_ve_luc IS NULL AND nhan_vien_in_id IS NULL)
OR (in_ve_luc IS NOT NULL AND nhan_vien_in_id IS NOT NULL));'');

IF NOT EXISTS (
    SELECT
        1
    FROM
        sys.indexes
    WHERE
        object_id = OBJECT_ID(''THANH_TOAN'')
        AND name = ''UX_THANH_TOAN_MOT_LAN_THANH_CONG''
)
CREATE UNIQUE INDEX UX_THANH_TOAN_MOT_LAN_THANH_CONG ON THANH_TOAN (don_hang_id)
WHERE
    trang_thai = ''THANH_CONG'';
IF NOT EXISTS (
    SELECT
        1
    FROM
        sys.indexes
    WHERE
        object_id = OBJECT_ID(''DON_HANG'')
        AND name = ''IX_DON_HANG_HET_HAN''
)
CREATE INDEX IX_DON_HANG_HET_HAN ON DON_HANG (trang_thai, het_han_luc) INCLUDE (ma_don_hang);
IF NOT EXISTS (
    SELECT
        1
    FROM
        sys.indexes
    WHERE
        object_id = OBJECT_ID(''DON_HANG'')
        AND name = ''IX_DON_HANG_NGUOI_DUNG''
)
CREATE INDEX IX_DON_HANG_NGUOI_DUNG ON DON_HANG (nguoi_dung_id, don_hang_id DESC);
COMMIT;
END TRY BEGIN CATCH
    IF @@TRANCOUNT > 0 ROLLBACK;
THROW;
END CATCH;
'
);

RAISERROR (N'[4/7] Cau hinh email don hang', 10, 1)
WITH
    NOWAIT;

-- 4. Cho phép bỏ trống email khi tạo đơn tại quầy.
IF EXISTS (
    SELECT
        1
    FROM
        sys.columns
    WHERE
        object_id = OBJECT_ID(N'DON_HANG')
        AND name = N'email_nhan_ve'
        AND is_nullable = 0
)
ALTER TABLE DON_HANG
ALTER COLUMN email_nhan_ve VARCHAR(150) NULL;

RAISERROR (
    N'[5/7] Hang thanh vien, khuyen mai, thong bao',
    10,
    1
)
WITH
    NOWAIT;

-- 5. Hạng thành viên, khuyến mãi, thông báo, đối soát SePay và lịch sử gửi hóa đơn.
-- Dữ liệu cấu hình mặc định, không ghi đè hạng đã có.
EXEC sys.sp_executesql N'
        IF EXISTS (
            SELECT 1
            FROM (VALUES (''CLASSIC'',0),(''SILVER'',1000000),
                (''GOLD'',3000000),(''DIAMOND'',7000000)) v(ma_hang,nguong)
            JOIN dbo.HANG_THANH_VIEN h WITH (UPDLOCK,HOLDLOCK)
              ON h.chi_tieu_toi_thieu=v.nguong AND h.ma_hang<>v.ma_hang
            WHERE NOT EXISTS (SELECT 1 FROM dbo.HANG_THANH_VIEN x WITH (UPDLOCK,HOLDLOCK)
                WHERE x.ma_hang=v.ma_hang)
        ) RAISERROR (N''Ngưỡng hạng mặc định trùng với hạng tùy chỉnh; cần xử lý cấu hình trước khi chạy script.'', 16, 1);
        INSERT INTO dbo.HANG_THANH_VIEN(ma_hang,ten_hang,chi_tieu_toi_thieu,phan_tram_giam,giam_toi_da)
        SELECT v.ma_hang,v.ten_hang,v.nguong,v.phan_tram,v.muc_giam_toi_da
        FROM (VALUES (''CLASSIC'',N''Cơ bản'',0,0,0),(''SILVER'',N''Bạc'',1000000,3,50000),
            (''GOLD'',N''Vàng'',3000000,5,50000),(''DIAMOND'',N''Kim cương'',7000000,10,50000))
            v(ma_hang,ten_hang,nguong,phan_tram,muc_giam_toi_da)
        WHERE NOT EXISTS (SELECT 1 FROM dbo.HANG_THANH_VIEN h WITH (UPDLOCK,HOLDLOCK) WHERE h.ma_hang=v.ma_hang);
    ';

IF COL_LENGTH('dbo.DON_HANG', 'hang_thanh_vien_luc_mua') IS NULL
ALTER TABLE dbo.DON_HANG
ADD hang_thanh_vien_luc_mua VARCHAR(16) NULL REFERENCES dbo.HANG_THANH_VIEN (ma_hang);

IF OBJECT_ID(N'dbo.MA_GIAM_GIA', N'U') IS NULL
CREATE TABLE dbo.MA_GIAM_GIA (
    ma VARCHAR(32) PRIMARY KEY,
    loai VARCHAR(12) NOT NULL CHECK (loai IN ('SO_TIEN', 'PHAN_TRAM')),
    gia_tri DECIMAL(12, 2) NOT NULL CHECK (gia_tri > 0),
    don_toi_thieu DECIMAL(12, 2) NOT NULL CHECK (don_toi_thieu >= 0),
    giam_toi_da DECIMAL(12, 2) NULL,
    bat_dau DATETIME2 NOT NULL,
    ket_thuc DATETIME2 NOT NULL,
    gioi_han_luot INT NOT NULL CHECK (gioi_han_luot > 0),
    dang_hoat_dong BIT NOT NULL DEFAULT 1,
    ten_chuong_trinh NVARCHAR(120) NULL,
    hang_toi_thieu VARCHAR(16) NULL REFERENCES dbo.HANG_THANH_VIEN (ma_hang),
    gioi_han_moi_nguoi INT NULL CHECK (gioi_han_moi_nguoi > 0),
    gui_thong_bao BIT NOT NULL DEFAULT 0,
    CHECK (ket_thuc > bat_dau),
    CHECK (
        loai <> 'PHAN_TRAM'
        OR gia_tri <= 100
    ),
    CHECK (
        giam_toi_da IS NULL
        OR (
            loai = 'PHAN_TRAM'
            AND giam_toi_da > 0
        )
    )
);

IF COL_LENGTH('dbo.MA_GIAM_GIA', 'ten_chuong_trinh') IS NULL
ALTER TABLE dbo.MA_GIAM_GIA
ADD ten_chuong_trinh NVARCHAR(120) NULL;

IF COL_LENGTH('dbo.MA_GIAM_GIA', 'hang_toi_thieu') IS NULL
ALTER TABLE dbo.MA_GIAM_GIA
ADD hang_toi_thieu VARCHAR(16) NULL REFERENCES dbo.HANG_THANH_VIEN (ma_hang);

IF COL_LENGTH('dbo.MA_GIAM_GIA', 'gioi_han_moi_nguoi') IS NULL
ALTER TABLE dbo.MA_GIAM_GIA
ADD gioi_han_moi_nguoi INT NULL CHECK (gioi_han_moi_nguoi > 0);

IF COL_LENGTH('dbo.MA_GIAM_GIA', 'gui_thong_bao') IS NULL
ALTER TABLE dbo.MA_GIAM_GIA
ADD gui_thong_bao BIT NOT NULL DEFAULT 0;

IF OBJECT_ID(N'dbo.THONG_BAO_DA_DOC', N'U') IS NULL
CREATE TABLE dbo.THONG_BAO_DA_DOC (
    ma_giam_gia VARCHAR(32) NOT NULL REFERENCES dbo.MA_GIAM_GIA (ma),
    nguoi_dung_id BIGINT NOT NULL REFERENCES dbo.NGUOI_DUNG (nguoi_dung_id),
    doc_luc DATETIME2(0) NOT NULL,
    PRIMARY KEY (ma_giam_gia, nguoi_dung_id)
);

IF COL_LENGTH('dbo.DON_HANG', 'ma_giam_gia') IS NULL
ALTER TABLE dbo.DON_HANG
ADD ma_giam_gia VARCHAR(32) NULL REFERENCES dbo.MA_GIAM_GIA (ma);

IF COL_LENGTH('dbo.DON_HANG', 'tien_giam') IS NULL
ALTER TABLE dbo.DON_HANG
ADD tien_giam DECIMAL(12, 2) NOT NULL DEFAULT 0 CHECK (tien_giam >= 0);

IF NOT EXISTS (
    SELECT
        1
    FROM
        sys.indexes
    WHERE
        object_id = OBJECT_ID('dbo.DON_HANG')
        AND name = 'IX_DON_HANG_MA_GIAM'
) EXEC (
    N'CREATE INDEX IX_DON_HANG_MA_GIAM ON dbo.DON_HANG(ma_giam_gia,trang_thai,het_han_luc) WHERE ma_giam_gia IS NOT NULL'
);

IF OBJECT_ID(N'dbo.SEPAY_DOI_SOAT', N'U') IS NULL
CREATE TABLE dbo.SEPAY_DOI_SOAT (
    sepay_id BIGINT PRIMARY KEY CHECK (sepay_id > 0),
    ma_don_hang VARCHAR(30) NOT NULL,
    so_tien_nhan DECIMAL(19, 0) NOT NULL CHECK (so_tien_nhan > 0),
    tong_tien_don DECIMAL(12, 2) NULL,
    ly_do VARCHAR(30) NOT NULL CHECK (
        ly_do IN (
            'KHONG_TIM_THAY_DON',
            'DON_DA_THANH_TOAN',
            'HET_HAN',
            'DON_KHONG_CHO_THANH_TOAN',
            'SAI_SO_TIEN',
            'CHI_TIET_KHONG_KHOP'
        )
    ),
    nhan_luc DATETIME2(0) NOT NULL
);

-- Nâng cấp danh sách nguyên nhân sau khi kiểm tra dữ liệu đang có.
EXEC (
    N'
        IF EXISTS (SELECT 1 FROM dbo.SEPAY_DOI_SOAT WHERE ly_do NOT IN (
            ''KHONG_TIM_THAY_DON'',''DON_DA_THANH_TOAN'',''HET_HAN'',
            ''DON_KHONG_CHO_THANH_TOAN'',''SAI_SO_TIEN'',''CHI_TIET_KHONG_KHOP'',
            ''SAI_TAI_KHOAN'',''SAI_NOI_DUNG''))
            THROW 50041,N''Có nguyên nhân đối soát chưa được hỗ trợ; cần kiểm tra trước khi nâng cấp.'',1;
        DECLARE @rangBuocLyDoSePay SYSNAME, @lenhLyDoSePay NVARCHAR(MAX);
        DECLARE rangBuocSePay CURSOR LOCAL FAST_FORWARD FOR
            SELECT name FROM sys.check_constraints
            WHERE parent_object_id=OBJECT_ID(N''dbo.SEPAY_DOI_SOAT'')
              AND CHARINDEX(N''ly_do'',definition)>0
              AND (name<>N''CK_SEPAY_LY_DO'' OR CHARINDEX(N''SAI_NOI_DUNG'',definition)=0);
        OPEN rangBuocSePay;
        FETCH NEXT FROM rangBuocSePay INTO @rangBuocLyDoSePay;
        WHILE @@FETCH_STATUS=0
        BEGIN
            SET @lenhLyDoSePay=N''ALTER TABLE dbo.SEPAY_DOI_SOAT DROP CONSTRAINT ''+QUOTENAME(@rangBuocLyDoSePay);
            EXEC sys.sp_executesql @lenhLyDoSePay;
            FETCH NEXT FROM rangBuocSePay INTO @rangBuocLyDoSePay;
        END;
        CLOSE rangBuocSePay;
        DEALLOCATE rangBuocSePay;
        IF NOT EXISTS (SELECT 1 FROM sys.check_constraints
            WHERE parent_object_id=OBJECT_ID(N''dbo.SEPAY_DOI_SOAT'') AND name=N''CK_SEPAY_LY_DO'')
        ALTER TABLE dbo.SEPAY_DOI_SOAT WITH CHECK ADD CONSTRAINT CK_SEPAY_LY_DO CHECK (ly_do IN (
            ''KHONG_TIM_THAY_DON'',''DON_DA_THANH_TOAN'',''HET_HAN'',
            ''DON_KHONG_CHO_THANH_TOAN'',''SAI_SO_TIEN'',''CHI_TIET_KHONG_KHOP'',
            ''SAI_TAI_KHOAN'',''SAI_NOI_DUNG''));
    '
);

IF COL_LENGTH('dbo.DON_HANG', 'ma_yeu_cau') IS NULL
ALTER TABLE dbo.DON_HANG
ADD ma_yeu_cau VARCHAR(64) NULL;

IF COL_LENGTH('dbo.DON_HANG', 'pham_vi_yeu_cau') IS NULL
ALTER TABLE dbo.DON_HANG
ADD pham_vi_yeu_cau VARCHAR(80) NULL;

IF COL_LENGTH('dbo.DON_HANG', 'dau_van_tay_yeu_cau') IS NULL
ALTER TABLE dbo.DON_HANG
ADD dau_van_tay_yeu_cau VARCHAR(64) NULL;

EXEC (
    N'
        IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(''dbo.DON_HANG'') AND name=''UX_DON_HANG_YEU_CAU'')
        CREATE UNIQUE INDEX UX_DON_HANG_YEU_CAU ON DON_HANG(pham_vi_yeu_cau,ma_yeu_cau) WHERE ma_yeu_cau IS NOT NULL;
        IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name=''CK_DON_HANG_YEU_CAU'')
        ALTER TABLE DON_HANG WITH CHECK ADD CONSTRAINT CK_DON_HANG_YEU_CAU CHECK (
          (ma_yeu_cau IS NULL AND pham_vi_yeu_cau IS NULL AND dau_van_tay_yeu_cau IS NULL) OR
          (ma_yeu_cau IS NOT NULL AND pham_vi_yeu_cau IS NOT NULL AND dau_van_tay_yeu_cau IS NOT NULL));
    '
);

IF OBJECT_ID(N'dbo.LICH_SU_NHAN_VIEN', N'U') IS NULL
CREATE TABLE dbo.LICH_SU_NHAN_VIEN (
    nhat_ky_id BIGINT IDENTITY PRIMARY KEY,
    nhan_vien_id BIGINT NOT NULL REFERENCES dbo.NGUOI_DUNG (nguoi_dung_id),
    quan_tri_id BIGINT NOT NULL REFERENCES dbo.NGUOI_DUNG (nguoi_dung_id),
    hanh_dong VARCHAR(20) NOT NULL CHECK (hanh_dong IN ('KHOA', 'MO_KHOA', 'SUA_TEN')),
    gia_tri_cu NVARCHAR(100) NOT NULL,
    gia_tri_moi NVARCHAR(100) NOT NULL,
    thuc_hien_luc DATETIME2(0) NOT NULL DEFAULT SYSDATETIME()
);

IF OBJECT_ID(N'dbo.HUY_SUAT_CHIEU', N'U') IS NULL
CREATE TABLE dbo.HUY_SUAT_CHIEU (
    suat_chieu_id BIGINT PRIMARY KEY REFERENCES dbo.SUAT_CHIEU (suat_chieu_id),
    ly_do NVARCHAR(500) NOT NULL CHECK (LEN(LTRIM(RTRIM(ly_do))) > 0),
    quan_tri_id BIGINT NOT NULL REFERENCES dbo.NGUOI_DUNG (nguoi_dung_id),
    huy_luc DATETIME2(0) NOT NULL
);

IF OBJECT_ID(N'dbo.YEU_CAU_HOAN_TIEN', N'U') IS NULL
CREATE TABLE dbo.YEU_CAU_HOAN_TIEN (
    yeu_cau_id BIGINT IDENTITY PRIMARY KEY,
    suat_chieu_id BIGINT NOT NULL REFERENCES dbo.HUY_SUAT_CHIEU (suat_chieu_id),
    don_hang_id BIGINT NOT NULL REFERENCES dbo.DON_HANG (don_hang_id),
    gioi_han_so_tien DECIMAL(18, 2) NOT NULL CHECK (gioi_han_so_tien >= 0),
    can_duyet_thu_cong BIT NOT NULL,
    trang_thai VARCHAR(20) NOT NULL DEFAULT 'CHO_XU_LY' CHECK (trang_thai = 'CHO_XU_LY'),
    CONSTRAINT UX_YEU_CAU_HOAN_SUAT_DON UNIQUE (suat_chieu_id, don_hang_id)
);

-- Nguồn tạo đơn mới; dữ liệu lịch sử giữ NULL khi chưa xác minh.
IF COL_LENGTH('dbo.DON_HANG', 'kenh_ban') IS NULL
ALTER TABLE dbo.DON_HANG
ADD kenh_ban VARCHAR(10) NULL;

IF COL_LENGTH('dbo.DON_HANG', 'nhan_vien_tao_id') IS NULL
ALTER TABLE dbo.DON_HANG
ADD nhan_vien_tao_id BIGINT NULL;

EXEC (
    N'
        IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE parent_object_id=OBJECT_ID(''dbo.DON_HANG'') AND name=''CK_DON_HANG_NGUON_TAO'')
        ALTER TABLE dbo.DON_HANG WITH CHECK ADD CONSTRAINT CK_DON_HANG_NGUON_TAO CHECK (
            (kenh_ban IS NULL AND nhan_vien_tao_id IS NULL) OR
            (kenh_ban IS NOT NULL AND kenh_ban=''ONLINE'' AND nhan_vien_tao_id IS NULL) OR
            (kenh_ban IS NOT NULL AND kenh_ban=''TAI_QUAY'' AND nhan_vien_tao_id IS NOT NULL));
        IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE parent_object_id=OBJECT_ID(''dbo.DON_HANG'') AND name=''FK_DON_HANG_NHAN_VIEN_TAO'')
        ALTER TABLE dbo.DON_HANG WITH CHECK ADD CONSTRAINT FK_DON_HANG_NHAN_VIEN_TAO
            FOREIGN KEY(nhan_vien_tao_id) REFERENCES dbo.NGUOI_DUNG(nguoi_dung_id);
    '
);

-- Bổ sung truy vết; dữ liệu cũ giữ NULL, không suy đoán người thu tiền.
IF COL_LENGTH('dbo.THANH_TOAN', 'nhan_vien_thanh_toan_id') IS NULL
ALTER TABLE dbo.THANH_TOAN
ADD nhan_vien_thanh_toan_id BIGINT NULL REFERENCES dbo.NGUOI_DUNG (nguoi_dung_id);

IF COL_LENGTH('dbo.THANH_TOAN', 'tien_khach_dua') IS NULL
ALTER TABLE dbo.THANH_TOAN
ADD tien_khach_dua DECIMAL(18, 2) NULL;

IF COL_LENGTH('dbo.THANH_TOAN', 'tien_thua') IS NULL
ALTER TABLE dbo.THANH_TOAN
ADD tien_thua DECIMAL(18, 2) NULL;

EXEC (
    N'
        IF EXISTS (SELECT 1 FROM THANH_TOAN WHERE NOT (
            (nhan_vien_thanh_toan_id IS NULL AND tien_khach_dua IS NULL AND tien_thua IS NULL) OR
            (phuong_thuc=''TIEN_MAT'' AND nhan_vien_thanh_toan_id IS NOT NULL AND tien_khach_dua IS NOT NULL
             AND tien_thua IS NOT NULL AND tien_khach_dua>=so_tien AND tien_thua=tien_khach_dua-so_tien)))
        BEGIN
            SELECT thanh_toan_id FROM THANH_TOAN WHERE nhan_vien_thanh_toan_id IS NOT NULL OR tien_khach_dua IS NOT NULL OR tien_thua IS NOT NULL;
            THROW 50040,N''Truy vet tien mat khong hop le; chua thay doi du lieu.'',1;
        END;
        IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name=''CK_THANH_TOAN_TIEN_MAT_TRUY_VET'')
        ALTER TABLE THANH_TOAN WITH CHECK ADD CONSTRAINT CK_THANH_TOAN_TIEN_MAT_TRUY_VET CHECK (
            (nhan_vien_thanh_toan_id IS NULL AND tien_khach_dua IS NULL AND tien_thua IS NULL) OR
            (phuong_thuc=''TIEN_MAT'' AND nhan_vien_thanh_toan_id IS NOT NULL AND tien_khach_dua IS NOT NULL
             AND tien_thua IS NOT NULL AND tien_khach_dua>=so_tien AND tien_thua=tien_khach_dua-so_tien));
    '
);

-- Chứng từ và nhật ký tài chính chỉ được đọc qua API Admin, không public file.
IF OBJECT_ID(N'dbo.NHAT_KY_QUAN_TRI', N'U') IS NULL
CREATE TABLE dbo.NHAT_KY_QUAN_TRI (
    nhat_ky_id BIGINT IDENTITY PRIMARY KEY,
    nguoi_thuc_hien_id BIGINT NOT NULL REFERENCES dbo.NGUOI_DUNG (nguoi_dung_id),
    thuc_hien_luc DATETIME2(0) NOT NULL,
    hanh_dong VARCHAR(50) NOT NULL,
    loai_doi_tuong VARCHAR(40) NOT NULL,
    ma_doi_tuong NVARCHAR(100) NOT NULL,
    noi_dung NVARCHAR(1000) NOT NULL
);

IF OBJECT_ID(N'dbo.CHUNG_TU_GIAO_DICH', N'U') IS NULL
CREATE TABLE dbo.CHUNG_TU_GIAO_DICH (
    chung_tu_id VARCHAR(36) PRIMARY KEY,
    ten_tep NVARCHAR(150) NOT NULL,
    loai_noi_dung VARCHAR(40) NOT NULL CHECK (
        loai_noi_dung IN ('image/png', 'image/jpeg', 'application/pdf')
    ),
    noi_dung VARBINARY(MAX) NOT NULL CHECK (
        DATALENGTH(noi_dung) > 0
        AND DATALENGTH(noi_dung) <= 5242880
    ),
    bam_sha256 CHAR(64) NOT NULL,
    nguoi_tai_len_id BIGINT NOT NULL REFERENCES dbo.NGUOI_DUNG (nguoi_dung_id),
    tai_len_luc DATETIME2(0) NOT NULL
);

IF OBJECT_ID(N'dbo.GIAO_DICH_NGAN_HANG', N'U') IS NULL
CREATE TABLE dbo.GIAO_DICH_NGAN_HANG (
    ma_tham_chieu VARCHAR(100) PRIMARY KEY,
    thanh_toan_id BIGINT NOT NULL UNIQUE REFERENCES dbo.THANH_TOAN (thanh_toan_id),
    tai_khoan_nhan VARCHAR(100) NOT NULL,
    so_tien DECIMAL(19, 0) NOT NULL CHECK (so_tien > 0),
    giao_dich_luc DATETIME2(0) NULL,
    nguon VARCHAR(10) NOT NULL CHECK (nguon IN ('THU_CONG', 'SEPAY')),
    chung_tu_id VARCHAR(36) NULL REFERENCES dbo.CHUNG_TU_GIAO_DICH (chung_tu_id),
    nguoi_xac_minh_id BIGINT NULL REFERENCES dbo.NGUOI_DUNG (nguoi_dung_id),
    xac_minh_luc DATETIME2(0) NOT NULL,
    ghi_chu NVARCHAR(500) NULL,
    CONSTRAINT CK_GIAO_DICH_NGAN_HANG_BANG_CHUNG CHECK (
        (
            nguon = 'SEPAY'
            AND chung_tu_id IS NULL
            AND nguoi_xac_minh_id IS NULL
        )
        OR (
            nguon = 'THU_CONG'
            AND giao_dich_luc IS NOT NULL
            AND chung_tu_id IS NOT NULL
            AND nguoi_xac_minh_id IS NOT NULL
            AND ghi_chu IS NOT NULL
            AND LEN(LTRIM(RTRIM(ghi_chu))) >= 10
        )
    )
);

IF NOT EXISTS (
    SELECT
        1
    FROM
        sys.indexes
    WHERE
        object_id = OBJECT_ID(N'dbo.GIAO_DICH_NGAN_HANG')
        AND name = N'UX_NGAN_HANG_CHUNG_TU'
)
CREATE UNIQUE INDEX UX_NGAN_HANG_CHUNG_TU ON dbo.GIAO_DICH_NGAN_HANG (chung_tu_id)
WHERE
    chung_tu_id IS NOT NULL;

IF OBJECT_ID(N'dbo.SEPAY_GIAO_DICH', N'U') IS NULL
CREATE TABLE dbo.SEPAY_GIAO_DICH (
    sepay_id BIGINT PRIMARY KEY CHECK (sepay_id > 0),
    ma_don_hang VARCHAR(30) NOT NULL,
    ma_tham_chieu VARCHAR(100) NULL,
    tai_khoan_nhan VARCHAR(100) NOT NULL,
    so_tien DECIMAL(19, 0) NOT NULL CHECK (so_tien > 0),
    giao_dich_luc DATETIME2(0) NULL,
    noi_dung NVARCHAR(MAX) NOT NULL,
    bam_noi_dung CHAR(64) NOT NULL,
    nhan_luc DATETIME2(0) NOT NULL,
    thanh_toan_id BIGINT NULL REFERENCES dbo.THANH_TOAN (thanh_toan_id)
);

IF COL_LENGTH('dbo.CHI_TIET_HOA_DON_BONG_NUOC', 'suat_huy_id') IS NULL
ALTER TABLE dbo.CHI_TIET_HOA_DON_BONG_NUOC
ADD suat_huy_id BIGINT NULL REFERENCES dbo.HUY_SUAT_CHIEU (suat_chieu_id);

-- Mở rộng yêu cầu hoàn hiện có, không tạo hệ thống hoàn tiền thứ hai.
IF COL_LENGTH('dbo.YEU_CAU_HOAN_TIEN', 'so_tien_can_hoan') IS NULL
ALTER TABLE dbo.YEU_CAU_HOAN_TIEN
ADD so_tien_can_hoan DECIMAL(19, 0) NULL;

IF COL_LENGTH('dbo.YEU_CAU_HOAN_TIEN', 'so_tien_da_hoan') IS NULL
ALTER TABLE dbo.YEU_CAU_HOAN_TIEN
ADD so_tien_da_hoan DECIMAL(19, 0) NULL;

IF COL_LENGTH('dbo.YEU_CAU_HOAN_TIEN', 'nguoi_tao_id') IS NULL
ALTER TABLE dbo.YEU_CAU_HOAN_TIEN
ADD nguoi_tao_id BIGINT NULL REFERENCES dbo.NGUOI_DUNG (nguoi_dung_id);

IF COL_LENGTH('dbo.YEU_CAU_HOAN_TIEN', 'tao_luc') IS NULL
ALTER TABLE dbo.YEU_CAU_HOAN_TIEN
ADD tao_luc DATETIME2(0) NULL;

IF COL_LENGTH('dbo.YEU_CAU_HOAN_TIEN', 'ly_do') IS NULL
ALTER TABLE dbo.YEU_CAU_HOAN_TIEN
ADD ly_do NVARCHAR(500) NULL;

IF COL_LENGTH('dbo.YEU_CAU_HOAN_TIEN', 'nguoi_xu_ly_id') IS NULL
ALTER TABLE dbo.YEU_CAU_HOAN_TIEN
ADD nguoi_xu_ly_id BIGINT NULL REFERENCES dbo.NGUOI_DUNG (nguoi_dung_id);

IF COL_LENGTH('dbo.YEU_CAU_HOAN_TIEN', 'xu_ly_luc') IS NULL
ALTER TABLE dbo.YEU_CAU_HOAN_TIEN
ADD xu_ly_luc DATETIME2(0) NULL;

IF COL_LENGTH('dbo.YEU_CAU_HOAN_TIEN', 'chuan_bi_luc') IS NULL
ALTER TABLE dbo.YEU_CAU_HOAN_TIEN
ADD chuan_bi_luc DATETIME2(0) NULL;

IF COL_LENGTH('dbo.YEU_CAU_HOAN_TIEN', 'chung_tu_id') IS NULL
ALTER TABLE dbo.YEU_CAU_HOAN_TIEN
ADD chung_tu_id VARCHAR(36) NULL REFERENCES dbo.CHUNG_TU_GIAO_DICH (chung_tu_id);

IF COL_LENGTH('dbo.YEU_CAU_HOAN_TIEN', 'ma_tham_chieu_hoan') IS NULL
ALTER TABLE dbo.YEU_CAU_HOAN_TIEN
ADD ma_tham_chieu_hoan VARCHAR(100) NULL;

IF COL_LENGTH('dbo.YEU_CAU_HOAN_TIEN', 'ghi_chu') IS NULL
ALTER TABLE dbo.YEU_CAU_HOAN_TIEN
ADD ghi_chu NVARCHAR(500) NULL;

IF COL_LENGTH('dbo.SEPAY_DOI_SOAT', 'chung_tu_id') IS NULL
ALTER TABLE dbo.SEPAY_DOI_SOAT
ADD chung_tu_id VARCHAR(36) NULL REFERENCES dbo.CHUNG_TU_GIAO_DICH (chung_tu_id);

EXEC (
    N'
        IF EXISTS(SELECT 1 FROM YEU_CAU_HOAN_TIEN WHERE trang_thai NOT IN (''CHO_XU_LY'',''DA_HOAN_TIEN'',''KHONG_CAN_HOAN''))
            THROW 50042,N''Trạng thái yêu cầu hoàn chưa được hỗ trợ.'',1;
        DECLARE @rangBuocHoan SYSNAME,@lenhHoan NVARCHAR(MAX);
        DECLARE rangBuocHoan CURSOR LOCAL FAST_FORWARD FOR SELECT name FROM sys.check_constraints
            WHERE parent_object_id=OBJECT_ID(N''dbo.YEU_CAU_HOAN_TIEN'') AND CHARINDEX(N''trang_thai'',definition)>0
            AND name<>N''CK_YEU_CAU_HOAN_KET_QUA'';
        OPEN rangBuocHoan; FETCH NEXT FROM rangBuocHoan INTO @rangBuocHoan;
        WHILE @@FETCH_STATUS=0 BEGIN
            SET @lenhHoan=N''ALTER TABLE dbo.YEU_CAU_HOAN_TIEN DROP CONSTRAINT ''+QUOTENAME(@rangBuocHoan);
            EXEC sys.sp_executesql @lenhHoan;
            FETCH NEXT FROM rangBuocHoan INTO @rangBuocHoan;
        END; CLOSE rangBuocHoan; DEALLOCATE rangBuocHoan;
        IF NOT EXISTS(SELECT 1 FROM sys.check_constraints WHERE parent_object_id=OBJECT_ID(N''dbo.YEU_CAU_HOAN_TIEN'') AND name=N''CK_YEU_CAU_HOAN_KET_QUA'')
        ALTER TABLE YEU_CAU_HOAN_TIEN WITH CHECK ADD CONSTRAINT CK_YEU_CAU_HOAN_KET_QUA CHECK (
            (so_tien_can_hoan IS NULL OR (so_tien_can_hoan>=0 AND so_tien_can_hoan<=gioi_han_so_tien)) AND
            ((trang_thai=''CHO_XU_LY'' AND so_tien_da_hoan IS NULL AND nguoi_xu_ly_id IS NULL AND xu_ly_luc IS NULL) OR
             (trang_thai=''DA_HOAN_TIEN'' AND so_tien_da_hoan IS NOT NULL AND so_tien_da_hoan>0 AND so_tien_da_hoan=so_tien_can_hoan
              AND chung_tu_id IS NOT NULL AND ma_tham_chieu_hoan IS NOT NULL AND LEN(LTRIM(RTRIM(ma_tham_chieu_hoan)))>=4
              AND nguoi_xu_ly_id IS NOT NULL AND xu_ly_luc IS NOT NULL AND ghi_chu IS NOT NULL AND LEN(LTRIM(RTRIM(ghi_chu)))>=10) OR
             (trang_thai=''KHONG_CAN_HOAN'' AND so_tien_can_hoan=0 AND so_tien_da_hoan=0 AND nguoi_xu_ly_id IS NOT NULL AND xu_ly_luc IS NOT NULL)));
        IF NOT EXISTS(SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N''dbo.YEU_CAU_HOAN_TIEN'') AND name=N''UX_HOAN_THAM_CHIEU'')
            CREATE UNIQUE INDEX UX_HOAN_THAM_CHIEU ON dbo.YEU_CAU_HOAN_TIEN(ma_tham_chieu_hoan) WHERE ma_tham_chieu_hoan IS NOT NULL;
        IF NOT EXISTS(SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N''dbo.YEU_CAU_HOAN_TIEN'') AND name=N''UX_HOAN_CHUNG_TU'')
            CREATE UNIQUE INDEX UX_HOAN_CHUNG_TU ON dbo.YEU_CAU_HOAN_TIEN(chung_tu_id) WHERE chung_tu_id IS NOT NULL;
        IF NOT EXISTS(SELECT 1 FROM sys.key_constraints WHERE parent_object_id=OBJECT_ID(N''dbo.YEU_CAU_HOAN_TIEN'') AND name=N''UQ_HOAN_CUNG_DON'')
            ALTER TABLE YEU_CAU_HOAN_TIEN ADD CONSTRAINT UQ_HOAN_CUNG_DON UNIQUE(yeu_cau_id,don_hang_id);
        IF NOT EXISTS(SELECT 1 FROM sys.key_constraints WHERE parent_object_id=OBJECT_ID(N''dbo.VE'') AND name=N''UQ_VE_CUNG_DON'')
            ALTER TABLE VE ADD CONSTRAINT UQ_VE_CUNG_DON UNIQUE(ve_id,don_hang_id);
        IF NOT EXISTS(SELECT 1 FROM sys.key_constraints WHERE parent_object_id=OBJECT_ID(N''dbo.CHI_TIET_HOA_DON_BONG_NUOC'') AND name=N''UQ_BAP_CUNG_DON'')
            ALTER TABLE CHI_TIET_HOA_DON_BONG_NUOC ADD CONSTRAINT UQ_BAP_CUNG_DON UNIQUE(chi_tiet_id,don_hang_id);
    '
);

IF OBJECT_ID(N'dbo.CHI_TIET_YEU_CAU_HOAN_TIEN', N'U') IS NULL
CREATE TABLE dbo.CHI_TIET_YEU_CAU_HOAN_TIEN (
    chi_tiet_hoan_id BIGINT IDENTITY PRIMARY KEY,
    yeu_cau_id BIGINT NOT NULL,
    don_hang_id BIGINT NOT NULL,
    ve_id BIGINT NULL,
    chi_tiet_bap_id BIGINT NULL,
    thu_tu INT NOT NULL CHECK (thu_tu > 0),
    gia_goc DECIMAL(12, 2) NOT NULL CHECK (gia_goc >= 0),
    tien_giam DECIMAL(12, 2) NOT NULL CHECK (tien_giam >= 0),
    so_tien_hoan DECIMAL(19, 0) NOT NULL CHECK (so_tien_hoan >= 0),
    CONSTRAINT CK_CHI_TIET_HOAN_LOAI CHECK (
        (
            ve_id IS NOT NULL
            AND chi_tiet_bap_id IS NULL
            AND thu_tu = 1
        )
        OR (
            ve_id IS NULL
            AND chi_tiet_bap_id IS NOT NULL
        )
    ),
    CONSTRAINT CK_CHI_TIET_HOAN_TIEN CHECK (gia_goc = tien_giam + so_tien_hoan),
    CONSTRAINT FK_CHI_TIET_HOAN_YEU_CAU FOREIGN KEY (yeu_cau_id, don_hang_id) REFERENCES dbo.YEU_CAU_HOAN_TIEN (yeu_cau_id, don_hang_id),
    CONSTRAINT FK_CHI_TIET_HOAN_VE FOREIGN KEY (ve_id, don_hang_id) REFERENCES dbo.VE (ve_id, don_hang_id),
    CONSTRAINT FK_CHI_TIET_HOAN_BAP FOREIGN KEY (chi_tiet_bap_id, don_hang_id) REFERENCES dbo.CHI_TIET_HOA_DON_BONG_NUOC (chi_tiet_id, don_hang_id)
);

IF NOT EXISTS (
    SELECT
        1
    FROM
        sys.indexes
    WHERE
        object_id = OBJECT_ID(N'dbo.CHI_TIET_YEU_CAU_HOAN_TIEN')
        AND name = N'UX_CHI_TIET_HOAN_VE'
)
CREATE UNIQUE INDEX UX_CHI_TIET_HOAN_VE ON dbo.CHI_TIET_YEU_CAU_HOAN_TIEN (ve_id)
WHERE
    ve_id IS NOT NULL;

IF NOT EXISTS (
    SELECT
        1
    FROM
        sys.indexes
    WHERE
        object_id = OBJECT_ID(N'dbo.CHI_TIET_YEU_CAU_HOAN_TIEN')
        AND name = N'UX_CHI_TIET_HOAN_BAP'
)
CREATE UNIQUE INDEX UX_CHI_TIET_HOAN_BAP ON dbo.CHI_TIET_YEU_CAU_HOAN_TIEN (chi_tiet_bap_id, thu_tu)
WHERE
    chi_tiet_bap_id IS NOT NULL;

-- Một chứng từ chi trả dùng chung cho hoàn đơn và hoàn giao dịch SePay bất thường.
-- Yêu cầu hoàn và vòng đời nghiệp vụ vẫn nằm tại YEU_CAU_HOAN_TIEN hiện có.
IF OBJECT_ID(N'dbo.CHUNG_TU_CHI_TRA', N'U') IS NULL
CREATE TABLE dbo.CHUNG_TU_CHI_TRA (
    ma_tham_chieu VARCHAR(100) PRIMARY KEY,
    yeu_cau_hoan_id BIGINT NULL REFERENCES dbo.YEU_CAU_HOAN_TIEN (yeu_cau_id),
    sepay_id BIGINT NULL REFERENCES dbo.SEPAY_DOI_SOAT (sepay_id),
    chung_tu_id VARCHAR(36) NOT NULL UNIQUE REFERENCES dbo.CHUNG_TU_GIAO_DICH (chung_tu_id),
    so_tien DECIMAL(19, 0) NOT NULL CHECK (so_tien > 0),
    quan_tri_id BIGINT NOT NULL REFERENCES dbo.NGUOI_DUNG (nguoi_dung_id),
    ghi_nhan_luc DATETIME2(0) NOT NULL,
    CONSTRAINT CK_CHUNG_TU_CHI_TRA_NGUON CHECK (
        (
            yeu_cau_hoan_id IS NOT NULL
            AND sepay_id IS NULL
        )
        OR (
            yeu_cau_hoan_id IS NULL
            AND sepay_id IS NOT NULL
        )
    )
);

IF NOT EXISTS (
    SELECT
        1
    FROM
        sys.indexes
    WHERE
        object_id = OBJECT_ID(N'dbo.CHUNG_TU_CHI_TRA')
        AND name = N'UX_CHI_TRA_YEU_CAU'
)
CREATE UNIQUE INDEX UX_CHI_TRA_YEU_CAU ON dbo.CHUNG_TU_CHI_TRA (yeu_cau_hoan_id)
WHERE
    yeu_cau_hoan_id IS NOT NULL;

IF NOT EXISTS (
    SELECT
        1
    FROM
        sys.indexes
    WHERE
        object_id = OBJECT_ID(N'dbo.CHUNG_TU_CHI_TRA')
        AND name = N'UX_CHI_TRA_SEPAY'
)
CREATE UNIQUE INDEX UX_CHI_TRA_SEPAY ON dbo.CHUNG_TU_CHI_TRA (sepay_id)
WHERE
    sepay_id IS NOT NULL;

IF OBJECT_ID(N'dbo.THONG_BAO_DON_HANG', N'U') IS NULL
CREATE TABLE dbo.THONG_BAO_DON_HANG (
    thong_bao_id BIGINT IDENTITY PRIMARY KEY,
    don_hang_id BIGINT NOT NULL REFERENCES dbo.DON_HANG (don_hang_id),
    ma_su_kien VARCHAR(100) NOT NULL UNIQUE,
    loai VARCHAR(20) NOT NULL CHECK (loai IN ('HUY_SUAT', 'HOAN_TIEN')),
    tieu_de NVARCHAR(200) NOT NULL,
    noi_dung NVARCHAR(2000) NOT NULL,
    tao_luc DATETIME2(0) NOT NULL,
    doc_luc DATETIME2(0) NULL,
    trang_thai_thu VARCHAR(10) NOT NULL DEFAULT 'PENDING' CHECK (
        trang_thai_thu IN ('PENDING', 'SENDING', 'SENT', 'FAILED', 'UNKNOWN')
    ),
    cap_nhat_luc DATETIME2(0) NOT NULL
);

IF NOT EXISTS (
    SELECT
        1
    FROM
        sys.indexes
    WHERE
        object_id = OBJECT_ID(N'dbo.NHAT_KY_QUAN_TRI')
        AND name = N'IX_NHAT_KY_QUAN_TRI_DOI_TUONG'
)
CREATE INDEX IX_NHAT_KY_QUAN_TRI_DOI_TUONG ON dbo.NHAT_KY_QUAN_TRI (loai_doi_tuong, ma_doi_tuong, thuc_hien_luc);

IF OBJECT_ID(N'dbo.LICH_SU_IN_VE', N'U') IS NULL
CREATE TABLE dbo.LICH_SU_IN_VE (
    lan_in_id BIGINT IDENTITY PRIMARY KEY,
    ve_id BIGINT NOT NULL REFERENCES dbo.VE (ve_id),
    nhan_vien_id BIGINT NOT NULL REFERENCES dbo.NGUOI_DUNG (nguoi_dung_id),
    yeu_cau_luc DATETIME2(0) NOT NULL,
    ly_do NVARCHAR(500) NULL,
    ma_yeu_cau VARCHAR(36) NOT NULL,
    CONSTRAINT UX_LICH_SU_IN_VE_YEU_CAU UNIQUE (ve_id, ma_yeu_cau)
);

IF COL_LENGTH('dbo.SEPAY_DOI_SOAT', 'trang_thai_xu_ly') IS NULL
ALTER TABLE dbo.SEPAY_DOI_SOAT
ADD trang_thai_xu_ly VARCHAR(20) NOT NULL DEFAULT 'CHO_XU_LY';

IF COL_LENGTH('dbo.SEPAY_DOI_SOAT', 'nguoi_xu_ly_id') IS NULL
ALTER TABLE dbo.SEPAY_DOI_SOAT
ADD nguoi_xu_ly_id BIGINT NULL REFERENCES dbo.NGUOI_DUNG (nguoi_dung_id);

IF COL_LENGTH('dbo.SEPAY_DOI_SOAT', 'xu_ly_luc') IS NULL
ALTER TABLE dbo.SEPAY_DOI_SOAT
ADD xu_ly_luc DATETIME2(0) NULL;

IF COL_LENGTH('dbo.SEPAY_DOI_SOAT', 'ghi_chu') IS NULL
ALTER TABLE dbo.SEPAY_DOI_SOAT
ADD ghi_chu NVARCHAR(500) NULL;

IF COL_LENGTH('dbo.SEPAY_DOI_SOAT', 'tham_chieu_hoan') IS NULL
ALTER TABLE dbo.SEPAY_DOI_SOAT
ADD tham_chieu_hoan NVARCHAR(100) NULL;

IF COL_LENGTH('dbo.SEPAY_DOI_SOAT', 'so_tien_hoan') IS NULL
ALTER TABLE dbo.SEPAY_DOI_SOAT
ADD so_tien_hoan DECIMAL(19, 0) NULL;

EXEC (
    N'
        IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name=''CK_SEPAY_KET_QUA'')
        ALTER TABLE SEPAY_DOI_SOAT WITH CHECK ADD CONSTRAINT CK_SEPAY_KET_QUA CHECK (
          (trang_thai_xu_ly=''CHO_XU_LY'' AND nguoi_xu_ly_id IS NULL AND xu_ly_luc IS NULL AND ghi_chu IS NULL AND tham_chieu_hoan IS NULL AND so_tien_hoan IS NULL) OR
          (trang_thai_xu_ly IN (''DA_XU_LY'',''DA_HOAN_TIEN'') AND nguoi_xu_ly_id IS NOT NULL AND xu_ly_luc IS NOT NULL AND ghi_chu IS NOT NULL AND LEN(LTRIM(RTRIM(ghi_chu)))>0 AND
            ((trang_thai_xu_ly=''DA_XU_LY'' AND so_tien_hoan IS NULL AND tham_chieu_hoan IS NULL) OR
             (trang_thai_xu_ly=''DA_HOAN_TIEN'' AND so_tien_hoan IS NOT NULL AND so_tien_hoan>0 AND so_tien_hoan<=so_tien_nhan AND tham_chieu_hoan IS NOT NULL AND LEN(LTRIM(RTRIM(tham_chieu_hoan)))>0))));
    '
);

IF OBJECT_ID(N'dbo.LICH_SU_GUI_HOA_DON', N'U') IS NULL
CREATE TABLE dbo.LICH_SU_GUI_HOA_DON (
    lan_gui_id BIGINT IDENTITY PRIMARY KEY,
    don_hang_id BIGINT NOT NULL REFERENCES dbo.DON_HANG (don_hang_id),
    nhan_vien_id BIGINT NULL REFERENCES dbo.NGUOI_DUNG (nguoi_dung_id),
    trang_thai VARCHAR(10) NOT NULL CHECK (
        trang_thai IN ('PENDING', 'SENDING', 'SENT', 'FAILED', 'UNKNOWN')
    ),
    tao_luc DATETIME2(0) NOT NULL,
    cap_nhat_luc DATETIME2(0) NOT NULL
);

IF NOT EXISTS (
    SELECT
        1
    FROM
        sys.indexes
    WHERE
        object_id = OBJECT_ID('dbo.LICH_SU_GUI_HOA_DON')
        AND name = 'IX_LICH_SU_GUI_HOA_DON'
)
CREATE INDEX IX_LICH_SU_GUI_HOA_DON ON dbo.LICH_SU_GUI_HOA_DON (don_hang_id, lan_gui_id DESC);

-- Định dạng phim. Chỉ suy ra từ lịch hiện có nếu tất cả phòng đều cùng định dạng.
IF NOT EXISTS (
    SELECT
        1
    FROM
        sys.indexes
    WHERE
        object_id = OBJECT_ID(N'dbo.LICH_SU_GUI_HOA_DON')
        AND name = N'IX_LICH_SU_GUI_HOA_DON_HANG_DOI'
)
CREATE INDEX IX_LICH_SU_GUI_HOA_DON_HANG_DOI ON dbo.LICH_SU_GUI_HOA_DON (trang_thai, lan_gui_id) INCLUDE (don_hang_id, cap_nhat_luc);

IF COL_LENGTH('dbo.PHIM', 'dinh_dang') IS NULL
ALTER TABLE dbo.PHIM
ADD dinh_dang VARCHAR(2) NULL;

IF NOT EXISTS (
    SELECT
        1
    FROM
        sys.check_constraints
    WHERE
        parent_object_id = OBJECT_ID(N'dbo.PHIM')
        AND name = N'CK_PHIM_DINH_DANG'
) EXEC (
    N'ALTER TABLE dbo.PHIM ADD CONSTRAINT CK_PHIM_DINH_DANG CHECK (dinh_dang IN (''2D'', ''3D''));'
);

EXEC (
    N'
        UPDATE p SET dinh_dang = observed.dinh_dang
        FROM dbo.PHIM p
        JOIN (
            SELECT s.phim_id, MIN(UPPER(LTRIM(RTRIM(r.loai_phong)))) AS dinh_dang
            FROM dbo.SUAT_CHIEU s JOIN dbo.PHONG_CHIEU r ON r.phong_id = s.phong_id
            WHERE s.trang_thai <> ''HUY''
            GROUP BY s.phim_id
            HAVING COUNT(DISTINCT UPPER(LTRIM(RTRIM(r.loai_phong)))) = 1
               AND MIN(UPPER(LTRIM(RTRIM(r.loai_phong)))) IN (''2D'', ''3D'')
        ) observed ON observed.phim_id = p.phim_id
        WHERE p.dinh_dang IS NULL;
    '
);

-- Thay ràng buộc cũ trong cùng giao dịch để phòng có lịch sử được lưu trữ.
IF EXISTS (
    SELECT 1 FROM sys.check_constraints
    WHERE parent_object_id = OBJECT_ID(N'dbo.PHONG_CHIEU')
      AND name = N'CK_PHONG_TRANG_THAI' AND CHARINDEX(N'DA_XOA', definition) = 0
)
    ALTER TABLE dbo.PHONG_CHIEU DROP CONSTRAINT CK_PHONG_TRANG_THAI;

-- Enum hiện hành; BONG được giữ như giá trị legacy của BAP, không đổi lịch sử.
DECLARE @QuyTac
TABLE (
    bang SYSNAME,
    cot SYSNAME,
    khoa SYSNAME,
    ten SYSNAME,
    gia_tri NVARCHAR(400)
);

INSERT INTO
    @QuyTac
VALUES
    (
        'NGUOI_DUNG',
        'vai_tro',
        'nguoi_dung_id',
        'CK_NGUOI_DUNG_VAI_TRO',
        N'''KHACH_HANG'',''NHAN_VIEN'',''QUAN_TRI'''
    ),
    (
        'NGUOI_DUNG',
        'trang_thai',
        'nguoi_dung_id',
        'CK_NGUOI_DUNG_TRANG_THAI',
        N'''HOAT_DONG'',''NGUNG_HOAT_DONG'''
    ),
    (
        'PHONG_CHIEU',
        'loai_phong',
        'phong_id',
        'CK_PHONG_LOAI',
        N'''2D'',''3D'''
    ),
    (
        'PHONG_CHIEU',
        'trang_thai',
        'phong_id',
        'CK_PHONG_TRANG_THAI',
        N'''HOAT_DONG'',''NGUNG_HOAT_DONG'',''DA_XOA'''
    ),
    (
        'GHE',
        'loai_ghe',
        'ghe_id',
        'CK_GHE_LOAI',
        N'''THUONG'',''VIP'',''COUPLE'''
    ),
    (
        'GHE',
        'trang_thai',
        'ghe_id',
        'CK_GHE_TRANG_THAI',
        N'''HOAT_DONG'',''NGUNG_HOAT_DONG'''
    ),
    (
        'PHIM',
        'trang_thai',
        'phim_id',
        'CK_PHIM_TRANG_THAI',
        N'''SAP_CHIEU'',''DANG_CHIEU'',''NGUNG_CHIEU'''
    ),
    (
        'PHIM',
        'phan_loai_do_tuoi',
        'phim_id',
        'CK_PHIM_DO_TUOI',
        N'''P'',''K'',''T13'',''T16'',''T18'',''C'''
    ),
    (
        'SAN_PHAM',
        'loai_san_pham',
        'san_pham_id',
        'CK_SAN_PHAM_LOAI',
        N'''BAP'',''BONG'',''NUOC'',''KHAC'''
    ),
    (
        'SAN_PHAM',
        'trang_thai',
        'san_pham_id',
        'CK_SAN_PHAM_TRANG_THAI',
        N'''HOAT_DONG'',''NGUNG_HOAT_DONG'''
    ),
    (
        'COMBO',
        'trang_thai',
        'combo_id',
        'CK_COMBO_TRANG_THAI',
        N'''HOAT_DONG'',''NGUNG_HOAT_DONG'''
    ),
    (
        'THANH_TOAN',
        'phuong_thuc',
        'thanh_toan_id',
        'CK_THANH_TOAN_PHUONG_THUC',
        N'''TIEN_MAT'',''CHUYEN_KHOAN'''
    );

DECLARE @bang SYSNAME,
@cot SYSNAME,
@khoa SYSNAME,
@ten SYSNAME,
@giaTri NVARCHAR(400),
@kiemTra NVARCHAR(MAX);

DECLARE quyTac CURSOR LOCAL FAST_FORWARD FOR
SELECT
    bang,
    cot,
    khoa,
    ten,
    gia_tri
FROM
    @QuyTac;

OPEN quyTac;

FETCH NEXT
FROM
    quyTac
INTO
    @bang,
    @cot,
    @khoa,
    @ten,
    @giaTri;

WHILE @@FETCH_STATUS = 0 BEGIN
SET
    @kiemTra = N'IF EXISTS(SELECT 1 FROM dbo.' + QUOTENAME(@bang) + N' WHERE ' + QUOTENAME(@cot) + N' NOT IN (' + @giaTri + N'))
          BEGIN SELECT ' + QUOTENAME(@khoa) + N',' + QUOTENAME(@cot) + N' FROM dbo.' + QUOTENAME(@bang) + N' WHERE ' + QUOTENAME(@cot) + N' NOT IN (' + @giaTri + N');
          THROW 50041,N''Du lieu enum cu khong hop le; khong tu dong sua du lieu.'',1; END;
          IF NOT EXISTS(SELECT 1 FROM sys.check_constraints WHERE parent_object_id=OBJECT_ID(N''dbo.' + @bang + N''') AND name=N''' + @ten + N''')
          ALTER TABLE dbo.' + QUOTENAME(@bang) + N' WITH CHECK ADD CONSTRAINT ' + QUOTENAME(@ten) + N' CHECK(' + QUOTENAME(@cot) + N' IN (' + @giaTri + N'));
          ALTER TABLE dbo.' + QUOTENAME(@bang) + N' WITH CHECK CHECK CONSTRAINT ' + QUOTENAME(@ten) + N';';

EXEC sys.sp_executesql @kiemTra;

FETCH NEXT
FROM
    quyTac
INTO
    @bang,
    @cot,
    @khoa,
    @ten,
    @giaTri;

END;

CLOSE quyTac;

DEALLOCATE quyTac;

RAISERROR (N'[6/7] Du lieu demo co ban', 10, 1)
WITH
    NOWAIT;

-- 6. Nạp dữ liệu demo cơ bản. Tài khoản mẫu chỉ dùng ở máy phát triển.
IF @TaoDuLieuDemo = 1 BEGIN EXEC (
    N'
    SET XACT_ABORT ON;
    BEGIN TRY
        BEGIN TRANSACTION;
    IF NOT EXISTS (
        SELECT
            1
        FROM
            PHIM
        WITH
            (UPDLOCK, HOLDLOCK)
        WHERE
            ten_phim = N''Dune: Hành tinh cát – Phần hai''
    )
    INSERT INTO
        PHIM (
            ten_phim,
            the_loai,
            thoi_luong_phut,
            phan_loai_do_tuoi,
            poster_url,
            trang_thai
        )
    VALUES
        (
            N''Dune: Hành tinh cát – Phần hai'',
            N''Khoa học viễn tưởng, Phiêu lưu'',
            166,
            N''T16'',
            N''/assets/images/movies/dune.jpg'',
            N''DANG_CHIEU''
        );
    IF NOT EXISTS (
        SELECT
            1
        FROM
            PHIM
        WITH
            (UPDLOCK, HOLDLOCK)
        WHERE
            ten_phim = N''Những mảnh ghép cảm xúc 2''
    )
    INSERT INTO
        PHIM (
            ten_phim,
            the_loai,
            thoi_luong_phut,
            phan_loai_do_tuoi,
            poster_url,
            trang_thai
        )
    VALUES
        (
            N''Những mảnh ghép cảm xúc 2'',
            N''Hoạt hình, Gia đình'',
            96,
            N''P'',
            N''/assets/images/movies/inside-out.jpg'',
            N''DANG_CHIEU''
        );
    IF NOT EXISTS (
        SELECT
            1
        FROM
            PHIM
        WITH
            (UPDLOCK, HOLDLOCK)
        WHERE
            ten_phim = N''Kung Fu Panda 4''
    )
    INSERT INTO
        PHIM (
            ten_phim,
            the_loai,
            thoi_luong_phut,
            phan_loai_do_tuoi,
            poster_url,
            trang_thai
        )
    VALUES
        (
            N''Kung Fu Panda 4'',
            N''Hoạt hình, Hành động'',
            94,
            N''P'',
            N''/assets/images/movies/kung-fu-panda.jpg'',
            N''DANG_CHIEU''
        );
    IF NOT EXISTS (
        SELECT
            1
        FROM
            PHIM
        WITH
            (UPDLOCK, HOLDLOCK)
        WHERE
            ten_phim = N''Godzilla x Kong: Đế chế mới''
    )
    INSERT INTO
        PHIM (
            ten_phim,
            the_loai,
            thoi_luong_phut,
            phan_loai_do_tuoi,
            poster_url,
            trang_thai
        )
    VALUES
        (
            N''Godzilla x Kong: Đế chế mới'',
            N''Hành động, Phiêu lưu'',
            115,
            N''T13'',
            N''/assets/images/movies/godzilla.jpg'',
            N''DANG_CHIEU''
        );
    IF NOT EXISTS (
        SELECT
            1
        FROM
            PHIM
        WITH
            (UPDLOCK, HOLDLOCK)
        WHERE
            ten_phim = N''Người Nhện: Du hành vũ trụ nhện''
    )
    INSERT INTO
        PHIM (
            ten_phim,
            the_loai,
            thoi_luong_phut,
            phan_loai_do_tuoi,
            poster_url,
            trang_thai
        )
    VALUES
        (
            N''Người Nhện: Du hành vũ trụ nhện'',
            N''Hoạt hình, Phiêu lưu'',
            140,
            N''T13'',
            N''/assets/images/movies/spider-man.jpg'',
            N''SAP_CHIEU''
        );
    IF NOT EXISTS (
        SELECT
            1
        FROM
            PHIM
        WITH
            (UPDLOCK, HOLDLOCK)
        WHERE
            ten_phim = N''Interstellar: Hố đen tử thần''
    )
    INSERT INTO
        PHIM (
            ten_phim,
            the_loai,
            thoi_luong_phut,
            phan_loai_do_tuoi,
            poster_url,
            trang_thai
        )
    VALUES
        (
            N''Interstellar: Hố đen tử thần'',
            N''Khoa học viễn tưởng'',
            169,
            N''T13'',
            N''/assets/images/movies/interstellar.jpg'',
            N''SAP_CHIEU''
        );
    IF NOT EXISTS (
        SELECT
            1
        FROM
            COMBO
        WITH
            (UPDLOCK, HOLDLOCK)
        WHERE
            ten_combo = N''Combo Một Mình Vui''
    )
    INSERT INTO
        COMBO (ten_combo, gia_ban, trang_thai)
    VALUES
        (N''Combo Một Mình Vui'', 59000, ''HOAT_DONG'');
    IF NOT EXISTS (
        SELECT
            1
        FROM
            COMBO
        WITH
            (UPDLOCK, HOLDLOCK)
        WHERE
            ten_combo = N''Combo Hẹn Hò''
    )
    INSERT INTO
        COMBO (ten_combo, gia_ban, trang_thai)
    VALUES
        (N''Combo Hẹn Hò'', 99000, ''HOAT_DONG'');
    COMMIT;
    END TRY BEGIN CATCH
        IF @@TRANCOUNT > 0 ROLLBACK;
    THROW;
    END CATCH;
    '
);

EXEC (
    N'
    SET XACT_ABORT ON;
    SET ANSI_NULLS ON;
    SET ANSI_PADDING ON;
    SET ANSI_WARNINGS ON;
    SET ARITHABORT ON;
    SET CONCAT_NULL_YIELDS_NULL ON;
    SET QUOTED_IDENTIFIER ON;
    SET NUMERIC_ROUNDABORT OFF;
    BEGIN TRY
        BEGIN TRANSACTION;
    DECLARE @soPhong INT = 1;
    DECLARE @phong BIGINT;
    WHILE @soPhong <= 8
    BEGIN
        DECLARE @tenPhong NVARCHAR(50) =
            N''Phòng '' + RIGHT(N''0'' + CONVERT(NVARCHAR(2), @soPhong), 2);
        IF NOT EXISTS (
            SELECT 1
            FROM PHONG_CHIEU WITH (UPDLOCK, HOLDLOCK)
            WHERE ten_phong = @tenPhong
        )
            INSERT INTO PHONG_CHIEU (ten_phong, loai_phong, trang_thai)
            VALUES (@tenPhong, N''2D'', ''HOAT_DONG'');
        SET @phong = NULL;
        SELECT @phong = phong_id FROM PHONG_CHIEU WHERE ten_phong = @tenPhong AND trang_thai = ''HOAT_DONG'';
        IF @phong IS NULL THROW 50011, N''Phòng chiếu đã ngừng hoạt động.'', 1;
    INSERT INTO
        GHE (phong_id, ma_ghe, loai_ghe, trang_thai)
    SELECT
        @phong,
        CONCAT(h.hang, s.so),
        CASE
            WHEN h.hang IN (''D'', ''E'', ''F'') THEN ''VIP''
            ELSE ''THUONG''
        END,
        ''HOAT_DONG''
    FROM
        (
            VALUES
                (''A''),
                (''B''),
                (''C''),
                (''D''),
                (''E''),
                (''F'')
        ) h (hang)
        CROSS JOIN (
            VALUES
                (1),
                (2),
                (3),
                (4),
                (5),
                (6),
                (7),
                (8),
                (9),
                (10)
        ) s (so)
    WHERE
        NOT EXISTS (
            SELECT
                1
            FROM
                GHE
            WITH
                (UPDLOCK, HOLDLOCK)
            WHERE
                phong_id = @phong
                AND ma_ghe = CONCAT(h.hang, s.so)
        );
        SET @soPhong += 1;
    END;
    SELECT @phong = phong_id FROM PHONG_CHIEU WHERE ten_phong = N''Phòng 01'';
    DECLARE @ngay DATETIME2(0) = DATEADD(
        DAY,
        1,
        CONVERT(
            DATE,
            SYSDATETIMEOFFSET() AT TIME ZONE ''SE Asia Standard Time''
        )
    );
    DECLARE @lich
    TABLE (ten_phim NVARCHAR(200), phut INT);
    INSERT INTO
        @lich
    VALUES
        (N''Dune: Hành tinh cát – Phần hai'', 600),
        (N''Những mảnh ghép cảm xúc 2'', 795),
        (N''Kung Fu Panda 4'', 990),
        (N''Godzilla x Kong: Đế chế mới'', 1185);
    IF EXISTS (
        SELECT
            1
        FROM
            @lich l
        WHERE
            NOT EXISTS (
                SELECT
                    1
                FROM
                    PHIM p
                WHERE
                    p.ten_phim = l.ten_phim
                    AND p.trang_thai = ''DANG_CHIEU''
            )
    ) THROW 50012,
    N''Thiếu phim đang chiếu; kiểm tra danh mục trước khi bổ sung suất.'',
    1;
    UPDATE p SET dinh_dang = UPPER(LTRIM(RTRIM(r.loai_phong)))
    FROM PHIM p JOIN @lich l ON l.ten_phim = p.ten_phim
    JOIN PHONG_CHIEU r ON r.phong_id = @phong
    WHERE p.dinh_dang IS NULL
      AND UPPER(LTRIM(RTRIM(r.loai_phong))) IN (''2D'', ''3D'')
      AND NOT EXISTS (SELECT 1 FROM SUAT_CHIEU s WHERE s.phim_id = p.phim_id AND s.trang_thai <> ''HUY'');
    INSERT INTO
        SUAT_CHIEU (
            phim_id,
            phong_id,
            bat_dau,
            ket_thuc,
            gia_co_ban,
            trang_thai
        )
    SELECT
        p.phim_id,
        @phong,
        t.bat_dau,
        DATEADD(MINUTE, p.thoi_luong_phut, t.bat_dau),
        75000,
        ''SAP_CHIEU''
    FROM
        @lich l
        JOIN PHIM p ON p.ten_phim = l.ten_phim
        AND p.trang_thai = ''DANG_CHIEU''
        JOIN PHONG_CHIEU r ON r.phong_id = @phong AND r.loai_phong = p.dinh_dang
        CROSS APPLY (
            SELECT
                DATEADD(MINUTE, l.phut, @ngay) bat_dau
        ) t
    WHERE
        NOT EXISTS (
            SELECT
                1
            FROM
                SUAT_CHIEU
            WITH
                (UPDLOCK, HOLDLOCK)
            WHERE
                phong_id = @phong
                AND trang_thai <> ''HUY''
                AND bat_dau < DATEADD(MINUTE, p.thoi_luong_phut + 15, t.bat_dau)
                AND ket_thuc > DATEADD(MINUTE, -15, t.bat_dau)
        );

    COMMIT;
    END TRY BEGIN CATCH
        IF @@TRANCOUNT > 0 ROLLBACK;
    THROW;
    END CATCH;
    '
);

EXEC (
    N'
    INSERT INTO
        NGUOI_DUNG (ho_ten, email, mat_khau_hash, vai_tro, trang_thai)
    SELECT
        x.ten,
        x.email,
        ''$2a$12$kn3UMtBfNnb0Fkv70s2Pkurd999oOUnnR9Fygd75VGMFhN2zCSrj6'',
        x.vai_tro,
        ''HOAT_DONG''
    FROM
        (
            VALUES
                (
                    N''Admin CineSnack'',
                    ''admin@cinesnack.local'',
                    ''QUAN_TRI''
                ),
                (
                    N''User CineSnack'',
                    ''user@cinesnack.local'',
                    ''KHACH_HANG''
                ),
                (
                    N''Staff CineSnack'',
                    ''staff@cinesnack.local'',
                    ''NHAN_VIEN''
                )
        ) x (ten, email, vai_tro)
    WHERE
        NOT EXISTS (
            SELECT
                1
            FROM
                NGUOI_DUNG
            WITH
                (UPDLOCK, HOLDLOCK)
            WHERE
                email = x.email
        );
    '
);

END;

RAISERROR (N'[7/7] Lich chieu demo mo rong', 10, 1)
WITH
    NOWAIT;

-- 7. Nạp thêm các suất chiếu demo.
IF @TaoLichDemoMoRong = 1 BEGIN EXEC sys.sp_executesql N'
    DECLARE @phong TABLE (id BIGINT PRIMARY KEY, dinh_dang VARCHAR(2) NOT NULL);
    INSERT INTO @phong
    SELECT phong_id, loai_phong FROM PHONG_CHIEU
    WHERE ten_phong IN (N''Phòng 01'', N''Phòng 02'', N''Phòng 03'', N''Phòng 04'',
                   N''Phòng 05'', N''Phòng 06'', N''Phòng 07'', N''Phòng 08'')
      AND trang_thai = ''HOAT_DONG'';
    IF (SELECT COUNT(*) FROM @phong) <> 8
    THROW 50030, N''Cần đủ 8 phòng đang hoạt động.'', 1;

    DECLARE @hienTai DATETIME2(0) = CONVERT(DATETIME2(0), SYSDATETIMEOFFSET() AT TIME ZONE ''SE Asia Standard Time'');
    DECLARE @homNay DATE = CONVERT(DATE, @hienTai);
    -- Phút kể từ 00:00: 600 = 10:00, 900 = 15:00, 1200 = 20:00.
    DECLARE @gio TABLE (phut INT);
    INSERT INTO @gio VALUES (600), (900), (1200);

    DECLARE @phim BIGINT, @phongChon BIGINT;
    DECLARE @batDau DATETIME2(0), @ketThuc DATETIME2(0);
    DECLARE @denNgay DATE = DATEADD(DAY, 30, @homNay);

    DECLARE @canTao TABLE (phim_id BIGINT, bat_dau DATETIME2(0), ket_thuc DATETIME2(0));
    ;WITH ngay AS (
        SELECT @homNay AS ngay_chieu
        UNION ALL
        SELECT DATEADD(DAY, 1, ngay_chieu) FROM ngay WHERE ngay_chieu < @denNgay
    )
    INSERT INTO @canTao
    SELECT p.phim_id, t.bat_dau, DATEADD(MINUTE, p.thoi_luong_phut, t.bat_dau)
    FROM ngay n CROSS JOIN PHIM p CROSS JOIN @gio g
    CROSS APPLY (VALUES (DATEADD(MINUTE, g.phut, CONVERT(DATETIME2(0), n.ngay_chieu)))) t(bat_dau)
    WHERE p.trang_thai = ''DANG_CHIEU''
      AND t.bat_dau > @hienTai
    OPTION (MAXRECURSION 0);

    DECLARE suatMoi CURSOR LOCAL FAST_FORWARD FOR
        SELECT phim_id, bat_dau, ket_thuc FROM @canTao ORDER BY bat_dau, phim_id;
    OPEN suatMoi;
    FETCH NEXT FROM suatMoi INTO @phim, @batDau, @ketThuc;
    WHILE @@FETCH_STATUS = 0
    BEGIN
        IF NOT EXISTS (
            SELECT 1
            FROM SUAT_CHIEU WITH (UPDLOCK, HOLDLOCK)
            WHERE phim_id = @phim AND bat_dau = @batDau AND trang_thai <> ''HUY''
        )
        BEGIN
            SET @phongChon = NULL;
            SELECT TOP (1) @phongChon = r.id FROM @phong r
            JOIN PHIM p ON p.phim_id = @phim AND p.dinh_dang = r.dinh_dang
            WHERE NOT EXISTS (
                SELECT 1 FROM SUAT_CHIEU s WITH (UPDLOCK, HOLDLOCK)
                WHERE s.phong_id = r.id AND s.trang_thai <> ''HUY''
                  AND s.bat_dau < DATEADD(MINUTE, 15, @ketThuc)
                  AND s.ket_thuc > DATEADD(MINUTE, -15, @batDau))
            ORDER BY NEWID();
            IF @phongChon IS NOT NULL
                INSERT INTO SUAT_CHIEU (phim_id, phong_id, bat_dau, ket_thuc, gia_co_ban, trang_thai)
                VALUES (@phim, @phongChon, @batDau, @ketThuc, 75000, ''SAP_CHIEU'');
        END;
        FETCH NEXT FROM suatMoi INTO @phim, @batDau, @ketThuc;
    END;
    CLOSE suatMoi;
    DEALLOCATE suatMoi;
    ';

END;

-- Hàng đợi khôi phục chỉ lưu hash token; không lưu liên kết chứa token gốc.
IF OBJECT_ID(N'dbo.YEU_CAU_KHOI_PHUC', N'U') IS NULL BEGIN
CREATE TABLE dbo.YEU_CAU_KHOI_PHUC (
    yeu_cau_id VARCHAR(36) NOT NULL CONSTRAINT PK_YEU_CAU_KHOI_PHUC PRIMARY KEY,
    loai VARCHAR(20) NOT NULL,
    email VARCHAR(254) NOT NULL,
    email_hash CHAR(64) NOT NULL,
    ip_hash CHAR(64) NOT NULL,
    nguoi_dung_id BIGINT NULL REFERENCES dbo.NGUOI_DUNG (nguoi_dung_id),
    don_hang_id BIGINT NULL REFERENCES dbo.DON_HANG (don_hang_id),
    tao_luc DATETIME2(0) NOT NULL,
    token_hash CHAR(64) NULL,
    het_han_luc DATETIME2(0) NULL,
    su_dung_luc DATETIME2(0) NULL,
    trang_thai_thu VARCHAR(10) NOT NULL CONSTRAINT DF_KHOI_PHUC_THU DEFAULT 'PENDING',
    gui_luc DATETIME2(0) NULL,
    CONSTRAINT CK_KHOI_PHUC_LOAI CHECK (loai IN ('MAT_KHAU', 'DON_KHACH')),
    CONSTRAINT CK_KHOI_PHUC_THU CHECK (
        trang_thai_thu IN ('PENDING', 'SENDING', 'SENT', 'FAILED', 'UNKNOWN')
    ),
    CONSTRAINT CK_KHOI_PHUC_TOKEN CHECK (
        (
            token_hash IS NULL
            AND het_han_luc IS NULL
        )
        OR (
            token_hash IS NOT NULL
            AND het_han_luc > tao_luc
        )
    ),
    CONSTRAINT CK_KHOI_PHUC_DOI_TUONG CHECK (
        (
            loai = 'MAT_KHAU'
            AND don_hang_id IS NULL
        )
        OR (
            loai = 'DON_KHACH'
            AND nguoi_dung_id IS NULL
        )
    )
);

END;

IF NOT EXISTS (
    SELECT
        1
    FROM
        sys.indexes
    WHERE
        object_id = OBJECT_ID(N'dbo.YEU_CAU_KHOI_PHUC')
        AND name = 'UX_KHOI_PHUC_TOKEN'
)
CREATE UNIQUE INDEX UX_KHOI_PHUC_TOKEN ON dbo.YEU_CAU_KHOI_PHUC (token_hash)
WHERE
    token_hash IS NOT NULL;

IF NOT EXISTS (
    SELECT
        1
    FROM
        sys.indexes
    WHERE
        object_id = OBJECT_ID(N'dbo.YEU_CAU_KHOI_PHUC')
        AND name = 'IX_KHOI_PHUC_IP'
)
CREATE INDEX IX_KHOI_PHUC_IP ON dbo.YEU_CAU_KHOI_PHUC (ip_hash, tao_luc);

IF NOT EXISTS (
    SELECT
        1
    FROM
        sys.indexes
    WHERE
        object_id = OBJECT_ID(N'dbo.YEU_CAU_KHOI_PHUC')
        AND name = 'IX_KHOI_PHUC_EMAIL'
)
CREATE INDEX IX_KHOI_PHUC_EMAIL ON dbo.YEU_CAU_KHOI_PHUC (email_hash, tao_luc);

IF NOT EXISTS (
    SELECT
        1
    FROM
        sys.indexes
    WHERE
        object_id = OBJECT_ID(N'dbo.YEU_CAU_KHOI_PHUC')
        AND name = 'IX_KHOI_PHUC_THU'
)
CREATE INDEX IX_KHOI_PHUC_THU ON dbo.YEU_CAU_KHOI_PHUC (trang_thai_thu, tao_luc);

IF COL_LENGTH(
    N'dbo.CHI_TIET_HOA_DON_BONG_NUOC',
    N'thanh_phan_luc_mua'
) IS NULL
ALTER TABLE dbo.CHI_TIET_HOA_DON_BONG_NUOC
ADD thanh_phan_luc_mua NVARCHAR(MAX) NULL;

IF NOT EXISTS (
    SELECT
        1
    FROM
        sys.check_constraints
    WHERE
        parent_object_id = OBJECT_ID(N'dbo.CHI_TIET_HOA_DON_BONG_NUOC')
        AND name = 'CK_BAP_SNAPSHOT_COMBO'
) EXEC (
    N'ALTER TABLE dbo.CHI_TIET_HOA_DON_BONG_NUOC WITH CHECK ADD CONSTRAINT CK_BAP_SNAPSHOT_COMBO CHECK(thanh_phan_luc_mua IS NULL OR ISJSON(thanh_phan_luc_mua)=1)'
);

IF COL_LENGTH(N'dbo.SUAT_CHIEU', N'suc_chua_luc_tao') IS NULL
ALTER TABLE dbo.SUAT_CHIEU
ADD suc_chua_luc_tao INT NULL;

IF NOT EXISTS (
    SELECT
        1
    FROM
        sys.check_constraints
    WHERE
        parent_object_id = OBJECT_ID(N'dbo.SUAT_CHIEU')
        AND name = 'CK_SUAT_SUC_CHUA'
) EXEC (
    N'ALTER TABLE dbo.SUAT_CHIEU WITH CHECK ADD CONSTRAINT CK_SUAT_SUC_CHUA CHECK(suc_chua_luc_tao IS NULL OR suc_chua_luc_tao>0)'
);

IF NOT EXISTS (
    SELECT 1 FROM sys.check_constraints
    WHERE parent_object_id = OBJECT_ID(N'dbo.HANG_THANH_VIEN') AND name = N'CK_HANG_TV_GIAM_TOI_DA_NGUYEN'
)
    EXEC sys.sp_executesql N'ALTER TABLE dbo.HANG_THANH_VIEN WITH CHECK ADD CONSTRAINT CK_HANG_TV_GIAM_TOI_DA_NGUYEN
        CHECK (giam_toi_da >= 0 AND giam_toi_da = FLOOR(giam_toi_da))';

IF NOT EXISTS (
    SELECT 1 FROM sys.check_constraints
    WHERE parent_object_id = OBJECT_ID(N'dbo.SAN_PHAM') AND name = N'CK_SAN_PHAM_GIA_HOP_LE'
)
    EXEC sys.sp_executesql N'ALTER TABLE dbo.SAN_PHAM WITH CHECK ADD CONSTRAINT CK_SAN_PHAM_GIA_HOP_LE
        CHECK (gia_ban >= 1 AND gia_ban = FLOOR(gia_ban))';

IF NOT EXISTS (
    SELECT 1 FROM sys.check_constraints
    WHERE parent_object_id = OBJECT_ID(N'dbo.COMBO') AND name = N'CK_COMBO_GIA_HOP_LE'
)
    EXEC sys.sp_executesql N'ALTER TABLE dbo.COMBO WITH CHECK ADD CONSTRAINT CK_COMBO_GIA_HOP_LE
        CHECK (gia_ban >= 1 AND gia_ban = FLOOR(gia_ban))';

IF NOT EXISTS (
    SELECT 1 FROM sys.check_constraints
    WHERE parent_object_id = OBJECT_ID(N'dbo.SUAT_CHIEU') AND name = N'CK_SUAT_GIA_VE_HOP_LE'
)
    EXEC sys.sp_executesql N'ALTER TABLE dbo.SUAT_CHIEU WITH CHECK ADD CONSTRAINT CK_SUAT_GIA_VE_HOP_LE
        CHECK (gia_co_ban >= 1 AND gia_co_ban = FLOOR(gia_co_ban)
        AND phu_thu_vip >= 0 AND phu_thu_vip = FLOOR(phu_thu_vip)
        AND gia_co_ban + phu_thu_vip <= 9999999999)';

IF NOT EXISTS (
    SELECT 1 FROM sys.check_constraints
    WHERE parent_object_id = OBJECT_ID(N'dbo.BANG_GIA_PHONG') AND name = N'CK_BANG_GIA_PHONG_DUONG'
)
    EXEC sys.sp_executesql N'ALTER TABLE dbo.BANG_GIA_PHONG WITH CHECK ADD CONSTRAINT CK_BANG_GIA_PHONG_DUONG
        CHECK (gia_thuong_ngay_thuong >= 1 AND gia_vip_ngay_thuong >= 1
        AND gia_thuong_cuoi_tuan >= 1 AND gia_vip_cuoi_tuan >= 1)';

COMMIT;

RAISERROR (
    N'HOAN TAT: Da cap nhat database CineSnack.',
    10,
    1
)
WITH
    NOWAIT;

END TRY BEGIN CATCH IF @@TRANCOUNT > 0 ROLLBACK;

SELECT
    ERROR_NUMBER() AS MaLoi,
    ERROR_LINE() AS DongLoi,
    ERROR_PROCEDURE() AS ThuTuc,
    ERROR_MESSAGE() AS NoiDungLoi;

THROW;

END CATCH;

USE CineSnack;

GO
SELECT
    *
FROM
    dbo.HANG_THANH_VIEN;

SELECT
    *
FROM
    dbo.THONG_BAO_DA_DOC;

SELECT
    *
FROM
    dbo.MA_GIAM_GIA;