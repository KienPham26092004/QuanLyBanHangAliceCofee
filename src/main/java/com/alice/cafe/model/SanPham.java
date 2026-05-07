package com.alice.cafe.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SanPham {
    private String maSanPham;
    private String tenSanPham;

    // --- ĐÃ SỬA: Đổi giaGoc -> donGia để khớp với Controller ---
    private Double donGia;

    private String hinhAnh;
    private String maDanhMuc;
    private String tenDanhMuc; // Biến phụ

    // Constructor đầy đủ
    public SanPham(String maSanPham, String tenSanPham, Double donGia, String hinhAnh, String maDanhMuc) {
        this.maSanPham = maSanPham;
        this.tenSanPham = tenSanPham;
        this.donGia = donGia; // Sửa ở đây
        this.hinhAnh = hinhAnh;
        this.maDanhMuc = maDanhMuc;
    }
}