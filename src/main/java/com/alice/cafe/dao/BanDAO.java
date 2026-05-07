package com.alice.cafe.dao;

import com.alice.cafe.database.DBConnection;
import com.alice.cafe.model.Ban;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class BanDAO {

    // 1. Hàm phụ trợ để tự động tạo mã: B01, B02, B03...
    private String generateNextID() {
        String sql = "SELECT ma_ban FROM BAN ORDER BY ma_ban DESC LIMIT 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                String lastID = rs.getString("ma_ban"); // Ví dụ: "B05"
                // Cắt bỏ chữ 'B', lấy phần số '05' chuyển thành số 5
                int number = Integer.parseInt(lastID.substring(1)) + 1;
                // Trả về định dạng B + 2 chữ số (B06)
                return String.format("B%02d", number);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return "B01"; // Nếu bảng chưa có dữ liệu
    }

    public List<Ban> getAllBan() {
        List<Ban> list = new ArrayList<>();
        // Sắp xếp theo mã bàn
        String sql = "SELECT * FROM BAN ORDER BY ma_ban";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Ban ban = new Ban(
                        rs.getString("ma_ban"),
                        rs.getString("ten_ban"),
                        rs.getString("trang_thai")
                );
                list.add(ban);
                System.out.println("==> Check: " + ban.getMaBan());
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    // Sửa hàm Insert: Tự động lấy mã mới chèn vào
    public boolean insertBan(String tenBan, String trangThai) {
        String sql = "INSERT INTO BAN (ma_ban, ten_ban, trang_thai) VALUES (?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, generateNextID()); // Gọi hàm tạo mã Bxx
            ps.setString(2, tenBan);
            ps.setString(3, trangThai);

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Sửa maBan thành String
    public boolean updateBan(String maBan, String tenBan, String trangThai) {
        String sql = "UPDATE BAN SET ten_ban = ?, trang_thai = ? WHERE ma_ban = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, tenBan);
            ps.setString(2, trangThai);
            ps.setString(3, maBan);

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Sửa maBan thành String
    public boolean deleteBan(String maBan) {
        String sql = "DELETE FROM BAN WHERE ma_ban = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, maBan); // maBan giờ là String
            return ps.executeUpdate() > 0;

        } catch (SQLIntegrityConstraintViolationException e) {
            System.err.println("Lỗi: Không thể xóa bàn này vì đã có dữ liệu Hóa Đơn!");
            return false;
        } catch (SQLException e) {
            System.err.println("Lỗi SQL khi xóa: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }
    // Thêm hàm này vào trong class BanDAO
    public boolean updateTrangThai(String maBan, String trangThaiMoi) {
        String sql = "UPDATE BAN SET trang_thai = ? WHERE ma_ban = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, trangThaiMoi); // Set trạng thái (Vd: "Trống")
            ps.setString(2, maBan);         // Set mã bàn cần sửa

            // Nếu update thành công thì trả về true
            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
    // --- BỔ SUNG HÀM NÀY ĐỂ HẾT LỖI getBanByMa ---
    public Ban getBanByMa(String maBan) {
        String sql = "SELECT * FROM BAN WHERE ma_ban = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, maBan);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                return new Ban(
                        rs.getString("ma_ban"),
                        rs.getString("ten_ban"),
                        rs.getString("trang_thai")
                );
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public boolean giaiPhongBan(String maBan) {
        String sql = "UPDATE BAN SET trang_thai = N'Trống' WHERE ma_ban = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maBan);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
    public List<Ban> getBanTrong() {
        List<Ban> list = new ArrayList<>();
        String sql = "SELECT * FROM BAN WHERE trang_thai = 'Trống' ORDER BY ma_ban";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Ban b = new Ban();
                b.setMaBan(rs.getString("ma_ban"));
                b.setTenBan(rs.getString("ten_ban"));
                b.setTrangThai(rs.getString("trang_thai"));
                list.add(b);
            }
        } catch (Exception e) { e.printStackTrace(); }
        return list;
    }
}