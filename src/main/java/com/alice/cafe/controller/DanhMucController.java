package com.alice.cafe.controller;

import com.alice.cafe.dao.DanhMucDAO;
import com.alice.cafe.model.DanhMuc;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.net.URL;
import java.util.Optional;
import java.util.ResourceBundle;

public class DanhMucController implements Initializable {
    @FXML private TableView<DanhMuc> tblDanhMuc;
    @FXML private TableColumn<DanhMuc, String> colMa;
    @FXML private TableColumn<DanhMuc, String> colTen;
    @FXML private TextField txtTenDanhMuc;

    private DanhMucDAO dmDAO = new DanhMucDAO();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        colMa.setCellValueFactory(new PropertyValueFactory<>("maDanhMuc"));
        colTen.setCellValueFactory(new PropertyValueFactory<>("tenDanhMuc"));
        loadData();

        tblDanhMuc.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) txtTenDanhMuc.setText(newVal.getTenDanhMuc());
        });
    }

    private void loadData() {
        tblDanhMuc.setItems(FXCollections.observableArrayList(dmDAO.getAllDanhMuc()));
    }

    @FXML
    public void handleThem() {
        String ten = txtTenDanhMuc.getText().trim();
        if (ten.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Cảnh báo", "Vui lòng nhập tên danh mục!");
            return;
        }

        if (dmDAO.insert(ten)) {
            loadData();
            txtTenDanhMuc.clear();
            showAlert(Alert.AlertType.INFORMATION, "Thành công", "Đã thêm danh mục mới thành công!");
        } else {
            showAlert(Alert.AlertType.ERROR, "Thất bại", "Không thể thêm danh mục. Vui lòng thử lại!");
        }
    }

    @FXML
    public void handleSua() {
        DanhMuc selected = tblDanhMuc.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "Thông báo", "Vui lòng chọn danh mục muốn sửa từ bảng!");
            return;
        }

        String tenMoi = txtTenDanhMuc.getText().trim();
        if (tenMoi.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Cảnh báo", "Tên danh mục không được để trống!");
            return;
        }

        if (dmDAO.update(selected.getMaDanhMuc(), tenMoi)) {
            loadData();
            showAlert(Alert.AlertType.INFORMATION, "Thành công", "Cập nhật danh mục thành công!");
        } else {
            showAlert(Alert.AlertType.ERROR, "Thất bại", "Cập nhật thất bại!");
        }
    }

    @FXML
    public void handleXoa() {
        DanhMuc selected = tblDanhMuc.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "Thông báo", "Vui lòng chọn danh mục cần xóa!");
            return;
        }

        // Thêm xác nhận trước khi xóa cho chắc ăn
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Xác nhận xóa");
        confirm.setHeaderText("Bạn có chắc chắn muốn xóa danh mục này?");
        confirm.setContentText("Mã: " + selected.getMaDanhMuc() + " - Tên: " + selected.getTenDanhMuc());

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            if (dmDAO.delete(selected.getMaDanhMuc())) {
                loadData();
                txtTenDanhMuc.clear();
                showAlert(Alert.AlertType.INFORMATION, "Thành công", "Đã xóa danh mục!");
            } else {
                showAlert(Alert.AlertType.ERROR, "Lỗi", "Không thể xóa! Có thể danh mục này đang chứa sản phẩm.");
            }
        }
    }

    // Hàm hiển thị thông báo dùng chung, có thêm tham số AlertType để đổi icon (Lỗi, Thành công, Cảnh báo)
    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}