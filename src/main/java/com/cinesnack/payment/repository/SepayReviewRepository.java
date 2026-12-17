package com.cinesnack.payment.repository;

import com.cinesnack.payment.service.SepayReviewService.KetQua;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Repository
public class SepayReviewRepository {
    public record ChiTiet(DongDoiSoat giaoDich, java.util.Map<String,Object> lienKet,
        java.util.Map<String,Object> webhook, List<java.util.Map<String,Object>> yeuCauHoan,
        List<java.util.Map<String,Object>> nhatKy) {}
    public record DongDoiSoat(String transactionId, String orderCode, BigDecimal amount,
        BigDecimal expectedAmount, BigDecimal difference, String reason, String receivedAt,
        String status, Long staffId, String processedAt, String note, String reference, BigDecimal refundAmount) {}
    private final JdbcTemplate truyVan;
    public SepayReviewRepository(JdbcTemplate truyVan) { this.truyVan = truyVan; }
    public java.util.Map<String,Object> layVaKhoa(long ma) {
        var ds=truyVan.queryForList("SELECT * FROM SEPAY_DOI_SOAT WITH (UPDLOCK,HOLDLOCK) WHERE sepay_id=?",ma);
        if(ds.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Không tìm thấy giao dịch đối soát.");
        return ds.get(0);
    }
    public ChiTiet chiTiet(long ma) {
        var ds=truyVan.query("SELECT * FROM SEPAY_DOI_SOAT WHERE sepay_id=?",(r,i)->new DongDoiSoat(
            r.getString("sepay_id"),r.getString("ma_don_hang"),r.getBigDecimal("so_tien_nhan"),r.getBigDecimal("tong_tien_don"),
            r.getBigDecimal("tong_tien_don")==null?null:r.getBigDecimal("so_tien_nhan").subtract(r.getBigDecimal("tong_tien_don")),
            r.getString("ly_do"),r.getString("nhan_luc"),r.getString("trang_thai_xu_ly"),r.getObject("nguoi_xu_ly_id",Long.class),
            r.getString("xu_ly_luc"),r.getString("ghi_chu"),r.getString("tham_chieu_hoan"),r.getBigDecimal("so_tien_hoan")),ma);
        if(ds.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Không tìm thấy giao dịch đối soát.");
        var giaoDich=ds.get(0);
        var lienKet=truyVan.queryForList("""
            SELECT d.don_hang_id,d.ma_don_hang,d.trang_thai,t.thanh_toan_id,t.nha_cung_cap,t.ma_giao_dich,t.so_tien,
                g.ma_tham_chieu,g.chung_tu_id,g.nguoi_xac_minh_id,CONVERT(VARCHAR(19),g.xac_minh_luc,120) xac_minh_luc
            FROM DON_HANG d LEFT JOIN THANH_TOAN t ON t.don_hang_id=d.don_hang_id AND t.trang_thai='THANH_CONG'
            LEFT JOIN GIAO_DICH_NGAN_HANG g ON g.thanh_toan_id=t.thanh_toan_id WHERE d.ma_don_hang=?
            """,giaoDich.orderCode());
        var bangChung=truyVan.queryForList("""
            SELECT sepay_id,ma_tham_chieu,tai_khoan_nhan,so_tien,noi_dung,bam_noi_dung,thanh_toan_id,
                CONVERT(VARCHAR(19),giao_dich_luc,120) giao_dich_luc,CONVERT(VARCHAR(19),nhan_luc,120) nhan_luc
            FROM SEPAY_GIAO_DICH WHERE sepay_id=?
            """,ma);
        var hoan=truyVan.queryForList("""
            SELECT y.yeu_cau_id,y.suat_chieu_id,y.gioi_han_so_tien,y.can_duyet_thu_cong,y.trang_thai
            FROM YEU_CAU_HOAN_TIEN y JOIN DON_HANG d ON d.don_hang_id=y.don_hang_id WHERE d.ma_don_hang=?
            """,giaoDich.orderCode());
        var nhatKy=truyVan.queryForList("""
            SELECT nguoi_thuc_hien_id,CONVERT(VARCHAR(19),thuc_hien_luc,120) thuc_hien_luc,hanh_dong,noi_dung
            FROM NHAT_KY_QUAN_TRI WHERE loai_doi_tuong='SEPAY_DOI_SOAT' AND ma_doi_tuong=? ORDER BY nhat_ky_id
            """,Long.toString(ma));
        return new ChiTiet(giaoDich,lienKet.isEmpty()?java.util.Map.of():lienKet.get(0),
            bangChung.isEmpty()?java.util.Map.of():bangChung.get(0),hoan,nhatKy);
    }
    public List<DongDoiSoat> danhSach(int page, int size, String q, String status, String reason) {
        return truyVan.query("""
            SELECT * FROM SEPAY_DOI_SOAT
            WHERE (CHARINDEX(?,ma_don_hang)>0 OR CHARINDEX(?,CONVERT(VARCHAR(20),sepay_id))>0 OR ?='')
              AND (?='' OR trang_thai_xu_ly=?) AND (?='' OR ly_do=?)
            ORDER BY nhan_luc DESC,sepay_id DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY
            """, (r,i) -> new DongDoiSoat(r.getString("sepay_id"),r.getString("ma_don_hang"),
            r.getBigDecimal("so_tien_nhan"),r.getBigDecimal("tong_tien_don"),
            r.getBigDecimal("tong_tien_don") == null ? null : r.getBigDecimal("so_tien_nhan").subtract(r.getBigDecimal("tong_tien_don")),
            r.getString("ly_do"),r.getString("nhan_luc"),r.getString("trang_thai_xu_ly"),
            r.getObject("nguoi_xu_ly_id",Long.class),r.getString("xu_ly_luc"),r.getString("ghi_chu"),
            r.getString("tham_chieu_hoan"),r.getBigDecimal("so_tien_hoan")), q,q,q,status,status,reason,reason,(long)page*size,size);
    }
    public void xuLy(long id, KetQua ketQua, long nguoiXuLy, LocalDateTime luc) {
        var ds = truyVan.queryForList("SELECT * FROM SEPAY_DOI_SOAT WITH (UPDLOCK,HOLDLOCK) WHERE sepay_id=?",id);
        if (ds.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy giao dịch đối soát");
        var dong = ds.get(0);
        if (!"CHO_XU_LY".equals(dong.get("trang_thai_xu_ly"))) {
            // Retry cùng kết quả không tạo lần hoàn thứ hai; khác kết quả là conflict.
            BigDecimal daHoan = (BigDecimal) dong.get("so_tien_hoan");
            if (ketQua.status().equals(dong.get("trang_thai_xu_ly"))
                && ketQua.note().trim().equals(dong.get("ghi_chu"))
                && java.util.Objects.equals(ketQua.reference() == null ? null : ketQua.reference().trim(), dong.get("tham_chieu_hoan"))
                && java.util.Objects.equals(ketQua.evidenceId(),dong.get("chung_tu_id"))
                && (daHoan == null ? ketQua.amount() == null : ketQua.amount() != null && daHoan.compareTo(ketQua.amount()) == 0)) return;
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Giao dịch đã được xử lý; hãy tải lại danh sách");
        }
        if (ketQua.amount() != null && ketQua.amount().compareTo((BigDecimal)dong.get("so_tien_nhan")) > 0)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Khoản hoàn không được vượt số tiền đã nhận");
        truyVan.update("""
            UPDATE SEPAY_DOI_SOAT SET trang_thai_xu_ly=?,nguoi_xu_ly_id=?,xu_ly_luc=?,ghi_chu=?,tham_chieu_hoan=?,so_tien_hoan=?,chung_tu_id=?
            WHERE sepay_id=? AND trang_thai_xu_ly='CHO_XU_LY'
            """,ketQua.status(),nguoiXuLy,luc,ketQua.note().trim(),ketQua.reference()==null?null:ketQua.reference().trim(),ketQua.amount(),ketQua.evidenceId(),id);
        new com.cinesnack.common.repository.KhoNhatKyQuanTri(truyVan).ghi(nguoiXuLy,luc,
            "CHOT_DOI_SOAT","SEPAY_DOI_SOAT",Long.toString(id),
            "Kết quả "+ketQua.status()+"; "+ketQua.note().trim());
    }
}
