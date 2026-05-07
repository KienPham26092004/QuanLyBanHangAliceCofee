package com.alice.cafe.controller;

import com.alice.cafe.dao.DiemDanhDAO;
import com.alice.cafe.dao.NhanVienDAO;
import com.alice.cafe.model.DiemDanh;
import com.alice.cafe.model.NhanVien;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.io.File;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

public class DiemDanhController implements Initializable {

    // ===== BỘ LỌC =====
    @FXML private DatePicker dpTuNgay;
    @FXML private DatePicker dpDenNgay;
    @FXML private ComboBox<String> cbNhanVien;
    @FXML private ComboBox<String> cbTrangThai;

    // ===== BẢNG =====
    @FXML private TableView<DiemDanh> tblDiemDanh;
    @FXML private TableColumn<DiemDanh, Integer> colSTT;
    @FXML private TableColumn<DiemDanh, String> colMaNV;
    @FXML private TableColumn<DiemDanh, String> colHoTen;
    @FXML private TableColumn<DiemDanh, String> colNgay;
    @FXML private TableColumn<DiemDanh, String> colVao;
    @FXML private TableColumn<DiemDanh, String> colRa;
    @FXML private TableColumn<DiemDanh, String> colTongGio;
    @FXML private TableColumn<DiemDanh, String> colGhiChu;

    // ===== THỐNG KÊ =====
    @FXML private Label lblTongHomNay;
    @FXML private Label lblTongKet;
    @FXML private Label lblTongGioLam;
    @FXML private Label lblTbGioLam;
    @FXML private Label lblSoNgayDiLam;
    @FXML private Label lblDungGio;
    @FXML private Label lblDiMuon;
    @FXML private Label lblDangLam;

