package com.alice.cafe.controller;

import com.alice.cafe.dao.DanhMucDAO;
import com.alice.cafe.dao.SanPhamDAO;
import com.alice.cafe.model.DanhMuc;
import com.alice.cafe.model.SanPham;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.util.StringConverter;

import java.io.File;
import java.net.URL;
import java.util.Optional;
import java.util.ResourceBundle;

public class SanPhamController implements Initializable {

    // --- KHAI BÁO BIẾN FXML ---
    @FXML private TableView<SanPham> tblSanPham;
    @FXML private TableColumn<SanPham, String> colMa;
    @FXML private TableColumn<SanPham, String> colTen;
    @FXML private TableColumn<SanPham, Double> colGia;
    @FXML private TableColumn<SanPham, String> colDanhMuc;
    @FXML private TableColumn<SanPham, String> colHinhAnh;

    @FXML private TextField txtTen, txtGia, txtTimKiem;
    @FXML private ComboBox<DanhMuc> cbDanhMuc;

    @FXML private ImageView ivAnhPreview;
    @FXML private Label lblDuongDanAnh;
    @FXML private Button btnThem;
    @FXML private Button btnSua;
    @FXML private Button btnXoa;
    @FXML private Button btnLamMoi;
    @FXML private VBox formInputContainer;

