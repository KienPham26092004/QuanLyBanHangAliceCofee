package com.alice.cafe.utils;

import com.alice.cafe.database.DBConnection;
import dev.langchain4j.model.openai.OpenAiChatModel;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.sql.*;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * ============================================================
 *  KIẾN TRÚC: TEXT-TO-SQL + CONVERSATION MEMORY  (v4)
 * ============================================================
 *  Cải tiến v4:
 *   - Nhớ giới tính / xưng hô của boss, cập nhật khi boss sửa
 *   - Mặc định gọi "anh" (chủ quán nam), không tự đoán sai
 *   - Hệ thống xưng hô nhất quán xuyên suốt mọi câu trả lời
 * ============================================================
 */
public class TelegramService extends TelegramLongPollingBot {

    // ── Cấu hình ────────────────────────────────────────────
    private static final String GROQ_API_KEY = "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";
    private static final String BOT_TOKEN    = "8095216520:AAGuv8p_UKu9PCP3R2b1gsiKm-4Wt6FUa0s";
    private static final String BOT_USERNAME = "AliceCafee_Bot";
    private static final long   CHAT_ID_CHU  = 5688350350L;

    // ── Bộ nhớ hội thoại ────────────────────────────────────
    private final List<String> conversationHistory = new ArrayList<>();
    private static final int MAX_HISTORY_TURNS = 10;

    /**
     * Xưng hô với boss — mặc định "anh" vì thường là chủ quán nam.
     * Sẽ cập nhật tự động nếu boss tự xưng hoặc sửa.
     * "anh" | "chị" | "bạn"
     */
    private String bossXungHo = "anh";

    private final OpenAiChatModel chatModel;
    private static TelegramService instance;

    public static TelegramService getInstance() {
        if (instance == null) instance = new TelegramService();
        return instance;
    }

    public TelegramService() {
        this.chatModel = OpenAiChatModel.builder()
                .apiKey(GROQ_API_KEY)
                .baseUrl("https://api.groq.com/openai/v1")
                .modelName("llama-3.3-70b-versatile")
                .temperature(0.0)
                .timeout(Duration.ofSeconds(60))
                .build();
        instance = this;
    }

    // ─────────────────────────────────────────────────────────
    //  SCHEMA DATABASE
    // ─────────────────────────────────────────────────────────
    private static final String DB_SCHEMA = """
        [SCHEMA DATABASE: QuanLyQuanCafe — MySQL]

        NHAN_VIEN(ma_nhan_vien PK, ho_ten, gioi_tinh, so_dien_thoai, ngay_sinh,
                  ten_dang_nhap, mat_khau, chuc_vu -- 'ADMIN'/'STAFF',
                  trang_thai BIT -- 1=đang làm, 0=nghỉ)
        BAN(ma_ban PK, ten_ban, trang_thai -- 'Trống'/'Có người')
        DANH_MUC(ma_danh_muc PK, ten_danh_muc)
        SAN_PHAM(ma_san_pham PK, ten_san_pham, gia_goc DECIMAL, hinh_anh, ma_danh_muc FK)
        TOPPING(ma_topping PK, ten_topping, gia_topping DECIMAL)
        NGUYEN_LIEU(ma_nguyen_lieu PK, ten_nguyen_lieu, so_luong_ton DECIMAL, don_vi_tinh, gia_nhap DECIMAL)
        CONG_THUC(ma_cong_thuc PK, ma_san_pham FK NULL, ma_topping FK NULL, ma_nguyen_lieu FK, so_luong_can DECIMAL)
        KHACH_HANG(sdt PK, ten_khach_hang, telegram_chat_id, diem_tich_luy INT)
        VOUCHER(ma_voucher PK, ten_voucher, loai_voucher, gia_tri_giam DECIMAL,
                gia_tri_don_toithieu DECIMAL, giam_to_da DECIMAL,
                ngay_bat_dau DATETIME, ngay_ket_thuc DATETIME,
                so_luong INT, da_dung INT, trang_thai BIT)
        HOA_DON(ma_hoa_don PK, ngay_tao DATETIME, tong_tien DECIMAL, giam_gia DECIMAL,
                trang_thai -- 'Hoàn thành'/'Chưa thanh toán',
                ma_nhan_vien FK, sdt_khach FK, ma_ban FK, ma_voucher FK)
        CHI_TIET_HOA_DON(ma_chi_tiet PK, ma_hoa_don FK, ma_san_pham FK,
                         kich_co, gia_ban DECIMAL, so_luong INT, thanh_tien DECIMAL)
        CHI_TIET_TOPPING(ma_ct_topping PK, ma_chi_tiet FK, ma_topping FK, gia_ban DECIMAL)
        DIEM_DANH(ma_diem_danh PK, ma_nhan_vien FK, ngay_lam_viec DATE, gio_vao DATETIME, gio_ra DATETIME, ghi_chu)
        LICH_SU_NHAP(id PK, ma_nguyen_lieu FK, ten_nguyen_lieu, so_luong_nhap FLOAT,
                     don_vi_tinh, tong_tien_nhap FLOAT, ngay_nhap DATETIME)

        [QUY TẮC SQL]
        - HOA_DON.trang_thai = 'Hoàn thành' → đơn đã thanh toán
        - CURDATE()=hôm nay | SUBDATE(CURDATE(),1)=hôm qua | SUBDATE(CURDATE(),2)=hôm kia
        - Nhân viên đang trực = DIEM_DANH WHERE ngay_lam_viec=CURDATE() AND gio_ra IS NULL
        - Kho sắp hết = NGUYEN_LIEU WHERE so_luong_ton <= 1000
        - Hỏi nhân viên + giờ làm → JOIN NHAN_VIEN với DIEM_DANH (có tên + gio_vao + gio_ra)
        """;

