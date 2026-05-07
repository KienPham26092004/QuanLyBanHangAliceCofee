package ControllerTest;

import com.alice.cafe.dao.NhanVienDAO;
import com.alice.cafe.model.NhanVien;
import org.junit.jupiter.api.*;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit Test – NhanSuController
 *
 * ⚠️ BUG PHÁT HIỆN:
 *   TC-NS08 (FAIL): handleSua() gọi validateInput() trước khi update.
 *   validateInput() kiểm tra: txtMatKhau KHÔNG ĐƯỢC RỖNG.
 *   Nhưng khi sửa thông tin nhân viên mà KHÔNG muốn đổi mật khẩu,
 *   người dùng để trống txtMatKhau → validateInput() báo lỗi "Vui lòng nhập Mật khẩu!"
 *   → Không thể sửa tên/SĐT mà giữ nguyên mật khẩu cũ!
 *
 *   Code gốc handleSua() có dòng:
 *     if (!txtMatKhau.getText().trim().isEmpty()) nv.setMatKhau(...)
 *   → Có ý định hỗ trợ giữ MK cũ khi để trống
 *   NHƯNG validateInput() lại chặn txtMatKhau rỗng trước khi đến dòng đó!
 *   → Mâu thuẫn logic → người dùng KHÔNG BAO GIỜ sửa được nếu không nhập lại MK
 *
 *   FIX GỢI Ý: Tách validateInput() thành 2 phiên bản:
 *   - validateForThem(): bắt buộc mật khẩu
 *   - validateForSua(): không bắt buộc mật khẩu
 */
@DisplayName("NhanSuController - Unit Tests")
class NhanSuControllerTest {

    static class NhanSuLogic {
        private static final String REGEX_NAME = "^[\\p{L} ]+$";
        private final NhanVienDAO nvDAO;

        NhanSuLogic(NhanVienDAO nvDAO) { this.nvDAO = nvDAO; }

        /**
         * validateInput() dùng chung cho cả Thêm và Sửa
         * → BUG: bắt buộc mật khẩu dù đang trong mode Sửa (muốn giữ MK cũ)
         */
        public String validate(String hoTen, String taiKhoan, String matKhau, String sdt) {
            // Bắt buộc cả 3 field kể cả matKhau
            if (hoTen == null    || hoTen.trim().isEmpty()
                    || taiKhoan == null || taiKhoan.trim().isEmpty()
                    || matKhau == null  || matKhau.trim().isEmpty())
                return "Vui lòng nhập Họ tên, Tài khoản và Mật khẩu!";
            if (!hoTen.trim().matches(REGEX_NAME))
                return "Tên chỉ được chứa chữ cái!";
            if (!sdt.isEmpty() && !sdt.matches("\\d+"))
                return "Số điện thoại chỉ được chứa số!";
            if (!sdt.isEmpty() && (sdt.length() < 10 || sdt.length() > 11))
                return "Số điện thoại phải từ 10-11 số!";
            return null;
        }

        public boolean them(NhanVien nv) { return nvDAO.insertNhanVien(nv); }

        public boolean sua(String maNV, NhanVien nv) {
            if (maNV == null || maNV.trim().isEmpty()) return false;
            return nvDAO.updateNhanVien(nv);
        }

        public boolean xoa(NhanVien selected) {
            if (selected == null) return false;
            return nvDAO.deleteNhanVien(selected.getMaNhanVien());
        }

        public List<NhanVien> timKiem(List<NhanVien> all, String kw) {
            if (kw == null || kw.trim().isEmpty()) return all;
            String lower = kw.trim().toLowerCase();
            return all.stream()
                    .filter(nv ->
                            nv.getMaNhanVien().toLowerCase().contains(lower)
                                    || nv.getHoTen().toLowerCase().contains(lower)
                                    || (nv.getChucVu() != null && nv.getChucVu().toLowerCase().contains(lower)))
                    .collect(java.util.stream.Collectors.toList());
        }

        public boolean isManager(String role) {
            return "MANAGER".equalsIgnoreCase(role) || "ADMIN".equalsIgnoreCase(role);
        }
    }

    private NhanVienDAO mockDAO;
    private NhanSuLogic logic;

    @BeforeEach
    void setUp() {
        mockDAO = mock(NhanVienDAO.class);
        logic   = new NhanSuLogic(mockDAO);
    }

    // =========================================================
    //  NHÓM 1: VALIDATION
    // =========================================================
    @Nested
    @DisplayName("1. Validation Nhân Viên")
    class Validation {

        @Test
        @DisplayName("TC-NS01 [Pass] - Đầy đủ hợp lệ, có SĐT → không lỗi")
        void hopLe_CoSdt() {
            assertNull(logic.validate("Nguyễn Văn An", "admin01", "123456", "0987654321"));
        }

