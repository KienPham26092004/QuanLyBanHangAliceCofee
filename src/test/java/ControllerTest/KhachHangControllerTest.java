package ControllerTest;

import com.alice.cafe.dao.KhachHangDAO;
import com.alice.cafe.model.KhachHang;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@DisplayName("KhachHangController - Unit Tests")
class KhachHangControllerTest {

    static class KhachHangLogicHelper {
        private static final String REGEX_NAME   = "^[\\p{L} ]+$";
        private static final String REGEX_SEARCH = "^[\\p{L}0-9 ]+$";
        private final KhachHangDAO khDAO;

        public KhachHangLogicHelper(KhachHangDAO khDAO) {
            this.khDAO = khDAO;
        }

        public String validateSdt(String sdt) {
            if (sdt == null || sdt.trim().isEmpty()) return "Vui lòng nhập SĐT!";
            if (!sdt.matches("\\d+")) return "Số điện thoại chỉ được chứa số!";
            if (sdt.length() < 10 || sdt.length() > 11) return "Số điện thoại phải từ 10 đến 11 số!";
            return null;
        }

        public String validateTen(String ten) {
            if (ten == null || ten.trim().isEmpty()) return "Vui lòng nhập tên!";
            if (!ten.trim().matches(REGEX_NAME)) return "Tên không hợp lệ!";
            return null;
        }

        public String validateSearchKey(String key) {
            if (key == null || key.trim().isEmpty()) return null; // OK, load all
            if (!key.trim().matches(REGEX_SEARCH)) return "Từ khóa không hợp lệ!";
            return null;
        }

        public boolean them(String sdt, String ten) {
            if (validateSdt(sdt) != null || validateTen(ten) != null) return false;
            if (khDAO.getBySDT(sdt) != null) return false; // trùng SĐT
            KhachHang kh = new KhachHang(sdt, ten.trim(), 0);
            return khDAO.add(kh);
        }

        public boolean sua(KhachHang selected, String tenMoi) {
            if (selected == null) return false;
            if (validateTen(tenMoi) != null) return false;
            selected.setTenKhachHang(tenMoi.trim());
            return khDAO.update(selected);
        }

        public boolean xoa(KhachHang selected) {
            if (selected == null) return false;
            return khDAO.delete(selected.getSdt());
        }
    }

    private KhachHangDAO mockDAO;
    private KhachHangLogicHelper helper;

    @BeforeEach
    void setUp() {
        mockDAO = mock(KhachHangDAO.class);
        helper  = new KhachHangLogicHelper(mockDAO);
    }

    // =========================================================
    //  NHÓM 1: VALIDATION SỐ ĐIỆN THOẠI
    // =========================================================
    @Nested
    @DisplayName("1. Validation Số Điện Thoại")
    class ValidationSdt {

        @Test
        @DisplayName("1.1 - SĐT 10 số hợp lệ")
        void sdt10So_HopLe() {
            assertNull(helper.validateSdt("0987654321"));
        }

        @Test
        @DisplayName("1.2 - SĐT 11 số hợp lệ")
        void sdt11So_HopLe() {
            assertNull(helper.validateSdt("01234567890"));
        }

        @Test
        @DisplayName("1.3 - SĐT rỗng → lỗi")
        void sdtRong_LoiRong() {
            assertNotNull(helper.validateSdt(""));
        }

        @Test
        @DisplayName("1.4 - SĐT null → lỗi")
        void sdtNull_Loi() {
            assertNotNull(helper.validateSdt(null));
        }

        @ParameterizedTest(name = "1.5 - SĐT chứa chữ [{0}] → lỗi")
        @ValueSource(strings = {"09876abc21", "SDT123", "090 123 456", "0912-345-678"})
        void sdtChuaChu_LoiDinhDang(String sdt) {
            String result = helper.validateSdt(sdt);
            assertNotNull(result);
            assertTrue(result.contains("số"));
        }

