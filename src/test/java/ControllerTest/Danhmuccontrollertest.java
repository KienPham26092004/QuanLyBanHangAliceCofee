package ControllerTest;

import com.alice.cafe.dao.DanhMucDAO;
import com.alice.cafe.model.DanhMuc;
import org.junit.jupiter.api.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit Test – DanhMucController
 *
 * ⚠️ BUG PHÁT HIỆN:
 *   TC-DM05 (FAIL): Tên danh mục chứa ký tự đặc biệt như "Trà Sữa @VIP"
 *   → Code KHÔNG có regex validate tên danh mục → cho phép lưu ký tự đặc biệt
 *   → Kết quả thực tế: PASS (không lỗi) — Kỳ vọng: phải báo lỗi
 *   FIX GỢI Ý: Thêm regex "^[\\p{L}0-9 ]+$" vào handleThem() và handleSua()
 */
@DisplayName("DanhMucController - Unit Tests")
class DanhMucControllerTest {

    static class DanhMucLogic {
        private final DanhMucDAO dmDAO;

        DanhMucLogic(DanhMucDAO dmDAO) { this.dmDAO = dmDAO; }

        public String validateTen(String ten) {
            if (ten == null || ten.trim().isEmpty())
                return "Vui lòng nhập tên danh mục!";
            // NOTE: Code gốc KHÔNG có validate ký tự đặc biệt ở đây
            return null;
        }

        public boolean them(String ten) {
            if (validateTen(ten) != null) return false;
            return dmDAO.insert(ten.trim());
        }

        public boolean sua(DanhMuc selected, String tenMoi) {
            if (selected == null) return false;
            if (validateTen(tenMoi) != null) return false;
            return dmDAO.update(selected.getMaDanhMuc(), tenMoi.trim());
        }

        public boolean xoa(DanhMuc selected) {
            if (selected == null) return false;
            return dmDAO.delete(selected.getMaDanhMuc());
        }
    }

    private DanhMucDAO mockDAO;
    private DanhMucLogic logic;

    @BeforeEach
    void setUp() {
        mockDAO = mock(DanhMucDAO.class);
        logic   = new DanhMucLogic(mockDAO);
    }

    // =========================================================
    //  NHÓM 1: VALIDATION TÊN DANH MỤC
    // =========================================================
    @Nested
    @DisplayName("1. Validation Tên Danh Mục")
    class Validation {

        @Test
        @DisplayName("TC-DM01 [Pass] - Tên hợp lệ → không lỗi")
        void tenHopLe_KhongLoi() {
            assertNull(logic.validateTen("Trà Sữa"));
            assertNull(logic.validateTen("Cà Phê"));
        }

        @Test
        @DisplayName("TC-DM02 [Pass] - Tên rỗng → lỗi")
        void tenRong_Loi() {
            assertNotNull(logic.validateTen(""));
            assertTrue(logic.validateTen("").contains("nhập tên"));
        }

        @Test
        @DisplayName("TC-DM03 [Pass] - Tên null → lỗi")
        void tenNull_Loi() {
            assertNotNull(logic.validateTen(null));
        }

        @Test
        @DisplayName("TC-DM04 [Pass] - Tên chỉ khoảng trắng → lỗi")
        void tenKhoangTrang_Loi() {
            assertNotNull(logic.validateTen("   "));
        }

        /**
         * TC-DM05 [FAIL] – BUG THẬT
         * Mong đợi: tên chứa ký tự đặc biệt "@" phải bị chặn → trả lỗi
         * Thực tế:  code không có regex validate tên danh mục
         *           → validateTen("Trà Sữa @VIP") trả null (không lỗi)
         *           → test này sẽ FAIL
         * Fix: thêm regex "^[\\p{L}0-9 ]+$" vào validateTen()
         */
        @Test
        @DisplayName("TC-DM05 [FAIL - BUG] - Tên chứa ký tự đặc biệt '@' → phải báo lỗi")
        void tenKyTuDacBiet_PhaiBaoLoi() {
            // Kỳ vọng: phải có lỗi
            // Thực tế: code không validate → trả null → test FAIL
            assertNotNull(logic.validateTen("Trà Sữa @VIP"),
                    "BUG: Code gốc thiếu regex validate tên danh mục, cho phép ký tự đặc biệt!");
        }
    }

