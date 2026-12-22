CREATE TABLE cinesnack.poster_phim (
    ma uuid PRIMARY KEY,
    noi_dung bytea NOT NULL CHECK (octet_length(noi_dung) BETWEEN 1 AND 5242880)
);
