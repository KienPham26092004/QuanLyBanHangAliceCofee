package com.alice.cafe.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NguyenLieu {
    private String maNguyenLieu;
    private String tenNguyenLieu;
    private Double soLuongTon; // Dùng Double cho tiện tính toán
    private String donViTinh;
    private Double giaNhap;    // Đã thêm lại
}