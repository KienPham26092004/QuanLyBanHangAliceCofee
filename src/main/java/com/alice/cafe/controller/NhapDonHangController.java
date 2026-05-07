package com.alice.cafe.controller;

import com.alice.cafe.dao.*;
import com.alice.cafe.model.*;
import com.alice.cafe.utils.IDGenerator;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.util.StringConverter;

import javafx.concurrent.Task;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;

public class NhapDonHangController implements Initializable {

    // =========================================================================
    // HẰNG SỐ HỆ THỐNG ĐIỂM THƯỞNG
    // =========================================================================
    private static final int    TIEN_PER_DIEM = 10000; // 10,000đ = 1 điểm
    private static final int    DIEM_DE_DOI   = 30;    // 30 điểm → được giảm
    private static final double TY_LE_GIAM    = 0.10;  // Giảm 10%

    // =========================================================================
    // FXML FIELDS
    // =========================================================================
    @FXML private TextField     txtSdt, txtTenKhach, txtTimKiem;
    @FXML private ComboBox<String> cbTrangThai;
    @FXML private ComboBox<Ban> cbBan;
    @FXML private CheckBox      chkMangVe;
    @FXML private TextField     txtMaVoucher;
    @FXML private Label         lblVoucherInfo;
    @FXML private Label         lblGiamGiaInfo;
    @FXML private Button        btnLuu, btnHuy;
    @FXML private Label         lblTongTien;

    // Labels chi tiết breakdown tiền (từ NhapDonHangView.fxml mới)
    @FXML private Label lblTongHang;
    @FXML private HBox  hboxGiamKhach;
    @FXML private Label lblTenGiamKhach;
    @FXML private Label lblSoTienGiamKhach;
    @FXML private HBox  hboxGiamVoucher;
    @FXML private Label lblTenGiamVoucher;
    @FXML private Label lblSoTienGiamVoucher;

    // Bảng Sản Phẩm
    @FXML private TableView<SanPham>             tblSanPham;
    @FXML private TableColumn<SanPham, String>   colTenSP;
    @FXML private TableColumn<SanPham, Double>   colDonGia;
    @FXML private TableColumn<SanPham, Void>     colAction;

    // Bảng Giỏ Hàng
    @FXML private TableView<GioHangItem>          tblGioHang;
    @FXML private TableColumn<GioHangItem, String>  colGioTen;
    @FXML private TableColumn<GioHangItem, Integer> colGioSL;
    @FXML private TableColumn<GioHangItem, Double>  colGioThanhTien;
    @FXML private TableColumn<GioHangItem, Void>    colGioXoa;

    // =========================================================================
    // DAO & STATE
    // =========================================================================
    private final SanPhamDAO  spDAO      = new SanPhamDAO();
    private final BanDAO      banDAO     = new BanDAO();
    private final ToppingDAO  toppingDAO = new ToppingDAO();
    private final HoaDonDAO   hoaDonDAO  = new HoaDonDAO();
    private final KhachHangDAO khDAO     = new KhachHangDAO();

    private ObservableList<GioHangItem> gioHangList  = FXCollections.observableArrayList();
    private List<Topping>               listAllTopping;

    private double    currentTongTien      = 0;
    private double    tienGiamGia          = 0; // Giảm từ điểm tích lũy
    private double    soTienGiamVoucher    = 0; // Giảm từ voucher
    private KhachHang khachHangHienTai     = null;
    private Voucher   voucherDangApDung    = null;
    private boolean   khachChonDoiDiem     = false; // Khách có chọn đổi điểm hay không

    // Navigation
    private BorderPane     mainLayout;
    private Node           previousView;
    private HoaDonController parentController;

    // Edit Mode
    private String currentMaHoaDon = null;

    // =========================================================================
    // INITIALIZE
    // =========================================================================
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        cbTrangThai.setItems(FXCollections.observableArrayList("Hoàn thành", "Chưa hoàn thành"));
        cbTrangThai.getSelectionModel().selectFirst();

        // Chỉ load bàn trống khi TẠO MỚI
        List<Ban> listBan = banDAO.getBanTrong();
        cbBan.setItems(FXCollections.observableArrayList(listBan));
        cbBan.setConverter(new StringConverter<Ban>() {
            @Override public String toString(Ban b) { return b != null ? b.getTenBan() : ""; }
            @Override public Ban fromString(String s) { return null; }
        });

