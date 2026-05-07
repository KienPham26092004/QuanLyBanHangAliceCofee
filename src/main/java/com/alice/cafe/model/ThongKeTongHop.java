package com.alice.cafe.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ThongKeTongHop {
    private double tongDoanhThu;
    private int tongSoDon;
    private double tongGiamGia;
    private double tongChiNhap;
}