    // ===== DATA =====
    private final DiemDanhDAO ddDAO = new DiemDanhDAO();
    private final NhanVienDAO nvDAO = new NhanVienDAO();
    private ObservableList<DiemDanh> listDD = FXCollections.observableArrayList();
    private List<NhanVien> danhSachNV;

    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss");
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy");

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupTable();
        setupComboBox();
        // Mặc định load hôm nay
        dpTuNgay.setValue(LocalDate.now());
        dpDenNgay.setValue(LocalDate.now());
        loadData();
    }

    // =========================================================================
    // SETUP
    // =========================================================================
    private void setupTable() {
        colSTT.setCellValueFactory(col ->
                new javafx.beans.property.SimpleIntegerProperty(
                        tblDiemDanh.getItems().indexOf(col.getValue()) + 1
                ).asObject());

        colMaNV.setCellValueFactory(new PropertyValueFactory<>("maNhanVien"));
        colHoTen.setCellValueFactory(new PropertyValueFactory<>("hoTenNV"));
        colGhiChu.setCellValueFactory(new PropertyValueFactory<>("ghiChu"));

        colNgay.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getNgayLamViec() != null
                        ? dateFormat.format(cell.getValue().getNgayLamViec()) : ""));

        colVao.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getGioVao() != null
                        ? timeFormat.format(cell.getValue().getGioVao()) : ""));

        colRa.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getGioRa() != null
                        ? timeFormat.format(cell.getValue().getGioRa()) : "Đang làm..."));

        colTongGio.setCellValueFactory(cell -> {
            double gio = cell.getValue().getSoGioLam();
            if (gio <= 0) return new SimpleStringProperty("--");
            return new SimpleStringProperty(String.format("%.1fh", gio));
        });

        // Tô màu dòng theo trạng thái

        tblDiemDanh.setItems(listDD);
    }

    private void setupComboBox() {
        danhSachNV = nvDAO.getAllNhanVien();
        ObservableList<String> tenNV = FXCollections.observableArrayList("-- Tất cả --");
        for (NhanVien nv : danhSachNV) {
            tenNV.add(nv.getMaNhanVien() + " - " + nv.getHoTen());
        }
        cbNhanVien.setItems(tenNV);
        cbNhanVien.getSelectionModel().selectFirst();

        cbTrangThai.setItems(FXCollections.observableArrayList(
                "-- Tất cả --", "Đúng giờ", "Đi muộn", "Đang làm việc"));
        cbTrangThai.getSelectionModel().selectFirst();
    }

    // =========================================================================
    // LỌC DỮ LIỆU
    // =========================================================================
    @FXML
    public void handleLoc() {
        loadData();
    }

    private void loadData() {
        LocalDate tuNgay = dpTuNgay.getValue();
        LocalDate denNgay = dpDenNgay.getValue();

        if (tuNgay == null) tuNgay = LocalDate.now();
        if (denNgay == null) denNgay = LocalDate.now();

        // Lấy mã NV đã chọn
        String maNVFilter = null;
        String selectedNV = cbNhanVien.getValue();
        if (selectedNV != null && !selectedNV.startsWith("-- Tất cả")) {
            maNVFilter = selectedNV.split(" - ")[0].trim();
        }

        // Load từ DB
        List<DiemDanh> dsDD = ddDAO.getDiemDanhTheoKhoangNgay(
                java.sql.Date.valueOf(tuNgay),
                java.sql.Date.valueOf(denNgay)
        );

        // Lọc theo NV
        if (maNVFilter != null) {
            final String maNVFinal = maNVFilter;
            dsDD = dsDD.stream()
                    .filter(dd -> maNVFinal.equals(dd.getMaNhanVien()))
                    .collect(Collectors.toList());
        }

        // Lọc theo trạng thái
        String trangThai = cbTrangThai.getValue();
        if (trangThai != null && !trangThai.startsWith("-- Tất cả")) {
            if ("Đang làm việc".equals(trangThai)) {
                dsDD = dsDD.stream()
                        .filter(dd -> dd.getGioRa() == null)
                        .collect(Collectors.toList());
            } else {
                final String trangThaiFinal = trangThai;
                dsDD = dsDD.stream()
                        .filter(dd -> trangThaiFinal.equalsIgnoreCase(dd.getGhiChu()))
                        .collect(Collectors.toList());
            }
        }

        listDD.setAll(dsDD);
        tblDiemDanh.refresh();
        capNhatThongKe(dsDD);
    }

    // =========================================================================
    // THỐNG KÊ
    // =========================================================================
    private void capNhatThongKe(List<DiemDanh> ds) {
        lblTongKet.setText("Tổng: " + ds.size() + " bản ghi");

        double tongGio = ds.stream().mapToDouble(DiemDanh::getSoGioLam).sum();
        lblTongGioLam.setText(String.format("Tổng giờ làm: %.1fh", tongGio));

        long soNgay = ds.stream()
                .filter(dd -> dd.getNgayLamViec() != null)
                .map(dd -> dd.getNgayLamViec().toString())
                .distinct().count();
        lblSoNgayDiLam.setText("Số ngày đi làm: " + soNgay);

        double tb = soNgay > 0 ? tongGio / soNgay : 0;
        lblTbGioLam.setText(String.format("TB/ngày: %.1fh", tb));

        long dungGio = ds.stream()
                .filter(dd -> "Dung gio".equalsIgnoreCase(dd.getGhiChu())
                        || "Đúng giờ".equalsIgnoreCase(dd.getGhiChu()))
                .count();
        long diMuon = ds.stream()
                .filter(dd -> "Di muon".equalsIgnoreCase(dd.getGhiChu())
                        || "Đi muộn".equalsIgnoreCase(dd.getGhiChu()))
                .count();
        long dangLam = ds.stream()
                .filter(dd -> dd.getGioRa() == null)
                .count();

        lblDungGio.setText(dungGio + " lượt");
        lblDiMuon.setText(diMuon + " lượt");
        lblDangLam.setText(dangLam + " người");

        long homNay = ds.stream()
                .filter(dd -> dd.getNgayLamViec() != null
                        && dd.getNgayLamViec().toLocalDate().equals(LocalDate.now()))
                .count();
        lblTongHomNay.setText("Hôm nay: " + homNay + " lượt");
    }

    // =========================================================================
    // XÓA DÒNG
    // =========================================================================
    @FXML
    public void handleXoaDong() {
        DiemDanh selected = tblDiemDanh.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("Lỗi", "Vui lòng chọn dòng cần xóa!");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Xác nhận");
        confirm.setHeaderText("Xóa bản ghi chấm công của: " + selected.getHoTenNV());
        confirm.setContentText("Ngày: " + (selected.getNgayLamViec() != null
                ? dateFormat.format(selected.getNgayLamViec()) : "--")
                + "\nHành động này không thể hoàn tác!");
        Optional<ButtonType> result = confirm.showAndWait();

        if (result.isPresent() && result.get() == ButtonType.OK) {
            xoaFileAnh(selected.getHinhAnhCheckin());
            xoaFileAnh(selected.getHinhAnhCheckout());
            if (ddDAO.deleteDiemDanh(selected.getMaNhanVien(), selected.getGioVao())) {
                showAlert("Thành công", "Đã xóa bản ghi chấm công!");
                loadData();
            } else {
                showAlert("Lỗi", "Không thể xóa bản ghi này!");
            }
        }
    }
    // =========================================================================
    // HELPER
    // =========================================================================
    private void xoaFileAnh(String duongDan) {
        if (duongDan != null && !duongDan.isEmpty()) {
            try { new File(duongDan).delete(); } catch (Exception ignored) {}
        }
    }

    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Thông báo");
        alert.setHeaderText(title);
        alert.setContentText(content);
        alert.show();
    }
}