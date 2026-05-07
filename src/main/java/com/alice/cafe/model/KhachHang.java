package com.alice.cafe.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class KhachHang {
    private String sdt;            // Khóa chính
    private String tenKhachHang;
    private Integer diemTichLuy;
}