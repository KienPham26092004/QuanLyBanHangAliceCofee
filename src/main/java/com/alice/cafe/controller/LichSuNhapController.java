package com.alice.cafe.controller;

import com.alice.cafe.dao.LichSuNhapDAO;
import com.alice.cafe.model.LichSuNhap;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.net.URL;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.stream.Collectors;
import java.sql.Timestamp;

public class LichSuNhapController implements Initializable {

    @FXML private TableView<LichSuNhap> tblLichSu;
    @FXML private TableColumn<LichSuNhap, Integer> colID;
    @FXML private TableColumn<LichSuNhap, Timestamp> colNgay;
    @FXML private TableColumn<LichSuNhap, String> colTenNL;
    @FXML private TableColumn<LichSuNhap, Double> colSoLuong;
    @FXML private TableColumn<LichSuNhap, String> colDVT;
    @FXML private TableColumn<LichSuNhap, Double> colTongTien;

    @FXML private ComboBox<Integer> cbThang;
    @FXML private ComboBox<Integer> cbNam;
    @FXML private Label lblTongTien;

    private final LichSuNhapDAO lsDAO = new LichSuNhapDAO();
    private ObservableList<LichSuNhap> masterData = FXCollections.observableArrayList();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        setupTable();
        loadData();
        setupComboBox();
    }

    private void setupTable() {
        colID.setCellValueFactory(new PropertyValueFactory<>("id"));
        colTenNL.setCellValueFactory(new PropertyValueFactory<>("tenNguyenLieu"));
        colSoLuong.setCellValueFactory(new PropertyValueFactory<>("soLuongNhap"));
        colDVT.setCellValueFactory(new PropertyValueFactory<>("donViTinh"));

        // Format tiền
        colTongTien.setCellValueFactory(new PropertyValueFactory<>("tongTienNhap"));
        colTongTien.setCellFactory(tc -> new TableCell<LichSuNhap, Double>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                setText((empty || item == null) ? null : String.format("%,.0f đ", item));
            }
        });

        // Format ngày giờ
        colNgay.setCellValueFactory(new PropertyValueFactory<>("ngayNhap"));

        // Sửa đoạn này: Thay String bằng Timestamp
        colNgay.setCellFactory(tc -> new TableCell<LichSuNhap, Timestamp>() {
            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm");

            @Override
            // Tham số thứ nhất phải là Timestamp (khớp với khai báo ở Bước 2)
            protected void updateItem(Timestamp item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(sdf.format(item));
                }
            }
        });
    }

    private void loadData() {
        masterData.setAll(lsDAO.getAll());
        tblLichSu.setItems(masterData);
        tinhTongTien(masterData);
    }

    private void setupComboBox() {
        // Thêm tháng 1-12
        for (int i = 1; i <= 12; i++) cbThang.getItems().add(i);

        // Thêm năm (Hiện tại +- 5 năm)
        int currentYear = LocalDate.now().getYear();
        for (int i = currentYear - 5; i <= currentYear; i++) cbNam.getItems().add(i);

        // Mặc định chọn tháng năm hiện tại
        cbThang.setValue(LocalDate.now().getMonthValue());
        cbNam.setValue(currentYear);
    }

    // --- XỬ LÝ LỌC ---
    @FXML
    public void handleLoc() {
        Integer thang = cbThang.getValue();
        Integer nam = cbNam.getValue();

        if (thang == null || nam == null) return;

        // Lọc dữ liệu bằng Java Stream
        ObservableList<LichSuNhap> filteredList = masterData.stream()
                .filter(ls -> {
                    LocalDate date = ls.getNgayNhap().toLocalDateTime().toLocalDate();
                    return date.getMonthValue() == thang && date.getYear() == nam;
                })
                .collect(Collectors.toCollection(FXCollections::observableArrayList));

        tblLichSu.setItems(filteredList);
        tinhTongTien(filteredList);
    }

    @FXML
    public void handleTaiLai() {
        tblLichSu.setItems(masterData);
        tinhTongTien(masterData);
        cbThang.getSelectionModel().clearSelection();
        cbNam.getSelectionModel().clearSelection();
    }

    private void tinhTongTien(ObservableList<LichSuNhap> list) {
        double total = list.stream().mapToDouble(LichSuNhap::getTongTienNhap).sum();
        lblTongTien.setText(String.format("%,.0f đ", total));
    }

    // --- XỬ LÝ XÓA ---
    @FXML
    public void handleXoa() {
        LichSuNhap selected = tblLichSu.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("Chưa chọn", "Vui lòng chọn dòng cần xóa!");
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Xác nhận xóa");
        alert.setHeaderText("Bạn có chắc muốn xóa lịch sử nhập này?");
        alert.setContentText("Hành động này chỉ xóa nhật ký, KHÔNG hồi phục lại tồn kho.");

        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            if (lsDAO.delete(selected.getId())) {
                masterData.remove(selected); // Xóa khỏi list đang hiển thị
                handleLoc(); // Load lại để cập nhật tổng tiền
                showAlert("Thành công", "Đã xóa lịch sử nhập!");
            } else {
                showAlert("Lỗi", "Không thể xóa trong CSDL.");
            }
        }
    }

    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setContentText(content);
        alert.show();
    }
}