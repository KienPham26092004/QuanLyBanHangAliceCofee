package ControllerTest;

import com.alice.cafe.dao.LichSuNhapDAO;
import com.alice.cafe.dao.NguyenLieuDAO;
import com.alice.cafe.model.NguyenLieu;
import org.junit.jupiter.api.*;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * NguyenLieuController - Unit Tests
 *
 * Quy ước:
 *   TC-NL-P##  →  test PASS  : hành vi đúng, hệ thống hoạt động bình thường
 *   TC-NL-F##  →  test FALSE : BUG THẬT của hệ thống hiện tại, kết quả trả ra SAI
 *
 * Danh sách bug thật được phát hiện:
 *   BUG-1  DVT='kg' / 'lit' bị áp công thức *1000 → đơn giá lưu sai x1000
 *   BUG-2  validateNhapThem("", ...) không crash nhưng trả message lỗi sai ngữ nghĩa
 *   BUG-3  validateNhapThem(null, ...) → NullPointerException (chưa guard null)
 *   BUG-4  tinhDonGia(..., null) → NullPointerException (chưa guard null)
 */
@DisplayName("NguyenLieuController - Unit Tests (PASS + FALSE/Bug)")
class NguyenLieuControllerTest {

    // =========================================================
    //  LOGIC HELPER — copy NGUYÊN SI từ NguyenLieuController
    //  KHÔNG sửa gì, để test FALSE bắt đúng bug thật
    // =========================================================
    static class NguyenLieuLogic {
        static final String       REGEX_INT = "^[0-9]+$";
        static final List<String> WEIGHT    = Arrays.asList("g", "gram", "gam", "kg");
        static final List<String> VOLUME    = Arrays.asList("ml", "lít", "lit");

        private final NguyenLieuDAO nlDAO;
        private final LichSuNhapDAO lsDAO;

        NguyenLieuLogic(NguyenLieuDAO nlDAO, LichSuNhapDAO lsDAO) {
            this.nlDAO = nlDAO;
            this.lsDAO = lsDAO;
        }

        /** Copy nguyên si isInputInvalid() */
        public String validate(String ten, String dvt, String strSL, String strGia) {
            if (ten == null || ten.trim().isEmpty() || dvt == null)
                return "Vui lòng nhập tên và chọn đơn vị tính!";
            if (strSL == null || strSL.trim().isEmpty())
                return "Vui lòng nhập số lượng tồn!";
            if (strGia == null || strGia.trim().isEmpty())
                return "Vui lòng nhập giá nhập!";
            if (!ten.trim().matches("^[\\p{L} ]+$"))
                return "Tên nguyên liệu chỉ được chứa chữ cái!";
            if (!strSL.trim().matches(REGEX_INT))
                return "Số lượng phải là số nguyên!";
            if (!strGia.trim().matches(REGEX_INT))
                return "Giá tiền phải là số nguyên!";
            return null;
        }

        /**
         * Copy nguyên si getNguyenLieuFromInput() — phần tính đơn giá.
         * [BUG-1] 'kg' và 'lit' nằm trong LIST_WEIGHT/VOLUME nên bị nhân *1000,
         *         trong khi chúng đã là đơn vị cơ sở — đơn giá lưu sai x1000.
         */
        public double tinhDonGia(double soLuong, double tongTien, String dvt) {
            if (soLuong <= 0) return 0;
            // [BUG-4] Thiếu null-check cho dvt → NPE tại dvt.toLowerCase()
            String dvtChuan = dvt.toLowerCase();
            if (WEIGHT.contains(dvtChuan) || VOLUME.contains(dvtChuan))
                return (tongTien / soLuong) * 1000;
            return tongTien / soLuong;
        }

        /** Copy nguyên si handleNhapThem() — phần tính giá vốn bình quân */
        public double tinhGiaVonMoi(double tonCu, double giaVonCu,
                                    double soLuongThem, double tongTienThem) {
            double tongGiaTriCu   = tonCu * giaVonCu;
            double tongSoLuongMoi = tonCu + soLuongThem;
            double tongGiaTriMoi  = tongGiaTriCu + tongTienThem;
            return tongGiaTriMoi / tongSoLuongMoi;
        }

