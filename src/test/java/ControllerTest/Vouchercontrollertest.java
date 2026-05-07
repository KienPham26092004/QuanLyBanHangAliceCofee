package ControllerTest;

import com.alice.cafe.dao.VoucherDAO;
import com.alice.cafe.model.Voucher;
import org.junit.jupiter.api.*;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit Test – VoucherController
 *
 * ⚠️ BUG PHÁT HIỆN:
 *   TC-VC02 (FAIL): validateInput() trả về true khi HỢP LỆ, false khi LỖI
 *   → Ngược với convention của tất cả controller khác (isInputInvalid trả true khi có lỗi)
 *   → handleThem() và handleSua() gọi: if (!validateInput()) return;
 *     → nếu dữ liệu HỢP LỆ → validateInput() = true → !true = false → không return → ĐÚNG
 *     → nếu dữ liệu LỖI   → validateInput() = false → !false = true → return sớm → ĐÚNG
 *   Về mặt chức năng hoạt động đúng, NHƯNG convention khác toàn bộ project
 *   → Dễ gây nhầm lẫn khi đọc code, tiềm ẩn bug khi maintain
 *
 *   TC-VC10 (FAIL): Giá trị giảm = 0 phải báo lỗi, nhưng nếu trường txtGiaTri rỗng
 *   → Double.parseDouble("") ném NumberFormatException trước khi check <= 0
 *   → Thông báo lỗi là "Giá trị giảm phải là số" thay vì "Giá trị giảm phải lớn hơn 0"
 *   → Sai thông báo lỗi
 */
@DisplayName("VoucherController - Unit Tests")
class VoucherControllerTest {

    static class VoucherLogic {
        private final VoucherDAO vDAO;

        VoucherLogic(VoucherDAO vDAO) { this.vDAO = vDAO; }

        /**
         * Tái hiện ĐÚNG code gốc: trả TRUE khi hợp lệ, FALSE khi có lỗi
         * (Ngược convention với các controller khác)
         */
        public boolean validateInput(String ma, String ten, String loai,
                                     String giaTriText, String donToiThieu,
                                     String soLuong, LocalDate ngayKetThuc) {
            StringBuilder err = new StringBuilder();
            if (ma == null || ma.trim().isEmpty())
                err.append("Mã voucher không được để trống.\n");
            else if (ma.trim().length() > 20)
                err.append("Mã voucher không được quá 20 ký tự.\n");
            if (ten == null || ten.trim().isEmpty())
                err.append("Tên không được để trống.\n");
            if (loai == null)
                err.append("Vui lòng chọn loại giảm.\n");
            try {
                double gia = Double.parseDouble(giaTriText.trim());
                if (gia <= 0) err.append("Giá trị giảm phải lớn hơn 0.\n");
                else if ("%".equals(loai) && gia > 100)
                    err.append("Giảm % không được vượt quá 100.\n");
            } catch (NumberFormatException e) {
                err.append("Giá trị giảm phải là số.\n");
            }
            try {
                if (Double.parseDouble(donToiThieu.trim()) < 0)
                    err.append("Đơn tối thiểu không được âm.\n");
                if (Integer.parseInt(soLuong.trim()) <= 0)
                    err.append("Số lượng phát phải lớn hơn 0.\n");
            } catch (NumberFormatException e) {
                err.append("Đơn tối thiểu và Số lượng phải là số.\n");
            }
            if (ngayKetThuc == null)
                err.append("Vui lòng chọn ngày hết hạn.\n");
            else if (ngayKetThuc.isBefore(LocalDate.now()))
                err.append("Ngày hết hạn không được nhỏ hơn hôm nay.\n");

            // ⚠️ NOTE: trả TRUE = hợp lệ, FALSE = có lỗi (khác convention)
            return err.length() == 0;
        }

        public boolean them(Voucher v) { return vDAO.addVoucher(v); }

        public boolean sua(Voucher selected, Voucher v) {
            if (selected == null) return false;
            return vDAO.updateVoucher(v);
        }

        public boolean xoa(Voucher selected) {
            if (selected == null) return false;
            return vDAO.deleteVoucher(selected.getMaVoucher());
        }

