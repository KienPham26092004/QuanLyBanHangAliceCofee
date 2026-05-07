package com.alice.cafe.dao;

import com.alice.cafe.database.DBConnection;
import com.alice.cafe.model.GioHangItem;
import com.alice.cafe.model.NguyenLieu;
import com.alice.cafe.model.Topping;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class NguyenLieuDAO {

    private String generateID() {
        try (Connection conn = DBConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT ma_nguyen_lieu FROM NGUYEN_LIEU ORDER BY ma_nguyen_lieu DESC LIMIT 1")) {
            if (rs.next()) {
                String lastID = rs.getString("ma_nguyen_lieu");
                int num = Integer.parseInt(lastID.substring(2)) + 1;
                return String.format("NL%02d", num);
            }
        } catch (Exception e) { e.printStackTrace(); }
        return "NL01";
    }

    public List<NguyenLieu> getAll() {
        List<NguyenLieu> list = new ArrayList<>();
        String sql = "SELECT * FROM NGUYEN_LIEU";
        try (Connection conn = DBConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new NguyenLieu(
                        rs.getString("ma_nguyen_lieu"),
                        rs.getString("ten_nguyen_lieu"),
                        rs.getDouble("so_luong_ton"),
                        rs.getString("don_vi_tinh"),
                        rs.getDouble("gia_nhap")
                ));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public String insert(NguyenLieu nl) {
        String newID = generateID();
        String sql = "INSERT INTO NGUYEN_LIEU (ma_nguyen_lieu, ten_nguyen_lieu, so_luong_ton, don_vi_tinh, gia_nhap) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newID);
            ps.setString(2, nl.getTenNguyenLieu());
            ps.setDouble(3, nl.getSoLuongTon());
            ps.setString(4, nl.getDonViTinh());
            ps.setDouble(5, nl.getGiaNhap());
            if (ps.executeUpdate() > 0) return newID;
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    public boolean update(NguyenLieu nl) {
        String sql = "UPDATE NGUYEN_LIEU SET ten_nguyen_lieu=?, so_luong_ton=?, don_vi_tinh=?, gia_nhap=? WHERE ma_nguyen_lieu=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nl.getTenNguyenLieu());
            ps.setDouble(2, nl.getSoLuongTon());
            ps.setString(3, nl.getDonViTinh());
            ps.setDouble(4, nl.getGiaNhap());
            ps.setString(5, nl.getMaNguyenLieu());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { return false; }
    }

    // --- HÀM XÓA NÂNG CẤP (XỬ LÝ RÀNG BUỘC) ---
    public String deleteNguyenLieuSafe(String ma) {
        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false); // Bắt đầu giao dịch

            // 1. Kiểm tra xem có đang nằm trong CÔNG THỨC nào không?
            String sqlCheckFormula = "SELECT COUNT(*) FROM CONG_THUC WHERE ma_nguyen_lieu = ?";
            try (PreparedStatement psCheck = conn.prepareStatement(sqlCheckFormula)) {
                psCheck.setString(1, ma);
                ResultSet rs = psCheck.executeQuery();
                if (rs.next() && rs.getInt(1) > 0) {
                    return "USED_IN_FORMULA"; // Báo lỗi cụ thể
                }
            }

            // 2. Xóa lịch sử nhập hàng (Ràng buộc FK thường gặp)
            String sqlDelHistory = "DELETE FROM LICH_SU_NHAP WHERE ma_nguyen_lieu = ?";
            try (PreparedStatement psDelHist = conn.prepareStatement(sqlDelHistory)) {
                psDelHist.setString(1, ma);
                psDelHist.executeUpdate();
            }

            // 3. Xóa Nguyên liệu chính
            String sqlDelMain = "DELETE FROM NGUYEN_LIEU WHERE ma_nguyen_lieu=?";
            try (PreparedStatement psDelMain = conn.prepareStatement(sqlDelMain)) {
                psDelMain.setString(1, ma);
                int rows = psDelMain.executeUpdate();

                if (rows > 0) {
                    conn.commit(); // Thành công -> Lưu
                    return "OK";
                }
            }
            conn.rollback();
            return "FAIL";

        } catch (SQLException e) {
            e.printStackTrace();
            try { if (conn != null) conn.rollback(); } catch (SQLException ex) {}
            return "FAIL";
        } finally {
            try { if (conn != null) conn.close(); } catch (SQLException e) {}
        }
    }

    // Giữ hàm cũ nếu cần tương thích ngược (nhưng khuyên dùng hàm trên)
    public boolean delete(String ma) {
        return "OK".equals(deleteNguyenLieuSafe(ma));
    }

    // =========================================================================
    // PHẦN XỬ LÝ TRỪ KHO
    // =========================================================================

    public boolean truKhoSauKhiBan(List<GioHangItem> gioHang) {
        Connection conn = DBConnection.getConnection();
        PreparedStatement psGetCongThucSP = null;
        PreparedStatement psGetCongThucTP = null;
        PreparedStatement psUpdateKho = null;

        try {
            conn.setAutoCommit(false);
            String sqlSP = "SELECT ma_nguyen_lieu, so_luong_can FROM CONG_THUC WHERE ma_san_pham = ?";
            String sqlTP = "SELECT ma_nguyen_lieu, so_luong_can FROM CONG_THUC WHERE ma_topping = ?";
            String sqlUpdate = "UPDATE NGUYEN_LIEU SET so_luong_ton = so_luong_ton - ? WHERE ma_nguyen_lieu = ?";

            psGetCongThucSP = conn.prepareStatement(sqlSP);
            psGetCongThucTP = conn.prepareStatement(sqlTP);
            psUpdateKho = conn.prepareStatement(sqlUpdate);

            for (GioHangItem item : gioHang) {
                int soLuongLy = item.getSoLuong();
                truNguyenLieuHelper(psGetCongThucSP, psUpdateKho, item.getMaSanPham(), soLuongLy);

                if (item.getDsTopping() != null && !item.getDsTopping().isEmpty()) {
                    for (Topping t : item.getDsTopping()) {
                        truNguyenLieuHelper(psGetCongThucTP, psUpdateKho, t.getMaTopping(), soLuongLy);
                    }
                }
            }

            conn.commit();
            return true;

        } catch (Exception e) {
            try { if (conn != null) conn.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
            e.printStackTrace();
            return false;
        } finally {
            try { if (psGetCongThucSP != null) psGetCongThucSP.close(); } catch (SQLException e) {}
            try { if (psGetCongThucTP != null) psGetCongThucTP.close(); } catch (SQLException e) {}
            try { if (psUpdateKho != null) psUpdateKho.close(); } catch (SQLException e) {}
            try { if (conn != null) conn.close(); } catch (SQLException e) {}
        }
    }

    private void truNguyenLieuHelper(PreparedStatement psGetCongThuc, PreparedStatement psUpdate, String maID, int soLuong) throws SQLException {
        psGetCongThuc.setString(1, maID);
        try (ResultSet rs = psGetCongThuc.executeQuery()) {
            while (rs.next()) {
                String maNL = rs.getString("ma_nguyen_lieu");
                double dinhLuong1Phan = rs.getDouble("so_luong_can");
                double tongTru = dinhLuong1Phan * soLuong;
                psUpdate.setDouble(1, tongTru);
                psUpdate.setString(2, maNL);
                psUpdate.executeUpdate();
            }
        }
    }
}