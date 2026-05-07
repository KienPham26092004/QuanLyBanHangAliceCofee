package com.alice.cafe.dao;

import com.alice.cafe.database.DBConnection;
import com.alice.cafe.model.KhachHang;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class KhachHangDAO {

    public List<KhachHang> getAll() {
        List<KhachHang> list = new ArrayList<>();
        String sql = "SELECT * FROM KHACH_HANG ORDER BY diem_tich_luy DESC";
        try (Connection conn = DBConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new KhachHang(
                        rs.getString("sdt"),
                        rs.getString("ten_khach_hang"),
                        rs.getInt("diem_tich_luy")
                ));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public List<KhachHang> search(String keyword) {
        List<KhachHang> list = new ArrayList<>();
        String sql = "SELECT * FROM KHACH_HANG WHERE sdt LIKE ? OR ten_khach_hang LIKE ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            String key = "%" + keyword + "%";
            ps.setString(1, key);
            ps.setString(2, key);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new KhachHang(
                        rs.getString("sdt"),
                        rs.getString("ten_khach_hang"),
                        rs.getInt("diem_tich_luy")
                ));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public boolean insert(KhachHang kh) {
        String sql = "INSERT INTO KHACH_HANG (sdt, ten_khach_hang, diem_tich_luy) VALUES (?, ?, 0)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, kh.getSdt());
            ps.setString(2, kh.getTenKhachHang());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { return false; }
    }

    public boolean add(KhachHang kh) {
        String sql = "INSERT INTO KHACH_HANG (sdt, ten_khach_hang, diem_tich_luy) VALUES (?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, kh.getSdt());
            ps.setString(2, kh.getTenKhachHang());
            ps.setInt(3, kh.getDiemTichLuy());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean update(KhachHang kh) {
        String sql = "UPDATE KHACH_HANG SET ten_khach_hang=? WHERE sdt=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, kh.getTenKhachHang());
            ps.setString(2, kh.getSdt());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { return false; }
    }

    public boolean delete(String sdt) {
        String sql = "DELETE FROM KHACH_HANG WHERE sdt=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sdt);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { return false; }
    }

    public boolean exists(String sdt) {
        String sql = "SELECT 1 FROM KHACH_HANG WHERE sdt = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sdt);
            ResultSet rs = ps.executeQuery();
            return rs.next();
        } catch (SQLException e) { return false; }
    }

    public KhachHang getBySDT(String sdtInput) {
        String sql = "SELECT * FROM KHACH_HANG WHERE sdt = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sdtInput);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return new KhachHang(
                        rs.getString("sdt"),
                        rs.getString("ten_khach_hang"),
                        rs.getInt("diem_tich_luy")
                );
            }
        } catch (Exception e) { e.printStackTrace(); }
        return null;
    }

    public void addPoint(String sdt, int diemCong) {
        String sql = "UPDATE KHACH_HANG SET diem_tich_luy = diem_tich_luy + ? WHERE sdt = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, diemCong);
            ps.setString(2, sdt);
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public void updateDiem(String sdt, int diemMoi) {
        String sql = "UPDATE KHACH_HANG SET diem_tich_luy = ? WHERE sdt = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, diemMoi);
            ps.setString(2, sdt);
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    /**
     * Tích điểm theo số tiền đơn hàng.
     * Công thức: 10,000đ = 1 điểm (làm tròn xuống)
     * VD: đơn 150,000đ → +15 điểm
     */
    public void tichDiemTheoTien(String sdt, double soTienDon) {
        if (sdt == null || sdt.isEmpty()) return;
        int diemCong = (int) (soTienDon / 10000);
        if (diemCong <= 0) return;
        String sql = "UPDATE KHACH_HANG SET diem_tich_luy = diem_tich_luy + ? WHERE sdt = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, diemCong);
            ps.setString(2, sdt);
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    /**
     * Trừ điểm khi khách dùng điểm đổi giảm giá.
     * Dùng GREATEST(0,...) để không bao giờ bị âm điểm.
     */
    public void truDiem(String sdt, int diemTru) {
        if (sdt == null || sdt.isEmpty() || diemTru <= 0) return;
        String sql = "UPDATE KHACH_HANG SET diem_tich_luy = GREATEST(0, diem_tich_luy - ?) WHERE sdt = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, diemTru);
            ps.setString(2, sdt);
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }
}