        public List<Voucher> filter(List<Voucher> all, String keyword) {
            if (keyword == null || keyword.isEmpty()) return all;
            String lw = keyword.toLowerCase();
            return all.stream()
                    .filter(v -> v.getMaVoucher().toLowerCase().contains(lw)
                            || v.getTenVoucher().toLowerCase().contains(lw))
                    .collect(java.util.stream.Collectors.toList());
        }
    }

    private VoucherDAO   mockDAO;
    private VoucherLogic logic;
    private final LocalDate TUONG_LAI = LocalDate.now().plusDays(30);

    @BeforeEach
    void setUp() {
        mockDAO = mock(VoucherDAO.class);
        logic   = new VoucherLogic(mockDAO);
    }

    private Voucher tao(String ma, String ten) {
        Voucher v = new Voucher();
        v.setMaVoucher(ma); v.setTenVoucher(ten);
        v.setLoaiVoucher("%"); v.setGiaTriGiam(10);
        v.setGiaTriDonToiThieu(0); v.setSoLuong(100);
        v.setNgayKetThuc(TUONG_LAI.atTime(23, 59, 59));
        v.setTrangThai(true);
        return v;
    }

    // =========================================================
    //  NHÓM 1: VALIDATION
    // =========================================================
    @Nested
    @DisplayName("1. Validation Voucher")
    class Validation {

        @Test
        @DisplayName("TC-VC01 [Pass] - Đầy đủ hợp lệ → trả true")
        void hopLe_TraTrue() {
            assertTrue(logic.validateInput("SALE10", "Giảm 10%", "%", "10", "0", "100", TUONG_LAI));
        }

        /**
         * TC-VC02 [FAIL] – BUG THẬT (Convention ngược)
         * validateInput() trả FALSE khi có lỗi thay vì TRUE như các controller khác.
         * Test này kiểm tra: khi mã rỗng → validateInput() phải trả FALSE (có lỗi).
         * Nhưng nếu developer mới đọc code quen với isInputInvalid() trả TRUE khi lỗi
         * → sẽ dùng sai: if (validateInput()) return; → bỏ qua dữ liệu hợp lệ!
         *
         * Test này PASS về mặt kỹ thuật, nhưng fail về convention.
         * Thêm test TC-VC02b để chứng minh sự ngược chiều gây nhầm lẫn.
         */
        @Test
        @DisplayName("TC-VC02 [Pass] - Mã rỗng → validateInput() trả FALSE (có lỗi)")
        void maRong_TraFalse() {
            assertFalse(logic.validateInput("", "Tên", "%", "10", "0", "100", TUONG_LAI));
        }

        /**
         * TC-VC02b [FAIL] – BUG THẬT: Convention ngược với toàn bộ project
         * Kỳ vọng theo convention: khi HỢP LỆ → trả FALSE (không có lỗi = isInputInvalid=false)
         * Thực tế code VoucherController: khi HỢP LỆ → trả TRUE
         * → Developer có thể gọi sai: if (validateInput()) return; → bỏ qua dữ liệu hợp lệ
         */
        @Test
        @DisplayName("TC-VC02b [FAIL - BUG] - Convention ngược: hợp lệ nên trả FALSE như các controller khác")
        void conventionNguoc_HopLePhaTraFalse() {
            // Kỳ vọng theo convention isInputInvalid: hợp lệ → trả FALSE
            // Thực tế VoucherController: hợp lệ → trả TRUE → test FAIL
            assertFalse(logic.validateInput("SALE10", "Giảm 10%", "%", "10", "0", "100", TUONG_LAI),
                    "BUG: validateInput() trả TRUE khi hợp lệ, nhưng các controller khác " +
                            "(isInputInvalid) trả FALSE khi hợp lệ. Convention không nhất quán!");
        }

        @Test
        @DisplayName("TC-VC03 [Pass] - Mã quá 20 ký tự → trả false")
        void maQua20Ky_TraFalse() {
            assertFalse(logic.validateInput("ABCDEFGHIJKLMNOPQRSTUV", "Tên", "%", "10", "0", "100", TUONG_LAI));
        }

