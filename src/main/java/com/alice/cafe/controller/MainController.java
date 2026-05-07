package com.alice.cafe.controller;

import com.alice.cafe.dao.BanDAO;
import com.alice.cafe.dao.HoaDonDAO;
import com.alice.cafe.dao.ThongKeDAO;
import com.alice.cafe.model.Ban;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.net.URL;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.ResourceBundle;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class MainController implements Initializable {

    // --- MENU CHA ---
    @FXML private Button btnParentThucDon, btnParentKho, btnParentCSVC;
    @FXML private VBox vboxSubThucDon, vboxSubKho, vboxSubCSVC;

    // --- MENU CHÍNH ---
    @FXML private Button btnTrangChu, btnHoaDon, btnKhachHang, btnNhanVien;
    @FXML private Button btnThongKe, btnDangXuat, btnVoucher;
    @FXML private Button btnDiemDanh; // ← MỚI

    // --- DASHBOARD ---
    @FXML private Label lblNgayHienTai;
    @FXML private Label lblXinChao, lblDoanhThu, lblSoDon, lblMonHot;
    @FXML private AnchorPane homeForm;
    @FXML private VBox dashboardView;
    @FXML private FlowPane fpSoDoBan;
    @FXML private Label lblDoanhThuPhu, lblSoDonPhu, lblMonHotPhu;

    // --- QUICK ACTIONS ---
    @FXML private Button btnQuickBanHang, btnQuickMenu, btnQuickNhanSu;
    @FXML private Button btnMenuCongThuc;

    private final ThongKeDAO thongKeDAO = new ThongKeDAO();
    private final BanDAO banDao = new BanDAO();
    private String currentUserRole = "";
    private String currentUserMaNV = "";

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        loadDashboardData();
        updateCurrentDate();
    }

    // =======================================================
    // 1. PHÂN QUYỀN
    // =======================================================
    public void setTaiKhoan(String fullname, String role, String maNhanVien) {
        if (lblXinChao != null) {
            lblXinChao.setText("Xin chào, " + fullname + " (" + role + ")");
        }
        this.currentUserRole = role.toUpperCase();
        this.currentUserMaNV = maNhanVien;
        com.alice.cafe.utils.SessionManager.setMaNhanVien(maNhanVien);

        showAllNodes();

        switch (this.currentUserRole) {
            case "MANAGER":
            case "QUẢN LÝ":
                break; // Full quyền

            case "COUNTER STAFF":
            case "THU NGÂN":
                setupCounterStaff();
                break;

            case "ORDER STAFF":
            case "NHÂN VIÊN ORDER":
                setupOrderStaff();
                break;

            case "BARTENDER":
            case "PHA CHẾ":
                setupBartender();
                break;

            default:
                setupOrderStaff();
                break;
        }
    }

    private void setupCounterStaff() {
        btnParentKho.setVisible(true);
        btnParentKho.setManaged(true);
        hideButtonInGroup(vboxSubKho, "nhập");
        hideButtonInGroup(vboxSubKho, "lịch sử");
        hideButtonInGroup(vboxSubThucDon, "danh mục");
        hideNode(btnParentCSVC);
        hideNode(vboxSubCSVC);
        hideNode(btnMenuCongThuc);
        hideNode(btnDiemDanh); // Ẩn quản lý điểm danh với Counter Staff

        // btnVoucher: GIỮ LẠI để Counter Staff thấy (chỉ xem, không thao tác)
        if (btnVoucher != null) {
            btnVoucher.setVisible(true);
            btnVoucher.setManaged(true);
        }

        btnParentThucDon.setVisible(true);
        btnParentThucDon.setManaged(true);

        if (btnHoaDon != null) btnHoaDon.setDisable(false);
        if (btnKhachHang != null) btnKhachHang.setDisable(false);
    }

    private void setupOrderStaff() {
        hideNode(btnThongKe);
        hideNode(btnParentKho);
        hideNode(vboxSubKho);
        hideNode(btnParentThucDon);
        hideNode(vboxSubThucDon);
        hideNode(btnParentCSVC);
        hideNode(vboxSubCSVC);
        hideNode(btnQuickNhanSu);
        hideNode(btnVoucher);
        hideNode(btnDiemDanh); // Ẩn quản lý điểm danh với Order Staff

        if (btnTrangChu != null) btnTrangChu.setDisable(false);
        if (btnHoaDon != null) btnHoaDon.setDisable(false);

        if (btnNhanVien != null) {
            btnNhanVien.setVisible(true);
            btnNhanVien.setManaged(true);
            btnNhanVien.setDisable(false);
        }
    }

    private void setupBartender() {
        hideNode(btnKhachHang);
        hideNode(btnThongKe);
        hideNode(btnNhanVien);
        hideNode(btnParentCSVC);
        hideNode(vboxSubCSVC);
        hideNode(btnVoucher);
        hideNode(btnDiemDanh); // Ẩn quản lý điểm danh với Bartender

        hideButtonInGroup(vboxSubKho, "nhập kho");
        hideButtonInGroup(vboxSubKho, "lịch sử");

        hideNode(btnQuickBanHang);
        hideNode(btnQuickNhanSu);
    }

    private void hideNode(Node node) {
        if (node != null) {
            node.setVisible(false);
            node.setManaged(false);
        }
    }

    private void hideButtonInGroup(VBox group, String keyword) {
        if (group == null) return;
        for (Node node : group.getChildren()) {
            if (node instanceof Button) {
                Button btn = (Button) node;
                if (btn.getText().toLowerCase().contains(keyword.toLowerCase())) {
                    hideNode(btn);
                }
            }
        }
    }

    private void showAllNodes() {
        Node[] allNodes = {
                btnParentThucDon, vboxSubThucDon,
                btnParentKho, vboxSubKho,
                btnParentCSVC, vboxSubCSVC,
                btnThongKe, btnKhachHang, btnHoaDon, btnNhanVien,
                btnDiemDanh, // ← MỚI
                btnQuickBanHang, btnQuickMenu, btnQuickNhanSu
        };

        for (Node node : allNodes) {
            if (node != null) {
                node.setVisible(true);
                node.setManaged(true);
            }
        }
        resetSubGroup(vboxSubThucDon);
        resetSubGroup(vboxSubKho);
        resetSubGroup(vboxSubCSVC);

        if (vboxSubThucDon != null) { vboxSubThucDon.setVisible(false); vboxSubThucDon.setManaged(false); }
        if (vboxSubKho != null) { vboxSubKho.setVisible(false); vboxSubKho.setManaged(false); }
        if (vboxSubCSVC != null) { vboxSubCSVC.setVisible(false); vboxSubCSVC.setManaged(false); }
    }

    private void resetSubGroup(VBox group) {
        if (group == null) return;
        for (Node node : group.getChildren()) {
            node.setVisible(true);
            node.setManaged(true);
        }
    }

    // =======================================================
    // 2. TOGGLE SUB MENU
    // =======================================================
    @FXML
    public void toggleSubMenu(ActionEvent event) {
        Button btnClicked = (Button) event.getSource();

        if (btnClicked != btnParentThucDon) { vboxSubThucDon.setVisible(false); vboxSubThucDon.setManaged(false); }
        if (btnClicked != btnParentKho) { vboxSubKho.setVisible(false); vboxSubKho.setManaged(false); }
        if (btnClicked != btnParentCSVC) { vboxSubCSVC.setVisible(false); vboxSubCSVC.setManaged(false); }

        if (btnClicked == btnParentThucDon) toggleVBox(vboxSubThucDon);
        else if (btnClicked == btnParentKho) toggleVBox(vboxSubKho);
        else if (btnClicked == btnParentCSVC) toggleVBox(vboxSubCSVC);
    }

    // =======================================================
    // 3. ĐIỀU HƯỚNG FORM
    // =======================================================
    @FXML
    public void switchForm(ActionEvent event) {
        Button btn = (Button) event.getSource();
        String btnText = btn.getText().toLowerCase();

        if (btn == btnTrangChu) {
            homeForm.getChildren().removeIf(node -> node != dashboardView);
            dashboardView.setVisible(true);
            loadDashboardData();
            return;
        }

        dashboardView.setVisible(false);

        if (btnText.contains("hóa đơn"))                   loadChildForm("/com/alice/cafe/view/HoaDonView.fxml");
        else if (btnText.contains("sản phẩm"))             loadChildForm("/com/alice/cafe/view/SanPhamView.fxml");
        else if (btnText.contains("topping"))              loadChildForm("/com/alice/cafe/view/ToppingView.fxml");
        else if (btnText.contains("danh mục"))             loadChildForm("/com/alice/cafe/view/DanhMucView.fxml");
        else if (btnText.contains("quản lý voucher"))      loadChildForm("/com/alice/cafe/view/VoucherManagerView.fxml");
        else if (btnText.contains("nguyên liệu thô"))      loadChildForm("/com/alice/cafe/view/NguyenLieuView.fxml");
        else if (btnText.contains("lịch sử nhập kho"))     loadChildForm("/com/alice/cafe/view/LichSuNhapView.fxml");
        else if (btnText.contains("công thức"))            loadChildForm("/com/alice/cafe/view/CongThucView.fxml");
        else if (btnText.contains("quản lý bàn"))          loadChildForm("/com/alice/cafe/view/BanView.fxml");
        else if (btnText.contains("nhân sự"))              loadChildForm("/com/alice/cafe/view/NhanSuView.fxml");
        else if (btnText.contains("chấm công"))            loadChildForm("/com/alice/cafe/view/DiemDanhView.fxml"); // ← MỚI
        else if (btn == btnKhachHang || btnText.contains("khách hàng")) loadChildForm("/com/alice/cafe/view/KhachHangView.fxml");
        else if (btnText.contains("báo cáo doanh thu"))    loadChildForm("/com/alice/cafe/view/BaoCaoView.fxml");
        else {
            dashboardView.setVisible(true);
        }
    }

    private void loadChildForm(String fxmlPath) {
        try {
            homeForm.getChildren().removeIf(node -> node != dashboardView);

            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Node node = loader.load();
            Object controller = loader.getController();

            // === A. NHÂN SỰ ===
            if (controller instanceof NhanSuController) {
                String roleToSend = this.currentUserRole;
                if ("ORDER STAFF".equalsIgnoreCase(roleToSend) || "PHỤC VỤ".equalsIgnoreCase(roleToSend)) {
                    roleToSend = "COUNTER STAFF";
                }
                ((NhanSuController) controller).setQuyen(roleToSend, this.currentUserMaNV);
            }

            // === B. HÓA ĐƠN ===
            else if (controller instanceof HoaDonController) {
                ((HoaDonController) controller).setQuyen(this.currentUserRole);
            }

            // === C. CÁC FORM KHÁC ===
            else if (controller instanceof NguyenLieuController)  ((NguyenLieuController) controller).setQuyen(this.currentUserRole);
            else if (controller instanceof CongThucController)    ((CongThucController) controller).setQuyen(this.currentUserRole);
            else if (controller instanceof SanPhamController)     ((SanPhamController) controller).setQuyen(this.currentUserRole);
            else if (controller instanceof BaoCaoController)      ((BaoCaoController) controller).setQuyen(this.currentUserRole);
            else if (controller instanceof ToppingController)     ((ToppingController) controller).setQuyen(this.currentUserRole);
            else if (controller instanceof VoucherController)     ((VoucherController) controller).setQuyen(this.currentUserRole);
            // DiemDanhController không cần setQuyen vì chỉ Manager mới thấy

            AnchorPane.setTopAnchor(node, 0.0);
            AnchorPane.setBottomAnchor(node, 0.0);
            AnchorPane.setLeftAnchor(node, 0.0);
            AnchorPane.setRightAnchor(node, 0.0);
            homeForm.getChildren().add(node);

        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Lỗi", "Không thể mở form: " + fxmlPath + "\n" + e.getMessage());
        }
    }

    // =======================================================
    // 4. DASHBOARD
    // =======================================================
    public void loadDashboardData() {
        try {
            NumberFormat vnFormat = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));

            double homNay = thongKeDAO.getDoanhThuHomNay();
            double homQua = thongKeDAO.getDoanhThuHomQua();
            lblDoanhThu.setText(vnFormat.format(homNay));

            if (homQua == 0) {
                lblDoanhThuPhu.setText(homNay > 0 ? "↗ Tăng trưởng 100%" : "---");
            } else {
                double phanTram = ((homNay - homQua) / homQua) * 100;
                String muiTen = phanTram >= 0 ? "↗ +" : "↘ ";
                lblDoanhThuPhu.setText(String.format("%s%.1f%% so với hôm qua", muiTen, phanTram));
            }

            int soDon = thongKeDAO.getSoDonHomNay();
            int banDangKhach = thongKeDAO.getSoBanDangPhucVu();
            lblSoDon.setText(soDon + " Đơn");
            lblSoDonPhu.setText("Đang phục vụ: " + banDangKhach + " bàn");

            String monHot = thongKeDAO.getMonHotHomNay();
            int soLuongHot = thongKeDAO.getSoLuongMonHotHomNay();
            if (monHot != null) {
                lblMonHot.setText(monHot);
                lblMonHotPhu.setText("Đã bán: " + soLuongHot + " ly/suất");
            } else {
                lblMonHot.setText("Chưa có");
                lblMonHotPhu.setText("--");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        loadSoDoBan();
    }

    private void handleGiaiPhongBan(Ban ban) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Xác nhận");
        confirm.setHeaderText("Trả bàn " + ban.getTenBan() + " về trạng thái Trống?");
        confirm.setContentText("Hành động này sẽ giải phóng chỗ ngồi cho khách mới.");

        if (confirm.showAndWait().get() == ButtonType.OK) {
            boolean thanhCong = new HoaDonDAO().traBanTrong(ban.getMaBan());
            if (thanhCong) {
                loadSoDoBan();
            } else {
                showAlert("Lỗi", "Không thể cập nhật trạng thái bàn!");
            }
        }
    }

    @FXML
    public void handleQuickAction(ActionEvent event) {
        Button btn = (Button) event.getSource();
        dashboardView.setVisible(false);

        if (btn == btnQuickBanHang) loadChildForm("/com/alice/cafe/view/NhapDonHangView.fxml");
        else if (btn == btnQuickMenu) loadChildForm("/com/alice/cafe/view/SanPhamView.fxml");
        else if (btn == btnQuickNhanSu) loadChildForm("/com/alice/cafe/view/NhanSuView.fxml");
    }

    private void loadSoDoBan() {
        fpSoDoBan.getChildren().clear();
        fpSoDoBan.setHgap(15);
        fpSoDoBan.setVgap(15);

        List<Ban> dsBan = banDao.getAllBan();
        for (Ban ban : dsBan) {
            VBox cardBan = new VBox();
            cardBan.setMinWidth(80); cardBan.setMinHeight(30);
            cardBan.setPrefWidth(80); cardBan.setPrefHeight(30);
            cardBan.setMaxWidth(80); cardBan.setMaxHeight(30);
            cardBan.setAlignment(Pos.CENTER);

            String baseStyle = "-fx-background-radius: 10; -fx-cursor: hand; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.1), 5, 0, 0, 0);";

            if ("Có người".equalsIgnoreCase(ban.getTrangThai()) || "Có khách".equalsIgnoreCase(ban.getTrangThai())) {
                cardBan.setStyle(baseStyle + "-fx-background-color: #e74c3c;");
                addContextMenu(cardBan, ban);
            } else {
                cardBan.setStyle(baseStyle + "-fx-background-color: #2ecc71;");
            }

            Label lblTen = new Label(ban.getMaBan());
            lblTen.setStyle("-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 16px;");
            cardBan.getChildren().add(lblTen);
            fpSoDoBan.getChildren().add(cardBan);
        }
    }

    @FXML
    public void logout() {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Xác nhận");
        alert.setHeaderText("Bạn muốn đăng xuất?");
        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                btnDangXuat.getScene().getWindow().hide();
                Parent root = FXMLLoader.load(Objects.requireNonNull(
                        getClass().getResource("/com/alice/cafe/view/LoginView.fxml")));
                Stage stage = new Stage();
                stage.setScene(new Scene(root));
                stage.setTitle("ĐĂNG NHẬP HỆ THỐNG");
                stage.show();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    // Thêm hàm này
    private void updateCurrentDate() {
        if (lblNgayHienTai != null) {
            String ngayHienTai = LocalDate.now()
                    .format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
            lblNgayHienTai.setText("📅  " + ngayHienTai);
        }
    }

    private void addContextMenu(VBox cardBan, Ban ban) {
        ContextMenu contextMenu = new ContextMenu();
        MenuItem itemTraBan = new MenuItem("🧹 Trả bàn trống");
        itemTraBan.setOnAction(e -> handleGiaiPhongBan(ban));
        contextMenu.getItems().add(itemTraBan);
        cardBan.setOnContextMenuRequested(e -> contextMenu.show(cardBan, e.getScreenX(), e.getScreenY()));
    }

    private void toggleVBox(VBox vbox) {
        if (vbox == null) return;
        boolean currentState = vbox.isVisible();
        vbox.setVisible(!currentState);
        vbox.setManaged(!currentState);
    }

    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}