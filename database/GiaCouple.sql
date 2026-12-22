IF COL_LENGTH('dbo.SUAT_CHIEU', 'gia_couple') IS NULL
    ALTER TABLE dbo.SUAT_CHIEU ADD gia_couple DECIMAL(12,2) NULL CHECK (gia_couple BETWEEN 2 AND 9999999999 AND gia_couple = FLOOR(gia_couple));
