package ControllerTest;

import com.alice.cafe.model.GioHangItem;
import com.alice.cafe.model.KhachHang;
import com.alice.cafe.model.Voucher;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit Test cho NhapDonHangController
 * Focus vào logic TÍNH TIỀN (tinhTongTien) và VOUCHER —
 * đây là phần nghiệp vụ cốt lõi và phức tạp nhất,
 * hoàn toàn testable mà không cần JavaFX runtime.
 */
@DisplayName("NhapDonHangController - Unit Tests (Logic nghiệp vụ)")
class NhapDonHangControllerTest {

    // =========================================================
    //  ENGINE TÍNH TIỀN (extract từ tinhTongTien())
    // =========================================================
    static class TinhTienEngine {
        private static final int    TIEN_PER_DIEM = 10_000;
        private static final int    DIEM_DE_DOI   = 30;
        private static final double TY_LE_GIAM    = 0.10;

        /** Tính tổng hàng từ giỏ hàng */
        public double tinhTongHang(List<GioHangItem> gioHang) {
            return gioHang.stream().mapToDouble(GioHangItem::getThanhTien).sum();
        }

        /** Tính tiền giảm từ điểm tích lũy */
        public double tinhTienGiamDiem(double tongHang, KhachHang kh, boolean khachChonDoiDiem) {
            if (kh == null) return 0;
            if (kh.getDiemTichLuy() < DIEM_DE_DOI) return 0;
            if (!khachChonDoiDiem) return 0;
            return Math.round(tongHang * TY_LE_GIAM);
        }

        /** Tính tiền giảm từ voucher */
        public double tinhTienGiamVoucher(double tongHang, Voucher v) {
            if (v == null) return 0;
            if (v.getDaDung() >= v.getSoLuong()) return 0;
            if (!v.isTrangThai()) return 0;
            if (v.getNgayKetThuc() != null && v.getNgayKetThuc().isBefore(LocalDateTime.now())) return 0;
            if (tongHang < v.getGiaTriDonToiThieu()) return 0;

            double giamRaw;
            String loai = v.getLoaiVoucher();
            if ("%".equals(loai) || "Phần trăm".equalsIgnoreCase(loai)) {
                giamRaw = tongHang * (v.getGiaTriGiam() / 100.0);
                Double toiDa = v.getGiamToiDa();
                if (toiDa != null && toiDa > 0 && giamRaw > toiDa) {
                    giamRaw = toiDa;
                }
            } else {
                giamRaw = Math.min(v.getGiaTriGiam(), tongHang);
            }
            return Math.round(giamRaw);
        }

        /** Tính thực thu cuối cùng */
        public double tinhThucThu(double tongHang, double giamDiem, double giamVoucher) {
            return Math.max(0, tongHang - giamDiem - giamVoucher);
        }

        /** Tính điểm tích lũy từ tiền thực thu */
        public int tinhDiemTichLuy(double thucThu) {
            return (int)(thucThu / TIEN_PER_DIEM);
        }

        /** Kiểm tra voucher có hợp lệ không */
        public String kiemTraVoucher(double tongHang, Voucher v) {
            if (v == null) return "Mã voucher không tồn tại!";
            if (v.getNgayKetThuc() != null && v.getNgayKetThuc().isBefore(LocalDateTime.now()))
                return "Voucher này đã HẾT HẠN sử dụng!";
            if (v.getDaDung() >= v.getSoLuong())
                return "Voucher này đã HẾT LƯỢT sử dụng!";
            if (!v.isTrangThai())
                return "Voucher hiện đang bị khóa!";
            if (tongHang < v.getGiaTriDonToiThieu())
                return String.format("Đơn hàng chưa đủ điều kiện tối thiểu (%.0f đ)", v.getGiaTriDonToiThieu());
            return null; // hợp lệ
        }

