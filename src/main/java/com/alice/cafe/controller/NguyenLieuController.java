package com.alice.cafe.controller;

import com.alice.cafe.dao.LichSuNhapDAO;
import com.alice.cafe.dao.NguyenLieuDAO;
import com.alice.cafe.model.LichSuNhap;
import com.alice.cafe.model.NguyenLieu;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;

public class NguyenLieuController implements Initializable {

    @FXML private TableView<NguyenLieu> tblNguyenLieu;
    @FXML private TableColumn<NguyenLieu, String> colMa;
    @FXML private TableColumn<NguyenLieu, String> colTen;
    @FXML private TableColumn<NguyenLieu, String> colDVT;
    @FXML private TableColumn<NguyenLieu, Double> colTonKho;
    @FXML private TableColumn<NguyenLieu, Double> colGiaNhap;

    @FXML private TextField txtTen, txtTonKho, txtGiaNhap;
    @FXML private ComboBox<String> cbDVT;

    private final NguyenLieuDAO nlDAO = new NguyenLieuDAO();
    private final LichSuNhapDAO lsDAO = new LichSuNhapDAO();

    @FXML private VBox formInputContainer;
    @FXML private TextField txtTimKiem;
    private javafx.collections.ObservableList<NguyenLieu> allNguyenLieus = javafx.collections.FXCollections.observableArrayList();
    private final List<String> LIST_WEIGHT = Arrays.asList("g", "gram", "gam", "kg");
    private final List<String> LIST_VOLUME = Arrays.asList("ml", "lít", "lit");

    private final String REGEX_INTEGER = "^[0-9]+$";

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        colMa.setCellValueFactory(new PropertyValueFactory<>("maNguyenLieu"));
        colTen.setCellValueFactory(new PropertyValueFactory<>("tenNguyenLieu"));
        colDVT.setCellValueFactory(new PropertyValueFactory<>("donViTinh"));

