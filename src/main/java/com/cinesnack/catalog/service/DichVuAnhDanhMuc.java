package com.cinesnack.catalog.service;

import com.cinesnack.catalog.repository.KhoPoster;
import org.springframework.beans.factory.annotation.Autowired;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import javax.imageio.*;
import javax.imageio.stream.ImageInputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DichVuAnhDanhMuc {

    private static final Logger boGhiLog = LoggerFactory.getLogger(DichVuAnhDanhMuc.class);
    private static final long MAX_BYTES = 5L * 1024 * 1024;
    private final Path directory;

    private KhoPoster khoPoster;

    @Autowired(required = false)
    void dungKhoPoster(KhoPoster khoPoster) {
        this.khoPoster = khoPoster;
    }

    public DichVuAnhDanhMuc() {
        this(Path.of("uploads", "posters"));
    }

    DichVuAnhDanhMuc(Path directory) {
        this.directory = directory.toAbsolutePath().normalize();
    }

    public String luu(MultipartFile tep) {
        if (tep.isEmpty() || tep.getSize() > MAX_BYTES) throw loiDuLieu(
            "Ảnh phải có dung lượng tối đa 5 MB."
        );
        BufferedImage anh = doc(tep);
        if (khoPoster != null) {
            UUID ma = UUID.randomUUID();
            try (var output = new ByteArrayOutputStream()) {
                if (!ImageIO.write(anh, "png", output)) throw new IOException("PNG writer unavailable");
                if (output.size() > MAX_BYTES) throw loiDuLieu("Ảnh PNG sau chuyển đổi vượt quá 5 MB.");
                khoPoster.luu(ma, output.toByteArray());
                return "/posters/" + ma + ".png";
            } catch (IOException ex) {
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Không thể lưu ảnh poster.", ex);
            }
        }
        Path destination = directory.resolve(UUID.randomUUID() + ".png");
        try {
            Files.createDirectories(directory);
            try (
                OutputStream output = Files.newOutputStream(
                    destination,
                    StandardOpenOption.CREATE_NEW
                )
            ) {
                if (!ImageIO.write(anh, "png", output)) throw new IOException(
                    "PNG writer unavailable"
                );
            }
            return "/posters/" + destination.getFileName();
        } catch (IOException ex) {
            try {
                Files.deleteIfExists(destination);
            } catch (IOException cleanup) {
                boGhiLog.error("Không thể xóa ảnh chưa lưu", cleanup);
            }
            throw new ResponseStatusException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Không thể lưu ảnh poster.",
                ex
            );
        }
    }

    public void xoaAnhMoi(String duongDan) {
        // Khi lưu chung giao dịch với phim, PostgreSQL đã hoàn tác ảnh.
        if (khoPoster != null) return;
        if (!duongDan.matches("/posters/[0-9a-f-]{36}\\.png")) return;
        try {
            Files.deleteIfExists(directory.resolve(duongDan.substring("/posters/".length())));
        } catch (IOException ex) {
            boGhiLog.error("Không thể xóa poster khi giao dịch thất bại: {}", duongDan, ex);
        }
    }

    private BufferedImage doc(MultipartFile tep) {
        try (
            InputStream input = tep.getInputStream();
            ImageInputStream stream = ImageIO.createImageInputStream(input)
        ) {
            if (stream == null) throw loiDuLieu("Ảnh không hợp lệ.");
            Iterator<ImageReader> readers = ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) throw loiDuLieu("Chỉ hỗ trợ ảnh JPG hoặc PNG hợp lệ.");
            ImageReader reader = readers.next();
            try {
                String dinhDang = reader.getFormatName().toLowerCase(Locale.ROOT);
                if (!dinhDang.equals("jpeg") && !dinhDang.equals("png")) throw loiDuLieu(
                    "Chỉ hỗ trợ ảnh JPG hoặc PNG."
                );
                reader.setInput(stream, true, true);
                int width = reader.getWidth(0),
                    height = reader.getHeight(0);
                if (width <= 0 || height <= 0 || width > 4000 || height > 4000) throw loiDuLieu(
                    "Kích thước ảnh tối đa là 4000 × 4000 pixel."
                );
                BufferedImage anh = reader.read(0);
                if (anh == null) throw loiDuLieu("Ảnh không hợp lệ.");
                return anh;
            } finally {
                reader.dispose();
            }
        } catch (IOException ex) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Ảnh không hợp lệ hoặc bị lỗi.",
                ex
            );
        }
    }

    private ResponseStatusException loiDuLieu(String thongDiep) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, thongDiep);
    }
}
