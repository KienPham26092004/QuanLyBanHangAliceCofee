package com.alice.cafe.dao;

import com.alice.cafe.database.DBConnection;
import com.alice.cafe.model.GioHangItem;
import com.alice.cafe.model.HoaDon;
import com.alice.cafe.model.Topping;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class HoaDonDAO {

    // =========================================================================
    // 1. LẤY DANH SÁCH HÓA ĐƠN
    // =========================================================================
    public List<HoaDon> getAllHoaDon() {
        List<HoaDon> list = new ArrayList<>();
        // CHỈ SELECT những cột thực sự có trong SQL của bạn
        String sql = "SELECT hd.*, nv.ho_ten, kh.ten_khach_hang, b.ten_ban FROM HOA_DON hd " +
                "LEFT JOIN NHAN_VIEN nv ON hd.ma_nhan_vien = nv.ma_nhan_vien " +
                "LEFT JOIN KHACH_HANG kh ON hd.sdt_khach = kh.sdt " +
                "LEFT JOIN BAN b ON hd.ma_ban = b.ma_ban " +
                "ORDER BY hd.ngay_tao DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                // Dùng constructor rỗng để không bị lỗi "no suitable constructor"
                HoaDon hd = new HoaDon();

                hd.setMaHoaDon(rs.getString("ma_hoa_don"));
                hd.setNgayTao(rs.getTimestamp("ngay_tao").toLocalDateTime());

                double tongTien = rs.getDouble("tong_tien");
                double giamGia = rs.getDouble("giam_gia");

                hd.setTongTien(tongTien);
                hd.setGiamGia(giamGia);

                // TỰ TÍNH THỰC THU (Không lấy từ DB)
                hd.setThucThu(tongTien - giamGia);

                hd.setTenNhanVien(rs.getString("ho_ten"));
                hd.setMaVoucher(rs.getString("ma_voucher"));

                // Xử lý hiển thị tên khách
                String tenKhach = rs.getString("ten_khach_hang");
                if (tenKhach == null) tenKhach = "Khách lẻ";
                String tenBan = rs.getString("ten_ban");
                hd.setTenKhach(tenKhach + (tenBan != null ? " (" + tenBan + ")" : " (Mang về)"));

                hd.setTrangThai(rs.getString("trang_thai"));
                hd.setSdtKhach(rs.getString("sdt_khach"));
                hd.setMaBan(rs.getString("ma_ban"));

                list.add(hd);
            }
        } catch (Exception e) { e.printStackTrace(); }
        return list;
    }

    // =========================================================================
    // 2. THÊM HÓA ĐƠN MỚI
    // =========================================================================
    public boolean addHoaDon(String maHD, String maNV, String sdtKhach, String maBan,
                             double tongTien, double giamGia, List<GioHangItem> listItems,
                             String trangThai, String maVoucher) { // 1. Thêm tham số maVoucher
        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            // A. Insert HOA_DON (Thêm cột ma_voucher vào câu SQL)
            String sqlHD = "INSERT INTO HOA_DON(ma_hoa_don, ngay_tao, ma_nhan_vien, sdt_khach, ma_ban, " +
                    "tong_tien, giam_gia, trang_thai, ma_voucher) " + // Thêm ma_voucher
                    "VALUES(?, NOW(), ?, ?, ?, ?, ?, ?, ?)";

            try (PreparedStatement ps = conn.prepareStatement(sqlHD)) {
                ps.setString(1, maHD);
                ps.setString(2, maNV);

                // Xử lý SDT khách
                if (sdtKhach == null || sdtKhach.trim().isEmpty()) ps.setNull(3, Types.VARCHAR);
                else ps.setString(3, sdtKhach);

                // Xử lý Bàn và cập nhật trạng thái bàn
                if (maBan == null || maBan.trim().isEmpty()) {
                    ps.setNull(4, Types.VARCHAR);
                    // Nếu là mang về, không cần động vào bảng BAN
                } else {
                    ps.setString(4, maBan);
                    // CỨ CÓ CHỌN BÀN là set "Có người", bất kể đã trả tiền (Hoàn thành) hay chưa
                    updateTrangThaiBan(conn, maBan, "Có người");
                }

                ps.setDouble(5, tongTien);
                ps.setDouble(6, giamGia);
                ps.setString(7, trangThai);

                // 2. Xử lý mã Voucher (Nếu không có thì lưu NULL)
                if (maVoucher == null || maVoucher.trim().isEmpty()) {
                    ps.setNull(8, Types.VARCHAR);
                } else {
                    ps.setString(8, maVoucher);
                }

                ps.executeUpdate();
            }

            // B. Insert Chi Tiết + Trừ kho (Cả món & Topping) - Giữ nguyên hàm cũ của bạn
            insertChiTietAndTruKho(conn, maHD, listItems);

            // C. Tang luot dung voucher TRONG CUNG TRANSACTION
            // (tranh deadlock do InnoDB lock row VOUCHER khi INSERT HOA_DON co FK)
            if (maVoucher != null && !maVoucher.trim().isEmpty()) {
                String sqlVoucher = "UPDATE VOUCHER SET da_dung = da_dung + 1, " +
                        "trang_thai = CASE WHEN da_dung + 1 >= so_luong THEN 0 ELSE trang_thai END " +
                        "WHERE ma_voucher = ?";
                try (PreparedStatement psV = conn.prepareStatement(sqlVoucher)) {
                    psV.setString(1, maVoucher);
                    psV.executeUpdate();
                }
            }

            conn.commit(); // Xác nhận giao dịch thành công
            return true;
        } catch (Exception e) {
            try {
                if(conn != null) conn.rollback(); // Quay xe nếu có lỗi
            } catch(SQLException ex) {
                ex.printStackTrace();
            }
            e.printStackTrace();
            return false;
        } finally {
            try {
                if(conn != null) conn.close();
            } catch(SQLException e) {
                e.printStackTrace();
            }
        }
    }

    // =========================================================================
    // 3. CẬP NHẬT HÓA ĐƠN (Đã sửa lỗi hoàn kho Topping)
    // =========================================================================
    // Thêm String maVoucher vào tham số cuối cùng (Tổng cộng 7 tham số)
    public boolean updateHoaDon(String maHD, String maBan, String trangThai, List<GioHangItem> newList, double tongTien, double giamGia, String maVoucher) {
        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            // A. HOÀN KHO CŨ (+)
            // 1. Hoàn kho món chính
            tacDongKhoMonChinh(conn, maHD, "+");
            // 2. Hoàn kho Topping
            hoanKhoTopping(conn, maHD);

            // B. XÓA DỮ LIỆU CŨ
            // 1. Xóa bảng Topping trước
            xoaToppingCuCuaHoaDon(conn, maHD);

            // 2. Xóa bảng Chi tiết hóa đơn
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM CHI_TIET_HOA_DON WHERE ma_hoa_don = ?")) {
                ps.setString(1, maHD);
                ps.executeUpdate();
            }

            // C. THÊM DỮ LIỆU MỚI & TRỪ KHO LẠI (-)
            insertChiTietAndTruKho(conn, maHD, newList);

            // D. UPDATE THÔNG TIN HÓA ĐƠN (Đã bổ sung ma_voucher)
            String sqlUpdate = "UPDATE HOA_DON SET tong_tien=?, giam_gia=?, trang_thai=?, ma_ban=?, ma_voucher=? WHERE ma_hoa_don=?";
            try (PreparedStatement ps = conn.prepareStatement(sqlUpdate)) {
                ps.setDouble(1, tongTien);
                ps.setDouble(2, giamGia);
                ps.setString(3, trangThai);

                // Xử lý mã bàn (null)
                if (maBan == null || maBan.isEmpty()) ps.setNull(4, java.sql.Types.VARCHAR);
                else ps.setString(4, maBan);

                // --- MỚI: Xử lý mã Voucher (null) ---
                if (maVoucher == null || maVoucher.isEmpty()) ps.setNull(5, java.sql.Types.VARCHAR);
                else ps.setString(5, maVoucher);

                ps.setString(6, maHD);
                ps.executeUpdate();
            }

            // E. XỬ LÝ TRẠNG THÁI BÀN
            if (maBan != null && !maBan.isEmpty()) {
                // Luôn giữ trạng thái Có người khi đơn hàng vẫn còn gắn với bàn này
                updateTrangThaiBan(conn, maBan, "Có người");
            }

            conn.commit();
            return true;
        } catch (Exception e) {
            try { if(conn != null) conn.rollback(); } catch(SQLException ex) {}
            e.printStackTrace();
            return false;
        } finally {
            try { if(conn != null) conn.close(); } catch(SQLException e) {}
        }
    }

    // =========================================================================
    // 4. XÓA HÓA ĐƠN (Đã sửa lỗi hoàn kho Topping)
    // =========================================================================
    public boolean deleteHoaDon(String maHD,boolean hoanKho) {
        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            // A. HOÀN KHO (+)
            if (hoanKho) {
                tacDongKhoMonChinh(conn, maHD, "+"); // Hoàn món chính
                hoanKhoTopping(conn, maHD);          // Hoàn topping -> Mới thêm
            }
            // B. XÓA DỮ LIỆU
            xoaToppingCuCuaHoaDon(conn, maHD); // Xóa topping trước

            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM CHI_TIET_HOA_DON WHERE ma_hoa_don = ?")) {
                ps.setString(1, maHD);
                ps.executeUpdate();
            }

            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM HOA_DON WHERE ma_hoa_don = ?")) {
                ps.setString(1, maHD);
                ps.executeUpdate();
            }

            conn.commit();
            return true;
        } catch (Exception e) {
            try { if(conn != null) conn.rollback(); } catch(SQLException ex) {}
            e.printStackTrace();
            return false;
        } finally {
            try { if(conn != null) conn.close(); } catch(SQLException e) {}
        }
    }

    // =========================================================================
    // 5. LẤY CHI TIẾT (Cho chức năng Sửa)
    // =========================================================================
    public List<GioHangItem> getChiTiet(String maHD) {
        List<GioHangItem> list = new ArrayList<>();
        Connection conn = DBConnection.getConnection();

        // --- SỬA CÂU QUERY: Thêm sp.hinh_anh ---
        String sqlChinh = "SELECT ct.*, sp.ten_san_pham, sp.hinh_anh " +
                "FROM CHI_TIET_HOA_DON ct " +
                "JOIN SAN_PHAM sp ON ct.ma_san_pham = sp.ma_san_pham " +
                "WHERE ct.ma_hoa_don = ?";

        String sqlTopping = "SELECT t.ma_topping, t.ten_topping, ctt.gia_ban " +
                "FROM CHI_TIET_TOPPING ctt " +
                "JOIN TOPPING t ON ctt.ma_topping = t.ma_topping " +
                "WHERE ctt.ma_chi_tiet = ?";

        try (PreparedStatement ps = conn.prepareStatement(sqlChinh)) {
            ps.setString(1, maHD);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                GioHangItem item = new GioHangItem();
                String maChiTiet = rs.getString("ma_chi_tiet");

                item.setMaSanPham(rs.getString("ma_san_pham"));
                item.setTenSanPham(rs.getString("ten_san_pham"));
                item.setSoLuong(rs.getInt("so_luong"));
                item.setDonGia(rs.getDouble("gia_ban"));
                item.setSize(rs.getString("kich_co"));
                item.setGiaSize(0);

                // --- LẤY HÌNH ẢNH ---
                item.setHinhAnh(rs.getString("hinh_anh"));
                // -------------------

                List<Topping> listTop = new ArrayList<>();
                try (PreparedStatement psTop = conn.prepareStatement(sqlTopping)) {
                    psTop.setString(1, maChiTiet);
                    ResultSet rsTop = psTop.executeQuery();
                    while (rsTop.next()) {
                        listTop.add(new Topping(
                                rsTop.getString("ma_topping"),
                                rsTop.getString("ten_topping"),
                                rsTop.getDouble("gia_ban") // Lấy giá lúc bán
                        ));
                    }
                }
                item.setDsTopping(listTop);
                item.tinhThanhTien();
                list.add(item);
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            try { if(conn != null) conn.close(); } catch (SQLException e) {}
        }
        return list;
    }

    // =========================================================================
    // 6. CÁC HÀM PHỤ TRỢ (PRIVATE)
    // =========================================================================

    private void updateTrangThaiBan(Connection conn, String maBan, String trangThai) throws SQLException {
        String sql = "UPDATE BAN SET trang_thai = ? WHERE ma_ban = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, trangThai);
            ps.setString(2, maBan);
            ps.executeUpdate();
        }
    }

    private void xoaToppingCuCuaHoaDon(Connection conn, String maHD) throws SQLException {
        String sql = "DELETE FROM CHI_TIET_TOPPING WHERE ma_chi_tiet IN (SELECT ma_chi_tiet FROM CHI_TIET_HOA_DON WHERE ma_hoa_don = ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maHD);
            ps.executeUpdate();
        }
    }

    private void insertChiTietAndTruKho(Connection conn, String maHD, List<GioHangItem> items) throws SQLException {
        String sqlChiTiet = "INSERT INTO CHI_TIET_HOA_DON (ma_chi_tiet, ma_hoa_don, ma_san_pham, so_luong, gia_ban, thanh_tien, kich_co) VALUES (?, ?, ?, ?, ?, ?, ?)";
        String sqlTopping = "INSERT INTO CHI_TIET_TOPPING (ma_chi_tiet, ma_topping, gia_ban) VALUES (?, ?, ?)";

        try (PreparedStatement ps = conn.prepareStatement(sqlChiTiet);
             PreparedStatement psTop = conn.prepareStatement(sqlTopping)) {

            for (GioHangItem item : items) {
                String maChiTiet = UUID.randomUUID().toString();

                ps.setString(1, maChiTiet);
                ps.setString(2, maHD);
                ps.setString(3, item.getMaSanPham());
                ps.setInt(4, item.getSoLuong());
                ps.setDouble(5, item.getDonGia() + item.getGiaSize());
                ps.setDouble(6, item.getThanhTien());
                ps.setString(7, item.getSize());
                ps.addBatch();

                if (item.getDsTopping() != null) {
                    for (Topping t : item.getDsTopping()) {
                        psTop.setString(1, maChiTiet);
                        psTop.setString(2, t.getMaTopping());
                        psTop.setDouble(3, t.getGiaTopping());
                        psTop.addBatch();

                        // Trừ kho nguyên liệu Topping
                        updateKhoTheoCongThuc(conn, "ma_topping", t.getMaTopping(), item.getSoLuong(), "-");
                    }
                }
                // Trừ kho món chính
                updateKhoTheoCongThuc(conn, "ma_san_pham", item.getMaSanPham(), item.getSoLuong(), "-");
            }
            ps.executeBatch();
            psTop.executeBatch();
        }
    }

    // --- HÀM MỚI: HOÀN KHO CHO TOPPING ---
    private void hoanKhoTopping(Connection conn, String maHD) throws SQLException {
        // Query: Lấy tất cả topping thuộc hóa đơn này
        // Join CHI_TIET_TOPPING với CHI_TIET_HOA_DON để biết topping đó thuộc hóa đơn nào và SỐ LƯỢNG LY là bao nhiêu
        String sql = "SELECT tp.ma_topping, hd_ct.so_luong " +
                "FROM CHI_TIET_TOPPING tp " +
                "JOIN CHI_TIET_HOA_DON hd_ct ON tp.ma_chi_tiet = hd_ct.ma_chi_tiet " +
                "WHERE hd_ct.ma_hoa_don = ?";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maHD);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                String maTopping = rs.getString("ma_topping");
                int soLuongLy = rs.getInt("so_luong");

                // Cộng (+) trả lại kho
                updateKhoTheoCongThuc(conn, "ma_topping", maTopping, soLuongLy, "+");
            }
        }
    }

    // Hàm hoàn kho món chính (Đổi tên từ tacDongKho cũ)
    private void tacDongKhoMonChinh(Connection conn, String maHD, String operator) throws SQLException {
        String sql = "SELECT ma_san_pham, so_luong FROM CHI_TIET_HOA_DON WHERE ma_hoa_don = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maHD);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                updateKhoTheoCongThuc(conn, "ma_san_pham", rs.getString("ma_san_pham"), rs.getInt("so_luong"), operator);
            }
        }
    }

    // HÀM CHUNG: Cập nhật kho (Dùng được cho cả Món Chính và Topping)
    // colID: "ma_san_pham" hoặc "ma_topping"
    private void updateKhoTheoCongThuc(Connection conn, String colID, String maID, int soLuongBan, String operator) throws SQLException {
        String sql = "SELECT ma_nguyen_lieu, so_luong_can FROM CONG_THUC WHERE " + colID + " = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maID);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                String maNL = rs.getString("ma_nguyen_lieu");
                double luongCan = rs.getDouble("so_luong_can") * soLuongBan;

                String sqlKho = "UPDATE NGUYEN_LIEU SET so_luong_ton = so_luong_ton " + operator + " ? WHERE ma_nguyen_lieu = ?";
                try (PreparedStatement psKho = conn.prepareStatement(sqlKho)) {
                    psKho.setDouble(1, luongCan);
                    psKho.setString(2, maNL);
                    psKho.executeUpdate();
                }
            }
        }
    }

    // =========================================================================
    // 7. KIỂM TRA TỒN KHO TRƯỚC KHI THÊM SẢN PHẨM
    // =========================================================================

    /**
     * Kiểm tra tồn kho cho 1 sản phẩm (thêm thêm soLuongThem ly vào giỏ đang có soLuongHienTai ly).
     * Trả về tên nguyên liệu bị thiếu, hoặc null nếu đủ kho.
     */
    public String kiemTraKhoCuaMon(String maSanPham, int soLuongThem, int soLuongHienTai) {
        // Tổng số lượng sẽ bán = đang có trong giỏ + thêm mới
        int tongSoLuong = soLuongHienTai + soLuongThem;
        String sql = "SELECT ct.so_luong_can, nl.ten_nguyen_lieu, nl.so_luong_ton " +
                "FROM CONG_THUC ct " +
                "JOIN NGUYEN_LIEU nl ON ct.ma_nguyen_lieu = nl.ma_nguyen_lieu " +
                "WHERE ct.ma_san_pham = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maSanPham);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                double canDung   = rs.getDouble("so_luong_can") * tongSoLuong;
                double tonKho    = rs.getDouble("so_luong_ton");
                String tenNL     = rs.getString("ten_nguyen_lieu");
                if (canDung > tonKho) return tenNL; // Trả về tên NL bị thiếu
            }
        } catch (Exception e) { e.printStackTrace(); }
        return null; // Đủ kho
    }

    /**
     * Kiểm tra toàn bộ giỏ hàng trước khi lưu hóa đơn.
     * Trả về thông báo lỗi nếu thiếu kho, null nếu đủ hết.
     */
    public String kiemTraDuKho(List<GioHangItem> items) {
        // Gom nhóm: maSanPham -> tổng số lượng (để xử lý trùng sản phẩm khác size/topping)
        java.util.Map<String, Integer> mapSP  = new java.util.LinkedHashMap<>();
        java.util.Map<String, Integer> mapTop = new java.util.LinkedHashMap<>();

        for (GioHangItem item : items) {
            mapSP.merge(item.getMaSanPham(), item.getSoLuong(), Integer::sum);
            if (item.getDsTopping() != null) {
                for (Topping t : item.getDsTopping()) {
                    mapTop.merge(t.getMaTopping(), item.getSoLuong(), Integer::sum);
                }
            }
        }

        String sqlCheck = "SELECT ct.so_luong_can, nl.ten_nguyen_lieu, nl.so_luong_ton " +
                "FROM CONG_THUC ct " +
                "JOIN NGUYEN_LIEU nl ON ct.ma_nguyen_lieu = nl.ma_nguyen_lieu " +
                "WHERE ct.%s = ?";

        try (Connection conn = DBConnection.getConnection()) {
            // Kiểm tra món chính
            for (java.util.Map.Entry<String, Integer> e : mapSP.entrySet()) {
                try (PreparedStatement ps = conn.prepareStatement(
                        String.format(sqlCheck, "ma_san_pham"))) {
                    ps.setString(1, e.getKey());
                    ResultSet rs = ps.executeQuery();
                    while (rs.next()) {
                        double canDung = rs.getDouble("so_luong_can") * e.getValue();
                        double tonKho  = rs.getDouble("so_luong_ton");
                        if (canDung > tonKho)
                            return "Nguyên liệu \"" + rs.getString("ten_nguyen_lieu") + "\" không đủ để hoàn thành đơn hàng!";
                    }
                }
            }
            // Kiểm tra topping
            for (java.util.Map.Entry<String, Integer> e : mapTop.entrySet()) {
                try (PreparedStatement ps = conn.prepareStatement(
                        String.format(sqlCheck, "ma_topping"))) {
                    ps.setString(1, e.getKey());
                    ResultSet rs = ps.executeQuery();
                    while (rs.next()) {
                        double canDung = rs.getDouble("so_luong_can") * e.getValue();
                        double tonKho  = rs.getDouble("so_luong_ton");
                        if (canDung > tonKho)
                            return "Nguyên liệu topping \"" + rs.getString("ten_nguyen_lieu") + "\" không đủ!";
                    }
                }
            }
        } catch (Exception e) { e.printStackTrace(); }
        return null; // Đủ hết
    }

    public boolean traBanTrong(String maBan) {
        // Nếu dùng N'Trống' (SQL Server) hoặc 'Trống' (MySQL) trực tiếp thì chỉ cần 1 dấu hỏi cho ma_ban
        String sql = "UPDATE BAN SET trang_thai = 'Trống' WHERE ma_ban = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, maBan);

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}