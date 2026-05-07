package com.alice.cafe.controller;

import com.alice.cafe.dao.*;
import com.alice.cafe.model.*;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.util.StringConverter;

import java.net.URL;
import java.util.ResourceBundle;

public class CongThucController implements Initializable {

    // --- CÁC NÚT CHỌN CHẾ ĐỘ ---
    @FXML private RadioButton rbCheDoMon;
    @FXML private RadioButton rbCheDoTopping;
    @FXML private ToggleGroup groupCheDo;

    // --- BẢNG MÓN ---
    @FXML private TableView<SanPham> tblSanPham;
    @FXML private TableColumn<SanPham, String> colTenSP;

    // --- BẢNG TOPPING ---
    @FXML private TableView<Topping> tblTopping;
    @FXML private TableColumn<Topping, String> colTenTopping;

    // --- BẢNG CÔNG THỨC (CHUNG) ---
    @FXML private TableView<CongThuc> tblCongThuc;
    @FXML private TableColumn<CongThuc, String> colTenNL;
    @FXML private TableColumn<CongThuc, Double> colSoLuong;
    @FXML private TableColumn<CongThuc, String> colDVT;

    // --- FORM NHẬP LIỆU ---
    @FXML private ComboBox<NguyenLieu> cbNguyenLieu;
    @FXML private TextField txtDinhLuong; // Ô nhập số lượng
    @FXML private Button btnThem, btnSua, btnXoa;

    private final SanPhamDAO spDAO = new SanPhamDAO();
    private final ToppingDAO toppingDAO = new ToppingDAO();
    private final CongThucDAO ctDAO = new CongThucDAO();
    private final NguyenLieuDAO nlDAO = new NguyenLieuDAO();

    // Regex cho phép số nguyên và số thập phân (VD: 10 hoặc 10.5)
    // Dùng dấu chấm (.) làm ngăn cách thập phân
    private final String REGEX_DECIMAL = "^[0-9]+(\\.[0-9]+)?$";

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // Cấu hình cột bảng Món
        colTenSP.setCellValueFactory(new PropertyValueFactory<>("tenSanPham"));

        // Cấu hình cột bảng Topping
        colTenTopping.setCellValueFactory(new PropertyValueFactory<>("tenTopping"));

        // Cấu hình bảng Công thức
        colTenNL.setCellValueFactory(new PropertyValueFactory<>("tenNguyenLieu"));

