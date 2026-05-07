package com.alice.cafe.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CongThuc {
    private int maCongThuc;
    private String maSanPham;
    private String maTopping;    // <-- Mới thêm cái này
    private String maNguyenLieu;
    private Double soLuongCan;   // <-- Đổi Float thành Double cho chuẩn

    // Các trường phụ để hiển thị lên bảng (JOIN bảng)
    private String tenNguyenLieu;
    private String donViTinh;
}