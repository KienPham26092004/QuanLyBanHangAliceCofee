package ControllerTest;

import com.alice.cafe.dao.BanDAO;
import com.alice.cafe.model.Ban;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@DisplayName("BanController - Unit Tests")
class BanControllerTest {

    static class BanLogicHelper {

        private static final String REGEX_VALID_NAME = "^[\\p{L}0-9 ]+$";
        private final BanDAO banDAO;

        public BanLogicHelper(BanDAO banDAO) {
            this.banDAO = banDAO;
        }

        /**
         * Tái hiện logic isInputInvalid() từ BanController
         * @return null nếu hợp lệ, chuỗi lỗi nếu không hợp lệ
         */
        public String validate(String tenBan) {
            if (tenBan == null || tenBan.trim().isEmpty()) {
                return "Vui lòng nhập tên bàn!";
            }
            if (!tenBan.trim().matches(REGEX_VALID_NAME)) {
                return "Tên bàn không được chứa ký tự đặc biệt hoặc số thập phân.";
            }
            return null; // hợp lệ
        }

        public boolean them(String tenBan, String trangThai) {
            if (validate(tenBan) != null) return false;
            return banDAO.insertBan(tenBan.trim(), trangThai);
        }

        public boolean sua(String maBan, String tenMoi, String trangThai) {
            if (validate(tenMoi) != null) return false;
            return banDAO.updateBan(maBan, tenMoi.trim(), trangThai);
        }

        public boolean xoa(String maBan) {
            return banDAO.deleteBan(maBan);
        }

        public List<Ban> locDanhSach(List<Ban> all, String keyword) {
            if (keyword == null || keyword.trim().isEmpty()) return all;
            String kw = keyword.trim().toLowerCase();
            return all.stream()
                    .filter(b -> b.getMaBan().toLowerCase().contains(kw)
                            || b.getTenBan().toLowerCase().contains(kw))
                    .collect(java.util.stream.Collectors.toList());
        }
    }

    // =========================================================
    //  SETUP
    // =========================================================
    private BanDAO mockDAO;
    private BanLogicHelper helper;

    @BeforeEach
    void setUp() {
        mockDAO = mock(BanDAO.class);
        helper  = new BanLogicHelper(mockDAO);
    }

    // =========================================================
    //  NHÓM 1: VALIDATION - TÊN BÀN
    // =========================================================
    @Nested
    @DisplayName("1. Validation tên bàn")
    class ValidationTenBan {

        @Test
        @DisplayName("1.1 - Tên bàn hợp lệ (chữ, số, khoảng trắng) → không lỗi")
        void tenBanHopLe_KhongLoiReturn() {
            assertNull(helper.validate("Bàn 1"));
            assertNull(helper.validate("Ban VIP 01"));
            assertNull(helper.validate("PHÒNG RIÊNG 5"));
            assertNull(helper.validate("123"));
        }

        @Test
        @DisplayName("1.2 - Tên bàn rỗng → báo lỗi")
        void tenBanRong_TraVeLoiRong() {
            String result = helper.validate("");
            assertNotNull(result);
            assertTrue(result.contains("nhập tên bàn"));
        }

        @Test
        @DisplayName("1.3 - Tên bàn chỉ khoảng trắng → báo lỗi")
        void tenBanChiKhoangTrang_TraVeLoiRong() {
            String result = helper.validate("   ");
            assertNotNull(result);
            assertTrue(result.contains("nhập tên bàn"));
        }

        @Test
        @DisplayName("1.4 - Tên bàn null → báo lỗi")
        void tenBanNull_TraVeLoiRong() {
            String result = helper.validate(null);
            assertNotNull(result);
        }

        @ParameterizedTest(name = "1.5 - Ký tự đặc biệt [{0}] → báo lỗi định dạng")
        @ValueSource(strings = {"Bàn @1", "Bàn #VIP", "Bàn.1", "Bàn!2", "Bàn 1.5", "Bàn$"})
        void tenBanKyTuDacBiet_TraVeLoiDinhDang(String tenBan) {
            String result = helper.validate(tenBan);
            assertNotNull(result);
            assertTrue(result.contains("ký tự đặc biệt"));
        }
    }

    // =========================================================
    //  NHÓM 2: THÊM BÀN
    // =========================================================
    @Nested
    @DisplayName("2. Chức năng Thêm bàn")
    class ThemBan {

        @Test
        @DisplayName("2.1 - Thêm bàn hợp lệ → gọi DAO.insertBan và trả true")
        void themBanHopLe_GoiDaoVaTraTrue() {
            when(mockDAO.insertBan("Bàn 1", "Trống")).thenReturn(true);

            boolean result = helper.them("Bàn 1", "Trống");

            assertTrue(result);
            verify(mockDAO, times(1)).insertBan("Bàn 1", "Trống");
        }

        @Test
        @DisplayName("2.2 - Thêm bàn tên rỗng → KHÔNG gọi DAO, trả false")
        void themBanTenRong_KhongGoiDao() {
            boolean result = helper.them("", "Trống");

            assertFalse(result);
            verify(mockDAO, never()).insertBan(anyString(), anyString());
        }

        @Test
        @DisplayName("2.3 - Thêm bàn tên có ký tự đặc biệt → KHÔNG gọi DAO, trả false")
        void themBanTenDacBiet_KhongGoiDao() {
            boolean result = helper.them("Bàn @1", "Trống");

            assertFalse(result);
            verify(mockDAO, never()).insertBan(anyString(), anyString());
        }

        @Test
        @DisplayName("2.4 - DAO insert thất bại → trả về false")
        void themBan_DaoThatBai_TraFalse() {
            when(mockDAO.insertBan(anyString(), anyString())).thenReturn(false);

            boolean result = helper.them("Bàn 2", "Trống");

            assertFalse(result);
        }

