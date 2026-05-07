package com.alice.cafe.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Data
@NoArgsConstructor
public class GioHangItem {
    private String maSanPham;
    private String tenSanPham;
    private int soLuong;
    private double donGia;      // Giá gốc sản phẩm
    private String size;        // Kích cỡ (M, L)

    // Các biến giá phụ thu
    private double giaSize;     // Giá cộng thêm do size (VD: Size L +5000)
    private double giaTopping;  // Tổng giá topping (cho 1 ly)

    // Biến lưu đường dẫn ảnh (để hiển thị chi tiết)
    private String hinhAnh;

    private double thanhTien;   // Tổng tiền = (Đơn giá + Size + Topping) * SL

    // Danh sách topping đi kèm
    private List<Topping> dsTopping = new ArrayList<>();

    // --- 1. HÀM TÍNH TOÁN LẠI THÀNH TIỀN ---
    public void tinhThanhTien() {
        // Tính tổng tiền topping
        double tongTienTopping = 0;
        if (dsTopping != null) {
            for (Topping t : dsTopping) {
                tongTienTopping += t.getGiaTopping();
            }
        }
        this.giaTopping = tongTienTopping; // Cập nhật biến giaTopping

        // Công thức: (Giá gốc + Giá Size + Giá Topping) * Số lượng
        this.thanhTien = (this.donGia + this.giaSize + this.giaTopping) * this.soLuong;
    }

    // --- 2. HÀM MÀ BẠN ĐANG BỊ THIẾU (HIỂN THỊ TÊN ĐẦY ĐỦ) ---
    // VD: Trà Sữa (L) + Trân châu, Thạch
    public String getTenDayDu() {
        String tenHienThi = tenSanPham;

        // Thêm thông tin Size
        if (size != null && !size.isEmpty()) {
            tenHienThi += " (" + size + ")";
        }

        // Thêm thông tin Topping
        if (dsTopping != null && !dsTopping.isEmpty()) {
            String listTenTopping = dsTopping.stream()
                    .map(Topping::getTenTopping)
                    .collect(Collectors.joining(", "));
            tenHienThi += " + " + listTenTopping;
        }

        return tenHienThi;
    }

    // --- 3. HÀM PHỤ TRỢ: LẤY CHUỖI TOPPING (Dùng cho HoaDonController) ---
    public String getToppingString() {
        if (dsTopping == null || dsTopping.isEmpty()) return "";
        return dsTopping.stream()
                .map(Topping::getTenTopping)
                .collect(Collectors.joining(", "));
    }
}