        @Test
        @DisplayName("1.6 - SĐT 9 số → lỗi độ dài")
        void sdt9So_LoiDoDai() {
            String result = helper.validateSdt("098765432");
            assertNotNull(result);
            assertTrue(result.contains("10 đến 11"));
        }

        @Test
        @DisplayName("1.7 - SĐT 12 số → lỗi độ dài")
        void sdt12So_LoiDoDai() {
            String result = helper.validateSdt("098765432100");
            assertNotNull(result);
            assertTrue(result.contains("10 đến 11"));
        }
    }

    // =========================================================
    //  NHÓM 2: VALIDATION TÊN KHÁCH HÀNG
    // =========================================================
    @Nested
    @DisplayName("2. Validation Tên Khách Hàng")
    class ValidationTen {

        @Test
        @DisplayName("2.1 - Tên chỉ chữ cái → hợp lệ")
        void tenChuCai_HopLe() {
            assertNull(helper.validateTen("Nguyễn Văn An"));
        }

        @Test
        @DisplayName("2.2 - Tên rỗng → lỗi")
        void tenRong_Loi() {
            assertNotNull(helper.validateTen(""));
        }

        @ParameterizedTest(name = "2.3 - Tên chứa số hoặc ký tự đặc biệt [{0}] → lỗi")
        @ValueSource(strings = {"Nguyễn123", "An@Nguyen", "Tên#1", "Khách.Hàng"})
        void tenChuaSoHoacDacBiet_Loi(String ten) {
            assertNotNull(helper.validateTen(ten));
        }
    }

    // =========================================================
    //  NHÓM 3: VALIDATION TỪ KHÓA TÌM KIẾM
    // =========================================================
    @Nested
    @DisplayName("3. Validation Từ Khóa Tìm Kiếm")
    class ValidationSearch {

        @Test
        @DisplayName("3.1 - Từ khóa rỗng → hợp lệ (load all)")
        void tuKhoaRong_HopLe() {
            assertNull(helper.validateSearchKey(""));
        }

        @Test
        @DisplayName("3.2 - Từ khóa chữ và số → hợp lệ")
        void tuKhoaChuVaSo_HopLe() {
            assertNull(helper.validateSearchKey("Nguyen 0987"));
        }

        @ParameterizedTest(name = "3.3 - Từ khóa có ký tự đặc biệt [{0}] → lỗi")
        @ValueSource(strings = {"@abc", "name#1", "abc!"})
        void tuKhoaDacBiet_Loi(String key) {
            assertNotNull(helper.validateSearchKey(key));
        }
    }

    // =========================================================
    //  NHÓM 4: THÊM KHÁCH HÀNG
    // =========================================================
    @Nested
    @DisplayName("4. Chức năng Thêm Khách Hàng")
    class ThemKhachHang {

        @Test
        @DisplayName("4.1 - Thêm khách mới hợp lệ → gọi DAO.add, trả true")
        void themKhachMoi_HopLe() {
            when(mockDAO.getBySDT("0987654321")).thenReturn(null);
            when(mockDAO.add(any())).thenReturn(true);

            boolean result = helper.them("0987654321", "Nguyễn Văn An");

            assertTrue(result);
            verify(mockDAO).add(any(KhachHang.class));
        }

        @Test
        @DisplayName("4.2 - SĐT đã tồn tại → KHÔNG gọi DAO.add, trả false")
        void themKhach_SdtTrungLap_KhongGoiDao() {
            KhachHang existing = new KhachHang("0987654321", "Khách Cũ", 0);
            when(mockDAO.getBySDT("0987654321")).thenReturn(existing);

            boolean result = helper.them("0987654321", "Nguyễn Văn An");

            assertFalse(result);
            verify(mockDAO, never()).add(any());
        }

        @Test
        @DisplayName("4.3 - SĐT sai định dạng → KHÔNG gọi DAO, trả false")
        void themKhach_SdtSaiDinhDang_KhongGoiDao() {
            boolean result = helper.them("098abc", "Nguyễn Văn An");

            assertFalse(result);
            verify(mockDAO, never()).getBySDT(anyString());
            verify(mockDAO, never()).add(any());
        }

