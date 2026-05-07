package ControllerTest;

import com.alice.cafe.dao.SanPhamDAO;
import com.alice.cafe.model.DanhMuc;
import com.alice.cafe.model.SanPham;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@DisplayName("SanPhamController - Unit Tests")
class SanPhamControllerTest {

    static class SanPhamLogicHelper {
        private final SanPhamDAO spDAO;

        public SanPhamLogicHelper(SanPhamDAO spDAO) {
            this.spDAO = spDAO;
        }

        /** Tái hiện isInputInvalid() từ SanPhamController */
        public String validate(String ten, String giaText, DanhMuc dm) {
            if (ten == null || ten.trim().isEmpty())
                return "Vui lòng nhập tên món!";
            if (giaText == null || giaText.trim().isEmpty())
                return "Vui lòng nhập giá!";
            if (dm == null)
                return "Vui lòng chọn danh mục!";
            try {
                double gia = Double.parseDouble(giaText.trim());
                if (gia < 0) return "Giá tiền không được âm!";
            } catch (NumberFormatException e) {
                return "Giá tiền phải là số (Ví dụ: 25000)!";
            }
            return null;
        }

        public boolean them(String ten, String giaText, DanhMuc dm, String anhPath) {
            if (validate(ten, giaText, dm) != null) return false;
            double gia = Double.parseDouble(giaText.trim());
            SanPham sp = new SanPham(null, ten.trim(), gia, anhPath, dm.getMaDanhMuc());
            return spDAO.insert(sp);
        }

        public boolean sua(SanPham selected, String tenMoi, String giaText, DanhMuc dmMoi, String anhMoi) {
            if (selected == null) return false;
            if (validate(tenMoi, giaText, dmMoi) != null) return false;
            double gia = Double.parseDouble(giaText.trim());
            selected.setTenSanPham(tenMoi.trim());
            selected.setDonGia(gia);
            selected.setHinhAnh(anhMoi);
            selected.setMaDanhMuc(dmMoi.getMaDanhMuc());
            selected.setTenDanhMuc(dmMoi.getTenDanhMuc());
            return spDAO.update(selected);
        }

        public boolean xoa(SanPham selected) {
            if (selected == null) return false;
            return spDAO.delete(selected.getMaSanPham());
        }
    }

    private SanPhamDAO mockDAO;
    private SanPhamLogicHelper helper;
    private DanhMuc danhMucMau;

    @BeforeEach
    void setUp() {
        mockDAO    = mock(SanPhamDAO.class);
        helper     = new SanPhamLogicHelper(mockDAO);
        danhMucMau = new DanhMuc("DM001", "Trà Sữa");
    }

    // =========================================================
    //  NHÓM 1: VALIDATION
    // =========================================================
    @Nested
    @DisplayName("1. Validation Sản Phẩm")
    class ValidationSanPham {

        @Test
        @DisplayName("1.1 - Đầu vào hợp lệ đầy đủ → không lỗi")
        void dauVaoHopLe_KhongLoi() {
            assertNull(helper.validate("Trà Sữa Trân Châu", "35000", danhMucMau));
        }

        @Test
        @DisplayName("1.2 - Tên trống → lỗi tên")
        void tenRong_LoiTen() {
            String result = helper.validate("", "35000", danhMucMau);
            assertNotNull(result);
            assertTrue(result.contains("tên món"));
        }

        @Test
        @DisplayName("1.3 - Giá trống → lỗi giá")
        void giaRong_LoiGia() {
            String result = helper.validate("Trà Sữa", "", danhMucMau);
            assertNotNull(result);
            assertTrue(result.contains("giá"));
        }

        @Test
        @DisplayName("1.4 - Danh mục null → lỗi danh mục")
        void danhMucNull_LoiDanhMuc() {
            String result = helper.validate("Trà Sữa", "35000", null);
            assertNotNull(result);
            assertTrue(result.contains("danh mục"));
        }