        colTonKho.setCellValueFactory(new PropertyValueFactory<>("soLuongTon"));
        colTonKho.setCellFactory(column -> new TableCell<NguyenLieu, Double>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) setText(null);
                else {
                    // Luôn hiển thị dạng số nguyên nếu tròn, hoặc số thực nếu lẻ
                    if (item % 1 == 0) setText(String.format("%.0f", item));
                    else setText(String.valueOf(item));
                }
            }
        });

        colGiaNhap.setCellValueFactory(new PropertyValueFactory<>("giaNhap"));
        colGiaNhap.setCellFactory(col -> new TableCell<NguyenLieu, Double>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    NguyenLieu rowData = getTableView().getItems().get(getIndex());
                    String dvt = (rowData != null && rowData.getDonViTinh() != null) ? rowData.getDonViTinh().toLowerCase() : "";
                    String suffix;
                    if (LIST_WEIGHT.contains(dvt)) suffix = "/kg";
                    else if (LIST_VOLUME.contains(dvt)) suffix = "/lít";
                    else suffix = "/" + rowData.getDonViTinh();
                    setText(String.format("%,.0f đ %s", item, suffix));
                }
            }
        });

        cbDVT.getItems().addAll("g", "ml", "Lon", "Hộp", "Chai", "Gói", "Quả");

        tblNguyenLieu.setOnMouseClicked(event -> {
            NguyenLieu selected = tblNguyenLieu.getSelectionModel().getSelectedItem();
            if (selected != null) {
                txtTen.setText(selected.getTenNguyenLieu());
                cbDVT.setValue(selected.getDonViTinh());
                if (selected.getSoLuongTon() % 1 == 0) txtTonKho.setText(String.format("%.0f", selected.getSoLuongTon()));
                else txtTonKho.setText(String.valueOf(selected.getSoLuongTon()));

                double tongTienHienThi = 0;
                String dvt = selected.getDonViTinh().toLowerCase();
                if (LIST_WEIGHT.contains(dvt) || LIST_VOLUME.contains(dvt)) {
                    tongTienHienThi = (selected.getSoLuongTon() / 1000) * selected.getGiaNhap();
                } else {
                    tongTienHienThi = selected.getSoLuongTon() * selected.getGiaNhap();
                }
                txtGiaNhap.setText(String.format("%.0f", tongTienHienThi));
            }
        });

        loadData();
    }

    private void loadData() {
        allNguyenLieus = javafx.collections.FXCollections.observableArrayList(nlDAO.getAll());
        tblNguyenLieu.setItems(allNguyenLieus);
        tblNguyenLieu.refresh();
    }

    // --- HÀM KIỂM TRA LỖI NHẬP LIỆU ---
    private boolean isInputInvalid() {
        String ten = txtTen.getText().trim();
        String strSL = txtTonKho.getText().trim();
        String strGia = txtGiaNhap.getText().trim();

        // 1. Kiểm tra để trống
        if (ten.isEmpty() || cbDVT.getValue() == null) {
            showAlert("Thiếu thông tin", "Vui lòng nhập tên và chọn đơn vị tính!");
            txtTen.requestFocus();
            return true;
        }

        if (strSL.isEmpty()) {
            showAlert("Thiếu thông tin", "Vui lòng nhập số lượng tồn!");
            txtTonKho.requestFocus();
            return true;
        }

        if (strGia.isEmpty()) {
            showAlert("Thiếu thông tin", "Vui lòng nhập giá nhập!");
            txtGiaNhap.requestFocus();
            return true;
        }

        // 2. Regex Tên: Chỉ chứa chữ cái và khoảng trắng
        if (!ten.matches("^[\\p{L} ]+$")) {
            showAlert("Sai định dạng", "Tên nguyên liệu chỉ được chứa chữ cái, không được chứa số hoặc ký tự đặc biệt!");
            txtTen.requestFocus();
            return true;
        }

        // 3. Regex Số: CHỈ CHẤP NHẬN SỐ NGUYÊN
        if (!strSL.matches(REGEX_INTEGER)) {
            showAlert("Sai định dạng số", "Số lượng phải là số nguyên (VD: 10, 100).\nKhông được nhập số thập phân (VD: 12.4) hay ký tự đặc biệt!");
            txtTonKho.requestFocus();
            return true;
        }

        if (!strGia.matches(REGEX_INTEGER)) {
            showAlert("Sai định dạng số", "Giá tiền phải là số nguyên (VD: 50000).\nKhông được nhập số thập phân hay ký tự đặc biệt!");
            txtGiaNhap.requestFocus();
            return true;
        }

        return false;
    }
    // ---------------------------------------------

    private NguyenLieu getNguyenLieuFromInput() {
        if (isInputInvalid()) return null;

        String ten = txtTen.getText().trim();
        String dvt = cbDVT.getValue();

        // Parse Double vẫn dùng được cho số nguyên (VD: "10" -> 10.0)
        double soLuongNhap = Double.parseDouble(txtTonKho.getText().trim());
        double tongTienNhap = Double.parseDouble(txtGiaNhap.getText().trim());

        double donGiaDeLuu = 0;
        if (soLuongNhap > 0) {
            String dvtChuan = dvt.toLowerCase();
            if (LIST_WEIGHT.contains(dvtChuan) || LIST_VOLUME.contains(dvtChuan)) {
                donGiaDeLuu = (tongTienNhap / soLuongNhap) * 1000;
            } else {
                donGiaDeLuu = tongTienNhap / soLuongNhap;
            }
        }

        NguyenLieu nl = new NguyenLieu();
        nl.setTenNguyenLieu(ten);
        nl.setDonViTinh(dvt);
        nl.setSoLuongTon(soLuongNhap);
        nl.setGiaNhap(donGiaDeLuu);
        return nl;
    }

    @FXML
    public void handleThem() {
        NguyenLieu nl = getNguyenLieuFromInput();
        if (nl != null) {
            String newID = nlDAO.insert(nl);
            if (newID != null) {
                double tongTienNhap = Double.parseDouble(txtGiaNhap.getText());
                LichSuNhap ls = new LichSuNhap(newID, nl.getTenNguyenLieu(), nl.getSoLuongTon(), nl.getDonViTinh(), tongTienNhap);
                lsDAO.add(ls);

                showAlert("Thành công", "Đã thêm mới nguyên liệu!");
                loadData();
                handleLamMoi();
            } else {
                showAlert("Lỗi", "Không thể thêm vào CSDL!");
            }
        }
    }

    @FXML
    public void handleSua() {
        NguyenLieu selected = tblNguyenLieu.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("Chưa chọn", "Vui lòng chọn nguyên liệu cần sửa!");
            return;
        }

        NguyenLieu nl = getNguyenLieuFromInput();
        if (nl != null) {
            nl.setMaNguyenLieu(selected.getMaNguyenLieu());
            if (nlDAO.update(nl)) {
                showAlert("Thành công", "Cập nhật thành công!");
                loadData();
                tblNguyenLieu.refresh();
                handleLamMoi();
            } else {
                showAlert("Lỗi", "Lỗi CSDL, không thể cập nhật!");
            }
        }
    }

    @FXML
    public void handleXoa() {
        NguyenLieu selected = tblNguyenLieu.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("Chưa chọn", "Vui lòng chọn nguyên liệu cần xóa!");
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Xác nhận xóa");
        alert.setHeaderText("Bạn có chắc chắn muốn xóa: " + selected.getTenNguyenLieu() + "?");
        alert.setContentText("Lưu ý: Lịch sử nhập hàng của nguyên liệu này cũng sẽ bị xóa.");

        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {

            String ketQua = nlDAO.deleteNguyenLieuSafe(selected.getMaNguyenLieu());

            if ("OK".equals(ketQua)) {
                showAlert("Thành công", "Đã xóa nguyên liệu!");
                loadData();
                handleLamMoi();
            } else if ("USED_IN_FORMULA".equals(ketQua)) {
                showAlert("Không thể xóa", "Nguyên liệu này đang được dùng trong CÔNG THỨC món ăn/topping!\nVui lòng gỡ khỏi công thức trước.");
            } else {
                showAlert("Lỗi", "Lỗi hệ thống, không thể xóa!");
            }
        }
    }

    @FXML
    public void handleLamMoi() {
        txtTen.clear();
        txtTonKho.clear();
        txtGiaNhap.clear();
        cbDVT.getSelectionModel().clearSelection();
        tblNguyenLieu.getSelectionModel().clearSelection();
        if (txtTimKiem != null) txtTimKiem.clear();
        tblNguyenLieu.setItems(allNguyenLieus);
    }

    @FXML
    public void handleNhapThem() {
        NguyenLieu selected = tblNguyenLieu.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("Chưa chọn", "Vui lòng chọn nguyên liệu cần nhập thêm!");
            return;
        }

        String strSL = txtTonKho.getText().trim();
        String strGia = txtGiaNhap.getText().trim();

        // Validate chặt chẽ cho Nhập Thêm (chỉ số nguyên)
        if (!strSL.matches(REGEX_INTEGER)) {
            showAlert("Lỗi nhập liệu", "Số lượng nhập thêm phải là số nguyên (không có dấu chấm/phẩy)!");
            return;
        }
        if (!strGia.matches(REGEX_INTEGER)) {
            showAlert("Lỗi nhập liệu", "Tổng tiền nhập phải là số nguyên (không có dấu chấm/phẩy)!");
            return;
        }

        double soLuongMuaThem = Double.parseDouble(strSL);
        double tongTienChiRa = Double.parseDouble(strGia);

        if (soLuongMuaThem <= 0) {
            showAlert("Lỗi nhập liệu", "Số lượng nhập thêm phải lớn hơn 0!");
            return;
        }

        try {
            double tonKhoCu = selected.getSoLuongTon();
            double giaVonDonViCu = selected.getGiaNhap();
            double tongGiaTriCu = tonKhoCu * giaVonDonViCu;
            double tongSoLuongMoi = tonKhoCu + soLuongMuaThem;
            double tongGiaTriMoi = tongGiaTriCu + tongTienChiRa;
            double giaVonMoi = tongGiaTriMoi / tongSoLuongMoi;

            selected.setSoLuongTon(tongSoLuongMoi);
            selected.setGiaNhap(giaVonMoi);

            if (nlDAO.update(selected)) {
                LichSuNhap ls = new LichSuNhap(selected.getMaNguyenLieu(), selected.getTenNguyenLieu(), soLuongMuaThem, selected.getDonViTinh(), tongTienChiRa);
                lsDAO.add(ls);
                showAlert("Thành công", "Đã nhập thêm hàng!");
                loadData();
                handleLamMoi();
            } else {
                showAlert("Lỗi", "Không thể cập nhật kho!");
            }
        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Lỗi", "Có lỗi xảy ra khi tính toán!");
        }
    }

    @FXML
    public void handleTimKiem() {
        String kw = txtTimKiem.getText().trim().toLowerCase();
        if (kw.isEmpty()) {
            tblNguyenLieu.setItems(allNguyenLieus);
            return;
        }
        javafx.collections.ObservableList<NguyenLieu> filtered = allNguyenLieus.stream()
                .filter(nl ->
                        nl.getMaNguyenLieu().toLowerCase().contains(kw) ||
                                nl.getTenNguyenLieu().toLowerCase().contains(kw)
                )
                .collect(java.util.stream.Collectors.toCollection(
                        javafx.collections.FXCollections::observableArrayList));
        tblNguyenLieu.setItems(filtered);
        if (filtered.isEmpty()) {
            tblNguyenLieu.setPlaceholder(new Label("Không tìm thấy nguyên liệu nào khớp với \"" + txtTimKiem.getText().trim() + "\""));
        }
    }

    public void setQuyen(String role) {
        if ("COUNTER STAFF".equalsIgnoreCase(role) || "BARTENDER".equalsIgnoreCase(role) || "THU NGÂN".equalsIgnoreCase(role)) {
            if (formInputContainer != null) {
                formInputContainer.setVisible(false);
                formInputContainer.setManaged(false);
            }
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