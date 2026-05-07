package com.alice.cafe.utils;

import com.alice.cafe.database.DBConnection;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

public class IDGenerator {
    public static String taoMaMoi(String tenBang, String tienTo, String tenCotKhoaChinh) {
        String sql = "SELECT " + tenCotKhoaChinh + " FROM " + tenBang + " ORDER BY " + tenCotKhoaChinh + " DESC LIMIT 1";
        try (Connection conn = DBConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            if (rs.next()) {
                String maCu = rs.getString(1); // VD: HD04
                // Cắt bỏ tiền tố, lấy số
                String soDuoi = maCu.substring(tienTo.length());
                int soMoi = Integer.parseInt(soDuoi) + 1;
                return String.format("%s%02d", tienTo, soMoi); // Nếu số < 10 thì thêm số 0 đằng trước
            }
        } catch (Exception e) {}
        return tienTo + "01";
    }
}