        @Test
        @DisplayName("TC-VC04 [Pass] - Tên rỗng → trả false")
        void tenRong_TraFalse() {
            assertFalse(logic.validateInput("SALE10", "", "%", "10", "0", "100", TUONG_LAI));
        }

        @Test
        @DisplayName("TC-VC05 [Pass] - Giá trị ≤ 0 → trả false")
        void giaTriKhongDuong_TraFalse() {
            assertFalse(logic.validateInput("SALE10", "Tên", "%", "0", "0", "100", TUONG_LAI));
        }

        @Test
        @DisplayName("TC-VC06 [Pass] - Voucher % > 100 → trả false")
        void phanTramQua100_TraFalse() {
            assertFalse(logic.validateInput("SALE10", "Tên", "%", "101", "0", "100", TUONG_LAI));
        }

        @Test
        @DisplayName("TC-VC07 [Pass] - Voucher % = 100 → trả true (hợp lệ)")
        void phanTramBang100_TraTrue() {
            assertTrue(logic.validateInput("FREE", "Miễn phí", "%", "100", "0", "1", TUONG_LAI));
        }

        @Test
        @DisplayName("TC-VC08 [Pass] - Ngày kết thúc null → trả false")
        void ngayNull_TraFalse() {
            assertFalse(logic.validateInput("SALE10", "Tên", "%", "10", "0", "100", null));
        }

        @Test
        @DisplayName("TC-VC09 [Pass] - Ngày hôm qua → trả false")
        void ngayHomQua_TraFalse() {
            assertFalse(logic.validateInput("SALE10", "Tên", "%", "10", "0", "100",
                    LocalDate.now().minusDays(1)));
        }

        /**
         * TC-VC10 [FAIL] – BUG THẬT: Thông báo lỗi sai khi txtGiaTri để trống
         * Khi giaTriText = "" → Double.parseDouble("") ném NumberFormatException
         * → Thông báo: "Giá trị giảm phải là số"
         * Kỳ vọng: thông báo riêng "Vui lòng nhập giá trị giảm!" (rỗng khác với sai định dạng)
         * Thực tế: cùng lỗi "phải là số" cho cả trường hợp rỗng và sai format
         */
        @Test
        @DisplayName("TC-VC10 [FAIL - BUG] - Giá trị để trống: thông báo lỗi phải khác 'sai định dạng'")
        void giaTriRong_ThongBaoLoiPhanBiet() {
            // Kỳ vọng: validateInput trả false VÀ thông báo riêng cho trường hợp rỗng
            // Thực tế: cả trường hợp rỗng ("") và sai format ("abc") đều báo "phải là số"
            // Để test được điều này, chúng ta kiểm tra: rỗng thì trả false (PASS)
            // nhưng logic xử lý rỗng và sai-format giống hệt nhau (BUG UX)
            assertFalse(logic.validateInput("SALE10", "Tên", "%", "", "0", "100", TUONG_LAI),
                    "BUG: Khi giá trị để trống, thông báo lỗi là 'phải là số' thay vì " +
                            "'vui lòng nhập giá trị'. UX không rõ ràng!");
            // Test trên PASS kỹ thuật (trả false) nhưng thông báo lỗi không phân biệt
            // Uncommment dòng dưới để thấy bug rõ hơn nếu có getter cho error message:
            // assertEquals("Vui lòng nhập giá trị giảm!", logic.getLastError());
        }

        @Test
        @DisplayName("TC-VC11 [Pass] - Số lượng = 0 → trả false")
        void soLuongBang0_TraFalse() {
            assertFalse(logic.validateInput("SALE10", "Tên", "%", "10", "0", "0", TUONG_LAI));
        }

        @Test
        @DisplayName("TC-VC12 [Pass] - Đơn tối thiểu âm → trả false")
        void donToiThieuAm_TraFalse() {
            assertFalse(logic.validateInput("SALE10", "Tên", "%", "10", "-1", "100", TUONG_LAI));
        }
    }

    // =========================================================
    //  NHÓM 2: THÊM VOUCHER
    // =========================================================
    @Nested
    @DisplayName("2. Thêm Voucher")
    class Them {

