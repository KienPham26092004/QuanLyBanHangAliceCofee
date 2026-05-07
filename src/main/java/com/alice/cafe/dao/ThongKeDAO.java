package com.alice.cafe.dao;

import com.alice.cafe.database.DBConnection;
import com.alice.cafe.model.Ban;
import com.alice.cafe.model.BaoCaoItem;
import com.alice.cafe.model.CanhBaoKhoDTO;
import com.alice.cafe.model.ThongKeTongHop;

import java.sql.*;
import java.time.LocalDate;
import java.util.*;

public class ThongKeDAO {

    // ==========================================
    // 1. CÁC HÀM THỐNG KÊ CƠ BẢN (Dashboard)
    // ==========================================

    public double getDoanhThuHomNay() {
        String sql = "SELECT SUM(tong_tien) FROM HOA_DON WHERE DATE(ngay_tao) = CURDATE() AND trang_thai = 'Hoàn thành'";
        // Lưu ý: Đã sửa trang_thai = 1 thành 'Hoàn thành' nếu bạn dùng String, hoặc giữ 1 nếu dùng BIT
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getDouble(1);
        } catch (Exception e) { e.printStackTrace(); }
        return 0;
    }

    public int getSoDonHomNay() {
        String sql = "SELECT COUNT(*) FROM HOA_DON WHERE DATE(ngay_tao) = CURDATE() AND trang_thai = 'Hoàn thành'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (Exception e) { e.printStackTrace(); }
        return 0;
    }

    public String getMonHotHomNay() {
        String sql = "SELECT s.ten_san_pham, SUM(c.so_luong) as sl FROM CHI_TIET_HOA_DON c " +
                "JOIN HOA_DON h ON c.ma_hoa_don = h.ma_hoa_don " +
                "JOIN SAN_PHAM s ON c.ma_san_pham = s.ma_san_pham " +
                "WHERE DATE(h.ngay_tao) = CURDATE() AND h.trang_thai = 'Hoàn thành' " +
                "GROUP BY s.ten_san_pham ORDER BY sl DESC LIMIT 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getString("ten_san_pham");
        } catch (Exception e) { e.printStackTrace(); }
        return "Chưa có";
    }

    public List<Ban> getListBan() {
        List<Ban> list = new ArrayList<>();
        String sql = "SELECT * FROM BAN ORDER BY ma_ban";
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

    public double getDoanhThuHomQua() {
        String sql = "SELECT SUM(tong_tien) FROM HOA_DON WHERE DATE(ngay_tao) = SUBDATE(CURDATE(), 1) AND trang_thai = 'Hoàn thành'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getDouble(1);
        } catch (Exception e) { e.printStackTrace(); }
        return 0;
    }

    public int getSoBanDangPhucVu() {
        String sql = "SELECT COUNT(*) FROM BAN WHERE trang_thai != 'Trống'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (Exception e) { e.printStackTrace(); }
        return 0;
    }

    // ==========================================
    // 2. CÁC HÀM BÁO CÁO CHI TIẾT & BIỂU ĐỒ
    // ==========================================

    public ThongKeTongHop getTongHopBaoCao(LocalDate tuNgay, LocalDate denNgay) {
        ThongKeTongHop data = new ThongKeTongHop();
        String sql = "SELECT SUM(tong_tien) as doanh_thu, COUNT(*) as so_don " +
                "FROM HOA_DON " +
                "WHERE trang_thai = 'Hoàn thành' AND DATE(ngay_tao) BETWEEN ? AND ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, java.sql.Date.valueOf(tuNgay));
            ps.setDate(2, java.sql.Date.valueOf(denNgay));
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                data.setTongDoanhThu(rs.getDouble("doanh_thu"));
                data.setTongSoDon(rs.getInt("so_don"));
            }
        } catch (Exception e) { e.printStackTrace(); }
        return data;
    }

    // Biểu đồ doanh thu
    public Map<String, Number> getDoanhThuTheoNgay(LocalDate tuNgay, LocalDate denNgay) {
        Map<String, Number> map = new LinkedHashMap<>();
        String sql = "SELECT DATE_FORMAT(ngay_tao, '%d/%m') as ngay, SUM(tong_tien) as tong " +
                "FROM HOA_DON " +
                "WHERE trang_thai = 'Hoàn thành' AND DATE(ngay_tao) BETWEEN ? AND ? " +
                "GROUP BY DATE_FORMAT(ngay_tao, '%d/%m'), DATE(ngay_tao) " +
                "ORDER BY DATE(ngay_tao)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, java.sql.Date.valueOf(tuNgay));
            ps.setDate(2, java.sql.Date.valueOf(denNgay));
            ResultSet rs = ps.executeQuery();
            while (rs.next()) map.put(rs.getString("ngay"), rs.getDouble("tong"));
        } catch (Exception e) { e.printStackTrace(); }
        return map;
    }

    // Biểu đồ món ăn (Top 5)
    public Map<String, Integer> getTopMonBanChay(LocalDate tuNgay, LocalDate denNgay) {
        Map<String, Integer> map = new HashMap<>();
        String sql = "SELECT sp.ten_san_pham, SUM(ct.so_luong) as sl " +
                "FROM CHI_TIET_HOA_DON ct " +
                "JOIN HOA_DON hd ON ct.ma_hoa_don = hd.ma_hoa_don " +
                "JOIN SAN_PHAM sp ON ct.ma_san_pham = sp.ma_san_pham " +
                "WHERE hd.trang_thai = 'Hoàn thành' AND DATE(hd.ngay_tao) BETWEEN ? AND ? " +
                "GROUP BY sp.ten_san_pham " +
                "ORDER BY sl DESC LIMIT 5";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, java.sql.Date.valueOf(tuNgay));
            ps.setDate(2, java.sql.Date.valueOf(denNgay));
            ResultSet rs = ps.executeQuery();
            while (rs.next()) map.put(rs.getString("ten_san_pham"), rs.getInt("sl"));
        } catch (Exception e) { e.printStackTrace(); }
        return map;
    }

    public List<BaoCaoItem> getDanhSachHoaDon(LocalDate tuNgay, LocalDate denNgay) {
        List<BaoCaoItem> list = new ArrayList<>();

        // Sử dụng IFNULL để xử lý trường hợp không có bàn hoặc nhân viên
        String sql = "SELECT hd.ma_hoa_don, hd.ngay_tao, " +
                "IFNULL(b.ten_ban, 'Mang về') as ten_ban, " +
                "IFNULL(nv.ho_ten, 'Admin/Ẩn') as ho_ten, " +
                "hd.tong_tien, hd.giam_gia, (hd.tong_tien - hd.giam_gia) as thuc_thu " +
                "FROM HOA_DON hd " +
                "LEFT JOIN BAN b ON hd.ma_ban = b.ma_ban " + // Không dùng ma_ban thì bỏ dòng này
                "LEFT JOIN NHAN_VIEN nv ON hd.ma_nhan_vien = nv.ma_nhan_vien " +
                "WHERE hd.trang_thai = 'Hoàn thành' AND DATE(hd.ngay_tao) BETWEEN ? AND ? " +
                "ORDER BY hd.ngay_tao DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, java.sql.Date.valueOf(tuNgay));
            ps.setDate(2, java.sql.Date.valueOf(denNgay));
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                BaoCaoItem item = new BaoCaoItem();
                item.setMaHD(rs.getString("ma_hoa_don"));

                Timestamp ts = rs.getTimestamp("ngay_tao");
                if (ts != null) item.setNgayTao(ts.toLocalDateTime());

                item.setTenBan(rs.getString("ten_ban"));
                item.setTenNhanVien(rs.getString("ho_ten"));

                item.setTongTien(rs.getDouble("tong_tien"));
                item.setGiamGia(rs.getDouble("giam_gia"));
                item.setThucThu(rs.getDouble("thuc_thu"));
                list.add(item);
            }
        } catch (Exception e) { e.printStackTrace(); }
        return list;
    }

    // ==========================================
    // 3. THỐNG KÊ NHÂN VIÊN & CHẤM CÔNG
    // ==========================================

    public List<BaoCaoItem> getThongKeNhanVien(LocalDate tuNgay, LocalDate denNgay) {
        List<BaoCaoItem> list = new ArrayList<>();

        String sql = "SELECT " +
                "    nv.ma_nhan_vien, " +
                "    nv.ho_ten, " +
                "    COALESCE(t_chamcong.tong_gio, 0) AS tong_gio_lam, " +
                "    COALESCE(t_chamcong.so_ngay, 0) AS so_ngay_cong, " +
                "    COALESCE(t_hoadon.tong_don, 0) AS tong_don_ban " +
                "FROM NHAN_VIEN nv " +
                "LEFT JOIN ( " +
                "    SELECT " +
                "        ma_nhan_vien, " +
                "        COUNT(DISTINCT ngay_lam_viec) AS so_ngay, " +
                "        SUM( " +
                "            CASE " +
                "                WHEN gio_ra IS NOT NULL THEN TIMESTAMPDIFF(MINUTE, gio_vao, gio_ra) / 60.0 " +
                "                ELSE 0 " +
                "            END " +
                "        ) AS tong_gio " +
                "    FROM DIEM_DANH " +
                "    WHERE ngay_lam_viec BETWEEN ? AND ? " +
                "    GROUP BY ma_nhan_vien " +
                ") t_chamcong ON nv.ma_nhan_vien = t_chamcong.ma_nhan_vien " +
                "LEFT JOIN ( " +
                "    SELECT " +
                "        ma_nhan_vien, " +
                "        COUNT(*) AS tong_don " +
                "    FROM HOA_DON " +
                "    WHERE DATE(ngay_tao) BETWEEN ? AND ? " +
                "    GROUP BY ma_nhan_vien " +
                ") t_hoadon ON nv.ma_nhan_vien = t_hoadon.ma_nhan_vien " +
                "WHERE t_chamcong.so_ngay > 0 OR t_hoadon.tong_don > 0";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setDate(1, java.sql.Date.valueOf(tuNgay));
            stmt.setDate(2, java.sql.Date.valueOf(denNgay));
            stmt.setDate(3, java.sql.Date.valueOf(tuNgay));
            stmt.setDate(4, java.sql.Date.valueOf(denNgay));

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                BaoCaoItem item = new BaoCaoItem();
                item.setMaNhanVien(rs.getString("ma_nhan_vien"));
                item.setTenNhanVien(rs.getString("ho_ten"));
                item.setSoNgayCong(rs.getInt("so_ngay_cong"));

                double gioLam = rs.getDouble("tong_gio_lam");
                item.setTongGioLam(Math.round(gioLam * 10.0) / 10.0);

                item.setTongDonBan(rs.getInt("tong_don_ban"));
                list.add(item);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    // DTO này cần public static để Controller truy cập được
    public static class ChamCongDTO {
        public String maNV;
        public String tenNV;
        public LocalDate ngayLam;
        public Time gioVao;
        public Time gioRa;
        public String ghiChu;
    }

    public List<ChamCongDTO> getChiTietChamCongFull(LocalDate tuNgay, LocalDate denNgay) {
        List<ChamCongDTO> list = new ArrayList<>();
        String sql = "SELECT nv.ma_nhan_vien, nv.ho_ten, dd.ngay_lam_viec, dd.gio_vao, dd.gio_ra, dd.ghi_chu " +
                "FROM DIEM_DANH dd " +
                "JOIN NHAN_VIEN nv ON dd.ma_nhan_vien = nv.ma_nhan_vien " +
                "WHERE dd.ngay_lam_viec BETWEEN ? AND ? " +
                "ORDER BY nv.ma_nhan_vien, dd.ngay_lam_viec ASC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, java.sql.Date.valueOf(tuNgay));
            ps.setDate(2, java.sql.Date.valueOf(denNgay));
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                ChamCongDTO dto = new ChamCongDTO();
                dto.maNV = rs.getString("ma_nhan_vien");
                dto.tenNV = rs.getString("ho_ten");
                java.sql.Date d = rs.getDate("ngay_lam_viec");
                if (d != null) dto.ngayLam = d.toLocalDate();

                dto.gioVao = rs.getTime("gio_vao");
                dto.gioRa = rs.getTime("gio_ra");
                dto.ghiChu = rs.getString("ghi_chu");
                list.add(dto);
            }
        } catch (Exception e) { e.printStackTrace(); }
        return list;
    }

    public String getChiTietChamCongString(String maNV, LocalDate tuNgay, LocalDate denNgay) {
        StringBuilder sb = new StringBuilder();
        String sql = "SELECT ngay_lam_viec, gio_vao, gio_ra " +
                "FROM DIEM_DANH " +
                "WHERE ma_nhan_vien = ? AND ngay_lam_viec BETWEEN ? AND ? " +
                "ORDER BY ngay_lam_viec DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maNV);
            ps.setDate(2, java.sql.Date.valueOf(tuNgay));
            ps.setDate(3, java.sql.Date.valueOf(denNgay));
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                sb.append("📅 ").append(rs.getDate("ngay_lam_viec")).append(": ")
                        .append(rs.getTime("gio_vao")).append(" -> ")
                        .append(rs.getTime("gio_ra") == null ? "Chưa out" : rs.getTime("gio_ra"))
                        .append("\n");
            }
        } catch (Exception e) { e.printStackTrace(); }
        return sb.length() == 0 ? "Không có dữ liệu chấm công." : sb.toString();
    }

    // ==========================================
    // 4. KHO & KHÁCH HÀNG
    // ==========================================

    public List<CanhBaoKhoDTO> getNguyenLieuSapHet() {
        List<CanhBaoKhoDTO> list = new ArrayList<>();
        String sql = "SELECT ten_nguyen_lieu, so_luong_ton, don_vi_tinh " +
                "FROM NGUYEN_LIEU " +
                "WHERE so_luong_ton <= 1000 " +
                "ORDER BY so_luong_ton ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new CanhBaoKhoDTO(
                        rs.getString("ten_nguyen_lieu"),
                        rs.getDouble("so_luong_ton"),
                        rs.getString("don_vi_tinh")
                ));
            }
        } catch (Exception e) { e.printStackTrace(); }
        return list;
    }

    public Map<String, Double> getTopKhachHang(LocalDate tu, LocalDate den) {
        Map<String, Double> map = new LinkedHashMap<>();
        String sql = "SELECT kh.ten_khach_hang, SUM(hd.tong_tien) as tong_chi " +
                "FROM HOA_DON hd " +
                "JOIN KHACH_HANG kh ON hd.sdt_khach = kh.sdt " +
                "WHERE hd.trang_thai = 'Hoàn thành' AND DATE(hd.ngay_tao) BETWEEN ? AND ? " +
                "GROUP BY kh.sdt, kh.ten_khach_hang " +
                "ORDER BY tong_chi DESC LIMIT 5";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, java.sql.Date.valueOf(tu));
            ps.setDate(2, java.sql.Date.valueOf(den));
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                map.put(rs.getString("ten_khach_hang"), rs.getDouble("tong_chi"));
            }
        } catch (Exception e) { e.printStackTrace(); }
        return map;
    }

    public Map<Integer, Integer> getTanSuatKhachHangTheoGio(LocalDate tuNgay, LocalDate denNgay) {
        Map<Integer, Integer> map = new HashMap<>();
        for (int i = 0; i < 24; i++) map.put(i, 0);

        String sql = "SELECT HOUR(ngay_tao) as gio, COUNT(*) as so_luong " +
                "FROM HOA_DON " +
                "WHERE trang_thai = 'Hoàn thành' AND DATE(ngay_tao) BETWEEN ? AND ? " +
                "GROUP BY HOUR(ngay_tao)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, java.sql.Date.valueOf(tuNgay));
            ps.setDate(2, java.sql.Date.valueOf(denNgay));
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                map.put(rs.getInt("gio"), rs.getInt("so_luong"));
            }
        } catch (Exception e) { e.printStackTrace(); }
        return map;
    }

    public String getChiTietHoaDonString(String maHD) {
        StringBuilder sb = new StringBuilder();
        String sql = "SELECT sp.ten_san_pham, cthd.so_luong, cthd.gia_ban " +
                "FROM CHI_TIET_HOA_DON cthd " +
                "JOIN SAN_PHAM sp ON cthd.ma_san_pham = sp.ma_san_pham " +
                "WHERE cthd.ma_hoa_don = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maHD);
            ResultSet rs = ps.executeQuery();
            int i = 1;
            while (rs.next()) {
                sb.append(i++).append(". ")
                        .append(rs.getString("ten_san_pham")).append(" - ")
                        .append("SL: ").append(rs.getInt("so_luong")).append(" - ")
                        .append(String.format("%,.0f đ", rs.getDouble("gia_ban")))
                        .append("\n");
            }
        } catch (Exception e) { e.printStackTrace(); return "Lỗi DB: " + e.getMessage(); }
        return sb.length() == 0 ? "Không có món nào." : sb.toString();
    }

    public double getDoanhThuTheoNgay(LocalDate date) {
        String sql = "SELECT COALESCE(SUM(tong_tien), 0) FROM HOA_DON WHERE DATE(ngay_tao) = ? AND trang_thai = 'Hoàn thành'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, java.sql.Date.valueOf(date));
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getDouble(1);
        } catch (Exception e) { e.printStackTrace(); }
        return 0;
    }

    public int getSoDonTheoNgay(LocalDate date) {
        String sql = "SELECT COUNT(*) FROM HOA_DON WHERE DATE(ngay_tao) = ? AND trang_thai = 'Hoàn thành'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, java.sql.Date.valueOf(date));
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getInt(1);
        } catch (Exception e) { e.printStackTrace(); }
        return 0;
    }

    public int getSoLuongMonHotHomNay() {
        String sql = "SELECT SUM(c.so_luong) as sl " +
                "FROM CHI_TIET_HOA_DON c " +
                "JOIN HOA_DON h ON c.ma_hoa_don = h.ma_hoa_don " +
                "WHERE DATE(h.ngay_tao) = CURDATE() AND h.trang_thai = 'Hoàn thành' " +
                "GROUP BY c.ma_san_pham " +
                "ORDER BY sl DESC LIMIT 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt("sl");
        } catch (Exception e) {
            e.printStackTrace();
        }
        return 0;
    }
    public double getTongChiNhap(LocalDate from, LocalDate to) {
        String sql = "SELECT SUM(tong_tien_nhap) FROM LICH_SU_NHAP WHERE DATE(ngay_nhap) BETWEEN ? AND ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, java.sql.Date.valueOf(from));
            ps.setDate(2, java.sql.Date.valueOf(to));
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getDouble(1);
        } catch (Exception e) { e.printStackTrace(); }
        return 0;
    }
    public ThongKeTongHop getThongKeTongHop(LocalDate from, LocalDate to) {
        ThongKeTongHop tk = new ThongKeTongHop();

        // 1. Tính doanh thu, số đơn, giảm giá (Logic cũ của bạn)
        String sqlBanHang = "SELECT " +
                "COALESCE(SUM(tong_tien), 0) as doanh_thu, " +
                "COUNT(*) as so_don, " +
                "COALESCE(SUM(giam_gia), 0) as giam_gia " +
                "FROM HOA_DON " +
                "WHERE DATE(ngay_tao) BETWEEN ? AND ? AND trang_thai = 'Hoàn thành'";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sqlBanHang)) {
            ps.setDate(1, java.sql.Date.valueOf(from));
            ps.setDate(2, java.sql.Date.valueOf(to));
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                tk.setTongDoanhThu(rs.getDouble("doanh_thu"));
                tk.setTongSoDon(rs.getInt("so_don"));
                tk.setTongGiamGia(rs.getDouble("giam_gia"));
            }
        } catch (Exception e) { e.printStackTrace(); }

        // 2. --- THÊM ĐOẠN NÀY: Lấy tổng chi nhập ---
        tk.setTongChiNhap(getTongChiNhap(from, to));

        return tk;
    }

    public List<com.alice.cafe.model.LichSuNhap> getLichSuNhapTheoNgay(LocalDate from, LocalDate to) {
        List<com.alice.cafe.model.LichSuNhap> list = new ArrayList<>();
        // Lấy dữ liệu trong khoảng ngày chọn
        String sql = "SELECT * FROM LICH_SU_NHAP WHERE DATE(ngay_nhap) BETWEEN ? AND ? ORDER BY ngay_nhap DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, java.sql.Date.valueOf(from));
            ps.setDate(2, java.sql.Date.valueOf(to));
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new com.alice.cafe.model.LichSuNhap(
                        rs.getInt("id"),
                        rs.getString("ma_nguyen_lieu"),
                        rs.getString("ten_nguyen_lieu"),
                        rs.getDouble("so_luong_nhap"),
                        rs.getString("don_vi_tinh"),
                        rs.getDouble("tong_tien_nhap"),
                        rs.getTimestamp("ngay_nhap")
                ));
            }
        } catch (Exception e) { e.printStackTrace(); }
        return list;
    }
    // Top món hôm nay
    public List<Object[]> getTopMonHomNay(int limit) {
        List<Object[]> list = new ArrayList<>();
        String sql = "SELECT sp.ten_san_pham, SUM(ct.so_luong) as sl " +
                "FROM CHI_TIET_HOA_DON ct " +
                "JOIN HOA_DON hd ON ct.ma_hoa_don = hd.ma_hoa_don " +
                "JOIN SAN_PHAM sp ON ct.ma_san_pham = sp.ma_san_pham " +
                "WHERE DATE(hd.ngay_tao) = CURDATE() AND hd.trang_thai = 'Hoàn thành' " +
                "GROUP BY sp.ten_san_pham ORDER BY sl DESC LIMIT ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new Object[]{rs.getString(1), rs.getInt(2)});
            }
        } catch (Exception e) { e.printStackTrace(); }
        return list;
    }
    // Thêm vào trong class ThongKeDAO

    public int getSoDonHomQua() {
        String sql = "SELECT COUNT(*) FROM HOA_DON WHERE DATE(ngay_tao) = SUBDATE(CURDATE(), 1) AND trang_thai = 'Hoàn thành'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (Exception e) { e.printStackTrace(); }
        return 0;
    }

    // 1. Tính doanh thu 7 ngày gần nhất
    public double getDoanhThu7NgayQua() {
        // Lấy tổng tiền từ ngày hiện tại trừ đi 7 ngày
        String sql = "SELECT SUM(tong_tien) FROM HOA_DON " +
                "WHERE ngay_tao >= DATE_SUB(CURDATE(), INTERVAL 7 DAY) " +
                "AND trang_thai = 'Hoàn thành'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getDouble(1);
        } catch (Exception e) { e.printStackTrace(); }
        return 0;
    }

    // 2. Tính doanh thu Tháng này
    public double getDoanhThuThangNay() {
        // Lấy theo Tháng và Năm hiện tại
        String sql = "SELECT SUM(tong_tien) FROM HOA_DON " +
                "WHERE MONTH(ngay_tao) = MONTH(CURRENT_DATE()) " +
                "AND YEAR(ngay_tao) = YEAR(CURRENT_DATE()) " +
                "AND trang_thai = 'Hoàn thành'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getDouble(1);
        } catch (Exception e) { e.printStackTrace(); }
        return 0;
    }

    // 3. Đếm tổng số đơn tháng này (để báo cáo cho xịn)
    public int getSoDonThangNay() {
        String sql = "SELECT COUNT(*) FROM HOA_DON " +
                "WHERE MONTH(ngay_tao) = MONTH(CURRENT_DATE()) " +
                "AND YEAR(ngay_tao) = YEAR(CURRENT_DATE()) " +
                "AND trang_thai = 'Hoàn thành'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (Exception e) { e.printStackTrace(); }
        return 0;
    }
    public double getDoanhThuTheoThang(int thang, int nam) {
        String sql = "SELECT SUM(tong_tien) FROM HOA_DON " +
                "WHERE MONTH(ngay_tao) = ? AND YEAR(ngay_tao) = ? " +
                "AND trang_thai = 'Hoàn thành'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, thang);
            ps.setInt(2, nam);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getDouble(1);
        } catch (Exception e) { e.printStackTrace(); }
        return 0;
    }

    // Hàm đếm số đơn theo tháng và năm cụ thể
    public int getSoDonTheoThang(int thang, int nam) {
        String sql = "SELECT COUNT(*) FROM HOA_DON " +
                "WHERE MONTH(ngay_tao) = ? AND YEAR(ngay_tao) = ? " +
                "AND trang_thai = 'Hoàn thành'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, thang);
            ps.setInt(2, nam);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getInt(1);
        } catch (Exception e) { e.printStackTrace(); }
        return 0;
    }

    // 1. Tính tổng chi phí nhập hàng theo Tháng/Năm
    public double getChiPhiNhapTheoThang(int thang, int nam) {
        String sql = "SELECT SUM(tong_tien_nhap) FROM LICH_SU_NHAP " +
                "WHERE MONTH(ngay_nhap) = ? AND YEAR(ngay_nhap) = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, thang);
            ps.setInt(2, nam);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getDouble(1);
        } catch (Exception e) { e.printStackTrace(); }
        return 0;
    }

    // 2. Lấy 5 lần nhập hàng gần nhất (để báo cáo chi tiết)
    public String getLichSuNhapGanDay() {
        StringBuilder sb = new StringBuilder();
        String sql = "SELECT ten_nguyen_lieu, so_luong_nhap, don_vi_tinh, tong_tien_nhap, ngay_nhap " +
                "FROM LICH_SU_NHAP ORDER BY ngay_nhap DESC LIMIT 5";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                sb.append("- ")
                        .append(rs.getString("ten_nguyen_lieu")).append(": ")
                        .append(rs.getDouble("so_luong_nhap")).append(rs.getString("don_vi_tinh"))
                        .append(" (").append(String.format("%,.0f", rs.getDouble("tong_tien_nhap"))).append("đ)")
                        .append("\n");
            }
        } catch (Exception e) { e.printStackTrace(); }
        return sb.length() > 0 ? sb.toString() : "Chưa có lịch sử nhập hàng.";
    }

    // 3. (Optional) Tổng nhập tháng này (để hiện mặc định)
    public double getChiPhiNhapThangNay() {
        return getChiPhiNhapTheoThang(LocalDate.now().getMonthValue(), LocalDate.now().getYear());
    }

    public String getTopBanChay() {
        StringBuilder sb = new StringBuilder();
        // SQL vẫn giữ nguyên vì database Boss đặt tên cột là gì mình phải theo đó
        String sql = "SELECT sp.ten_san_pham, SUM(c.so_luong) as tong_sl " +
                "FROM CHI_TIET_HOA_DON c " +
                "JOIN SAN_PHAM sp ON c.ma_san_pham = sp.ma_san_pham " +
                "JOIN HOA_DON hd ON c.ma_hoa_don = hd.ma_hoa_don " +
                "WHERE MONTH(hd.ngay_tao) = MONTH(CURRENT_DATE()) " +
                "AND YEAR(hd.ngay_tao) = YEAR(CURRENT_DATE()) " +
                "GROUP BY sp.ten_san_pham " +
                "ORDER BY tong_sl DESC LIMIT 5";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            int i = 1;
            while (rs.next()) {
                // SỬA Ở ĐÂY: Thêm chữ "Ly" vào
                sb.append(i++).append(". ").append(rs.getString("ten_san_pham"))
                        .append(" (đã bán ").append(rs.getInt("tong_sl")).append(" ly)\n");
            }
        } catch (Exception e) {}
        return sb.length() > 0 ? sb.toString() : "Tháng này chưa bán được ly nào.";
    }

    public String getTopMonE() {
        StringBuilder sb = new StringBuilder();
        String sql = "SELECT sp.ten_san_pham, SUM(c.so_luong) as tong_sl " +
                "FROM CHI_TIET_HOA_DON c " +
                "JOIN SAN_PHAM sp ON c.ma_san_pham = sp.ma_san_pham " +
                "JOIN HOA_DON hd ON c.ma_hoa_don = hd.ma_hoa_don " +
                "WHERE MONTH(hd.ngay_tao) = MONTH(CURRENT_DATE()) " +
                "GROUP BY sp.ten_san_pham " +
                "ORDER BY tong_sl ASC LIMIT 5";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                // SỬA Ở ĐÂY: Dùng từ "Ly"
                sb.append("- ").append(rs.getString("ten_san_pham"))
                        .append(" (mới đi được ").append(rs.getInt("tong_sl")).append(" ly)\n");
            }
        } catch (Exception e) {}
        return sb.toString();
    }

}