    private static final String TIME_HINTS = """
        [DIỄN GIẢI THỜI GIAN MƠ HỒ]
        - "hôm nay"/"hôm"                  → DATE(col) = CURDATE()
        - "hôm qua"                        → DATE(col) = SUBDATE(CURDATE(),1)
        - "hôm kia"                        → DATE(col) = SUBDATE(CURDATE(),2)
        - "tuần này"                       → DATE(col) BETWEEN DATE_SUB(CURDATE(), INTERVAL WEEKDAY(CURDATE()) DAY) AND CURDATE()
        - "7 ngày gần đây"/"tuần qua"      → DATE(col) >= DATE_SUB(CURDATE(), INTERVAL 7 DAY)
        - "tháng này"/"tháng [N]/[YYYY]"   → MONTH(col)=N AND YEAR(col)=YYYY
        - "từ đầu tháng"/"từ hôm đến giờ" → DATE(col) BETWEEN DATE_FORMAT(CURDATE(),'%Y-%m-01') AND CURDATE()
        - "năm nay"/"năm [YYYY]"           → YEAR(col) = YYYY
        - "gần đây"/"mới nhất"             → ORDER BY col DESC LIMIT 10
        """;

    // ─────────────────────────────────────────────────────────
    //  NHẬN TIN NHẮN
    // ─────────────────────────────────────────────────────────
    @Override
    public void onUpdateReceived(Update update) {
        if (!update.hasMessage() || !update.getMessage().hasText()) return;
        long chatId = update.getMessage().getChatId();
        if (chatId != CHAT_ID_CHU) return;

        String question = update.getMessage().getText().trim();
        sendText(chatId, "⏳ Đang phân tích...");

        // Cập nhật xưng hô trước khi xử lý — ưu tiên cao nhất
        detectAndUpdateXungHo(question);

        addToHistory("Boss: " + question);

        try {
            String answer = processQuestion(question);
            addToHistory("Alice: " + answer);
            sendText(chatId, answer);
        } catch (Exception e) {
            String err = "⚠️ Lỗi: " + e.getMessage();
            addToHistory("Alice: " + err);
            sendText(chatId, err);
        }
    }

    // ─────────────────────────────────────────────────────────
    //  PHÁT HIỆN VÀ CẬP NHẬT XƯNG HÔ
    //  Chạy trước mọi bước — nếu boss sửa thì cập nhật ngay
    // ─────────────────────────────────────────────────────────
    private void detectAndUpdateXungHo(String text) {
        String lower = text.toLowerCase();

        // Boss tự xưng hoặc sửa giới tính
        boolean isNam = lower.contains("anh") || lower.contains("tôi là nam")
                || lower.contains("là nam") || lower.contains("bố")
                || lower.contains("ông");
        boolean isNu  = lower.contains("chị") || lower.contains("tôi là nữ")
                || lower.contains("là nữ") || lower.contains("bà")
                || lower.contains("em gái");

        if (isNam && !isNu) {
            bossXungHo = "anh";
            System.out.println("[XUNGHO] Cập nhật → anh");
        } else if (isNu && !isNam) {
            bossXungHo = "chị";
            System.out.println("[XUNGHO] Cập nhật → chị");
        }
        // Nếu mơ hồ (cả hai hoặc không rõ) → giữ nguyên giá trị hiện tại
    }

