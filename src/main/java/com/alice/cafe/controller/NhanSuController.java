package com.alice.cafe.controller;

import com.alice.cafe.dao.NhanVienDAO;
import com.alice.cafe.model.NhanVien;
import com.github.sarxos.webcam.Webcam;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.scene.control.ProgressBar;
import javax.imageio.ImageIO;
import java.awt.Dimension;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.net.URL;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.concurrent.atomic.AtomicBoolean;

public class NhanSuController implements Initializable {

    // =========================================================================
    // FXML FIELDS
    // =========================================================================
    @FXML private VBox vboxNhapLieu;
    @FXML private SplitPane mainSplitPane;
    @FXML private AnchorPane paneNhapLieu;

    // Nút CRUD
    @FXML private Button btnThem;
    @FXML private Button btnSua;
    @FXML private Button btnXoa;
    @FXML private Button btnMoi;

    // Ô nhập liệu
    @FXML private TextField txtMaNV;
    @FXML private TextField txtHoTen;
    @FXML private TextField txtTaiKhoan;
    @FXML private PasswordField txtMatKhau;
    @FXML private TextField txtMatKhauHien;
    @FXML private CheckBox cbHienMatKhau;
    @FXML private ComboBox<String> cbChucVu;
    @FXML private ComboBox<String> cbGioiTinh;
    @FXML private DatePicker dpNgaySinh;
    @FXML private TextField txtSoDienThoai;

    // Khuôn mặt
    @FXML private ImageView imgKhuonMat;
    @FXML private Label lblTrangThaiKM;
    @FXML private Label lblSoAnh;
    @FXML private Button btnThuThapKhuonMat;
    @FXML private Button btnXoaKhuonMat;

    // Bảng nhân viên
    @FXML private TableView<NhanVien> tblNhanVien;
    @FXML private TableColumn<NhanVien, String> colMaNV;
    @FXML private TableColumn<NhanVien, String> colHoTen;
    @FXML private TableColumn<NhanVien, String> colGioiTinh;
    @FXML private TableColumn<NhanVien, String> colSDT;
    @FXML private TableColumn<NhanVien, String> colNgaySinh;
    @FXML private TableColumn<NhanVien, String> colTaiKhoan;
    @FXML private TableColumn<NhanVien, String> colChucVu;
    @FXML private TableColumn<NhanVien, String> colKhuonMat;

    // Tìm kiếm
    @FXML private TextField txtTimKiem;
    @FXML private HBox hboxTimKiem;
    @FXML private Button btnTimKiem;

    // =========================================================================
    // DATA & STATE
    // =========================================================================
    private final NhanVienDAO nvDAO = new NhanVienDAO();
    private ObservableList<NhanVien> listNV = FXCollections.observableArrayList();
    private ObservableList<NhanVien> allNV = FXCollections.observableArrayList();

    private String chucVuHienTai = "";
    private String maNhanVienHienTai = "";

    // Thư mục lưu ảnh khuôn mặt
    private static final String FACE_DIR = "D:/DoAnTotNghiep/face_data";
    private static final String FACE_DATA_DIR = "D:/DoAnTotNghiep/face_data";
    private static final int MIN_ANH = 20;

    private final String REGEX_NAME = "^[\\p{L} ]+$";

    // =========================================================================
    // INITIALIZE
    // =========================================================================
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupTable();

        cbChucVu.setItems(FXCollections.observableArrayList(
                "COUNTER STAFF", "MANAGER", "BARTENDER", "ORDER STAFF"));
        cbChucVu.getSelectionModel().selectFirst();

        if (cbGioiTinh != null) {
            cbGioiTinh.setItems(FXCollections.observableArrayList("Nam", "Nữ", "Khác"));
            cbGioiTinh.getSelectionModel().select("Nam");
        }

        if (txtMaNV != null) txtMaNV.setDisable(true);

