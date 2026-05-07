package com.alice.cafe.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
public class HoaDon {
    private String maHoaDon;
    private LocalDateTime ngayTao;
    private double tongTien;
    private double giamGia;
    private double thucThu;
    private String tenNhanVien;
    private String tenKhach;
    private String trangThai;
    private String sdtKhach;

    // --- THÊM DÒNG NÀY ---
    private String maBan;
    private String maVoucher;

    // Cập nhật Constructor để nhận thêm maBan
    public HoaDon(String maHoaDon, LocalDateTime ngayTao, double tongTien, double giamGia, String tenNhanVien, String tenKhach, String trangThai, String maBan, String maVoucher) {
        this.maHoaDon = maHoaDon;
        this.ngayTao = ngayTao;
        this.tongTien = tongTien;
        this.giamGia = giamGia;
        this.thucThu = tongTien - giamGia;
        this.tenNhanVien = tenNhanVien;
        this.tenKhach = (tenKhach == null || tenKhach.trim().isEmpty()) ? "Khách lẻ" : tenKhach;
        this.trangThai = (trangThai == null) ? "Hoàn thành" : trangThai;

        // --- THÊM DÒNG NÀY ---
        this.maBan = maBan;
        this.maVoucher = maVoucher;
    }
}