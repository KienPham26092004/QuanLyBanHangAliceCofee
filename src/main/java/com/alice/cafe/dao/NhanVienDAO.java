package com.alice.cafe.dao;

import com.alice.cafe.database.DBConnection;
import com.alice.cafe.model.NhanVien;
import com.alice.cafe.utils.IDGenerator;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class NhanVienDAO {

    public NhanVien checkLogin(String username, String password) {
        NhanVien nv = null;
        String sql = "SELECT * FROM NHAN_VIEN WHERE ten_dang_nhap = ? AND mat_khau = ? AND trang_thai = 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, password);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                nv = new NhanVien();
                nv.setMaNhanVien(rs.getString("ma_nhan_vien"));
                nv.setHoTen(rs.getString("ho_ten"));
                nv.setTenDangNhap(rs.getString("ten_dang_nhap"));
                nv.setChucVu(rs.getString("chuc_vu"));
                nv.setMatKhau(rs.getString("mat_khau"));

                // ============== ĐỌC CÁC TRƯỜNG MỚI ==============
                nv.setGioiTinh(rs.getString("gioi_tinh"));
                nv.setSoDienThoai(rs.getString("so_dien_thoai"));
                Date ngaySinhDate = rs.getDate("ngay_sinh");
                if (ngaySinhDate != null) {
                    nv.setNgaySinh(ngaySinhDate.toLocalDate());
                }
            }
        } catch (Exception e) { e.printStackTrace(); }
        return nv;
    }


    public List<NhanVien> getAllNhanVien() {
        List<NhanVien> list = new ArrayList<>();
        String sql = "SELECT * FROM NHAN_VIEN WHERE trang_thai = 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                NhanVien nv = new NhanVien();
                nv.setMaNhanVien(rs.getString("ma_nhan_vien"));
                nv.setHoTen(rs.getString("ho_ten"));
                nv.setTenDangNhap(rs.getString("ten_dang_nhap"));
                nv.setMatKhau(rs.getString("mat_khau"));
                nv.setChucVu(rs.getString("chuc_vu"));

                // ============== ĐỌC CÁC TRƯỜNG MỚI ==============
                nv.setGioiTinh(rs.getString("gioi_tinh"));
                nv.setSoDienThoai(rs.getString("so_dien_thoai"));
                Date ngaySinhDate = rs.getDate("ngay_sinh");
                if (ngaySinhDate != null) {
                    nv.setNgaySinh(ngaySinhDate.toLocalDate());
                }

                list.add(nv);
            }
        } catch (Exception e) { e.printStackTrace(); }
        return list;
    }

    public boolean insertNhanVien(NhanVien nv) {
        String maMoi = IDGenerator.taoMaMoi("NHAN_VIEN", "NV", "ma_nhan_vien");

        // ============== SỬA QUERY - THÊM CÁC CỘT MỚI ==============
        String sql = "INSERT INTO NHAN_VIEN(ma_nhan_vien, ho_ten, ten_dang_nhap, mat_khau, chuc_vu, " +
                "gioi_tinh, so_dien_thoai, ngay_sinh, trang_thai) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 1)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maMoi);
            ps.setString(2, nv.getHoTen());
            ps.setString(3, nv.getTenDangNhap());
            ps.setString(4, nv.getMatKhau());
            ps.setString(5, nv.getChucVu());

            // ============== GÁN GIÁ TRỊ CHO CÁC TRƯỜNG MỚI ==============
            ps.setString(6, nv.getGioiTinh() != null ? nv.getGioiTinh() : "Nam");
            ps.setString(7, nv.getSoDienThoai());

            // Xử lý ngày sinh
            if (nv.getNgaySinh() != null) {
                ps.setDate(8, Date.valueOf(nv.getNgaySinh()));
            } else {
                ps.setNull(8, java.sql.Types.DATE);
            }

            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean updateNhanVien(NhanVien nv) {
        // ============== SỬA QUERY - THÊM CÁC CỘT MỚI ==============
        String sql = "UPDATE NHAN_VIEN SET ho_ten=?, ten_dang_nhap=?, mat_khau=?, chuc_vu=?, " +
                "gioi_tinh=?, so_dien_thoai=?, ngay_sinh=? " +
                "WHERE ma_nhan_vien=?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nv.getHoTen());
            ps.setString(2, nv.getTenDangNhap());
            ps.setString(3, nv.getMatKhau());
            ps.setString(4, nv.getChucVu());

            // ============== GÁN GIÁ TRỊ CHO CÁC TRƯỜNG MỚI ==============
            ps.setString(5, nv.getGioiTinh());
            ps.setString(6, nv.getSoDienThoai());

            // Xử lý ngày sinh
            if (nv.getNgaySinh() != null) {
                ps.setDate(7, Date.valueOf(nv.getNgaySinh()));
            } else {
                ps.setNull(7, java.sql.Types.DATE);
            }

            ps.setString(8, nv.getMaNhanVien());

            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean deleteNhanVien(String maNV) {
        // Xóa mềm: Chuyển trạng thái thành 0 (ẩn đi)
        String sql = "UPDATE NHAN_VIEN SET trang_thai = 0 WHERE ma_nhan_vien=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maNV);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public String getNhanVienDangLamViec() {
        StringBuilder sb = new StringBuilder();
        // SQL khớp với DB: DIEM_DANH và NHAN_VIEN
        String sql = "SELECT nv.ho_ten, dd.gio_vao " +
                "FROM DIEM_DANH dd " +
                "JOIN NHAN_VIEN nv ON dd.ma_nhan_vien = nv.ma_nhan_vien " +
                "WHERE dd.ngay_lam_viec = CURDATE() AND dd.gio_ra IS NULL";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            int count = 0;
            while (rs.next()) {
                count++;
                String gioVao = rs.getString("gio_vao");
                // Cắt chuỗi giờ cho gọn (nếu lấy cả ngày tháng)
                if (gioVao.length() > 11) gioVao = gioVao.substring(11, 16);

                sb.append(count).append(". ")
                        .append(rs.getString("ho_ten"))
                        .append(" (Vào ca: ").append(gioVao).append(")\n");
            }

            if (count == 0) return "Hiện không có nhân viên nào đang trong ca làm việc.";
            return sb.toString();

        } catch (Exception e) {
            e.printStackTrace();
            return "Lỗi đọc dữ liệu chấm công.";
        }
    }

    public boolean updateDuLieuKhuonMat(String maNV, String duongDan) {
        String sql = "UPDATE NHAN_VIEN SET du_lieu_khuon_mat = ? WHERE ma_nhan_vien = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, duongDan);
            ps.setString(2, maNV);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
}