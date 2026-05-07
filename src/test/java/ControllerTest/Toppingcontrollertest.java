package ControllerTest;

import com.alice.cafe.dao.ToppingDAO;
import com.alice.cafe.model.Topping;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit Test – ToppingController
 *
 * ⚠️ BUG PHÁT HIỆN:
 *   TC-TP13 (FAIL): handleSua() sau khi sửa thành công KHÔNG gọi handleLamMoi()
 *   → Form nhập liệu không được reset sau khi sửa
 *   → handleThem() có gọi handleLamMoi(), nhưng handleSua() thì không
 *   FIX GỢI Ý: Thêm handleLamMoi() vào nhánh if (toppingDAO.update(selected)) trong handleSua()
 */
@DisplayName("ToppingController - Unit Tests")
class ToppingControllerTest {

    // =========================================================
    //  LOGIC HELPER – tái hiện đúng code gốc ToppingController
    // =========================================================
    static class ToppingLogic {
        private static final String REGEX_NAME = "^[\\p{L} ]+$";
        private final ToppingDAO toppingDAO;

        // Theo dõi xem handleLamMoi có được gọi không (giả lập)
        boolean lamMoiDuocGoi = false;

        ToppingLogic(ToppingDAO dao) { this.toppingDAO = dao; }

        public String validate(String ten, String giaText) {
            if (ten == null || ten.trim().isEmpty())
                return "Vui lòng nhập tên topping!";
            if (!ten.trim().matches(REGEX_NAME))
                return "Tên topping chỉ được chứa chữ cái!";
            try {
                double gia = Double.parseDouble(giaText.trim());
                if (gia < 0) return "Giá phải là số dương!";
            } catch (NumberFormatException e) {
                return "Giá phải là số dương!";
            }
            return null;
        }

        /** handleThem() – có gọi handleLamMoi() sau khi thêm thành công */
        public boolean them(String ten, String giaText) {
            if (validate(ten, giaText) != null) return false;
            double gia = Double.parseDouble(giaText.trim());
            boolean ok = toppingDAO.insert(new Topping(null, ten.trim(), gia));
            if (ok) lamMoiDuocGoi = true; // gọi handleLamMoi()
            return ok;
        }

        /**
         * handleSua() – BUG: KHÔNG gọi handleLamMoi() sau khi sửa thành công
         * Code gốc chỉ gọi loadData() và tblTopping.refresh(), thiếu handleLamMoi()
         */
        public boolean sua(Topping selected, String tenMoi, String giaText) {
            if (selected == null) return false;
            if (validate(tenMoi, giaText) != null) return false;
            selected.setTenTopping(tenMoi.trim());
            selected.setGiaTopping(Double.parseDouble(giaText.trim()));
            boolean ok = toppingDAO.update(selected);
            // ⚠️ BUG: thiếu dòng: if (ok) lamMoiDuocGoi = true;
            return ok;
        }

        public boolean xoa(Topping selected) {
            if (selected == null) return false;
            return toppingDAO.delete(selected.getMaTopping());
        }

        public List<Topping> loc(List<Topping> all, String keyword) {
            if (keyword == null || keyword.trim().isEmpty()) return all;
            String kw = keyword.trim().toLowerCase();
            return all.stream()
                    .filter(t -> t.getMaTopping().toLowerCase().contains(kw)
                            || t.getTenTopping().toLowerCase().contains(kw))
                    .collect(java.util.stream.Collectors.toList());
        }
    }

    private ToppingDAO   mockDAO;
    private ToppingLogic logic;

    @BeforeEach
    void setUp() {
        mockDAO = mock(ToppingDAO.class);
        logic   = new ToppingLogic(mockDAO);
    }

    // =========================================================
    //  NHÓM 1: VALIDATION
    // =========================================================
    @Nested
    @DisplayName("1. Validation Topping")
    class Validation {

        @Test
        @DisplayName("TC-TP01 [Pass] - Tên và giá hợp lệ → không lỗi")
        void hopLe_KhongLoi() {
            assertNull(logic.validate("Trân Châu", "5000"));
        }

        @Test
        @DisplayName("TC-TP02 [Pass] - Tên rỗng → lỗi")
        void tenRong_Loi() {
            assertNotNull(logic.validate("", "5000"));
        }

