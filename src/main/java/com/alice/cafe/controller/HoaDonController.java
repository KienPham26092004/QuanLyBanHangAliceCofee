package com.alice.cafe.controller;

import com.alice.cafe.dao.BanDAO;
import com.alice.cafe.dao.HoaDonDAO;
import com.alice.cafe.dao.KhachHangDAO;
import com.alice.cafe.model.*;
import com.alice.cafe.utils.PDFXuatHoaDon;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

public class HoaDonController implements Initializable {

    // --- FXML UI Components ---
    @FXML private DatePicker dpTuNgay;
    @FXML private DatePicker dpDenNgay;
    @FXML private TextField txtTimKiem;
    @FXML private Label lblTongDoanhThu;

    @FXML private TableView<HoaDon> tblHoaDon;
    @FXML private TableColumn<HoaDon, String> colMaHD;
    @FXML private TableColumn<HoaDon, String> colNgayTao;
    @FXML private TableColumn<HoaDon, String> colKhachHang;
    @FXML private TableColumn<HoaDon, String> colNhanVien;
    @FXML private TableColumn<HoaDon, Double> colTongTien;
    @FXML private TableColumn<HoaDon, String> colTrangThai;

    // Các nút cần kiểm soát quyền
    @FXML private Button btnThem;
    @FXML private Button btnSua;
    @FXML private Button btnXoa;
    @FXML private Button btnIn;
    @FXML private Button btnLamMoi;

    private final HoaDonDAO hoaDonDAO = new HoaDonDAO();
    private final KhachHangDAO khDAO = new KhachHangDAO();
    private final BanDAO banDAO = new BanDAO();
    private ObservableList<HoaDon> masterData = FXCollections.observableArrayList();
    private FilteredList<HoaDon> filteredData;

    // Biến lưu quyền hiện tại
    private String currentRole = "";

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        setupTableColumns();
        dpTuNgay.setValue(LocalDate.now().withDayOfMonth(1));
        dpDenNgay.setValue(LocalDate.now());

        // --- GỌI HÀM MỚI NÀY ĐỂ XỬ LÝ CẢ MÀU SẮC VÀ CLICK ---
        setupTableRows();

        loadData();