        @ParameterizedTest(name = "1.5 - Giá không phải số [{0}] → lỗi định dạng")
        @ValueSource(strings = {"abc", "35.00.00", "35,000", "giá", "--100"})
        void giaKhongPhaiSo_LoiDinhDang(String gia) {
            String result = helper.validate("Trà Sữa", gia, danhMucMau);
            assertNotNull(result);
            assertTrue(result.contains("số"));
        }

        @Test
        @DisplayName("1.6 - Giá âm → lỗi giá trị")
        void giaAm_LoiGiaTri() {
            String result = helper.validate("Trà Sữa", "-1000", danhMucMau);
            assertNotNull(result);
            assertTrue(result.contains("âm"));
        }

        @Test
        @DisplayName("1.7 - Giá = 0 → hợp lệ (cho phép món free)")
        void giaBang0_HopLe() {
            assertNull(helper.validate("Nước Lọc", "0", danhMucMau));
        }

        @Test
        @DisplayName("1.8 - Giá số thực hợp lệ → hợp lệ")
        void giaSoThuc_HopLe() {
            assertNull(helper.validate("Cà Phê", "25000.5", danhMucMau));
        }
    }

    // =========================================================
    //  NHÓM 2: THÊM SẢN PHẨM
    // =========================================================
    @Nested
    @DisplayName("2. Chức năng Thêm Sản Phẩm")
    class ThemSanPham {

        @Test
        @DisplayName("2.1 - Thêm hợp lệ → gọi DAO.insert, trả true")
        void themHopLe_GoiDaoTraTrue() {
            when(mockDAO.insert(any())).thenReturn(true);

            boolean result = helper.them("Trà Sữa", "35000", danhMucMau, "");

            assertTrue(result);
            verify(mockDAO, times(1)).insert(any(SanPham.class));
        }

        @Test
        @DisplayName("2.2 - Tên rỗng → KHÔNG gọi DAO")
        void tenRong_KhongGoiDao() {
            boolean result = helper.them("", "35000", danhMucMau, "");

            assertFalse(result);
            verify(mockDAO, never()).insert(any());
        }

        @Test
        @DisplayName("2.3 - Giá không hợp lệ → KHÔNG gọi DAO")
        void giaKhongHopLe_KhongGoiDao() {
            boolean result = helper.them("Trà Sữa", "ABC", danhMucMau, "");

            assertFalse(result);
            verify(mockDAO, never()).insert(any());
        }

        @Test
        @DisplayName("2.4 - DAO thất bại → trả false")
        void daoThatBai_TraFalse() {
            when(mockDAO.insert(any())).thenReturn(false);

            boolean result = helper.them("Trà Sữa", "35000", danhMucMau, "");

            assertFalse(result);
        }

        @Test
        @DisplayName("2.5 - Tên được trim trước khi lưu")
        void tenDuocTrim_TruocKhiLuu() {
            when(mockDAO.insert(any())).thenReturn(true);

            helper.them("  Trà Sữa  ", "35000", danhMucMau, "");

            verify(mockDAO).insert(argThat(sp -> "Trà Sữa".equals(sp.getTenSanPham())));
        }

        @Test
        @DisplayName("2.6 - Giá truyền đúng vào SanPham")
        void giaTruyenDungVaoSanPham() {
            when(mockDAO.insert(any())).thenReturn(true);

            helper.them("Cà Phê", "25000", danhMucMau, "");

            verify(mockDAO).insert(argThat(sp -> sp.getDonGia() == 25000.0));
        }

        @Test
        @DisplayName("2.7 - Danh mục ID gán đúng vào SanPham")
        void danhMucIdGanDungVaoSanPham() {
            when(mockDAO.insert(any())).thenReturn(true);

            helper.them("Cà Phê", "25000", danhMucMau, "");

            verify(mockDAO).insert(argThat(sp -> "DM001".equals(sp.getMaDanhMuc())));
        }
    }

