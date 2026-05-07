package com.alice.cafe.dao;

import com.alice.cafe.database.DBConnection;
import com.alice.cafe.model.CongThuc;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CongThucDAO {

    // Lấy danh sách nguyên liệu của 1 MÓN
    public List<CongThuc> getBySanPham(String maSP) {
        return getByCondition("ma_san_pham = ?", maSP);
    }

    // Lấy danh sách nguyên liệu của 1 TOPPING
    public List<CongThuc> getByTopping(String maTopping) {
        return getByCondition("ma_topping = ?", maTopping);
    }

    // Hàm chung để query
    private List<CongThuc> getByCondition(String whereClause, String param) {
        List<CongThuc> list = new ArrayList<>();
        String sql = "SELECT ct.*, nl.ten_nguyen_lieu, nl.don_vi_tinh " +
                "FROM CONG_THUC ct " +
                "JOIN NGUYEN_LIEU nl ON ct.ma_nguyen_lieu = nl.ma_nguyen_lieu " +
                "WHERE " + whereClause;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, param);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                CongThuc ct = new CongThuc();
                ct.setMaCongThuc(rs.getInt("ma_cong_thuc"));
                ct.setMaSanPham(rs.getString("ma_san_pham"));
                ct.setMaTopping(rs.getString("ma_topping"));
                ct.setMaNguyenLieu(rs.getString("ma_nguyen_lieu"));
                ct.setTenNguyenLieu(rs.getString("ten_nguyen_lieu"));
                ct.setSoLuongCan(rs.getDouble("so_luong_can"));
                ct.setDonViTinh(rs.getString("don_vi_tinh"));
                list.add(ct);
            }
        } catch (Exception e) { e.printStackTrace(); }
        return list;
    }

    // Thêm công thức mới
    public boolean themCongThuc(String maSP, String maTopping, String maNL, double soLuong) {
        String sql = "INSERT INTO CONG_THUC (ma_san_pham, ma_topping, ma_nguyen_lieu, so_luong_can) VALUES (?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, maSP);
            ps.setString(2, maTopping);
            ps.setString(3, maNL);
            ps.setDouble(4, soLuong);

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Xóa công thức
    public boolean xoaCongThuc(int maCongThuc) {
        String sql = "DELETE FROM CONG_THUC WHERE ma_cong_thuc = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, maCongThuc);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { return false; }
    }

    // --- BỔ SUNG HÀM CẬP NHẬT CÔNG THỨC (FIX LỖI) ---
    public boolean capNhatCongThuc(CongThuc ct) {
        String sql = "UPDATE CONG_THUC SET so_luong_can = ? WHERE ma_cong_thuc = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setDouble(1, ct.getSoLuongCan());
            ps.setInt(2, ct.getMaCongThuc());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}