    // ─────────────────────────────────────────────────────────
    //  ORCHESTRATOR
    // ─────────────────────────────────────────────────────────
    private String processQuestion(String question) {
        String intent = classifyIntent(question);
        System.out.println("[INTENT] " + intent);

        if ("CHAT".equals(intent)) {
            return chatModel.generate(buildSystemContext()
                    + "\nLịch sử:\n" + buildHistoryBlock()
                    + "\nBoss hỏi: " + question
                    + "\nTrả lời ngắn gọn, thân thiện."
            );
        }

        String sql = generateSQL(question);
        String rawResult = executeSQL(sql);

        if (rawResult.startsWith("[LỖI SQL]")) {
            System.err.println("[DEBUG] SQL lỗi: " + rawResult);
            String fixPrompt = DB_SCHEMA + TIME_HINTS
                    + "\nSQL lỗi: " + sql + "\nLỗi: " + rawResult
                    + "\nSửa lại. Chỉ trả về SQL thuần túy.";
            sql       = chatModel.generate(fixPrompt).trim();
            rawResult = executeSQL(sql);
        }

        return interpretResult(question, sql, rawResult);
    }

    /**
     * Context chung — nhúng vào mọi prompt để AI luôn biết đang nói chuyện với ai.
     */
    private String buildSystemContext() {
        return String.format(
                "Bạn là Alice, trợ lý AI của quán cafe Alice Coffee. "
                        + "Bạn đang nói chuyện với CHỦ QUÁN, hãy gọi họ là '%s' xuyên suốt. "
                        + "Không được tự ý đổi xưng hô trừ khi chủ quán yêu cầu.",
                bossXungHo
        );
    }

    // ─────────────────────────────────────────────────────────
    //  BƯỚC 0: PHÂN LOẠI INTENT
    // ─────────────────────────────────────────────────────────
    private String classifyIntent(String question) {
        String prompt = """
            Phân loại câu sau, chỉ trả về 1 trong 2 từ: DB hoặc CHAT

            CHAT = chào hỏi, cảm thán, xã giao, không cần dữ liệu quán
                   VD: "chào", "oki", "cảm ơn", "tốt quá", "ế rồi", "bạn là ai", "???", "là anh mà"
            DB   = cần tra cứu dữ liệu: doanh thu, đơn hàng, nhân viên, kho, bàn, lịch sử, khách hàng

            Câu: "%s"
            """.formatted(question);

        String r = chatModel.generate(prompt).trim().toUpperCase();
        return r.contains("CHAT") ? "CHAT" : "DB";
    }

    // ─────────────────────────────────────────────────────────
    //  BƯỚC 1: SINH SQL
    // ─────────────────────────────────────────────────────────
    private String generateSQL(String question) {
        String prompt = DB_SCHEMA + TIME_HINTS + """

            [HÔM NAY]: """ + LocalDate.now() + """

            [LỊCH SỬ HỘI THOẠI]
            """ + buildHistoryBlock() + """

            Viết SQL (MySQL) trả lời câu hỏi bên dưới.
            - Chỉ trả về SQL thuần túy, không markdown, không giải thích
            - Chỉ SELECT, không INSERT/UPDATE/DELETE/DROP
            - LIMIT 20 nếu có thể trả về nhiều dòng
            - Hỏi nhân viên + giờ: JOIN NHAN_VIEN với DIEM_DANH
            - Từ thời gian mơ hồ: xem bảng DIỄN GIẢI THỜI GIAN

            Boss hỏi: """ + question;

        String sql = cleanSQL(chatModel.generate(prompt));
        System.out.println("[SQL] " + sql);
        return sql;
    }

    // ─────────────────────────────────────────────────────────
    //  LÀM SẠCH SQL — loại bỏ markdown và text thừa mà AI hay thêm vào
    // ─────────────────────────────────────────────────────────
    private String cleanSQL(String raw) {
        if (raw == null) return "";

        // Xóa markdown code block: ```sql ... ``` hoặc ``` ... ```
        raw = raw.replaceAll("(?i)```sql", "").replaceAll("```", "").trim();

        // Nếu AI vẫn thêm text trước SELECT, cắt lấy từ SELECT trở đi
        int selectIdx = raw.toUpperCase().indexOf("SELECT");
        if (selectIdx > 0) raw = raw.substring(selectIdx);

        // Xóa dòng giải thích sau dấu chấm phẩy cuối cùng (nếu có)
        int semiIdx = raw.lastIndexOf(";");
        if (semiIdx >= 0) raw = raw.substring(0, semiIdx + 1);

        return raw.trim();
    }