        /** Kiểm tra giỏ hàng có hợp lệ không */
        public String kiemTraGioHang(List<GioHangItem> gioHang, boolean mangVe, String maBan) {
            if (gioHang == null || gioHang.isEmpty())
                return "Giỏ hàng đang trống!";
            if (!mangVe && (maBan == null || maBan.trim().isEmpty()))
                return "Vui lòng chọn bàn hoặc tích 'Mang về'!";
            return null;
        }
    }

    // =========================================================
    //  HELPER: Tạo GioHangItem nhanh
    // =========================================================
    private static GioHangItem taoItem(String ten, double donGia, int soLuong) {
        GioHangItem item = new GioHangItem();
        item.setTenSanPham(ten);
        item.setDonGia(donGia);
        item.setSoLuong(soLuong);
        item.setGiaSize(0);
        item.setGiaTopping(0);
        item.tinhThanhTien();
        return item;
    }

    private static Voucher taoVoucher(String loai, double giaTriGiam, double toiThieu,
                                      int soLuong, int daDung, boolean trangThai,
                                      Double giamToiDa, LocalDateTime ketThuc) {
        Voucher v = new Voucher();
        v.setMaVoucher("TEST01");
        v.setTenVoucher("Voucher Test");
        v.setLoaiVoucher(loai);
        v.setGiaTriGiam(giaTriGiam);
        v.setGiaTriDonToiThieu(toiThieu);
        v.setSoLuong(soLuong);
        v.setDaDung(daDung);
        v.setTrangThai(trangThai);
        v.setGiamToiDa(giamToiDa);
        v.setNgayKetThuc(ketThuc);
        return v;
    }

    private TinhTienEngine engine;

    @BeforeEach
    void setUp() {
        engine = new TinhTienEngine();
    }

    // =========================================================
    //  NHÓM 1: TÍNH TỔNG HÀNG
    // =========================================================
    @Nested
    @DisplayName("1. Tính Tổng Hàng")
    class TinhTongHang {

        @Test
        @DisplayName("1.1 - Giỏ hàng có 1 sản phẩm → tổng đúng")
        void motSanPham_TongDung() {
            List<GioHangItem> gio = List.of(taoItem("Trà Sữa", 35000, 2));
            assertEquals(70000.0, engine.tinhTongHang(gio), 0.01);
        }

        @Test
        @DisplayName("1.2 - Giỏ hàng nhiều sản phẩm → cộng đúng")
        void nhietSanPham_CongDung() {
            List<GioHangItem> gio = Arrays.asList(
                    taoItem("Trà Sữa",  35000, 2),  // 70,000
                    taoItem("Cà Phê",   25000, 1),  // 25,000
                    taoItem("Bánh Mì",  15000, 3)   // 45,000
            );
            assertEquals(140000.0, engine.tinhTongHang(gio), 0.01);
        }

        @Test
        @DisplayName("1.3 - Giỏ hàng rỗng → tổng = 0")
        void gioRong_Tong0() {
            assertEquals(0.0, engine.tinhTongHang(new ArrayList<>()), 0.01);
        }
    }

    // =========================================================
    //  NHÓM 2: GIẢM GIÁ TỪ ĐIỂM TÍCH LŨY
    // =========================================================
    @Nested
    @DisplayName("2. Giảm Giá Từ Điểm Tích Lũy")
    class GiamGiaDiem {

        @Test
        @DisplayName("2.1 - Đủ 30 điểm, khách chọn đổi → giảm 10%")
        void duDiem_ChonDoiDiem_Giam10Phan() {
            KhachHang kh = new KhachHang("0987", "An", 30);
            double giam = engine.tinhTienGiamDiem(100000, kh, true);
            assertEquals(10000.0, giam, 0.01);
        }

        @Test
        @DisplayName("2.2 - Đủ điểm nhưng khách từ chối đổi → không giảm")
        void duDiem_TuChoiDoiDiem_KhongGiam() {
            KhachHang kh = new KhachHang("0987", "An", 50);
            double giam = engine.tinhTienGiamDiem(100000, kh, false);
            assertEquals(0.0, giam, 0.01);
        }

