package com.alice.cafe;

import com.alice.cafe.utils.TelegramService;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

import java.io.IOException;

public class MainApp extends Application {

    @Override
    public void start(Stage primaryStage) {
        try {
            // 1. Tải file giao diện từ resources
            // LƯU Ý: Dấu / ở đầu cực quan trọng, nó đại diện cho thư mục 'resources'
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/alice/cafe/view/LoginView.fxml"));
            Parent root = loader.load();

            // 2. Tạo Scene (Cảnh)
            Scene scene = new Scene(root);

            // 3. Cấu hình Stage (Cửa sổ)
            primaryStage.setTitle("Quản Lý Quán Cafe Alice - Đăng Nhập");
            primaryStage.setScene(scene);

            // Tùy chọn: Không cho người dùng kéo to nhỏ cửa sổ Login
            primaryStage.setResizable(false);

            // 4. Hiển thị lên
            primaryStage.show();

        } catch (IOException e) {
            System.err.println("❌ LỖI NGHIÊM TRỌNG: Không tìm thấy file FXML!");
            System.err.println("👉 Kiểm tra lại xem file LoginView.fxml có nằm đúng trong src/main/resources/com/alice/cafe/view/ không?");
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        // --- PHẦN MỚI: KHỞI ĐỘNG TELEGRAM BOT ---
        try {
            // Tạo phiên làm việc cho Bot
            TelegramBotsApi botsApi = new TelegramBotsApi(DefaultBotSession.class);

            // Đăng ký Bot của chúng ta (TelegramService)
            botsApi.registerBot(TelegramService.getInstance());

            System.out.println("✅ Telegram Bot đã khởi động thành công! Đang lắng nghe tin nhắn...");
        } catch (Exception e) {
            System.err.println("⚠️ CẢNH BÁO: Không thể khởi động Telegram Bot.");
            System.err.println("👉 Nguyên nhân có thể: Sai Token, mất mạng, hoặc chưa thêm thư viện vào pom.xml");
            e.printStackTrace();
        }
        launch(args);
    }
}