        colSoLuong.setCellValueFactory(new PropertyValueFactory<>("soLuongCan"));
        // Format hiển thị trên bảng công thức (cắt số 0 thừa)
        colSoLuong.setCellFactory(col -> new TableCell<CongThuc, Double>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) setText(null);
                else {
                    if (item % 1 == 0) setText(String.format("%.0f", item));
                    else setText(String.valueOf(item));
                }
            }
        });

        colDVT.setCellValueFactory(new PropertyValueFactory<>("donViTinh"));

        // Load dữ liệu ban đầu
        tblSanPham.setItems(FXCollections.observableArrayList(spDAO.getAll()));
        tblTopping.setItems(FXCollections.observableArrayList(toppingDAO.getAll()));

        loadNguyenLieuComboBox();

        // Mặc định chọn chế độ Món
        rbCheDoMon.setSelected(true);
        updateViewMode();

        // Sự kiện chuyển đổi chế độ
        groupCheDo.selectedToggleProperty().addListener((obs, oldVal, newVal) -> {
            updateViewMode();
            lamMoiForm();
            tblCongThuc.setItems(FXCollections.observableArrayList());
        });

        // Sự kiện chọn Món
        tblSanPham.setOnMouseClicked(e -> {
            SanPham sp = tblSanPham.getSelectionModel().getSelectedItem();
            if (sp != null) {
                loadCongThuc(sp.getMaSanPham(), true);
                lamMoiForm();
            }
        });

        // Sự kiện chọn Topping
        tblTopping.setOnMouseClicked(e -> {
            Topping tp = tblTopping.getSelectionModel().getSelectedItem();
            if (tp != null) {
                loadCongThuc(tp.getMaTopping(), false);
                lamMoiForm();
            }
        });

        // Sự kiện chọn dòng trong bảng Công thức -> Đổ ngược lên form
        tblCongThuc.setOnMouseClicked(e -> {
            CongThuc ct = tblCongThuc.getSelectionModel().getSelectedItem();
            if (ct != null) {
                // Hiển thị thông minh: 10.0 -> "10", 10.5 -> "10.5"
                double val = ct.getSoLuongCan();
                if (val % 1 == 0) txtDinhLuong.setText(String.format("%.0f", val));
                else txtDinhLuong.setText(String.valueOf(val));

                // Chọn đúng nguyên liệu trong ComboBox
                for (NguyenLieu nl : cbNguyenLieu.getItems()) {
                    if (nl.getMaNguyenLieu().equals(ct.getMaNguyenLieu())) {
                        cbNguyenLieu.setValue(nl);
                        break;
                    }
                }
                cbNguyenLieu.setDisable(true);
            }
        });
    }

    private void updateViewMode() {
        if (rbCheDoMon.isSelected()) {
            tblSanPham.setVisible(true);
            tblTopping.setVisible(false);
        } else {
            tblSanPham.setVisible(false);
            tblTopping.setVisible(true);
        }
    }

    private void loadNguyenLieuComboBox() {
        cbNguyenLieu.setItems(FXCollections.observableArrayList(nlDAO.getAll()));
        cbNguyenLieu.setConverter(new StringConverter<NguyenLieu>() {
            @Override
            public String toString(NguyenLieu nl) {
                return nl == null ? "" : nl.getTenNguyenLieu() + " (" + nl.getDonViTinh() + ")";
            }
            @Override
            public NguyenLieu fromString(String string) { return null; }
        });
    }

    private void loadCongThuc(String maID, boolean isSanPham) {
        if (isSanPham) {
            tblCongThuc.setItems(FXCollections.observableArrayList(ctDAO.getBySanPham(maID)));
        } else {
            tblCongThuc.setItems(FXCollections.observableArrayList(ctDAO.getByTopping(maID)));
        }
    }

    // --- HÀM KIỂM TRA LỖI NHẬP LIỆU ---
    private boolean validateInput() {
        NguyenLieu nl = cbNguyenLieu.getValue();
        String strSL = txtDinhLuong.getText().trim();

        if (nl == null) {
            showAlert("Thiếu thông tin", "Vui lòng chọn nguyên liệu!");
            cbNguyenLieu.requestFocus();
            return false;
        }

        if (strSL.isEmpty()) {
            showAlert("Thiếu thông tin", "Vui lòng nhập định lượng!");
            txtDinhLuong.requestFocus();
            return false;
        }

        // Kiểm tra Regex: Cho phép số thập phân (dấu chấm)
        if (!strSL.matches(REGEX_DECIMAL)) {
            showAlert("Sai định dạng",
                    "Định lượng phải là SỐ (VD: 10 hoặc 0.5).\n" +
                            "Vui lòng dùng dấu chấm (.) nếu là số thập phân, không chứa ký tự đặc biệt!");
            txtDinhLuong.requestFocus();
            return false;
        }

        // Kiểm tra logic: Phải > 0
        try {
            double sl = Double.parseDouble(strSL);
            if (sl <= 0) {
                showAlert("Sai giá trị", "Định lượng phải lớn hơn 0!");
                txtDinhLuong.requestFocus();
                return false;
            }
        } catch (NumberFormatException e) {
            showAlert("Lỗi", "Số lượng không hợp lệ!");
            return false;
        }

        return true;
    }

    @FXML
    public void handleThem() {
        String maSP = null;
        String maTopping = null;

        if (rbCheDoMon.isSelected()) {
            SanPham sp = tblSanPham.getSelectionModel().getSelectedItem();
            if (sp == null) {
                showAlert("Chưa chọn", "Vui lòng chọn Món ăn cần thêm công thức!");
                return;
            }
            maSP = sp.getMaSanPham();
        } else {
            Topping tp = tblTopping.getSelectionModel().getSelectedItem();
            if (tp == null) {
                showAlert("Chưa chọn", "Vui lòng chọn Topping cần thêm công thức!");
                return;
            }
            maTopping = tp.getMaTopping();
        }

        if (!validateInput()) return;

        String maNL = cbNguyenLieu.getValue().getMaNguyenLieu();
        double soLuong = Double.parseDouble(txtDinhLuong.getText().trim());

        if (ctDAO.themCongThuc(maSP, maTopping, maNL, soLuong)) {
            showAlert("Thành công", "Đã thêm nguyên liệu vào công thức!");
            if (maSP != null) loadCongThuc(maSP, true);
            else loadCongThuc(maTopping, false);
            lamMoiForm();
        } else {
            showAlert("Lỗi", "Nguyên liệu này có thể đã tồn tại trong công thức!");
        }
    }

    @FXML
    public void handleSua() {
        CongThuc selectedCT = tblCongThuc.getSelectionModel().getSelectedItem();
        if (selectedCT == null) {
            showAlert("Chưa chọn", "Vui lòng chọn dòng công thức cần sửa!");
            return;
        }

        if (!validateInput()) return;

        double soLuongMoi = Double.parseDouble(txtDinhLuong.getText().trim());
        selectedCT.setSoLuongCan(soLuongMoi);

        if (ctDAO.capNhatCongThuc(selectedCT)) {
            showAlert("Thành công", "Cập nhật định lượng thành công!");
            if (selectedCT.getMaSanPham() != null) loadCongThuc(selectedCT.getMaSanPham(), true);
            else loadCongThuc(selectedCT.getMaTopping(), false);
            lamMoiForm();
        } else {
            showAlert("Lỗi", "Không thể cập nhật!");
        }
    }

    @FXML
    public void handleXoa() {
        CongThuc selectedCT = tblCongThuc.getSelectionModel().getSelectedItem();
        if (selectedCT != null) {
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "Bạn có chắc muốn xóa nguyên liệu này khỏi công thức?", ButtonType.YES, ButtonType.NO);
            alert.showAndWait();

            if (alert.getResult() == ButtonType.YES) {
                if (ctDAO.xoaCongThuc(selectedCT.getMaCongThuc())) {
                    showAlert("Thành công", "Đã xóa!");
                    if (selectedCT.getMaSanPham() != null) loadCongThuc(selectedCT.getMaSanPham(), true);
                    else loadCongThuc(selectedCT.getMaTopping(), false);
                    lamMoiForm();
                } else {
                    showAlert("Lỗi", "Xóa thất bại!");
                }
            }
        } else {
            showAlert("Chưa chọn", "Vui lòng chọn nguyên liệu cần xóa!");
        }
    }

    @FXML
    public void lamMoiForm() {
        txtDinhLuong.clear();
        cbNguyenLieu.getSelectionModel().clearSelection();
        cbNguyenLieu.setDisable(false);
        tblCongThuc.getSelectionModel().clearSelection();
    }

    public void setQuyen(String role) {
        if ("COUNTER STAFF".equalsIgnoreCase(role) || "BARTENDER".equalsIgnoreCase(role) || "THU NGÂN".equalsIgnoreCase(role)) {
            btnThem.setVisible(false);
            btnSua.setVisible(false);
            btnXoa.setVisible(false);
            if (cbNguyenLieu != null) cbNguyenLieu.setDisable(true);
            if (txtDinhLuong != null) txtDinhLuong.setDisable(true);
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