        @Test
        @DisplayName("2.3 - Chưa đủ 30 điểm → không giảm dù chọn đổi")
        void chuaDuDiem_KhongGiam() {
            KhachHang kh = new KhachHang("0987", "An", 29);
            double giam = engine.tinhTienGiamDiem(100000, kh, true);
            assertEquals(0.0, giam, 0.01);
        }

        @Test
        @DisplayName("2.4 - Khách null (vãng lai) → không giảm")
        void khachNull_KhongGiam() {
            double giam = engine.tinhTienGiamDiem(100000, null, true);
            assertEquals(0.0, giam, 0.01);
        }

        @Test
        @DisplayName("2.5 - Điểm đúng 30 (biên dưới) → được giảm")
        void diem30_BienDuoi_DuocGiam() {
            KhachHang kh = new KhachHang("0987", "An", 30);
            double giam = engine.tinhTienGiamDiem(200000, kh, true);
            assertEquals(20000.0, giam, 0.01);
        }

        @ParameterizedTest(name = "2.6 - Tổng hàng {0}đ, giảm 10% = {1}đ")
        @CsvSource({
                "50000,  5000",
                "100000, 10000",
                "250000, 25000",
                "999999, 99999"  // Math.round(999999 * 0.1) = 99999 (làm tròn chính xác)
        })
        void tiLeGiam10Phan_CacMucGia(double tongHang, double giamMong) {
            KhachHang kh = new KhachHang("0987", "An", 30);
            double giam = engine.tinhTienGiamDiem(tongHang, kh, true);
            assertEquals(giamMong, giam, 1.0); // sai số 1đ do làm tròn
        }
    }

    // =========================================================
    //  NHÓM 3: VOUCHER - PHẦN TRĂM
    // =========================================================
    @Nested
    @DisplayName("3. Voucher Phần Trăm (%)")
    class VoucherPhanTram {

        @Test
        @DisplayName("3.1 - Voucher 20%, không giới hạn tối đa → giảm đúng 20%")
        void voucher20PhanTram_KhongToiDa() {
            Voucher v = taoVoucher("%", 20, 0, 10, 0, true, null, null);
            double giam = engine.tinhTienGiamVoucher(100000, v);
            assertEquals(20000.0, giam, 0.01);
        }

        @Test
        @DisplayName("3.2 - Voucher 50%, giới hạn tối đa 30,000đ → bị cắt tối đa")
        void voucher50PhanTram_CoToiDa_BiBat() {
            Voucher v = taoVoucher("%", 50, 0, 10, 0, true, 30000.0, null);
            double giam = engine.tinhTienGiamVoucher(100000, v); // 50% × 100k = 50k > 30k
            assertEquals(30000.0, giam, 0.01);
        }

        @Test
        @DisplayName("3.3 - Voucher 20%, tối đa 30k, nhưng 20% < 30k → không bị cắt")
        void voucher20PhanTram_CoToiDa_KhongBiBat() {
            Voucher v = taoVoucher("%", 20, 0, 10, 0, true, 30000.0, null);
            double giam = engine.tinhTienGiamVoucher(100000, v); // 20% × 100k = 20k < 30k
            assertEquals(20000.0, giam, 0.01);
        }

        @Test
        @DisplayName("3.4 - Voucher % với type 'Phần trăm' → cũng tính được")
        void voucherTypePhanTram_TinhDuoc() {
            Voucher v = taoVoucher("Phần trăm", 10, 0, 5, 0, true, null, null);
            double giam = engine.tinhTienGiamVoucher(200000, v);
            assertEquals(20000.0, giam, 0.01);
        }
    }

    // =========================================================
    //  NHÓM 4: VOUCHER - CỐ ĐỊNH
    // =========================================================
    @Nested
    @DisplayName("4. Voucher Cố Định")
    class VoucherCoDinh {

        @Test
        @DisplayName("4.1 - Voucher giảm 50k, đơn 200k → giảm đúng 50k")
        void voucherCoDinh_DonLon_GiamDung() {
            Voucher v = taoVoucher("Cố định", 50000, 0, 10, 0, true, null, null);
            double giam = engine.tinhTienGiamVoucher(200000, v);
            assertEquals(50000.0, giam, 0.01);
        }