        /**
         * Copy nguyên si handleNhapThem() — phần validate.
         * [BUG-2] Không check empty trước khi gọi matches() →
         *         truyền "" vẫn trả lỗi nhưng message sai ngữ nghĩa.
         * [BUG-3] Không check null → truyền null ném NullPointerException.
         */
        public String validateNhapThem(String strSL, String strGia) {
            if (!strSL.matches(REGEX_INT)) return "Số lượng nhập thêm phải là số nguyên!";
            if (!strGia.matches(REGEX_INT)) return "Tổng tiền nhập phải là số nguyên!";
            if (Double.parseDouble(strSL) <= 0) return "Số lượng nhập thêm phải lớn hơn 0!";
            return null;
        }

        /** Copy nguyên si handleXoa() */
        public String xoaNguyenLieu(NguyenLieu selected) {
            if (selected == null) return "Chưa chọn nguyên liệu!";
            return nlDAO.deleteNguyenLieuSafe(selected.getMaNguyenLieu());
        }
    }

    // =========================================================
    //  SETUP
    // =========================================================
    private NguyenLieuDAO   mockNlDAO;
    private LichSuNhapDAO   mockLsDAO;
    private NguyenLieuLogic logic;

    @BeforeEach
    void setUp() {
        mockNlDAO = mock(NguyenLieuDAO.class);
        mockLsDAO = mock(LichSuNhapDAO.class);
        logic     = new NguyenLieuLogic(mockNlDAO, mockLsDAO);
    }

    // =========================================================
    //  NHÓM 1: VALIDATION ĐẦU VÀO
    // =========================================================
    @Nested
    @DisplayName("1. Validation Đầu Vào")
    class Validation {

        @Test
        @DisplayName("TC-NL-P01: Tất cả trường hợp lệ → không lỗi (null)")
        void P01_hopLe_KhongLoi() {
            assertNull(logic.validate("Đường Trắng", "kg", "100", "50000"));
        }

        @Test
        @DisplayName("TC-NL-P02: Tên có dấu tiếng Việt → không lỗi")
        void P02_tenTiengViet_KhongLoi() {
            assertNull(logic.validate("Sữa Tươi Nguyên Chất", "ml", "500", "20000"));
        }

        @Test
        @DisplayName("TC-NL-P03: Tên rỗng → trả thông báo lỗi")
        void P03_tenRong_TraLoi() {
            assertNotNull(logic.validate("", "kg", "100", "50000"));
        }

        @Test
        @DisplayName("TC-NL-P04: Tên chứa số → trả thông báo lỗi")
        void P04_tenChuaSo_TraLoi() {
            assertNotNull(logic.validate("Đường123", "kg", "100", "50000"));
        }

        @Test
        @DisplayName("TC-NL-P05: Số lượng thập phân → trả thông báo lỗi")
        void P05_slThapPhan_TraLoi() {
            assertNotNull(logic.validate("Đường", "kg", "12.5", "50000"));
        }

        @Test
        @DisplayName("TC-NL-P06: Giá thập phân → trả thông báo lỗi")
        void P06_giaThapPhan_TraLoi() {
            assertNotNull(logic.validate("Đường", "kg", "100", "50000.5"));
        }

        @Test
        @DisplayName("TC-NL-P07: DVT null → trả thông báo lỗi")
        void P07_dvtNull_TraLoi() {
            assertNotNull(logic.validate("Đường", null, "100", "50000"));
        }

        @Test
        @DisplayName("TC-NL-P08: Giá rỗng → trả thông báo lỗi")
        void P08_giaRong_TraLoi() {
            assertNotNull(logic.validate("Đường", "kg", "100", ""));
        }
    }

    // =========================================================
    //  NHÓM 2: TÍNH ĐƠN GIÁ THEO DVT
    // =========================================================
    @Nested
    @DisplayName("2. Tính Đơn Giá Theo DVT")
    class TinhDonGia {

        @Test
        @DisplayName("TC-NL-P09: DVT=g → (tongTien/soLuong)*1000 = 50,000đ/kg — ĐÚNG")
        void P09_dvtG_CongThuc1000_Dung() {
            // 100g, 5,000đ → đơn giá = (5000/100)*1000 = 50,000đ/kg ← hợp lý
            assertEquals(50000.0, logic.tinhDonGia(100, 5000, "g"), 0.01);
        }

