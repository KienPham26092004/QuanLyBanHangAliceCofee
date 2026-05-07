package com.alice.cafe.controller;

import com.alice.cafe.dao.ThongKeDAO;
import com.alice.cafe.model.BaoCaoItem;
import com.alice.cafe.model.CanhBaoKhoDTO;
import com.alice.cafe.model.LichSuNhap;
import com.alice.cafe.model.ThongKeTongHop;
import com.alice.cafe.utils.TelegramService;

import java.sql.Timestamp;

import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.input.MouseButton;
import javafx.stage.FileChooser;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.File;
import java.io.FileOutputStream;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.stream.Collectors;


public class BaoCaoController implements Initializable {

    // --- Header & Tổng quan ---
    @FXML private DatePicker dpTuNgay;
    @FXML private DatePicker dpDenNgay;
    @FXML private Label lblDoanhThu;
    @FXML private Label lblSoDon;
    @FXML private Label lblTongChiNhap;
    @FXML private TabPane tabPaneBaoCao;
    @FXML private Button btnXem;
    @FXML private Button btnExport;
    @FXML private Button btnXuatCong;  // Nút "Xuất Bảng Công"
    // --- Tab 1: Biểu đồ ---
    @FXML private LineChart<String, Number> chartDoanhThu;
    @FXML private PieChart chartMonAn;
    @FXML private BarChart<String, Number> chartGioCaoDiem;

    // --- Tab 2: Hóa Đơn ---
    @FXML private TextField txtSearchHoaDon;
    @FXML private TableView<BaoCaoItem> tblHoaDon;
    @FXML private TableColumn<BaoCaoItem, String> colMaHD;
    @FXML private TableColumn<BaoCaoItem, LocalDateTime> colNgayTao;
    @FXML private TableColumn<BaoCaoItem, String> colBan;
    @FXML private TableColumn<BaoCaoItem, String> colNV;
    @FXML private TableColumn<BaoCaoItem, Double> colTongTien;
    @FXML private TableColumn<BaoCaoItem, Double> colGiamGia;
    @FXML private TableColumn<BaoCaoItem, Double> colThucThu;

    // --- Tab 3: Nhân Viên ---
    @FXML private TextField txtSearchNhanVien;
    @FXML private TableView<BaoCaoItem> tblNhanVien;
    @FXML private TableColumn<BaoCaoItem, String> colNV_Ma;
    @FXML private TableColumn<BaoCaoItem, String> colNV_Ten;
    @FXML private TableColumn<BaoCaoItem, Integer> colNV_NgayCong;
    @FXML private TableColumn<BaoCaoItem, Double> colNV_GioLam;
    @FXML private TableColumn<BaoCaoItem, Integer> colNV_TongDon;

    // --- Tab 4: Cảnh Báo Kho ---
    @FXML private TableView<CanhBaoKhoDTO> tblCanhBaoKho;
    @FXML private TableColumn<CanhBaoKhoDTO, String> colKhoTen;
    @FXML private TableColumn<CanhBaoKhoDTO, Double> colKhoSL;
    @FXML private TableColumn<CanhBaoKhoDTO, String> colKhoDV;

    // --- Tab 5: Lịch Sử Nhập Kho ---
    @FXML private TableView<LichSuNhap> tblLichSuNhap;
    @FXML private TableColumn<LichSuNhap, Integer> colNhap_ID;
    @FXML private TableColumn<LichSuNhap, Timestamp> colNhap_Ngay; // Đã đúng import
    @FXML private TableColumn<LichSuNhap, String> colNhap_Ten;
    @FXML private TableColumn<LichSuNhap, Double> colNhap_SL;
    @FXML private TableColumn<LichSuNhap, String> colNhap_DVT;
    @FXML private TableColumn<LichSuNhap, Double> colNhap_Tien;
    @FXML private TableView<BaoCaoItem> tblMonBanChay;
    @FXML private ListView<String> listTopKhach;

    private final ThongKeDAO dao = new ThongKeDAO();
    private String currentUserRole = "";
    private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private ObservableList<BaoCaoItem> masterListHoaDon = FXCollections.observableArrayList();
    private ObservableList<BaoCaoItem> masterListNhanVien = FXCollections.observableArrayList();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        LocalDate today = LocalDate.now();
        dpTuNgay.setValue(today.withDayOfMonth(1));
        dpDenNgay.setValue(today);

