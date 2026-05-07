package com.alice.cafe.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DanhMuc {
    private String maDanhMuc;    // ma_danh_muc
    private String tenDanhMuc; // ten_danh_muc

    // Ghi đè toString để khi đưa vào ComboBox nó hiện cái Tên chứ không hiện cái mã
    @Override
    public String toString() {
        return tenDanhMuc;
    }
}