        @Test
        @DisplayName("TC-NL-P10: DVT=ml → (tongTien/soLuong)*1000 = 20,000đ/lít — ĐÚNG")
        void P10_dvtMl_CongThuc1000_Dung() {
            // 500ml, 10,000đ → đơn giá = (10000/500)*1000 = 20,000đ/lít ← hợp lý
            assertEquals(20000.0, logic.tinhDonGia(500, 10000, "ml"), 0.01);
        }

        @Test
        @DisplayName("TC-NL-P11: DVT=Lon (đơn vị rời) → chia thẳng = 15,000đ/lon — ĐÚNG")
        void P11_dvtLon_ChiaThang_Dung() {
            // 10 lon, 150,000đ → 150000/10 = 15,000đ/lon ← hợp lý
            assertEquals(15000.0, logic.tinhDonGia(10, 150000, "Lon"), 0.01);
        }

        @Test
        @DisplayName("TC-NL-P12: Số lượng = 0 → trả 0, không chia 0")
        void P12_slBang0_Tra0() {
            assertEquals(0.0, logic.tinhDonGia(0, 50000, "g"), 0.01);
        }

        // --- FALSE: BUG THẬT ---

        /**
         * [TC-NL-F01] BUG-1: DVT='kg' nằm trong LIST_WEIGHT nên bị áp công thức *1000.
         * Nhập 2kg với 40,000đ → đơn giá đúng phải là 40000/2 = 20,000đ/kg.
         * Hệ thống hiện tại trả (40000/2)*1000 = 20,000,000đ/kg — SAI x1000.
         * Test này FAIL để bắt bug: kết quả thực tế (20,000,000) ≠ kết quả đúng (20,000).
         */
        @Test
        @DisplayName("TC-NL-F01: [BUG-1] DVT='kg' bị áp *1000 → đơn giá sai x1000")
        void F01_dvtKg_BugNhan1000() {
            double actual   = logic.tinhDonGia(2, 40000, "kg");
            double expected = 40000.0 / 2; // = 20,000đ/kg ← đúng về mặt nghiệp vụ
            assertEquals(expected, actual, 0.01,
                    "DVT='kg' là đơn vị cơ sở, không được nhân *1000. " +
                            "Thực tế hệ thống trả " + actual + " thay vì " + expected);
        }

        /**
         * [TC-NL-F02] BUG-1 (biến thể): DVT='lit' cũng nằm trong LIST_VOLUME,
         * bị áp công thức *1000 tương tự.
         * Nhập 2lit, 40,000đ → đúng phải = 20,000đ/lít.
         * Hệ thống trả 20,000,000đ/lít — SAI x1000.
         */
        @Test
        @DisplayName("TC-NL-F02: [BUG-1] DVT='lit' bị áp *1000 → đơn giá sai x1000")
        void F02_dvtLit_BugNhan1000() {
            double actual   = logic.tinhDonGia(2, 40000, "lit");
            double expected = 40000.0 / 2; // = 20,000đ/lít ← đúng
            assertEquals(expected, actual, 0.01,
                    "DVT='lit' là đơn vị cơ sở, không được nhân *1000. " +
                            "Thực tế hệ thống trả " + actual + " thay vì " + expected);
        }

        /**
         * [TC-NL-F03] BUG-4: tinhDonGia với dvt=null chưa được guard.
         * Hệ thống gọi dvt.toLowerCase() → NullPointerException.
         * Test này FAIL để bắt bug: hệ thống phải xử lý null gracefully,
         * không được crash NPE.
         */
        @Test
        @DisplayName("TC-NL-F03: [BUG-4] tinhDonGia(dvt=null) → NullPointerException, chưa guard null")
        void F03_dvtNull_NullPointerException() {
            assertDoesNotThrow(
                    () -> logic.tinhDonGia(100, 5000, null),
                    "Hệ thống chưa guard null cho dvt — gọi null.toLowerCase() ném NPE. " +
                            "Cần thêm kiểm tra null trước khi gọi dvt.toLowerCase()."
            );
        }
    }

    // =========================================================
    //  NHÓM 3: NHẬP THÊM & TÍNH GIÁ VỐN BÌNH QUÂN
    // =========================================================
    @Nested
    @DisplayName("3. Nhập Thêm - Tính Giá Vốn Bình Quân")
    class NhapThem {