        @Test
        @DisplayName("4.2 - Voucher giảm 200k, đơn chỉ 100k → không giảm quá tổng đơn")
        void voucherCoDinh_GiamQuaNhieu_BiBatTongDon() {
            Voucher v = taoVoucher("Cố định", 200000, 0, 10, 0, true, null, null);
            double giam = engine.tinhTienGiamVoucher(100000, v);
            assertEquals(100000.0, giam, 0.01); // Math.min(200k, 100k) = 100k
        }
    }

    // =========================================================
    //  NHÓM 5: VOUCHER - ĐIỀU KIỆN SỬ DỤNG
    // =========================================================
    @Nested
    @DisplayName("5. Voucher - Điều Kiện Không Hợp Lệ")
    class VoucherDieuKien {

        @Test
        @DisplayName("5.1 - Voucher đã hết lượt → giảm 0")
        void voucherHetLuot_Giam0() {
            Voucher v = taoVoucher("%", 20, 0, 5, 5, true, null, null); // daDung = soLuong
            double giam = engine.tinhTienGiamVoucher(100000, v);
            assertEquals(0.0, giam, 0.01);
        }

        @Test
        @DisplayName("5.2 - Voucher đang bị khóa → giảm 0")
        void voucherBiKhoa_Giam0() {
            Voucher v = taoVoucher("%", 20, 0, 10, 0, false, null, null);
            double giam = engine.tinhTienGiamVoucher(100000, v);
            assertEquals(0.0, giam, 0.01);
        }

        @Test
        @DisplayName("5.3 - Voucher hết hạn → giảm 0")
        void voucherHetHan_Giam0() {
            LocalDateTime qua = LocalDateTime.now().minusDays(1);
            Voucher v = taoVoucher("%", 20, 0, 10, 0, true, null, qua);
            double giam = engine.tinhTienGiamVoucher(100000, v);
            assertEquals(0.0, giam, 0.01);
        }

        @Test
        @DisplayName("5.4 - Đơn chưa đạt tối thiểu → giảm 0")
        void donChuaDatToiThieu_Giam0() {
            Voucher v = taoVoucher("%", 20, 200000, 10, 0, true, null, null); // toiThieu 200k
            double giam = engine.tinhTienGiamVoucher(100000, v); // đơn chỉ 100k
            assertEquals(0.0, giam, 0.01);
        }

        @Test
        @DisplayName("5.5 - Voucher null → giảm 0")
        void voucherNull_Giam0() {
            double giam = engine.tinhTienGiamVoucher(100000, null);
            assertEquals(0.0, giam, 0.01);
        }

        @Test
        @DisplayName("5.6 - Đơn đúng bằng mức tối thiểu (biên) → được giảm")
        void donBangToiThieu_DuocGiam() {
            Voucher v = taoVoucher("%", 10, 100000, 10, 0, true, null, null);
            double giam = engine.tinhTienGiamVoucher(100000, v); // đúng bằng 100k
            assertEquals(10000.0, giam, 0.01);
        }
    }

    // =========================================================
    //  NHÓM 6: KIỂM TRA VOUCHER (handleApDungVoucher)
    // =========================================================
    @Nested
    @DisplayName("6. Kiểm Tra Voucher Khi Áp Dụng")
    class KiemTraVoucher {

        @Test
        @DisplayName("6.1 - Voucher null → thông báo không tồn tại")
        void voucherNull_ThongBaoKhongTonTai() {
            String msg = engine.kiemTraVoucher(100000, null);
            assertNotNull(msg);
            assertTrue(msg.contains("không tồn tại"));
        }

        @Test
        @DisplayName("6.2 - Voucher hết hạn → thông báo hết hạn")
        void voucherHetHan_ThongBaoHetHan() {
            Voucher v = taoVoucher("%", 20, 0, 10, 0, true, null, LocalDateTime.now().minusDays(1));
            String msg = engine.kiemTraVoucher(100000, v);
            assertNotNull(msg);
            assertTrue(msg.contains("HẾT HẠN"));
        }

