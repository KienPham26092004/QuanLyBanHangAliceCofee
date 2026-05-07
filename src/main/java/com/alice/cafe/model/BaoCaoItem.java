package com.alice.cafe.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BaoCaoItem {
    // --- PHẦN 1: DÙNG CHO BẢNG CHI TIẾT HÓA ĐƠN ---
    private String maHD;
    private LocalDateTime ngayTao;
    private String tenNhanVien; // Dùng chung cho cả 2 bảng
    private String tenBan;
    private double tongTien;
    private double giamGia;
    private double thucThu;

    // --- PHẦN 2: THÊM VÀO ĐỂ DÙNG CHO THỐNG KÊ NHÂN VIÊN ---
    // (Khi dùng cho bảng Hóa đơn thì mấy cái này null/0 kệ nó)
    private String maNhanVien;
    private int soNgayCong;     // Lấy từ bảng DIEM_DANH
    private double tongGioLam;  // Lấy từ bảng DIEM_DANH
    private int tongDonBan;     // Đếm số hóa đơn
    // Doanh thu nhân viên thì dùng lại biến "thucThu" ở trên cũng được,
    // hoặc tạo biến riêng để tránh nhầm lẫn:
    private double doanhThuCaNhan;
}