        @Test
        @DisplayName("TC-NS02 [Pass] - Đầy đủ hợp lệ, không SĐT → không lỗi")
        void hopLe_KhongSdt() {
            assertNull(logic.validate("Nguyễn Văn An", "admin01", "123456", ""));
        }

        @Test
        @DisplayName("TC-NS03 [Pass] - Họ tên rỗng → lỗi")
        void hoTenRong_Loi() {
            assertNotNull(logic.validate("", "admin01", "123456", ""));
        }

        @Test
        @DisplayName("TC-NS04 [Pass] - Tài khoản rỗng → lỗi")
        void taiKhoanRong_Loi() {
            assertNotNull(logic.validate("Nguyễn Văn An", "", "123456", ""));
        }

        @Test
        @DisplayName("TC-NS05 [Pass] - Mật khẩu rỗng khi THÊM → lỗi (bắt buộc)")
        void matKhauRong_KhiThem_Loi() {
            assertNotNull(logic.validate("Nguyễn Văn An", "admin01", "", ""));
        }

        /**
         * TC-NS06 [FAIL] – BUG THẬT
         * Khi SỬA nhân viên, người dùng muốn giữ nguyên mật khẩu cũ → để trống txtMatKhau
         * Kỳ vọng: validate không báo lỗi mật khẩu trong mode SỬA
         * Thực tế: validateInput() bắt buộc mật khẩu không rỗng → trả lỗi → test FAIL
         *
         * → Người dùng KHÔNG THỂ sửa thông tin (tên, SĐT) mà giữ nguyên mật khẩu cũ!
         * Fix: tách validate cho Thêm và Sửa, hoặc thêm tham số isEditMode
         */
        @Test
        @DisplayName("TC-NS06 [FAIL - BUG] - Sửa NV, để trống MK (giữ MK cũ) → phải hợp lệ")
        void suaNV_MatKhauRong_GiuMKCu_PhaHopLe() {
            // Kỳ vọng: khi sửa mà để trống MK → null (không lỗi)
            // Thực tế: validateInput() chặn txtMatKhau rỗng → trả lỗi → test FAIL
            assertNull(logic.validate("Nguyễn Văn An", "admin01", "", "0987654321"),
                    "BUG: Khi sửa nhân viên mà giữ nguyên mật khẩu cũ (để trống txtMatKhau), " +
                            "validateInput() vẫn báo lỗi 'Vui lòng nhập Mật khẩu!' " +
                            "→ Người dùng KHÔNG THỂ sửa thông tin mà không nhập lại MK!");
        }

        @Test
        @DisplayName("TC-NS07 [Pass] - Họ tên chứa số → lỗi")
        void hoTenChuaSo_Loi() {
            assertNotNull(logic.validate("Nguyen123", "admin01", "123456", ""));
        }

        @Test
        @DisplayName("TC-NS08 [Pass] - SĐT có chữ → lỗi")
        void sdtCoChu_Loi() {
            assertNotNull(logic.validate("Nguyễn Văn An", "admin01", "123456", "09abc12345"));
        }

        @Test
        @DisplayName("TC-NS09 [Pass] - SĐT 9 số → lỗi")
        void sdt9So_Loi() {
            assertNotNull(logic.validate("Nguyễn Văn An", "admin01", "123456", "098765432"));
        }

        @Test
        @DisplayName("TC-NS10 [Pass] - SĐT 12 số → lỗi")
        void sdt12So_Loi() {
            assertNotNull(logic.validate("Nguyễn Văn An", "admin01", "123456", "098765432100"));
        }

        @Test
        @DisplayName("TC-NS11 [Pass] - SĐT rỗng → bỏ qua check SĐT, hợp lệ")
        void sdtRong_BoQua() {
            assertNull(logic.validate("Nguyễn Văn An", "admin01", "123456", ""));
        }
    }

    // =========================================================
    //  NHÓM 2: THÊM NHÂN VIÊN
    // =========================================================
    @Nested
    @DisplayName("2. Thêm Nhân Viên")
    class Them {

        @Test
        @DisplayName("TC-NS12 [Pass] - Thêm hợp lệ → gọi DAO.insertNhanVien")
        void themHopLe() {
            NhanVien nv = new NhanVien();
            when(mockDAO.insertNhanVien(nv)).thenReturn(true);
            assertTrue(logic.them(nv));
            verify(mockDAO).insertNhanVien(nv);
        }

        @Test
        @DisplayName("TC-NS13 [Pass] - Tên đăng nhập trùng → DAO trả false")
        void tenTrung_ThatBai() {
            NhanVien nv = new NhanVien();
            when(mockDAO.insertNhanVien(nv)).thenReturn(false);
            assertFalse(logic.them(nv));
        }
    }

    // =========================================================
    //  NHÓM 3: SỬA NHÂN VIÊN
    // =========================================================
    @Nested
    @DisplayName("3. Sửa Nhân Viên")
    class Sua {

