package com.example.event_booking.report;

import com.example.event_booking.booking.dto.BookingResponseDTO;
import com.example.event_booking.customer.CustomerRepository;
import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.awt.Color;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PdfReportServiceImpl implements PdfReportService {

    private final CustomerRepository customerRepository;

    // Hệ thống tỷ giá quy đổi chuẩn từ gốc dữ liệu (Database lõi lưu VND)
    private static final Map<String, BigDecimal> EXCHANGE_RATES = Map.of(
        "VND", BigDecimal.ONE,
        "USD", new BigDecimal("0.000039"),  
        "EUR", new BigDecimal("0.000037"),  
        "GBP", new BigDecimal("0.000031"),  
        "JPY", new BigDecimal("0.0062"),    
        "CNY", new BigDecimal("0.00028")    
    );

    private static final Map<String, Locale> CURRENCY_LOCALES = Map.of(
        "VND", new Locale("vi", "VN"),
        "USD", Locale.US,
        "EUR", Locale.FRANCE,
        "GBP", Locale.UK,
        "JPY", Locale.JAPAN,
        "CNY", Locale.CHINA
    );

    @Override
    public ByteArrayInputStream generateBookingConfirmationPdf(BookingResponseDTO booking, String targetCurrency) {
        String currency = (targetCurrency == null || !EXCHANGE_RATES.containsKey(targetCurrency.trim().toUpperCase())) 
                ? "VND" : targetCurrency.trim().toUpperCase();

        Document document = new Document(PageSize.A4);
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        try {
            PdfWriter.getInstance(document, out);
            document.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 20, Color.DARK_GRAY);
            Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, Color.BLACK);
            Font normalFont = FontFactory.getFont(FontFactory.HELVETICA, 12, Color.BLACK);

            Locale targetLocale = CURRENCY_LOCALES.getOrDefault(currency, new Locale("vi", "VN"));
            NumberFormat currencyFormatter = NumberFormat.getCurrencyInstance(targetLocale);
            BigDecimal rate = EXCHANGE_RATES.getOrDefault(currency, BigDecimal.ONE);

            String customerName = customerRepository.findById(booking.getCustomerId())
                    .map(c -> c.getName())
                    .orElse("Khách hàng ẩn danh");

            // Tiêu đề
            Paragraph title = new Paragraph("HOA DON XAC NHAN DAT VE / BOOKING CONFIRMATION", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(25);
            document.add(title);

            // Thông tin khách hàng & đơn hàng
            document.add(new Paragraph("Mã đơn hàng (Reference): " + booking.getReference(), boldFont));
            document.add(new Paragraph("Trạng thái (Status): " + (booking.getStatus().equals("CONFIRMED") ? "ĐÃ THANH TOÁN" : booking.getStatus()), normalFont));
            document.add(new Paragraph("Thời gian đặt (Date): " + booking.getCreatedAt().toString(), normalFont));
            document.add(new Paragraph("Tên khách hàng (Customer): " + customerName, normalFont));
            document.add(new Paragraph("Đơn vị hiển thị (Currency): " + currency, boldFont));
            
            document.add(new Paragraph("------------------------------------------------------------------------------------------------------------------------"));

            // Bảng biểu
            PdfPTable table = new PdfPTable(4); 
            table.setWidthPercentage(100);
            table.setSpacingBefore(15);
            table.setSpacingAfter(15);

            table.addCell(new PdfPCell(new Phrase("Hạng vé (Type)", boldFont)) {{ setBackgroundColor(Color.LIGHT_GRAY); setPadding(8); }});
            table.addCell(new PdfPCell(new Phrase("Số lượng (Qty)", boldFont)) {{ setBackgroundColor(Color.LIGHT_GRAY); setPadding(8); }});
            table.addCell(new PdfPCell(new Phrase("Đơn giá (Price)", boldFont)) {{ setBackgroundColor(Color.LIGHT_GRAY); setPadding(8); }});
            table.addCell(new PdfPCell(new Phrase("Thành tiền (Subtotal)", boldFont)) {{ setBackgroundColor(Color.LIGHT_GRAY); setPadding(8); }});

            for (BookingResponseDTO.ItemResponse item : booking.getItems()) {
                table.addCell(new PdfPCell(new Phrase(item.getTicketTypeName(), normalFont)));
                table.addCell(new PdfPCell(new Phrase(String.valueOf(item.getQuantity()), normalFont)));
                
                // Quy đổi đơn giá
                BigDecimal convertedUnitPrice = item.getUnitPrice().multiply(rate);
                if (!"VND".equals(currency)) {
                    convertedUnitPrice = convertedUnitPrice.setScale(2, RoundingMode.HALF_UP);
                }
                table.addCell(new PdfPCell(new Phrase(currencyFormatter.format(convertedUnitPrice), normalFont)));
                
                // Quy đổi thành tiền
                BigDecimal subtotalVnd = item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
                BigDecimal convertedSubtotal = subtotalVnd.multiply(rate);
                if (!"VND".equals(currency)) {
                    convertedSubtotal = convertedSubtotal.setScale(2, RoundingMode.HALF_UP);
                }
                table.addCell(new PdfPCell(new Phrase(currencyFormatter.format(convertedSubtotal), normalFont)));
            }

            document.add(table);

            // Tổng kết hóa đơn
            BigDecimal convertedTotal = booking.getTotalAmount().multiply(rate);
            if (!"VND".equals(currency)) {
                convertedTotal = convertedTotal.setScale(2, RoundingMode.HALF_UP);
            }
            
            Paragraph totalAmount = new Paragraph("TONG TIEN (TOTAL): " + currencyFormatter.format(convertedTotal), boldFont);
            totalAmount.setAlignment(Element.ALIGN_RIGHT);
            document.add(totalAmount);

            document.close();
        } catch (DocumentException ex) {
            throw new RuntimeException("Lỗi sinh cấu trúc file PDF: " + ex.getMessage());
        }

        return new ByteArrayInputStream(out.toByteArray());
    }
}