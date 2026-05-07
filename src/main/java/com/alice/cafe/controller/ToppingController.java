package com.alice.cafe.controller;

import com.alice.cafe.dao.ToppingDAO;
import com.alice.cafe.model.Topping;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

public class ToppingController implements Initializable {

    @FXML private TableView<Topping> tblTopping;
    @FXML private TableColumn<Topping, String> colMa;
    @FXML private TableColumn<Topping, String> colTen;
    @FXML private TableColumn<Topping, Double> colGia;
    @FXML private VBox formInputContainer;
    @FXML private TextField txtTen, txtGia;
    @FXML private TextField txtTimKiem; // Ô tìm kiếm (thêm mới)

    private final ToppingDAO toppingDAO = new ToppingDAO();

    private ObservableList<Topping> allToppings = FXCollections.observableArrayList();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // 1. Cấu hình bảng
        colMa.setCellValueFactory(new PropertyValueFactory<>("maTopping"));
        colTen.setCellValueFactory(new PropertyValueFactory<>("tenTopping"));
        colGia.setCellValueFactory(new PropertyValueFactory<>("giaTopping"));

        // 2. Load dữ liệu
        loadData();

        // 3. Sự kiện click bảng -> Đổ dữ liệu lên form
        tblTopping.getSelectionModel().selectedItemProperty().addListener((obs, old, newVal) -> {
            if (newVal != null) {
                txtTen.setText(newVal.getTenTopping());
                txtGia.setText(String.format("%.0f", newVal.getGiaTopping()));
            }
        });

    }

    private void loadData() {
        List<Topping> list = toppingDAO.getAll();
        allToppings = FXCollections.observableArrayList(list);
        tblTopping.setItems(allToppings);
    }

    // ===================== CHỨC NĂNG TÌM KIẾM (MỚI) =====================

    /**
     * Xử lý nút "Tìm kiếm" – lọc theo từ khoá đang có trong txtTimKiem.
     */
    @FXML
    public void handleTimKiem() {
        locDanhSach(txtTimKiem.getText());
    }

    /**
     * Lọc danh sách hiển thị theo từ khoá (không phân biệt hoa/thường).
     * Tìm theo Mã Topping hoặc Tên Topping.
     */
    private void locDanhSach(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            tblTopping.setItems(allToppings);
            return;
        }

        String kw = keyword.trim().toLowerCase();

        ObservableList<Topping> filtered = allToppings.stream()
                .filter(tp ->
                        tp.getMaTopping().toLowerCase().contains(kw) ||
                                tp.getTenTopping().toLowerCase().contains(kw)
                )
                .collect(Collectors.toCollection(FXCollections::observableArrayList));

        tblTopping.setItems(filtered);

        if (filtered.isEmpty()) {
            tblTopping.setPlaceholder(new Label("Không tìm thấy topping nào khớp với \"" + keyword.trim() + "\""));
        }
    }

    // ===================== CÁC CHỨC NĂNG GỐC (GIỮ NGUYÊN) =====================

    @FXML
    public void handleThem() {
        if (isInputInvalid()) return;

        try {
            String ten = txtTen.getText().trim();
            double gia = Double.parseDouble(txtGia.getText().trim());

            // Mã để null vì DAO tự sinh
            Topping tp = new Topping(null, ten, gia);

            if (toppingDAO.insert(tp)) {
                loadData();
                handleLamMoi();
                showAlert(Alert.AlertType.INFORMATION, "Thành công", "Đã thêm topping: " + ten);
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    @FXML
    public void handleSua() {
        Topping selected = tblTopping.getSelectionModel().getSelectedItem();

        // 1. Kiểm tra chọn dòng
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "Chưa chọn", "Vui lòng chọn Topping để sửa!");
            return;
        }

        // 2. Kiểm tra dữ liệu nhập
        if (isInputInvalid()) return;

        try {
            // Lấy dữ liệu từ ô nhập
            String tenMoi = txtTen.getText().trim();
            double giaMoi = Double.parseDouble(txtGia.getText().trim());

            // --- CẬP NHẬT VÀO ĐỐI TƯỢNG ĐANG CHỌN ---
            selected.setTenTopping(tenMoi);
            selected.setGiaTopping(giaMoi);

            // 3. Gửi xuống Database
            if (toppingDAO.update(selected)) {
                loadData();
                tblTopping.refresh();
                showAlert(Alert.AlertType.INFORMATION, "Thành công", "Đã cập nhật Topping!");
            } else {
                showAlert(Alert.AlertType.ERROR, "Lỗi", "Không thể cập nhật (Lỗi DB)!");
            }
        } catch (NumberFormatException e) {
            showAlert(Alert.AlertType.ERROR, "Lỗi", "Giá tiền không hợp lệ!");
        }
    }

    @FXML
    public void handleXoa() {
        Topping selected = tblTopping.getSelectionModel().getSelectedItem();

        // --- KIỂM TRA ĐÃ CHỌN DÒNG CHƯA ---
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "Chưa chọn", "Vui lòng chọn Topping cần xóa!");
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Xác nhận");
        alert.setHeaderText("Xóa Topping: " + selected.getTenTopping() + "?");
        Optional<ButtonType> result = alert.showAndWait();

        if (result.isPresent() && result.get() == ButtonType.OK) {
            if (toppingDAO.delete(selected.getMaTopping())) {
                loadData();
                handleLamMoi();
                showAlert(Alert.AlertType.INFORMATION, "Thành công", "Đã xóa topping!");
            } else {
                showAlert(Alert.AlertType.ERROR, "Lỗi", "Không thể xóa (Đang được sử dụng hoặc lỗi DB)!");
            }
        }
    }

    @FXML
    public void handleLamMoi() {
        txtTen.clear();
        txtGia.clear();
        tblTopping.getSelectionModel().clearSelection();
        // Xoá luôn ô tìm kiếm và hiện lại toàn bộ danh sách
        if (txtTimKiem != null) {
            txtTimKiem.clear();
        }
        tblTopping.setItems(allToppings);
    }

    // Hàm kiểm tra lỗi nhập liệu (Đã có Regex chặn số/ký tự đặc biệt)
    private boolean isInputInvalid() {
        String ten = txtTen.getText().trim();

        // 1. Kiểm tra để trống
        if (ten.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Thiếu tên", "Vui lòng nhập tên topping!");
            txtTen.requestFocus();
            return true;
        }

        // 2. Kiểm tra ký tự đặc biệt và số bằng Regex
        // Chỉ chấp nhận chữ cái và khoảng trắng
        if (!ten.matches("^[\\p{L} ]+$")) {
            showAlert(Alert.AlertType.WARNING, "Sai định dạng", "Tên topping chỉ được chứa chữ cái, không được chứa số hoặc ký tự đặc biệt (!@#...)!");
            txtTen.requestFocus();
            return true;
        }

        try {
            double gia = Double.parseDouble(txtGia.getText().trim());
            if (gia < 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            showAlert(Alert.AlertType.WARNING, "Sai giá", "Giá phải là số dương!");
            txtGia.requestFocus();
            return true;
        }
        return false;
    }

    public void setQuyen(String role) {
        if ("COUNTER STAFF".equalsIgnoreCase(role) || "THU NGÂN".equalsIgnoreCase(role)) {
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