        @Test
        @DisplayName("4.4 - Tên chứa số → KHÔNG gọi DAO, trả false")
        void themKhach_TenChuaSo_KhongGoiDao() {
            boolean result = helper.them("0987654321", "Khach123");

            assertFalse(result);
            verify(mockDAO, never()).add(any());
        }

        @Test
        @DisplayName("4.5 - DAO.add thất bại → trả false")
        void themKhach_DaoThatBai_TraFalse() {
            when(mockDAO.getBySDT(anyString())).thenReturn(null);
            when(mockDAO.add(any())).thenReturn(false);

            boolean result = helper.them("0987654321", "Nguyễn Văn An");

            assertFalse(result);
        }

        @Test
        @DisplayName("4.6 - Điểm tích lũy ban đầu phải là 0")
        void themKhach_DiemTichLuyBanDau_La0() {
            when(mockDAO.getBySDT(anyString())).thenReturn(null);
            when(mockDAO.add(any())).thenReturn(true);

            helper.them("0987654321", "Nguyễn Văn An");

            verify(mockDAO).add(argThat(kh -> kh.getDiemTichLuy() == 0));
        }
    }

    // =========================================================
    //  NHÓM 5: SỬA KHÁCH HÀNG
    // =========================================================
    @Nested
    @DisplayName("5. Chức năng Sửa Khách Hàng")
    class SuaKhachHang {

        private KhachHang khachMau;

        @BeforeEach
        void prepareData() {
            khachMau = new KhachHang("0987654321", "Nguyễn Văn An", 10);
        }

        @Test
        @DisplayName("5.1 - Sửa tên hợp lệ → gọi DAO.update, trả true")
        void suaTenHopLe_GoiDaoTraTrue() {
            when(mockDAO.update(any())).thenReturn(true);

            boolean result = helper.sua(khachMau, "Trần Thị Bình");

            assertTrue(result);
            assertEquals("Trần Thị Bình", khachMau.getTenKhachHang());
            verify(mockDAO).update(khachMau);
        }

        @Test
        @DisplayName("5.2 - Không chọn dòng (selected = null) → KHÔNG gọi DAO")
        void suaKhachNull_KhongGoiDao() {
            boolean result = helper.sua(null, "Tên Mới");

            assertFalse(result);
            verify(mockDAO, never()).update(any());
        }

        @Test
        @DisplayName("5.3 - Tên mới chứa số → KHÔNG gọi DAO")
        void suaTenChuaSo_KhongGoiDao() {
            boolean result = helper.sua(khachMau, "Nguyen123");

            assertFalse(result);
            verify(mockDAO, never()).update(any());
        }
    }

    // =========================================================
    //  NHÓM 6: XÓA KHÁCH HÀNG
    // =========================================================
    @Nested
    @DisplayName("6. Chức năng Xóa Khách Hàng")
    class XoaKhachHang {

        @Test
        @DisplayName("6.1 - Xóa khách hàng thành công")
        void xoaKhach_ThanhCong() {
            KhachHang kh = new KhachHang("0987654321", "An", 0);
            when(mockDAO.delete("0987654321")).thenReturn(true);

            assertTrue(helper.xoa(kh));
            verify(mockDAO).delete("0987654321");
        }

        @Test
        @DisplayName("6.2 - Xóa khách đã có giao dịch → DAO trả false")
        void xoaKhach_DaCoGiaoDich_ThatBai() {
            KhachHang kh = new KhachHang("0987654321", "An", 50);
            when(mockDAO.delete("0987654321")).thenReturn(false);

            assertFalse(helper.xoa(kh));
        }

        @Test
        @DisplayName("6.3 - Chưa chọn khách (null) → KHÔNG gọi DAO")
        void xoaKhachNull_KhongGoiDao() {
            assertFalse(helper.xoa(null));
            verify(mockDAO, never()).delete(anyString());
        }
    }
}
