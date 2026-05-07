package com.alice.cafe.dao;

import com.alice.cafe.database.DBConnection;
import com.alice.cafe.model.LichSuNhap;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class LichSuNhapDAO {

    // Hàm thêm (đã có từ trước)
    public boolean add(LichSuNhap ls) {
        String sql = "INSERT INTO LICH_SU_NHAP (ma_nguyen_lieu, ten_nguyen_lieu, so_luong_nhap, don_vi_tinh, tong_tien_nhap, ngay_nhap) VALUES (?, ?, ?, ?, ?, NOW())";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, ls.getMaNguyenLieu());
            ps.setString(2, ls.getTenNguyenLieu());
            ps.setDouble(3, ls.getSoLuongNhap());
            ps.setString(4, ls.getDonViTinh());
            ps.setDouble(5, ls.getTongTienNhap());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    // --- THÊM HÀM NÀY: Lấy toàn bộ lịch sử ---
    public List<LichSuNhap> getAll() {
        List<LichSuNhap> list = new ArrayList<>();
        String sql = "SELECT * FROM LICH_SU_NHAP ORDER BY ngay_nhap DESC"; // Mới nhất lên đầu
        try (Connection conn = DBConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new LichSuNhap(
                        rs.getInt("id"),
                        rs.getString("ma_nguyen_lieu"),
                        rs.getString("ten_nguyen_lieu"),
                        rs.getDouble("so_luong_nhap"),
                        rs.getString("don_vi_tinh"),
                        rs.getDouble("tong_tien_nhap"),
                        rs.getTimestamp("ngay_nhap")
                ));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    // --- THÊM HÀM NÀY: Xóa lịch sử ---
    public boolean delete(int id) {
        String sql = "DELETE FROM LICH_SU_NHAP WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }
}