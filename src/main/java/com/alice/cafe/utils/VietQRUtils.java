package com.alice.cafe.utils;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class VietQRUtils {
    // CẤU HÌNH TÀI KHOẢN CỦA QUÁN
    private static final String BANK_ID = "970418"; // Ngân hàng (MB, VCB, TCB, ACB...)
    private static final String ACCOUNT_NO = "2153242046"; // Số tài khoản quán
    private static final String TEMPLATE = "compact"; // Giao diện QR

    public static String generateQRUrl(double amount, String content) {
        try {
            String addInfo = URLEncoder.encode(content, StandardCharsets.UTF_8);
            // Link API tạo ảnh QR
            return String.format("https://img.vietqr.io/image/%s-%s-%s.png?amount=%.0f&addInfo=%s",
                    BANK_ID, ACCOUNT_NO, TEMPLATE, amount, addInfo);
        } catch (Exception e) {
            return null;
        }
    }
}