        @Test
        @DisplayName("TC-NS14 [Pass] - Sửa hợp lệ → gọi DAO.updateNhanVien")
        void suaHopLe() {
            NhanVien nv = new NhanVien();
            when(mockDAO.updateNhanVien(nv)).thenReturn(true);
            assertTrue(logic.sua("NV001", nv));
            verify(mockDAO).updateNhanVien(nv);
        }

        @Test
        @DisplayName("TC-NS15 [Pass] - txtMaNV rỗng → KHÔNG gọi DAO")
        void maNVRong_KhongGoiDao() {
            assertFalse(logic.sua("", new NhanVien()));
            verify(mockDAO, never()).updateNhanVien(any());
        }
    }

    // =========================================================
    //  NHÓM 4: XÓA NHÂN VIÊN
    // =========================================================
    @Nested
    @DisplayName("4. Xóa Nhân Viên")
    class Xoa {

        @Test
        @DisplayName("TC-NS16 [Pass] - Xóa thành công")
        void xoaThanhCong() {
            NhanVien nv = new NhanVien();
            nv.setMaNhanVien("NV001");
            when(mockDAO.deleteNhanVien("NV001")).thenReturn(true);
            assertTrue(logic.xoa(nv));
        }

        @Test
        @DisplayName("TC-NS17 [Pass] - Chưa chọn → KHÔNG gọi DAO")
        void chuaChon_KhongGoiDao() {
            assertFalse(logic.xoa(null));
            verify(mockDAO, never()).deleteNhanVien(anyString());
        }

        @Test
        @DisplayName("TC-NS18 [Pass] - DAO trả false → trả false")
        void daoThatBai() {
            NhanVien nv = new NhanVien();
            nv.setMaNhanVien("NV001");
            when(mockDAO.deleteNhanVien("NV001")).thenReturn(false);
            assertFalse(logic.xoa(nv));
        }
    }

    // =========================================================
    //  NHÓM 5: TÌM KIẾM
    // =========================================================
    @Nested
    @DisplayName("5. Tìm Kiếm Nhân Viên")
    class TimKiem {

        private List<NhanVien> ds;

        @BeforeEach
        void prep() {
            NhanVien nv1 = new NhanVien(); nv1.setMaNhanVien("NV001"); nv1.setHoTen("Nguyễn Văn An");  nv1.setChucVu("MANAGER");
            NhanVien nv2 = new NhanVien(); nv2.setMaNhanVien("NV002"); nv2.setHoTen("Trần Thị Bình");  nv2.setChucVu("BARTENDER");
            NhanVien nv3 = new NhanVien(); nv3.setMaNhanVien("NV003"); nv3.setHoTen("Lê Văn Cường");   nv3.setChucVu("BARTENDER");
            ds = Arrays.asList(nv1, nv2, nv3);
        }

        @Test @DisplayName("TC-NS19 [Pass] - Từ khóa rỗng → 3 kết quả")
        void tuKhoaRong() { assertEquals(3, logic.timKiem(ds, "").size()); }

        @Test @DisplayName("TC-NS20 [Pass] - Tìm theo chức vụ 'BARTENDER' → 2 kết quả")
        void timTheoChucVu() { assertEquals(2, logic.timKiem(ds, "BARTENDER").size()); }

        @Test @DisplayName("TC-NS21 [Pass] - Tìm theo tên → 1 kết quả")
        void timTheoTen() { assertEquals(1, logic.timKiem(ds, "Bình").size()); }

        @Test @DisplayName("TC-NS22 [Pass] - Tìm theo mã → 1 kết quả")
        void timTheoMa() { assertEquals(1, logic.timKiem(ds, "NV001").size()); }

        @Test @DisplayName("TC-NS23 [Pass] - Không phân biệt hoa thường")
        void khongPhanBietHoa() { assertEquals(2, logic.timKiem(ds, "bartender").size()); }
    }

    // =========================================================
    //  NHÓM 6: PHÂN QUYỀN
    // =========================================================
    @Nested
    @DisplayName("6. Phân Quyền (setQuyen)")
    class PhanQuyen {

        @Test @DisplayName("TC-NS24 [Pass] - MANAGER → isManager = true")
        void manager_True() { assertTrue(logic.isManager("MANAGER")); }

        @Test @DisplayName("TC-NS25 [Pass] - ADMIN → isManager = true")
        void admin_True() { assertTrue(logic.isManager("ADMIN")); }

        @Test @DisplayName("TC-NS26 [Pass] - BARTENDER → isManager = false")
        void bartender_False() { assertFalse(logic.isManager("BARTENDER")); }

        @Test @DisplayName("TC-NS27 [Pass] - COUNTER STAFF → isManager = false")
        void counterStaff_False() { assertFalse(logic.isManager("COUNTER STAFF")); }

        @Test @DisplayName("TC-NS28 [Pass] - Không phân biệt hoa thường")
        void khongPhanBietHoa() {
            assertTrue(logic.isManager("manager"));
            assertTrue(logic.isManager("Manager"));
        }
    }
}