        @Test
        @DisplayName("TC-NL-P13: Validate nhập thêm hợp lệ → null")
        void P13_nhapThem_HopLe() {
            assertNull(logic.validateNhapThem("50", "25000"));
        }

        @Test
        @DisplayName("TC-NL-P14: SL thập phân → trả lỗi")
        void P14_slThapPhan_TraLoi() {
            assertNotNull(logic.validateNhapThem("10.5", "25000"));
        }

        @Test
        @DisplayName("TC-NL-P15: SL = 0 → trả lỗi")
        void P15_slBang0_TraLoi() {
            assertNotNull(logic.validateNhapThem("0", "25000"));
        }

        @Test
        @DisplayName("TC-NL-P16: Tính giá vốn bình quân — kịch bản chuẩn ≈ 53.33")
        void P16_tinhGiaVonBinhQuan() {
            // Tồn 100đv × 50đ; nhập thêm 50đv, 3,000đ
            // Mới: (5000+3000)/(100+50) = 8000/150 ≈ 53.33
            assertEquals(53.33, logic.tinhGiaVonMoi(100, 50, 50, 3000), 0.01);
        }

        @Test
        @DisplayName("TC-NL-P17: Giá vốn khi tồn kho cũ = 0 (nhập lần đầu) = 50")
        void P17_tonKhoCuBang0() {
            assertEquals(50.0, logic.tinhGiaVonMoi(0, 0, 100, 5000), 0.01);
        }

        // --- FALSE: BUG THẬT ---

        /**
         * [TC-NL-F04] BUG-2: validateNhapThem("", "25000")
         * Hệ thống gọi "".matches(REGEX_INT) → false → trả lỗi "phải là số nguyên".
         * Nhưng message đúng ngữ nghĩa phải là "không được để trống".
         * Test này FAIL để bắt bug: message thực tế không phải message rỗng.
         */
        @Test
        @DisplayName("TC-NL-F04: [BUG-2] validateNhapThem('', ...) → message lỗi sai ngữ nghĩa")
        void F04_slRong_MessageSaiNguNghia() {
            String actual = logic.validateNhapThem("", "25000");
            assertNotNull(actual, "Rỗng phải trả lỗi");
            assertNotEquals("Số lượng nhập thêm phải là số nguyên!", actual,
                    "BUG: Truyền chuỗi rỗng nhưng message trả ra là 'phải số nguyên' — " +
                            "sai ngữ nghĩa, cần trả 'không được để trống' hoặc tương tự.");
        }

        /**
         * [TC-NL-F05] BUG-3: validateNhapThem(null, "25000")
         * Hệ thống gọi null.matches(REGEX_INT) → NullPointerException.
         * Test này FAIL để bắt bug: hệ thống không được crash khi nhận null.
         */
        @Test
        @DisplayName("TC-NL-F05: [BUG-3] validateNhapThem(null, ...) → NullPointerException, chưa guard null")
        void F05_slNull_NullPointerException() {
            assertDoesNotThrow(
                    () -> logic.validateNhapThem(null, "25000"),
                    "BUG: Hệ thống gọi null.matches() → NullPointerException. " +
                            "Cần thêm kiểm tra null/empty trước khi gọi matches()."
            );
        }
    }

    // =========================================================
    //  NHÓM 4: XÓA NGUYÊN LIỆU
    // =========================================================
    @Nested
    @DisplayName("4. Xóa Nguyên Liệu")
    class Xoa {

        @Test
        @DisplayName("TC-NL-P18: DAO trả 'OK' → xóa thành công")
        void P18_xoaOK() {
            NguyenLieu nl = new NguyenLieu();
            nl.setMaNguyenLieu("NL001");
            when(mockNlDAO.deleteNguyenLieuSafe("NL001")).thenReturn("OK");
            assertEquals("OK", logic.xoaNguyenLieu(nl));
        }

        @Test
        @DisplayName("TC-NL-P19: DAO trả 'USED_IN_FORMULA' → nguyên liệu đang dùng")
        void P19_dangDungCongThuc() {
            NguyenLieu nl = new NguyenLieu();
            nl.setMaNguyenLieu("NL001");
            when(mockNlDAO.deleteNguyenLieuSafe("NL001")).thenReturn("USED_IN_FORMULA");
            assertEquals("USED_IN_FORMULA", logic.xoaNguyenLieu(nl));
        }

