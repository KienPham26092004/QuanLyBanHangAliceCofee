package com.alice.cafe.dao;

import com.alice.cafe.database.DBConnection;
import com.alice.cafe.model.SanPham;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SanPhamDAO {

    // Hàm sinh mã SPxx
    private String generateNextID() {
        String sql = "SELECT ma_san_pham FROM SAN_PHAM ORDER BY ma_san_pham DESC LIMIT 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                String lastID = rs.getString("ma_san_pham");
                int number = Integer.parseInt(lastID.substring(2)) + 1;
                return String.format("SP%02d", number);
            }
        } catch (Exception e) { e.printStackTrace(); }
        return "SP01";
    }

    public List<SanPham> getAll() {
        List<SanPham> list = new ArrayList<>();
        // JOIN bảng để lấy thêm TEN_DANH_MUC hiển thị cho sướng
        String sql = "SELECT sp.*, dm.ten_danh_muc FROM SAN_PHAM sp " +
                "LEFT JOIN DANH_MUC dm ON sp.ma_danh_muc = dm.ma_danh_muc " +
                "ORDER BY sp.ma_san_pham";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                SanPham sp = new SanPham(
                        rs.getString("ma_san_pham"),
                        rs.getString("ten_san_pham"),
                        rs.getDouble("gia_goc"),
                        rs.getString("hinh_anh"),
                        rs.getString("ma_danh_muc")
                );
                sp.setTenDanhMuc(rs.getString("ten_danh_muc")); // Set tên danh mục vào
                list.add(sp);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public boolean insert(SanPham sp) {
        String sql = "INSERT INTO SAN_PHAM (ma_san_pham, ten_san_pham, gia_goc, hinh_anh, ma_danh_muc) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, generateNextID()); // Tự sinh mã
            ps.setString(2, sp.getTenSanPham());
            ps.setDouble(3, sp.getDonGia());
            ps.setString(4, sp.getHinhAnh()); // Có thể để null hoặc đường dẫn ảnh
            ps.setString(5, sp.getMaDanhMuc());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean update(SanPham sp) {
        String sql = "UPDATE SAN_PHAM SET ten_san_pham=?, gia_goc=?, hinh_anh=?, ma_danh_muc=? WHERE ma_san_pham=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sp.getTenSanPham());
            ps.setDouble(2, sp.getDonGia());
            ps.setString(3, sp.getHinhAnh());
            ps.setString(4, sp.getMaDanhMuc());
            ps.setString(5, sp.getMaSanPham());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { return false; }
    }

    public boolean delete(String maSP) {
        String sql = "DELETE FROM SAN_PHAM WHERE ma_san_pham=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maSP);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { return false; }
    }
    // Thêm vào SanPhamDAO.java
    public List<SanPham> search(String keyword) {
        List<SanPham> list = new ArrayList<>();
        // Tìm kiếm tương đối (LIKE) theo tên món
        String sql = "SELECT sp.*, dm.ten_danh_muc FROM SAN_PHAM sp " +
                "LEFT JOIN DANH_MUC dm ON sp.ma_danh_muc = dm.ma_danh_muc " +
                "WHERE sp.ten_san_pham LIKE ? ORDER BY sp.ma_san_pham";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, "%" + keyword + "%"); // %keyword% để tìm mọi chỗ
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                SanPham sp = new SanPham(
                        rs.getString("ma_san_pham"),
                        rs.getString("ten_san_pham"),
                        rs.getDouble("gia_goc"),
                        rs.getString("hinh_anh"),
                        rs.getString("ma_danh_muc")
                );
                sp.setTenDanhMuc(rs.getString("ten_danh_muc"));
                list.add(sp);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    // Thêm vào SanPhamDAO.java
    public String kiemTraNguyenLieu(String maSanPham) {
        String nguyenLieuThieu = null;
        String sql = "SELECT nl.ten_nguyen_lieu, nl.so_luong_ton, ct.so_luong_can " +
                "FROM CONG_THUC ct " +
                "JOIN NGUYEN_LIEU nl ON ct.ma_nguyen_lieu = nl.ma_nguyen_lieu " +
                "WHERE ct.ma_san_pham = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, maSanPham);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                String tenNL = rs.getString("ten_nguyen_lieu");
                float tonKho = rs.getFloat("so_luong_ton");
                float canDung = rs.getFloat("so_luong_can");

                // Logic: Nếu Tồn kho < Lượng cần dùng cho 1 ly -> BÁO HẾT HÀNG
                // (Kể cả còn 5g mà cần 10g thì vẫn tính là hết)
                if (tonKho < canDung) {
                    nguyenLieuThieu = tenNL;
                    break; // Tìm thấy 1 cái thiếu là dừng luôn, báo lỗi ngay
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return nguyenLieuThieu; // Trả về tên nguyên liệu thiếu (hoặc null nếu đủ)
    }

    public String getMenuTomTat() {
        StringBuilder sb = new StringBuilder();
        String sql = "SELECT ten_san_pham, gia_goc FROM SAN_PHAM";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            int count = 0;
            while (rs.next()) {
                count++;
                sb.append("- ").append(rs.getString("ten_san_pham"))
                        .append(": ").append(String.format("%,.0f", rs.getDouble("gia_goc"))).append("đ\n");
            }

            if (count == 0) return "Menu chưa có món nào.";
            return "TỔNG SỐ MÓN: " + count + "\n" + sb.toString();

        } catch (Exception e) {
            e.printStackTrace();
            return "Lỗi đọc Menu.";
        }
    }
}