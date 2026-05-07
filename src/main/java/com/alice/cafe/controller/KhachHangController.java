package com.alice.cafe.controller;

import com.alice.cafe.dao.KhachHangDAO;
import com.alice.cafe.model.KhachHang;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.util.Optional;
import java.util.ResourceBundle;

public class KhachHangController implements Initializable {

    // Hằng số hệ thống điểm (phải giống NhapDonHangController)
    private static final int    TIEN_PER_DIEM = 10000; // 10,000đ = 1 điểm
    private static final int    DIEM_DE_DOI   = 30;    // 30 điểm → giảm 10%
    private static final double TY_LE_GIAM    = 0.10;

    @FXML private TableView<KhachHang>           tblKhachHang;
    @FXML private TableColumn<KhachHang, String>  colSdt;
    @FXML private TableColumn<KhachHang, String>  colTen;
    @FXML private TableColumn<KhachHang, Integer> colDiem;
    @FXML private TableColumn<KhachHang, String>  colTrangThaiDiem;

    @FXML private TextField txtSdt, txtTen, txtTimKiem;
    @FXML private VBox      formInputContainer;
    @FXML private Label     lblTongKhach;
    @FXML private Label     lblKhachDuDiem;

    private final KhachHangDAO khDAO = new KhachHangDAO();
    private final String REGEX_NAME   = "^[\\p{L} ]+$";
    private final String REGEX_SEARCH = "^[\\p{L}0-9 ]+$";

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        setupColumns();
        loadData();