        setupTableHoaDon();
        setupTableNhanVien();
        setupSearchFeatures();
        setupTableKho();
        setupTableLichSuNhap();

        loadData();
    }

    private void setupTableHoaDon() {
        colMaHD.setCellValueFactory(new PropertyValueFactory<>("maHD"));

        // [SỬA ĐOẠN NÀY]: Đổi colNgay -> colNgayTao
        colNgayTao.setCellValueFactory(new PropertyValueFactory<>("ngayTao"));
        colNgayTao.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(LocalDateTime item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item.format(formatter));
                }
            }
        });

        colBan.setCellValueFactory(new PropertyValueFactory<>("tenBan"));
        colNV.setCellValueFactory(new PropertyValueFactory<>("tenNhanVien"));

        formatMoney(colTongTien, "tongTien");
        formatMoney(colGiamGia, "giamGia");
        formatMoney(colThucThu, "thucThu");

        tblHoaDon.setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2) {
                BaoCaoItem item = tblHoaDon.getSelectionModel().getSelectedItem();
                if (item != null) showChiTietHoaDon(item);
            }
        });
    }

    private void setupTableKho() {
        colKhoTen.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getTenNguyenLieu()));
        colKhoSL.setCellValueFactory(data -> new SimpleObjectProperty<>(data.getValue().getSoLuongTon()));
        colKhoDV.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getDonViTinh()));

        colKhoSL.setCellFactory(tc -> new TableCell<>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(String.format("%,.0f", item));
                    if (item <= 1000) {
                        setStyle("-fx-alignment: CENTER; -fx-text-fill: red; -fx-font-weight: bold;");
                    } else {
                        setStyle("-fx-alignment: CENTER;");
                    }
                }
            }
        });
    }

    private void setupTableNhanVien() {
        colNV_Ma.setCellValueFactory(new PropertyValueFactory<>("maNhanVien"));
        colNV_Ten.setCellValueFactory(new PropertyValueFactory<>("tenNhanVien"));
        colNV_NgayCong.setCellValueFactory(new PropertyValueFactory<>("soNgayCong"));

        colNV_GioLam.setCellValueFactory(new PropertyValueFactory<>("tongGioLam"));
        colNV_GioLam.setCellFactory(tc -> new TableCell<>() {
            @Override protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : String.format("%.1f h", item));
            }
        });

        colNV_TongDon.setCellValueFactory(new PropertyValueFactory<>("tongDonBan"));

        tblNhanVien.setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2) {
                BaoCaoItem item = tblNhanVien.getSelectionModel().getSelectedItem();
                if (item != null) showChiTietChamCong(item);
            }
        });
    }

    private void setupTableLichSuNhap() {
        colNhap_ID.setCellValueFactory(new PropertyValueFactory<>("id"));
        colNhap_Ten.setCellValueFactory(new PropertyValueFactory<>("tenNguyenLieu"));
        colNhap_SL.setCellValueFactory(new PropertyValueFactory<>("soLuongNhap"));
        colNhap_DVT.setCellValueFactory(new PropertyValueFactory<>("donViTinh"));
        colNhap_Tien.setCellValueFactory(new PropertyValueFactory<>("tongTienNhap"));
        colNhap_Ngay.setCellValueFactory(new PropertyValueFactory<>("ngayNhap"));

        // Format tiền
        colNhap_Tien.setCellFactory(tc -> new TableCell<>() {
            @Override protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                setText((empty || item == null) ? null : String.format("%,.0f đ", item));
            }
        });

        // Format ngày giờ
        colNhap_Ngay.setCellFactory(tc -> new TableCell<>() {
            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm");
            @Override protected void updateItem(Timestamp item, boolean empty) {
                super.updateItem(item, empty);
                setText((empty || item == null) ? null : sdf.format(item));
            }
        });
    }

    private void formatMoney(TableColumn<BaoCaoItem, Double> col, String prop) {
        col.setCellValueFactory(new PropertyValueFactory<>(prop));
        col.setCellFactory(tc -> new TableCell<>() {
            @Override protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(String.format("%,.0f đ", item));
                    setStyle("-fx-alignment: CENTER-RIGHT;");
                }
            }
        });
    }

    private void setupSearchFeatures() {
        FilteredList<BaoCaoItem> filteredHD = new FilteredList<>(masterListHoaDon, p -> true);
        txtSearchHoaDon.textProperty().addListener((observable, oldValue, newValue) -> {
            filteredHD.setPredicate(item -> {
                if (newValue == null || newValue.isEmpty()) return true;
                String lower = newValue.toLowerCase();
                return item.getMaHD().toLowerCase().contains(lower)
                        || item.getTenNhanVien().toLowerCase().contains(lower)
                        || item.getTenBan().toLowerCase().contains(lower);
            });
        });
        SortedList<BaoCaoItem> sortedHD = new SortedList<>(filteredHD);
        sortedHD.comparatorProperty().bind(tblHoaDon.comparatorProperty());
        tblHoaDon.setItems(sortedHD);

        FilteredList<BaoCaoItem> filteredNV = new FilteredList<>(masterListNhanVien, p -> true);
        txtSearchNhanVien.textProperty().addListener((observable, oldValue, newValue) -> {
            filteredNV.setPredicate(item -> {
                if (newValue == null || newValue.isEmpty()) return true;
                String lower = newValue.toLowerCase();
                return item.getMaNhanVien().toLowerCase().contains(lower)
                        || item.getTenNhanVien().toLowerCase().contains(lower);
            });
        });
        SortedList<BaoCaoItem> sortedNV = new SortedList<>(filteredNV);
        sortedNV.comparatorProperty().bind(tblNhanVien.comparatorProperty());
        tblNhanVien.setItems(sortedNV);
    }

    @FXML
    public void handleXemBaoCao() {
        loadData();
    }

    private void loadData() {
        // 1. Lấy ngày từ DatePicker (Kiểu LocalDate)
        LocalDate from = dpTuNgay.getValue();
        LocalDate to = dpDenNgay.getValue();

        if (from == null || to == null) return;

        // 2. Check quyền
        boolean isStaff = "COUNTER STAFF".equalsIgnoreCase(currentUserRole) || "THU NGÂN".equalsIgnoreCase(currentUserRole);

        // =================================================================
        // PHẦN 1: DỮ LIỆU CHUNG (Dùng biến 'from', 'to' là LocalDate)
        // =================================================================

        // A. Thống kê tổng hợp
        ThongKeTongHop th = dao.getThongKeTongHop(from, to);
        if (th != null) {
            lblDoanhThu.setText(String.format("%,.0f đ", th.getTongDoanhThu()));
            lblSoDon.setText(String.format("%,d", th.getTongSoDon()));

            if (isStaff) {
                lblTongChiNhap.setText("---");
            } else {
                lblTongChiNhap.setText(String.format("%,.0f đ", th.getTongChiNhap()));
            }
        }

        // B. Danh sách hóa đơn
        if (masterListHoaDon != null) {
            // SỬA: Truyền from, to (LocalDate)
            masterListHoaDon.setAll(dao.getDanhSachHoaDon(from, to));
        }

        // =================================================================
        // PHẦN 2: DỮ LIỆU QUẢN LÝ
        // =================================================================
        if (!isStaff) {

            // 3. Biểu đồ Doanh Thu
            if (chartDoanhThu != null) {
                chartDoanhThu.getData().clear();
                XYChart.Series<String, Number> series = new XYChart.Series<>();
                series.setName("Doanh Thu");
                // SỬA: Truyền from, to
                dao.getDoanhThuTheoNgay(from, to).forEach((k, v) -> series.getData().add(new XYChart.Data<>(k, v)));
                chartDoanhThu.getData().add(series);
            }

            // 4. Biểu đồ Món Ăn
            if (chartMonAn != null) {
                chartMonAn.getData().clear();
                // SỬA: Truyền from, to
                dao.getTopMonBanChay(from, to).forEach((k, v) -> chartMonAn.getData().add(new PieChart.Data(k, v)));
            }

            // 5. Biểu đồ Giờ
            if (chartGioCaoDiem != null) {
                chartGioCaoDiem.getData().clear();
                XYChart.Series<String, Number> seriesGio = new XYChart.Series<>();
                seriesGio.setName("Số đơn");
                // SỬA: Truyền from, to
                Map<Integer, Integer> dataGio = dao.getTanSuatKhachHangTheoGio(from, to);
                for (int i = 0; i < 24; i++) {
                    seriesGio.getData().add(new XYChart.Data<>(i + "h", dataGio.getOrDefault(i, 0)));
                }
                chartGioCaoDiem.getData().add(seriesGio);
            }

            // 6. Cảnh báo kho (Không cần ngày)
            if (tblCanhBaoKho != null) {
                List<CanhBaoKhoDTO> listKho = dao.getNguyenLieuSapHet();
                tblCanhBaoKho.setItems(FXCollections.observableArrayList(listKho));

                if (!listKho.isEmpty()) {
                    new Thread(() -> {
                        try {
                            TelegramService bot = TelegramService.getInstance();
                            if (bot != null) {
                                StringBuilder sb = new StringBuilder();
                                sb.append("⚠️ <b>CẢNH BÁO KHO:</b>\n");
                                for (CanhBaoKhoDTO item : listKho) {
                                    sb.append("- ").append(item.getTenNguyenLieu())
                                            .append(": ").append(String.format("%,.0f", item.getSoLuongTon()))
                                            .append(" ").append(item.getDonViTinh()).append("\n");
                                }
                                bot.guiTinNhanChoChuQuan(sb.toString());
                            }
                        } catch (Exception e) {
                            System.err.println("Telegram Error: " + e.getMessage());
                        }
                    }).start();
                }
            }

            // 7. Top Khách Hàng
            if (listTopKhach != null) {
                // SỬA: Truyền from, to
                Map<String, Double> topKhach = dao.getTopKhachHang(from, to);
                listTopKhach.getItems().clear();
                int rank = 1;
                for (Map.Entry<String, Double> entry : topKhach.entrySet()) {
                    listTopKhach.getItems().add(String.format("#%d. %s - %,.0f đ", rank++, entry.getKey(), entry.getValue()));
                }
            }

            // 8. Nhân viên
            if (masterListNhanVien != null) {
                // SỬA: Truyền from, to
                masterListNhanVien.setAll(dao.getThongKeNhanVien(from, to));
            }

            // 9. Lịch sử nhập kho
            if (tblLichSuNhap != null) {
                // SỬA: Truyền from, to
                List<LichSuNhap> listNhap = dao.getLichSuNhapTheoNgay(from, to);
                tblLichSuNhap.setItems(FXCollections.observableArrayList(listNhap));
            }

        } else {
            // STAFF: Dọn dẹp dữ liệu cũ
            if (chartDoanhThu != null) chartDoanhThu.getData().clear();
            if (chartMonAn != null) chartMonAn.getData().clear();
            if (chartGioCaoDiem != null) chartGioCaoDiem.getData().clear();
            if (tblCanhBaoKho != null) tblCanhBaoKho.getItems().clear();
            if (listTopKhach != null) listTopKhach.getItems().clear();
            if (masterListNhanVien != null) masterListNhanVien.clear();
            if (tblLichSuNhap != null) tblLichSuNhap.getItems().clear();
        }
    }

    private void showChiTietHoaDon(BaoCaoItem item) {
        String details = dao.getChiTietHoaDonString(item.getMaHD());
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Hóa Đơn: " + item.getMaHD());
        alert.setHeaderText("Chi tiết đơn hàng (" + item.getTenBan() + ")");
        TextArea area = new TextArea(details);
        area.setEditable(false);
        alert.getDialogPane().setContent(area);
        alert.showAndWait();
    }

    private void showChiTietChamCong(BaoCaoItem item) {
        String details = dao.getChiTietChamCongString(item.getMaNhanVien(), dpTuNgay.getValue(), dpDenNgay.getValue());
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Chấm Công: " + item.getTenNhanVien());
        alert.setHeaderText("Lịch sử làm việc");
        TextArea area = new TextArea(details);
        area.setEditable(false);
        alert.getDialogPane().setContent(area);
        alert.showAndWait();
    }

    @FXML
    public void handleXuatExcel() {
        // Kiểm tra quyền (Giữ nguyên logic của bạn)
        if ("COUNTER STAFF".equalsIgnoreCase(currentUserRole) || "THU NGÂN".equalsIgnoreCase(currentUserRole)) {
            handleXuatExcelCounterStaff();
            return;
        }

        FileChooser chooser = new FileChooser();
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel File", "*.xlsx"));
        chooser.setInitialFileName("BaoCao_TongHop_" + LocalDate.now() + ".xlsx");
        File file = chooser.showSaveDialog(null);

        if (file != null) {
            try (Workbook workbook = new XSSFWorkbook()) {
                CellStyle headerStyle = createHeaderStyle(workbook);

                // --- STYLE MỚI CHO DÒNG TỔNG CỘNG ---
                CellStyle totalStyle = workbook.createCellStyle();
                Font totalFont = workbook.createFont();
                totalFont.setBold(true);
                totalStyle.setFont(totalFont);
                totalStyle.setDataFormat(workbook.createDataFormat().getFormat("#,##0"));

                // =========================================================
                // Sheet 1: Doanh Thu
                // =========================================================
                Sheet s1 = workbook.createSheet("Doanh Thu");
                String[] h1 = {"Mã HĐ", "Ngày Tạo", "Bàn", "Thu Ngân", "Tổng Tiền", "Giảm Giá", "Thực Thu"};
                createHeader(s1, headerStyle, h1);

                int r1 = 1;
                double tongDoanhThu = 0; // Biến tích lũy tổng doanh thu
                for (BaoCaoItem item : tblHoaDon.getItems()) {
                    Row row = s1.createRow(r1++);
                    row.createCell(0).setCellValue(item.getMaHD());
                    row.createCell(1).setCellValue(item.getNgayTao().format(formatter));
                    row.createCell(2).setCellValue(item.getTenBan());
                    row.createCell(3).setCellValue(item.getTenNhanVien());
                    row.createCell(4).setCellValue(item.getTongTien());
                    row.createCell(5).setCellValue(item.getGiamGia());
                    row.createCell(6).setCellValue(item.getThucThu());
                    tongDoanhThu += item.getThucThu(); // Cộng dồn thực thu
                }

                // --- THÊM DÒNG TỔNG & LÃI LỖ VÀO CUỐI SHEET 1 ---
                r1++; // Cách ra 1 dòng cho thoáng
                Row rowTongDT = s1.createRow(r1++);
                rowTongDT.createCell(5).setCellValue("TỔNG DOANH THU:");
                rowTongDT.getCell(5).setCellStyle(totalStyle);
                rowTongDT.createCell(6).setCellValue(tongDoanhThu);
                rowTongDT.getCell(6).setCellStyle(totalStyle);

                // Lấy tổng chi phí từ dashboard để tính lãi lỗ
                double tongChiPhi = Double.parseDouble(lblTongChiNhap.getText().replace(" đ", "").replace(".", "").replace(",", ""));
                try {
                    // Xử lý chuỗi "1.000.000 đ" thành số 1000000
                    String chiPhiText = lblTongChiNhap.getText()
                            .replace(" đ", "")
                            .replace(".", "")
                            .replace(",", "");

                    if (!chiPhiText.equals("---")) {
                        tongChiPhi = Double.parseDouble(chiPhiText);
                    }
                } catch (Exception e) {
                    tongChiPhi = 0; // Phòng trường hợp Label đang hiện "---" hoặc lỗi định dạng
                }
                double laiLo = tongDoanhThu - tongChiPhi;

                Row rowLaiLo = s1.createRow(r1++);
                rowLaiLo.createCell(5).setCellValue(laiLo >= 0 ? "LỢI NHUẬN (LÃI):" : "THUA LỖ:");
                rowLaiLo.getCell(5).setCellStyle(totalStyle);
                rowLaiLo.createCell(6).setCellValue(laiLo);
                rowLaiLo.getCell(6).setCellStyle(totalStyle);

                // Sheet 2: Nhân Viên (Giữ nguyên logic cũ của bạn)
                Sheet s2 = workbook.createSheet("Nhân Viên");
                String[] h2 = {"Mã NV", "Họ Tên", "Ngày Công", "Giờ Làm", "Đơn Bán"};
                createHeader(s2, headerStyle, h2);
                int r2 = 1;
                for (BaoCaoItem item : tblNhanVien.getItems()) {
                    Row row = s2.createRow(r2++);
                    row.createCell(0).setCellValue(item.getMaNhanVien());
                    row.createCell(1).setCellValue(item.getTenNhanVien());
                    row.createCell(2).setCellValue(item.getSoNgayCong());
                    row.createCell(3).setCellValue(item.getTongGioLam());
                    row.createCell(4).setCellValue(item.getTongDonBan());
                }

                // =========================================================
                // Sheet 3: Nhập Kho
                // =========================================================
                Sheet s3 = workbook.createSheet("Chi Phí Nhập Kho");
                String[] h3 = {"ID", "Ngày Nhập", "Tên Nguyên Liệu", "Số Lượng", "ĐVT", "Tổng Tiền"};
                createHeader(s3, headerStyle, h3);

                int r3 = 1;
                double tongChiPhiNhap = 0; // Biến tích lũy tổng nhập kho
                SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm");
                for (LichSuNhap item : tblLichSuNhap.getItems()) {
                    Row row = s3.createRow(r3++);
                    row.createCell(0).setCellValue(item.getId());
                    row.createCell(1).setCellValue(sdf.format(item.getNgayNhap()));
                    row.createCell(2).setCellValue(item.getTenNguyenLieu());
                    row.createCell(3).setCellValue(item.getSoLuongNhap());
                    row.createCell(4).setCellValue(item.getDonViTinh());
                    row.createCell(5).setCellValue(item.getTongTienNhap());
                    tongChiPhiNhap += item.getTongTienNhap(); // Cộng dồn chi phí
                }

                // --- THÊM DÒNG TỔNG VÀO CUỐI SHEET 3 ---
                r3++;
                Row rowTongCP = s3.createRow(r3++);
                rowTongCP.createCell(4).setCellValue("TỔNG CHI PHÍ NHẬP:");
                rowTongCP.getCell(4).setCellStyle(totalStyle);
                rowTongCP.createCell(5).setCellValue(tongChiPhiNhap);
                rowTongCP.getCell(5).setCellStyle(totalStyle);

                autoSizeColumns(s1, h1.length);
                autoSizeColumns(s2, h2.length);
                autoSizeColumns(s3, h3.length);

                try (FileOutputStream out = new FileOutputStream(file)) {
                    workbook.write(out);
                }
                new Alert(Alert.AlertType.INFORMATION, "Xuất file thành công!").showAndWait();
            } catch (Exception e) {
                e.printStackTrace();
                new Alert(Alert.AlertType.ERROR, "Lỗi: " + e.getMessage()).showAndWait();
            }
        }
    }

    /**
     * Xuất Excel đơn giản cho Counter Staff - Chỉ hóa đơn ngày hiện tại
     */
    private void handleXuatExcelCounterStaff() {
        FileChooser chooser = new FileChooser();
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel File", "*.xlsx"));
        chooser.setInitialFileName("HoaDon_" + LocalDate.now() + ".xlsx");
        File file = chooser.showSaveDialog(null);

        if (file != null) {
            try (Workbook workbook = new XSSFWorkbook()) {
                CellStyle headerStyle = createHeaderStyle(workbook);
                CellStyle currencyStyle = workbook.createCellStyle();
                DataFormat format = workbook.createDataFormat();
                currencyStyle.setDataFormat(format.getFormat("#,##0\" đ\""));

                // Sheet 1: Tổng Quan Ngày
                Sheet summary = workbook.createSheet("Tổng Quan");

                // Header
                Row titleRow = summary.createRow(0);
                Cell titleCell = titleRow.createCell(0);
                titleCell.setCellValue("BÁO CÁO DOANH THU NGÀY " + LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
                CellStyle titleStyle = workbook.createCellStyle();
                Font titleFont = workbook.createFont();
                titleFont.setBold(true);
                titleFont.setFontHeightInPoints((short) 14);
                titleStyle.setFont(titleFont);
                titleCell.setCellStyle(titleStyle);

                // Thông tin tổng quan
                int summaryRow = 2;
                summary.createRow(summaryRow++).createCell(0).setCellValue("THÔNG TIN TỔNG QUAN");

                Row doanhThuRow = summary.createRow(summaryRow++);
                doanhThuRow.createCell(0).setCellValue("Tổng Doanh Thu:");
                Cell doanhThuCell = doanhThuRow.createCell(1);
                doanhThuCell.setCellValue(lblDoanhThu.getText());

                Row soDonRow = summary.createRow(summaryRow++);
                soDonRow.createCell(0).setCellValue("Tổng Số Đơn:");
                soDonRow.createCell(1).setCellValue(lblSoDon.getText());

                // Tính tổng thực thu từ bảng
                double tongThucThu = 0;
                for (BaoCaoItem item : tblHoaDon.getItems()) {
                    tongThucThu += item.getThucThu();
                }

                Row thucThuRow = summary.createRow(summaryRow++);
                thucThuRow.createCell(0).setCellValue("Tổng Thực Thu:");
                Cell thucThuCell = thucThuRow.createCell(1);
                thucThuCell.setCellValue(tongThucThu);
                thucThuCell.setCellStyle(currencyStyle);

                summary.autoSizeColumn(0);
                summary.autoSizeColumn(1);

                // Sheet 2: Chi Tiết Hóa Đơn
                Sheet s1 = workbook.createSheet("Chi Tiết Hóa Đơn");
                String[] h1 = {"Mã HĐ", "Ngày Tạo", "Bàn", "Thu Ngân", "Tổng Tiền", "Giảm Giá", "Thực Thu"};
                createHeader(s1, headerStyle, h1);

                int r1 = 1;
                for (BaoCaoItem item : tblHoaDon.getItems()) {
                    Row row = s1.createRow(r1++);
                    row.createCell(0).setCellValue(item.getMaHD());
                    row.createCell(1).setCellValue(item.getNgayTao().format(formatter));
                    row.createCell(2).setCellValue(item.getTenBan());
                    row.createCell(3).setCellValue(item.getTenNhanVien());

                    Cell cellTongTien = row.createCell(4);
                    cellTongTien.setCellValue(item.getTongTien());
                    cellTongTien.setCellStyle(currencyStyle);

                    Cell cellGiamGia = row.createCell(5);
                    cellGiamGia.setCellValue(item.getGiamGia());
                    cellGiamGia.setCellStyle(currencyStyle);

                    Cell cellThucThu = row.createCell(6);
                    cellThucThu.setCellValue(item.getThucThu());
                    cellThucThu.setCellStyle(currencyStyle);
                }

                autoSizeColumns(s1, h1.length);

                try (FileOutputStream out = new FileOutputStream(file)) {
                    workbook.write(out);
                }
                new Alert(Alert.AlertType.INFORMATION,
                        "Xuất file thành công!\nFile bao gồm:\n- Tổng quan ngày " + LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) +
                                "\n- Chi tiết " + tblHoaDon.getItems().size() + " hóa đơn").showAndWait();
            } catch (Exception e) {
                e.printStackTrace();
                new Alert(Alert.AlertType.ERROR, "Lỗi: " + e.getMessage()).showAndWait();
            }
        }
    }

    @FXML
    public void handleXuatChamCongChiTiet() {
        LocalDate from = dpTuNgay.getValue();
        LocalDate to = dpDenNgay.getValue();
        if (from == null || to == null) return;

        List<ThongKeDAO.ChamCongDTO> rawData = dao.getChiTietChamCongFull(from, to);
        if (rawData.isEmpty()) {
            new Alert(Alert.AlertType.INFORMATION, "Không có dữ liệu chấm công.").showAndWait();
            return;
        }

        FileChooser chooser = new FileChooser();
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel File", "*.xlsx"));
        chooser.setInitialFileName("ChamCong_ChiTiet_" + LocalDate.now() + ".xlsx");
        File file = chooser.showSaveDialog(null);

        if (file != null) {
            try (Workbook workbook = new XSSFWorkbook()) {
                Map<String, List<ThongKeDAO.ChamCongDTO>> grouped = rawData.stream().collect(Collectors.groupingBy(d -> d.maNV));
                CellStyle headerStyle = createHeaderStyle(workbook);

                for (Map.Entry<String, List<ThongKeDAO.ChamCongDTO>> entry : grouped.entrySet()) {
                    Sheet sheet = workbook.createSheet(entry.getKey());
                    Row infoRow = sheet.createRow(0);
                    infoRow.createCell(0).setCellValue("NV: " + entry.getValue().get(0).tenNV);

                    String[] headers = {"Ngày", "Giờ Vào", "Giờ Ra", "Tổng Giờ", "Ghi Chú"};
                    Row headerRow = sheet.createRow(2);
                    for(int i=0; i<headers.length; i++) {
                        Cell c = headerRow.createCell(i);
                        c.setCellValue(headers[i]);
                        c.setCellStyle(headerStyle);
                    }

                    int r = 3;
                    for(ThongKeDAO.ChamCongDTO dto : entry.getValue()) {
                        Row row = sheet.createRow(r++);
                        row.createCell(0).setCellValue(dto.ngayLam.toString());
                        row.createCell(1).setCellValue(dto.gioVao != null ? dto.gioVao.toString() : "");
                        row.createCell(2).setCellValue(dto.gioRa != null ? dto.gioRa.toString() : "Chưa out");

                        double hours = 0;
                        if(dto.gioVao != null && dto.gioRa != null) {
                            hours = Duration.between(dto.gioVao.toLocalTime(), dto.gioRa.toLocalTime()).toMinutes() / 60.0;
                        }
                        row.createCell(3).setCellValue(Math.round(hours * 100.0) / 100.0);
                        row.createCell(4).setCellValue(dto.ghiChu);
                    }
                    autoSizeColumns(sheet, 5);
                }

                try (FileOutputStream out = new FileOutputStream(file)) {
                    workbook.write(out);
                }
                new Alert(Alert.AlertType.INFORMATION, "Xuất chấm công thành công!").showAndWait();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private CellStyle createHeaderStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setBold(true);
        style.setFont(font);
        return style;
    }

    private void createHeader(Sheet sheet, CellStyle style, String[] headers) {
        Row row = sheet.createRow(0);
        for (int i = 0; i < headers.length; i++) {
            Cell c = row.createCell(i);
            c.setCellValue(headers[i]);
            c.setCellStyle(style);
        }
    }

    private void autoSizeColumns(Sheet sheet, int count) {
        for (int i = 0; i < count; i++) sheet.autoSizeColumn(i);
    }
    public void setQuyen(String role) {
        this.currentUserRole = role; // Lưu lại quyền để dùng ở chỗ khác

        // Kiểm tra: Nếu là Thu ngân
        if ("COUNTER STAFF".equalsIgnoreCase(role) || "THU NGÂN".equalsIgnoreCase(role)) {

            // 1. KHÓA NGÀY VỀ HÔM NAY
            dpTuNgay.setValue(LocalDate.now());
            dpDenNgay.setValue(LocalDate.now());
            dpTuNgay.setDisable(true);
            dpDenNgay.setDisable(true);

            // 2. ẨN NÚT "PHÂN TÍCH" VÀ "XUẤT BẢNG CÔNG" (Nhưng GIỮ LẠI NÚT XUẤT EXCEL)
            if (btnXem != null) {
                btnXem.setVisible(false);
                btnXem.setManaged(false);
            }
            if (btnXuatCong != null) {
                btnXuatCong.setVisible(false);
                btnXuatCong.setManaged(false);
            }
            // Counter Staff được phép xuất Excel (chỉ hóa đơn ngày hiện tại)

            // 3. XÓA CÁC TAB KHÔNG CẦN (Chỉ giữ Tab 0: Dashboard & Tab 1: Hóa đơn)
            if (tabPaneBaoCao != null) {
                while (tabPaneBaoCao.getTabs().size() > 2) {
                    tabPaneBaoCao.getTabs().remove(2);
                }
                // Chuyển sang tab Hóa đơn mặc định
                tabPaneBaoCao.getSelectionModel().select(1);
            }

            // 4. ẨN THÔNG TIN NHẠY CẢM - Chi phí nhập hàng
            if (lblTongChiNhap != null) {
                lblTongChiNhap.setText("---");
                if (lblTongChiNhap.getParent() != null) {
                    lblTongChiNhap.getParent().setVisible(false);
                    lblTongChiNhap.getParent().setManaged(false);
                }
            }

            // 5. XÓA/ẨN CÁC BIỂU ĐỒ VÀ WIDGET KHÔNG CẦN
            if (chartDoanhThu != null) {
                chartDoanhThu.setVisible(false);
                chartDoanhThu.setManaged(false);
            }
            if (chartMonAn != null) {
                chartMonAn.setVisible(false);
                chartMonAn.setManaged(false);
            }
            if (chartGioCaoDiem != null) {
                chartGioCaoDiem.setVisible(false);
                chartGioCaoDiem.setManaged(false);
            }
            if (tblCanhBaoKho != null && tblCanhBaoKho.getParent() != null) {
                tblCanhBaoKho.getParent().setVisible(false);
                tblCanhBaoKho.getParent().setManaged(false);
            }
            if (listTopKhach != null && listTopKhach.getParent() != null) {
                listTopKhach.getParent().setVisible(false);
                listTopKhach.getParent().setManaged(false);
            }

            loadData();
        }
    }
}