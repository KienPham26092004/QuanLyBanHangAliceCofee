package com.alice.cafe.controller;

import com.alice.cafe.dao.VoucherDAO;
import com.alice.cafe.model.Voucher;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;
import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;

public class VoucherController implements Initializable {

    @FXML private TableView<Voucher> tblVoucher;
    @FXML private TableColumn<Voucher, String>  colMa, colTen, colLoai;
    @FXML private TableColumn<Voucher, Double>  colGiaTri, colGiamToiDa;
    @FXML private TableColumn<Voucher, Object>  colNgayKetThuc;
    @FXML private TableColumn<Voucher, Integer> colSoLuong;
    @FXML private TableColumn<Voucher, Integer> colDaDung;
    @FXML private TableColumn<Voucher, Boolean> colTrangThai;

    @FXML private TextField   txtMa, txtTen, txtGiaTri, txtDonToiThieu,
            txtSoLuong, txtTimKiem, txtGiamToiDa;
    @FXML private ComboBox<String> cbLoai;
    @FXML private DatePicker  dpNgayKetThuc;
    @FXML private CheckBox    chkKichHoat;

    // fx:id="rightPanel" trong VoucherManagerView.fxml — VBox chứa toàn bộ form bên phải
    @FXML private VBox rightPanel;

    private final VoucherDAO voucherDAO = new VoucherDAO();
    private ObservableList<Voucher> dsVoucher = FXCollections.observableArrayList();
    private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        cbLoai.setItems(FXCollections.observableArrayList("%", "Số tiền mặt"));
        cbLoai.getSelectionModel().selectFirst();
        setupColumns();
        loadData();
        tblVoucher.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) showDetail(newVal);
        });
        txtTimKiem.textProperty().addListener((obs, oldV, newV) -> filterData(newV));
    }

    // =========================================================================
    // SETUP BẢNG
    // =========================================================================
    private void setupColumns() {
        colMa.setCellValueFactory(new PropertyValueFactory<>("maVoucher"));
        colTen.setCellValueFactory(new PropertyValueFactory<>("tenVoucher"));
        colLoai.setCellValueFactory(new PropertyValueFactory<>("loaiVoucher"));

        colGiaTri.setCellValueFactory(new PropertyValueFactory<>("giaTriGiam"));
        colGiaTri.setCellFactory(tc -> new TableCell<>() {
            @Override protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); return; }
                Voucher v = getTableView().getItems().get(getIndex());
                if ("%".equals(v.getLoaiVoucher())) setText(String.format("%.0f%%", item));
                else setText(String.format("%,.0f đ", item));
            }
        });

        colGiamToiDa.setCellValueFactory(new PropertyValueFactory<>("giamToiDa"));
        colGiamToiDa.setCellFactory(tc -> new TableCell<>() {
            @Override protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || item == 0) setText("-");
                else setText(String.format("%,.0f đ", item));
            }
        });

        colNgayKetThuc.setCellValueFactory(new PropertyValueFactory<>("ngayKetThuc"));
        colNgayKetThuc.setCellFactory(tc -> new TableCell<>() {
            @Override protected void updateItem(Object item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setStyle(""); return; }
                Voucher v = getTableView().getItems().get(getIndex());
                setText(v.getNgayKetThuc().format(formatter));
                if (v.getNgayKetThuc().toLocalDate().isBefore(LocalDate.now().plusDays(4)))
                    setStyle("-fx-text-fill: #e74c3c; -fx-font-weight: bold;");
                else setStyle("");
            }
        });

        colSoLuong.setCellValueFactory(new PropertyValueFactory<>("soLuong"));
        colSoLuong.setCellFactory(tc -> new TableCell<>() {
            @Override protected void updateItem(Integer item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); return; }
                setText(String.valueOf(item));
                setStyle("-fx-alignment: CENTER;");
            }
        });

        colDaDung.setCellValueFactory(new PropertyValueFactory<>("daDung"));
        colDaDung.setCellFactory(tc -> new TableCell<>() {
            @Override protected void updateItem(Integer item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setStyle(""); return; }
                Voucher v = getTableView().getItems().get(getIndex());
                int soLuong = v.getSoLuong();
                int daDung  = item;
                setText(daDung + " / " + soLuong);
                if (soLuong > 0) {
                    double tiLe = (double) daDung / soLuong;
                    if (tiLe >= 1.0)
                        setStyle("-fx-alignment: CENTER; -fx-text-fill: #e74c3c; -fx-font-weight: bold;");
                    else if (tiLe >= 0.8)
                        setStyle("-fx-alignment: CENTER; -fx-text-fill: #e67e22; -fx-font-weight: bold;");
                    else
                        setStyle("-fx-alignment: CENTER; -fx-text-fill: #27ae60;");
                } else {
                    setStyle("-fx-alignment: CENTER;");
                }
            }
        });

        colTrangThai.setCellValueFactory(new PropertyValueFactory<>("trangThai"));
        colTrangThai.setCellFactory(tc -> new TableCell<>() {
            @Override protected void updateItem(Boolean item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setStyle(""); return; }
                if (item) { setText("✔ Hoạt động"); setStyle("-fx-text-fill: #27ae60; -fx-font-weight: bold;"); }
                else      { setText("✘ Tạm dừng");  setStyle("-fx-text-fill: #e74c3c;"); }
            }
        });
    }

    // =========================================================================
    // LOAD DATA
    // =========================================================================
    private void loadData() {
        dsVoucher.setAll(voucherDAO.getAllVouchers());
        tblVoucher.setItems(dsVoucher);
    }

    // =========================================================================
    // HIỂN THỊ CHI TIẾT KHI CLICK
    // =========================================================================
    private void showDetail(Voucher v) {
        txtMa.setText(v.getMaVoucher());
        txtMa.setEditable(false);
        txtTen.setText(v.getTenVoucher());
        cbLoai.setValue(v.getLoaiVoucher());
        txtGiaTri.setText(String.format("%.0f", v.getGiaTriGiam()));
        txtGiamToiDa.setText(v.getGiamToiDa() != null && v.getGiamToiDa() > 0
                ? String.format("%.0f", v.getGiamToiDa()) : "");
        txtDonToiThieu.setText(String.format("%.0f", v.getGiaTriDonToiThieu()));
        txtSoLuong.setText(String.valueOf(v.getSoLuong()));
        if (v.getNgayKetThuc() != null)
            dpNgayKetThuc.setValue(v.getNgayKetThuc().toLocalDate());
        chkKichHoat.setSelected(v.isTrangThai());
    }

    // =========================================================================
    // CRUD
    // =========================================================================
    @FXML
    private void handleThem() {
        if (!validateInput()) return;
        Voucher v = getVoucherFromInput();
        if (voucherDAO.addVoucher(v)) {
            showAlert(Alert.AlertType.INFORMATION, "Thành công",
                    "Voucher [" + v.getMaVoucher() + "] đã được lưu vào hệ thống.");
            loadData(); handleLamMoi();
        } else {
            showAlert(Alert.AlertType.ERROR, "Lỗi Database",
                    "Mã voucher này đã tồn tại! Vui lòng dùng mã khác.");
        }
    }

    @FXML
    private void handleSua() {
        Voucher selected = tblVoucher.getSelectionModel().getSelectedItem();
        if (selected == null) { showAlert(Alert.AlertType.WARNING, "Thông báo", "Vui lòng chọn voucher cần sửa!"); return; }
        if (!validateInput()) return;
        Voucher v = getVoucherFromInput();
        if (voucherDAO.updateVoucher(v)) {
            showAlert(Alert.AlertType.INFORMATION, "Thành công", "Đã cập nhật voucher!");
            loadData();
        }
    }

    @FXML
    private void handleXoa() {
        Voucher selected = tblVoucher.getSelectionModel().getSelectedItem();
        if (selected == null) { showAlert(Alert.AlertType.WARNING, "Thông báo", "Vui lòng chọn voucher cần xóa!"); return; }

        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
        confirmAlert.setTitle("Xác nhận xóa");
        confirmAlert.setHeaderText("Bạn có chắc muốn xóa voucher này?");
        confirmAlert.setContentText("Mã: " + selected.getMaVoucher()
                + "\nTên: " + selected.getTenVoucher()
                + "\nĐã dùng: " + selected.getDaDung() + " lượt");
        ButtonType btnCo    = new ButtonType("Có",    ButtonBar.ButtonData.YES);
        ButtonType btnKhong = new ButtonType("Không", ButtonBar.ButtonData.NO);
        confirmAlert.getButtonTypes().setAll(btnCo, btnKhong);
        confirmAlert.showAndWait().ifPresent(response -> {
            if (response == btnCo) {
                if (voucherDAO.deleteVoucher(selected.getMaVoucher())) {
                    showAlert(Alert.AlertType.INFORMATION, "Thành công", "Đã xóa voucher!");
                    loadData(); handleLamMoi();
                } else {
                    showAlert(Alert.AlertType.ERROR, "Lỗi", "Không thể xóa voucher này vì đã có hóa đơn liên kết.");
                }
            }
        });
    }

    @FXML
    private void handleLamMoi() {
        txtMa.clear(); txtTen.clear(); txtGiaTri.clear(); txtGiamToiDa.clear(); txtTimKiem.clear();
        txtDonToiThieu.setText("0"); txtSoLuong.setText("100");
        cbLoai.getSelectionModel().selectFirst();
        dpNgayKetThuc.setValue(null);
        chkKichHoat.setSelected(true);
        txtMa.setEditable(true);
        tblVoucher.getSelectionModel().clearSelection();
        loadData();
    }

    // =========================================================================
    // HELPER
    // =========================================================================
    private Voucher getVoucherFromInput() {
        Voucher v = new Voucher();
        v.setMaVoucher(txtMa.getText().trim().toUpperCase());
        v.setTenVoucher(txtTen.getText().trim());
        v.setLoaiVoucher(cbLoai.getValue());
        v.setGiaTriGiam(Double.parseDouble(txtGiaTri.getText().trim()));
        v.setGiaTriDonToiThieu(Double.parseDouble(txtDonToiThieu.getText().trim()));
        String gtd = txtGiamToiDa.getText().trim();
        v.setGiamToiDa(gtd.isEmpty() ? 0.0 : Double.parseDouble(gtd));
        v.setSoLuong(Integer.parseInt(txtSoLuong.getText().trim()));
        v.setNgayKetThuc(dpNgayKetThuc.getValue().atTime(23, 59, 59));
        v.setTrangThai(chkKichHoat.isSelected());
        return v;
    }

    private boolean validateInput() {
        StringBuilder err = new StringBuilder();
        if (txtMa.getText() == null || txtMa.getText().trim().isEmpty())
            err.append("- Mã voucher không được để trống.\n");
        else if (txtMa.getText().trim().length() > 20)
            err.append("- Mã voucher không được quá 20 ký tự.\n");
        if (txtTen.getText() == null || txtTen.getText().trim().isEmpty())
            err.append("- Tên chương trình không được để trống.\n");
        if (cbLoai.getValue() == null)
            err.append("- Vui lòng chọn loại giảm.\n");
        try {
            double giaTri = Double.parseDouble(txtGiaTri.getText().trim());
            if (giaTri <= 0) err.append("- Giá trị giảm phải lớn hơn 0.\n");
            else if ("%".equals(cbLoai.getValue()) && giaTri > 100)
                err.append("- Giảm % không được vượt quá 100.\n");
        } catch (NumberFormatException e) { err.append("- Giá trị giảm phải là số.\n"); }
        try {
            if (Double.parseDouble(txtDonToiThieu.getText().trim()) < 0)
                err.append("- Đơn tối thiểu không được âm.\n");
            if (Integer.parseInt(txtSoLuong.getText().trim()) <= 0)
                err.append("- Số lượng phát phải lớn hơn 0.\n");
        } catch (NumberFormatException e) { err.append("- Đơn tối thiểu và Số lượng phải là số hợp lệ.\n"); }
        if (dpNgayKetThuc.getValue() == null)
            err.append("- Vui lòng chọn ngày hết hạn.\n");
        else if (dpNgayKetThuc.getValue().isBefore(LocalDate.now()))
            err.append("- Ngày hết hạn không được nhỏ hơn hôm nay.\n");
        if (err.length() > 0) {
            showAlert(Alert.AlertType.ERROR, "Dữ liệu không hợp lệ", "Vui lòng kiểm tra lại:\n" + err);
            return false;
        }
        return true;
    }

    private void filterData(String keyword) {
        String lower = keyword.toLowerCase();
        tblVoucher.setItems(dsVoucher.filtered(v ->
                v.getMaVoucher().toLowerCase().contains(lower) ||
                        v.getTenVoucher().toLowerCase().contains(lower)));
    }

    // =========================================================================
    // PHÂN QUYỀN
    // =========================================================================
    /**
     * Gọi từ MainController sau khi load form.
     *
     * COUNTER STAFF → ẩn rightPanel (setManaged=false):
     *   HBox co lại ngay, bảng tự mở rộng full width, KHÔNG để lại khoảng trắng.
     *
     * ADMIN / MANAGER → không làm gì, giao diện đầy đủ.
     */
    public void setQuyen(String role) {
        boolean isReadOnly = !"ADMIN".equalsIgnoreCase(role)
                && !"MANAGER".equalsIgnoreCase(role)
                && !"QUẢN LÝ".equalsIgnoreCase(role);

        if (!isReadOnly) return;

        // Ẩn toàn bộ panel phải — setManaged(false) là chìa khóa:
        // HBox sẽ thu hẹp ngay lập tức, không để lại khoảng trắng.
        if (rightPanel != null) {
            rightPanel.setVisible(false);
            rightPanel.setManaged(false);
        }

        // Ẩn ô tìm kiếm ở header (Counter Staff chỉ xem, không cần tìm kiếm)
        if (txtTimKiem != null) {
            txtTimKiem.setVisible(false);
            txtTimKiem.setManaged(false);
        }
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setContentText(content);
        alert.showAndWait();
    }
}