        @ParameterizedTest(name = "TC-TP03 [Pass] - Tên [{0}] có số/ký tự đặc biệt → lỗi")
        @ValueSource(strings = {"Trân Châu 1", "Topping@A", "123", "Trân.Châu"})
        void tenKhongHopLe_Loi(String ten) {
            assertNotNull(logic.validate(ten, "5000"));
        }

        @Test
        @DisplayName("TC-TP04 [Pass] - Giá âm → lỗi")
        void giaAm_Loi() {
            assertNotNull(logic.validate("Trân Châu", "-1"));
        }

        @Test
        @DisplayName("TC-TP05 [Pass] - Giá = 0 → hợp lệ (topping miễn phí)")
        void giaBang0_HopLe() {
            assertNull(logic.validate("Trân Châu", "0"));
        }

        @Test
        @DisplayName("TC-TP06 [Pass] - Giá chuỗi chữ → lỗi")
        void giaChuoi_Loi() {
            assertNotNull(logic.validate("Trân Châu", "abc"));
        }
    }

    // =========================================================
    //  NHÓM 2: THÊM TOPPING
    // =========================================================
    @Nested
    @DisplayName("2. Thêm Topping")
    class Them {

        @Test
        @DisplayName("TC-TP07 [Pass] - Thêm hợp lệ → gọi DAO.insert, trả true")
        void themHopLe() {
            when(mockDAO.insert(any())).thenReturn(true);
            assertTrue(logic.them("Trân Châu", "5000"));
            verify(mockDAO).insert(any(Topping.class));
        }

        @Test
        @DisplayName("TC-TP08 [Pass] - Tên chứa số → KHÔNG gọi DAO")
        void tenChuaSo_KhongGoiDao() {
            assertFalse(logic.them("Topping1", "5000"));
            verify(mockDAO, never()).insert(any());
        }

        @Test
        @DisplayName("TC-TP09 [Pass] - Thêm thành công → handleLamMoi() được gọi")
        void themThanhCong_LamMoiDuocGoi() {
            when(mockDAO.insert(any())).thenReturn(true);
            logic.them("Trân Châu", "5000");
            assertTrue(logic.lamMoiDuocGoi,
                    "handleThem() phải gọi handleLamMoi() sau khi thêm thành công!");
        }

        @Test
        @DisplayName("TC-TP10 [Pass] - Tên được trim trước khi lưu")
        void tenDuocTrim() {
            when(mockDAO.insert(any())).thenReturn(true);
            logic.them("  Thạch Cà Phê  ", "6000");
            verify(mockDAO).insert(argThat(t -> "Thạch Cà Phê".equals(t.getTenTopping())));
        }

        @Test
        @DisplayName("TC-TP11 [Pass] - Giá lưu đúng vào Topping")
        void giaLuuDung() {
            when(mockDAO.insert(any())).thenReturn(true);
            logic.them("Trân Châu", "5000");
            verify(mockDAO).insert(argThat(t -> t.getGiaTopping() == 5000.0));
        }
    }

    // =========================================================
    //  NHÓM 3: SỬA TOPPING
    // =========================================================
    @Nested
    @DisplayName("3. Sửa Topping")
    class Sua {

        @Test
        @DisplayName("TC-TP12 [Pass] - Sửa hợp lệ → cập nhật đúng và gọi DAO.update")
        void suaHopLe() {
            Topping tp = new Topping("TP001", "Trân Châu", 5000.0);
            when(mockDAO.update(any())).thenReturn(true);
            assertTrue(logic.sua(tp, "Thạch Cà Phê", "7000"));
            assertEquals("Thạch Cà Phê", tp.getTenTopping());
            assertEquals(7000.0, tp.getGiaTopping());
        }

