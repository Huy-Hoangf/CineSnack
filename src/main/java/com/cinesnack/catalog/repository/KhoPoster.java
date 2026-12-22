package com.cinesnack.catalog.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@Profile("prod")
public class KhoPoster {
    private final JdbcTemplate sql;

    public KhoPoster(JdbcTemplate sql) {
        this.sql = sql;
    }

    public void luu(UUID ma, byte[] png) {
        sql.update("INSERT INTO poster_phim(ma, noi_dung) VALUES (?,?)", ma, png);
    }

    public Optional<byte[]> doc(UUID ma) {
        return sql.query("SELECT noi_dung FROM poster_phim WHERE ma=?",
            (dong, i) -> dong.getBytes(1), ma).stream().findFirst();
    }
}