        // Ẩn/Hiện mật khẩu
        if (cbHienMatKhau != null && txtMatKhauHien != null && txtMatKhau != null) {
            txtMatKhauHien.visibleProperty().bind(cbHienMatKhau.selectedProperty());
            txtMatKhauHien.managedProperty().bind(cbHienMatKhau.selectedProperty());
            txtMatKhau.visibleProperty().bind(cbHienMatKhau.selectedProperty().not());
            txtMatKhau.managedProperty().bind(cbHienMatKhau.selectedProperty().not());
            txtMatKhauHien.textProperty().bindBidirectional(txtMatKhau.textProperty());
        }

        loadData();

        // Click vào bảng → đổ dữ liệu lên form
        tblNhanVien.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) fillFormFromNV(newVal);
        });
    }

    public void setQuyen(String role, String maNhanVien) {
        this.chucVuHienTai = role;
        this.maNhanVienHienTai = maNhanVien;

        boolean isManager = "MANAGER".equalsIgnoreCase(role) || "ADMIN".equalsIgnoreCase(role);

        if (!isManager) {
            if (mainSplitPane != null && paneNhapLieu != null)
                mainSplitPane.getItems().remove(paneNhapLieu);
            anNode(btnTimKiem);
            if (hboxTimKiem != null) { hboxTimKiem.setVisible(false); hboxTimKiem.setManaged(false); }
            anNode(btnThem); anNode(btnSua); anNode(btnXoa); anNode(btnMoi);
        } else {
            hienNode(vboxNhapLieu);
            hienNode(btnThem); hienNode(btnSua); hienNode(btnXoa); hienNode(btnMoi);
            hienNode(btnTimKiem);
            if (hboxTimKiem != null) { hboxTimKiem.setVisible(true); hboxTimKiem.setManaged(true); }
        }
        loadData();
    }

    // =========================================================================
    // LOAD DATA
    // =========================================================================
    private void loadData() {
        List<NhanVien> ds = nvDAO.getAllNhanVien();
        boolean isManager = "MANAGER".equalsIgnoreCase(chucVuHienTai)
                || "ADMIN".equalsIgnoreCase(chucVuHienTai);

        if (!isManager && maNhanVienHienTai != null && !maNhanVienHienTai.isEmpty()) {
            ds.removeIf(nv -> !nv.getMaNhanVien().equals(maNhanVienHienTai));
        }

        listNV.setAll(ds);
        allNV = FXCollections.observableArrayList(listNV);
        tblNhanVien.refresh();
    }

    // =========================================================================
    // SETUP TABLE
    // =========================================================================
    private void setupTable() {
        colMaNV.setCellValueFactory(new PropertyValueFactory<>("maNhanVien"));
        colHoTen.setCellValueFactory(new PropertyValueFactory<>("hoTen"));
        colTaiKhoan.setCellValueFactory(new PropertyValueFactory<>("tenDangNhap"));
        colChucVu.setCellValueFactory(new PropertyValueFactory<>("chucVu"));

        if (colGioiTinh != null) colGioiTinh.setCellValueFactory(new PropertyValueFactory<>("gioiTinh"));
        if (colSDT != null) colSDT.setCellValueFactory(new PropertyValueFactory<>("soDienThoai"));
        if (colNgaySinh != null) {
            colNgaySinh.setCellValueFactory(cell -> {
                java.time.LocalDate d = cell.getValue().getNgaySinh();
                return new SimpleStringProperty(
                        d != null ? d.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")) : "");
            });
        }

        // Cột trạng thái khuôn mặt: đếm số ảnh trong thư mục face_data/<maNV>/
        if (colKhuonMat != null) {
            colKhuonMat.setCellValueFactory(cell -> {
                String maNV = cell.getValue().getMaNhanVien();
                int soAnh = demSoAnh(maNV);
                String text = soAnh > 0 ? "✔ " + soAnh + " ảnh" : "✘ Chưa có";
                return new SimpleStringProperty(text);
            });
            // Tô màu cell
            colKhuonMat.setCellFactory(col -> new TableCell<NhanVien, String>() {
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                        setStyle("");
                    } else {
                        setText(item);
                        if (item.startsWith("✔")) setStyle("-fx-text-fill: #27ae60; -fx-font-weight: bold;");
                        else setStyle("-fx-text-fill: #e74c3c;");
                    }
                }
            });
        }

        tblNhanVien.setItems(listNV);
    }

    // =========================================================================
    // FILL FORM
    // =========================================================================
    private void fillFormFromNV(NhanVien nv) {
        if (txtMaNV != null) txtMaNV.setText(nv.getMaNhanVien());
        if (txtHoTen != null) txtHoTen.setText(nv.getHoTen());
        if (txtTaiKhoan != null) txtTaiKhoan.setText(nv.getTenDangNhap());
        if (txtMatKhau != null) txtMatKhau.setText(nv.getMatKhau());
        if (cbChucVu != null) cbChucVu.setValue(nv.getChucVu());
        if (cbGioiTinh != null) cbGioiTinh.setValue(nv.getGioiTinh() != null ? nv.getGioiTinh() : "Nam");
        if (txtSoDienThoai != null) txtSoDienThoai.setText(nv.getSoDienThoai() != null ? nv.getSoDienThoai() : "");
        if (dpNgaySinh != null) dpNgaySinh.setValue(nv.getNgaySinh());

        // Cập nhật khu vực khuôn mặt
        capNhatHienThiKhuonMat(nv.getMaNhanVien());
    }

    // =========================================================================
    // KHUÔN MẶT - CẬP NHẬT HIỂN THỊ
    // =========================================================================
    private void capNhatHienThiKhuonMat(String maNV) {
        int soAnh = demSoAnh(maNV);
        if (lblSoAnh != null) lblSoAnh.setText("Số ảnh đã thu: " + soAnh);

        File faceDir = new File(FACE_DIR + "/" + maNV);
        File[] files = faceDir.listFiles((d, n) -> n.toLowerCase().endsWith(".jpg") || n.toLowerCase().endsWith(".png"));

        if (files != null && files.length > 0) {
            // Hiển thị ảnh mới nhất
            java.util.Arrays.sort(files, java.util.Comparator.comparingLong(File::lastModified).reversed());
            if (imgKhuonMat != null) imgKhuonMat.setImage(new Image(files[0].toURI().toString()));
            if (lblTrangThaiKM != null) {
                lblTrangThaiKM.setText(soAnh >= MIN_ANH ? "✔ Đủ dữ liệu" : "⚠ Cần thêm " + (MIN_ANH - soAnh) + " ảnh");
                lblTrangThaiKM.setTextFill(soAnh >= MIN_ANH ? Color.GREEN : Color.ORANGE);
            }
        } else {
            if (imgKhuonMat != null) imgKhuonMat.setImage(null);
            if (lblTrangThaiKM != null) {
                lblTrangThaiKM.setText("Chưa có dữ liệu");
                lblTrangThaiKM.setTextFill(Color.GRAY);
            }
        }
    }

    private int demSoAnh(String maNV) {
        if (maNV == null || maNV.isEmpty()) return 0;
        File dir = new File(FACE_DIR + "/" + maNV);
        if (!dir.exists()) return 0;
        File[] files = dir.listFiles((d, n) -> n.toLowerCase().endsWith(".jpg") || n.toLowerCase().endsWith(".png"));
        return files != null ? files.length : 0;
    }

    // =========================================================================
    // XỬ LÝ THU THẬP KHUÔN MẶT
    // =========================================================================
    @FXML
    public void handleThuThapKhuonMat() {
        NhanVien selected = tblNhanVien.getSelectionModel().getSelectedItem();
        if (selected == null) {
            // Kiểm tra xem form đã có tên chưa (nếu chưa lưu NV)
            if (txtMaNV == null || txtMaNV.getText().trim().isEmpty()) {
                showAlert("Lỗi", "Vui lòng chọn nhân viên từ bảng trước khi thu thập khuôn mặt!\n\n" +
                        "Hướng dẫn: Thêm nhân viên trước, sau đó chọn nhân viên từ danh sách rồi bấm thu thập.");
                return;
            }
        }

        String maNV = selected != null ? selected.getMaNhanVien() : txtMaNV.getText().trim();
        String hoTen = selected != null ? selected.getHoTen() : txtHoTen.getText().trim();

        batDauThuThapKhuonMat(maNV, hoTen);
    }

    /**
     * Mở cửa sổ webcam để chụp nhiều ảnh khuôn mặt.
     * Các ảnh được lưu vào: face_data/<maNV>/face_<timestamp>.jpg
     * Python script sẽ dùng thư mục này để huấn luyện model nhận diện.
     */
    private void batDauThuThapKhuonMat(String maNV, String hoTen) {
        Webcam webcam = Webcam.getDefault();
        if (webcam == null) {
            showAlert("Lỗi", "Không tìm thấy Webcam!");
            return;
        }

        // Tạo thư mục lưu ảnh
        File saveDir = new File(FACE_DIR + "/" + maNV);
        if (!saveDir.exists()) saveDir.mkdirs();

        webcam.setViewSize(new Dimension(640, 480));
        webcam.open();

        // ===== DANH SÁCH HƯỚNG DẪN TỪNG ẢNH =====
        String[] HUONG_DAN = {
                "1. Nhìn THẲNG vào camera",
                "2. Nghiêng mặt sang TRÁI nhẹ",
                "3. Nghiêng mặt sang PHẢI nhẹ",
                "4. Nghiêng mặt sang TRÁI nhiều",
                "5. Nghiêng mặt sang PHẢI nhiều",
                "6. Ngẩng mặt lên TRÊN nhẹ",
                "7. Cúi mặt xuống DƯỚI nhẹ",
                "8. Ngẩng mặt lên TRÊN nhiều",
                "9. Cúi mặt xuống DƯỚI nhiều",
                "10. Xoay mặt trái - nhìn CHẾCH lên",
                "11. Xoay mặt phải - nhìn CHẾCH lên",
                "12. Xoay mặt trái - nhìn CHẾCH xuống",
                "13. Xoay mặt phải - nhìn CHẾCH xuống",
                "14. Nhìn thẳng - CƯỜI tươi",
                "15. Nhìn thẳng - MẶT NGHIÊM",
                "16. Nhìn thẳng - ÁNH SÁNG YẾU",
                "17. Nhìn thẳng - ÁNH SÁNG MẠNH",
                "18. Nghiêng trái - MẮT NHÌN THẲNG",
                "19. Nghiêng phải - MẮT NHÌN THẲNG",
                "20. Nhìn THẲNG - Tư thế tự nhiên"
        };
        final int TONG_ANH = HUONG_DAN.length; // = 20

        // Đếm ảnh hiện có để tiếp tục từ vị trí đúng
        final int[] viTriHienTai = { Math.min(demSoAnh(maNV), TONG_ANH - 1) };

        // ===== SETUP UI =====
        Stage window = new Stage();
        window.initModality(Modality.APPLICATION_MODAL);
        window.setTitle("Thu thập khuôn mặt - " + hoTen + " (" + maNV + ")");

        // Camera + overlay text hướng dẫn
        ImageView imgView = new ImageView();
        imgView.setFitWidth(500);
        imgView.setFitHeight(375);
        imgView.setPreserveRatio(false);

        // Label hướng dẫn hiển thị đè lên camera
        Label lblHuongDanCamera = new Label(HUONG_DAN[viTriHienTai[0]]);
        lblHuongDanCamera.setStyle(
                "-fx-font-size: 18px; -fx-font-weight: bold; " +
                        "-fx-text-fill: white; " +
                        "-fx-background-color: rgba(0,0,0,0.55); " +
                        "-fx-padding: 8 16 8 16; " +
                        "-fx-background-radius: 6;"
        );

        // Label flash
        Label lblFlash = new Label("✔ ĐÃ CHỤP!");
        lblFlash.setStyle("-fx-font-size: 36px; -fx-font-weight: bold; -fx-text-fill: #2ecc71;");
        lblFlash.setVisible(false);

        StackPane cameraPane = new StackPane();
        cameraPane.getChildren().addAll(imgView, lblHuongDanCamera, lblFlash);
        StackPane.setAlignment(lblHuongDanCamera, Pos.BOTTOM_CENTER);
        StackPane.setAlignment(lblFlash, Pos.CENTER);

        // Thông tin bên dưới camera
        Label lblTieuDe = new Label("Thu thập khuôn mặt: " + hoTen);
        lblTieuDe.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        Label lblCount = new Label();
        lblCount.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #27ae60;");
        capNhatLabelCount(lblCount, demSoAnh(maNV), TONG_ANH);

        // Progress bar
        javafx.scene.control.ProgressBar progressBar = new javafx.scene.control.ProgressBar();
        progressBar.setPrefWidth(500);
        progressBar.setProgress((double) demSoAnh(maNV) / TONG_ANH);
        progressBar.setStyle("-fx-accent: #27ae60;");

        // Nút chụp và hoàn tất
        Button btnChup = new Button("📷  CHỤP ẢNH");
        btnChup.setStyle(
                "-fx-background-color: #27ae60; -fx-text-fill: white; " +
                        "-fx-font-size: 15px; -fx-font-weight: bold; " +
                        "-fx-padding: 12 30 12 30; -fx-cursor: hand; -fx-background-radius: 6;"
        );
        btnChup.setPrefWidth(200);

        Button btnDong = new Button("✅  Hoàn tất");
        btnDong.setStyle(
                "-fx-background-color: #3498db; -fx-text-fill: white; " +
                        "-fx-font-size: 13px; -fx-padding: 10 20 10 20; -fx-cursor: hand; -fx-background-radius: 6;"
        );

        HBox btnBox = new HBox(15, btnChup, btnDong);
        btnBox.setAlignment(Pos.CENTER);

        VBox layout = new VBox(10,
                lblTieuDe,
                cameraPane,
                progressBar,
                lblCount,
                btnBox
        );
        layout.setAlignment(Pos.CENTER);
        layout.setStyle("-fx-padding: 15; -fx-background-color: #f8f9fa;");

        Scene scene = new Scene(layout, 540, 580);
        window.setScene(scene);
        window.show();

        // ===== LUỒNG CAMERA =====
        AtomicBoolean isRunning = new AtomicBoolean(true);
        final BufferedImage[] currentFrame = {null};

        new Thread(() -> {
            try {
                while (isRunning.get()) {
                    BufferedImage frame = webcam.getImage();
                    if (frame != null) {
                        currentFrame[0] = frame;
                        Image fxImg = bufferedToFX(frame);
                        Platform.runLater(() -> imgView.setImage(fxImg));
                    }
                    Thread.sleep(30);
                }
            } catch (Exception e) {
                e.printStackTrace();
            } finally {
                if (webcam != null && webcam.isOpen()) webcam.close();
            }
        }).start();

        // ===== NÚT CHỤP =====
        btnChup.setOnAction(e -> {
            if (currentFrame[0] == null) return;

            int soAnhHienTai = demSoAnh(maNV);
            if (soAnhHienTai >= TONG_ANH) {
                showAlert("Thông báo", "Đã chụp đủ " + TONG_ANH + " ảnh!\nBấm Hoàn tất để lưu.");
                return;
            }

            new Thread(() -> {
                try {
                    // Tên file theo thứ tự + hướng dẫn
                    String tenHuongDan = HUONG_DAN[soAnhHienTai]
                            .replaceAll("[^a-zA-Z0-9]", "_")
                            .toLowerCase();
                    String fileName = String.format("face_%02d_%s_%d.jpg",
                            soAnhHienTai + 1, tenHuongDan, System.currentTimeMillis());
                    File fileAnh = new File(saveDir, fileName);
                    ImageIO.write(currentFrame[0], "jpg", fileAnh);

                    int newCount = demSoAnh(maNV);
                    int nextIndex = Math.min(newCount, TONG_ANH - 1);

                    Platform.runLater(() -> {
                        // Hiệu ứng flash
                        lblFlash.setVisible(true);
                        new Thread(() -> {
                            try { Thread.sleep(400); } catch (Exception ex) {}
                            Platform.runLater(() -> lblFlash.setVisible(false));
                        }).start();

                        // Cập nhật label hướng dẫn tiếp theo
                        if (newCount < TONG_ANH) {
                            lblHuongDanCamera.setText(HUONG_DAN[nextIndex]);
                        } else {
                            lblHuongDanCamera.setText("✔ Đã chụp đủ " + TONG_ANH + " ảnh!");
                            lblHuongDanCamera.setStyle(
                                    "-fx-font-size: 18px; -fx-font-weight: bold; " +
                                            "-fx-text-fill: white; " +
                                            "-fx-background-color: rgba(39,174,96,0.8); " +
                                            "-fx-padding: 8 16 8 16; -fx-background-radius: 6;");
                            btnChup.setDisable(true);
                        }

                        // Cập nhật progress và count
                        capNhatLabelCount(lblCount, newCount, TONG_ANH);
                        progressBar.setProgress((double) newCount / TONG_ANH);
                    });

                } catch (Exception ex) {
                    ex.printStackTrace();
                    Platform.runLater(() -> showAlert("Lỗi", "Không thể lưu ảnh: " + ex.getMessage()));
                }
            }).start();
        });

        // ===== NÚT HOÀN TẤT =====
        btnDong.setOnAction(e -> {
            int soAnh = demSoAnh(maNV);
            if (soAnh < MIN_ANH) {
                Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                confirm.setTitle("Xác nhận");
                confirm.setHeaderText("Chưa đủ " + MIN_ANH + " ảnh (hiện có " + soAnh + ")");
                confirm.setContentText("Bạn có muốn kết thúc không? Có thể bổ sung sau.");
                Optional<ButtonType> r = confirm.showAndWait();
                if (r.isEmpty() || r.get() != ButtonType.OK) return;
            }
            isRunning.set(false);
            window.close();

            // Lưu đường dẫn vào DB
            String duongDan = new File(FACE_DATA_DIR + "/" + maNV).getAbsolutePath();
            nvDAO.updateDuLieuKhuonMat(maNV, duongDan);

            Platform.runLater(() -> capNhatHienThiKhuonMat(maNV));
            tblNhanVien.refresh();
            showAlert("Hoàn tất",
                    "Đã lưu " + demSoAnh(maNV) + " ảnh khuôn mặt cho " + hoTen + ".\n" +
                            "Đường dẫn đã lưu vào CSDL.");
        });

        window.setOnCloseRequest(e -> isRunning.set(false));
    }

    /** Hàm phụ: cập nhật label đếm ảnh */
    private void capNhatLabelCount(Label lbl, int soAnh, int tongAnh) {
        if (soAnh >= tongAnh) {
            lbl.setText("✔ Đã chụp đủ " + tongAnh + "/" + tongAnh + " ảnh - Có thể hoàn tất!");
            lbl.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #27ae60;");
        } else {
            lbl.setText("Đã chụp: " + soAnh + "/" + tongAnh + " ảnh  •  Còn lại: " + (tongAnh - soAnh));
            lbl.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #e67e22;");
        }
    }

    @FXML
    public void handleXoaKhuonMat() {
        NhanVien selected = tblNhanVien.getSelectionModel().getSelectedItem();
        if (selected == null) { showAlert("Lỗi", "Vui lòng chọn nhân viên!"); return; }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Xác nhận xóa");
        confirm.setHeaderText("Xóa toàn bộ ảnh khuôn mặt của: " + selected.getHoTen() + "?");
        confirm.setContentText("Nhân viên sẽ không thể chấm công bằng khuôn mặt cho đến khi thu thập lại.");
        Optional<ButtonType> result = confirm.showAndWait();

        if (result.isPresent() && result.get() == ButtonType.OK) {
            File dir = new File(FACE_DIR + "/" + selected.getMaNhanVien());
            xoaThuMuc(dir);
            capNhatHienThiKhuonMat(selected.getMaNhanVien());
            tblNhanVien.refresh();
            showAlert("Thành công", "Đã xóa dữ liệu khuôn mặt của " + selected.getHoTen());
        }
    }

    private void xoaThuMuc(File dir) {
        if (dir.exists()) {
            File[] files = dir.listFiles();
            if (files != null) for (File f : files) f.delete();
            dir.delete();
        }
    }

    // =========================================================================
    // CRUD NHÂN VIÊN
    // =========================================================================
    @FXML
    public void handleThem() {
        if (validateInput()) return;

        NhanVien nv = new NhanVien();
        nv.setHoTen(txtHoTen.getText().trim());
        nv.setTenDangNhap(txtTaiKhoan.getText().trim());
        nv.setMatKhau(txtMatKhau.getText().trim());
        nv.setChucVu(cbChucVu.getValue());
        nv.setGioiTinh(cbGioiTinh.getValue());
        nv.setNgaySinh(dpNgaySinh.getValue());
        nv.setSoDienThoai(txtSoDienThoai.getText().trim());

        if (nvDAO.insertNhanVien(nv)) {
            showAlert("Thành công", "Đã thêm nhân viên mới!");
            clearInput();
            loadData();
        } else {
            showAlert("Lỗi", "Không thể thêm (Có thể trùng Tên đăng nhập)!");
        }
    }

    @FXML
    public void handleSua() {
        if (txtMaNV.getText().isEmpty()) {
            showAlert("Lỗi", "Vui lòng chọn nhân viên cần sửa từ bảng!");
            return;
        }
        if (validateInput()) return;

        NhanVien nv = new NhanVien();
        nv.setMaNhanVien(txtMaNV.getText().trim());
        nv.setHoTen(txtHoTen.getText().trim());
        nv.setTenDangNhap(txtTaiKhoan.getText().trim());
        if (!txtMatKhau.getText().trim().isEmpty())
            nv.setMatKhau(txtMatKhau.getText().trim());
        nv.setChucVu(cbChucVu.getValue());
        nv.setGioiTinh(cbGioiTinh.getValue());
        nv.setNgaySinh(dpNgaySinh.getValue());
        nv.setSoDienThoai(txtSoDienThoai.getText().trim());

        if (nvDAO.updateNhanVien(nv)) {
            showAlert("Thành công", "Đã cập nhật nhân viên!");
            clearInput();
            loadData();
        } else {
            showAlert("Lỗi", "Không thể cập nhật!");
        }
    }

    @FXML
    public void handleXoa() {
        NhanVien selected = tblNhanVien.getSelectionModel().getSelectedItem();
        if (selected == null) { showAlert("Lỗi", "Vui lòng chọn nhân viên!"); return; }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Xác nhận");
        confirm.setHeaderText("Xóa nhân viên: " + selected.getHoTen() + "?");
        confirm.setContentText("Hành động này sẽ ẩn nhân viên khỏi hệ thống.");
        Optional<ButtonType> result = confirm.showAndWait();

        if (result.isPresent() && result.get() == ButtonType.OK) {
            if (nvDAO.deleteNhanVien(selected.getMaNhanVien())) {
                showAlert("Thành công", "Đã xóa nhân viên!");
                clearInput();
                loadData();
            } else {
                showAlert("Lỗi", "Không thể xóa!");
            }
        }
    }

    @FXML
    public void handleMoi() { clearInput(); }

    @FXML
    public void handleTimKiem() {
        if (txtTimKiem == null) return;
        String kw = txtTimKiem.getText().trim().toLowerCase();
        if (kw.isEmpty()) { listNV.setAll(allNV); return; }
        listNV.setAll(allNV.stream()
                .filter(nv -> nv.getMaNhanVien().toLowerCase().contains(kw)
                        || nv.getHoTen().toLowerCase().contains(kw)
                        || (nv.getChucVu() != null && nv.getChucVu().toLowerCase().contains(kw)))
                .collect(java.util.stream.Collectors.toCollection(FXCollections::observableArrayList)));
    }

    // =========================================================================
    // HELPER
    // =========================================================================
    private void clearInput() {
        if (txtMaNV != null) txtMaNV.clear();
        if (txtHoTen != null) txtHoTen.clear();
        if (txtTaiKhoan != null) txtTaiKhoan.clear();
        if (txtMatKhau != null) txtMatKhau.clear();
        if (txtMatKhauHien != null) txtMatKhauHien.clear();
        if (cbHienMatKhau != null) cbHienMatKhau.setSelected(false);
        if (cbChucVu != null) cbChucVu.getSelectionModel().selectFirst();
        if (cbGioiTinh != null) cbGioiTinh.setValue("Nam");
        if (dpNgaySinh != null) dpNgaySinh.setValue(null);
        if (txtSoDienThoai != null) txtSoDienThoai.clear();
        if (imgKhuonMat != null) imgKhuonMat.setImage(null);
        if (lblTrangThaiKM != null) { lblTrangThaiKM.setText("Chưa có dữ liệu"); lblTrangThaiKM.setTextFill(Color.GRAY); }
        if (lblSoAnh != null) lblSoAnh.setText("Số ảnh đã thu: 0");
        tblNhanVien.getSelectionModel().clearSelection();
    }

    private boolean validateInput() {
        String ten = txtHoTen.getText().trim();
        String sdt = txtSoDienThoai.getText().trim();

        if (ten.isEmpty() || txtTaiKhoan.getText().trim().isEmpty() || txtMatKhau.getText().trim().isEmpty()) {
            showAlert("Thiếu thông tin", "Vui lòng nhập Họ tên, Tài khoản và Mật khẩu!");
            return true;
        }
        if (!ten.matches(REGEX_NAME)) {
            showAlert("Sai định dạng", "Tên chỉ được chứa chữ cái!");
            txtHoTen.requestFocus();
            return true;
        }
        if (!sdt.isEmpty() && !sdt.matches("\\d+")) {
            showAlert("Sai định dạng SĐT", "Số điện thoại chỉ được chứa số!");
            txtSoDienThoai.requestFocus();
            return true;
        }
        if (!sdt.isEmpty() && (sdt.length() < 10 || sdt.length() > 11)) {
            showAlert("Sai định dạng SĐT", "Số điện thoại phải từ 10-11 số!");
            txtSoDienThoai.requestFocus();
            return true;
        }
        return false;
    }

    private Image bufferedToFX(BufferedImage img) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(img, "PNG", out);
            return new Image(new ByteArrayInputStream(out.toByteArray()));
        } catch (Exception e) { return null; }
    }

    private void anNode(Node node) {
        if (node != null) { node.setVisible(false); node.setManaged(false); }
    }

    private void hienNode(Node node) {
        if (node != null) { node.setVisible(true); node.setManaged(true); }
    }

    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Thông báo");
        alert.setHeaderText(title);
        alert.setContentText(content);
        alert.show();
    }
}