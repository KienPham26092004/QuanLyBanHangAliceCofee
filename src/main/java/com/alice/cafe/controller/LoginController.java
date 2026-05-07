package com.alice.cafe.controller;

import com.alice.cafe.dao.NhanVienDAO;
import com.alice.cafe.model.NhanVien;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.CheckBox;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class LoginController {

    @FXML
    private TextField txtUsername;

    @FXML
    private PasswordField txtPassword; // Ô có dấu ***

    @FXML
    private TextField txtShowPassword; // Ô hiện chữ thường

    @FXML
    private CheckBox cbHienMatKhau;

    private final NhanVienDAO nhanVienDAO = new NhanVienDAO();

    @FXML
    public void initialize() {
        // 1. Mặc định ẩn ô hiện chữ, hiện ô password
        txtShowPassword.setVisible(false);
        txtPassword.setVisible(true);

        // 2. Ràng buộc dữ liệu 2 chiều (Gõ 1 được 2)
        txtShowPassword.textProperty().bindBidirectional(txtPassword.textProperty());
    }

    @FXML
    public void toggleMatKhau() {
        if (cbHienMatKhau.isSelected()) {
            // Nếu tích: Hiện ô Text, Ẩn ô Pass
            txtShowPassword.setVisible(true);
            txtPassword.setVisible(false);
        } else {
            // Nếu bỏ tích: Ẩn ô Text, Hiện ô Pass
            txtShowPassword.setVisible(false);
            txtPassword.setVisible(true);
        }
    }

    @FXML
    public void handleLogin(ActionEvent event) {
        String user = txtUsername.getText().trim(); // Xóa khoảng trắng thừa ở đầu/cuối
        String pass = txtPassword.getText();

        // 1. VALIDATION: Kiểm tra các trường hợp nhập liệu
        if (user.isEmpty() && pass.isEmpty()) {
            showAlert("Cảnh báo", "Vui lòng nhập đầy đủ thông tin!");
            txtUsername.requestFocus();
            return;
        }

        if (user.isEmpty()) {
            showAlert("Cảnh báo", "Vui lòng nhập tài khoản!");
            txtUsername.requestFocus();
            return;
        }

        if (pass.isEmpty()) {
            showAlert("Cảnh báo", "Vui lòng nhập mật khẩu!");
            if (cbHienMatKhau.isSelected()) {
                txtShowPassword.requestFocus();
            } else {
                txtPassword.requestFocus();
            }
            return;
        }

        // 2. CHECK LOGIN: Kiểm tra DB
        NhanVien nv = nhanVienDAO.checkLogin(user, pass);

        if (nv != null) {
            // --- TRƯỜNG HỢP THÀNH CÔNG ---
            showAlert("Thông báo", "Đăng nhập thành công!"); // Thông báo thành công

            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/alice/cafe/view/MainView.fxml"));
                Parent root = loader.load();

                // Lấy controller của Main
                MainController mainController = loader.getController();

                // Truyền Tên và Chức vụ sang
                mainController.setTaiKhoan(nv.getHoTen(), nv.getChucVu(), nv.getMaNhanVien());

                Stage stage = new Stage();
                stage.setScene(new Scene(root));
                stage.setTitle("ALICE CAFE - QUẢN LÝ");
                stage.show();

                // Đóng cửa sổ đăng nhập
                ((Node)(event.getSource())).getScene().getWindow().hide();

            } catch (Exception e) {
                e.printStackTrace();
                showAlert("Lỗi hệ thống", "Không thể tải giao diện chính: " + e.getMessage());
            }
        } else {
            // --- TRƯỜNG HỢP THẤT BẠI ---
            showAlert("Lỗi đăng nhập", "Tài khoản hoặc mật khẩu không chính xác!");
        }
    }

    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}