    // --- DAO ---
    private final SanPhamDAO spDAO = new SanPhamDAO();
    private final DanhMucDAO dmDAO = new DanhMucDAO();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        setupTable();
        loadComboBoxDanhMuc();
        loadData();
        setupTableSelection();
    }

    private void setupTable() {
        colMa.setCellValueFactory(new PropertyValueFactory<>("maSanPham"));
        colTen.setCellValueFactory(new PropertyValueFactory<>("tenSanPham"));

        // --- SỬA LỖI TẠI ĐÂY ---
        // Đổi "giaGoc" thành "donGia" để khớp với file Model SanPham.java
        colGia.setCellValueFactory(new PropertyValueFactory<>("donGia"));
        // -----------------------

        colDanhMuc.setCellValueFactory(new PropertyValueFactory<>("tenDanhMuc"));

        // Cột hiển thị ảnh thumbnail (Giữ nguyên)
        colHinhAnh.setCellValueFactory(new PropertyValueFactory<>("hinhAnh"));
        colHinhAnh.setCellFactory(column -> new TableCell<SanPham, String>() {
            private final ImageView imageView = new ImageView();
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || item.isEmpty()) {
                    setGraphic(null);
                } else {
                    try {
                        File file = new File(item);
                        if (file.exists()) {
                            Image image = new Image(file.toURI().toString());
                            imageView.setImage(image);
                            imageView.setFitHeight(40);
                            imageView.setFitWidth(40);
                            imageView.setPreserveRatio(true);
                            setGraphic(imageView);
                        } else {
                            setGraphic(null);
                        }
                    } catch (Exception e) {
                        setGraphic(null);
                    }
                }
            }
        });
    }

    // 2. SỰ KIỆN CLICK VÀO BẢNG
    private void setupTableSelection() {
        tblSanPham.getSelectionModel().selectedItemProperty().addListener((obs, old, newVal) -> {
            if (newVal != null) {
                txtTen.setText(newVal.getTenSanPham());
                // Chuyển đổi Double sang String mà không bị lỗi .0 thừa (tùy chọn)
                txtGia.setText(String.format("%.0f", newVal.getDonGia()));

                String path = newVal.getHinhAnh();
                lblDuongDanAnh.setText(path);

                // Load ảnh preview
                if (path != null && !path.isEmpty()) {
                    File file = new File(path);
                    if (file.exists()) {
                        ivAnhPreview.setImage(new Image(file.toURI().toString()));
                    } else {
                        ivAnhPreview.setImage(null);
                    }
                } else {
                    ivAnhPreview.setImage(null);
                }

                // Chọn đúng danh mục trong ComboBox
                for (DanhMuc dm : cbDanhMuc.getItems()) {
                    if (dm.getMaDanhMuc().equals(newVal.getMaDanhMuc())) {
                        cbDanhMuc.setValue(dm);
                        break;
                    }
                }
            }
        });
    }

    // --- CÁC HÀM XỬ LÝ CHÍNH (VALIDATION CHẶT CHẼ) ---

    @FXML
    public void handleThem() {
        // 1. Validate dữ liệu đầu vào
        if (isInputInvalid()) return;

        try {
            String ten = txtTen.getText().trim();
            double gia = Double.parseDouble(txtGia.getText().trim());
            DanhMuc dm = cbDanhMuc.getValue();
            String pathAnh = lblDuongDanAnh.getText();

            SanPham sp = new SanPham(null, ten, gia, pathAnh, dm.getMaDanhMuc());

            if (spDAO.insert(sp)) {
                loadData();
                handleLamMoi();
                showAlert(Alert.AlertType.INFORMATION, "Thành công", "Đã thêm món mới: " + ten);
            } else {
                showAlert(Alert.AlertType.ERROR, "Lỗi Database", "Không thể thêm món vào CSDL!");
            }
        } catch (NumberFormatException e) {
            showAlert(Alert.AlertType.ERROR, "Lỗi nhập liệu", "Giá tiền phải là số hợp lệ!");
        }
    }

    @FXML
    public void handleSua() {
        SanPham selected = tblSanPham.getSelectionModel().getSelectedItem();

        // 1. Kiểm tra chọn dòng
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "Chưa chọn món", "Vui lòng chọn một món trong bảng để sửa!");
            return;
        }

        // 2. Validate dữ liệu đầu vào
        if (isInputInvalid()) return;

        try {
            // Lấy dữ liệu từ giao diện
            String tenMoi = txtTen.getText().trim();
            double giaMoi = Double.parseDouble(txtGia.getText().trim());
            String anhMoi = lblDuongDanAnh.getText();
            DanhMuc dmMoi = cbDanhMuc.getValue();

            // --- CẬP NHẬT VÀO ĐỐI TƯỢNG ĐANG CHỌN (Quan trọng để hiển thị ngay) ---
            selected.setTenSanPham(tenMoi);
            selected.setDonGia(giaMoi);
            selected.setHinhAnh(anhMoi);

            selected.setMaDanhMuc(dmMoi.getMaDanhMuc());
            // [FIX] Cập nhật luôn tên danh mục để bảng hiển thị đúng ngay lập tức
            selected.setTenDanhMuc(dmMoi.getTenDanhMuc());

            // 3. Gửi xuống Database
            if (spDAO.update(selected)) {

                // Load lại dữ liệu từ DB để đảm bảo đồng bộ 100%
                loadData();

                // [FIX] Lệnh này BẮT BUỘC bảng vẽ lại giao diện với dữ liệu mới
                tblSanPham.refresh();

                showAlert(Alert.AlertType.INFORMATION, "Thành công", "Cập nhật dữ liệu thành công!");
            } else {
                showAlert(Alert.AlertType.ERROR, "Lỗi", "Không thể cập nhật vào CSDL!");
            }
        } catch (NumberFormatException e) {
            showAlert(Alert.AlertType.ERROR, "Lỗi nhập liệu", "Giá tiền phải là số!");
        }
    }

    @FXML
    public void handleXoa() {
        SanPham selected = tblSanPham.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "Chưa chọn món", "Vui lòng chọn món cần xóa!");
            return;
        }

        // 3. HỘP THOẠI XÁC NHẬN (CONFIRMATION)
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Xác nhận xóa");
        alert.setHeaderText("Bạn có chắc chắn muốn xóa món: " + selected.getTenSanPham() + "?");
        alert.setContentText("Hành động này không thể hoàn tác.");

        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            if (spDAO.delete(selected.getMaSanPham())) {
                loadData();
                handleLamMoi();
                showAlert(Alert.AlertType.INFORMATION, "Đã xóa", "Xóa thành công!");
            } else {
                showAlert(Alert.AlertType.ERROR, "Lỗi", "Không thể xóa (Có thể món đang nằm trong hóa đơn)!");
            }
        }
    }

    // --- HÀM PHỤ TRỢ (HELPER METHODS) ---

    // Hàm kiểm tra tính hợp lệ của dữ liệu nhập
    private boolean isInputInvalid() {
        String ten = txtTen.getText().trim();
        String giaText = txtGia.getText().trim();
        DanhMuc dm = cbDanhMuc.getValue();

        if (ten.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Thiếu thông tin", "Vui lòng nhập tên món!");
            txtTen.requestFocus();
            return true;
        }
        if (giaText.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Thiếu thông tin", "Vui lòng nhập giá gốc!");
            txtGia.requestFocus();
            return true;
        }
        if (dm == null) {
            showAlert(Alert.AlertType.WARNING, "Thiếu thông tin", "Vui lòng chọn danh mục!");
            cbDanhMuc.requestFocus();
            return true;
        }
        try {
            double gia = Double.parseDouble(giaText);
            if (gia < 0) {
                showAlert(Alert.AlertType.WARNING, "Sai dữ liệu", "Giá tiền không được âm!");
                txtGia.requestFocus();
                return true;
            }
        } catch (NumberFormatException e) {
            showAlert(Alert.AlertType.ERROR, "Sai định dạng", "Giá tiền phải là số (Ví dụ: 25000)!");
            txtGia.requestFocus();
            return true;
        }
        return false;
    }

    @FXML
    public void handleChonAnh() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Chọn hình ảnh món");
        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.jpeg")
        );
        File selectedFile = fileChooser.showOpenDialog(txtTen.getScene().getWindow());
        if (selectedFile != null) {
            ivAnhPreview.setImage(new Image(selectedFile.toURI().toString()));
            lblDuongDanAnh.setText(selectedFile.getAbsolutePath());
        }
    }

    @FXML
    public void handleTimKiem() {
        String tuKhoa = txtTimKiem.getText().trim();
        if (tuKhoa.isEmpty()) {
            loadData();
        } else {
            tblSanPham.setItems(FXCollections.observableArrayList(spDAO.search(tuKhoa)));
        }
    }

    @FXML
    public void handleLamMoi() {
        txtTen.clear();
        txtGia.clear();
        txtTimKiem.clear();
        cbDanhMuc.getSelectionModel().clearSelection();
        ivAnhPreview.setImage(null);
        lblDuongDanAnh.setText("");
        tblSanPham.getSelectionModel().clearSelection();
        loadData();
    }

    private void loadComboBoxDanhMuc() {
        cbDanhMuc.setItems(FXCollections.observableArrayList(dmDAO.getAllDanhMuc()));
        cbDanhMuc.setConverter(new StringConverter<DanhMuc>() {
            @Override
            public String toString(DanhMuc dm) { return dm != null ? dm.getTenDanhMuc() : ""; }
            @Override
            public DanhMuc fromString(String s) { return null; }
        });
    }

    private void loadData() {
        tblSanPham.setItems(FXCollections.observableArrayList(spDAO.getAll()));
    }
    public void setQuyen(String role) {
        // Nếu là COUNTER STAFF (Thu ngân) hoặc BARTENDER -> Chỉ được xem
        if ("COUNTER STAFF".equalsIgnoreCase(role) || "BARTENDER".equalsIgnoreCase(role) || "THU NGÂN".equalsIgnoreCase(role)) {

            // Ẩn hết các nút Thêm, Sửa, Xóa, Làm mới
            if (btnThem != null) btnThem.setVisible(false);
            if (btnSua != null) btnSua.setVisible(false);
            if (btnXoa != null) btnXoa.setVisible(false);
            if (btnLamMoi != null) btnLamMoi.setVisible(false);
            if (formInputContainer != null) {
                formInputContainer.setVisible(false);
                formInputContainer.setManaged(false); // Lệnh này giúp bảng Table tự tràn ra full màn hình
            }
            // Khóa luôn các ô nhập liệu
            if (txtTen != null) txtTen.setDisable(true);
            if (txtGia != null) txtGia.setDisable(true);
            if (cbDanhMuc != null) cbDanhMuc.setDisable(true);

            // Ẩn nút chọn ảnh (nếu có nút btnChonAnh thì thêm vào, ở đây tạm ẩn label click)
            lblDuongDanAnh.setDisable(true);
        }
    }
    // Hàm hiển thị thông báo chung
    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}