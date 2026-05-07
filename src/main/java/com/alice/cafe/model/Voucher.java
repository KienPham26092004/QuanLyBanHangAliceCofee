package com.alice.cafe.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Voucher {
    private String maVoucher;
    private String tenVoucher;
    private String loaiVoucher;      // "Phần trăm" hoặc "Số tiền"
    private double giaTriGiam;
    private double giaTriDonToiThieu;
    private Double giamToiDa;        // Có thể null nếu là giảm tiền thẳng
    private LocalDateTime ngayKetThuc;
    private int soLuong;
    private int daDung;
    private boolean trangThai;       // true: còn hạn, false: hết hạn/ngừng
}