        tblKhachHang.setOnMouseClicked(event -> {
            KhachHang selected = tblKhachHang.getSelectionModel().getSelectedItem();
            if (selected != null) {
                txtSdt.setText(selected.getSdt());
                txtTen.setText(selected.getTenKhachHang());
                txtSdt.setDisable(true);
            }
        });
    }

    private void setupColumns() {
        colSdt.setCellValueFactory(new PropertyValueFactory<>("sdt"));
        colTen.setCellValueFactory(new PropertyValueFactory<>("tenKhachHang"));

        // Cột điểm - hiển thị tiến độ, tô màu cam khi đủ điều kiện
        colDiem.setCellValueFactory(new PropertyValueFactory<>("diemTichLuy"));
        colDiem.setCellFactory(tc -> new TableCell<KhachHang, Integer>() {
            @Override
            protected void updateItem(Integer item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setStyle(""); return; }
                if (item >= DIEM_DE_DOI) {
                    setText(item + " điểm ✔");
                    setStyle("-fx-text-fill: #e67e22; -fx-font-weight: bold;");
                } else {
                    setText(item + " / " + DIEM_DE_DOI);
                    setStyle("-fx-text-fill: #2c3e50;");
                }
            }
        });

        // Cột trạng thái điểm
        if (colTrangThaiDiem != null) {
            colTrangThaiDiem.setCellValueFactory(cell -> {
                int diem = cell.getValue().getDiemTichLuy();
                if (diem >= DIEM_DE_DOI)
                    return new SimpleStringProperty("🎁 Đủ điều kiện giảm 10%");
                else
                    return new SimpleStringProperty("⭐ Cần thêm " + (DIEM_DE_DOI - diem) + " điểm");
            });
            colTrangThaiDiem.setCellFactory(tc -> new TableCell<KhachHang, String>() {
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) { setText(null); setStyle(""); return; }
                    setText(item);
                    setStyle(item.startsWith("🎁")
                            ? "-fx-text-fill: #e67e22; -fx-font-weight: bold;"
                            : "-fx-text-fill: #7f8c8d;");
                }
            });
        }
    }

    private void loadData() {
        var list = khDAO.getAll();
        tblKhachHang.setItems(FXCollections.observableArrayList(list));
        if (lblTongKhach != null)
            lblTongKhach.setText("Tổng: " + list.size() + " khách");
        if (lblKhachDuDiem != null) {
            long duDiem = list.stream().filter(k -> k.getDiemTichLuy() >= DIEM_DE_DOI).count();
            lblKhachDuDiem.setText("Đủ điều kiện giảm giá: " + duDiem + " khách");
        }
    }

    private boolean isInputInvalid() {
        String sdt = txtSdt.getText().trim();
        String ten = txtTen.getText().trim();
        if (sdt.isEmpty() || ten.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Thiếu thông tin",
                    "Vui lòng nhập SĐT và Tên khách hàng!");
            if (sdt.isEmpty()) txtSdt.requestFocus(); else txtTen.requestFocus();
            return true;
        }
        if (!sdt.matches("\\d+")) {
            showAlert(Alert.AlertType.WARNING, "Sai định dạng SĐT",
                    "Số điện thoại chỉ được chứa số!");
            txtSdt.requestFocus(); return true;
        }
        if (sdt.length() < 10 || sdt.length() > 11) {
            showAlert(Alert.AlertType.WARNING, "Sai định dạng SĐT",
                    "Số điện thoại phải từ 10 đến 11 số!");
            txtSdt.requestFocus(); return true;
        }
        if (!ten.matches(REGEX_NAME)) {
            showAlert(Alert.AlertType.WARNING, "Sai định dạng Tên",
                    "Tên không hợp lệ!\n- Không chứa số.\n- Không chứa ký tự đặc biệt.");
            txtTen.requestFocus(); return true;
        }
        return false;
    }

    @FXML public void handleThem() {
        if (isInputInvalid()) return;
        String sdt = txtSdt.getText().trim();
        if (khDAO.getBySDT(sdt) != null) {
            showAlert(Alert.AlertType.ERROR, "Trùng lặp", "Số điện thoại này đã tồn tại!");
            return;
        }
        KhachHang kh = new KhachHang(sdt, txtTen.getText().trim(), 0);
        if (khDAO.add(kh)) {
            showAlert(Alert.AlertType.INFORMATION, "Thành công", "Thêm khách hàng thành công!");
            loadData(); handleLamMoi();
        } else {
            showAlert(Alert.AlertType.ERROR, "Lỗi", "Không thể thêm khách hàng!");
        }
    }

    @FXML public void handleSua() {
        KhachHang selected = tblKhachHang.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "Chưa chọn", "Vui lòng chọn khách hàng cần sửa!");
            return;
        }
        if (isInputInvalid()) return;
        selected.setTenKhachHang(txtTen.getText().trim());
        if (khDAO.update(selected)) {
            showAlert(Alert.AlertType.INFORMATION, "Thành công", "Cập nhật thành công!");
            loadData(); handleLamMoi();
        } else {
            showAlert(Alert.AlertType.ERROR, "Lỗi", "Cập nhật thất bại!");
        }
    }

    @FXML public void handleXoa() {
        KhachHang selected = tblKhachHang.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "Chưa chọn", "Vui lòng chọn khách hàng cần xóa!");
            return;
        }
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Xác nhận xóa");
        alert.setHeaderText("Xóa khách hàng: " + selected.getTenKhachHang() + "?");
        alert.setContentText("SĐT: " + selected.getSdt()
                + "\nĐiểm tích lũy: " + selected.getDiemTichLuy()
                + "\nHành động này không thể hoàn tác!");
        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            if (khDAO.delete(selected.getSdt())) {
                showAlert(Alert.AlertType.INFORMATION, "Thành công", "Đã xóa khách hàng!");
                loadData(); handleLamMoi();
            } else {
                showAlert(Alert.AlertType.ERROR, "Lỗi",
                        "Không thể xóa (Khách hàng đã có giao dịch)!");
            }
        }
    }

    @FXML public void handleTimKiem() {
        String key = txtTimKiem.getText().trim();
        if (key.isEmpty()) { loadData(); return; }
        if (!key.matches(REGEX_SEARCH)) {
            showAlert(Alert.AlertType.WARNING, "Lỗi tìm kiếm",
                    "Từ khóa không hợp lệ! Không được nhập ký tự đặc biệt.");
            txtTimKiem.requestFocus(); return;
        }
        var result = khDAO.search(key);
        tblKhachHang.setItems(FXCollections.observableArrayList(result));
        if (result.isEmpty())
            tblKhachHang.setPlaceholder(
                    new Label("Không tìm thấy khách hàng với từ khóa: \"" + key + "\""));
    }

    @FXML public void handleLamMoi() {
        txtSdt.clear(); txtTen.clear(); txtTimKiem.clear();
        txtSdt.setDisable(false);
        tblKhachHang.getSelectionModel().clearSelection();
        loadData();
    }

    public void setQuyen(String role) {
        if ("BARTENDER".equalsIgnoreCase(role)) {
            if (formInputContainer != null) {
                formInputContainer.setVisible(false);
                formInputContainer.setManaged(false);
            }
        }
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}