        /**
         * TC-TP13 [FAIL] – BUG THẬT
         * handleSua() không gọi handleLamMoi() sau khi sửa thành công
         * → Form vẫn còn dữ liệu cũ, người dùng phải tự xóa thủ công
         * Kỳ vọng: lamMoiDuocGoi = true
         * Thực tế:  lamMoiDuocGoi = false → test FAIL
         */
        @Test
        @DisplayName("TC-TP13 [FAIL - BUG] - Sửa thành công → handleLamMoi() phải được gọi")
        void suaThanhCong_LamMoiPhaiBiGoi() {
            Topping tp = new Topping("TP001", "Trân Châu", 5000.0);
            when(mockDAO.update(any())).thenReturn(true);
            logic.sua(tp, "Thạch Cà Phê", "7000");
            assertTrue(logic.lamMoiDuocGoi,
                    "BUG: handleSua() thiếu gọi handleLamMoi() sau khi update thành công! " +
                            "Form không được reset, gây UX xấu.");
        }

        @Test
        @DisplayName("TC-TP14 [Pass] - Chưa chọn dòng → KHÔNG gọi DAO")
        void chuaChon_KhongGoiDao() {
            assertFalse(logic.sua(null, "Tên", "5000"));
            verify(mockDAO, never()).update(any());
        }

        @Test
        @DisplayName("TC-TP15 [Pass] - Tên mới có số → KHÔNG gọi DAO")
        void tenMoiCoSo_KhongGoiDao() {
            Topping tp = new Topping("TP001", "Trân Châu", 5000.0);
            assertFalse(logic.sua(tp, "Topping1", "5000"));
            verify(mockDAO, never()).update(any());
        }

        @Test
        @DisplayName("TC-TP16 [Pass] - Giá âm → KHÔNG gọi DAO")
        void giaAm_KhongGoiDao() {
            Topping tp = new Topping("TP001", "Trân Châu", 5000.0);
            assertFalse(logic.sua(tp, "Trân Châu", "-1"));
            verify(mockDAO, never()).update(any());
        }
    }

    // =========================================================
    //  NHÓM 4: XÓA TOPPING
    // =========================================================
    @Nested
    @DisplayName("4. Xóa Topping")
    class Xoa {

        @Test
        @DisplayName("TC-TP17 [Pass] - Xóa thành công")
        void xoaThanhCong() {
            Topping tp = new Topping("TP001", "Trân Châu", 5000.0);
            when(mockDAO.delete("TP001")).thenReturn(true);
            assertTrue(logic.xoa(tp));
        }

        @Test
        @DisplayName("TC-TP18 [Pass] - Topping đang dùng → DAO trả false")
        void dangDung_ThatBai() {
            Topping tp = new Topping("TP001", "Trân Châu", 5000.0);
            when(mockDAO.delete("TP001")).thenReturn(false);
            assertFalse(logic.xoa(tp));
        }

        @Test
        @DisplayName("TC-TP19 [Pass] - Chưa chọn → KHÔNG gọi DAO")
        void chuaChon_KhongGoiDao() {
            assertFalse(logic.xoa(null));
            verify(mockDAO, never()).delete(anyString());
        }
    }

    // =========================================================
    //  NHÓM 5: TÌM KIẾM TOPPING
    // =========================================================
    @Nested
    @DisplayName("5. Tìm Kiếm Topping")
    class TimKiem {

        private List<Topping> ds;

        @BeforeEach
        void prep() {
            ds = Arrays.asList(
                    new Topping("TP001", "Trân Châu Trắng", 5000.0),
                    new Topping("TP002", "Thạch Cà Phê", 6000.0),
                    new Topping("TP003", "Thạch Lá Dứa", 6000.0)
            );
        }

        @Test @DisplayName("TC-TP20 [Pass] - Từ khóa rỗng → trả toàn bộ")
        void tuKhoaRong_TraToanBo() { assertEquals(3, logic.loc(ds, "").size()); }

        @Test @DisplayName("TC-TP21 [Pass] - Tìm 'Thạch' → 2 kết quả")
        void timTheoTen() { assertEquals(2, logic.loc(ds, "Thạch").size()); }

        @Test @DisplayName("TC-TP22 [Pass] - Tìm theo mã 'TP001' → 1 kết quả")
        void timTheoMa() { assertEquals(1, logic.loc(ds, "TP001").size()); }

        @Test @DisplayName("TC-TP23 [Pass] - Không phân biệt hoa thường")
        void khongPhanBietHoa() { assertEquals(2, logic.loc(ds, "thạch").size()); }
    }
}