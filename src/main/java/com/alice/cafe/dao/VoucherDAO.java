package com.alice.cafe.dao;

import com.alice.cafe.database.DBConnection;
import com.alice.cafe.model.Voucher;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class VoucherDAO {

    // 0. TỰ ĐỘNG VÔ HIỆU HÓA VOUCHER QUÁ HẠN
    private void autoDeactivateExpiredVouchers() {
        String sql = "UPDATE VOUCHER SET trang_thai = 0 " +
                "WHERE trang_thai = 1 AND ngay_ket_thuc IS NOT NULL AND ngay_ket_thuc < NOW()";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    // 1. LẤY DANH SÁCH (Khớp cột gia_tri_don_toithieu)
    public List<Voucher> getAllVouchers() {
        autoDeactivateExpiredVouchers(); // Tự động tắt voucher hết hạn trước khi load
        List<Voucher> list = new ArrayList<>();
        String sql = "SELECT * FROM VOUCHER ORDER BY ngay_bat_dau DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Voucher v = new Voucher();
                v.setMaVoucher(rs.getString("ma_voucher"));
                v.setTenVoucher(rs.getString("ten_voucher"));
                v.setLoaiVoucher(rs.getString("loai_voucher"));
                v.setGiaTriGiam(rs.getDouble("gia_tri_giam"));
                // Đã sửa thành toithieu theo SQL mới của bạn
                v.setGiaTriDonToiThieu(rs.getDouble("gia_tri_don_toithieu"));
                v.setGiamToiDa(rs.getDouble("giam_to_da"));

                Timestamp ts = rs.getTimestamp("ngay_ket_thuc");
                if (ts != null) v.setNgayKetThuc(ts.toLocalDateTime());

                v.setSoLuong(rs.getInt("so_luong"));
                v.setDaDung(rs.getInt("da_dung"));
                v.setTrangThai(rs.getBoolean("trang_thai"));
                list.add(v);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    // 2. THÊM MỚI (Khớp 9 tham số trừ da_dung tự động là 0)
    public boolean addVoucher(Voucher v) {
        String sql = "INSERT INTO VOUCHER (ma_voucher, ten_voucher, loai_voucher, gia_tri_giam, " +
                "gia_tri_don_toithieu, giam_to_da, ngay_ket_thuc, so_luong, trang_thai) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, v.getMaVoucher());
            ps.setString(2, v.getTenVoucher());
            ps.setString(3, v.getLoaiVoucher());
            ps.setDouble(4, v.getGiaTriGiam());
            ps.setDouble(5, v.getGiaTriDonToiThieu());
            ps.setObject(6, v.getGiamToiDa()); // Dùng setObject để xử lý giá trị NULL
            ps.setTimestamp(7, v.getNgayKetThuc() != null ? Timestamp.valueOf(v.getNgayKetThuc()) : null);
            ps.setInt(8, v.getSoLuong());
            ps.setBoolean(9, v.isTrangThai());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    // 3. CẬP NHẬT
    public boolean updateVoucher(Voucher v) {
        String sql = "UPDATE VOUCHER SET ten_voucher=?, loai_voucher=?, gia_tri_giam=?, " +
                "gia_tri_don_toithieu=?, giam_to_da=?, ngay_ket_thuc=?, so_luong=?, trang_thai=? " +
                "WHERE ma_voucher=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, v.getTenVoucher());
            ps.setString(2, v.getLoaiVoucher());
            ps.setDouble(3, v.getGiaTriGiam());
            ps.setDouble(4, v.getGiaTriDonToiThieu());
            ps.setObject(5, v.getGiamToiDa());
            ps.setTimestamp(6, v.getNgayKetThuc() != null ? Timestamp.valueOf(v.getNgayKetThuc()) : null);
            ps.setInt(7, v.getSoLuong());
            ps.setBoolean(8, v.isTrangThai());
            ps.setString(9, v.getMaVoucher());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    // 4. XÓA (Giữ nguyên logic chuyển trạng thái nếu đã có hóa đơn liên kết)
    public boolean deleteVoucher(String maVoucher) {
        try (Connection conn = DBConnection.getConnection()) {
            String sqlDelete = "DELETE FROM VOUCHER WHERE ma_voucher = ?";
            try (PreparedStatement ps = conn.prepareStatement(sqlDelete)) {
                ps.setString(1, maVoucher);
                return ps.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            // Nếu không xóa được (do dính khóa ngoại), ẩn voucher đi (trang_thai = 0)
            String sqlHide = "UPDATE VOUCHER SET trang_thai = 0 WHERE ma_voucher = ?";
            try (Connection conn2 = DBConnection.getConnection();
                 PreparedStatement ps2 = conn2.prepareStatement(sqlHide)) {
                ps2.setString(1, maVoucher);
                return ps2.executeUpdate() > 0;
            } catch (SQLException e2) { e2.printStackTrace(); }
            return false;
        }
    }

    public Voucher getVoucherByMa(String ma) {
        autoDeactivateExpiredVouchers(); // Đảm bảo trạng thái đúng trước khi lấy
        String sql = "SELECT * FROM VOUCHER WHERE ma_voucher = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, ma);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return new Voucher(
                        rs.getString("ma_voucher"),
                        rs.getString("ten_voucher"),
                        rs.getString("loai_voucher"),
                        rs.getDouble("gia_tri_giam"),
                        rs.getDouble("gia_tri_don_toithieu"),
                        rs.getDouble("giam_to_da"),
                        rs.getTimestamp("ngay_ket_thuc").toLocalDateTime(),
                        rs.getInt("so_luong"),
                        rs.getInt("da_dung"),
                        rs.getBoolean("trang_thai")
                );
            }
        } catch (Exception e) { e.printStackTrace(); }
        return null;
    }

    public void tangLuotDungVoucher(String maVoucher) {
        String sql = "UPDATE VOUCHER SET da_dung = da_dung + 1, " +
                "trang_thai = CASE WHEN da_dung + 1 >= so_luong THEN 0 ELSE trang_thai END " +
                "WHERE ma_voucher = ?";

        int maxRetry = 3;
        for (int attempt = 1; attempt <= maxRetry; attempt++) {
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, maVoucher);
                ps.executeUpdate();
                return; // Thành công thì thoát
            } catch (SQLException e) {
                boolean isLockTimeout = e.getMessage() != null &&
                        e.getMessage().contains("Lock wait timeout");
                if (isLockTimeout && attempt < maxRetry) {
                    try {
                        // Chờ rồi thử lại
                        Thread.sleep(300L * attempt);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                } else {
                    e.printStackTrace();
                    return;
                }
            }
        }
    }
}