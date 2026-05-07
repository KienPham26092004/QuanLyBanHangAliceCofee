package com.alice.cafe.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.sql.Timestamp;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LichSuNhap {
    private int id;
    private String maNguyenLieu;
    private String tenNguyenLieu;
    private Double soLuongNhap;
    private String donViTinh;
    private Double tongTienNhap;
    private Timestamp ngayNhap;

    // Constructor dùng để thêm mới (không cần ID và Ngày vì DB tự sinh)
    public LichSuNhap(String maNguyenLieu, String tenNguyenLieu, Double soLuongNhap, String donViTinh, Double tongTienNhap) {
        this.maNguyenLieu = maNguyenLieu;
        this.tenNguyenLieu = tenNguyenLieu;
        this.soLuongNhap = soLuongNhap;
        this.donViTinh = donViTinh;
        this.tongTienNhap = tongTienNhap;
    }
}