        @Test
        @DisplayName("2.5 - Tên bàn có khoảng trắng đầu/cuối → được trim trước khi lưu")
        void themBan_TrimTen_TruocKhiLuu() {
            when(mockDAO.insertBan("Bàn 3", "Trống")).thenReturn(true);

            boolean result = helper.them("  Bàn 3  ", "Trống");

            assertTrue(result);
            verify(mockDAO).insertBan("Bàn 3", "Trống"); // Xác nhận đã trim
        }
    }

    // =========================================================
    //  NHÓM 3: SỬA BÀN
    // =========================================================
    @Nested
    @DisplayName("3. Chức năng Sửa bàn")
    class SuaBan {

        @Test
        @DisplayName("3.1 - Sửa bàn hợp lệ → gọi DAO.updateBan và trả true")
        void suaBanHopLe_GoiDaoVaTraTrue() {
            when(mockDAO.updateBan("BN001", "Bàn VIP", "Có khách")).thenReturn(true);

            boolean result = helper.sua("BN001", "Bàn VIP", "Có khách");

            assertTrue(result);
            verify(mockDAO, times(1)).updateBan("BN001", "Bàn VIP", "Có khách");
        }

        @Test
        @DisplayName("3.2 - Sửa bàn với tên mới rỗng → KHÔNG gọi DAO")
        void suaBan_TenMoiRong_KhongGoiDao() {
            boolean result = helper.sua("BN001", "", "Trống");

            assertFalse(result);
            verify(mockDAO, never()).updateBan(anyString(), anyString(), anyString());
        }

        @Test
        @DisplayName("3.3 - Sửa bàn với tên có ký tự đặc biệt → KHÔNG gọi DAO")
        void suaBan_TenMoiDacBiet_KhongGoiDao() {
            boolean result = helper.sua("BN001", "Bàn#1", "Trống");

            assertFalse(result);
            verify(mockDAO, never()).updateBan(anyString(), anyString(), anyString());
        }

        @Test
        @DisplayName("3.4 - DAO update thất bại → trả false")
        void suaBan_DaoThatBai_TraFalse() {
            when(mockDAO.updateBan(anyString(), anyString(), anyString())).thenReturn(false);

            boolean result = helper.sua("BN001", "Bàn Mới", "Trống");

            assertFalse(result);
        }
    }

    // =========================================================
    //  NHÓM 4: XÓA BÀN
    // =========================================================
    @Nested
    @DisplayName("4. Chức năng Xóa bàn")
    class XoaBan {

        @Test
        @DisplayName("4.1 - Xóa bàn thành công → DAO trả true")
        void xoaBan_ThanhCong() {
            when(mockDAO.deleteBan("BN001")).thenReturn(true);

            boolean result = helper.xoa("BN001");

            assertTrue(result);
            verify(mockDAO, times(1)).deleteBan("BN001");
        }

        @Test
        @DisplayName("4.2 - Xóa bàn thất bại (đang có khách/hóa đơn) → DAO trả false")
        void xoaBan_CoHoaDon_ThatBai() {
            when(mockDAO.deleteBan("BN002")).thenReturn(false);

            boolean result = helper.xoa("BN002");

            assertFalse(result);
        }
    }

    // =========================================================
    //  NHÓM 5: TÌM KIẾM / LỌC
    // =========================================================
    @Nested
    @DisplayName("5. Chức năng Tìm kiếm")
    class TimKiem {

        private List<Ban> danhSachMau;

        @BeforeEach
        void prepareData() {
            danhSachMau = Arrays.asList(
                    new Ban("BN001", "Bàn 1", "Trống"),
                    new Ban("BN002", "Bàn VIP", "Có khách"),
                    new Ban("BN003", "Bàn Ngoài Trời", "Trống")
            );
        }

        @Test
        @DisplayName("5.1 - Từ khóa rỗng → trả về toàn bộ danh sách")
        void tuKhoaRong_TraVeToanBo() {
            List<Ban> result = helper.locDanhSach(danhSachMau, "");
            assertEquals(3, result.size());
        }

        @Test
        @DisplayName("5.2 - Tìm theo tên bàn → tìm đúng")
        void timTheoTen_TimDung() {
            List<Ban> result = helper.locDanhSach(danhSachMau, "VIP");
            assertEquals(1, result.size());
            assertEquals("Bàn VIP", result.get(0).getTenBan());
        }

        @Test
        @DisplayName("5.3 - Tìm theo mã bàn → tìm đúng")
        void timTheoMa_TimDung() {
            List<Ban> result = helper.locDanhSach(danhSachMau, "BN002");
            assertEquals(1, result.size());
            assertEquals("BN002", result.get(0).getMaBan());
        }

        @Test
        @DisplayName("5.4 - Tìm không phân biệt hoa thường")
        void timKhongPhanBietHoaThuong() {
            List<Ban> result = helper.locDanhSach(danhSachMau, "vip");
            assertEquals(1, result.size());
        }

        @Test
        @DisplayName("5.5 - Từ khóa không khớp → trả về danh sách rỗng")
        void tuKhoaKhongKhop_TraVeRong() {
            List<Ban> result = helper.locDanhSach(danhSachMau, "XYZXYZ");
            assertEquals(0, result.size());
        }

        @Test
        @DisplayName("5.6 - Tìm kiếm một phần từ → tìm đúng nhiều kết quả")
        void timMotPhan_TimNhieuKetQua() {
            List<Ban> result = helper.locDanhSach(danhSachMau, "Bàn");
            assertEquals(3, result.size());
        }
    }
}
