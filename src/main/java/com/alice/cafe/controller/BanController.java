package com.alice.cafe.controller;

import com.alice.cafe.dao.BanDAO;
import com.alice.cafe.model.Ban;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.net.URL;
import java.util.Optional;
import java.util.ResourceBundle;

public class BanController implements Initializable {

    @FXML private TableView<Ban> tblBan;
    @FXML private TableColumn<Ban, String> colMaBan;
    @FXML private TableColumn<Ban, String> colTenBan;
    @FXML private TableColumn<Ban, String> colTrangThai;

    @FXML private TextField txtTenBan;
    @FXML private ComboBox<String> cbTrangThai;

    private BanDAO banDAO = new BanDAO();
    private ObservableList<Ban> listBan;
    @FXML private TextField txtTimKiem;


    // Regex: Chấp nhận Chữ (tiếng Việt), Số, Khoảng trắng.
    // Không chấp nhận ký tự đặc biệt (!@#) hoặc dấu chấm (.) của số thập phân
    private final String REGEX_VALID_NAME = "^[\\p{L}0-9 ]+$";

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // 1. Kết nối các cột với thuộc tính trong Model Ban
        colMaBan.setCellValueFactory(new PropertyValueFactory<>("maBan"));
        colTenBan.setCellValueFactory(new PropertyValueFactory<>("tenBan"));
        colTrangThai.setCellValueFactory(new PropertyValueFactory<>("trangThai"));

        // 2. Load dữ liệu ComboBox
        cbTrangThai.setItems(FXCollections.observableArrayList("Trống", "Có khách", "Đã đặt"));
        cbTrangThai.setValue("Trống"); // Mặc định

        // 3. Load dữ liệu lên bảng
        loadData();

        // 4. Sự kiện click vào dòng trong bảng
        tblBan.setOnMouseClicked(event -> {
            Ban selected = tblBan.getSelectionModel().getSelectedItem();
            if (selected != null) {
                txtTenBan.setText(selected.getTenBan());
                cbTrangThai.setValue(selected.getTrangThai());
            }
        });
    }

    private void loadData() {
        listBan = FXCollections.observableArrayList(banDAO.getAllBan());
        tblBan.setItems(listBan);
    }

    // --- HÀM KIỂM TRA LỖI NHẬP LIỆU ---
    private boolean isInputInvalid() {
        String ten = txtTenBan.getText().trim();

        // 1. Kiểm tra để trống
        if (ten.isEmpty()) {
            showAlert("Lỗi nhập liệu", "Vui lòng nhập tên bàn!");
            txtTenBan.requestFocus();
            return true;
        }

        // 2. Kiểm tra Regex (Chặn ký tự đặc biệt và số thập phân)
        if (!ten.matches(REGEX_VALID_NAME)) {
            showAlert("Sai định dạng",
                    "Tên bàn không được chứa ký tự đặc biệt (!@#$...) hoặc số thập phân (VD: 1.5).\n" +
                            "Chỉ chấp nhận chữ cái, số nguyên và khoảng trắng!");
            txtTenBan.requestFocus();
            return true;
        }

        return false;
    }

    @FXML
    public void handleThem() {
        // Gọi hàm kiểm tra lỗi trước khi xử lý
        if (isInputInvalid()) return;

        String ten = txtTenBan.getText().trim();
        String trangThai = cbTrangThai.getValue();

        // Gọi DAO để thêm
        if (banDAO.insertBan(ten, trangThai)) {
            loadData(); // Load lại bảng
            handleLamMoi(); // Xóa trắng form
            showAlert("Thành công", "Thêm bàn mới thành công!");
        } else {
            showAlert("Lỗi", "Thêm thất bại (Có thể lỗi CSDL)!");
        }
    }

    @FXML
    public void handleSua() {
        Ban selected = tblBan.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("Thông báo", "Vui lòng chọn bàn cần sửa!");
            return;
        }

        // Gọi hàm kiểm tra lỗi trước khi xử lý
        if (isInputInvalid()) return;

        String ma = selected.getMaBan();
        String ten = txtTenBan.getText().trim();
        String trangThai = cbTrangThai.getValue();

        if (banDAO.updateBan(ma, ten, trangThai)) {
            loadData();
            handleLamMoi(); // Reset form sau khi sửa xong
            showAlert("Thành công", "Đã cập nhật bàn " + ma);
        } else {
            showAlert("Lỗi", "Cập nhật thất bại!");
        }
    }

    @FXML
    public void handleXoa() {
        Ban selected = tblBan.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("Thông báo", "Chọn bàn muốn xóa!");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Xác nhận xóa");
        confirm.setHeaderText("Bạn có chắc muốn xóa bàn " + selected.getMaBan() + " không?");

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            if (banDAO.deleteBan(selected.getMaBan())) {
                loadData();
                handleLamMoi();
                showAlert("Thành công", "Đã xóa bàn!");
            } else {
                showAlert("Lỗi", "Không thể xóa bàn này (có thể đang có khách hoặc hóa đơn)!");
            }
        }
    }

    @FXML
    public void handleLamMoi() {
        txtTenBan.clear();
        cbTrangThai.setValue("Trống");
        tblBan.getSelectionModel().clearSelection();
        if (txtTimKiem != null) txtTimKiem.clear();
        tblBan.setItems(listBan);
    }

    @FXML
    public void handleTimKiem() {
        String kw = txtTimKiem.getText().trim().toLowerCase();
        if (kw.isEmpty()) {
            tblBan.setItems(listBan);
            return;
        }
        ObservableList<Ban> filtered = listBan.stream()
                .filter(b ->
                        b.getMaBan().toLowerCase().contains(kw) ||
                                b.getTenBan().toLowerCase().contains(kw)
                )
                .collect(java.util.stream.Collectors.toCollection(FXCollections::observableArrayList));
        tblBan.setItems(filtered);
        if (filtered.isEmpty()) {
            tblBan.setPlaceholder(new Label("Không tìm thấy bàn nào khớp với \"" + txtTimKiem.getText().trim() + "\""));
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