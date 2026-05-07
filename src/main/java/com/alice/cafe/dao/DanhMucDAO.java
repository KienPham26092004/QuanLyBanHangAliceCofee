package com.alice.cafe.dao;

import com.alice.cafe.database.DBConnection;
import com.alice.cafe.model.DanhMuc;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DanhMucDAO {

    // 1. Hàm tự động sinh mã DM01, DM02...
    private String generateNextID() {
        String sql = "SELECT ma_danh_muc FROM DANH_MUC ORDER BY ma_danh_muc DESC LIMIT 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                String lastID = rs.getString("ma_danh_muc"); // Lấy ví dụ "DM05"
                // Cắt bỏ "DM", lấy phần số "05" rồi tăng lên 1
                int number = Integer.parseInt(lastID.substring(2)) + 1;
                // Trả về định dạng DM + 2 chữ số
                return String.format("DM%02d", number);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return "DM01"; // Nếu bảng trống thì bắt đầu từ DM01
    }

    public List<DanhMuc> getAllDanhMuc() {
        List<DanhMuc> list = new ArrayList<>();
        // Nên thêm ORDER BY để danh sách hiện ra thứ tự đẹp
        String sql = "SELECT * FROM DANH_MUC ORDER BY ma_danh_muc";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                // Đã đổi sang rs.getString cho mã
                list.add(new DanhMuc(rs.getString("ma_danh_muc"), rs.getString("ten_danh_muc")));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public boolean insert(String ten) {
        // Thêm cột ma_danh_muc vào câu lệnh INSERT
        String sql = "INSERT INTO DANH_MUC (ma_danh_muc, ten_danh_muc) VALUES (?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, generateNextID()); // Tự chèn mã DMxx
            ps.setString(2, ten);

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Sửa tham số ma thành String và dùng ps.setString
    public boolean update(String ma, String ten) {
        String sql = "UPDATE DANH_MUC SET ten_danh_muc = ? WHERE ma_danh_muc = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, ten);
            ps.setString(2, ma); // ĐỔI TỪ setInt SANG setString
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Sửa tham số ma thành String và dùng ps.setString
    public boolean delete(String ma) {
        String sql = "DELETE FROM DANH_MUC WHERE ma_danh_muc = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, ma); // ĐỔI TỪ setInt SANG setString
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}