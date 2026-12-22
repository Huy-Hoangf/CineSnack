ALTER TABLE cinesnack.suat_chieu
ADD COLUMN IF NOT EXISTS gia_couple numeric(12,2)
CHECK (gia_couple BETWEEN 2 AND 9999999999 AND gia_couple = floor(gia_couple));
