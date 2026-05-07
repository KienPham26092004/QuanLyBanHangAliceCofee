package com.alice.cafe.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.sql.Timestamp;
import java.sql.Date;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class DiemDanh {
    private String maDiemDanh;
    private String maNhanVien;
    private String hoTenNV;
    private Date ngayLamViec;
    private Timestamp gioVao;
    private Timestamp gioRa;
    private String ghiChu;
    private String hinhAnhCheckin;
    private String hinhAnhCheckout;

    public double getSoGioLam() {
        if (gioVao != null && gioRa != null) {
            long diff = gioRa.getTime() - gioVao.getTime();
            return diff / (1000.0 * 60 * 60); // Đổi ra giờ
        }
        return 0;
    }
}