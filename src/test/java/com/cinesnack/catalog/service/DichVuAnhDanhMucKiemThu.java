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
