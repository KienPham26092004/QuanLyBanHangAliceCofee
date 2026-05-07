package com.alice.cafe.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class NhanVien {
    private String maNhanVien;
    private String hoTen;
    private String tenDangNhap;
    private String matKhau;
    private String chucVu;
    private String duLieuKhuonMat;
    private boolean trangThai;

    // ============== THÊM CÁC TRƯỜNG MỚI ==============
    private String gioiTinh;        // Nam, Nữ, Khác
    private String soDienThoai;     // Số điện thoại
    private LocalDate ngaySinh;     // Ngày sinh

}