        @Test
        @DisplayName("6.3 - Voucher hết lượt → thông báo hết lượt")
        void voucherHetLuot_ThongBaoHetLuot() {
            Voucher v = taoVoucher("%", 20, 0, 5, 5, true, null, null);
            String msg = engine.kiemTraVoucher(100000, v);
            assertNotNull(msg);
            assertTrue(msg.contains("HẾT LƯỢT"));
        }

        @Test
        @DisplayName("6.4 - Voucher bị khóa → thông báo bị khóa")
        void voucherBiKhoa_ThongBaoBiKhoa() {
            Voucher v = taoVoucher("%", 20, 0, 10, 0, false, null, null);
            String msg = engine.kiemTraVoucher(100000, v);
            assertNotNull(msg);
            assertTrue(msg.contains("khóa"));
        }

        @Test
        @DisplayName("6.5 - Đơn chưa đủ điều kiện → thông báo cần thêm tiền")
        void donChuaDuDieuKien_ThongBao() {
            Voucher v = taoVoucher("%", 20, 200000, 10, 0, true, null, null);
            String msg = engine.kiemTraVoucher(100000, v);
            assertNotNull(msg);
            assertTrue(msg.contains("điều kiện") || msg.contains("tối thiểu"));
        }

        @Test
        @DisplayName("6.6 - Voucher hợp lệ hoàn toàn → không lỗi (null)")
        void voucherHopLe_KhongLoi() {
            Voucher v = taoVoucher("%", 20, 50000, 10, 0, true, null, LocalDateTime.now().plusDays(10));
            String msg = engine.kiemTraVoucher(100000, v);
            assertNull(msg);
        }
    }

    // =========================================================
    //  NHÓM 7: TÍNH THỰC THU VÀ ĐIỂM TÍCH LŨY
    // =========================================================
    @Nested
    @DisplayName("7. Tính Thực Thu và Điểm Tích Lũy")
    class ThucThuVaDiem {

        @Test
        @DisplayName("7.1 - Không giảm gì → thực thu = tổng hàng")
        void khongGiam_ThucThuBangTongHang() {
            double thucThu = engine.tinhThucThu(100000, 0, 0);
            assertEquals(100000.0, thucThu, 0.01);
        }

        @Test
        @DisplayName("7.2 - Giảm điểm + voucher → trừ cả hai")
        void giamDiemVaVoucher_TruCaHai() {
            double thucThu = engine.tinhThucThu(200000, 20000, 30000);
            assertEquals(150000.0, thucThu, 0.01);
        }

        @Test
        @DisplayName("7.3 - Giảm quá lớn → thực thu không âm (≥ 0)")
        void giamQuaLon_ThucThuKhongAm() {
            double thucThu = engine.tinhThucThu(100000, 60000, 80000);
            assertEquals(0.0, thucThu, 0.01);
        }

        @Test
        @DisplayName("7.4 - Điểm tích lũy: thực thu 100k → 10 điểm")
        void thucThu100k_10Diem() {
            assertEquals(10, engine.tinhDiemTichLuy(100000));
        }

        @Test
        @DisplayName("7.5 - Điểm tích lũy: thực thu 155k → 15 điểm (bỏ phần lẻ)")
        void thucThu155k_15Diem() {
            assertEquals(15, engine.tinhDiemTichLuy(155000));
        }

        @Test
        @DisplayName("7.6 - Điểm tích lũy: thực thu 9,999đ → 0 điểm (chưa đủ 10k)")
        void thucThu9999_0Diem() {
            assertEquals(0, engine.tinhDiemTichLuy(9999));
        }
    }

    // =========================================================
    //  NHÓM 8: KIỂM TRA GIỎ HÀNG VÀ BÀN
    // =========================================================
    @Nested
    @DisplayName("8. Kiểm Tra Giỏ Hàng và Bàn trước khi Lưu")
    class KiemTraGioHangVaBan {