    // =========================================================
    //  NHÓM 3: SỬA SẢN PHẨM
    // =========================================================
    @Nested
    @DisplayName("3. Chức năng Sửa Sản Phẩm")
    class SuaSanPham {

        private SanPham spMau;

        @BeforeEach
        void prepareData() {
            spMau = new SanPham("SP001", "Trà Sữa Cũ", 30000.0, "", "DM001");
        }

        @Test
        @DisplayName("3.1 - Sửa hợp lệ → gọi DAO.update, trả true")
        void suaHopLe_GoiDaoTraTrue() {
            when(mockDAO.update(any())).thenReturn(true);

            boolean result = helper.sua(spMau, "Trà Sữa Mới", "45000", danhMucMau, "");

            assertTrue(result);
            verify(mockDAO).update(spMau);
        }

        @Test
        @DisplayName("3.2 - Sản phẩm null → KHÔNG gọi DAO")
        void sanPhamNull_KhongGoiDao() {
            boolean result = helper.sua(null, "Tên Mới", "35000", danhMucMau, "");

            assertFalse(result);
            verify(mockDAO, never()).update(any());
        }

        @Test
        @DisplayName("3.3 - Sửa với giá âm → KHÔNG gọi DAO")
        void suaGiaAm_KhongGoiDao() {
            boolean result = helper.sua(spMau, "Tên Mới", "-5000", danhMucMau, "");

            assertFalse(result);
            verify(mockDAO, never()).update(any());
        }

        @Test
        @DisplayName("3.4 - Sau khi sửa, đối tượng được cập nhật đúng")
        void suaThanhCong_DoiTuongDuocCapNhatDung() {
            when(mockDAO.update(any())).thenReturn(true);
            DanhMuc dmMoi = new DanhMuc("DM002", "Cà Phê");

            helper.sua(spMau, "Cà Phê Sữa", "28000", dmMoi, "/img/cafe.png");

            assertEquals("Cà Phê Sữa", spMau.getTenSanPham());
            assertEquals(28000.0,       spMau.getDonGia(), 0.001);
            assertEquals("DM002",       spMau.getMaDanhMuc());
            assertEquals("Cà Phê",      spMau.getTenDanhMuc());
            assertEquals("/img/cafe.png", spMau.getHinhAnh());
        }

        @Test
        @DisplayName("3.5 - DAO update thất bại → trả false")
        void daoThatBai_TraFalse() {
            when(mockDAO.update(any())).thenReturn(false);

            boolean result = helper.sua(spMau, "Tên Mới", "35000", danhMucMau, "");

            assertFalse(result);
        }
    }

    // =========================================================
    //  NHÓM 4: XÓA SẢN PHẨM
    // =========================================================
    @Nested
    @DisplayName("4. Chức năng Xóa Sản Phẩm")
    class XoaSanPham {

        @Test
        @DisplayName("4.1 - Xóa sản phẩm thành công")
        void xoaThanhCong() {
            SanPham sp = new SanPham("SP001", "Trà Sữa", 35000.0, "", "DM001");
            when(mockDAO.delete("SP001")).thenReturn(true);

            assertTrue(helper.xoa(sp));
            verify(mockDAO).delete("SP001");
        }

        @Test
        @DisplayName("4.2 - Xóa sản phẩm đang trong hóa đơn → DAO trả false")
        void xoaSanPhamTrongHoaDon_ThatBai() {
            SanPham sp = new SanPham("SP002", "Cà Phê", 25000.0, "", "DM001");
            when(mockDAO.delete("SP002")).thenReturn(false);

            assertFalse(helper.xoa(sp));
        }

        @Test
        @DisplayName("4.3 - Sản phẩm null → KHÔNG gọi DAO")
        void sanPhamNull_KhongGoiDao() {
            assertFalse(helper.xoa(null));
            verify(mockDAO, never()).delete(anyString());
        }
    }
}