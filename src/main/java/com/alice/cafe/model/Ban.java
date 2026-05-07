package com.alice.cafe.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Ban {
    private String maBan;     // Khớp với ma_ban
    private String tenBan;  // Khớp với ten_ban
    private String trangThai; // Khớp với trang_thai
}