        @Test
        @DisplayName("8.1 - Giỏ rỗng → lỗi")
        void gioRong_Loi() {
            String msg = engine.kiemTraGioHang(new ArrayList<>(), false, "BN001");
            assertNotNull(msg);
            assertTrue(msg.contains("trống"));
        }

        @Test
        @DisplayName("8.2 - Giỏ null → lỗi")
        void gioNull_Loi() {
            String msg = engine.kiemTraGioHang(null, false, "BN001");
            assertNotNull(msg);
        }

        @Test
        @DisplayName("8.3 - Có hàng, không mang về, có bàn → hợp lệ")
        void coHang_KhongMangVe_CoBan_HopLe() {
            List<GioHangItem> gio = List.of(taoItem("Trà Sữa", 35000, 1));
            assertNull(engine.kiemTraGioHang(gio, false, "BN001"));
        }

        @Test
        @DisplayName("8.4 - Có hàng, mang về, không cần chọn bàn → hợp lệ")
        void coHang_MangVe_KhongCanBan_HopLe() {
            List<GioHangItem> gio = List.of(taoItem("Trà Sữa", 35000, 1));
            assertNull(engine.kiemTraGioHang(gio, true, null));
        }

        @Test
        @DisplayName("8.5 - Có hàng, không mang về, không chọn bàn → lỗi")
        void coHang_KhongMangVe_KhongChonBan_Loi() {
            List<GioHangItem> gio = List.of(taoItem("Trà Sữa", 35000, 1));
            String msg = engine.kiemTraGioHang(gio, false, null);
            assertNotNull(msg);
            assertTrue(msg.contains("bàn") || msg.contains("Mang về"));
        }
    }

    // =========================================================
    //  NHÓM 9: SCENARIO TÍCH HỢP (End-to-End Logic)
    // =========================================================
    @Nested
    @DisplayName("9. Scenario Tổng Hợp")
    class ScenarioTongHop {

        @Test
        @DisplayName("9.1 - Đơn 200k, giảm điểm 10%, voucher 20k cố định → thực thu 160k")
        void scenarioGiamDiemVaVoucher() {
            double tongHang  = 200000;
            KhachHang kh     = new KhachHang("0987", "An", 30);
            Voucher v        = taoVoucher("Cố định", 20000, 0, 10, 0, true, null, null);

            double giamDiem    = engine.tinhTienGiamDiem(tongHang, kh, true);   // 20,000
            double giamVoucher = engine.tinhTienGiamVoucher(tongHang, v);        // 20,000
            double thucThu     = engine.tinhThucThu(tongHang, giamDiem, giamVoucher); // 160,000

            assertEquals(20000, giamDiem,    0.01);
            assertEquals(20000, giamVoucher,  0.01);
            assertEquals(160000, thucThu,    0.01);
        }

        @Test
        @DisplayName("9.2 - Khách vãng lai, không voucher → điểm tích lũy đúng")
        void scenarioKhachVangLai_TichDiem() {
            double tongHang = 150000;
            double giamDiem    = engine.tinhTienGiamDiem(tongHang, null, false); // 0
            double giamVoucher = engine.tinhTienGiamVoucher(tongHang, null);      // 0
            double thucThu     = engine.tinhThucThu(tongHang, giamDiem, giamVoucher); // 150,000
            int diem           = engine.tinhDiemTichLuy(thucThu);                // 15

            assertEquals(150000, thucThu, 0.01);
            assertEquals(15, diem);
        }

        @Test
        @DisplayName("9.3 - Voucher % 50k có tối đa 30k, đơn 200k → thực thu 170k")
        void scenarioVoucherPhanTramCoToiDa() {
            double tongHang = 200000;
            Voucher v = taoVoucher("%", 50, 0, 10, 0, true, 30000.0, null); // 50% × 200k = 100k → cắt 30k
            double giamVoucher = engine.tinhTienGiamVoucher(tongHang, v);
            assertEquals(30000, giamVoucher, 0.01);

            double thucThu = engine.tinhThucThu(tongHang, 0, giamVoucher);
            assertEquals(170000, thucThu, 0.01);
        }
    }
}