        txtTimKiem.textProperty().addListener((o, old, newV) -> filterData());
        dpTuNgay.valueProperty().addListener((o, old, newV) -> filterData());
        dpDenNgay.valueProperty().addListener((o, old, newV) -> filterData());
    }

    public void loadData() {
        masterData.setAll(hoaDonDAO.getAllHoaDon());
        filteredData = new FilteredList<>(masterData, p -> true);
        filterData();
        SortedList<HoaDon> sortedData = new SortedList<>(filteredData);
        sortedData.comparatorProperty().bind(tblHoaDon.comparatorProperty());
        tblHoaDon.setItems(sortedData);
    }

    // =========================================================================
    // LOGIC CHUYỂN CẢNH (NAVIGATION) - THAY ĐỔI LỚN Ở ĐÂY
    // =========================================================================

    @FXML
    public void handleThem() {
        try {
            // 1. Load View Nhập Đơn Hàng
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/alice/cafe/view/NhapDonHangView.fxml"));
            Parent nhapDonHangView = loader.load();
            NhapDonHangController ctrl = loader.getController();

            // 2. Tìm Container chính (Giả sử MainView dùng BorderPane)
            // Lấy Scene hiện tại -> Lấy Root (MainView)
            Scene currentScene = tblHoaDon.getScene();
            BorderPane mainLayout = (BorderPane) currentScene.getRoot();

            // 3. Setup đường về cho Controller con
            // Truyền: Layout chính, Node hiện tại (để quay về), và Controller này (để refresh data)
            ctrl.setNavigation(mainLayout, mainLayout.getCenter(), this);

            // 4. Chuyển cảnh: Thay thế nội dung Center bằng view mới
            mainLayout.setCenter(nhapDonHangView);

        } catch (IOException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Lỗi", "Không thể mở form nhập hàng: " + e.getMessage());
        } catch (ClassCastException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Lỗi Layout", "MainView không phải là BorderPane! Vui lòng kiểm tra lại code.");
        }
    }

    @FXML
    public void handleSua() {
        HoaDon selected = tblHoaDon.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "Chưa chọn", "Vui lòng chọn hóa đơn cần sửa!");
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/alice/cafe/view/NhapDonHangView.fxml"));
            Parent nhapDonHangView = loader.load();
            NhapDonHangController ctrl = loader.getController();

            // Lấy dữ liệu cũ
            List<GioHangItem> oldItems = hoaDonDAO.getChiTiet(selected.getMaHoaDon());
            String tenKhach = selected.getTenKhach();
            if (tenKhach != null && tenKhach.contains("(")) {
                tenKhach = tenKhach.substring(0, tenKhach.lastIndexOf("(")).trim();
            }

            // --- QUAN TRỌNG: Truyền dữ liệu vào form ---
            ctrl.setEditData(
                    selected.getMaHoaDon(), // Mã HĐ (để biết là đang sửa)
                    "", // SĐT (trong list hóa đơn k hiện sdt, nếu cần phải query thêm)
                    tenKhach,
                    selected.getTrangThai(),
                    oldItems,
                    selected.getMaBan(),
                    selected.getGiamGia(),
                    selected.getMaVoucher()
            );

            // Setup điều hướng giống nút Thêm
            Scene currentScene = tblHoaDon.getScene();
            BorderPane mainLayout = (BorderPane) currentScene.getRoot();
            ctrl.setNavigation(mainLayout, mainLayout.getCenter(), this);

            mainLayout.setCenter(nhapDonHangView);

        } catch (IOException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Lỗi", "Lỗi khi mở form sửa: " + e.getMessage());
        }
    }

    // =========================================================================
    // CÁC HÀM KHÁC (SETUP BẢNG, DOUBLE CLICK, XÓA, IN...) GIỮ NGUYÊN
    // =========================================================================

    private void setupTableColumns() {
        colMaHD.setCellValueFactory(new PropertyValueFactory<>("maHoaDon"));
        colKhachHang.setCellValueFactory(new PropertyValueFactory<>("tenKhach"));
        if(colNhanVien != null) colNhanVien.setCellValueFactory(new PropertyValueFactory<>("tenNhanVien"));
        colTrangThai.setCellValueFactory(new PropertyValueFactory<>("trangThai"));

        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        colNgayTao.setCellValueFactory(cell -> {
            if (cell.getValue().getNgayTao() != null) return new SimpleStringProperty(cell.getValue().getNgayTao().format(dtf));
            return new SimpleStringProperty("");
        });

        colTongTien.setCellValueFactory(new PropertyValueFactory<>("thucThu"));
        colTongTien.setCellFactory(tc -> new TableCell<HoaDon, Double>() {
            @Override protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) setText(null); else setText(String.format("%,.0f", item));
            }
        });

        tblHoaDon.setRowFactory(tv -> new TableRow<HoaDon>() {
            @Override protected void updateItem(HoaDon item, boolean empty) {
                super.updateItem(item, empty);
                if (item == null || empty) setStyle("");
                else {
                    if ("Hoàn thành".equalsIgnoreCase(item.getTrangThai())) setStyle("-fx-background-color: #d4edda; -fx-text-fill: #155724;");
                    else setStyle("-fx-background-color: #f8d7da; -fx-text-fill: #721c24;");
                }
            }
        });
    }

    private void showChiTietHoaDonDialog(HoaDon hd) {
        if (hd == null) return;

        List<GioHangItem> items = hoaDonDAO.getChiTiet(hd.getMaHoaDon());
        if (items.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Trống", "Hóa đơn này chưa có món!");
            return;
        }

        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Chi tiết hóa đơn " + hd.getMaHoaDon());
        dialog.setHeaderText("Ngày: " + hd.getNgayTao().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")) +
                " - Khách: " + hd.getTenKhach());

        TableView<GioHangItem> tblChiTiet = new TableView<>();
        tblChiTiet.setPrefHeight(350);

        // ============== CỘT ẢNH SẢN PHẨM ==============
        TableColumn<GioHangItem, Void> colAnh = new TableColumn<>("Ảnh");
        colAnh.setCellFactory(param -> new TableCell<>() {
            private final ImageView imageView = new ImageView();
            {
                imageView.setFitWidth(60);
                imageView.setFitHeight(60);
                imageView.setPreserveRatio(true);
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getTableRow() == null || getTableRow().getItem() == null) {
                    setGraphic(null);
                } else {
                    GioHangItem gioHangItem = getTableRow().getItem();
                    String imagePath = gioHangItem.getHinhAnh();

                    if (imagePath != null && !imagePath.isEmpty()) {
                        try {
                            File file = new File(imagePath);
                            if (file.exists()) {
                                Image image = new Image(file.toURI().toString());
                                imageView.setImage(image);
                            } else {
                                // Thử load từ resources nếu không tìm thấy file
                                Image image = new Image(getClass().getResourceAsStream(imagePath));
                                imageView.setImage(image);
                            }
                        } catch (Exception e) {
                            imageView.setImage(null); // Không hiển thị ảnh nếu lỗi
                        }
                    } else {
                        imageView.setImage(null);
                    }
                    setGraphic(imageView);
                }
            }
        });
        colAnh.setPrefWidth(80);

        // ============== CỘT TÊN MÓN (ĐÃ SỬA LỖI) ==============
        TableColumn<GioHangItem, String> colTen = new TableColumn<>("Tên món");
        colTen.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().getTenDayDu()) // Hiển thị đầy đủ Size + Topping
        );
        colTen.setPrefWidth(250);

        // ============== CỘT SỐ LƯỢNG ==============
        TableColumn<GioHangItem, Integer> colSL = new TableColumn<>("SL");
        colSL.setCellValueFactory(new PropertyValueFactory<>("soLuong"));
        colSL.setPrefWidth(50);

        // ============== CỘT ĐƠN GIÁ ==============
        TableColumn<GioHangItem, Double> colDonGia = new TableColumn<>("Đơn giá");
        colDonGia.setCellValueFactory(new PropertyValueFactory<>("donGia"));
        colDonGia.setCellFactory(tc -> new TableCell<GioHangItem, Double>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(String.format("%,.0f", item));
                }
            }
        });
        colDonGia.setPrefWidth(100);

        // ============== CỘT THÀNH TIỀN (ĐÃ SỬA LỖI) ==============
        TableColumn<GioHangItem, String> colTT = new TableColumn<>("Thành tiền");
        colTT.setCellValueFactory(cell ->
                new SimpleStringProperty(String.format("%,.0f", cell.getValue().getThanhTien()))
        );
        colTT.setPrefWidth(120);

        // ============== THÊM TẤT CẢ CÁC CỘT ==============
        tblChiTiet.getColumns().addAll(colAnh, colTen, colSL, colDonGia, colTT);
        tblChiTiet.setItems(FXCollections.observableArrayList(items));

        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.getDialogPane().setPrefWidth(650); // Tăng width để chứa cột ảnh

        dialog.getDialogPane().setContent(tblChiTiet);
        dialog.showAndWait();
    }

    private void filterData() {
        String key = txtTimKiem.getText().toLowerCase().trim();
        LocalDate start = dpTuNgay.getValue();
        LocalDate end = dpDenNgay.getValue();

        filteredData.setPredicate(hd -> {
            LocalDate date = hd.getNgayTao().toLocalDate();
            if (start != null && date.isBefore(start)) return false;
            if (end != null && date.isAfter(end)) return false;
            if (key.isEmpty()) return true;
            String ma = hd.getMaHoaDon() != null ? hd.getMaHoaDon().toLowerCase() : "";
            String ten = hd.getTenKhach() != null ? hd.getTenKhach().toLowerCase() : "";
            return ma.contains(key) || ten.contains(key);
        });
        tinhTongDoanhThu();
    }

    private void tinhTongDoanhThu() {
        double total = 0;
        for (HoaDon hd : tblHoaDon.getItems()) total += hd.getThucThu();
        lblTongDoanhThu.setText(String.format("%,.0f VNĐ", total));
    }

    @FXML
    public void handleXoa() {
        HoaDon selected = tblHoaDon.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "Chưa chọn", "Vui lòng chọn hóa đơn cần xóa!");
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Xác nhận xóa");
        alert.setHeaderText("Xóa hóa đơn " + selected.getMaHoaDon() + "?");

        // Logic kiểm tra: Nếu chưa hoàn thành thì hoàn kho (true), ngược lại thì không (false)
        boolean canHoanKho = !"Hoàn thành".equalsIgnoreCase(selected.getTrangThai());

        String msg = canHoanKho
                ? "Hóa đơn chưa hoàn thành -> Sẽ HOÀN LẠI NGUYÊN LIỆU vào kho."
                : "Hóa đơn đã hoàn thành -> KHÔNG hoàn lại nguyên liệu.";

        alert.setContentText(msg + "\nBạn chắc chắn chứ?");

        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            // [SỬA LẠI]: Truyền đủ 2 tham số vào đây
            if (hoaDonDAO.deleteHoaDon(selected.getMaHoaDon(), canHoanKho)) {
                showAlert(Alert.AlertType.INFORMATION, "Thành công", "Đã xóa hóa đơn!");
                loadData();
            } else {
                showAlert(Alert.AlertType.ERROR, "Lỗi", "Không thể xóa hóa đơn này.");
            }
        }
    }

    @FXML
    public void handleInHoaDon() {
        HoaDon selected = tblHoaDon.getSelectionModel().getSelectedItem();
        if (selected == null) { showAlert(Alert.AlertType.WARNING, "Chưa chọn", "Chọn hóa đơn để in!"); return; }

        List<GioHangItem> items = hoaDonDAO.getChiTiet(selected.getMaHoaDon());
        if (items.isEmpty()) { showAlert(Alert.AlertType.ERROR, "Lỗi", "Hóa đơn này không có món nào!"); return; }

        // 1. XỬ LÝ VỊ TRÍ (BÀN)
        String viTri = "Mang về";
        if (selected.getMaBan() != null && !selected.getMaBan().isEmpty()) {
            Ban b = banDAO.getBanByMa(selected.getMaBan());
            viTri = (b != null) ? b.getTenBan() : ("Bàn " + selected.getMaBan());
        }

        // 2. XỬ LÝ TÊN KHÁCH (Sửa lại đoạn này)
        String tenKhachIn = "";

        // Ưu tiên 1: Tìm tên trong bảng Khách hàng (để lấy tên mới nhất nếu khách đổi tên)
        if (selected.getSdtKhach() != null && !selected.getSdtKhach().isEmpty()) {
            KhachHang kh = khDAO.getBySDT(selected.getSdtKhach());
            if (kh != null) tenKhachIn = kh.getTenKhachHang();
        }

        // Ưu tiên 2: Nếu không có SĐT, lấy tên lưu cứng trong hóa đơn
        if (tenKhachIn.isEmpty()) {
            tenKhachIn = selected.getTenKhach();
        }

        // Ưu tiên 3: Nếu vẫn rỗng -> "Khách lẻ"
        if (tenKhachIn == null || tenKhachIn.trim().isEmpty()) {
            tenKhachIn = "Khách lẻ";
        }

        // TUYỆT ĐỐI KHÔNG gán tenKhachIn = "Mang về" ở đây nữa!

        // 3. GỌI PDF
        PDFXuatHoaDon pdf = new PDFXuatHoaDon();
        pdf.xuatHoaDon(
                selected.getMaHoaDon(),
                items,
                selected.getTongTien(),
                selected.getGiamGia(),
                "Tiền mặt/CK",
                tenKhachIn,  // Truyền tên khách thật
                viTri,       // Truyền vị trí (Bàn... hoặc Mang về)
                true
        );
    }

    @FXML
    public void handleLamMoi() {
        txtTimKiem.clear();

        // Nếu là ORDER STAFF, luôn set về ngày hôm nay
        if ("ORDER STAFF".equalsIgnoreCase(currentRole) || "NHÂN VIÊN ORDER".equalsIgnoreCase(currentRole)) {
            dpTuNgay.setValue(LocalDate.now());
            dpDenNgay.setValue(LocalDate.now());
        } else {
            // Các quyền khác thì set về đầu tháng
            dpTuNgay.setValue(LocalDate.now().withDayOfMonth(1));
            dpDenNgay.setValue(LocalDate.now());
        }

        loadData();
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title); alert.setHeaderText(null); alert.setContentText(content);
        alert.showAndWait();
    }

    private void setupTableRows() {
        tblHoaDon.setRowFactory(tv -> {
            TableRow<HoaDon> row = new TableRow<>() {
                @Override
                protected void updateItem(HoaDon item, boolean empty) {
                    super.updateItem(item, empty);
                    updateStyle(this); // Gọi hàm tô màu mỗi khi dữ liệu thay đổi
                }
            };

            // 1. Bắt sự kiện khi chọn dòng (Click chuột) để đổi màu lại ngay lập tức
            row.selectedProperty().addListener((obs, wasSelected, isNowSelected) -> {
                updateStyle(row);
            });

            // 2. Bắt sự kiện Double Click để xem chi tiết
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && (!row.isEmpty())) {
                    showChiTietHoaDonDialog(row.getItem());
                }
            });

            return row;
        });
    }

    // Hàm phụ trợ để xử lý logic màu sắc
    private void updateStyle(TableRow<HoaDon> row) {
        HoaDon item = row.getItem();

        if (item == null || row.isEmpty()) {
            row.setStyle(""); // Nếu dòng trống thì reset style
        } else {
            // Màu nền mặc định
            String color = "Hoàn thành".equalsIgnoreCase(item.getTrangThai())
                    ? "#d4edda"  // Xanh lá nhạt (Hoàn thành)
                    : "#f8d7da"; // Đỏ nhạt (Chưa hoàn thành)

            if (row.isSelected()) {
                row.setStyle("-fx-background-color: #aed6f1; -fx-text-fill: black; -fx-font-weight: bold;");
            } else {
                row.setStyle("-fx-background-color: " + color + "; -fx-text-fill: black;");
            }
        }
    }

    // =========================================================================
    // HÀM PHÂN QUYỀN - QUAN TRỌNG
    // =========================================================================
    public void setQuyen(String role) {
        this.currentRole = role;

        // Nếu là Order Staff (Phục vụ)
        if ("ORDER STAFF".equalsIgnoreCase(role) || "NHÂN VIÊN ORDER".equalsIgnoreCase(role) || "PHỤC VỤ".equalsIgnoreCase(role)) {

            // 1. ẨN CÁC NÚT KHÔNG CẦN THIẾT
            if (btnSua != null) {
                btnSua.setVisible(false);
                btnSua.setManaged(false);
            }

            if (btnXoa != null) {
                btnXoa.setVisible(false);
                btnXoa.setManaged(false);
            }

            if (btnIn != null) {
                btnIn.setVisible(false);
                btnIn.setManaged(false);
            }

            // 2. GIỮ LẠI NÚT TẠO HÓA ĐƠN VÀ LÀM MỚI
            if (btnThem != null) {
                btnThem.setVisible(true);
                btnThem.setManaged(true);
            }

            if (btnLamMoi != null) {
                btnLamMoi.setVisible(true);
                btnLamMoi.setManaged(true);
            }

            // 3. KHÓA DATEPICKER - CHỈ CHO XEM NGÀY HÔM NAY
            if (dpTuNgay != null) {
                dpTuNgay.setValue(LocalDate.now());
                dpTuNgay.setDisable(true); // Không cho thay đổi
            }

            if (dpDenNgay != null) {
                dpDenNgay.setValue(LocalDate.now());
                dpDenNgay.setDisable(true); // Không cho thay đổi
            }

            // 4. KHÓA MENU CHUỘT PHẢI (Context Menu) nếu có
            if (tblHoaDon.getContextMenu() != null) {
                for (MenuItem item : tblHoaDon.getContextMenu().getItems()) {
                    String text = item.getText().toLowerCase();
                    // Nếu menu có chữ "Xóa" hoặc "Sửa" -> Khóa lại
                    if (text.contains("xóa") || text.contains("sửa") || text.contains("edit") || text.contains("delete")) {
                        item.setVisible(false); // Ẩn luôn cho gọn
                    }
                }
            }

            // 5. TỰ ĐỘNG LỌC DỮ LIỆU NGÀY HÔM NAY
            loadData(); // Load lại data để filter theo ngày mới

        } else {
            // Các quyền khác (MANAGER, COUNTER STAFF...) thì hiện tất cả
            if (btnSua != null) {
                btnSua.setVisible(true);
                btnSua.setManaged(true);
            }

            if (btnXoa != null) {
                btnXoa.setVisible(true);
                btnXoa.setManaged(true);
            }

            if (btnIn != null) {
                btnIn.setVisible(true);
                btnIn.setManaged(true);
            }

            if (dpTuNgay != null) {
                dpTuNgay.setDisable(false);
            }

            if (dpDenNgay != null) {
                dpDenNgay.setDisable(false);
            }
        }
    }
}