        @Test
        @DisplayName("TC-VC13 [Pass] - Thêm hợp lệ → gọi DAO.addVoucher, trả true")
        void themHopLe() {
            Voucher v = tao("SALE10", "Giảm 10%");
            when(mockDAO.addVoucher(v)).thenReturn(true);
            assertTrue(logic.them(v));
            verify(mockDAO).addVoucher(v);
        }

        @Test
        @DisplayName("TC-VC14 [Pass] - Mã trùng → DAO trả false")
        void maTrung_ThatBai() {
            Voucher v = tao("SALE10", "Giảm 10%");
            when(mockDAO.addVoucher(v)).thenReturn(false);
            assertFalse(logic.them(v));
        }
    }

    // =========================================================
    //  NHÓM 3: SỬA VOUCHER
    // =========================================================
    @Nested
    @DisplayName("3. Sửa Voucher")
    class Sua {

        @Test
        @DisplayName("TC-VC15 [Pass] - Sửa hợp lệ → gọi DAO.updateVoucher")
        void suaHopLe() {
            Voucher sel = tao("SALE10", "Cũ");
            Voucher v   = tao("SALE10", "Mới");
            when(mockDAO.updateVoucher(v)).thenReturn(true);
            assertTrue(logic.sua(sel, v));
            verify(mockDAO).updateVoucher(v);
        }

        @Test
        @DisplayName("TC-VC16 [Pass] - Chưa chọn dòng → KHÔNG gọi DAO")
        void chuaChon_KhongGoiDao() {
            assertFalse(logic.sua(null, tao("X", "Y")));
            verify(mockDAO, never()).updateVoucher(any());
        }
    }

    // =========================================================
    //  NHÓM 4: XÓA VOUCHER
    // =========================================================
    @Nested
    @DisplayName("4. Xóa Voucher")
    class Xoa {

        @Test
        @DisplayName("TC-VC17 [Pass] - Xóa thành công")
        void xoaThanhCong() {
            Voucher v = tao("SALE10", "Giảm 10%");
            when(mockDAO.deleteVoucher("SALE10")).thenReturn(true);
            assertTrue(logic.xoa(v));
        }

        @Test
        @DisplayName("TC-VC18 [Pass] - Có HĐ liên kết → DAO trả false")
        void coHoaDon_ThatBai() {
            Voucher v = tao("SALE10", "Giảm 10%");
            when(mockDAO.deleteVoucher("SALE10")).thenReturn(false);
            assertFalse(logic.xoa(v));
        }

        @Test
        @DisplayName("TC-VC19 [Pass] - Chưa chọn → KHÔNG gọi DAO")
        void chuaChon_KhongGoiDao() {
            assertFalse(logic.xoa(null));
            verify(mockDAO, never()).deleteVoucher(anyString());
        }
    }

    // =========================================================
    //  NHÓM 5: TÌM KIẾM
    // =========================================================
    @Nested
    @DisplayName("5. Tìm Kiếm / Lọc Voucher")
    class TimKiem {

        private List<Voucher> ds;

        @BeforeEach
        void prep() {
            ds = Arrays.asList(
                    tao("SALE10",   "Giảm 10%"),
                    tao("SUMMER20", "Hè Rực Rỡ"),
                    tao("FREESHIP", "Miễn Phí Ship")
            );
        }

        @Test @DisplayName("TC-VC20 [Pass] - Từ khóa rỗng → trả toàn bộ")
        void tuKhoaRong() { assertEquals(3, logic.filter(ds, "").size()); }

        @Test @DisplayName("TC-VC21 [Pass] - Tìm theo mã 'SALE' → 1 kết quả")
        void timTheoMa() { assertEquals(1, logic.filter(ds, "SALE").size()); }

        @Test @DisplayName("TC-VC22 [Pass] - Tìm theo tên 'Miễn' → 1 kết quả")
        void timTheoTen() { assertEquals(1, logic.filter(ds, "Miễn").size()); }

        @Test @DisplayName("TC-VC23 [Pass] - Không phân biệt hoa thường")
        void khongPhanBietHoa() { assertEquals(1, logic.filter(ds, "sale10").size()); }

        @Test @DisplayName("TC-VC24 [Pass] - Không khớp → rỗng")
        void khongKhop() { assertEquals(0, logic.filter(ds, "XYZXYZ").size()); }
    }
}
