package com.alice.cafe.utils;

import com.itextpdf.text.*;
import com.itextpdf.text.pdf.*;
import com.alice.cafe.model.GioHangItem;
import com.alice.cafe.model.Topping;

import java.io.File;
import java.io.FileOutputStream;
import java.net.URL;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

public class PDFXuatHoaDon {

    // Đường dẫn Font (Windows)
    private static final String FONT_FILE = "C:/Windows/Fonts/arial.ttf";

    // Tên chủ tài khoản hiển thị
    private static final String ACCOUNT_NAME_DISPLAY = "PHAM VAN CUONG";

    public void xuatHoaDon(String maHD, List<GioHangItem> listItems, double tongTienHang, double giamGia, String phuongThuc, String tenKhach, String tenBan, boolean tuDongMo) {
        try {
            double tongThanhToan = tongTienHang - giamGia;
            if (tongThanhToan < 0) tongThanhToan = 0;

            String fileName = System.getProperty("user.home") + "\\Desktop\\Bill_" + maHD + ".pdf";

            // 1. THIẾT LẬP KHỔ GIẤY K80
            Rectangle pageSize = new Rectangle(227, 10000); // Chiều ngang K80
            Document document = new Document(pageSize, 10, 10, 10, 20);

            PdfWriter.getInstance(document, new FileOutputStream(fileName));
            document.open();

            // 2. CẤU HÌNH FONT CHỮ TIẾNG VIỆT
            BaseFont bf;
            try {
                bf = BaseFont.createFont(FONT_FILE, BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
            } catch (Exception e) {
                bf = BaseFont.createFont(BaseFont.HELVETICA, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED);
            }

            Font fontTieuDe = new Font(bf, 15, Font.BOLD);
            Font fontBold = new Font(bf, 10, Font.BOLD);
            Font fontNormal = new Font(bf, 10, Font.NORMAL);
            Font fontSmall = new Font(bf, 8, Font.ITALIC);

            // 3. HEADER
            Paragraph pTenQuan = new Paragraph("ALICE COFEE & TEA", fontTieuDe);
            pTenQuan.setAlignment(Element.ALIGN_CENTER);
            document.add(pTenQuan);

            Paragraph pDiaChi = new Paragraph("Tiểu khu Yên Hạnh 2, Thị Trấn - Nga Sơn - Thanh Hóa", fontNormal);
            pDiaChi.setAlignment(Element.ALIGN_CENTER);
            document.add(pDiaChi);

            // --- TIÊU ĐỀ ---
            String tieuDeText = "HÓA ĐƠN THANH TOÁN";
            if (phuongThuc != null && (phuongThuc.contains("In lại") || phuongThuc.contains("Bản sao"))) {
                tieuDeText = "HÓA ĐƠN (BẢN SAO)";
            }
            Paragraph pTieuDe = new Paragraph(tieuDeText, fontBold);
            pTieuDe.setAlignment(Element.ALIGN_CENTER);
            document.add(pTieuDe);

            // --- THÔNG TIN CHUNG ---
            DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
            document.add(new Paragraph("Mã HĐ: " + maHD, fontNormal));
            document.add(new Paragraph("Ngày:  " + LocalDateTime.now().format(dtf), fontNormal));

            // --- [ĐÃ SỬA] KHÁCH HÀNG ---
            String hienThiKhach = (tenKhach == null || tenKhach.trim().isEmpty()) ? "Khách lẻ" : tenKhach;
            document.add(new Paragraph("Khách: " + hienThiKhach, fontNormal));

            if (tenBan != null && !tenBan.trim().isEmpty() && !tenBan.equalsIgnoreCase("Mang về")) {
                Paragraph pBan = new Paragraph("Vị trí: " + tenBan, new Font(bf, 11, Font.BOLD));
                document.add(pBan);
            }

            document.add(new Paragraph("\n", fontNormal));

            // 4. DANH SÁCH MÓN
            PdfPTable table = new PdfPTable(new float[]{5.5f, 1f, 2.5f});
            table.setWidthPercentage(100);

            addCellHeader(table, "Tên món", fontBold);
            addCellHeader(table, "SL", fontBold);
            addCellHeader(table, "T.Tiền", fontBold);

            for (GioHangItem item : listItems) {
                double giaCoBan = item.getDonGia() + item.getGiaSize();
                // Phòng trường hợp chia cho 0 (dù hiếm)
                double tongTien1Ly = (item.getSoLuong() > 0) ? (item.getThanhTien() / item.getSoLuong()) : 0;
                double giaTopping1Ly = tongTien1Ly - giaCoBan;

                // Cột Tên
                PdfPCell cellDesc = new PdfPCell();
                cellDesc.setBorder(Rectangle.BOTTOM);
                cellDesc.setPaddingBottom(5);
                cellDesc.setPaddingTop(5);

                String tenSize = item.getTenSanPham() + " (" + item.getSize() + ")";
                cellDesc.addElement(new Paragraph(tenSize, fontBold));
                cellDesc.addElement(new Paragraph("  Đ.Giá: " + String.format("%,.0f", giaCoBan), fontSmall));

                if (item.getDsTopping() != null && !item.getDsTopping().isEmpty()) {
                    String tenToppings = item.getDsTopping().stream()
                            .map(Topping::getTenTopping)
                            .collect(Collectors.joining(", "));
                    cellDesc.addElement(new Paragraph(" + " + tenToppings, fontNormal));
                    cellDesc.addElement(new Paragraph("  (Top: " + String.format("%,.0f", giaTopping1Ly) + ")", fontSmall));
                }

                table.addCell(cellDesc);

                // Cột SL
                PdfPCell cellSL = new PdfPCell(new Phrase(String.valueOf(item.getSoLuong()), fontNormal));
                cellSL.setHorizontalAlignment(Element.ALIGN_CENTER);
                cellSL.setVerticalAlignment(Element.ALIGN_MIDDLE);
                cellSL.setBorder(Rectangle.BOTTOM);
                table.addCell(cellSL);

                // Cột Tiền
                PdfPCell cellTien = new PdfPCell(new Phrase(String.format("%,.0f", item.getThanhTien()), fontBold));
                cellTien.setHorizontalAlignment(Element.ALIGN_RIGHT);
                cellTien.setVerticalAlignment(Element.ALIGN_MIDDLE);
                cellTien.setBorder(Rectangle.BOTTOM);
                table.addCell(cellTien);
            }
            document.add(table);
            document.add(new Paragraph("\n"));

            // 5. TỔNG KẾT
            PdfPTable tTong = new PdfPTable(2);
            tTong.setWidthPercentage(100);

            tTong.addCell(createNoBorderCell("Tổng tiền:", fontNormal, Element.ALIGN_RIGHT));
            tTong.addCell(createNoBorderCell(String.format("%,.0f", tongTienHang), fontBold, Element.ALIGN_RIGHT));

            if (giamGia > 0) {
                tTong.addCell(createNoBorderCell("Giảm giá:", fontNormal, Element.ALIGN_RIGHT));
                tTong.addCell(createNoBorderCell(String.format("- %,.0f", giamGia), fontNormal, Element.ALIGN_RIGHT));
            }

            PdfPCell lblTong = createNoBorderCell("THANH TOÁN:", new Font(bf, 12, Font.BOLD), Element.ALIGN_RIGHT);
            lblTong.setPaddingTop(5);
            tTong.addCell(lblTong);

            PdfPCell valTong = createNoBorderCell(String.format("%,.0f", tongThanhToan), new Font(bf, 12, Font.BOLD), Element.ALIGN_RIGHT);
            valTong.setPaddingTop(5);
            tTong.addCell(valTong);

            document.add(tTong);

            Paragraph pHinhThuc = new Paragraph("HT: " + phuongThuc, fontSmall);
            pHinhThuc.setAlignment(Element.ALIGN_RIGHT);
            document.add(pHinhThuc);

            // ========================================================================
            // 6. QR CODE NGÂN HÀNG
            // ========================================================================
            document.add(new Paragraph("\n", fontNormal));
            Paragraph pQR = new Paragraph("QUÉT MÃ ĐỂ THANH TOÁN", fontBold);
            pQR.setAlignment(Element.ALIGN_CENTER);
            document.add(pQR);

            String noiDungCK = "TT " + maHD;
            // Gọi class VietQRUtils
            String urlQR = VietQRUtils.generateQRUrl(tongThanhToan, noiDungCK);

            if (urlQR != null) {
                try {
                    Image qr = Image.getInstance(new URL(urlQR));
                    qr.scaleToFit(140, 140);
                    qr.setAlignment(Element.ALIGN_CENTER);
                    qr.setSpacingBefore(5);
                    document.add(qr);

                    Paragraph pTkName = new Paragraph(ACCOUNT_NAME_DISPLAY, fontSmall);
                    pTkName.setAlignment(Element.ALIGN_CENTER);
                    document.add(pTkName);
                } catch (Exception e) {
                    document.add(new Paragraph("[Không tải được mã QR]", fontSmall));
                }
            }

            // 7. FOOTER
            Paragraph pFooter = new Paragraph("Cảm ơn & Hẹn gặp lại!\nWifi: alice123", fontSmall);
            pFooter.setAlignment(Element.ALIGN_CENTER);
            pFooter.setSpacingBefore(10);
            document.add(pFooter);

            document.close();

            // Tự động mở file
            if (tuDongMo) {
                try {
                    if (java.awt.Desktop.isDesktopSupported()) {
                        java.awt.Desktop.getDesktop().open(new File(fileName));
                    }
                } catch (Exception e) {}
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void addCellHeader(PdfPTable t, String txt, Font f) {
        PdfPCell c = new PdfPCell(new Phrase(txt, f));
        c.setHorizontalAlignment(Element.ALIGN_CENTER);
        c.setBorder(Rectangle.BOTTOM);
        c.setPaddingBottom(5);
        t.addCell(c);
    }

    private PdfPCell createNoBorderCell(String txt, Font f, int align) {
        PdfPCell c = new PdfPCell(new Phrase(txt, f));
        c.setBorder(Rectangle.NO_BORDER);
        c.setHorizontalAlignment(align);
        return c;
    }
}