    // =========================================================
    //  NHÓM 2: THÊM DANH MỤC
    // =========================================================
    @Nested
    @DisplayName("2. Thêm Danh Mục")
    class Them {

        @Test
        @DisplayName("TC-DM06 [Pass] - Thêm hợp lệ → gọi DAO.insert, trả true")
        void themHopLe() {
            when(mockDAO.insert("Trà Sữa")).thenReturn(true);
            assertTrue(logic.them("Trà Sữa"));
            verify(mockDAO).insert("Trà Sữa");
        }

        @Test
        @DisplayName("TC-DM07 [Pass] - Thêm tên rỗng → KHÔNG gọi DAO")
        void themTenRong_KhongGoiDao() {
            assertFalse(logic.them(""));
            verify(mockDAO, never()).insert(anyString());
        }

        @Test
        @DisplayName("TC-DM08 [Pass] - DAO.insert thất bại → trả false")
        void daoThatBai_TraFalse() {
            when(mockDAO.insert(anyString())).thenReturn(false);
            assertFalse(logic.them("Trà Sữa"));
        }

        @Test
        @DisplayName("TC-DM09 [Pass] - Tên được trim trước khi lưu")
        void tenDuocTrim() {
            when(mockDAO.insert("Bánh Ngọt")).thenReturn(true);
            logic.them("  Bánh Ngọt  ");
            verify(mockDAO).insert("Bánh Ngọt");
        }
    }

    // =========================================================
    //  NHÓM 3: SỬA DANH MỤC
    // =========================================================
    @Nested
    @DisplayName("3. Sửa Danh Mục")
    class Sua {

        @Test
        @DisplayName("TC-DM10 [Pass] - Sửa hợp lệ → gọi DAO.update, trả true")
        void suaHopLe() {
            DanhMuc dm = new DanhMuc("DM001", "Trà Sữa");
            when(mockDAO.update("DM001", "Trà Trái Cây")).thenReturn(true);
            assertTrue(logic.sua(dm, "Trà Trái Cây"));
            verify(mockDAO).update("DM001", "Trà Trái Cây");
        }

        @Test
        @DisplayName("TC-DM11 [Pass] - Chưa chọn dòng (null) → KHÔNG gọi DAO")
        void chuaChonDong_KhongGoiDao() {
            assertFalse(logic.sua(null, "Tên Mới"));
            verify(mockDAO, never()).update(anyString(), anyString());
        }

        @Test
        @DisplayName("TC-DM12 [Pass] - Tên mới rỗng → KHÔNG gọi DAO")
        void tenMoiRong_KhongGoiDao() {
            DanhMuc dm = new DanhMuc("DM001", "Trà Sữa");
            assertFalse(logic.sua(dm, ""));
            verify(mockDAO, never()).update(anyString(), anyString());
        }

        @Test
        @DisplayName("TC-DM13 [Pass] - DAO.update thất bại → trả false")
        void daoThatBai_TraFalse() {
            DanhMuc dm = new DanhMuc("DM001", "Trà Sữa");
            when(mockDAO.update(anyString(), anyString())).thenReturn(false);
            assertFalse(logic.sua(dm, "Tên Mới"));
        }
    }

    // =========================================================
    //  NHÓM 4: XÓA DANH MỤC
    // =========================================================
    @Nested
    @DisplayName("4. Xóa Danh Mục")
    class Xoa {

        @Test
        @DisplayName("TC-DM14 [Pass] - Xóa thành công")
        void xoaThanhCong() {
            DanhMuc dm = new DanhMuc("DM001", "Trà Sữa");
            when(mockDAO.delete("DM001")).thenReturn(true);
            assertTrue(logic.xoa(dm));
            verify(mockDAO).delete("DM001");
        }

        @Test
        @DisplayName("TC-DM15 [Pass] - Danh mục đang chứa SP → DAO trả false")
        void coSanPham_ThatBai() {
            DanhMuc dm = new DanhMuc("DM001", "Trà Sữa");
            when(mockDAO.delete("DM001")).thenReturn(false);
            assertFalse(logic.xoa(dm));
        }

        @Test
        @DisplayName("TC-DM16 [Pass] - Chưa chọn dòng (null) → KHÔNG gọi DAO")
        void chuaChon_KhongGoiDao() {
            assertFalse(logic.xoa(null));
            verify(mockDAO, never()).delete(anyString());
        }
    }
}