        @Test
        @DisplayName("TC-NL-P20: selected = null → trả lỗi, KHÔNG gọi DAO")
        void P20_chuaChon_KhongGoiDao() {
            assertEquals("Chưa chọn nguyên liệu!", logic.xoaNguyenLieu(null));
            verify(mockNlDAO, never()).deleteNguyenLieuSafe(anyString());
        }

        @Test
        @DisplayName("TC-NL-P21: DAO trả 'ERROR' → trả mã lỗi hệ thống")
        void P21_loiHeThong() {
            NguyenLieu nl = new NguyenLieu();
            nl.setMaNguyenLieu("NL001");
            when(mockNlDAO.deleteNguyenLieuSafe("NL001")).thenReturn("ERROR");
            assertEquals("ERROR", logic.xoaNguyenLieu(nl));
        }
    }

    // =========================================================
    //  NHÓM 5: TÌM KIẾM NGUYÊN LIỆU
    // =========================================================
    @Nested
    @DisplayName("5. Tìm Kiếm Nguyên Liệu")
    class TimKiem {

        private List<NguyenLieu> ds;

        @BeforeEach
        void prep() {
            NguyenLieu nl1 = new NguyenLieu(); nl1.setMaNguyenLieu("NL001"); nl1.setTenNguyenLieu("Đường Trắng");
            NguyenLieu nl2 = new NguyenLieu(); nl2.setMaNguyenLieu("NL002"); nl2.setTenNguyenLieu("Sữa Tươi");
            NguyenLieu nl3 = new NguyenLieu(); nl3.setMaNguyenLieu("NL003"); nl3.setTenNguyenLieu("Đường Nâu");
            ds = Arrays.asList(nl1, nl2, nl3);
        }

        /** Copy nguyên si handleTimKiem() trong controller */
        private List<NguyenLieu> filter(String kw) {
            // [BUG tiềm ẩn] Không check null cho kw → NPE tại kw.isEmpty()
            if (kw.isEmpty()) return ds;
            String lower = kw.toLowerCase();
            return ds.stream()
                    .filter(nl ->
                            nl.getMaNguyenLieu().toLowerCase().contains(lower) ||
                                    nl.getTenNguyenLieu().toLowerCase().contains(lower))
                    .collect(java.util.stream.Collectors.toList());
        }

        @Test
        @DisplayName("TC-NL-P22: Từ khóa rỗng → trả toàn bộ 3 mục")
        void P22_tuKhoaRong_TraToanBo() {
            assertEquals(3, filter("").size());
        }

        @Test
        @DisplayName("TC-NL-P23: Tìm 'đường' → 2 kết quả")
        void P23_timDuong_HaiKetQua() {
            assertEquals(2, filter("đường").size());
        }

        @Test
        @DisplayName("TC-NL-P24: Tìm theo mã 'NL002' → 1 kết quả")
        void P24_timTheoMa() {
            assertEquals(1, filter("nl002").size());
        }

        @Test
        @DisplayName("TC-NL-P25: Tìm từ không tồn tại → danh sách rỗng")
        void P25_timKhongTonTai_DsRong() {
            assertTrue(filter("Cà Phê").isEmpty());
        }

        // --- FALSE: BUG THẬT ---

        /**
         * [TC-NL-F06] BUG tiềm ẩn trong handleTimKiem():
         * Controller kiểm tra kw.isEmpty() NHƯNG không guard null trước.
         * Nếu txtTimKiem trả về null (lỗi FXML binding) → NPE tại kw.isEmpty().
         * Test này FAIL để bắt bug: hệ thống không được crash khi kw = null.
         */
        @Test
        @DisplayName("TC-NL-F06: [BUG] handleTimKiem(null) → NullPointerException, chưa guard null")
        void F06_tuKhoaNull_NullPointerException() {
            assertDoesNotThrow(
                    () -> filter(null),
                    "BUG: Controller gọi kw.isEmpty() mà không check null trước. " +
                            "Nếu txtTimKiem.getText() trả null → NullPointerException."
            );
        }
    }
}