    // ─────────────────────────────────────────────────────────
    //  BƯỚC 2: THỰC THI SQL
    // ─────────────────────────────────────────────────────────
    private String executeSQL(String sql) {
        sql = cleanSQL(sql); // ← làm sạch trước khi kiểm tra
        System.out.println("[SQL CLEAN] " + sql);

        if (!sql.toUpperCase().startsWith("SELECT"))
            return "[LỖI] Câu lệnh không hợp lệ: " + sql;

        StringBuilder result = new StringBuilder();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            ResultSetMetaData meta = rs.getMetaData();
            int colCount = meta.getColumnCount();

            for (int i = 1; i <= colCount; i++) {
                result.append(meta.getColumnLabel(i));
                if (i < colCount) result.append(" | ");
            }
            result.append("\n");

            int rowCount = 0;
            while (rs.next()) {
                rowCount++;
                for (int i = 1; i <= colCount; i++) {
                    String colName = meta.getColumnLabel(i).toLowerCase();
                    String val     = rs.getString(i);
                    if (val != null && isMoneyColumn(colName)) {
                        try {
                            long amount = (long) Double.parseDouble(val);
                            val = String.format("%,d đồng", amount).replace(",", ".");
                        } catch (NumberFormatException ignored) {}
                    }
                    result.append(val == null ? "(trống)" : val);
                    if (i < colCount) result.append(" | ");
                }
                result.append("\n");
            }
            if (rowCount == 0) result.append("[Không có dữ liệu - 0 dòng]");

        } catch (Exception e) {
            return "[LỖI SQL] " + e.getMessage();
        }
        return result.toString();
    }

    private boolean isMoneyColumn(String colName) {
        return colName.contains("tien")  || colName.contains("gia")
                || colName.contains("doanh") || colName.contains("thu")
                || colName.contains("giam")  || colName.contains("chi")
                || colName.contains("nhap")  || colName.contains("tong");
    }

    // ─────────────────────────────────────────────────────────
    //  BƯỚC 3: DIỄN GIẢI KẾT QUẢ
    // ─────────────────────────────────────────────────────────
    private String interpretResult(String question, String sql, String rawData) {
        String prompt = buildSystemContext() + """

            Boss hỏi: "%s"
            SQL đã chạy: %s
            Kết quả từ database:
            ---
            %s
            ---

            QUY TẮC:
            1. Chỉ dùng số liệu có trong kết quả. Không tự thêm/bớt số 0.
            2. Số tiền đã format "X.XXX.XXX đồng" — chép nguyên xi.
            3. Kết quả "[Không có dữ liệu - 0 dòng]" → giải thích rõ chưa có bản ghi, không viết "(trống)".
            4. Nhiều cột → ghép thành câu có nghĩa (VD: tên + giờ vào).
            5. Trả lời súc tích, emoji vừa phải. Không đề cập SQL.
            6. LUÔN gọi chủ quán là '%s'.
            """.formatted(question, sql, rawData, bossXungHo);

        return chatModel.generate(prompt);
    }

    // ─────────────────────────────────────────────────────────
    //  QUẢN LÝ LỊCH SỬ
    // ─────────────────────────────────────────────────────────
    private void addToHistory(String line) {
        conversationHistory.add(line);
        while (conversationHistory.size() > MAX_HISTORY_TURNS * 2)
            conversationHistory.remove(0);
    }

    private String buildHistoryBlock() {
        if (conversationHistory.isEmpty()) return "(Chưa có lịch sử)";
        int size = conversationHistory.size();
        List<String> display = conversationHistory.subList(0, Math.max(0, size - 1));
        return String.join("\n", display);
    }

    // ─────────────────────────────────────────────────────────
    //  GỬI TIN NHẮN CHỦ ĐỘNG
    // ─────────────────────────────────────────────────────────
    public void guiTinNhanChoChuQuan(String text) {
        sendText(CHAT_ID_CHU, text);
    }

    private void sendText(long chatId, String text) {
        SendMessage msg = new SendMessage(String.valueOf(chatId), text);
        msg.setParseMode("HTML");
        try { execute(msg); } catch (TelegramApiException e) { e.printStackTrace(); }
    }

    @Override public String getBotUsername() { return BOT_USERNAME; }
    @Override public String getBotToken()    { return BOT_TOKEN;    }
}