        listAllTopping = toppingDAO.getAll();
        setupTableSanPham();
        setupTableGioHang();

        txtSdt.textProperty().addListener((obs, oldVal, newVal) -> xuLyTimKhachHang(newVal));

        if (lblGiamGiaInfo != null) lblGiamGiaInfo.setText("");
    }

    // =========================================================================
    // XỬ LÝ TÌM KHÁCH HÀNG
    // =========================================================================
    private void xuLyTimKhachHang(String sdt) {
        if (sdt == null || sdt.trim().isEmpty()) {
            khachHangHienTai = null;
            khachChonDoiDiem = false;
            txtTenKhach.clear();
            updateLabelGiamGia("", false);
            tinhTongTien();
            return;
        }

        KhachHang kh = khDAO.getBySDT(sdt.trim());

        if (kh != null) {
            khachHangHienTai = kh;
            txtTenKhach.setText(kh.getTenKhachHang());

            if (kh.getDiemTichLuy() >= DIEM_DE_DOI) {
                // Đủ điểm → Hỏi khách có muốn đổi điểm không
                hienThiDialogDoiDiem(kh);
            } else {
                // Chưa đủ điểm → hiển thị tiến độ
                khachChonDoiDiem = false;
                updateLabelGiamGia(
                        String.format("⭐ Khách thân thiết: %s | Điểm: %d/%d (Cần thêm %d điểm nữa)",
                                kh.getTenKhachHang(),
                                kh.getDiemTichLuy(),
                                DIEM_DE_DOI,
                                DIEM_DE_DOI - kh.getDiemTichLuy()), false);
            }
        } else {
            khachHangHienTai = null;
            khachChonDoiDiem = false;
            updateLabelGiamGia("Khách mới – Sẽ tự động tích điểm sau đơn hàng này", false);
        }
        tinhTongTien();
    }

    /**
     * Hiện dialog hỏi khách có muốn dùng điểm tích lũy để giảm giá không.
     */
    private void hienThiDialogDoiDiem(KhachHang kh) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Đổi điểm tích lũy");
        alert.setHeaderText("🎁 Khách hàng đủ điều kiện đổi điểm!");
        alert.setContentText(String.format(
                "Khách: %s\n" +
                        "Điểm hiện có: %d điểm\n" +
                        "Điểm cần dùng: %d điểm\n" +
                        "Ưu đãi nhận được: Giảm %.0f%% trên tổng đơn hàng\n\n" +
                        "Khách có muốn đổi điểm để được giảm giá không?",
                kh.getTenKhachHang(),
                kh.getDiemTichLuy(),
                DIEM_DE_DOI,
                TY_LE_GIAM * 100));

        ButtonType btnCo    = new ButtonType("✔ Có, đổi điểm", ButtonBar.ButtonData.YES);
        ButtonType btnKhong = new ButtonType("✘ Không, giữ điểm", ButtonBar.ButtonData.NO);
        alert.getButtonTypes().setAll(btnCo, btnKhong);

        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == btnCo) {
            khachChonDoiDiem = true;
            updateLabelGiamGia(
                    String.format("🎁 Đã chọn đổi điểm: %s | %d điểm → Giảm %.0f%%",
                            kh.getTenKhachHang(), kh.getDiemTichLuy(), TY_LE_GIAM * 100), true);
        } else {
            khachChonDoiDiem = false;
            updateLabelGiamGia(
                    String.format("⭐ Khách thân thiết: %s | Điểm: %d (Không đổi điểm lần này)",
                            kh.getTenKhachHang(), kh.getDiemTichLuy()), false);
        }
    }

    private void updateLabelGiamGia(String msg, boolean isDiscount) {
        if (lblGiamGiaInfo == null) return;
        lblGiamGiaInfo.setText(msg);
        lblGiamGiaInfo.setStyle(isDiscount
                ? "-fx-text-fill: #27ae60; -fx-font-weight: bold; -fx-font-size: 13px;"
                : "-fx-text-fill: #7f8c8d; -fx-font-size: 12px;");
    }

    // =========================================================================
    // TÍNH TỔNG TIỀN (Logic đầy đủ)
    // =========================================================================
    private void tinhTongTien() {
        double tongHang = gioHangList.stream().mapToDouble(GioHangItem::getThanhTien).sum();
        tienGiamGia  = 0;

        // === GIẢM TỪ ĐIỂM TÍCH LŨY ===
        boolean coGiamDiem = false;
        if (khachHangHienTai != null && khachHangHienTai.getDiemTichLuy() >= DIEM_DE_DOI
                && khachChonDoiDiem) {
            tienGiamGia = Math.round(tongHang * TY_LE_GIAM);
            coGiamDiem  = true;
        }

        // === GIẢM TỪ VOUCHER ===
        soTienGiamVoucher = 0;
        boolean coGiamVoucher = false;
        String  tenVoucher    = "";

        if (voucherDangApDung != null) {
            if (voucherDangApDung.getDaDung() < voucherDangApDung.getSoLuong()
                    && voucherDangApDung.isTrangThai()) {

                if (tongHang >= voucherDangApDung.getGiaTriDonToiThieu()) {
                    String loai = voucherDangApDung.getLoaiVoucher();
                    if ("%".equals(loai) || "Phần trăm".equalsIgnoreCase(loai)) {
                        soTienGiamVoucher = tongHang * (voucherDangApDung.getGiaTriGiam() / 100.0);
                        Double toiDa = voucherDangApDung.getGiamToiDa();
                        if (toiDa != null && toiDa > 0 && soTienGiamVoucher > toiDa) {
                            soTienGiamVoucher = toiDa;
                            tenVoucher = String.format("%s (%.0f%% - tối đa %,.0f đ)",
                                    voucherDangApDung.getMaVoucher(),
                                    voucherDangApDung.getGiaTriGiam(), toiDa);
                        } else {
                            tenVoucher = String.format("%s (%.0f%% × %,.0f đ)",
                                    voucherDangApDung.getMaVoucher(),
                                    voucherDangApDung.getGiaTriGiam(), tongHang);
                        }
                    } else {
                        soTienGiamVoucher = Math.min(voucherDangApDung.getGiaTriGiam(), tongHang);
                        tenVoucher = String.format("%s (cố định)", voucherDangApDung.getMaVoucher());
                    }
                    soTienGiamVoucher = Math.round(soTienGiamVoucher);
                    coGiamVoucher = true;

                    if (lblVoucherInfo != null) {
                        lblVoucherInfo.setText("✔ Áp dụng: -" +
                                String.format("%,.0f đ", soTienGiamVoucher));
                        lblVoucherInfo.setStyle("-fx-text-fill: #27ae60; -fx-font-size: 12px;");
                    }
                } else {
                    // Đơn chưa đủ điều kiện
                    soTienGiamVoucher = 0;
                    if (lblVoucherInfo != null) {
                        lblVoucherInfo.setText(String.format("⚠ Cần thêm %,.0f đ để dùng voucher",
                                voucherDangApDung.getGiaTriDonToiThieu() - tongHang));
                        lblVoucherInfo.setStyle("-fx-text-fill: #e67e22; -fx-font-size: 12px;");
                    }
                }
            } else {
                voucherDangApDung = null;
            }
        }

        // === THỰC THU ===
        double tongGiam = tienGiamGia + soTienGiamVoucher;
        currentTongTien = Math.max(0, tongHang - tongGiam);

        // === CẬP NHẬT UI CHI TIẾT ===
        if (lblTongHang != null)
            lblTongHang.setText(String.format("%,.0f đ", tongHang));

        // Dòng giảm điểm
        if (hboxGiamKhach != null) {
            hboxGiamKhach.setVisible(coGiamDiem);
            hboxGiamKhach.setManaged(coGiamDiem);
            if (coGiamDiem) {
                if (lblTenGiamKhach != null)
                    lblTenGiamKhach.setText(String.format(
                            "Điểm tích lũy (%d điểm, -%.0f%%):",
                            khachHangHienTai.getDiemTichLuy(), TY_LE_GIAM * 100));
                if (lblSoTienGiamKhach != null)
                    lblSoTienGiamKhach.setText("- " + String.format("%,.0f đ", tienGiamGia));
            }
        }

        // Dòng giảm voucher
        if (hboxGiamVoucher != null) {
            hboxGiamVoucher.setVisible(coGiamVoucher);
            hboxGiamVoucher.setManaged(coGiamVoucher);
            if (coGiamVoucher) {
                if (lblTenGiamVoucher != null)
                    lblTenGiamVoucher.setText("Voucher " + tenVoucher + ":");
                if (lblSoTienGiamVoucher != null)
                    lblSoTienGiamVoucher.setText("- " + String.format("%,.0f đ", soTienGiamVoucher));
            }
        }

        // Thực thu
        lblTongTien.setText(String.format("%,.0f VNĐ", currentTongTien));
    }

    // =========================================================================
    // LƯU HÓA ĐƠN
    // =========================================================================
    @FXML
    public void handleLuu() {
        if (gioHangList.isEmpty()) {
            showAlert("Giỏ hàng đang trống, không thể lưu hóa đơn!");
            return;
        }
        if (!chkMangVe.isSelected() && cbBan.getSelectionModel().getSelectedItem() == null) {
            showAlert("Vui lòng chọn bàn hoặc tích chọn 'Mang về'!");
            return;
        }

        // === Thu thập dữ liệu trên UI Thread TRƯỚC khi vào Task ===
        final String sdt          = txtSdt.getText().trim();
        final String tenKhach     = txtTenKhach.getText().trim();
        final String trangThai    = cbTrangThai.getValue();
        final String maBan        = chkMangVe.isSelected() ? null
                : cbBan.getSelectionModel().getSelectedItem().getMaBan();
        final double tongTienHang = gioHangList.stream().mapToDouble(GioHangItem::getThanhTien).sum();
        final double tongGiamGia  = tienGiamGia + soTienGiamVoucher;
        final double tongTienThucThu = currentTongTien;
        final String maVoucher    = (voucherDangApDung != null) ? voucherDangApDung.getMaVoucher() : null;
        final boolean coGiamDiem  = (khachHangHienTai != null
                && khachHangHienTai.getDiemTichLuy() >= DIEM_DE_DOI
                && khachChonDoiDiem);
        final KhachHang khSnapshot = khachHangHienTai;
        final Voucher   vouSnapshot = voucherDangApDung;
        final List<GioHangItem> itemsSnapshot = new ArrayList<>(gioHangList);
        final String maHoaDonEdit = currentMaHoaDon;

        // === Kiểm tra kho lần cuối trước khi lưu (chặn race condition) ===
        if (maHoaDonEdit == null) { // Chỉ kiểm tra khi TẠO MỚI (sửa đơn đã hoàn kho cũ rồi)
            String loi = hoaDonDAO.kiemTraDuKho(itemsSnapshot);
            if (loi != null) {
                showAlert("⚠ Không thể lưu đơn hàng!\n" + loi);
                return;
            }
        }

        String maNVTemp = com.alice.cafe.utils.SessionManager.getMaNhanVien();
        final String maNVLuuDon = (maNVTemp == null || maNVTemp.isEmpty()) ? "ADMIN" : maNVTemp;

        // === Vô hiệu hóa nút để tránh bấm 2 lần ===
        btnLuu.setDisable(true);
        btnHuy.setDisable(true);
        btnLuu.setText("Đang lưu...");

        // === Chạy DB trên background thread ===
        Task<Boolean> taskLuu = new Task<>() {
            String thongBaoKetQua = "";

            @Override
            protected Boolean call() throws Exception {
                boolean thanhCong;

                if (maHoaDonEdit == null) {
                    // --- TẠO MỚI ---
                    // Thêm khách mới nếu cần
                    if (!sdt.isEmpty() && khSnapshot == null && !tenKhach.isEmpty()) {
                        KhachHang newKh = new KhachHang();
                        newKh.setSdt(sdt);
                        newKh.setTenKhachHang(tenKhach);
                        newKh.setDiemTichLuy(0);
                        khDAO.add(newKh);
                    }

                    String newMaHD = IDGenerator.taoMaMoi("HOA_DON", "HD", "ma_hoa_don");
                    thanhCong = hoaDonDAO.addHoaDon(
                            newMaHD, maNVLuuDon, sdt, maBan,
                            tongTienHang, tongGiamGia,
                            itemsSnapshot, trangThai, maVoucher);

                    if (thanhCong) {
                        // Voucher đã được cập nhật da_dung bên trong HoaDonDAO.addHoaDon()
                        // nên không cần gọi lại ở đây nữa

                        // Xử lý điểm tích lũy
                        if (!sdt.isEmpty()) {
                            if (coGiamDiem) khDAO.truDiem(sdt, DIEM_DE_DOI);
                            khDAO.tichDiemTheoTien(sdt, tongTienThucThu);
                        }

                        StringBuilder sb = new StringBuilder("Lưu hóa đơn thành công!");
                        if (tongGiamGia > 0)
                            sb.append("\nTổng giảm: ").append(String.format("%,.0f", tongGiamGia)).append(" VNĐ");
                        if (!sdt.isEmpty()) {
                            int diemTich = (int)(tongTienThucThu / TIEN_PER_DIEM);
                            if (diemTich > 0)
                                sb.append("\n⭐ Tích được: +").append(diemTich).append(" điểm");
                        }
                        thongBaoKetQua = sb.toString();
                    }
                } else {
                    // --- CẬP NHẬT ---
                    thanhCong = hoaDonDAO.updateHoaDon(
                            maHoaDonEdit, maBan, trangThai,
                            itemsSnapshot, tongTienHang, tongGiamGia, maVoucher);
                    if (thanhCong) thongBaoKetQua = "Cập nhật hóa đơn thành công!";
                }
                return thanhCong;
            }
        };

        // Khi task chạy xong → cập nhật UI trên JavaFX Thread
        taskLuu.setOnSucceeded(e -> {
            boolean ok = taskLuu.getValue();
            btnLuu.setDisable(false);
            btnHuy.setDisable(false);
            btnLuu.setText(maHoaDonEdit == null ? "Lưu hóa đơn" : "Cập nhật đơn");

            if (ok) {
                // Xây thông báo lại (dữ liệu đã có sẵn ở outer scope)
                StringBuilder thongBao = new StringBuilder(
                        maHoaDonEdit == null ? "Lưu hóa đơn thành công!" : "Cập nhật hóa đơn thành công!");
                if (tongGiamGia > 0)
                    thongBao.append("\nTổng giảm: ").append(String.format("%,.0f", tongGiamGia)).append(" VNĐ");
                if (!sdt.isEmpty() && maHoaDonEdit == null) {
                    int diemTich = (int)(tongTienThucThu / TIEN_PER_DIEM);
                    if (diemTich > 0)
                        thongBao.append("\n⭐ Tích được: +").append(diemTich).append(" điểm");
                }
                showAlert(thongBao.toString());
                goBack();
            } else {
                showAlert("Lỗi: Không thể lưu hóa đơn. Vui lòng kiểm tra lại dữ liệu!");
            }
        });

        taskLuu.setOnFailed(e -> {
            btnLuu.setDisable(false);
            btnHuy.setDisable(false);
            btnLuu.setText(maHoaDonEdit == null ? "Lưu hóa đơn" : "Cập nhật đơn");
            Throwable ex = taskLuu.getException();
            showAlert("Lỗi hệ thống: " + (ex != null ? ex.getMessage() : "Không xác định"));
        });

        new Thread(taskLuu).start();
    }

    // =========================================================================
    // VOUCHER
    // =========================================================================
    @FXML
    public void handleApDungVoucher() {
        String ma = txtMaVoucher.getText().trim().toUpperCase();
        if (ma.isEmpty()) {
            voucherDangApDung = null;
            soTienGiamVoucher = 0;
            if (lblVoucherInfo != null) lblVoucherInfo.setText("");
            tinhTongTien();
            return;
        }

        Voucher v = new VoucherDAO().getVoucherByMa(ma);
        if (v == null) { showAlert("Mã voucher không tồn tại!"); resetVoucher(); return; }
        if (v.getNgayKetThuc() != null && v.getNgayKetThuc().isBefore(java.time.LocalDateTime.now())) {
            showAlert("Voucher này đã HẾT HẠN sử dụng!"); resetVoucher(); return;
        }
        if (v.getDaDung() >= v.getSoLuong()) {
            showAlert("Voucher này đã HẾT LƯỢT sử dụng!"); resetVoucher(); return;
        }
        if (!v.isTrangThai()) {
            showAlert("Voucher hiện đang bị khóa!"); resetVoucher(); return;
        }
        double tongGoc = gioHangList.stream().mapToDouble(GioHangItem::getThanhTien).sum();
        if (tongGoc < v.getGiaTriDonToiThieu()) {
            showAlert(String.format("Đơn hàng chưa đủ điều kiện tối thiểu (%,.0f đ)",
                    v.getGiaTriDonToiThieu()));
            resetVoucher(); return;
        }

        this.voucherDangApDung = v;
        showAlert("✔ Áp dụng voucher thành công: " + v.getTenVoucher());
        tinhTongTien();
    }

    @FXML
    public void handleXoaVoucher() {
        txtMaVoucher.clear();
        voucherDangApDung = null;
        soTienGiamVoucher = 0;
        if (lblVoucherInfo != null) lblVoucherInfo.setText("");
        tinhTongTien();
    }

    private void resetVoucher() {
        voucherDangApDung = null;
        soTienGiamVoucher = 0;
        tinhTongTien();
    }

    // =========================================================================
    // NAVIGATION
    // =========================================================================
    public void setNavigation(BorderPane layout, Node prevNode, HoaDonController controller) {
        this.mainLayout       = layout;
        this.previousView     = prevNode;
        this.parentController = controller;
    }

    // =========================================================================
    // SET EDIT DATA
    // =========================================================================
    public void setEditData(String maHD, String sdt, String ten, String trangThai,
                            List<GioHangItem> items, String maBanCheck,
                            double giamGia, String maVoucher) {
        this.currentMaHoaDon = maHD;

        // Load TẤT CẢ bàn khi ở chế độ sửa (kể cả bàn đang có người)
        List<Ban> tatCaBan = banDAO.getAllBan();
        cbBan.setItems(FXCollections.observableArrayList(tatCaBan));

        // Gán SĐT → trigger listener tìm khách
        txtSdt.setText(sdt != null ? sdt : "");
        if (ten != null && !ten.isEmpty()) txtTenKhach.setText(ten);

        // Trạng thái
        if (trangThai != null) cbTrangThai.setValue(trangThai);

        // Giỏ hàng
        if (items != null) gioHangList.setAll(items);

        // Voucher
        if (maVoucher != null && !maVoucher.isEmpty()) {
            txtMaVoucher.setText(maVoucher);
            Voucher v = new VoucherDAO().getVoucherByMa(maVoucher);
            if (v != null) {
                this.voucherDangApDung = v;
                if (lblVoucherInfo != null) {
                    lblVoucherInfo.setText("✔ Voucher: " + v.getTenVoucher());
                    lblVoucherInfo.setStyle("-fx-text-fill: #27ae60; -fx-font-size: 12px;");
                }
            }
        } else {
            txtMaVoucher.clear();
            this.voucherDangApDung = null;
            if (lblVoucherInfo != null) lblVoucherInfo.setText("");
        }

        // Xử lý bàn
        if (maBanCheck == null || maBanCheck.trim().isEmpty()) {
            chkMangVe.setSelected(true);
            cbBan.setDisable(true);
            cbBan.getSelectionModel().clearSelection();
        } else {
            chkMangVe.setSelected(false);
            cbBan.setDisable(false);
            boolean timThay = false;
            for (Ban b : cbBan.getItems()) {
                if (b.getMaBan() != null && b.getMaBan().equals(maBanCheck)) {
                    cbBan.getSelectionModel().select(b);
                    timThay = true;
                    break;
                }
            }
            if (!timThay)
                System.out.println("[WARN] Khong tim thay ban: " + maBanCheck);
        }

        btnLuu.setText("Cập nhật đơn");
        tinhTongTien();
    }

    // =========================================================================
    // SETUP BẢNG
    // =========================================================================
    private void setupTableSanPham() {
        colTenSP.setCellValueFactory(new PropertyValueFactory<>("tenSanPham"));
        colDonGia.setCellValueFactory(new PropertyValueFactory<>("donGia"));
        colAction.setCellFactory(param -> new TableCell<>() {
            private final Button btn = new Button("+");
            { btn.setStyle("-fx-background-color: #3498db; -fx-text-fill: white;");
                btn.setOnAction(e -> themVaoGio(getTableView().getItems().get(getIndex()))); }
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : btn);
            }
        });
        tblSanPham.setItems(FXCollections.observableArrayList(spDAO.getAll()));
    }

    private void setupTableGioHang() {
        colGioTen.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getTenDayDu()));
        colGioTen.setCellFactory(tc -> {
            TableCell<GioHangItem, String> cell = new TableCell<>();
            Text text = new Text();
            cell.setGraphic(text);
            text.wrappingWidthProperty().bind(colGioTen.widthProperty().subtract(10));
            text.textProperty().bind(cell.itemProperty());
            return cell;
        });

        colGioSL.setCellValueFactory(new PropertyValueFactory<>("soLuong"));
        colGioSL.setCellFactory(param -> new TableCell<GioHangItem, Integer>() {
            private final Button btnGiam = new Button("-");
            private final Button btnTang = new Button("+");
            private final Label  lblSL   = new Label();
            private final HBox   pane    = new HBox(5, btnGiam, lblSL, btnTang);
            {
                pane.setAlignment(Pos.CENTER);
                btnGiam.setStyle("-fx-font-size: 10px; -fx-min-width: 25px;");
                btnTang.setStyle("-fx-font-size: 10px; -fx-min-width: 25px; -fx-background-color: #3498db; -fx-text-fill: white;");
                lblSL.setStyle("-fx-font-weight: bold;");
                btnGiam.setOnAction(e -> {
                    GioHangItem item = getTableView().getItems().get(getIndex());
                    if (item.getSoLuong() > 1) {
                        item.setSoLuong(item.getSoLuong() - 1);
                        updateItem(item.getSoLuong(), false);
                        item.tinhThanhTien(); tblGioHang.refresh(); tinhTongTien();
                    }
                });
                btnTang.setOnAction(e -> {
                    GioHangItem item = getTableView().getItems().get(getIndex());
                    item.setSoLuong(item.getSoLuong() + 1);
                    updateItem(item.getSoLuong(), false);
                    item.tinhThanhTien(); tblGioHang.refresh(); tinhTongTien();
                });
            }
            @Override protected void updateItem(Integer item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) setGraphic(null);
                else { lblSL.setText(String.valueOf(item)); setGraphic(pane); }
            }
        });

        colGioThanhTien.setCellValueFactory(new PropertyValueFactory<>("thanhTien"));
        colGioThanhTien.setCellFactory(tc -> new TableCell<GioHangItem, Double>() {
            @Override protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) setText(null);
                else setText(String.format("%,.0f", item));
            }
        });

        colGioXoa.setCellFactory(param -> new TableCell<>() {
            private final Button btn = new Button("X");
            { btn.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-font-weight: bold;");
                btn.setOnAction(e -> { gioHangList.remove(getTableView().getItems().get(getIndex())); tinhTongTien(); }); }
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : btn);
            }
        });

        tblGioHang.setItems(gioHangList);
        tblGioHang.setRowFactory(tv -> {
            TableRow<GioHangItem> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty())
                    hienThiChonTopping(row.getItem());
            });
            return row;
        });
    }

    // =========================================================================
    // THÊM VÀO GIỎ
    // =========================================================================
    private void themVaoGio(SanPham sp) {
        // Tính số lượng sản phẩm này đang có trong giỏ
        int soLuongTrongGio = gioHangList.stream()
                .filter(i -> i.getMaSanPham().equals(sp.getMaSanPham()))
                .mapToInt(GioHangItem::getSoLuong)
                .sum();

        // Kiểm tra kho: thêm 1 ly nữa có đủ nguyên liệu không?
        String nlThieu = hoaDonDAO.kiemTraKhoCuaMon(sp.getMaSanPham(), 1, soLuongTrongGio);
        if (nlThieu != null) {
            showAlert("⚠ Không đủ nguyên liệu!\n\"" + sp.getTenSanPham() + "\" không thể thêm vì nguyên liệu \"" + nlThieu + "\" đã hết hoặc không đủ.");
            return;
        }

        for (GioHangItem item : gioHangList) {
            if (item.getMaSanPham().equals(sp.getMaSanPham())
                    && "M".equals(item.getSize())
                    && (item.getDsTopping() == null || item.getDsTopping().isEmpty())) {
                item.setSoLuong(item.getSoLuong() + 1);
                item.tinhThanhTien();
                tblGioHang.refresh(); tinhTongTien();
                return;
            }
        }
        GioHangItem newItem = new GioHangItem();
        newItem.setMaSanPham(sp.getMaSanPham());
        newItem.setTenSanPham(sp.getTenSanPham());
        newItem.setSoLuong(1);
        newItem.setDonGia(sp.getDonGia());
        newItem.setSize("M"); newItem.setGiaSize(0);
        newItem.setDsTopping(new ArrayList<>()); newItem.setGiaTopping(0);
        newItem.tinhThanhTien();
        gioHangList.add(newItem);
        tinhTongTien();
    }

    // =========================================================================
    // CHỌN TOPPING
    // =========================================================================
    private void hienThiChonTopping(GioHangItem item) {
        Dialog<Boolean> dialog = new Dialog<>();
        dialog.setTitle("Tùy chọn món");
        dialog.setHeaderText("Tùy chỉnh: " + item.getTenSanPham());
        ButtonType btnLuuType = new ButtonType("Lưu", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnLuuType, ButtonType.CANCEL);

        VBox mainBox = new VBox(15); mainBox.setPadding(new Insets(10));

        Label lblSize = new Label("Chọn kích thước:"); lblSize.setStyle("-fx-font-weight: bold;");
        HBox boxSize = new HBox(20); ToggleGroup groupSize = new ToggleGroup();
        RadioButton rbM = new RadioButton("Size M (Vừa)");
        RadioButton rbL = new RadioButton("Size L (+5.000đ)");
        rbM.setToggleGroup(groupSize); rbL.setToggleGroup(groupSize);
        rbM.setUserData("M"); rbL.setUserData("L");
        if ("L".equals(item.getSize())) rbL.setSelected(true); else rbM.setSelected(true);
        boxSize.getChildren().addAll(rbM, rbL);

        Label lblTop = new Label("Chọn Topping:"); lblTop.setStyle("-fx-font-weight: bold;");
        VBox boxTopping = new VBox(8);
        List<CheckBox> checkBoxes = new ArrayList<>();
        for (Topping t : listAllTopping) {
            CheckBox ck = new CheckBox(t.getTenTopping() + " (" + String.format("%,.0f", t.getGiaTopping()) + ")");
            ck.setUserData(t);
            if (item.getDsTopping() != null) {
                for (Topping daCo : item.getDsTopping()) {
                    if (daCo.getMaTopping().equals(t.getMaTopping())) { ck.setSelected(true); break; }
                }
            }
            checkBoxes.add(ck);
            boxTopping.getChildren().add(ck);
        }
        ScrollPane scrollTopping = new ScrollPane(boxTopping);
        scrollTopping.setPrefHeight(150); scrollTopping.setFitToWidth(true);

        mainBox.getChildren().addAll(lblSize, boxSize, new Separator(), lblTop, scrollTopping);
        dialog.getDialogPane().setContent(mainBox);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == btnLuuType) {
                if (groupSize.getSelectedToggle() != null) {
                    String sizeMoi = (String) groupSize.getSelectedToggle().getUserData();
                    item.setSize(sizeMoi);
                    item.setGiaSize("L".equals(sizeMoi) ? 5000 : 0);
                }
                List<Topping> selectedToppings = new ArrayList<>();
                for (CheckBox ck : checkBoxes)
                    if (ck.isSelected()) selectedToppings.add((Topping) ck.getUserData());
                item.setDsTopping(selectedToppings);
                return true;
            }
            return null;
        });

        Optional<Boolean> result = dialog.showAndWait();
        result.ifPresent(isSaved -> {
            item.tinhThanhTien(); tblGioHang.refresh(); tinhTongTien();
        });
    }

    // =========================================================================
    // HELPER
    // =========================================================================
    @FXML public void handleTimKiem() {
        String tuKhoa = txtTimKiem.getText().trim();
        tblSanPham.setItems(FXCollections.observableArrayList(
                tuKhoa.isEmpty() ? spDAO.getAll() : spDAO.search(tuKhoa)));
    }

    @FXML public void handleHuy() { goBack(); }

    @FXML public void handleCheckMangVe() {
        if (chkMangVe.isSelected()) {
            cbBan.setDisable(true); cbBan.getSelectionModel().clearSelection();
        } else {
            cbBan.setDisable(false);
        }
    }

    private void goBack() {
        if (mainLayout != null && previousView != null) {
            mainLayout.setCenter(previousView);
            if (parentController != null) parentController.loadData();
        }
    }

    private void showAlert(String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Thông báo");
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}