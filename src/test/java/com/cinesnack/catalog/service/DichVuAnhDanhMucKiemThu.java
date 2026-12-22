package com.cinesnack.catalog.service;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

class DichVuAnhDanhMucKiemThu {

    @TempDir
    Path directory;

    @Test
    void luuAnhPngVaXoaSauHoanTac() throws Exception {
        var output = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(3, 3, BufferedImage.TYPE_INT_RGB), "png", output);
        var dichVu = new DichVuAnhDanhMuc(directory);
        var tep = new MockMultipartFile("poster", "fake.jpg", "image/jpeg", output.toByteArray());
        String duongDan = dichVu.luu(tep);
        Path stored = directory.resolve(duongDan.substring("/posters/".length()));
        assertTrue(Files.isRegularFile(stored));
        assertNotNull(ImageIO.read(stored.toFile()));
        dichVu.xoaAnhMoi(duongDan);
        assertFalse(Files.exists(stored));
    }

    @Test
    void docLaiPosterSauKhiTaoLaiDichVu() throws Exception {
        var db = new org.springframework.jdbc.core.JdbcTemplate(
            new org.springframework.jdbc.datasource.DriverManagerDataSource(
                "jdbc:h2:mem:" + java.util.UUID.randomUUID() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", ""));
        db.execute("CREATE TABLE poster_phim (ma UUID PRIMARY KEY, noi_dung BYTEA NOT NULL)");
        var service = new DichVuAnhDanhMuc(directory);
        service.dungKhoPoster(new com.cinesnack.catalog.repository.KhoPoster(db));
        var png = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(3, 4, BufferedImage.TYPE_INT_RGB), "png", png);
        var path = service.luu(new MockMultipartFile("poster", "test.png", "image/png", png.toByteArray()));
        var id = java.util.UUID.fromString(path.substring("/posters/".length(),path.length()-4));
        var controller = new com.cinesnack.catalog.controller.DieuKhienPoster(
            new com.cinesnack.catalog.repository.KhoPoster(db));
        var anh = ImageIO.read(new java.io.ByteArrayInputStream(controller.doc(id).getBody()));
        assertEquals(4, anh.getHeight());
        assertFalse(Files.exists(directory.resolve(id + ".png")));
        assertEquals(404, controller.doc(java.util.UUID.randomUUID()).getStatusCode().value());
    }

    @Test
    void tuChoiAnhGiaMao() {
        var dichVu = new DichVuAnhDanhMuc(directory);
        var tep = new MockMultipartFile("poster", "x.png", "image/png", "not an image".getBytes());
        assertEquals(
            400,
            assertThrows(ResponseStatusException.class, () -> dichVu.luu(tep))
                .getStatusCode()
                .value()
        );
    }
}
